// The shapes of the app's look, drawn as SVG in the colours of the page: the logo in the theme's gradient, the ring of
// the weekly goal (in pieces for Ritmo, wavy for Material 3) and Material's nine-sided cookie.

const NS = 'http://www.w3.org/2000/svg';
const LOGO = [
  'M1045.33,603.44c6.24-60.85-31.21-119.52-86.23-140.59-.31-.12-.62-.25-.92-.4-30.41-15.01-103.97-9.1-136.65-9.14-179.29-.24-452.87,413.69-371.89,533.75-.02-.09-.03-.16-.04-.25,22.47,40.33,72.71,64.28,119.31,54.6-.52.1-1.04.21-1.57.31,78.09-10.57,93.74-93.69,115.1-155.93.22-.65.49-1.28.82-1.88,35.12-64.85,117.39,140.53,173.5,150.38.6.11,1.2.24,1.78.42,68.5,22.02,177.47,15.38,179.79-77.92.85-46.48-69.79-127.22-99.14-164.73-56.26-73.85,106.07-55.54,105.9-186.2-.12-.19-.07-.54,0-.82.12-.52.19-1.05.25-1.59ZM577.53,1039.41c1.68-.46,3.35-.97,4.99-1.5-1.65.54-3.31,1.04-4.99,1.5Z',
  'M1045.92,270.15c0,.49-.03.98-.08,1.47-22.03,212.73-243.08,69.88-355.5,169.12-42.8,34.03-98.13,81.63-128.06,119.59-49.68,63.02-98.88,123.78-129.45,196.8-15.4,36.79-29.05,71.9-36.51,111.09-.17.87-.33,1.73-.51,2.61-4.05,20.5-7.41,41.15-9.49,61.95-12.12,120.94-188.87,153.04-238.41,36.62-6.28-14.9-9.54-31.07-9.62-47.26,0-.45.02-.91.06-1.36,16.2-175.72,100.86-339.58,210.97-467.47.16-.19.32-.37.48-.56,17.63-20.39,3.2-52.04-23.76-51.93-88.79.36-178.71-11.83-187.63-124.34-3.15-73.38,56.59-134.18,130.04-134.18,0,0,648.87,0,648.87,0,69.08-.48,128.5,56.57,128.59,127.85Z'
];

export const isRitmo = () => document.documentElement.dataset.style !== 'material';

export function svg(tag, attrs = {}, ...children) {
  const e = document.createElementNS(NS, tag);
  for (const [k, v] of Object.entries(attrs)) if (v != null) e.setAttribute(k, v);
  e.append(...children);
  return e;
}

let logos = 0;

/** The app's logo with no plate behind it, in the gradient of the theme. */
export function logo(size = 38) {
  const id = 'logo-' + (++logos);
  return svg('svg', { class: 'logo-mark', width: size, height: size, viewBox: '120 120 944 960', 'aria-hidden': 'true' },
    svg('defs', {}, svg('linearGradient', { id, x1: 0, y1: 0, x2: 1, y2: 1 },
      svg('stop', { offset: 0, style: 'stop-color: var(--g0)' }), svg('stop', { offset: 1, style: 'stop-color: var(--g1)' }))),
    ...LOGO.map((d) => svg('path', { d, fill: `url(#${id})` })));
}

const at = (r, a, c) => `${(c + r * Math.cos(a)).toFixed(2)} ${(c + r * Math.sin(a)).toFixed(2)}`;

/** The arc of [sweep] radians from [from] on the circle of radius [r] around [c]. */
export function arc(r, from, sweep, c) {
  if (sweep <= 0) return '';
  const s = Math.min(sweep, Math.PI * 2 - 0.001);
  return `M${at(r, from, c)}A${r} ${r} 0 ${s > Math.PI ? 1 : 0} 1 ${at(r, from + s, c)}`;
}

/** The same arc as a wave of [amp] with [waves] crests around the whole circle; [phase] moves it along, [calm] flattens its two ends. */
export function wavyArc(r, from, sweep, c, amp, waves, phase = 0, calm = true) {
  const steps = Math.max(24, Math.round((sweep / (Math.PI * 2)) * waves * 14));
  let d = '';
  for (let i = 0; i <= steps; i++) {
    const a = from + (sweep * i) / steps;
    const ends = !calm ? 1 : Math.min(1, (i / steps) * 8, ((steps - i) / steps) * 8);
    d += (i ? 'L' : 'M') + at(r + amp * ends * Math.sin(waves * (a - from) + phase), a, c);
  }
  return d;
}

/** A cookie of [n] soft lobes filling a square of [size]. */
export function cookiePath(size, n = 9) {
  const c = size / 2;
  let d = '';
  for (let i = 0; i < 180; i++) {
    const a = (i / 180) * Math.PI * 2;
    d += (i ? 'L' : 'M') + at(c * (0.93 + 0.07 * Math.cos(n * a)), a, c);
  }
  return d + 'Z';
}

export function cookie(size = 44, cls = 'cookie') {
  return svg('svg', { class: cls, viewBox: `0 0 ${size} ${size}`, 'aria-hidden': 'true' }, svg('path', { d: cookiePath(size), fill: 'currentColor' }));
}

/** The weekly goal as a ring with [done] of [goal] inside; [label] is what a screen reader hears. */
export function goalRing(done, goal, label) {
  const S = 148, C = S / 2, TOP = -Math.PI / 2;
  const parts = [];
  const stroke = (d, w, cls) => d && parts.push(svg('path', { d, class: cls, 'stroke-width': w, fill: 'none', 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }));
  if (isRitmo() && goal > 0) {
    // One piece per workout: the ones done in the accent, the next one waiting for it
    const w = 15.6, r = 64, cap = w / 2 / r, gap = goal > 1 ? 0.21 : 0.02;
    const sweep = (Math.PI * 2) / goal - gap - 2 * cap;
    for (let i = 0; i < goal; i++) {
      const d = arc(r, TOP + (i * Math.PI * 2) / goal + gap / 2 + cap, Math.max(0.01, sweep), C);
      stroke(d, w, i < done ? 'ring-on' : 'ring-off');
      if (i === done) stroke(d, w, 'ring-next');
    }
  } else {
    const w = 13.6, r = 63, share = goal > 0 ? Math.min(1, done / goal) : 0, sweep = Math.PI * 2 * share, gap = share > 0 ? 0.24 : 0;
    stroke(arc(r, TOP + sweep + gap, Math.PI * 2 - sweep - 2 * gap, C), w, 'ring-off');
    if (share > 0) stroke(wavyArc(r, TOP, sweep, C, 3.4, 12), w, 'ring-on');
  }
  const box = document.createElement('div');
  box.className = 'goal-ring';
  box.setAttribute('role', 'img');
  box.setAttribute('aria-label', label);
  const num = document.createElement('span');
  num.className = 'goal-num';
  const small = document.createElement('small');
  small.textContent = '/' + goal;
  num.append(String(done), small);
  box.append(svg('svg', { viewBox: `0 0 ${S} ${S}`, 'aria-hidden': 'true' }, ...parts), num);
  return box;
}
