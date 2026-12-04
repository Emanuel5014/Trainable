// Statistiche: one period at a time (1 month to all), against the period of the same length before it. Workouts,
// volume, weekly goal and new records, volume by week, by muscle group and by routine, body weight, and the
// exercises trained most with their estimated 1RM.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { lineChart, barChart, sparkline } from '../charts.js';
import { loading, errorState, groupColor, groupInk, positionCover, chip } from '../parts.js';

const PERIODS = ['1m', '3m', '6m', '1y', 'all'];
let period = '3m';

export async function renderAnalytics(main) {
  const picker = h('div', { class: 'segmented period-picker', role: 'group', 'aria-label': t('analytics.period') },
    PERIODS.map((p) => h('button', { type: 'button', dataset: { key: p }, onclick: () => { period = p; load(); } }, t('analytics.p_' + p))));
  const eyebrow = h('p', { class: 'eyebrow' }, t('eyebrow.analytics'));
  const head = h('header', { class: 'page-head' },
    h('div', {}, eyebrow, h('h1', { class: 'screen-title', tabindex: '-1' }, t('nav.analytics'))),
    picker,
  );
  const body = h('div', { class: 'stack-xl' });
  main.replaceChildren(h('div', { class: 'page' }, head, body));

  async function load() {
    picker.querySelectorAll('button').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.key === period)));
    body.replaceChildren(loading());
    const asked = period;
    let d;
    try {
      d = await api('/analytics?period=' + asked);
    } catch (e) {
      body.replaceChildren(errorState(e, load));
      return;
    }
    if (asked !== period || !body.isConnected) return;
    eyebrow.textContent = `${f.date(d.from, { day: 'numeric', month: 'short', year: 'numeric' })} – ${f.date(d.to, { day: 'numeric', month: 'short', year: 'numeric' })}`;
    body.replaceChildren(...content(d));
  }
  await load();
}

function delta(current, previous) {
  if (previous == null || previous === 0) return null;
  return Math.round(((current - previous) / previous) * 100);
}

function deltaText(pct) { return (pct > 0 ? '+' : pct < 0 ? '−' : '±') + Math.abs(pct) + '%'; }

// The page in sections, each with its own heading: the summary tiles, volume, the main exercises, the routines by
// group, body weight and the comparison table.
function content(d) {
  const c = d.current, p = d.previous;
  const out = [];
  out.push(section(t('analytics.sSummary'), null, summaryTiles(d)));

  const volume = [volumeCard(d), categoriesCard(d)];
  out.push(section(t('analytics.sVolume'), null, h('div', { class: 'grid-wide' }, volume)));

  if (d.exercises.length) {
    out.push(section(t('analytics.sExercises'), t('analytics.sExercisesSub'),
      h('div', { class: 'ex-cards' }, d.exercises.map((e, i) => exerciseCard(e, i)))));
  }
  if (d.routines.length) out.push(section(t('analytics.sRoutines'), t('analytics.byRoutineNote'), routinesBlock(d)));
  if (d.bodyWeight) out.push(section(t('analytics.bodyWeight'), null, bodyWeightCard(d.bodyWeight)));
  if (p) out.push(section(t('analytics.compare'), t('analytics.compareWhat', { period: t('analytics.p_' + d.period).toLowerCase() }), compareCard(d)));
  return out;
}

function section(title, sub, ...body) {
  return h('section', { class: 'an-section' },
    h('div', { class: 'section-head' }, h('h2', { class: 'section-title' }, title), sub ? h('p', { class: 'body-s' }, sub) : null),
    body);
}

function deltaChip(pct, { good = true } = {}) {
  if (pct == null) return null;
  const cls = pct === 0 ? 'flat' : (pct > 0) === good ? 'up' : 'down';
  return h('span', { class: 'delta-chip ' + cls }, deltaText(pct));
}

function summaryTiles(d) {
  const c = d.current, p = d.previous;
  const real = d.buckets.map((b) => ({ t: b.start, v: b.workouts }));
  const vol = d.buckets.map((b) => ({ t: b.start, v: b.deload ? 0 : b.volumeKg }));
  const share = d.goalExpected ? Math.min(1, d.goalDone / d.goalExpected) : 0;
  const tile = ({ label, value, sub, chip, spark, extra, cls = '' }) => h('div', { class: 'stat-tile ' + cls },
    h('div', { class: 'stat-top' }, h('span', { class: 'tile-label' }, label), chip),
    h('strong', { class: 'stat-value' }, value),
    sub ? h('span', { class: 'tile-sub' }, sub) : null,
    spark ? h('div', { class: 'stat-spark' }, spark) : null,
    extra,
  );
  const prevNote = (n) => p ? t('analytics.before', { v: n }) : null;
  return h('div', { class: 'stat-tiles' },
    tile({
      label: t('analytics.workouts'), value: String(c.workouts),
      sub: [prevNote(String(p ? p.workouts : '')), d.deloadWorkouts ? t('analytics.deloadN', { n: d.deloadWorkouts }) : null].filter(Boolean).join(' · ') || null,
      chip: p ? deltaChip(delta(c.workouts, p.workouts)) : null,
      spark: real.length > 1 ? sparkline(real, { area: true, label: '' }) : null,
    }),
    tile({
      label: t('analytics.volume'), value: f.volume(c.volumeKg),
      sub: p ? prevNote(f.volume(p.volumeKg)) : null,
      chip: p ? deltaChip(delta(c.volumeKg, p.volumeKg)) : null,
      spark: vol.length > 1 ? sparkline(vol, { area: true, label: '' }) : null,
    }),
    tile({
      label: t('analytics.consistency'), value: `${d.goalDone} / ${d.goalExpected}`,
      sub: t('analytics.consistencySub', { n: d.weeklyGoal }),
      cls: 'with-ring',
      extra: h('m3e-circular-progress-indicator', { class: 'stat-ring', variant: 'wavy', max: 100, value: Math.round(share * 100), 'aria-label': t('analytics.consistencyPct', { pct: Math.round(share * 100) }) }),
    }),
    tile({
      label: t('analytics.newRecords'), value: String(d.newRecords),
      sub: d.newRecords ? t('analytics.inExercises', { n: d.newRecordExercises }) : t('analytics.recordsHow'),
      cls: 'with-shape' + (d.newRecords ? ' hot' : ''),
      extra: h('m3e-shape', { class: 'stat-shape', name: d.newRecords ? 'soft-burst' : '6-sided-cookie', 'aria-hidden': 'true' }, icon('emoji_events')),
    }),
  );
}

function volumeCard(d) {
  const byMonth = d.bucket === 'month';
  const label = byMonth ? t('analytics.volumeByMonth') : t('analytics.volumeByWeek');
  const real = d.buckets.filter((b) => !b.deload && b.workouts > 0);
  const avg = real.length ? real.reduce((n, b) => n + b.volumeKg, 0) / real.length : 0;
  const items = d.buckets.map((b) => ({
    t: b.start,
    v: b.deload ? Math.max(b.volumeKg, avg * 0.25) : b.volumeKg,
    quiet: b.deload,
    title: `${byMonth ? f.date(b.start, { month: 'long', year: 'numeric' }) : t('analytics.weekOf', { date: f.date(b.start) })}: ${b.deload ? t('common.deload') : f.volume(b.volumeKg)} · ${t('overview.workoutsN', { n: b.workouts })}`,
  }));
  const summary = t('analytics.volumeSummary', { avg: f.volume(avg), unit: t(byMonth ? 'analytics.perMonth' : 'analytics.perWeek') });
  return h('section', { class: 'card stack', 'aria-labelledby': 'vol-title' },
    h('div', { class: 'card-head' }, h('h3', { id: 'vol-title', class: 'card-eyebrow' }, label), h('span', { class: 'body-s' }, summary)),
    d.buckets.some((b) => b.workouts) ? barChart(items, { label: `${label}. ${summary}`, avg, avgLabel: t('analytics.avg'), format: f.volume, dateFormat: (ts) => f.date(ts, byMonth ? { month: 'short', year: '2-digit' } : { day: 'numeric', month: 'short' }) })
      : h('p', { class: 'empty-inline' }, t('analytics.noWorkouts')),
    d.buckets.some((b) => b.deload) ? h('p', { class: 'body-s' }, t('analytics.deloadNote')) : null,
  );
}

function categoriesCard(d) {
  const max = Math.max(1, ...d.categories.map((c) => c.sets));
  const total = d.categories.reduce((n, c) => n + c.sets, 0);
  return h('section', { class: 'card stack', 'aria-labelledby': 'cat-title' },
    h('div', { class: 'card-head' }, h('h3', { id: 'cat-title', class: 'card-eyebrow' }, t('analytics.byMuscle')), h('span', { class: 'body-s' }, t('analytics.byMuscleNote'))),
    d.categories.length
      ? h('ul', { class: 'bar-list' }, d.categories.map((c, i) => h('li', { style: `--i:${i}` },
        h('span', { class: 'bar-label' }, c.category),
        h('span', { class: 'bar-track', 'aria-hidden': 'true' }, h('span', { class: 'bar-fill', style: `--w:${(c.sets / max) * 100}%` })),
        h('span', { class: 'bar-value' }, t('common.sets', { n: c.sets }), h('small', {}, ` ${Math.round((c.sets / total) * 100)}%`)),
      )))
      : h('p', { class: 'empty-inline' }, t('analytics.noVolume')),
  );
}

/** One of the exercises trained most: its best estimated 1RM, the change on the period before and its curve. */
function exerciseCard(e, i) {
  const pct = e.previousE1rmKg ? delta(e.e1rmKg, e.previousE1rmKg) : null;
  return h('a', { class: 'ex-card', href: `/exercises/${e.id}`, style: `--i:${i}` },
    h('div', { class: 'ex-card-head' },
      h('strong', { class: 'ex-card-name' }, e.name),
      deltaChip(pct),
    ),
    h('div', { class: 'ex-card-value' },
      h('strong', {}, f.weight(e.e1rmKg)),
      h('span', {}, t('analytics.e1rm')),
    ),
    e.points.length > 1 ? sparkline(e.points, { area: true, label: t('analytics.e1rmOf', { name: e.name }) }) : h('div', { class: 'spark spark-none' }),
    h('span', { class: 'ex-card-meta' },
      [t('common.sets', { n: e.sets }), e.previousE1rmKg ? t('analytics.before', { v: f.weight(e.previousE1rmKg) }) : t('analytics.firstPeriod')].join(' · ')),
  );
}

/**
 * The routines trained in the period by group, in the app's group order, then those in no group. Routines with the
 * same name read apart by their group and an "archived" chip.
 */
function routinesBlock(d) {
  const groups = d.groups || [];
  const known = new Set(groups.map((g) => g.id));
  const blocks = [];
  for (const g of [...groups, null]) {
    const list = d.routines.filter((r) => (g ? r.groupId === g.id : !known.has(r.groupId)));
    if (list.length) blocks.push({ group: g, list });
  }
  const grouped = groups.length > 0;
  return h('div', { class: 'routine-stats' }, blocks.map(({ group, list }) => h('div', { class: 'card stack rs-block', style: `--cover:${group ? groupColor(group) : 'var(--c-surface-container-highest)'};--cover-ink:${group ? groupInk(group) : 'var(--c-on-surface-variant)'}` },
    grouped ? h('div', { class: 'rs-head' },
      h('span', { class: 'group-swatch' + (group ? '' : ' none'), 'aria-hidden': 'true' }),
      h('h3', { class: 'rs-group' }, group ? group.name : t('routines.noGroup')),
      list.every((r) => r.archived) ? chip(t('analytics.archived'), 'chip-quiet') : null,
    ) : null,
    h('ul', { class: 'plain-list rs-list' }, list.map((r, i) => {
      const last = r.points[r.points.length - 1];
      const first = r.points[0];
      const avg = r.points.reduce((n, p) => n + p.v, 0) / r.points.length;
      const pct = r.points.length > 1 && first.v ? Math.round(((last.v - first.v) / first.v) * 100) : null;
      const [bg, ink] = grouped ? ['var(--cover)', 'var(--cover-ink)'] : positionCover(i);
      return h('li', {},
        h('a', { class: 'rs-row', href: `/routines/${r.id}` },
          h('span', { class: 'rs-cover', style: `background:${bg};color:${ink}`, 'aria-hidden': 'true' }, icon('notes')),
          h('span', { class: 'rs-name' },
            h('strong', {}, r.name),
            h('span', { class: 'row-meta' }, [t('overview.workoutsN', { n: r.points.length }), t('analytics.avgVolume', { v: f.volume(avg) }), r.archived ? t('analytics.archivedOne') : null].filter(Boolean).join(' · ')),
          ),
          sparkline(r.points, { area: true, label: t('analytics.routineLabel', { name: r.name, n: r.points.length, last: f.volume(last.v) }) }),
          h('span', { class: 'rs-last' }, h('strong', {}, f.volume(last.v)), deltaChip(pct)),
        ));
    })),
  )));
}

function bodyWeightCard(points) {
  const pts = points.map((p) => ({ t: p.t, v: p.v }));
  const last = pts[pts.length - 1];
  const change = pts.length > 1 ? last.v - pts[0].v : null;
  const fmt = (v) => f.weight(v);
  return h('section', { class: 'card stack', 'aria-labelledby': 'bw-title' },
    h('div', { class: 'card-head' },
      h('h3', { id: 'bw-title', class: 'card-eyebrow' }, t('analytics.bodyWeight')),
      last ? h('strong', { class: 'row-value' }, fmt(last.v), change != null ? h('span', { class: 'delta' }, ' ' + (change > 0 ? '+' : change < 0 ? '−' : '±') + f.weightValue(Math.abs(change))) : null) : null,
    ),
    pts.length > 1
      ? lineChart(pts, { height: 200, format: fmt, dateFormat: (ts) => f.date(ts, { day: 'numeric', month: 'short' }), label: t('analytics.bodyWeightLabel', { from: fmt(pts[0].v), to: fmt(last.v) }) })
      : h('p', { class: 'empty-inline' }, t(pts.length ? 'analytics.bodyWeightOne' : 'analytics.bodyWeightNone')),
  );
}

function compareCard(d) {
  const c = d.current, p = d.previous;
  const row = (name, a, b, pct, good = true) => h('tr', {},
    h('th', { scope: 'row' }, name),
    h('td', {}, a),
    h('td', { class: 'muted' }, b),
    h('td', { class: 'num' }, pct == null ? h('span', { class: 'muted' }, '—') : deltaChip(pct, { good })),
  );
  const rows = [
    row(t('analytics.workouts'), String(c.workouts), String(p.workouts), delta(c.workouts, p.workouts)),
    row(t('analytics.volume'), f.volume(c.volumeKg), f.volume(p.volumeKg), delta(c.volumeKg, p.volumeKg)),
    row(t('analytics.sets'), String(c.sets), String(p.sets), delta(c.sets, p.sets)),
    row(t('analytics.trainingDays'), String(c.trainingDays), String(p.trainingDays), delta(c.trainingDays, p.trainingDays)),
    row(t('analytics.avgDuration'), c.avgDurationMs ? f.duration(c.avgDurationMs) : '—', p.avgDurationMs ? f.duration(p.avgDurationMs) : '—',
      c.avgDurationMs && p.avgDurationMs ? delta(c.avgDurationMs, p.avgDurationMs) : null, false),
  ];
  return h('div', { class: 'card' },
    h('div', { class: 'table-scroll' },
      h('table', { class: 'compare' },
        h('thead', {}, h('tr', {},
          h('th', { scope: 'col' }, h('span', { class: 'visually-hidden' }, t('analytics.metric'))),
          h('th', { scope: 'col' }, t('analytics.thisPeriod')),
          h('th', { scope: 'col' }, t('analytics.periodBefore')),
          h('th', { scope: 'col', class: 'num' }, t('analytics.change')),
        )),
        h('tbody', {}, rows),
      ),
    ),
  );
}
