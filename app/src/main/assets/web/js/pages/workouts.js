// Storico: the workouts by month with the app's filters (routine or group, period, journal) and one workout with
// every set, its journal and heart rate. On wide screens the list and the workout sit side by side.

import { api } from '../api.js';
import { canEdit } from '../session.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, emptyState, titleText, chip, dateTile, tagChip, tagColor, starsText } from '../parts.js';

const WIDE = window.matchMedia('(min-width: 1100px)');
const RATINGS = ['HIGH', 'MID', 'LOW', 'UNRATED'];

/** The filters picked, kept while the dashboard is open (like the app's history). */
const filters = { routine: '', period: 'all', from: '', to: '', tags: new Set(), allTags: false, ratings: new Set(), note: false };
let list = null;

// region Filters

function dayStart(d) { const x = new Date(d); x.setHours(0, 0, 0, 0); return x.getTime(); }
function dayEnd(d) { const x = new Date(d); x.setHours(23, 59, 59, 999); return x.getTime(); }

/** The period picked as a range of milliseconds, null ends for "any". */
function periodRange() {
  const now = new Date();
  const back = (days) => [dayStart(now.getTime() - (days - 1) * 86400000), dayEnd(now)];
  switch (filters.period) {
    case '30d': return back(30);
    case '3m': return back(91);
    case '6m': return back(182);
    case 'custom': return [filters.from ? dayStart(filters.from + 'T00:00') : null, filters.to ? dayEnd(filters.to + 'T00:00') : null];
    default:
      if (filters.period.startsWith('y')) {
        const y = Number(filters.period.slice(1));
        return [new Date(y, 0, 1).getTime(), new Date(y + 1, 0, 1).getTime() - 1];
      }
      return [null, null];
  }
}

function query() {
  const q = new URLSearchParams();
  if (filters.routine.startsWith('p:')) q.set('plan', filters.routine.slice(2));
  if (filters.routine.startsWith('g:')) q.set('group', filters.routine.slice(2));
  const [from, to] = periodRange();
  if (from != null) q.set('from', String(from));
  if (to != null) q.set('to', String(to));
  if (filters.tags.size) q.set('tags', [...filters.tags].join(','));
  if (filters.allTags) q.set('allTags', '1');
  if (filters.ratings.size) q.set('ratings', [...filters.ratings].join(','));
  if (filters.note) q.set('note', '1');
  return q.toString();
}

function activeCount(data) {
  let n = 0;
  if (filters.routine) n++;
  if (filters.period !== 'all') n++;
  if (data && data.journalEnabled) n += filters.tags.size + filters.ratings.size + (filters.note ? 1 : 0);
  return n;
}

function resetFilters() {
  Object.assign(filters, { routine: '', period: 'all', from: '', to: '', allTags: false, note: false });
  filters.tags.clear();
  filters.ratings.clear();
}

/** The name of what the routine filter keeps, for its chip. */
function routineLabel(data) {
  if (filters.routine === 'none') return t('workouts.noRoutine');
  for (const b of data.routineBlocks) {
    if (b.group && filters.routine === 'g:' + b.group.id) return b.group.name;
    const r = b.routines.find((x) => filters.routine === 'p:' + x.id);
    if (r) return r.name;
  }
  return t('workouts.allRoutines');
}

function periodLabel() {
  if (filters.period === 'custom') {
    const [from, to] = periodRange();
    return [from ? f.date(from) : '…', to ? f.date(to) : '…'].join(' – ');
  }
  if (filters.period.startsWith('y')) return filters.period.slice(1);
  return t('workouts.period_' + filters.period);
}

// endregion

export async function renderWorkouts(main, params = {}) {
  const id = params.id ? Number(params.id) : null;
  const page = h('div', { class: 'page' });
  main.replaceChildren(page);
  const head = () => pageHead({
    eyebrow: list ? t('workouts.eyebrow', { n: list.total }) : t('eyebrow.workouts'),
    title: t('nav.workouts'),
  });
  page.replaceChildren(head(), loading());
  try {
    await loadList();
  } catch (e) {
    page.replaceChildren(head(), errorState(e, () => renderWorkouts(main, params)));
    return;
  }
  if (!page.isConnected) return;

  const listCol = h('section', { class: 'history-list', 'aria-label': t('workouts.list') });
  const detailCol = h('section', { class: 'history-detail', 'aria-live': 'polite' });
  const layout = h('div', { class: 'history-layout' + (id ? ' has-selection' : '') }, listCol, detailCol);
  const filterBar = h('div', { class: 'head-actions history-filters' });
  const dialog = filterDialog(() => refresh());
  let selected = id;

  async function refresh() {
    try {
      await loadList();
    } catch (e) {
      listCol.replaceChildren(errorState(e, refresh));
      return;
    }
    page.querySelector('.page-head .eyebrow').textContent = t('workouts.eyebrow', { n: list.total });
    drawFilterBar();
    drawList();
    dialog.redraw(list);
    // The workout open side by side may no longer be in the list: the newest one the filters keep opens instead
    const kept = list.months.some((m) => m.workouts.some((w) => w.id === selected));
    if (WIDE.matches && !kept) showDetail(firstId(), false);
  }

  function drawFilterBar() {
    const chips = [];
    if (filters.routine) chips.push(removable(routineLabel(list), () => { filters.routine = ''; refresh(); }));
    if (filters.period !== 'all') chips.push(removable(periodLabel(), () => { filters.period = 'all'; refresh(); }));
    if (list.journalEnabled) {
      for (const r of filters.ratings) chips.push(removable(t('workouts.rating_' + r), () => { filters.ratings.delete(r); refresh(); }));
      for (const tagId of filters.tags) {
        const tag = list.tags.find((x) => x.id === tagId);
        if (tag) chips.push(removable(tag.name, () => { filters.tags.delete(tagId); refresh(); }));
      }
      if (filters.note) chips.push(removable(t('workouts.withNote'), () => { filters.note = false; refresh(); }));
    }
    const n = activeCount(list);
    filterBar.replaceChildren(
      ...chips,
      h('button', { type: 'button', class: 'btn', 'aria-haspopup': 'dialog', onclick: () => dialog.open(list) },
        icon('filter_list'), n ? t('workouts.filtersN', { n }) : t('workouts.filters')),
    );
  }

  function drawList() {
    if (!list.months.length) {
      listCol.replaceChildren(list.total
        ? h('section', { class: 'card empty' }, icon('filter_list'), h('h2', { class: 'title-l' }, t('workouts.noneMatch')),
          h('button', { type: 'button', class: 'btn btn-tonal', onclick: () => { resetFilters(); refresh(); } }, t('workouts.reset')))
        : emptyState('history', t('workouts.emptyTitle'), t('workouts.emptyText')));
      return;
    }
    listCol.replaceChildren(...list.months.map((m) => {
      const name = f.date(new Date(m.year, m.month - 1, 1).getTime(), { month: 'long', year: 'numeric' });
      const meta = [t('overview.workoutsN', { n: m.workouts.length })];
      if (m.volumeKg > 0) meta.push(f.volume(m.volumeKg));
      return h('div', { class: 'stack' },
        h('div', { class: 'month-head' }, h('h2', { class: 'card-eyebrow' }, name), h('span', { class: 'body-s' }, meta.join(' · '))),
        h('ul', { class: 'card list-card plain-list' }, m.workouts.map((s) => h('li', {}, workoutRow(s)))),
      );
    }));
    markSelected();
  }

  function workoutRow(s) {
    const meta = [];
    if (s.durationMs) meta.push(f.duration(s.durationMs));
    if (s.sets) meta.push(t('common.sets', { n: s.sets }));
    if (s.volumeKg > 0) meta.push(f.volume(s.volumeKg));
    if (s.cardioKm > 0) meta.push(f.km(s.cardioKm));
    const side = [];
    if (s.isDeload) side.push(chip(t('common.deload'), 'chip-quiet'));
    if (list.journalEnabled && list.ratingEnabled && s.rating) side.push(h('span', { class: 'stars', 'aria-label': t('common.rating', { n: s.rating }) }, '★'.repeat(s.rating)));
    const a = h('a', {
      class: 'list-row', href: `/workouts/${s.id}`, dataset: { id: String(s.id) },
      'aria-label': `${f.longDay(s.timestamp)}, ${titleText(s.title)}`,
      onclick: (e) => {
        // Side by side: the workout opens next to the list, which keeps its scroll
        if (!WIDE.matches || e.metaKey || e.ctrlKey || e.shiftKey || e.button !== 0) return;
        e.preventDefault();
        e.stopPropagation();
        history.pushState(null, '', `/workouts/${s.id}`);
        showDetail(s.id, true);
      },
    },
      dateTile(s.timestamp),
      h('span', { class: 'row-main' },
        h('strong', {}, titleText(s.title)),
        h('span', { class: 'row-meta' }, [s.routine && s.title.kind !== 'named' ? s.routine : null, s.week ? 'W' + s.week : null, ...meta].filter(Boolean).join(' · ')),
      ),
      side.length ? h('span', { class: 'row-tags' }, side) : null,
    );
    return a;
  }

  function markSelected() {
    listCol.querySelectorAll('a.list-row').forEach((a) => {
      if (Number(a.dataset.id) === selected) a.setAttribute('aria-current', 'true'); else a.removeAttribute('aria-current');
    });
  }

  function firstId() { return list.months[0] && list.months[0].workouts[0] ? list.months[0].workouts[0].id : null; }

  async function showDetail(workoutId, focus) {
    selected = workoutId;
    markSelected();
    if (!workoutId) {
      detailCol.replaceChildren(list.total ? h('div', { class: 'card empty' }, icon('history'), h('p', {}, t('workouts.pick'))) : '');
      return;
    }
    detailCol.replaceChildren(h('div', { class: 'card' }, loading()));
    let d;
    try {
      d = await api(`/workouts/${encodeURIComponent(workoutId)}`);
    } catch (e) {
      if (selected === workoutId) detailCol.replaceChildren(errorState(e, () => showDetail(workoutId, focus)));
      return;
    }
    if (selected !== workoutId) return;
    detailCol.replaceChildren(workoutDetail(d, { back: !WIDE.matches }));
    if (id || selected !== firstId()) document.title = `${titleText(d.summary.title)} · Trainable`;
    if (focus) detailCol.querySelector('h2, h1')?.focus({ preventScroll: true });
  }

  page.replaceChildren(
    h('header', { class: 'page-head' },
      h('div', {}, h('p', { class: 'eyebrow' }, t('workouts.eyebrow', { n: list.total })), h('h1', { class: 'screen-title', tabindex: '-1' }, t('nav.workouts'))),
      filterBar,
    ),
    layout,
    dialog.el,
  );
  drawFilterBar();
  drawList();
  if (id || WIDE.matches) showDetail(id || firstId(), false);
  // Back and forward between workouts opened side by side: the router renders the page again, which is right
}

async function loadList() {
  const key = query();
  list = await api('/workouts' + (key ? '?' + key : ''));
}

/** "mar – giu 2026": when a routine was trained, to tell apart two with the same name. */
function spanText(from, to) {
  const a = f.date(from, { month: 'short', year: 'numeric' }), b = f.date(to, { month: 'short', year: 'numeric' });
  return a === b ? a : `${a} – ${b}`;
}

function removable(text, onRemove) {
  return h('button', { type: 'button', class: 'filter-chip active-filter', 'aria-label': t('workouts.removeFilter', { name: text }), onclick: onRemove }, text, icon('close'));
}

// region Filter dialog

function filterDialog(onChange) {
  const body = h('div', { class: 'sheet-body' });
  const footer = h('div', { class: 'sheet-foot' });
  const el = h('dialog', { class: 'sheet', 'aria-labelledby': 'filters-title' },
    h('div', { class: 'sheet-head' },
      h('h2', { id: 'filters-title', class: 'title-l' }, t('workouts.filters')),
      h('button', { type: 'button', class: 'icon-btn', 'aria-label': t('common.close'), onclick: () => el.close() }, icon('close')),
    ),
    body,
    footer,
  );
  el.addEventListener('click', (e) => { if (e.target === el) el.close(); });
  let data = null;

  function change(fn) { fn(); onChange(); }

  function redraw(d) {
    data = d;
    if (!el.open) return;
    const focused = document.activeElement && el.contains(document.activeElement) ? document.activeElement.dataset.key : null;
    draw();
    if (focused) body.querySelector(`[data-key="${CSS.escape(focused)}"]`)?.focus();
  }

  function draw() {
    // Routine or group
    const routine = h('select', { class: 'select', id: 'f-routine', dataset: { key: 'routine' }, onchange: () => change(() => { filters.routine = routine.value; }) },
      h('option', { value: '' }, t('workouts.allRoutines')),
      data.noRoutine || filters.routine === 'none' ? h('option', { value: 'none' }, `${t('workouts.noRoutine')} (${data.noRoutine})`) : null,
      data.routineBlocks.map((b) => h('optgroup', { label: b.group ? b.group.name : t(b.archived ? 'workouts.archivedRoutines' : 'workouts.routines') },
        b.group ? h('option', { value: 'g:' + b.group.id }, t('workouts.wholeGroup', { name: b.group.name, n: b.routines.reduce((n, r) => n + r.workouts, 0) })) : null,
        b.routines.map((r) => h('option', { value: 'p:' + r.id }, `${r.name}${r.from ? ' · ' + spanText(r.from, r.to) : ''} (${r.workouts})`)),
      )),
    );
    routine.value = filters.routine;

    // Period
    const years = [];
    const now = new Date().getFullYear();
    for (let y = now; data.firstYear && y >= data.firstYear; y--) years.push(y);
    const period = h('select', { class: 'select', id: 'f-period', dataset: { key: 'period' }, onchange: () => change(() => { filters.period = period.value; }) },
      ['all', '30d', '3m', '6m'].map((k) => h('option', { value: k }, t('workouts.period_' + k))),
      years.map((y) => h('option', { value: 'y' + y }, String(y))),
      h('option', { value: 'custom' }, t('workouts.period_custom')),
    );
    period.value = filters.period;
    const dates = filters.period === 'custom' ? h('div', { class: 'date-pair' },
      h('label', { class: 'field' }, h('span', { class: 'field-label' }, t('workouts.from')),
        h('input', { type: 'date', class: 'select', value: filters.from, dataset: { key: 'from' }, onchange: (e) => change(() => { filters.from = e.target.value; }) })),
      h('label', { class: 'field' }, h('span', { class: 'field-label' }, t('workouts.to')),
        h('input', { type: 'date', class: 'select', value: filters.to, dataset: { key: 'to' }, onchange: (e) => change(() => { filters.to = e.target.value; }) })),
    ) : null;

    const parts = [
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'f-routine' }, t('workouts.routine')), routine),
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'f-period' }, t('workouts.period')), period, dates),
    ];

    // Journal
    if (data.journalEnabled) {
      const toggle = (set, v) => change(() => { if (set.has(v)) set.delete(v); else set.add(v); });
      if (data.ratingEnabled) {
        parts.push(h('fieldset', { class: 'field' }, h('legend', { class: 'field-label' }, t('workouts.rating')),
          h('div', { class: 'chip-row' }, RATINGS.map((r) => h('button', {
            type: 'button', class: 'filter-chip', 'aria-pressed': String(filters.ratings.has(r)), dataset: { key: 'r-' + r }, onclick: () => toggle(filters.ratings, r),
          }, t('workouts.rating_' + r))))));
      }
      if (data.tags.length) {
        parts.push(h('fieldset', { class: 'field' }, h('legend', { class: 'field-label' }, t('workouts.tags')),
          h('div', { class: 'chip-row' }, data.tags.map((tag) => h('button', {
            type: 'button', class: 'filter-chip tag-filter', 'aria-pressed': String(filters.tags.has(tag.id)), dataset: { key: 't-' + tag.id }, onclick: () => toggle(filters.tags, tag.id),
          }, h('span', { class: 'tag-dot', style: `background:${tagColor(tag)}`, 'aria-hidden': 'true' }), tag.name))),
          filters.tags.size > 1 ? h('div', { class: 'segmented', role: 'group', 'aria-label': t('workouts.tagsMatch') },
            h('button', { type: 'button', 'aria-pressed': String(!filters.allTags), dataset: { key: 'any' }, onclick: () => change(() => { filters.allTags = false; }) }, t('workouts.anyTag')),
            h('button', { type: 'button', 'aria-pressed': String(filters.allTags), dataset: { key: 'all' }, onclick: () => change(() => { filters.allTags = true; }) }, t('workouts.allTags')),
          ) : null,
        ));
      }
      parts.push(h('label', { class: 'check' },
        h('input', { type: 'checkbox', checked: filters.note, dataset: { key: 'note' }, onchange: (e) => change(() => { filters.note = e.target.checked; }) }),
        t('workouts.withNote')));
    }
    body.replaceChildren(...parts);
    footer.replaceChildren(
      h('button', { type: 'button', class: 'btn btn-quiet', disabled: activeCount(data) === 0, onclick: () => change(resetFilters) }, t('workouts.reset')),
      h('button', { type: 'button', class: 'btn btn-primary', onclick: () => el.close() },
        data.shown ? t('workouts.show', { n: data.shown }) : t('workouts.showNone')),
    );
  }

  return {
    el,
    redraw,
    open(d) { data = d; draw(); el.showModal(); },
  };
}

// endregion

// region One workout

function workoutDetail(d, { back }) {
  const s = d.summary;
  const sub = [s.routine && s.title.kind === 'named' && s.routine !== titleText(s.title) ? s.routine : null, s.week ? t('workouts.week', { n: s.week }) : null].filter(Boolean);
  const tiles = [];
  const tile = (value, label) => h('div', { class: 'tile' }, h('strong', {}, value), h('span', { class: 'tile-label' }, label));
  if (s.durationMs) tiles.push(tile(f.duration(s.durationMs), t('workouts.duration')));
  if (s.volumeKg > 0) tiles.push(tile(f.volume(s.volumeKg), t('overview.volume')));
  if (s.sets) tiles.push(tile(String(s.sets), t('workouts.setsLabel')));
  if (s.cardioKm > 0) tiles.push(tile(f.km(s.cardioKm), t('workouts.distance')));
  if (d.heart && d.heart.avgBpm) tiles.push(tile(String(d.heart.avgBpm), t('workouts.avgBpm')));

  const journal = [];
  if (d.journalEnabled) {
    if (s.rating) journal.push(h('span', { class: 'stars big', 'aria-label': t('common.rating', { n: s.rating }) }, starsText(s.rating)));
    s.tags.forEach((tag) => journal.push(tagChip(tag)));
  }
  const journalCard = journal.length || d.note ? h('div', { class: 'journal' },
    journal.length ? h('div', { class: 'chip-row' }, journal) : null,
    d.note ? h('p', { class: 'pre' }, d.note) : null,
  ) : null;

  return h('article', { class: 'card workout-card', 'aria-labelledby': 'w-title' },
    back ? h('a', { class: 'back-link', href: '/workouts' }, icon('arrow_back'), t('nav.workouts')) : null,
    h('div', { class: 'workout-head' },
      h('div', { class: 'stack-xs' },
        h('p', { class: 'eyebrow' }, `${f.longDay(s.timestamp)} · ${f.time(s.timestamp)}`),
        h('h2', { id: 'w-title', class: 'workout-title', tabindex: '-1' }, titleText(s.title)),
        sub.length || s.isDeload ? h('p', { class: 'row-meta' }, sub.join(' · '), s.isDeload ? chip(t('common.deload'), 'chip-quiet') : null) : null,
      ),
      h('div', { class: 'head-actions' },
        canEdit() ? h('a', { class: 'btn btn-primary', href: `/workouts/${s.id}/edit` }, icon('edit'), t('wedit.edit')) : null,
        d.routineId ? h('a', { class: 'btn', href: `/routines/${d.routineId}` }, icon('notes'), t('workouts.openRoutine')) : null,
      ),
    ),
    tiles.length ? h('div', { class: 'tiles tiles-tight' }, tiles) : null,
    journalCard,
    d.heart ? heartCard(d.heart) : null,
    d.items.length ? h('div', { class: 'workout-items' }, d.items.map(item)) : h('p', { class: 'empty-inline' }, t('workouts.noSets')),
  );
}

function heartCard(hr) {
  const parts = [];
  if (hr.avgBpm) parts.push([t('workouts.bpmAvg'), `${hr.avgBpm}`]);
  if (hr.minBpm && hr.maxBpm) parts.push([t('workouts.bpmRange'), `${hr.minBpm}–${hr.maxBpm}`]);
  const kcal = hr.activeKcal || hr.totalKcal;
  if (kcal) parts.push([t(hr.activeKcal ? 'workouts.kcalActive' : 'workouts.kcalTotal'), f.num(kcal, 0)]);
  if (!parts.length) return null;
  return h('section', { class: 'heart', 'aria-label': t('workouts.heart') },
    h('span', { class: 'heart-icon', 'aria-hidden': 'true' }, icon('favorite')),
    parts.map(([label, value]) => h('div', { class: 'mini-stat' }, h('strong', {}, value), h('span', {}, label))),
  );
}

function item(it) {
  if (it.kind === 'cardio') {
    return h('section', { class: 'w-item', 'aria-label': it.cardioName },
      h('div', { class: 'w-ex-head' },
        it.cardioExerciseId ? h('a', { class: 'ex-name', href: `/exercises/${it.cardioExerciseId}` }, it.cardioName) : h('span', { class: 'ex-name' }, it.cardioName)),
      h('ol', { class: 'set-list' }, it.cardio.map((c, i) => h('li', { class: 'set-row' },
        h('span', { class: 'set-badge', 'aria-label': t('exercise.setN', { n: i + 1 }) }, String(i + 1)),
        h('span', { class: 'set-value' }, [c.km > 0 ? f.km(c.km) : null, c.seconds ? f.clock(c.seconds) : null].filter(Boolean).join(' · ') || '—'),
        h('span', { class: 'set-extra' }, c.rpe != null ? 'RPE ' + f.num(c.rpe, 1) : ''),
        c.note ? h('span', { class: 'set-note' }, c.note) : null,
      ))),
    );
  }
  const superset = it.supersetId && it.exercises.length > 1;
  return h('section', { class: 'w-item' + (superset ? ' w-superset' : '') },
    superset ? h('p', { class: 'superset-label' }, icon('link'), t('routines.superset')) : null,
    it.exercises.map(exercise),
  );
}

function exercise(e) {
  let working = 0;
  const lastEdit = e.edits[e.edits.length - 1];
  return h('div', { class: 'w-ex' },
    h('div', { class: 'w-ex-head' },
      h('a', { class: 'ex-name' + (e.isHidden ? ' hidden-ex' : ''), href: `/exercises/${e.exerciseId}` }, e.name),
      e.isHidden ? chip(t('workouts.hiddenExercise'), 'chip-quiet') : null,
    ),
    lastEdit ? h('details', { class: 'edits' },
      h('summary', {}, chip(t(lastEdit.scope === 'plan' ? 'workouts.editPlan' : 'workouts.editWorkout'), 'chip-good')),
      h('ol', { class: 'plain-list edit-list' }, e.edits.map((x) => h('li', {},
        h('p', { class: 'body-s' }, [
          t(x.kind === 'load' ? 'workouts.editKind_load' : 'workouts.editKind_program'),
          x.scope === 'plan' ? (x.week ? t('workouts.editPlanWeek', { n: x.week }) : t('workouts.editPlanUpdated')) : t('workouts.editThisWorkout'),
          f.time(x.at),
        ].join(' · ')),
        (x.lines.length ? x.lines : [x.after ? t('workouts.editAfter', { text: x.after }) : '']).map((line) => h('p', { class: 'edit-line' }, line)),
      ))),
    ) : null,
    h('ol', { class: 'set-list' }, e.sets.map((s) => {
      const badge = s.isWarmup ? t('exercise.warmupShort') : String(++working);
      const value = s.durationSeconds && !s.reps ? f.clock(s.durationSeconds)
        : s.weightKg > 0 ? `${f.weight(s.weightKg)} × ${s.reps}` : t('exercise.repsN', { n: s.reps });
      const extra = [];
      if (s.durationSeconds && s.reps) extra.push(f.clock(s.durationSeconds));
      if (s.rpe != null) extra.push('RPE ' + f.num(s.rpe, 1));
      extra.push(...s.badges);
      return h('li', { class: 'set-row' + (s.isWarmup ? ' warmup' : '') },
        h('span', { class: 'set-badge', 'aria-label': s.isWarmup ? t('exercise.warmup') : t('exercise.setN', { n: badge }) }, badge),
        h('span', { class: 'set-value' }, value),
        h('span', { class: 'set-extra' }, extra.join(' · ')),
        s.note ? h('span', { class: 'set-note' }, s.note) : null,
      );
    })),
  );
}

// endregion
