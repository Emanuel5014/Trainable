// Numbers, weights and dates in the app's language and weight unit. The phone always sends kg and epoch ms.

import { language } from './i18n.js';

let unit = 'kg';
export function setUnit(u) { unit = u === 'lbs' || u === 'lb' ? 'lb' : 'kg'; }
export function weightUnit() { return unit; }

const KG_TO_LB = 2.20462;
const nf = (max = 1, min = 0) => new Intl.NumberFormat(language(), { maximumFractionDigits: max, minimumFractionDigits: min });

export function num(v, max = 1) { return nf(max).format(v); }

/** "100 kg" / "220,5 lb" */
export function weight(kg, { max = 1 } = {}) {
  const v = unit === 'lb' ? kg * KG_TO_LB : kg;
  return `${nf(max).format(v)} ${unit}`;
}

/** A weight without its unit (for "100 × 5"). */
export function weightValue(kg, max = 1) { return nf(max).format(unit === 'lb' ? kg * KG_TO_LB : kg); }

/** Volume: tonnes from 1000 kg ("18,4 t"), else kg; pounds stay pounds ("40.6k lb"). */
export function volume(kg) {
  if (unit === 'lb') {
    const lb = kg * KG_TO_LB;
    return lb >= 10000 ? `${nf(1).format(lb / 1000)}k lb` : `${nf(0).format(lb)} lb`;
  }
  return kg >= 1000 ? `${nf(1).format(kg / 1000)} t` : `${nf(0).format(kg)} kg`;
}

/** "1 h 12" or "45 min" */
export function duration(ms) {
  const min = Math.round(ms / 60000);
  const h = Math.floor(min / 60);
  return h > 0 ? `${h} h ${String(min % 60).padStart(2, '0')}` : `${min} min`;
}

/** "1:24" or "1:02:05" */
export function clock(seconds) {
  const s = Math.max(0, Math.round(seconds));
  const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), r = s % 60;
  return h ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}` : `${m}:${String(r).padStart(2, '0')}`;
}

export function km(v) { return `${nf(2).format(v)} km`; }

export function date(t, opts = { day: 'numeric', month: 'short', year: 'numeric' }) {
  return new Intl.DateTimeFormat(language(), opts).format(new Date(t));
}
export const dayNum = (t) => date(t, { day: 'numeric' });
export const monthShort = (t) => date(t, { month: 'short' }).replace('.', '').toUpperCase();
export const weekdayShort = (t) => date(t, { weekday: 'short' }).replace('.', '').toUpperCase();
export const weekdayNarrow = (t) => date(t, { weekday: 'narrow' });
export const monthYear = (t) => date(t, { month: 'long', year: 'numeric' });
export const longDay = (t) => date(t, { weekday: 'long', day: 'numeric', month: 'long' });
export const time = (t) => date(t, { hour: '2-digit', minute: '2-digit' });

/** "2 giorni fa", "tra 3 giorni", "oggi" */
export function relativeDays(t, now = Date.now()) {
  const days = Math.round((startOfDay(t) - startOfDay(now)) / 86400000);
  return new Intl.RelativeTimeFormat(language(), { numeric: 'auto' }).format(days, 'day');
}
function startOfDay(t) { const d = new Date(t); d.setHours(0, 0, 0, 0); return d.getTime(); }

export function daysUntil(t, now = Date.now()) { return Math.round((startOfDay(t) - startOfDay(now)) / 86400000); }
