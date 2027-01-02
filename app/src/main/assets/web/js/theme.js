// The app's style and colours. The phone sends its style (Ritmo or Material 3), the colours of its cards, tiles and
// buttons and every Material role, for light and dark, plus its own choice (auto, light or dark); this browser may
// override only the choice, remembered in localStorage.

const KEY = 'trainable.scheme';
let theme = null;
const media = window.matchMedia('(prefers-color-scheme: dark)');
const listeners = new Set();
let forced = null;

export async function initTheme(api) {
  try { theme = await api('/theme'); } catch { theme = null; }
  apply();
  media.addEventListener('change', () => { if (choice() === 'auto') apply(); });
}

/** auto, light or dark: this browser's own pick, else the app's. */
export function choice() {
  const own = localStorage.getItem(KEY);
  if (own === 'auto' || own === 'light' || own === 'dark') return own;
  return theme ? theme.mode : 'auto';
}

export function setChoice(value) {
  localStorage.setItem(KEY, value);
  apply();
}

export function nextChoice() {
  const order = ['auto', 'light', 'dark'];
  return order[(order.indexOf(choice()) + 1) % order.length];
}

/** Shows [scheme] whatever the choice (the live screen is always dark); null goes back to the choice. */
export function forceScheme(scheme) {
  if (forced === scheme) return;
  forced = scheme;
  apply();
}

export function onThemeChange(fn) { listeners.add(fn); return () => listeners.delete(fn); }

function apply() {
  const c = choice();
  const scheme = forced || (c === 'auto' ? (media.matches ? 'dark' : 'light') : c);
  const root = document.documentElement;
  root.dataset.scheme = scheme;
  root.dataset.style = theme && theme.style ? theme.style : 'ritmo';
  root.toggleAttribute('data-mono', !!(theme && theme.mono));
  const roles = theme && theme[scheme];
  const look = theme && theme[scheme + 'Look'];
  let drawn = null;
  if (roles && look && look.page) {
    drawn = paint(look, roles, { ritmo: theme.style === 'ritmo', dark: scheme === 'dark' });
    for (const [name, value] of Object.entries(drawn.own)) root.style.setProperty('--' + name, value);
    // --c-* for the page's own styles, --md-sys-color-* for the M3E components: the same colours, the app's
    for (const [role, hex] of Object.entries(drawn.roles)) {
      root.style.setProperty('--c-' + role, hex);
      root.style.setProperty('--md-sys-color-' + role, hex);
    }
  }
  const meta = document.querySelector('meta[name="theme-color"]') || document.head.appendChild(Object.assign(document.createElement('meta'), { name: 'theme-color' }));
  meta.content = drawn ? drawn.own.page : scheme === 'light' ? '#ffffff' : '#000000';
  syncM3e(scheme, drawn && drawn.roles);
  listeners.forEach((fn) => fn(c, scheme));
}

/**
 * The page's colours from the [look] the phone sends (its cards, tiles and buttons in the style in use), and the
 * Material [roles] turned to that look for the M3E components. What is added here is what a wide page needs and the
 * phone does not have: a solid tone for each see-through one, the selected row, the days already trained.
 */
function paint(look, roles, { ritmo, dark }) {
  const card = look.card, on = look.on;
  const track = over(look.track, card), inner = over(look.row, card);
  // Shapes and big things take the phone's accent as it is; small words a shade of it that can be read
  const accent = readable(look.accent, inner, on);
  // Material's "done" is nearly the grey of an empty track: a day or a set done takes more of the accent to be seen
  const did = ritmo ? look.done : mix(track, accent, dark ? 0.45 : 0.38);
  const soft = ritmo ? mix(card, look.action, 0.16) : mix(card, accent, dark ? 0.3 : 0.2);
  const red = ritmo ? (dark ? '#ff453a' : '#d92c22') : roles.error;
  const own = {
    page: look.page, on, onv: look['on-variant'], accent: look.accent, 'accent-text': accent,
    g0: look['gradient-start'], g1: look['gradient-end'], 'on-g': look['on-gradient'],
    action: look.action, 'on-action': look['on-action'], tile: look.tile, 'on-tile': look['on-tile'],
    pill: ritmo ? look.action : look.done, 'on-pill': ritmo ? look['on-action'] : readable(look['on-done'], look.done, on),
    did, 'on-did': ink(did), card, inner, track, sep: look.separator, row: look.row, chip: on + '1f',
    soft, 'on-soft': ritmo ? readable(look.accent, soft, on) : on, sel: mix(card, look.action, dark ? 0.16 : 0.1),
    peek: look.peek, red, veil: look.veil,
    // Warnings and what is not saved yet
    warn: readable('#ffa94d', card, on),
    // The covers of the routines and of their groups, by role
    'cover-0': look.tile, 'on-cover-0': look['on-tile'], 'cover-1': look.done, 'on-cover-1': look['on-done'],
  };
  own['cover-2'] = ritmo ? mix(look.tile, look.done, 0.5) : roles['tertiary-container'];
  own['on-cover-2'] = ritmo ? ink(own['cover-2']) : roles['on-tertiary-container'];
  const all = {
    ...roles,
    background: look.page, surface: look.page, 'surface-dim': look.page, 'surface-container-lowest': look.page,
    'surface-container-low': card, 'surface-container': card, 'surface-container-high': inner, 'surface-container-highest': track,
    'on-background': on, 'on-surface': on, 'on-surface-variant': own.onv,
    primary: look.action, 'on-primary': own['on-action'], 'primary-container': look.tile, 'on-primary-container': own['on-tile'],
    'secondary-container': soft, 'on-secondary-container': own['on-soft'],
    'outline-variant': over(look.separator, card), outline: mix(card, on, 0.4), error: red, 'on-error': ink(red),
  };
  return { own, roles: all };
}

/** Dark or white text on [color], whichever reads better. */
function ink(color) { return contrast('#0b0b10', color) >= contrast('#ffffff', color) ? '#0b0b10' : '#ffffff'; }

/** A see-through `#rrggbbaa` laid over a solid [base]. */
function over(color, base) {
  return color.length === 9 ? mix(base, color.slice(0, 7), parseInt(color.slice(7), 16) / 255) : color;
}

// M3E's own theme element gives the components their shapes, type scale and spring motion, and the few colour
// roles the phone does not send (derived from the app's primary); every role the phone sends is set above.
function syncM3e(scheme, roles) {
  let el = document.querySelector('m3e-theme');
  if (!el) {
    el = document.createElement('m3e-theme');
    el.setAttribute('motion', 'expressive');
    document.body.prepend(el);
  }
  el.setAttribute('scheme', scheme);
  if (roles && roles.primary) el.setAttribute('color', roles.primary);
}

// Coloured text must read at 4.5:1 on cards. The app's default blue is too dark on the dark surface, so it is moved
// toward the text colour, a step at a time, until it passes.
function readable(color, background, toward) {
  if (!color || !background || !toward) return color;
  for (let i = 0; i <= 20; i++) {
    const c = mix(color, toward, i / 20);
    if (contrast(c, background) >= 4.5) return c;
  }
  return toward;
}

function rgb(hex) {
  const n = parseInt(hex.slice(1), 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function mix(a, b, p) {
  const x = rgb(a), y = rgb(b);
  return '#' + x.map((v, i) => Math.round(v + (y[i] - v) * p).toString(16).padStart(2, '0')).join('');
}

function luminance(hex) {
  const [r, g, b] = rgb(hex).map((v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4; });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contrast(a, b) {
  const [x, y] = [luminance(a), luminance(b)].sort((m, n) => n - m);
  return (x + 0.05) / (y + 0.05);
}
