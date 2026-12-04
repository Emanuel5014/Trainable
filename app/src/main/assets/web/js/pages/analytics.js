// Statistiche: one period at a time (1 month to all), against the period of the same length before it. Workouts,
// volume, weekly goal and new records, volume by week, by muscle group and by routine, body weight, and the
// exercises trained most with their estimated 1RM.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h } from '../ui.js';
import * as f from '../format.js';
import { lineChart, barChart, sparkline } from '../charts.js';
import { loading, errorState } from '../parts.js';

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

function content(d) {
  const c = d.current, p = d.previous;
  const tile = (label, value, sub, cls = '') => h('div', { class: 'tile' },
    h('span', { class: 'tile-label' }, label), h('strong', {}, value), sub ? h('span', { class: 'tile-sub ' + cls }, sub) : null);
  const workoutsDiff = p ? c.workouts - p.workouts : null;
  const volPct = p ? delta(c.volumeKg, p.volumeKg) : null;
  const tiles = h('div', { class: 'tiles' },
    tile(t('analytics.workouts'), String(c.workouts),
      workoutsDiff == null ? (d.deloadWorkouts ? t('analytics.deloadN', { n: d.deloadWorkouts }) : null) : t('analytics.vsBefore', { d: (workoutsDiff > 0 ? '+' : workoutsDiff < 0 ? '−' : '±') + Math.abs(workoutsDiff) }),
      workoutsDiff > 0 ? 'good' : ''),
    tile(t('analytics.volume'), f.volume(c.volumeKg), volPct == null ? null : t('analytics.vsBeforePct', { pct: deltaText(volPct) }), volPct > 0 ? 'good' : ''),
    tile(t('analytics.consistency'), `${d.goalDone} / ${d.goalExpected}`, t('analytics.consistencySub', { n: d.weeklyGoal })),
    tile(t('analytics.newRecords'), String(d.newRecords), d.newRecords ? t('analytics.inExercises', { n: d.newRecordExercises }) : t('analytics.recordsHow'), d.newRecords ? 'good' : ''),
  );

  const out = [tiles];
  const cards = [volumeCard(d), categoriesCard(d)];
  if (d.bodyWeight) cards.push(bodyWeightCard(d.bodyWeight));
  if (d.routines.length) cards.push(routinesCard(d.routines));
  out.push(h('div', { class: 'grid-2' }, cards));
  if (p) out.push(compareCard(d));
  return out;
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
    h('div', { class: 'card-head' }, h('h2', { id: 'vol-title', class: 'card-eyebrow' }, label), h('span', { class: 'body-s' }, summary)),
    d.buckets.some((b) => b.workouts) ? barChart(items, { label: `${label}. ${summary}`, dateFormat: (ts) => f.date(ts, byMonth ? { month: 'short', year: '2-digit' } : { day: 'numeric', month: 'short' }) })
      : h('p', { class: 'empty-inline' }, t('analytics.noWorkouts')),
    d.buckets.some((b) => b.deload) ? h('p', { class: 'body-s' }, t('analytics.deloadNote')) : null,
  );
}

function categoriesCard(d) {
  const max = Math.max(1, ...d.categories.map((c) => c.sets));
  return h('section', { class: 'card stack', 'aria-labelledby': 'cat-title' },
    h('div', { class: 'card-head' }, h('h2', { id: 'cat-title', class: 'card-eyebrow' }, t('analytics.byMuscle')), h('span', { class: 'body-s' }, t('analytics.byMuscleNote'))),
    d.categories.length
      ? h('ul', { class: 'bar-list' }, d.categories.map((c) => h('li', {},
        h('span', { class: 'bar-label' }, c.category),
        h('span', { class: 'bar-track', 'aria-hidden': 'true' }, h('span', { class: 'bar-fill', style: `width:${(c.sets / max) * 100}%` })),
        h('span', { class: 'bar-value' }, t('common.sets', { n: c.sets })),
      )))
      : h('p', { class: 'empty-inline' }, t('analytics.noVolume')),
  );
}

function bodyWeightCard(points) {
  const pts = points.map((p) => ({ t: p.t, v: p.v }));
  const last = pts[pts.length - 1];
  const change = pts.length > 1 ? last.v - pts[0].v : null;
  const fmt = (v) => f.weight(v);
  return h('section', { class: 'card stack', 'aria-labelledby': 'bw-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'bw-title', class: 'card-eyebrow' }, t('analytics.bodyWeight')),
      last ? h('strong', { class: 'row-value' }, fmt(last.v), change != null ? h('span', { class: 'delta' }, ' ' + (change > 0 ? '+' : change < 0 ? '−' : '±') + f.weightValue(Math.abs(change))) : null) : null,
    ),
    pts.length > 1
      ? lineChart(pts, { height: 180, format: fmt, dateFormat: (ts) => f.date(ts, { day: 'numeric', month: 'short' }), label: t('analytics.bodyWeightLabel', { from: fmt(pts[0].v), to: fmt(last.v) }) })
      : h('p', { class: 'empty-inline' }, t(pts.length ? 'analytics.bodyWeightOne' : 'analytics.bodyWeightNone')),
  );
}

function routinesCard(list) {
  return h('section', { class: 'card stack', 'aria-labelledby': 'rt-title' },
    h('h2', { id: 'rt-title', class: 'card-eyebrow' }, t('analytics.byRoutine')),
    h('ul', { class: 'plain-list spark-list' }, list.map((r) => {
      const last = r.points[r.points.length - 1];
      return h('li', {},
        h('a', { class: 'spark-name', href: `/routines/${r.id}` }, r.name),
        sparkline(r.points, { label: t('analytics.routineLabel', { name: r.name, n: r.points.length, last: f.volume(last.v) }) }),
        h('span', { class: 'bar-value' }, f.volume(last.v)),
      );
    })),
    h('p', { class: 'body-s' }, t('analytics.byRoutineNote')),
  );
}

function compareCard(d) {
  const c = d.current, p = d.previous;
  const row = (name, a, b, pct, good = true) => h('tr', {},
    h('th', { scope: 'row' }, name),
    h('td', {}, a),
    h('td', { class: 'muted' }, b),
    h('td', { class: 'num ' + (pct == null || pct === 0 ? 'muted' : (pct > 0) === good ? 'good' : 'bad') }, pct == null ? '—' : deltaText(pct)),
  );
  const rows = [
    row(t('analytics.workouts'), String(c.workouts), String(p.workouts), delta(c.workouts, p.workouts)),
    row(t('analytics.volume'), f.volume(c.volumeKg), f.volume(p.volumeKg), delta(c.volumeKg, p.volumeKg)),
    row(t('analytics.sets'), String(c.sets), String(p.sets), delta(c.sets, p.sets)),
    row(t('analytics.trainingDays'), String(c.trainingDays), String(p.trainingDays), delta(c.trainingDays, p.trainingDays)),
    row(t('analytics.avgDuration'), c.avgDurationMs ? f.duration(c.avgDurationMs) : '—', p.avgDurationMs ? f.duration(p.avgDurationMs) : '—',
      c.avgDurationMs && p.avgDurationMs ? delta(c.avgDurationMs, p.avgDurationMs) : null, false),
    ...d.exercises.map((e) => row(t('analytics.e1rmOf', { name: e.name }), f.weight(e.e1rmKg), e.previousE1rmKg ? f.weight(e.previousE1rmKg) : '—',
      e.previousE1rmKg ? delta(e.e1rmKg, e.previousE1rmKg) : null)),
  ];
  return h('section', { class: 'card stack', 'aria-labelledby': 'cmp-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'cmp-title', class: 'card-eyebrow' }, t('analytics.compare')),
      h('span', { class: 'body-s' }, t('analytics.compareWhat', { period: t('analytics.p_' + d.period).toLowerCase() })),
    ),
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
