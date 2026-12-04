// The app's colours. The phone sends every Material role for light and dark plus its own choice
// (auto, light or dark); this browser may override the choice, remembered in localStorage.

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
  const roles = theme && theme[scheme];
  if (roles) {
    // --c-* for the page's own styles, --md-sys-color-* for the M3E components: the same colours, the app's
    for (const [role, hex] of Object.entries(roles)) {
      root.style.setProperty('--c-' + role, hex);
      root.style.setProperty('--md-sys-color-' + role, hex);
    }
    root.style.setProperty('--c-primary-text', readable(roles.primary, roles['surface-container'], roles['on-surface']));
    // The membership card washes a colour over the card and writes on it in the app's dark ink; where the app's
    // colour is too dark for that ink (the default blue in the dark scheme) the page writes in white instead.
    for (const role of ['primary', 'tertiary', 'error']) {
      const wash = mix(roles['surface-container-highest'], roles[role], 0.75);
      root.style.setProperty('--c-ink-on-' + role, contrast('#1a1a1a', wash) >= contrast('#ffffff', wash) ? '#1a1a1a' : '#ffffff');
    }
  }
  const meta = document.querySelector('meta[name="theme-color"]') || document.head.appendChild(Object.assign(document.createElement('meta'), { name: 'theme-color' }));
  meta.content = roles ? roles['surface-container-low'] : '#141317';
  syncM3e(scheme, roles);
  listeners.forEach((fn) => fn(c, scheme));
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

// Brand-coloured text must read at 4.5:1 on cards. The app's default blue is too dark on the dark surface, so it is
// moved toward the text colour, a step at a time, until it passes.
function readable(color, background, toward) {
  if (!color || !background || !toward) return color;
  for (let i = 0; i <= 10; i++) {
    const c = mix(color, toward, i / 10);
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
