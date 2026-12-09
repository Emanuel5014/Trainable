// A full-screen photo viewer: one photo at a time, arrows and keys to move, a click to zoom in and drag around.

import { t } from './i18n.js';
import { h, icon } from './ui.js';

/**
 * Opens [urls] at [start]. [title] names the photos for screen readers ("Scheda 1 GIORNO"); [alt](i) the text of
 * the i-th photo.
 */
export function openViewer(urls, start = 0, { title = '', alt = (i) => t('viewer.photoN', { n: i + 1, total: urls.length }) } = {}) {
  if (!urls.length) return;
  let index = Math.min(Math.max(0, start), urls.length - 1);
  let zoomed = false;
  const img = h('img', { class: 'viewer-img', alt: '', draggable: 'false' });
  const stage = h('div', { class: 'viewer-stage' }, img);
  const counter = h('span', { class: 'viewer-count', 'aria-live': 'polite' });
  const prev = h('m3e-icon-button', { class: 'viewer-nav prev', 'aria-label': t('viewer.prev'), onclick: () => go(-1) }, icon('chevron_left'));
  const next = h('m3e-icon-button', { class: 'viewer-nav next', 'aria-label': t('viewer.next'), onclick: () => go(1) }, icon('chevron_right'));
  const zoom = h('m3e-icon-button', { 'aria-label': t('viewer.zoom'), onclick: () => setZoom(!zoomed) }, icon('zoom_in'));
  const open = h('m3e-icon-button', { 'aria-label': t('viewer.original'), onclick: () => window.open(urls[index], '_blank', 'noopener') }, icon('open_in_new'));
  const close = h('m3e-icon-button', { 'aria-label': t('common.close'), onclick: () => dlg.close() }, icon('close'));
  const strip = urls.length > 1 ? h('div', { class: 'viewer-strip', role: 'group', 'aria-label': title || t('viewer.photos') },
    urls.map((u, i) => h('button', { type: 'button', class: 'viewer-thumb', 'aria-label': alt(i), onclick: () => show(i) },
      h('img', { src: u, alt: '', loading: 'lazy', decoding: 'async' })))) : null;
  const dlg = h('dialog', { class: 'viewer', 'aria-label': title || t('viewer.photos') },
    h('div', { class: 'viewer-bar' }, h('strong', { class: 'viewer-title' }, title), counter, zoom, open, close),
    stage,
    urls.length > 1 ? [prev, next] : null,
    strip,
  );

  function show(i) {
    index = (i + urls.length) % urls.length;
    setZoom(false);
    img.classList.add('loading');
    img.onload = () => img.classList.remove('loading');
    img.onerror = () => { img.classList.remove('loading'); img.classList.add('broken'); };
    img.classList.remove('broken');
    img.src = urls[index];
    img.alt = alt(index);
    counter.textContent = urls.length > 1 ? `${index + 1} / ${urls.length}` : '';
    if (strip) [...strip.children].forEach((b, j) => b.setAttribute('aria-current', String(j === index)));
    strip?.children[index]?.scrollIntoView({ block: 'nearest', inline: 'center', behavior: 'smooth' });
  }
  function go(d) { show(index + d); }
  function setZoom(on, e) {
    zoomed = on;
    stage.classList.toggle('zoomed', on);
    zoom.replaceChildren(icon(on ? 'zoom_out' : 'zoom_in'));
    zoom.setAttribute('aria-label', t(on ? 'viewer.fit' : 'viewer.zoom'));
    if (on && e) {
      // Zoom on the point clicked
      requestAnimationFrame(() => {
        const r = img.getBoundingClientRect();
        stage.scrollLeft = (e.offsetX / img.clientWidth) * r.width - stage.clientWidth / 2;
        stage.scrollTop = (e.offsetY / img.clientHeight) * r.height - stage.clientHeight / 2;
      });
    }
  }

  // Click: zoom in where clicked, click again to fit; drag to move around when zoomed
  let drag = null;
  img.addEventListener('pointerdown', (e) => { drag = { x: e.clientX, y: e.clientY, l: stage.scrollLeft, t: stage.scrollTop, moved: false }; });
  window.addEventListener('pointermove', onMove);
  function onMove(e) {
    if (!drag || !zoomed) return;
    const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (Math.abs(dx) + Math.abs(dy) > 4) drag.moved = true;
    stage.scrollLeft = drag.l - dx;
    stage.scrollTop = drag.t - dy;
  }
  img.addEventListener('click', (e) => { if (!drag?.moved) setZoom(!zoomed, e); drag = null; });
  // Swipe on touch screens
  let touch = null;
  stage.addEventListener('touchstart', (e) => { if (!zoomed) touch = e.touches[0].clientX; }, { passive: true });
  stage.addEventListener('touchend', (e) => {
    if (touch == null) return;
    const dx = e.changedTouches[0].clientX - touch; touch = null;
    if (Math.abs(dx) > 50 && urls.length > 1) go(dx < 0 ? 1 : -1);
  });
  dlg.addEventListener('keydown', (e) => {
    if (e.key === 'ArrowRight') { go(1); e.preventDefault(); }
    else if (e.key === 'ArrowLeft') { go(-1); e.preventDefault(); }
  });
  dlg.addEventListener('click', (e) => { if (e.target === dlg) dlg.close(); });
  dlg.addEventListener('close', () => { window.removeEventListener('pointermove', onMove); dlg.remove(); });

  document.body.append(dlg);
  dlg.showModal();
  show(index);
  close.focus();
}
