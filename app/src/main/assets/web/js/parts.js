// Pieces the pages share: page header, loading and error states, workout titles, small chips.

import { t } from './i18n.js';
import { h, icon } from './ui.js';
import * as f from './format.js';

export function pageHead({ eyebrow, title, back, actions }) {
  return h('header', { class: 'page-head' },
    h('div', {},
      back ? h('a', { class: 'back-link', href: back.href }, icon('arrow_back'), back.label) : null,
      eyebrow ? h('p', { class: 'eyebrow' }, eyebrow) : null,
      h('h1', { class: 'screen-title', tabindex: '-1' }, title),
    ),
    actions ? h('div', { class: 'head-actions' }, actions) : null,
  );
}

export function loading() {
  return h('div', { class: 'page-loading', role: 'status', 'aria-label': t('common.loading') }, h('m3e-loading-indicator', { variant: 'contained', 'aria-hidden': 'true' }));
}

export function errorState(e, retry) {
  const offline = e && (e.code === 'offline' || e.status === 0);
  return h('section', { class: 'card empty', role: 'alert' },
    icon('error_outline'),
    h('h2', { class: 'title-l' }, t(offline ? 'error.title' : e && e.status === 404 ? 'error.notFound' : 'error.generic')),
    h('p', {}, t(offline ? 'error.offline' : 'error.genericText')),
    retry ? h('m3e-button', { variant: 'filled', onclick: retry }, icon('refresh'), t('error.retry')) : null,
  );
}

export function emptyState(iconName, title, text) {
  return h('section', { class: 'card empty' }, icon(iconName), h('h2', { class: 'title-l' }, title), text ? h('p', {}, text) : null);
}

/** What a workout is called: its own or its routine's name, else "Quick workout" / "Cardio". */
export function titleText(title) {
  if (!title) return '';
  if (title.kind === 'quick') return t('title.quick');
  if (title.kind === 'cardio') return t('title.cardio');
  return title.name || '';
}

export function chip(text, kind = '') { return h('span', { class: 'chip ' + kind }, text); }

/** The date tile of a workout row: day number over weekday. */
export function dateTile(ts) {
  return h('span', { class: 'date-tile', 'aria-hidden': 'true' }, h('strong', {}, f.dayNum(ts)), h('span', {}, f.weekdayShort(ts)));
}

/** One finished workout: date tile, name, sets · volume · time, deload / week chips. */
export function sessionRow(s, { href } = {}) {
  const meta = [];
  if (s.durationMs) meta.push(f.duration(s.durationMs));
  if (s.sets) meta.push(t('common.sets', { n: s.sets }));
  if (s.volumeKg > 0) meta.push(f.volume(s.volumeKg));
  if (s.cardioKm > 0) meta.push(f.km(s.cardioKm));
  const tags = [];
  if (s.isDeload) tags.push(chip(t('common.deload'), 'chip-quiet'));
  if (s.week) tags.push(chip('W' + s.week, 'chip-tonal'));
  if (s.rating) tags.push(h('span', { class: 'stars', 'aria-label': t('common.rating', { n: s.rating }) }, '★'.repeat(s.rating)));
  const label = `${f.longDay(s.timestamp)}, ${titleText(s.title)}`;
  return h(href ? 'a' : 'div', { class: 'list-row', href, 'aria-label': href ? label : null },
    dateTile(s.timestamp),
    h('span', { class: 'row-main' }, h('strong', {}, titleText(s.title)), h('span', { class: 'row-meta' }, meta.join(' · '))),
    tags.length ? h('span', { class: 'row-tags' }, tags) : null,
  );
}

/** Background colour of a routine group's covers: the theme role it picked or its own colour. */
/** A routine group's colour, as the app's routineGroupColors: its own colour, else a role of the theme. */
export function groupColor(group) {
  if (!group) return 'var(--c-primary-container)';
  if (group.customColor != null) return argbHex(group.customColor);
  return ['var(--c-primary-container)', 'var(--c-secondary)', 'var(--c-tertiary-container)'][group.colorRole] || 'var(--c-primary-container)';
}

/** The ink written on [groupColor]: the theme's "on" role, or white / dark for an own colour, whichever reads better. */
export function groupInk(group) {
  if (!group) return 'var(--c-on-primary-container)';
  if (group.customColor != null) {
    const hex = argbHex(group.customColor);
    return contrastRatio('#ffffff', hex) >= contrastRatio('#1a1a1a', hex) ? '#ffffff' : '#1a1a1a';
  }
  return ['var(--c-on-primary-container)', 'var(--c-on-secondary)', 'var(--c-on-tertiary-container)'][group.colorRole] || 'var(--c-on-primary-container)';
}

/** Cover colours of a routine with no groups in the list: by its place, as the app (primary, secondary, tertiary). */
export function positionCover(index) {
  const role = ['primary', 'secondary', 'tertiary'][index % 3];
  return [`var(--c-${role}-container)`, `var(--c-on-${role}-container)`];
}

const argbHex = (argb) => '#' + (argb >>> 0).toString(16).padStart(8, '0').slice(2);

function contrastRatio(a, b) {
  const lum = (hex) => {
    const c = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
  };
  const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p);
  return (x + 0.05) / (y + 0.05);
}

/** Equipment key → its name in the app's language. */
export function equipmentName(key) { return key ? t('equipment.' + key) : null; }

/** A journal tag's colour: its own when the lifter picked one, else its slot of the palette in theme colours (as the app). */
export function tagColor(tag) {
  if (tag.customColor != null) return '#' + (tag.customColor >>> 0).toString(16).padStart(8, '0').slice(2);
  return ['var(--c-primary-text)', 'var(--c-tertiary)', 'var(--c-error)', 'var(--c-on-secondary-container)', 'var(--c-on-surface-variant)', 'var(--c-on-tertiary-container)'][
    Math.min(5, Math.max(0, tag.colorIndex || 0))];
}

/** A journal tag: a dot of its colour and its name. */
export function tagChip(tag) {
  return h('span', { class: 'chip tag-chip' }, h('span', { class: 'tag-dot', style: `background:${tagColor(tag)}`, 'aria-hidden': 'true' }), tag.name);
}

/** "★★★★☆" */
export function starsText(rating) { return '★'.repeat(rating) + '☆'.repeat(Math.max(0, 5 - rating)); }
