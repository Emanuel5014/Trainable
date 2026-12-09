// Entry point: asks the phone who this browser is, loads language and colours, then shows either the
// pairing page or the dashboard with its menu.

import { api } from './api.js';
import { initI18n, t } from './i18n.js';
import { initTheme, choice, nextChoice, setChoice, onThemeChange, forceScheme } from './theme.js';
import { initRouter, resolve } from './router.js';
import { h, icon, slotIcon } from './ui.js';
import { renderPair } from './pages/pair.js';
import { renderSoon } from './pages/soon.js';
import { renderOverview } from './pages/overview.js';
import { renderExercises, renderExercise } from './pages/exercises.js';
import { renderRoutines, renderRoutine } from './pages/routines.js';
import { renderWorkouts } from './pages/workouts.js';
import { renderAnalytics } from './pages/analytics.js';
import { renderBody } from './pages/body.js';
import { renderData } from './pages/data.js';
import { setUnit } from './format.js';
import { setSession } from './session.js';
import { renderRoutineEditor } from './pages/editor.js';
import { renderWorkoutEditor } from './pages/workout-editor.js';
import { renderLive, stopLive } from './pages/live.js';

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
  if (session) setUnit(session.app.weightUnit);
  setSession(session);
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
        h('m3e-button', { variant: 'filled', size: 'medium', class: 'wide', onclick: () => location.reload() }, icon('refresh'), t('error.retry')),
      ),
    ),
  );
}

function showPair() {
  document.title = t('pair.title') + ' · Trainable';
  renderPair(app, {
    onPaired: async () => {
      session = await api('/session');
      setSession(session);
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
  const navItem = (s) => h('m3e-nav-item', { href: s.path, dataset: { path: s.path } }, slotIcon(s.icon), t('nav.' + s.key));
  const railItems = SECTIONS.map(navItem);
  // A bottom bar holds five destinations at most: on phones Body and Data move to the menu at the top
  const barItems = SECTIONS.slice(0, 5).map(navItem);

  const themeIcon = () => ({ auto: 'brightness_auto', light: 'light_mode', dark: 'dark_mode' }[choice()]);
  const themeBtn = h('m3e-icon-button', { id: 'theme-btn', onclick: () => setChoice(nextChoice()) });
  const themeTip = h('m3e-tooltip', { for: 'theme-btn' });
  const themeItem = h('m3e-menu-item', { onclick: () => setChoice(nextChoice()) });
  const drawTheme = () => {
    const label = t('theme.' + choice());
    themeBtn.replaceChildren(icon(themeIcon()));
    themeBtn.setAttribute('aria-label', label);
    themeTip.textContent = label;
    themeItem.replaceChildren(slotIcon(themeIcon()), label);
  };
  drawTheme();
  onThemeChange(drawTheme);

  const b = session.browser;
  const rail = h('m3e-nav-rail', { class: 'rail', 'aria-label': t('nav.sections') },
    h('m3e-fab', { class: 'rail-live', variant: 'primary', size: 'small', href: '/live', 'aria-label': t('nav.live') },
      icon('tv'), h('span', { slot: 'label' }, t('nav.live'))),
    railItems,
  );
  const side = h('aside', { class: 'side' },
    h('a', { class: 'brand', href: '/', 'aria-label': 'Trainable' },
      h('img', { src: '/icon.svg', alt: '' }),
      h('span', { class: 'brand-text' },
        h('span', { class: 'brand-name' }, 'Trainable'),
        h('span', { class: 'brand-sub' }, h('span', { class: 'dot', 'aria-hidden': 'true' }), t('nav.connected')),
      ),
    ),
    rail,
    h('div', { class: 'rail-foot' },
      h('div', { class: 'device-card' },
        h('m3e-shape', { class: 'device-shape', name: '7-sided-cookie', 'aria-hidden': 'true' }, icon(b.canEdit ? 'edit' : 'visibility')),
        h('span', { class: 'who' }, h('strong', {}, b.name), h('span', {}, t(b.canEdit ? 'device.edit' : 'device.read'))),
        h('span', { class: 'device-actions' },
          themeBtn, themeTip,
          h('m3e-icon-button', { id: 'logout-btn', 'aria-label': t('device.logout'), onclick: logout }, icon('logout')),
          h('m3e-tooltip', { for: 'logout-btn' }, t('device.logout')),
        ),
      ),
      h('p', { class: 'body-s version' }, 'Trainable ' + session.app.appVersion),
    ),
  );
  // Labels beside the icons on wide windows, under them on medium ones
  const wide = window.matchMedia('(min-width: 1200px)');
  const setMode = () => rail.setAttribute('mode', wide.matches ? 'expanded' : 'compact');
  setMode();
  wide.addEventListener('change', setMode);

  // On phones: a bar at the bottom, and at the top the logo, the live screen and a menu with the rest
  const bar = h('m3e-nav-bar', { class: 'bottom-bar', mode: 'compact', 'aria-label': t('nav.sections') }, barItems);
  const moreItems = SECTIONS.slice(5).map((s) => h('m3e-menu-item', { href: s.path }, slotIcon(s.icon), t('nav.' + s.key)));
  const topbar = h('header', { class: 'topbar' },
    h('a', { class: 'brand', href: '/', 'aria-label': 'Trainable' }, h('img', { src: '/icon.svg', alt: '' })),
    h('span', { class: 'topbar-actions' },
      h('m3e-icon-button', { variant: 'tonal', href: '/live', 'aria-label': t('nav.live') }, icon('tv')),
      h('m3e-icon-button', { 'aria-label': t('nav.more') }, icon('more_vert'), h('m3e-menu-trigger', { for: 'more-menu' })),
      h('m3e-menu', { id: 'more-menu' },
        moreItems,
        h('m3e-divider', {}),
        themeItem,
        h('m3e-menu-item', { onclick: logout }, slotIcon('logout'), t('device.logout')),
      ),
    ),
  );
  app.replaceChildren(h('div', { class: 'shell' }, side, h('div', { class: 'content' }, topbar, main), bar));
  const links = [...railItems, ...barItems];

  const PAGES = {
    overview: renderOverview,
    workouts: renderWorkouts,
    exercises: renderExercises,
    routines: renderRoutines,
    analytics: renderAnalytics,
    body: renderBody,
    data: renderData,
  };
  const routes = [
    ...SECTIONS.map((s) => ({ path: s.path, section: s, render: PAGES[s.key] })),
    { path: '/workouts/:id/edit', section: SECTIONS[1], render: renderWorkoutEditor, detail: true },
    { path: '/workouts/:id', section: SECTIONS[1], render: renderWorkouts, detail: true },
    { path: '/exercises/:id', section: SECTIONS[2], render: renderExercise, detail: true },
    { path: '/routines/:id/edit', section: SECTIONS[3], render: renderRoutineEditor, detail: true },
    { path: '/routines/:id', section: SECTIONS[3], render: renderRoutine, detail: true },
    { path: '/live', live: true, render: renderLive },
    { path: '/pair', redirect: '/' },
    { path: '.*', notFound: true, section: SECTIONS[0], render: renderOverview },
  ];
  initRouter(routes, async (route, params) => {
    if (route.redirect) { history.replaceState(null, '', route.redirect); return resolve(); }
    const s = route.live ? { key: 'live', icon: 'tv', path: '/live' } : route.section;
    // The live screen takes the whole window, always dark; leaving it stops its stream
    if (!route.live) stopLive();
    document.body.classList.toggle('live-mode', !!route.live);
    forceScheme(route.live ? 'dark' : null);
    links.forEach((a) => { a.selected = a.dataset.path === s.path; });
    document.title = t('nav.' + s.key) + ' · Trainable';
    // A fresh container per visit: a slow answer for the page left behind lands in a detached node.
    const view = h('div', { class: 'view' });
    main.replaceChildren(view);
    window.scrollTo(0, 0);
    const moved = document.activeElement !== document.body;
    if (route.render) await route.render(view, params);
    else renderSoon(view, { title: t('nav.' + s.key), eyebrow: t('eyebrow.' + s.key), iconName: s.icon });
    const h1 = view.querySelector('h1');
    if (h1 && view.isConnected && moved) h1.focus({ preventScroll: true });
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
