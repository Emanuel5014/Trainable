// Schede: routines by group, archived apart, and one routine with its exercises week by week (read only for now).

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, emptyState, sessionRow, groupColor, groupInk, positionCover, chip, equipmentName } from '../parts.js';
import { openViewer } from '../viewer.js';
import { canEdit } from '../session.js';
import { newRoutine } from './editor.js';
import { confirmDialog, showMessage } from '../dialog.js';

const TAB_KEY = 'trainable.routinesTab';
const FOLD_KEY = 'trainable.routinesFolded';
export const routinePhotoUrl = (id, index) => `/api/v2/routines/${id}/photos/${index}`;

export async function renderRoutines(main) {
  const head = pageHead({
    eyebrow: t('eyebrow.routines'),
    title: t('nav.routines'),
    actions: canEdit() ? h('m3e-button', { variant: 'filled', onclick: () => newRoutine().catch(() => showMessage({ title: t('error.generic'), text: t('error.genericText') })) }, icon('add'), t('editor.newRoutine')) : null,
  });
  main.replaceChildren(h('div', { class: 'page' }, head, loading()));
  let data;
  try {
    data = await api('/routines');
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, head, errorState(e, () => renderRoutines(main))));
    return;
  }
  if (!data.routines.length && !data.archived.length) {
    main.replaceChildren(h('div', { class: 'page' }, head, emptyState('notes', t('routines.emptyTitle'), t('routines.emptyText'))));
    return;
  }

  let tab = sessionStorage.getItem(TAB_KEY) === 'archived' && data.archived.length ? 'archived' : 'active';
  if (!data.routines.length) tab = 'archived';
  const body = h('div', { class: 'routine-groups' });
  const tabs = ['active', 'archived'].map((key) => h('button', {
    type: 'button', dataset: { tab: key },
    disabled: key === 'archived' ? !data.archived.length : !data.routines.length,
    onclick: () => { tab = key; sessionStorage.setItem(TAB_KEY, key); draw(); },
  }, t(key === 'active' ? 'routines.tabActive' : 'routines.tabArchived', { n: (key === 'active' ? data.routines : data.archived).length })));

  function draw() {
    tabs.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.tab === tab)));
    const archived = tab === 'archived';
    body.replaceChildren(...routineSections(data, archived ? data.archived : data.routines, archived));
  }

  main.replaceChildren(h('div', { class: 'page' },
    head,
    data.archived.length ? h('div', { class: 'segmented routine-tabs', role: 'group', 'aria-label': t('nav.routines') }, tabs) : null,
    body,
  ));
  draw();
}

/** The routines of one tab as the app lists them: one section per group in the group order, then the ungrouped. */
function routineSections(data, list, archived) {
  const grouped = data.groups.length > 0;
  if (!grouped) return [h('section', { class: 'routine-section' }, routineList(list, null, false))];
  const byGroup = new Map();
  for (const r of list) {
    const key = data.groups.some((g) => g.id === r.groupId) ? r.groupId : 'none';
    if (!byGroup.has(key)) byGroup.set(key, []);
    byGroup.get(key).push(r);
  }
  const folded = new Set(JSON.parse(sessionStorage.getItem(FOLD_KEY + (archived ? '.a' : '')) || 'null') ?? (archived ? data.groups.map((g) => g.id).concat('none') : []));
  const remember = () => sessionStorage.setItem(FOLD_KEY + (archived ? '.a' : ''), JSON.stringify([...folded]));
  const sections = [];
  for (const g of [...data.groups, null]) {
    const plans = byGroup.get(g ? g.id : 'none');
    if (!plans || !plans.length) continue;
    const key = g ? g.id : 'none';
    sections.push(groupSection(g, plans, archived, !folded.has(key), (open) => {
      if (open) folded.delete(key); else folded.add(key);
      remember();
    }));
  }
  return sections;
}

function groupSection(group, plans, archived, open, onToggle) {
  const count = t('routines.groupCount', { n: plans.length });
  let subtitle = count;
  if (group) {
    const start = Math.min(...plans.map((p) => p.startDate || Date.now()));
    if (archived) {
      const end = Math.max(start, ...plans.map((p) => p.lastDone || 0));
      subtitle = monthRange(start, end) + ' · ' + count;
    } else {
      subtitle = count + ' · ' + t('routines.groupSince', { when: monthYear(start) });
    }
  }
  const title = group ? group.name : t('routines.noGroup');
  const details = h('details', { class: 'routine-group' + (group ? '' : ' no-group'), open, style: `--cover:${group ? groupColor(group) : 'var(--c-surface-container-highest)'};--cover-ink:${group ? groupInk(group) : 'var(--c-on-surface-variant)'}` },
    h('summary', { class: 'group-head' },
      h('span', { class: 'group-swatch' + (group ? '' : ' none'), 'aria-hidden': 'true' }),
      h('span', { class: 'group-text' },
        h('strong', { class: 'group-name' }, title),
        h('span', { class: 'group-sub' }, subtitle),
        h('span', { class: 'group-names' }, plans.map((p) => p.name).join(' · ')),
      ),
      h('span', { class: 'group-stack', 'aria-hidden': 'true' }, plans.slice(0, 3).map((p, i) => h('span', {}, String(i + 1)))),
      h('span', { class: 'group-fold', 'aria-hidden': 'true' }, icon('expand_more')),
    ),
    routineList(plans, group, true),
  );
  details.addEventListener('toggle', () => onToggle(details.open));
  return h('section', { class: 'routine-section', 'aria-label': title }, details);
}

function routineList(plans, group, grouped) {
  return h('ul', { class: 'routine-rows' }, plans.map((r, i) => h('li', {}, routineRow(r, i, group, grouped))));
}

function routineRow(r, index, group, grouped) {
  const meta = [t('routines.exercisesN', { n: r.exerciseCount })];
  if (r.weeksCount > 1) meta.push(`W${r.currentWeek}/${r.weeksCount}`);
  meta.push(r.lastDone ? t('routines.lastDone', { when: f.relativeDays(r.lastDone) }) : t('routines.never'));
  const [bg, ink] = grouped ? [group ? groupColor(group) : 'var(--c-surface-container-highest)', group ? groupInk(group) : 'var(--c-on-surface-variant)'] : positionCover(index);
  return h('a', { class: 'routine-row', href: `/routines/${r.id}` },
    h('span', { class: 'routine-cover', style: `background:${bg};color:${ink}`, 'aria-hidden': 'true' },
      h('span', { class: 'cover-shape' }),
      h('span', { class: 'cover-num' }, String(index + 1)),
      r.photos ? h('img', { src: routinePhotoUrl(r.id, 0), alt: '', loading: 'lazy', decoding: 'async', onerror: (e) => e.target.remove() }) : null,
    ),
    h('span', { class: 'row-main' },
      h('strong', {}, r.name),
      h('span', { class: 'row-meta' }, meta.join(' · ')),
      r.photos ? h('span', { class: 'row-meta photo-count' }, icon('image'), t('body.photosN', { n: r.photos })) : null,
    ),
    icon('chevron_right'),
  );
}

const monthYear = (ms) => new Intl.DateTimeFormat(document.documentElement.lang || undefined, { month: 'short', year: 'numeric' }).format(ms);

/** "nov 2026", "apr – giu 2026" or "nov 2025 – mar 2026", as the app's formatMonthRange. */
function monthRange(start, end) {
  const a = new Date(start), b = new Date(end);
  const lang = document.documentElement.lang || undefined;
  const month = (d) => new Intl.DateTimeFormat(lang, { month: 'short' }).format(d);
  if (a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth()) return monthYear(start);
  if (a.getFullYear() === b.getFullYear()) return `${month(a)} – ${month(b)} ${b.getFullYear()}`;
  return `${monthYear(start)} – ${monthYear(end)}`;
}

export async function renderRoutine(main, { id }) {
  const back = { href: '/routines', label: t('nav.routines') };
  main.replaceChildren(h('div', { class: 'page' }, pageHead({ title: '', back }), loading()));
  let d;
  try {
    d = await api(`/routines/${encodeURIComponent(id)}`);
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, pageHead({ title: t('nav.routines'), back }), errorState(e, () => renderRoutine(main, { id }))));
    return;
  }
  const r = d.routine;
  document.title = `${r.name} · Trainable`;
  const weeks = r.weeksCount > 1 && d.exercises.some((e) => Object.keys(e.weeks).length);
  let week = r.currentWeek;
  const table = h('div', {});
  const weekBtns = weeks ? Array.from({ length: r.weeksCount }, (_, i) => h('button', {
    type: 'button', onclick: () => { week = i + 1; draw(); }, dataset: { week: String(i + 1) },
  }, 'W' + (i + 1))) : [];

  function draw() {
    weekBtns.forEach((b) => b.setAttribute('aria-pressed', String(Number(b.dataset.week) === week)));
    table.replaceChildren(exerciseTable(d.exercises, weeks ? week : null));
  }

  const tile = (label, value) => h('div', { class: 'tile' }, h('span', { class: 'tile-label' }, label), h('strong', {}, value));
  main.replaceChildren(h('div', { class: 'page' },
    pageHead({
      eyebrow: d.group ? h('span', { class: 'group-eyebrow' }, h('span', { class: 'group-swatch', style: `--cover:${groupColor(d.group)}`, 'aria-hidden': 'true' }), d.group.name) : t('eyebrow.routines'),
      title: r.name,
      back,
      actions: canEdit() ? [
        h('m3e-button', { variant: 'filled', href: `/routines/${r.id}/edit` }, icon('edit'), t('editor.edit')),
        h('m3e-button', {
          variant: 'tonal',
          onclick: async () => {
            if (r.isActive && !(await confirmDialog({ title: t('editor.archive'), text: t('editor.archiveConfirm', { name: r.name }), ok: t('editor.archive') }))) return;
            try {
              await api(`/routines/${r.id}/archive`, { method: 'POST', body: { archived: r.isActive } });
              renderRoutine(main, { id });
            } catch { showMessage({ title: t('error.generic'), text: t('error.genericText') }); }
          },
        }, t(r.isActive ? 'editor.archive' : 'editor.unarchive')),
      ] : null,
    }),
    r.note ? h('p', { class: 'card note pre' }, r.note) : null,
    r.photos ? photosCard(r) : null,
    h('div', { class: 'tiles' },
      tile(t('routines.exercises'), String(d.exercises.length)),
      tile(t('routines.estimatedTime'), d.estimatedMinutes ? f.duration(d.estimatedMinutes * 60000) : '—'),
      tile(t('routines.estimatedVolume'), d.estimatedVolumeKg ? f.volume(d.estimatedVolumeKg) : '—'),
      tile(t('routines.last'), r.lastDone ? f.relativeDays(r.lastDone) : t('routines.never')),
    ),
    weeks ? h('div', { class: 'week-bar' },
      h('div', { class: 'segmented', role: 'group', 'aria-label': t('routines.programWeek') }, weekBtns),
      h('span', { class: 'body-s' }, t('routines.currentWeek', { n: r.currentWeek })),
    ) : null,
    h('section', { class: 'card list-card', 'aria-label': t('routines.exercises') }, table),
    d.recent.length ? h('section', { class: 'card stack', 'aria-labelledby': 'rr-title' },
      h('h2', { id: 'rr-title', class: 'card-eyebrow' }, t('routines.recent')),
      h('div', { class: 'plain-list' }, d.recent.map((s) => sessionRow(s, { href: `/workouts/${s.id}` }))),
    ) : null,
  ));
  draw();
}

function target(e) {
  if (e.type === 'cardio') {
    return [e.durationSeconds ? f.clock(e.durationSeconds) : null, e.distanceKm ? f.km(e.distanceKm) : null].filter(Boolean).join(' · ') || t('routines.cardio');
  }
  const base = e.durationSeconds && e.type !== 'strength' ? `${e.sets} × ${f.clock(e.durationSeconds)}` : `${e.sets} × ${e.reps}`;
  return base;
}

function exerciseTable(exercises, week) {
  return h('ol', { class: 'routine-list' }, exercises.map((e, i) => {
    const excluded = week != null && e.excludedWeeks.includes(week);
    const program = week != null ? e.weeks[week] : null;
    const next = exercises[i + 1], prev = exercises[i - 1];
    const inSuperset = e.supersetId && ((next && next.supersetId === e.supersetId) || (prev && prev.supersetId === e.supersetId));
    const facts = [];
    facts.push(h('span', { class: 'fact' }, h('span', { class: 'visually-hidden' }, t('routines.target') + ': '), program || target(e)));
    if (e.restSeconds) facts.push(h('span', { class: 'fact' }, icon('history'), h('span', { class: 'visually-hidden' }, t('routines.rest') + ': '), f.clock(e.restSeconds)));
    if (e.weightPresetKg) facts.push(h('span', { class: 'fact' }, t('routines.startWeight', { w: f.weight(e.weightPresetKg) })));
    return h('li', { class: 'routine-ex' + (excluded ? ' excluded' : '') + (inSuperset ? ' superset' : '') },
      h('span', { class: 'ex-num', 'aria-hidden': 'true' }, String(i + 1)),
      h('span', { class: 'row-main' },
        h('a', { href: `/exercises/${e.exerciseId}`, class: 'ex-name' }, e.name),
        h('span', { class: 'row-meta' }, [e.category, equipmentName(e.equipment), inSuperset ? t('routines.superset') : null].filter(Boolean).join(' · ')),
      ),
      excluded ? chip(t('routines.excluded'), 'chip-quiet') : h('span', { class: 'facts' }, facts),
    );
  }));
}

/** The routine's photos (a sheet from the gym, a scan...): thumbnails that open the viewer. */
function photosCard(r) {
  const urls = Array.from({ length: r.photos }, (_, i) => routinePhotoUrl(r.id, i));
  const alt = (i) => t('routines.photoAlt', { n: i + 1, name: r.name });
  return h('section', { class: 'card stack', 'aria-labelledby': 'rp-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'rp-title', class: 'card-eyebrow' }, t('routines.photos')),
      h('span', { class: 'body-s' }, t('body.photosN', { n: r.photos })),
    ),
    h('div', { class: 'routine-photos' }, urls.map((u, i) => h('button', {
      type: 'button', class: 'routine-photo', 'aria-label': t('routines.openPhoto', { n: i + 1 }),
      onclick: () => openViewer(urls, i, { title: r.name, alt }),
    }, h('img', { src: u, alt: alt(i), loading: 'lazy', decoding: 'async', onerror: (e) => e.target.parentElement.classList.add('broken') })))),
  );
}
