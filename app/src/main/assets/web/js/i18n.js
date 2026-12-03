// Strings in the app's language (one JSON file per language), English for anything missing.

const SUPPORTED = ['en', 'it', 'de', 'es', 'fr', 'pt', 'tr'];
let strings = {};
let fallback = {};
let lang = 'en';

async function load(code) {
  const res = await fetch(`/i18n/${code}.json`);
  if (!res.ok) throw new Error('missing ' + code);
  return res.json();
}

export async function initI18n(language) {
  lang = SUPPORTED.includes(language) ? language : 'en';
  fallback = await load('en');
  strings = lang === 'en' ? fallback : await load(lang).catch(() => fallback);
  document.documentElement.lang = lang;
}

/** The string for [key], with {name} placeholders filled from [vars]. */
export function t(key, vars) {
  let s = strings[key] ?? fallback[key] ?? key;
  if (vars) for (const [k, v] of Object.entries(vars)) s = s.replaceAll(`{${k}}`, String(v));
  return s;
}

export function language() { return lang; }
