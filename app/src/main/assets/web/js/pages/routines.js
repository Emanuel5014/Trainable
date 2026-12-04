// Schede: routines by group, archived apart, and one routine with its exercises week by week (read only for now).

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, emptyState, sessionRow, groupColor, chip, equipmentName } from '../parts.js';
import { canEdit } from '../session.js';
import { newRoutine } from './editor.js';
import { confirmDialog, showMessage } from '../dialog.js';

export async function renderRoutines(main) {
  const head = pageHead({
    eyebrow: t('eyebrow.routines'),
    title: t('nav.routines'),
    actions: canEdit() ? h('button', { type: 'button', class: 'btn btn-primary', onclick: () => newRoutine().catch(() => showMessage({ title: t('error.generic'), text: t('error.genericText') })) }, icon('add'), t('editor.newRoutine')) : null,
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
  const byGroup = new Map();
  for (const r of data.routines) {
    const key = r.groupId ?? 'none';
    if (!byGroup.has(key)) byGroup.set(key, []);
    byGroup.get(key).push(r);
  }
  const sections = [];
  for (const g of data.groups) {
    const list = byGroup.get(g.id);
    if (list && list.length) sections.push(groupSection(g, list));
  }
  if (byGroup.get('none')) sections.push(groupSection(null, byGroup.get('none')));
  main.replaceChildren(h('div', { class: 'page' },
    head,
    h('div', { class: 'routine-groups' }, sections),
    data.archived.length ? h('details', { class: 'card archived' },
      h('summary', {}, t('routines.archived', { n: data.archived.length })),
      h('ul', { class: 'plain-list' }, data.archived.map((r, i) => h('li', {}, routineRow(r, i, null)))),
    ) : null,
  ));
}

function groupSection(group, list) {
  return h('section', { class: 'card group-card', 'aria-label': group ? group.name : t('routines.noGroup') },
    group ? h('div', { class: 'group-head' },
      h('span', { class: 'group-dot', style: `background:${groupColor(group)}`, 'aria-hidden': 'true' }),
      h('h2', { class: 'group-name' }, group.name),
    ) : (list.length ? null : null),
    h('ul', { class: 'plain-list' }, list.map((r, i) => h('li', {}, routineRow(r, i, group)))),
  );
}

function routineRow(r, index, group) {
  const meta = [t('routines.exercisesN', { n: r.exerciseCount })];
  if (r.weeksCount > 1) meta.push(`W${r.currentWeek}/${r.weeksCount}`);
  meta.push(r.lastDone ? t('routines.lastDone', { when: f.relativeDays(r.lastDone) }) : t('routines.never'));
  return h('a', { class: 'list-row', href: `/routines/${r.id}` },
    h('span', { class: 'cover', style: `background:${groupColor(group)}`, 'aria-hidden': 'true' }, String(index + 1)),
    h('span', { class: 'row-main' }, h('strong', {}, r.name), h('span', { class: 'row-meta' }, meta.join(' · '))),
    icon('chevron_right'),
  );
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
      eyebrow: d.group ? d.group.name : t('eyebrow.routines'),
      title: r.name,
      back,
      actions: canEdit() ? [
        h('a', { class: 'btn btn-primary', href: `/routines/${r.id}/edit` }, icon('edit'), t('editor.edit')),
        h('button', {
          type: 'button', class: 'btn',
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
