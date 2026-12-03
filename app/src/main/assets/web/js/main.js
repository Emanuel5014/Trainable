// Entry point: asks the phone who this browser is, loads language and colours, then shows either the
// pairing page or the dashboard with its menu.

import { api } from './api.js';
import { initI18n, t } from './i18n.js';
import { initTheme, choice, nextChoice, setChoice, onThemeChange } from './theme.js';
import { initRouter, resolve } from './router.js';
import { h, icon } from './ui.js';
import { renderPair } from './pages/pair.js';
import { renderSoon } from './pages/soon.js';

const app = document.getElementById('app');
let session = null;

const SECTIONS = [
  { path: '/', key: 'overview', icon: 'home' },
  { path: '/workouts', key: 'workouts', icon: 'history' },
  { path: '/exercises', key: 'exercises', icon: 'fitness_center' },
  { path: '/routines', key: 'routines', icon: 'notes' },
  { path: '/analytics', key: 'analytics', icon: 'insights' },
  { path: '/body', key: 'body', icon: 'monitor_weight' },
  { path: '/data', key: 'data', icon: 'import_export' },
];

async function boot() {
  try {
    session = await api('/session');
  } catch {
    session = null;
  }
  await initI18n(session ? session.app.language : (navigator.language || 'en').slice(0, 2));
  document.querySelector('.skip-link').textContent = t('skip');
  await initTheme(api);
  app.removeAttribute('aria-busy');
  if (!session) return showOffline();
  if (!session.browser) return showPair();
  showShell();
}

function showOffline() {
  document.title = 'Trainable';
  app.replaceChildren(
    h('main', { id: 'main', class: 'pair-wrap' },
      h('section', { class: 'pair-card' },
        h('img', { class: 'logo', src: '/icon.svg', alt: '' }),
        h('h1', {}, t('error.title')),
        h('p', { class: 'body-s', style: 'font-size:16px;line-height:24px' }, t('error.offline')),
        h('button', { type: 'button', class: 'btn btn-primary btn-wide', onclick: () => location.reload() }, icon('refresh'), t('error.retry')),
      ),
    ),
  );
}

function showPair() {
  document.title = t('pair.title') + ' · Trainable';
  renderPair(app, {
    onPaired: async () => {
      session = await api('/session');
      if (location.pathname === '/pair') history.replaceState(null, '', '/');
      showShell();
    },
  });
}

window.addEventListener('trainable:unpaired', () => {
  if (session) session.browser = null;
  showPair();
});

function showShell() {
  const main = h('main', { id: 'main', class: 'main' });
  const links = SECTIONS.map((s) => h('a', {
    class: 'nav-link', href: s.path, dataset: { path: s.path }, 'aria-label': t('nav.' + s.key), title: t('nav.' + s.key),
  }, icon(s.icon), h('span', { 'aria-hidden': 'true' }, t('nav.' + s.key))));
  const themeBtn = h('button', { type: 'button', class: 'icon-btn', onclick: () => setChoice(nextChoice()) });
  const drawTheme = () => {
    const c = choice();
    themeBtn.replaceChildren(icon({ auto: 'brightness_auto', light: 'light_mode', dark: 'dark_mode' }[c]));
    themeBtn.setAttribute('aria-label', t('theme.' + c));
    themeBtn.title = t('theme.' + c);
  };
  drawTheme();
  onThemeChange(drawTheme);

  const b = session.browser;
  const nav = h('nav', { class: 'nav', 'aria-label': t('nav.sections') },
    h('a', { class: 'brand', href: '/' },
      h('img', { src: '/icon.svg', alt: '' }),
      h('span', { class: 'brand-text' },
        h('span', { class: 'brand-name' }, 'Trainable'),
        h('span', { class: 'brand-sub' }, t('nav.connected')),
      ),
    ),
    h('ul', { class: 'nav-list' }, links.map((a) => h('li', {}, a))),
    h('div', { class: 'nav-foot' },
      h('a', { class: 'btn btn-tonal', href: '/live', 'aria-label': t('nav.live') }, icon('tv'), h('span', {}, t('nav.live'))),
      h('div', { class: 'device-card' },
        h('span', { class: 'dot', 'aria-hidden': 'true' }),
        h('span', { class: 'who' }, h('strong', {}, b.name), h('span', {}, t(b.canEdit ? 'device.edit' : 'device.read'))),
        h('span', { class: 'device-actions' },
          themeBtn,
          h('button', { type: 'button', class: 'icon-btn', 'aria-label': t('device.logout'), title: t('device.logout'), onclick: logout }, icon('logout')),
        ),
      ),
      h('p', { class: 'body-s version', style: 'padding:0 8px' }, 'Trainable ' + session.app.appVersion),
    ),
  );
  // On phones the menu is a bottom bar: live screen, theme and disconnect move to a bar at the top.
  const phoneThemeBtn = h('button', { type: 'button', class: 'icon-btn', onclick: () => setChoice(nextChoice()) });
  const drawPhoneTheme = () => {
    const c = choice();
    phoneThemeBtn.replaceChildren(icon({ auto: 'brightness_auto', light: 'light_mode', dark: 'dark_mode' }[c]));
    phoneThemeBtn.setAttribute('aria-label', t('theme.' + c));
  };
  drawPhoneTheme();
  onThemeChange(drawPhoneTheme);
  const topbar = h('header', { class: 'topbar' },
    h('a', { class: 'brand', href: '/', 'aria-label': 'Trainable' }, h('img', { src: '/icon.svg', alt: '' })),
    h('span', { class: 'topbar-actions' },
      h('a', { class: 'icon-btn', href: '/live', 'aria-label': t('nav.live'), title: t('nav.live') }, icon('tv')),
      phoneThemeBtn,
      h('button', { type: 'button', class: 'icon-btn', 'aria-label': t('device.logout'), onclick: logout }, icon('logout')),
    ),
  );
  app.replaceChildren(h('div', { class: 'shell' }, nav, h('div', { class: 'content' }, topbar, main)));

  const routes = [
    ...SECTIONS.map((s) => ({ path: s.path, section: s })),
    { path: '/live', live: true },
    { path: '/pair', redirect: '/' },
    { path: '.*', notFound: true, section: SECTIONS[0] },
  ];
  initRouter(routes, (route) => {
    if (route.redirect) { history.replaceState(null, '', route.redirect); return resolve(); }
    const s = route.live ? { key: 'live', icon: 'tv', path: '/live' } : route.section;
    links.forEach((a) => { if (a.dataset.path === s.path) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current'); });
    document.title = t('nav.' + s.key) + ' · Trainable';
    renderSoon(main, { title: t('nav.' + s.key), eyebrow: t('eyebrow.' + s.key), iconName: s.icon });
    const h1 = main.querySelector('h1');
    if (h1 && document.activeElement !== document.body) h1.focus({ preventScroll: true });
    window.scrollTo(0, 0);
  });
  resolve();
}

async function logout() {
  if (!window.confirm(t('device.logoutConfirm'))) return;
  try { await api('/logout', { method: 'POST' }); } catch { /* already gone */ }
  session.browser = null;
  showPair();
}

boot();
