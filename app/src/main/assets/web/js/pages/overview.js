// Panoramica: workout in progress, membership, weekly goal, this week, six months of training, records, last
// workouts and where this week's volume went.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, sessionRow, titleText, withUnit } from '../parts.js';
import { cookie, goalRing, isRitmo } from '../shapes.js';

export async function renderOverview(main) {
  let head = pageHead({ eyebrow: f.longDay(Date.now()), title: t('nav.overview') });
  main.replaceChildren(h('div', { class: 'page' }, head, loading()));
  let data;
  try {
    data = await api('/overview');
  } catch (e) {
    main.replaceChildren(h('div', { class: 'page' }, head, errorState(e, () => renderOverview(main))));
    return;
  }
  head = pageHead({ eyebrow: f.longDay(Date.now()), title: t('nav.overview'), actions: membershipChip(data) });
  main.replaceChildren(h('div', { class: 'page' },
    head,
    data.live ? liveBanner(data.live) : null,
    h('div', { class: 'overview-row top rise' }, weeklyGoal(data.week), thisWeek(data.week)),
    h('div', { class: 'overview-row rise' }, calendar(data.calendar), records(data.records)),
    h('div', { class: 'overview-row rise' }, recent(data.recent), categories(data.categories)),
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
    h('span', { class: 'live-now', 'aria-hidden': 'true' }),
    h('div', { class: 'live-text' }, h('strong', {}, titleText(live.title)), parts.length ? h('span', {}, parts.join(' · ')) : null),
    elapsed,
    h('m3e-button', { variant: 'filled', href: '/live' }, t('nav.live')),
  );
}

/** The gym membership as a chip at the top, in the colour of its state; it opens the card. */
function membershipChip(data) {
  const exp = data.membershipExpiresAt;
  const days = exp ? f.daysUntil(exp) : null;
  const state = days == null ? '' : days < 0 ? ' expired' : days <= 7 ? ' soon' : '';
  return h('button', { type: 'button', class: 'member-chip' + state, 'aria-haspopup': 'dialog', onclick: () => openMembership(data) },
    h('span', { class: 'member-chip-icon', 'aria-hidden': 'true' }, icon(state === ' expired' ? 'warning' : 'credit_card')),
    h('span', {}, [t('overview.membership'), days == null ? null : days < 0 ? t('overview.expired') : t('overview.expiresIn', { n: days })].filter(Boolean).join(' · ')),
  );
}

function openMembership(data) {
  const dialog = h('dialog', { class: 'member-dialog', 'aria-labelledby': 'mem-title' },
    membership(data),
    h('m3e-icon-button', { variant: 'tonal', 'aria-label': t('common.close'), onclick: () => dialog.close() }, icon('close')));
  dialog.addEventListener('click', (e) => { if (e.target === dialog) dialog.close(); });
  dialog.addEventListener('close', () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
}

// The app's membership card: gradient in the colour of its state, the gem and the sun turning slowly behind,
// who it belongs to and when it ends. It leans toward the pointer like a card held in the hand.
function membership(data) {
  const exp = data.membershipExpiresAt;
  const days = exp ? f.daysUntil(exp) : null;
  const expired = days != null && days < 0;
  const soon = days != null && days >= 0 && days <= 7;
  const card = h('section', { class: 'member' + (expired ? ' expired' : soon ? ' soon' : ''), 'aria-labelledby': 'mem-title' },
    h('m3e-shape', { class: 'member-gem', name: 'gem', 'aria-hidden': 'true' }),
    h('m3e-shape', { class: 'member-sunny', name: 'sunny', 'aria-hidden': 'true' }),
    h('div', { class: 'member-top' },
      icon('credit_card'),
      h('h2', { id: 'mem-title' }, t('overview.membership')),
      expired ? icon('warning', t('overview.expired')) : null,
    ),
    h('div', { class: 'member-bottom' },
      h('div', { class: 'member-who' },
        h('strong', {}, data.username || 'Trainable'),
        h('span', {}, exp ? t(expired ? 'overview.expiredOn' : 'overview.expiresOn', { date: f.date(exp) }) : t('overview.membershipNone')),
      ),
      days != null ? h('span', { class: 'member-pill' }, expired ? t('overview.expired') : t('overview.expiresIn', { n: days })) : null,
    ),
  );
  tilt(card);
  return card;
}

function tilt(card) {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches || !window.matchMedia('(hover: hover)').matches) return;
  card.addEventListener('pointermove', (e) => {
    const r = card.getBoundingClientRect();
    const x = (e.clientX - r.left) / r.width - 0.5, y = (e.clientY - r.top) / r.height - 0.5;
    card.style.setProperty('--tilt-x', (-y * 7).toFixed(2) + 'deg');
    card.style.setProperty('--tilt-y', (x * 9).toFixed(2) + 'deg');
    card.style.setProperty('--shine-x', ((x + 0.5) * 100).toFixed(1) + '%');
    card.style.setProperty('--shine-y', ((y + 0.5) * 100).toFixed(1) + '%');
  });
  card.addEventListener('pointerleave', () => { card.style.removeProperty('--tilt-x'); card.style.removeProperty('--tilt-y'); });
}

// The app's weekly goal: the ring with what is done, what is left in the accent and the seven days with their numbers
// (today filled, the trained ones in the tone of what is done). The web has room for more under it: the weeks in a row
// with the goal met, how many days are left and the last eight weeks.
function weeklyGoal(week) {
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const met = week.goal > 0 && week.done >= week.goal;
  const left = Math.max(0, week.goal - week.done);
  const days = week.days.map((d) => {
    const state = d.workouts ? (d.deload ? 'deload' : 'done') : 'rest';
    const isToday = d.date === today.getTime();
    return h('li', { class: `week-day ${state}${isToday ? ' today' : ''}` },
      h('span', { class: 'label', 'aria-hidden': 'true' }, f.weekdayNarrow(d.date)),
      h('span', { class: 'day', 'aria-hidden': 'true' },
        isToday && !isRitmo() ? cookie(44) : null,
        isToday && d.workouts ? icon('check') : h('span', {}, f.dayNum(d.date))),
      h('span', { class: 'visually-hidden' }, `${f.date(d.date, { weekday: 'long' })}: ${t('overview.day_' + state)}`),
    );
  });
  // Days left in the week, today included
  const daysLeft = week.days.filter((d) => d.date >= today.getTime()).length;
  let pace = null;
  if (!met && left > 0 && daysLeft > 0) {
    pace = left > daysLeft ? t('overview.paceTight', { n: daysLeft })
      : left === daysLeft ? t('overview.paceDaily', { n: daysLeft })
        : t('overview.pace', { n: left, days: daysLeft });
  }
  const history = week.history || [];
  const top = Math.max(week.done, ...history, 1);
  const avg = history.length ? history.reduce((a, b) => a + b, 0) / history.length : 0;
  const bars = [...history.map((n, i) => ({ n, start: week.start - (history.length - i) * 7 * 86400000, now: false })), { n: week.done, start: week.start, now: true }];
  const fact = (name, title, text) => h('div', { class: 'goal-fact' }, h('span', { class: 'square', 'aria-hidden': 'true' }, icon(name)),
    h('span', {}, h('strong', {}, title), text ? h('small', {}, text) : null));
  return h('section', { class: 'card goal', 'aria-labelledby': 'goal-title' },
    h('div', { class: 'goal-main' },
      goalRing(week.done, week.goal, `${week.done} / ${week.goal}`),
      h('div', { class: 'goal-side' },
        h('div', {},
          h('h2', { id: 'goal-title', class: 'goal-label' }, t('overview.weeklyGoal')),
          h('p', { class: 'goal-status' },
            h('strong', {}, met ? t('overview.goalMet') : t('overview.remaining', { n: left })),
            week.cardio ? h('span', { class: 'chip' }, `${week.cardio} cardio`) : null),
        ),
        h('ol', { class: 'week-days', 'aria-label': t('overview.weekDays') }, days),
      ),
    ),
    h('hr', { class: 'divider' }),
    h('div', { class: 'goal-more' },
      h('div', { class: 'goal-facts' },
        fact('local_fire_department', week.streak ? t('overview.streak', { n: week.streak }) : t('overview.streakNone'), t('overview.streakHint')),
        fact('calendar_month', met ? t('overview.metEarly') : t('overview.daysLeft', { n: daysLeft }), pace),
      ),
      history.length ? h('div', { class: 'goal-history' },
        h('div', { class: 'goal-history-head' },
          h('span', {}, t('overview.lastWeeks', { n: history.length })),
          h('span', {}, t('overview.avgPerWeek', { n: f.num(avg, 1) })),
        ),
        h('ol', { class: 'goal-bars' }, bars.map((b, i) => {
          const label = t('overview.weekBar', { date: f.date(b.start, { day: 'numeric', month: 'short' }), n: b.n });
          return h('li', { class: (b.n >= week.goal && week.goal > 0 ? 'met' : '') + (b.now ? ' now' : ''), title: label },
            h('span', { class: 'visually-hidden' }, label), h('b', { 'aria-hidden': 'true' }, String(b.n)), h('i', { style: `--h:${b.n / top};--i:${i}`, 'aria-hidden': 'true' }));
        })),
      ) : null,
    ),
  );
}

function thisWeek(week) {
  const delta = week.previousVolumeKg > 0 ? Math.round(((week.volumeKg - week.previousVolumeKg) / week.previousVolumeKg) * 100) : null;
  const tile = (name, value, label, sub) => h('div', { class: 'fill-tile' }, h('span', { class: 'fill-tile-top' }, icon(name), h('span', {}, label)), h('strong', {}, withUnit(value)), sub ? h('span', {}, sub) : null);
  return h('section', { class: 'week-tiles', 'aria-label': t('overview.thisWeek') },
    tile('fitness_center', f.volume(week.volumeKg), t('overview.volume'), delta == null ? null : t('overview.vsLastWeek', { pct: (delta > 0 ? '+' : delta < 0 ? '−' : '') + Math.abs(delta) + '%' })),
    tile('notes', String(week.sets), t('overview.workingSets')),
    tile('timer', week.durationMs ? f.duration(week.durationMs) : '0 min', t('overview.totalTime')),
    tile('history', String(week.done), t('overview.workouts')),
  );
}

function calendar(days) {
  const total = days.reduce((n, d) => n + d.workouts, 0);
  const weeks = days.length / 7;
  // Columns are weeks: pad the start so each column begins on the same weekday as the first day.
  const grid = h('div', { class: 'heatmap', role: 'img', 'aria-label': t('overview.calendarSummary', { n: total, avg: f.num(total / weeks, 1) }) });
  for (const d of days) {
    const level = d.workouts === 0 ? 0 : d.deload ? 'deload' : Math.min(2, d.workouts);
    grid.append(h('span', { class: 'hm l' + level, title: `${f.date(d.date)}${d.workouts ? ' · ' + t('overview.workoutsN', { n: d.workouts }) : ''}` }));
  }
  return h('section', { class: 'card stack', 'aria-labelledby': 'cal-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'cal-title', class: 'card-eyebrow' }, t('overview.calendar')),
      h('span', { class: 'body-s' }, t('overview.calendarSummary', { n: total, avg: f.num(total / weeks, 1) })),
    ),
    h('div', { class: 'heatmap-scroll' }, grid),
    h('div', { class: 'legend', 'aria-hidden': 'true' },
      h('span', {}, t('overview.less')), h('span', { class: 'hm l0' }), h('span', { class: 'hm l1' }), h('span', { class: 'hm l2' }), h('span', {}, t('overview.more')),
      h('span', { class: 'legend-gap' }), h('span', { class: 'hm ldeload' }), h('span', {}, t('common.deload')),
    ),
  );
}

function records(list) {
  return h('section', { class: 'card stack', 'aria-labelledby': 'rec-title' },
    h('h2', { id: 'rec-title', class: 'card-eyebrow' }, t('overview.records')),
    list.length
      ? h('ul', { class: 'plain-list lined' }, list.map((r) => h('li', { class: 'list-row' },
        h('span', { class: 'square' + (r.trendingUp ? '' : ' quiet'), 'aria-hidden': 'true' }, icon(r.trendingUp ? 'insights' : 'emoji_events')),
        h('span', { class: 'row-main' }, h('strong', {}, r.exerciseName), h('span', { class: 'row-meta' }, r.trendingUp ? t('overview.trendingUp') : t('overview.best'))),
        h('strong', { class: 'row-value' }, withUnit(f.weight(r.weightKg))),
      )))
      : h('p', { class: 'body-s' }, t('overview.noRecords')),
  );
}

function recent(list) {
  return h('section', { class: 'card stack', 'aria-labelledby': 'recent-title' },
    h('div', { class: 'card-head' }, h('h2', { id: 'recent-title', class: 'card-eyebrow' }, t('overview.recent')), h('a', { class: 'text-link', href: '/workouts' }, t('nav.workouts'))),
    list.length ? h('div', { class: 'plain-list' }, list.map((s) => sessionRow(s, { href: `/workouts/${s.id}` }))) : h('p', { class: 'body-s' }, t('overview.noWorkouts')),
  );
}

function categories(list) {
  const max = Math.max(1, ...list.map((c) => c.sets));
  return h('section', { class: 'card stack', 'aria-labelledby': 'cat-title' },
    h('h2', { id: 'cat-title', class: 'card-eyebrow' }, t('overview.categories')),
    list.length
      ? h('ul', { class: 'bar-list tall' }, list.map((c) => h('li', {},
        h('span', { class: 'bar-label' }, c.category),
        h('span', { class: 'bar-track', 'aria-hidden': 'true' }, h('span', { class: 'bar-fill', style: `--w:${(c.sets / max) * 100}%` })),
        h('span', { class: 'bar-value' }, t('common.sets', { n: c.sets })),
      )))
      : h('p', { class: 'body-s' }, t('overview.noVolume')),
  );
}

