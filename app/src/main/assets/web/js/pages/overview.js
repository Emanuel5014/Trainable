// Panoramica: workout in progress, membership, weekly goal, this week, six months of training, records, last
// workouts and where this week's volume went.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, sessionRow, titleText } from '../parts.js';

export async function renderOverview(main) {
  const head = pageHead({ eyebrow: f.longDay(Date.now()), title: t('nav.overview') });
  main.replaceChildren(h('div', { class: 'page' }, head, loading()));
  let data;
  try {
    data = await api('/overview');
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, head, errorState(e, () => renderOverview(main))));
    return;
  }
  main.replaceChildren(h('div', { class: 'page' },
    head,
    data.live ? liveBanner(data.live) : null,
    h('div', { class: 'grid-3' }, membership(data), weeklyGoal(data.week), thisWeek(data.week)),
    h('div', { class: 'grid-2' }, calendar(data.calendar), records(data.records)),
    h('div', { class: 'grid-2' }, recent(data.recent), categories(data.categories)),
  ));
}

function liveBanner(live) {
  const parts = [];
  if (live.exercises.length && live.currentIndex != null) {
    const ex = live.exercises[live.currentIndex];
    parts.push(t('overview.liveExercise', { n: live.currentIndex + 1, total: live.exercises.length }));
    if (ex) parts.push(ex.name);
  }
  if (live.nextSetNumber && live.nextSetsInExercise) parts.push(t('overview.liveSet', { n: live.nextSetNumber, total: live.nextSetsInExercise }));
  const elapsed = h('span', { class: 'live-clock' }, f.clock((Date.now() - live.startedAt) / 1000));
  const timer = setInterval(() => {
    if (!elapsed.isConnected) return clearInterval(timer);
    elapsed.textContent = f.clock((Date.now() - live.startedAt) / 1000);
  }, 1000);
  return h('section', { class: 'live-banner', 'aria-label': t('overview.liveTitle') },
    h('span', { class: 'live-play', 'aria-hidden': 'true' }, icon('tv')),
    h('div', { class: 'live-text' },
      h('span', { class: 'live-eyebrow' }, t('overview.liveTitle')),
      h('strong', {}, titleText(live.title)),
      parts.length ? h('span', {}, parts.join(' · ')) : null,
    ),
    h('div', { class: 'live-time' }, elapsed, h('span', {}, t('overview.duration'))),
    h('a', { class: 'btn btn-ink', href: '/live' }, t('nav.live')),
  );
}

function membership(data) {
  const exp = data.membershipExpiresAt;
  const card = h('section', { class: 'card hero', 'aria-labelledby': 'mem-title' },
    h('span', { class: 'hero-shape', 'aria-hidden': 'true' }),
    h('h2', { id: 'mem-title', class: 'card-eyebrow' }, t('overview.membership')),
  );
  if (!exp) {
    card.append(h('p', { class: 'hero-big' }, '—'), h('p', { class: 'hero-sub' }, t('overview.membershipNone')));
    return card;
  }
  const days = f.daysUntil(exp);
  if (days < 0) {
    card.classList.add('hero-expired');
    card.append(h('p', { class: 'hero-big' }, t('overview.expired')), h('p', { class: 'hero-sub' }, t('overview.expiredOn', { date: f.date(exp) })));
  } else {
    card.append(
      h('p', { class: 'hero-big' }, String(days), h('small', {}, ' ' + t(days === 1 ? 'overview.day' : 'overview.days'))),
      h('p', { class: 'hero-sub' }, t('overview.expiresOn', { date: f.date(exp) })),
    );
  }
  return card;
}

function weeklyGoal(week) {
  const today = new Date(); today.setHours(0, 0, 0, 0);
  return h('section', { class: 'card stack', 'aria-labelledby': 'goal-title' },
    h('h2', { id: 'goal-title', class: 'card-eyebrow' }, t('overview.weeklyGoal')),
    h('p', { class: 'big-number' }, `${week.done} / ${week.goal}`, h('small', {}, ' ' + t('overview.workouts'))),
    week.cardio ? h('p', { class: 'body-s' }, t('overview.cardioCount', { n: week.cardio })) : null,
    h('ol', { class: 'week-days', 'aria-label': t('overview.weekDays') },
      week.days.map((d) => {
        const state = d.workouts ? (d.deload ? 'deload' : 'done') : 'rest';
        return h('li', { class: `week-day ${state}${d.date === today.getTime() ? ' today' : ''}` },
          h('span', { class: 'bar', 'aria-hidden': 'true' }),
          h('span', { class: 'label', 'aria-hidden': 'true' }, f.weekdayNarrow(d.date)),
          h('span', { class: 'visually-hidden' }, `${f.date(d.date, { weekday: 'long' })}: ${t('overview.day_' + state)}`),
        );
      }),
    ),
  );
}

function thisWeek(week) {
  const delta = week.previousVolumeKg > 0 ? Math.round(((week.volumeKg - week.previousVolumeKg) / week.previousVolumeKg) * 100) : null;
  const tile = (value, label, cls = '') => h('div', { class: 'mini-stat' }, h('strong', {}, value), h('span', { class: cls }, label));
  return h('section', { class: 'card stack', 'aria-labelledby': 'week-title' },
    h('h2', { id: 'week-title', class: 'card-eyebrow' }, t('overview.thisWeek')),
    h('div', { class: 'mini-stats' },
      tile(f.volume(week.volumeKg), delta == null ? t('overview.volume') : t('overview.vsLastWeek', { pct: (delta > 0 ? '+' : '') + delta + '%' }), delta > 0 ? 'good' : ''),
      tile(String(week.sets), t('overview.workingSets')),
      tile(week.durationMs ? f.duration(week.durationMs) : '0 min', t('overview.totalTime')),
      tile(String(week.done), t('overview.workouts')),
    ),
  );
}

function calendar(days) {
  const total = days.reduce((n, d) => n + d.workouts, 0);
  const weeks = days.length / 7;
  // Columns are weeks: pad the start so each column begins on the same weekday as the first day.
  const grid = h('div', { class: 'heatmap', role: 'img', 'aria-label': t('overview.calendarSummary', { n: total, avg: f.num(total / weeks, 1) }) });
  for (const d of days) {
    const level = d.workouts === 0 ? 0 : d.deload ? 'deload' : Math.min(3, d.workouts);
    grid.append(h('span', { class: 'cell l' + level, title: `${f.date(d.date)}${d.workouts ? ' · ' + t('overview.workoutsN', { n: d.workouts }) : ''}` }));
  }
  return h('section', { class: 'card stack', 'aria-labelledby': 'cal-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'cal-title', class: 'card-eyebrow' }, t('overview.calendar')),
      h('span', { class: 'body-s' }, t('overview.calendarSummary', { n: total, avg: f.num(total / weeks, 1) })),
    ),
    h('div', { class: 'heatmap-scroll' }, grid),
    h('div', { class: 'legend', 'aria-hidden': 'true' },
      h('span', {}, t('overview.less')), h('span', { class: 'cell l0' }), h('span', { class: 'cell l1' }), h('span', { class: 'cell l2' }), h('span', { class: 'cell l3' }), h('span', {}, t('overview.more')),
      h('span', { class: 'legend-gap' }), h('span', { class: 'cell ldeload' }), h('span', {}, t('common.deload')),
    ),
  );
}

function records(list) {
  return h('section', { class: 'card stack', 'aria-labelledby': 'rec-title' },
    h('h2', { id: 'rec-title', class: 'card-eyebrow' }, t('overview.records')),
    list.length
      ? h('ul', { class: 'plain-list' }, list.map((r) => h('li', { class: 'list-row' },
        h('span', { class: 'row-icon', 'aria-hidden': 'true' }, icon(r.trendingUp ? 'insights' : 'fitness_center')),
        h('span', { class: 'row-main' }, h('strong', {}, r.exerciseName), h('span', { class: 'row-meta' }, r.trendingUp ? t('overview.trendingUp') : t('overview.best'))),
        h('strong', { class: 'row-value' }, f.weight(r.weightKg)),
      )))
      : h('p', { class: 'body-s' }, t('overview.noRecords')),
  );
}

function recent(list) {
  return h('section', { class: 'card stack', 'aria-labelledby': 'recent-title' },
    h('h2', { id: 'recent-title', class: 'card-eyebrow' }, t('overview.recent')),
    list.length ? h('div', { class: 'plain-list' }, list.map((s) => sessionRow(s, { href: `/workouts/${s.id}` }))) : h('p', { class: 'body-s' }, t('overview.noWorkouts')),
  );
}

function categories(list) {
  const max = Math.max(1, ...list.map((c) => c.sets));
  return h('section', { class: 'card stack', 'aria-labelledby': 'cat-title' },
    h('h2', { id: 'cat-title', class: 'card-eyebrow' }, t('overview.categories')),
    list.length
      ? h('ul', { class: 'bar-list' }, list.map((c) => h('li', {},
        h('span', { class: 'bar-label' }, c.category),
        h('span', { class: 'bar-track', 'aria-hidden': 'true' }, h('span', { class: 'bar-fill', style: `width:${(c.sets / max) * 100}%` })),
        h('span', { class: 'bar-value' }, t('common.sets', { n: c.sets })),
      )))
      : h('p', { class: 'body-s' }, t('overview.noVolume')),
  );
}

