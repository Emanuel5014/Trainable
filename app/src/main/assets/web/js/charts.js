// Charts drawn as SVG: crisp at any zoom, coloured by the theme, with a text summary for screen readers.

const NS = 'http://www.w3.org/2000/svg';
const el = (tag, attrs = {}) => { const e = document.createElementNS(NS, tag); for (const [k, v] of Object.entries(attrs)) e.setAttribute(k, v); return e; };

/**
 * A line with a soft area under it. [points]: [{t, v}] oldest first. Returns a figure with the SVG, the axis labels
 * (min/max values, first/last dates) and [label] for assistive tech.
 */
export function lineChart(points, { label, height = 260, format = String, dateFormat = String, bands = [] } = {}) {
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
  const d = points.map((p, i) => `${i ? 'L' : 'M'}${x(p.t).toFixed(1)} ${y(p.v).toFixed(1)}`).join(' ');
  svg.append(el('path', { d: `${d} L${W} ${H} L0 ${H} Z`, class: 'area' }));
  svg.append(el('path', { d, class: 'line' }));
  const last = points[points.length - 1];
  svg.append(el('circle', { cx: x(last.t), cy: y(last.v), r: 6, class: 'dot' }));
  const wrap = document.createElement('div');
  wrap.className = 'chart-plot';
  wrap.style.height = height + 'px';
  wrap.append(svg);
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
