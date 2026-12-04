// Corpo: body weight, the physical checks and their photos side by side. Only for a browser the phone gave the
// body permission to; checks protected on the phone (vault, fingerprint/PIN) stay closed here.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon } from '../ui.js';
import * as f from '../format.js';
import { lineChart } from '../charts.js';
import { pageHead, loading, errorState, emptyState } from '../parts.js';

const RANGES = [['6m', 183], ['1y', 366], ['all', null]];
let range = '6m';

const photoUrl = (checkId, index) => `/api/v2/body/checks/${checkId}/photos/${index}`;

export async function renderBody(main) {
  const head = pageHead({ eyebrow: t('eyebrow.body'), title: t('nav.body') });
  main.replaceChildren(h('div', { class: 'page' }, head, loading()));
  let d;
  try {
    d = await api('/body');
  } catch (e) {
    const body = e && e.code === 'no_body_access'
      ? emptyState('lock', t('body.noAccessTitle'), t('body.noAccessText'))
      : errorState(e, () => renderBody(main));
    main.replaceChildren(h('div', { class: 'page' }, head, body));
    return;
  }
  const withPhotos = d.checks.filter((c) => c.photos > 0);
  main.replaceChildren(h('div', { class: 'page' },
    pageHead({
      eyebrow: t('eyebrow.body'),
      title: t('nav.body'),
      actions: d.locked ? null : h('span', { class: 'chip chip-quiet notice' }, icon('lock'), t('body.permissionNote')),
    }),
    weightCard(d),
    d.locked
      ? h('section', { class: 'card empty' }, icon('lock'), h('h2', { class: 'title-l' }, t('body.lockedTitle')), h('p', {}, t('body.locked_' + d.locked)))
      : d.checks.length
        ? h('div', { class: 'body-layout' }, checksCard(d.checks), withPhotos.length >= 2 ? compareCard(withPhotos) : null)
        : emptyState('monitor_weight', t('body.noChecksTitle'), t('body.noChecksText')),
  ));
}

// region Weight

function weightCard(d) {
  const body = h('div', {});
  const head = h('strong', { class: 'row-value' });
  const buttons = RANGES.map(([k]) => h('button', { type: 'button', class: 'filter-chip', dataset: { key: k }, onclick: () => { range = k; draw(); } }, t('period.' + k)));
  // The weight logs make the line; with fewer than two, the weights of the checks do
  const logs = d.weights;
  const checkWeights = d.checks.filter((c) => c.weightKg != null).map((c) => ({ t: c.timestamp, v: c.weightKg })).sort((a, b) => a.t - b.t);
  const line = logs.length >= 2 ? logs : checkWeights;
  function draw() {
    buttons.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.key === range)));
    const days = RANGES.find(([k]) => k === range)[1];
    const from = days ? Date.now() - days * 86400000 : 0;
    const pts = line.filter((p) => p.t >= from);
    head.replaceChildren();
    if (pts.length) {
      const last = pts[pts.length - 1], change = last.v - pts[0].v;
      head.append(f.weight(last.v), pts.length > 1 ? h('span', { class: 'delta' }, ' ' + (change > 0 ? '+' : change < 0 ? '−' : '±') + f.weight(Math.abs(change))) : '');
    }
    if (pts.length < 2) {
      body.replaceChildren(h('p', { class: 'empty-inline' }, t(line.length ? 'body.weightFew' : 'body.weightNone')));
      return;
    }
    const marks = d.checks.filter((c) => c.photos > 0 && c.timestamp >= from).map((c) => ({ t: c.timestamp, v: line === checkWeights ? c.weightKg : null }));
    body.replaceChildren(
      lineChart(pts, {
        height: 220,
        format: (v) => f.weight(v),
        dateFormat: (ts) => f.date(ts, { month: 'short', year: '2-digit' }),
        marks,
        label: t('body.weightLabel', { from: f.weight(pts[0].v), to: f.weight(pts[pts.length - 1].v), n: pts.length }),
      }),
      ...(marks.length ? [h('p', { class: 'body-s legend' }, h('span', { class: 'mark-dot', 'aria-hidden': 'true' }), t('body.marksNote'))] : []),
    );
  }
  draw();
  return h('section', { class: 'card stack', 'aria-labelledby': 'weight-title' },
    h('div', { class: 'card-head' },
      h('h2', { id: 'weight-title', class: 'card-eyebrow' }, t('body.weight')),
      head,
    ),
    h('div', { class: 'chip-row' }, buttons),
    body,
  );
}

// endregion

// region Checks

function checksCard(checks) {
  const detail = h('div', { class: 'check-detail' });
  const rows = checks.map((c) => {
    const meta = [];
    if (c.photos) meta.push(t('body.photosN', { n: c.photos }));
    if (c.note) meta.push(t('body.withNote'));
    return h('button', { type: 'button', class: 'list-row check-row', dataset: { id: String(c.id) }, onclick: () => select(c) },
      c.photos ? h('img', { class: 'thumb', src: photoUrl(c.id, 0), alt: '', loading: 'lazy', decoding: 'async' }) : h('span', { class: 'row-icon', 'aria-hidden': 'true' }, icon('monitor_weight')),
      h('span', { class: 'row-main' }, h('strong', {}, f.date(c.timestamp, { day: 'numeric', month: 'long', year: 'numeric' })), meta.length ? h('span', { class: 'row-meta' }, meta.join(' · ')) : null),
      c.weightKg != null ? h('strong', { class: 'row-value' }, f.weight(c.weightKg)) : null,
    );
  });
  function select(c) {
    rows.forEach((r) => r.setAttribute('aria-pressed', String(Number(r.dataset.id) === c.id)));
    detail.replaceChildren(...[
      h('h3', { class: 'title-s' }, f.date(c.timestamp, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })),
      c.weightKg != null ? h('p', { class: 'row-value' }, f.weight(c.weightKg)) : null,
      c.note ? h('p', { class: 'pre note' }, c.note) : null,
      c.photos ? h('div', { class: 'photo-grid' }, Array.from({ length: c.photos }, (_, i) => h('a', {
        href: photoUrl(c.id, i), target: '_blank', rel: 'noopener', 'aria-label': t('body.openPhoto', { n: i + 1 }),
      }, h('img', { src: photoUrl(c.id, i), alt: t('body.photoAlt', { n: i + 1, date: f.date(c.timestamp) }), loading: 'lazy', decoding: 'async' })))) : null,
    ].filter(Boolean));
  }
  select(checks[0]);
  return h('section', { class: 'card stack checks-card', 'aria-labelledby': 'checks-title' },
    h('h2', { id: 'checks-title', class: 'card-eyebrow' }, t('body.checks')),
    h('div', { class: 'plain-list check-list' }, rows),
    detail,
  );
}

/** Before and after: two checks with photos, the line dragged (or moved with the keyboard) between them. */
function compareCard(checks) {
  // Oldest and newest by default
  let before = checks[checks.length - 1], after = checks[0], pose = 0;
  const imgBefore = h('img', { alt: '', decoding: 'async' });
  const imgAfter = h('img', { alt: '', decoding: 'async' });
  const tagBefore = h('span', { class: 'photo-tag left' });
  const tagAfter = h('span', { class: 'photo-tag right' });
  const stage = h('div', { class: 'compare-stage', style: '--pos:50%' },
    h('div', { class: 'compare-after' }, imgAfter),
    h('div', { class: 'compare-before' }, imgBefore),
    h('span', { class: 'compare-line', 'aria-hidden': 'true' }),
    tagBefore, tagAfter,
  );
  const slider = h('input', {
    type: 'range', min: '0', max: '100', value: '50', class: 'compare-range', 'aria-label': t('body.compareSlider'),
    oninput: () => stage.style.setProperty('--pos', slider.value + '%'),
  });
  stage.append(slider);
  const option = (c) => h('option', { value: String(c.id) }, `${f.date(c.timestamp)}${c.weightKg != null ? ' · ' + f.weight(c.weightKg) : ''}`);
  const selBefore = h('select', { class: 'select', id: 'cmp-before', onchange: () => { before = checks.find((c) => c.id === Number(selBefore.value)); draw(); } }, checks.map(option));
  const selAfter = h('select', { class: 'select', id: 'cmp-after', onchange: () => { after = checks.find((c) => c.id === Number(selAfter.value)); draw(); } }, checks.map(option));
  const poses = h('div', { class: 'chip-row', role: 'group', 'aria-label': t('body.pose') });
  const summary = h('p', { class: 'body-s' });

  function draw() {
    selBefore.value = String(before.id);
    selAfter.value = String(after.id);
    const n = Math.min(before.photos, after.photos);
    if (pose >= n) pose = 0;
    poses.replaceChildren(...(n > 1 ? Array.from({ length: n }, (_, i) => h('button', {
      type: 'button', class: 'filter-chip', 'aria-pressed': String(i === pose), onclick: () => { pose = i; draw(); },
    }, t('body.photoN', { n: i + 1 }))) : []));
    imgBefore.src = photoUrl(before.id, pose);
    imgAfter.src = photoUrl(after.id, pose);
    imgBefore.alt = t('body.photoAlt', { n: pose + 1, date: f.date(before.timestamp) });
    imgAfter.alt = t('body.photoAlt', { n: pose + 1, date: f.date(after.timestamp) });
    tagBefore.textContent = f.date(before.timestamp, { day: 'numeric', month: 'short' }).toUpperCase();
    tagAfter.textContent = f.date(after.timestamp, { day: 'numeric', month: 'short' }).toUpperCase();
    const w = (c) => (c.weightKg != null ? ' · ' + f.weight(c.weightKg) : '');
    summary.textContent = `${f.date(before.timestamp)}${w(before)} → ${f.date(after.timestamp)}${w(after)}`;
  }
  draw();
  return h('section', { class: 'card stack compare-card', 'aria-labelledby': 'cmp-title' },
    h('div', { class: 'card-head' }, h('h2', { id: 'cmp-title', class: 'card-eyebrow' }, t('body.compare')), summary),
    h('div', { class: 'date-pair' },
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'cmp-before' }, t('body.before')), selBefore),
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'cmp-after' }, t('body.after')), selAfter),
    ),
    poses,
    stage,
    h('p', { class: 'body-s' }, t('body.compareNote')),
  );
}

// endregion
