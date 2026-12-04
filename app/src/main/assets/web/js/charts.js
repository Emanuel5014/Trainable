// Charts drawn as SVG: crisp at any zoom, coloured by the theme, with a text summary for screen readers.

const NS = 'http://www.w3.org/2000/svg';
const el = (tag, attrs = {}) => { const e = document.createElementNS(NS, tag); for (const [k, v] of Object.entries(attrs)) e.setAttribute(k, v); return e; };

/**
 * A smooth path through [pts] ([[x, y]], x growing): monotone cubic (Fritsch–Carlson), so the curve is soft but never
 * swings above or below the values it joins (no invented peaks between two workouts).
 */
export function smoothPath(pts) {
  const n = pts.length;
  if (!n) return '';
  const f = (v) => v.toFixed(1);
  if (n === 1) return `M${f(pts[0][0])} ${f(pts[0][1])}`;
  if (n === 2) return `M${f(pts[0][0])} ${f(pts[0][1])}L${f(pts[1][0])} ${f(pts[1][1])}`;
  const dx = [], slope = [];
  for (let i = 0; i < n - 1; i++) {
    dx[i] = pts[i + 1][0] - pts[i][0] || 1e-6;
    slope[i] = (pts[i + 1][1] - pts[i][1]) / dx[i];
  }
  const m = [slope[0]];
  for (let i = 1; i < n - 1; i++) m[i] = slope[i - 1] * slope[i] <= 0 ? 0 : (slope[i - 1] + slope[i]) / 2;
  m[n - 1] = slope[n - 2];
  for (let i = 0; i < n - 1; i++) {
    if (slope[i] === 0) { m[i] = 0; m[i + 1] = 0; continue; }
    const a = m[i] / slope[i], b = m[i + 1] / slope[i], s = a * a + b * b;
    if (s > 9) { const k = 3 / Math.sqrt(s); m[i] = k * a * slope[i]; m[i + 1] = k * b * slope[i]; }
  }
  let d = `M${f(pts[0][0])} ${f(pts[0][1])}`;
  for (let i = 0; i < n - 1; i++) {
    const [x0, y0] = pts[i], [x1, y1] = pts[i + 1], h = dx[i] / 3;
    d += `C${f(x0 + h)} ${f(y0 + m[i] * h)} ${f(x1 - h)} ${f(y1 - m[i + 1] * h)} ${f(x1)} ${f(y1)}`;
  }
  return d;
}

/**
 * A line with a soft area under it. [points]: [{t, v}] oldest first. Returns a figure with the SVG, the axis labels
 * (min/max values, first/last dates) and [label] for assistive tech.
 */
export function lineChart(points, { label, height = 260, format = String, dateFormat = String, bands = [], marks = [] } = {}) {
  const fig = document.createElement('figure');
  fig.className = 'chart';
  if (points.length < 2) {
    fig.classList.add('chart-empty');
    return fig;
  }
  const W = 1000, H = height;
  const ts = points.map((p) => p.t), vs = points.map((p) => p.v);
  const t0 = Math.min(...ts), t1 = Math.max(...ts);
  let v0 = Math.min(...vs), v1 = Math.max(...vs);
  const pad = (v1 - v0) * 0.12 || Math.abs(v1) * 0.05 || 1;
  v0 -= pad; v1 += pad;
  const x = (t) => ((t - t0) / (t1 - t0 || 1)) * W;
  const y = (v) => H - ((v - v0) / (v1 - v0)) * H;
  const svg = el('svg', { viewBox: `0 0 ${W} ${H}`, preserveAspectRatio: 'none', role: 'img', 'aria-label': label || '' });
  for (let i = 0; i <= 3; i++) svg.append(el('line', { x1: 0, x2: W, y1: (H / 3) * i, y2: (H / 3) * i, class: 'grid' }));
  for (const b of bands) {
    if (b.to < t0 || b.from > t1) continue;
    svg.append(el('rect', { x: x(Math.max(b.from, t0)), y: 0, width: Math.max(4, x(Math.min(b.to, t1)) - x(Math.max(b.from, t0))), height: H, class: 'band' }));
  }
  const xy = points.map((p) => [x(p.t), y(p.v)]);
  const d = smoothPath(xy);
  svg.append(el('path', { d: `${d} L${xy[xy.length - 1][0].toFixed(1)} ${H} L${xy[0][0].toFixed(1)} ${H} Z`, class: 'area' }));
  svg.append(el('path', { d, class: 'line' }));

  const wrap = document.createElement('div');
  wrap.className = 'chart-plot';
  wrap.style.height = height + 'px';
  wrap.append(svg);
  // Dots are drawn over the stretched SVG so they stay round at any width
  const dot = (t, v, cls) => {
    const d = document.createElement('span');
    d.className = cls;
    d.setAttribute('aria-hidden', 'true');
    d.style.left = (x(t) / W) * 100 + '%';
    d.style.top = (y(v) / H) * 100 + '%';
    wrap.append(d);
  };
  const last = points[points.length - 1];
  dot(last.t, last.v, 'chart-dot');
  hoverTip(wrap, points.map((p) => ({ x: x(p.t) / W, y: y(p.v) / H, text: format(p.v), sub: dateFormat(p.t) })));
  // Marks (body checks): on the line at their time, a value of their own when they have one
  for (const m of marks) {
    if (m.t < t0 || m.t > t1) continue;
    dot(m.t, m.v != null ? m.v : valueAt(points, m.t), 'chart-mark');
  }
  const yAxis = document.createElement('div');
  yAxis.className = 'chart-y';
  yAxis.setAttribute('aria-hidden', 'true');
  yAxis.append(span(format(v1 - pad)), span(format(v0 + pad)));
  const xAxis = document.createElement('div');
  xAxis.className = 'chart-x';
  xAxis.setAttribute('aria-hidden', 'true');
  xAxis.append(span(dateFormat(t0)), span(dateFormat(t1)));
  const body = document.createElement('div');
  body.className = 'chart-body';
  body.append(yAxis, wrap);
  fig.append(body, xAxis);
  return fig;
}

function span(text) { const s = document.createElement('span'); s.textContent = text; return s; }

/**
 * Pointer over [wrap]: the nearest of [spots] ({x, y} as shares of the plot, text, sub) gets a dot and a label.
 * Only for the pointer: screen readers have the chart's own summary.
 */
function hoverTip(wrap, spots) {
  if (!spots.length) return;
  const dot = document.createElement('span');
  dot.className = 'chart-hover';
  dot.setAttribute('aria-hidden', 'true');
  const tip = document.createElement('span');
  tip.className = 'chart-tip';
  tip.setAttribute('aria-hidden', 'true');
  const rule = document.createElement('span');
  rule.className = 'chart-rule';
  rule.setAttribute('aria-hidden', 'true');
  wrap.append(rule, dot, tip);
  wrap.addEventListener('pointermove', (e) => {
    const r = wrap.getBoundingClientRect();
    const px = (e.clientX - r.left) / r.width;
    let best = spots[0];
    for (const s of spots) if (Math.abs(s.x - px) < Math.abs(best.x - px)) best = s;
    for (const n of [dot, rule]) n.style.left = best.x * 100 + '%';
    dot.style.top = best.y * 100 + '%';
    tip.replaceChildren(span(best.text), span(best.sub));
    tip.style.left = Math.min(Math.max(best.x * 100, 8), 92) + '%';
    tip.style.top = best.y * 100 + '%';
    tip.classList.toggle('below', best.y < 0.3);
    wrap.classList.add('hovering');
  });
  wrap.addEventListener('pointerleave', () => wrap.classList.remove('hovering'));
}

/** The line's value at [t], between the two points around it. */
function valueAt(points, t) {
  let i = points.findIndex((p) => p.t >= t);
  if (i <= 0) return points[Math.max(0, i)].v;
  const a = points[i - 1], b = points[i];
  return a.v + ((b.v - a.v) * (t - a.t)) / (b.t - a.t || 1);
}

/**
 * Bars, one per [items] entry ({t, v, quiet, title}); quiet bars (deload) in grey. Returns a figure with the first and
 * last labels under it and [label] for assistive tech.
 */
export function barChart(items, { label, height = 200, dateFormat = String, format = String, avg = null, avgLabel = '' } = {}) {
  const fig = document.createElement('figure');
  fig.className = 'chart bars-chart';
  const max = Math.max(1, ...items.map((i) => i.v), avg || 0);
  const plot = document.createElement('div');
  plot.className = 'bars';
  plot.style.height = height + 'px';
  plot.setAttribute('role', 'img');
  plot.setAttribute('aria-label', label || '');
  items.forEach((i, n) => {
    const bar = document.createElement('span');
    bar.className = 'bar' + (i.quiet ? ' quiet' : '') + (avg && !i.quiet && i.v >= avg ? ' over' : '');
    bar.style.height = Math.max(i.v > 0 ? 3 : 0, (i.v / max) * 100) + '%';
    bar.style.setProperty('--i', n);
    if (i.title) bar.title = i.title;
    plot.append(bar);
  });
  if (avg) {
    const line = document.createElement('span');
    line.className = 'bars-avg';
    line.style.bottom = (avg / max) * 100 + '%';
    line.setAttribute('aria-hidden', 'true');
    line.append(span(`${avgLabel} ${format(avg)}`));
    plot.append(line);
  }
  const xAxis = document.createElement('div');
  xAxis.className = 'chart-x bars-x';
  xAxis.setAttribute('aria-hidden', 'true');
  if (items.length) xAxis.append(span(dateFormat(items[0].t)), span(dateFormat(items[items.length - 1].t)));
  fig.append(plot, xAxis);
  return fig;
}

/** A small line with no axes, for rows of a list. */
export function sparkline(points, { label, area = false } = {}) {
  const W = 200, H = 36;
  const svg = el('svg', { viewBox: `0 0 ${W} ${H}`, preserveAspectRatio: 'none', class: 'spark', role: 'img', 'aria-label': label || '' });
  if (points.length < 2) {
    svg.append(el('circle', { cx: W / 2, cy: H / 2, r: 3, class: 'spark-dot' }));
    return svg;
  }
  const ts = points.map((p) => p.t), vs = points.map((p) => p.v);
  const t0 = Math.min(...ts), t1 = Math.max(...ts), v0 = Math.min(...vs), v1 = Math.max(...vs);
  const x = (t) => ((t - t0) / (t1 - t0 || 1)) * W;
  const y = (v) => H - 4 - ((v - v0) / (v1 - v0 || 1)) * (H - 8);
  const xy = points.map((p) => [x(p.t), y(p.v)]);
  const d = smoothPath(xy);
  if (area) svg.append(el('path', { d: `${d} L${W} ${H} L0 ${H} Z`, class: 'spark-area' }));
  svg.append(el('path', { d, class: 'spark-line' }));
  return svg;
}
