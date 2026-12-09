// What the editors read from their text fields and write back into them: times, numbers, weights in the user's unit.

import * as f from './format.js';
import { language } from './i18n.js';

const LB = 2.20462;

/** "1:30" / "90" / "1:02:30" → seconds; 0 for an empty field; null when it is not a time. */
export function parseClock(text) {
  const s = String(text ?? '').trim();
  if (s === '') return 0;
  const m = s.match(/^(\d{1,4})(?::(\d{1,2}))?(?::(\d{1,2}))?$/);
  if (!m) return null;
  if (m[3] !== undefined) return Number(m[1]) * 3600 + Number(m[2]) * 60 + Number(m[3]);
  return m[2] === undefined ? Number(m[1]) : Number(m[1]) * 60 + Number(m[2]);
}

/** Seconds as the field shows them ("1:30", "1:02:30"); "0:00" for none. */
export const clockText = (sec) => (sec ? f.clock(sec) : '0:00');

/** A number as a field shows it: the decimal mark of the language, no thousands separator (it would read as decimals). */
export const fieldNum = (v, max = 2) => (v == null ? '' : new Intl.NumberFormat(language(), { maximumFractionDigits: max, useGrouping: false }).format(v));

/** A number typed with a dot or a comma; null for an empty field or one that is not a number. */
export function num(text) {
  const raw = String(text ?? '').trim();
  const v = Number(raw.replace(',', '.'));
  return raw === '' || !Number.isFinite(v) ? null : v;
}

/** A weight typed in the user's unit, in kg. */
export const toKg = (v) => (v == null ? null : f.weightUnit() === 'lb' ? v / LB : v);

/** A weight in kg as the field shows it in the user's unit. */
export const fromKg = (kg) => (kg == null ? '' : fieldNum(f.weightUnit() === 'lb' ? kg * LB : kg));
