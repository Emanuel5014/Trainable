// Esercizi: the library with search and filters, and one exercise's records, progress chart and history.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { lineChart } from '../charts.js';
import { pageHead, loading, errorState, emptyState, titleText, chip, dateTile, equipmentName } from '../parts.js';
import { canEdit } from '../session.js';
import { navigate } from '../router.js';
import { openDialog, askText, showMessage } from '../dialog.js';

let cache = null;
const listState = { query: '', filter: 'all', category: null };

export async function renderExercises(main) {
  const head = pageHead({
    eyebrow: t('eyebrow.exercises'), title: t('nav.exercises'),
    actions: canEdit() ? h('button', { type: 'button', class: 'btn btn-primary', onclick: () => createExercise() }, icon('add'), t('exform.new')) : null,
  });
  main.replaceChildren(h('div', { class: 'page' }, head, loading()));
  try {
    cache = await api('/exercises');
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, head, errorState(e, () => renderExercises(main))));
    return;
  }
  const results = h('div', { class: 'card list-card' });
  const count = h('p', { class: 'body-s', role: 'status' });
  const search = h('input', {
    type: 'search', class: 'search-input', placeholder: t('exercises.search'), 'aria-label': t('exercises.search'),
    value: listState.query, oninput: () => { listState.query = search.value; draw(); },
  });
  const filters = ['all', 'recent', 'favorites', 'custom', 'hidden'].map((k) => h('button', {
    type: 'button', class: 'filter-chip', onclick: () => { listState.filter = k; draw(); }, dataset: { key: k },
  }, t('exercises.filter_' + k)));
  const categories = [...new Set(cache.map((e) => e.category))].sort((a, b) => a.localeCompare(b));
  const catSelect = h('select', { class: 'select', 'aria-label': t('exercises.category'), onchange: () => { listState.category = catSelect.value || null; draw(); } },
    h('option', { value: '' }, t('exercises.allCategories')),
    categories.map((c) => h('option', { value: c, selected: c === listState.category }, c)),
  );

  function draw() {
    const q = listState.query.trim().toLocaleLowerCase();
    let list = cache.filter((e) => (listState.filter === 'hidden' ? e.isHidden : !e.isHidden));
    if (listState.filter === 'favorites') list = list.filter((e) => e.isFavorite);
    if (listState.filter === 'custom') list = list.filter((e) => e.isCustom);
    if (listState.filter === 'recent') list = list.filter((e) => e.lastDone).sort((a, b) => b.lastDone - a.lastDone);
    if (listState.category) list = list.filter((e) => e.category === listState.category);
    if (q) list = list.filter((e) => e.name.toLocaleLowerCase().includes(q) || e.category.toLocaleLowerCase().includes(q));
    filters.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.key === listState.filter)));
    count.textContent = t('exercises.count', { n: list.length });
    results.replaceChildren(list.length
      ? h('ul', { class: 'plain-list' }, list.map((e) => h('li', {}, exerciseRow(e))))
      : h('p', { class: 'empty-inline' }, t('exercises.none')));
  }

  main.replaceChildren(h('div', { class: 'page' },
    head,
    h('div', { class: 'toolbar' }, search, catSelect),
    h('div', { class: 'chip-row', role: 'group', 'aria-label': t('exercises.filters') }, filters),
    count,
    results,
  ));
  draw();
}

function exerciseRow(e) {
  const meta = [e.category, equipmentName(e.equipment)].filter(Boolean).join(' · ');
  return h('a', { class: 'list-row', href: `/exercises/${e.id}` },
    h('span', { class: 'row-icon' + (e.isFavorite ? ' fav' : ''), 'aria-hidden': 'true' }, icon(e.isFavorite ? 'star' : 'fitness_center')),
    h('span', { class: 'row-main' }, h('strong', {}, e.name), h('span', { class: 'row-meta' }, meta)),
    e.lastDone ? h('span', { class: 'row-side' }, f.relativeDays(e.lastDone)) : null,
    e.isCustom ? chip(t('exercises.custom'), 'chip-quiet') : null,
    icon('chevron_right'),
  );
}

// region Detail

export async function renderExercise(main, { id }) {
  const back = { href: '/exercises', label: t('nav.exercises') };
  main.replaceChildren(h('div', { class: 'page' }, pageHead({ title: '', back }), loading()));
  let d;
  try {
    d = await api(`/exercises/${encodeURIComponent(id)}`);
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, pageHead({ title: t('nav.exercises'), back }), errorState(e, () => renderExercise(main, { id }))));
    return;
  }
  document.title = `${d.exercise.name} · Trainable`;
  const eyebrow = [d.exercise.category, equipmentName(d.exercise.equipment)].filter(Boolean).join(' · ');
  const panel = h('div', { class: 'tab-panel', role: 'tabpanel' });
  const tabs = ['summary', 'history'].map((k) => h('button', {
    type: 'button', role: 'tab', id: 'tab-' + k, onclick: () => show(k), dataset: { key: k },
  }, t('exercise.tab_' + k)));
  function show(k) {
    tabs.forEach((b) => { const on = b.dataset.key === k; b.setAttribute('aria-selected', String(on)); b.tabIndex = on ? 0 : -1; });
    panel.setAttribute('aria-labelledby', 'tab-' + k);
    panel.replaceChildren(...(k === 'summary' ? summary(d) : history(d)));
  }
  main.replaceChildren(h('div', { class: 'page' },
    pageHead({ eyebrow, title: d.exercise.name, back, actions: detailActions(d, () => renderExercise(main, { id })) }),
    d.sessionCount === 0
      ? emptyState('fitness_center', t('exercise.neverTitle'), t('exercise.neverText'))
      : h('div', { class: 'stack-l' },
        h('div', { class: 'segmented tabs', role: 'tablist', 'aria-label': t('exercise.views') }, tabs),
        panel,
      ),
    setupCard(d, () => renderExercise(main, { id })),
  ));
  if (d.sessionCount) show('summary');
}

function summary(d) {
  const r = d.records;
  const tiles = [];
  const tile = (label, value, sub) => h('div', { class: 'tile' }, h('span', { class: 'tile-label' }, label), h('strong', {}, value), sub ? h('span', { class: 'tile-sub' }, sub) : null);
  const when = (rec) => rec ? f.date(rec.timestamp) : '';
  if (d.kind === 'CARDIO') {
    if (r.FARTHEST) tiles.push(tile(t('exercise.farthest'), f.km(r.FARTHEST.value), when(r.FARTHEST)));
    if (r.LONGEST) tiles.push(tile(t('exercise.longest'), f.clock(r.LONGEST.value), when(r.LONGEST)));
    if (r.BEST_SPEED) tiles.push(tile(t('exercise.bestSpeed'), `${f.num(r.BEST_SPEED.value, 1)} km/h`, when(r.BEST_SPEED)));
  } else {
    if (r.BEST_E1RM) tiles.push(tile(t('exercise.e1rm'), f.weight(r.BEST_E1RM.value), when(r.BEST_E1RM)));
    if (r.HEAVIEST) tiles.push(tile(t('exercise.heaviest'), `${f.weightValue(r.HEAVIEST.value)} × ${r.HEAVIEST.reps}`, when(r.HEAVIEST)));
    if (r.BEST_VOLUME) tiles.push(tile(t('exercise.bestVolume'), f.volume(r.BEST_VOLUME.value), when(r.BEST_VOLUME)));
    if (r.MOST_REPS_IN_SET) tiles.push(tile(t('exercise.mostRepsSet'), String(r.MOST_REPS_IN_SET.value), when(r.MOST_REPS_IN_SET)));
    if (r.MOST_REPS_IN_SESSION) tiles.push(tile(t('exercise.mostRepsSession'), String(r.MOST_REPS_IN_SESSION.value), when(r.MOST_REPS_IN_SESSION)));
    if (r.LONGEST_HOLD) tiles.push(tile(t('exercise.longestHold'), f.clock(r.LONGEST_HOLD.value), when(r.LONGEST_HOLD)));
  }
  tiles.push(tile(t('exercise.sessions'), String(d.sessionCount), d.lastTimestamp ? t('exercise.lastTime', { when: f.relativeDays(d.lastTimestamp) }) : null));
  const out = [h('div', { class: 'tiles' }, tiles)];
  if (Object.keys(d.chart).length) out.push(progress(d));
  if (d.kind === 'STRENGTH') {
    const rms = repMaxes(d.performances);
    if (rms.length) out.push(h('section', { class: 'card stack', 'aria-labelledby': 'rm-title' },
      h('h2', { id: 'rm-title', class: 'card-eyebrow' }, t('exercise.repMaxes')),
      h('div', { class: 'rm-grid' }, rms.map((x) => h('div', { class: 'rm' },
        h('span', { class: 'rm-n' }, `${x.reps}RM`), h('strong', {}, f.weight(x.weightKg)), h('span', { class: 'tile-sub' }, f.date(x.timestamp))))),
      h('p', { class: 'body-s' }, t('exercise.repMaxesNote')),
    ));
  }
  return out;
}

/** Heaviest weight lifted for at least N reps (working sets, deload workouts and sets in parts left out). */
function repMaxes(performances) {
  const best = new Map();
  for (const p of performances) {
    if (p.isDeload) continue;
    for (const s of p.sets) {
      if (s.isWarmup || s.inParts || s.durationSeconds || s.reps < 1 || s.weightKg <= 0) continue;
      for (const n of [1, 2, 3, 5, 8, 10, 12]) {
        if (s.reps >= n && (!best.has(n) || s.weightKg > best.get(n).weightKg)) best.set(n, { reps: n, weightKg: s.weightKg, timestamp: p.timestamp });
      }
    }
  }
  return [...best.values()].sort((a, b) => a.reps - b.reps);
}

const PERIODS = [['3m', 92], ['6m', 183], ['1y', 366], ['all', null]];

function progress(d) {
  const metrics = ['E1RM', 'TOP_WEIGHT', 'VOLUME'].filter((m) => d.chart[m]);
  let metric = metrics[0];
  let period = '6m';
  const body = h('div', {});
  const metricBtns = metrics.map((m) => h('button', { type: 'button', class: 'filter-chip', onclick: () => { metric = m; draw(); }, dataset: { key: m } }, t('exercise.metric_' + m)));
  const periodBtns = PERIODS.map(([k]) => h('button', { type: 'button', class: 'filter-chip', onclick: () => { period = k; draw(); }, dataset: { key: k } }, t('period.' + k)));
  const deloads = d.performances.filter((p) => p.isDeload).map((p) => ({ from: p.timestamp - 43200000, to: p.timestamp + 43200000 }));
  function draw() {
    metricBtns.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.key === metric)));
    periodBtns.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.key === period)));
    const days = PERIODS.find(([k]) => k === period)[1];
    const from = days ? Date.now() - days * 86400000 : 0;
    const pts = d.chart[metric].filter((p) => p.t >= from);
    const fmt = metric === 'VOLUME' ? (v) => f.volume(v) : (v) => f.weight(v, { max: 0 });
    if (pts.length < 2) {
      body.replaceChildren(h('p', { class: 'empty-inline' }, t('exercise.chartFew')));
      return;
    }
    const first = pts[0].v, last = pts[pts.length - 1].v;
    const label = t('exercise.chartLabel', { metric: t('exercise.metric_' + metric), from: fmt(first), to: fmt(last), n: pts.length });
    body.replaceChildren(
      lineChart(pts, { label, format: fmt, dateFormat: (ts) => f.date(ts, { month: 'short', year: '2-digit' }), bands: deloads }),
      h('p', { class: 'body-s' }, label),
    );
  }
  draw();
  return h('section', { class: 'card stack', 'aria-labelledby': 'chart-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'chart-title', class: 'card-eyebrow' }, t('exercise.progress')),
      h('div', { class: 'chip-row' }, periodBtns),
    ),
    metrics.length > 1 ? h('div', { class: 'chip-row', role: 'group', 'aria-label': t('exercise.metric') }, metricBtns) : null,
    body,
  );
}

function history(d) {
  const months = [];
  for (const p of d.performances) {
    const key = f.monthYear(p.timestamp);
    const last = months[months.length - 1];
    if (!last || last.key !== key) months.push({ key, items: [p] }); else last.items.push(p);
  }
  return months.map((m) => h('section', { class: 'stack', 'aria-label': m.key },
    h('div', { class: 'month-head' }, h('h2', { class: 'card-eyebrow' }, m.key), h('span', { class: 'body-s' }, t('exercise.sessionsN', { n: m.items.length }))),
    h('div', { class: 'stack' }, m.items.map((p) => performance(p, d.kind))),
  ));
}

function performance(p, kind) {
  const chips = [];
  if (p.isDeload) chips.push(chip(t('common.deload'), 'chip-quiet'));
  if (p.trend) chips.push(chip(t('exercise.trend_' + p.trend), p.trend === 'up' ? 'chip-good' : 'chip-quiet'));
  if (p.records.length) chips.push(chip(t('exercise.record'), 'chip-tonal'));
  const head = h('div', { class: 'perf-head' },
    dateTile(p.timestamp),
    h('span', { class: 'row-main' }, h('a', { class: 'ex-name', href: `/workouts/${p.sessionId}` }, titleText(p.title)), h('span', { class: 'row-meta' }, f.date(p.timestamp, { weekday: 'long', day: 'numeric', month: 'long' }))),
    chips.length ? h('span', { class: 'row-tags' }, chips) : null,
  );
  if (kind === 'CARDIO') {
    return h('article', { class: 'card perf' }, head,
      h('p', { class: 'set-line' }, [p.cardioKm ? f.km(p.cardioKm) : null, p.cardioSeconds ? f.clock(p.cardioSeconds) : null].filter(Boolean).join(' · ')));
  }
  let working = 0;
  return h('article', { class: 'card perf' }, head,
    h('ol', { class: 'set-list' }, p.sets.map((s) => {
      const badge = s.isWarmup ? t('exercise.warmupShort') : String(++working);
      const value = s.durationSeconds && !s.reps ? f.clock(s.durationSeconds)
        : s.weightKg > 0 ? `${f.weight(s.weightKg)} × ${s.reps}` : t('exercise.repsN', { n: s.reps });
      const extra = [];
      if (s.durationSeconds && s.reps) extra.push(f.clock(s.durationSeconds));
      if (s.rpe != null) extra.push('RPE ' + f.num(s.rpe, 1));
      if (s.assistedReps) extra.push(t('exercise.assisted', { n: s.assistedReps }));
      if (s.partialReps) extra.push(t('exercise.partials', { n: s.partialReps }));
      if (s.inParts) extra.push(t('exercise.inParts'));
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

// region Changes (browsers that can edit)

let formOptions = null;
const options = async () => formOptions || (formOptions = await api('/exercise-form'));

/** The star and the edit button of an exercise, for a browser that can edit. */
function detailActions(d, refresh) {
  if (!canEdit()) return null;
  const fav = d.exercise.isFavorite;
  return [
    d.canFavorite ? h('button', {
      type: 'button', class: 'btn star-toggle' + (fav ? ' on' : ''), 'aria-pressed': String(fav),
      onclick: async () => {
        try { await api(`/exercises/${d.exercise.id}/favorite`, { method: 'POST', body: { favorite: !fav } }); cache = null; refresh(); }
        catch { showMessage({ title: t('error.generic'), text: t('error.genericText') }); }
      },
    }, icon('star'), t(fav ? 'exform.favoriteOn' : 'exform.favorite')) : null,
    d.canEdit && d.form ? h('button', { type: 'button', class: 'btn btn-primary', onclick: () => editExercise(d, refresh) }, icon('edit'), t('editor.edit')) : null,
  ];
}

/** The machine setup: the exercise's own and that of each cable or machine it is done on, each changed on its own. */
function setupCard(d, refresh) {
  const editable = canEdit() && d.canFavorite;
  const pieces = d.pieces || [];
  if (!d.setupNote && !pieces.some((p) => p.setupNote) && !editable) return null;
  const edit = (label, value, equipmentId) => editable ? h('button', {
    type: 'button', class: 'btn btn-quiet', 'aria-label': t('exform.editSetupOf', { name: label }),
    onclick: async () => {
      const text = await askText({ title: t('exercise.setup'), label, value: value || '', multiline: true, allowEmpty: true, maxlength: 2000, ok: t('exform.save'), hint: t('exform.setupHint') });
      if (text === null) return;
      try { await api(`/exercises/${d.exercise.id}/setup`, { method: 'PUT', body: { text, equipmentId } }); refresh(); }
      catch { showMessage({ title: t('error.generic'), text: t('error.genericText') }); }
    },
  }, icon('edit'), t('editor.edit')) : null;
  const row = (label, value, equipmentId) => h('div', { class: 'setup-row' },
    h('div', { class: 'stack-xs' }, h('strong', {}, label), h('p', { class: value ? 'pre' : 'body-s' }, value || t('exform.noSetup'))),
    edit(label, value, equipmentId));
  return h('section', { class: 'card stack', 'aria-labelledby': 'ex-setup' },
    h('h2', { id: 'ex-setup', class: 'card-eyebrow' }, t('exercise.setup')),
    row(pieces.length ? t('exform.setupGeneral') : d.exercise.name, d.setupNote, null),
    pieces.map((p) => row(p.name, p.setupNote, p.id)),
  );
}

/** The exercise form: name, category, muscles (up to the app's limit), equipment, description. Resolves with it or null. */
async function exerciseForm({ title, ok, initial, error }) {
  const o = await options();
  const v = { name: '', category: '', description: '', muscles: [], equipment: null, ...initial };
  const name = h('input', { id: 'exf-name', class: 'text-field', value: v.name, maxlength: '100', autocomplete: 'off' });
  const category = h('select', { id: 'exf-category', class: 'select' },
    h('option', { value: '' }, t('exform.chooseCategory')),
    o.categories.map((c) => h('option', { value: c.key, selected: c.key === v.category }, c.label)));
  const equipment = h('select', { id: 'exf-equipment', class: 'select' },
    h('option', { value: '' }, t('exform.noEquipment')),
    o.equipment.map((e) => h('option', { value: e.key, selected: e.key === v.equipment }, e.label)));
  const chosen = new Set(v.muscles);
  const boxes = [];
  const sync = () => boxes.forEach((b) => { b.disabled = !b.checked && chosen.size >= o.maxMuscles; });
  const muscles = h('fieldset', { class: 'field' },
    h('legend', { class: 'field-label' }, t('exform.muscles', { n: o.maxMuscles })),
    o.muscleGroups.map((g) => h('div', { class: 'muscle-group' },
      h('span', { class: 'body-s' }, g.label),
      h('div', { class: 'chip-row' }, g.muscles.map((m) => {
        const box = h('input', { type: 'checkbox', value: m.key, checked: chosen.has(m.key), onchange: (e) => { if (e.target.checked) chosen.add(m.key); else chosen.delete(m.key); sync(); } });
        boxes.push(box);
        return h('label', { class: 'check-chip' }, box, m.label);
      })),
    )),
  );
  sync();
  const description = h('textarea', { id: 'exf-desc', class: 'editor-note', rows: '3', maxlength: '2000' }, v.description || '');
  const field = (id, label, input) => h('div', { class: 'field' }, h('label', { class: 'field-label', for: id }, label), input);
  return openDialog({
    title, ok, initialFocus: '#exf-name',
    content: h('div', { class: 'stack' },
      error ? h('p', { class: 'form-error', role: 'alert' }, error) : null,
      field('exf-name', t('exform.name'), name),
      field('exf-category', t('exercises.category'), category),
      muscles,
      field('exf-equipment', t('exform.equipment'), equipment),
      field('exf-desc', t('exform.description'), description),
    ),
    result: () => {
      name.removeAttribute('aria-invalid');
      category.removeAttribute('aria-invalid');
      if (!name.value.trim()) { name.setAttribute('aria-invalid', 'true'); name.focus(); return undefined; }
      if (!category.value) { category.setAttribute('aria-invalid', 'true'); category.focus(); return undefined; }
      return { name: name.value.trim(), category: category.value, description: description.value.trim() || null, muscles: [...chosen], equipment: equipment.value || null };
    },
  });
}

const REFUSED = { taken: 'exform.taken', has_cardio: 'exform.hasCardio', has_sets: 'exform.hasSets', not_allowed: 'exform.notAllowed', invalid: 'editor.fixFields' };

/** Sends the form until the phone takes it or the user gives up; the answer's data, or null. */
async function submit(path, method, start, title, ok) {
  let initial = start, error = null;
  for (;;) {
    const form = await exerciseForm({ title, ok, initial, error });
    if (!form) return null;
    let res;
    try { res = await api(path, { method, body: form }); }
    catch (e) { res = e.data || { state: 'error' }; }
    if (res.state === 'saved') return res;
    initial = form;
    error = t(REFUSED[res.state] || 'error.genericText');
  }
}

async function createExercise() {
  const res = await submit('/exercises', 'POST', {}, t('exform.new'), t('exform.create'));
  if (!res) return;
  cache = null;
  navigate(`/exercises/${res.id}`);
}

async function editExercise(d, refresh) {
  const res = await submit(`/exercises/${d.exercise.id}`, 'PUT', d.form, t('exform.edit'), t('exform.save'));
  if (!res) return;
  cache = null;
  refresh();
}

// endregion
