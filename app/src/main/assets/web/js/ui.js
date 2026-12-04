// Small helpers to build the page without a framework.

const SVG = 'http://www.w3.org/2000/svg';

/** h('div', { class: 'x', onclick }, child, 'text', ...) */
export function h(tag, attrs = {}, ...children) {
  const el = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === null || v === undefined || v === false) continue;
    if (k.startsWith('on') && typeof v === 'function') el.addEventListener(k.slice(2), v);
    else if (k === 'class') el.className = v;
    else if (k === 'dataset') Object.assign(el.dataset, v);
    else if (k in el && typeof v !== 'string') el[k] = v;
    else el.setAttribute(k, v === true ? '' : v);
  }
  append(el, children);
  // An M3E button shows its label in the default slot and an icon only in the icon slot
  if (tag === 'm3e-button') for (const c of el.children) if (c.matches('svg.icon') && !c.slot) c.setAttribute('slot', 'icon');
  return el;
}

let fieldSeq = 0;

/**
 * An M3E outlined field around [control] (a native input, a textarea or an m3e-select) with a floating [label].
 * [always] keeps the label up, for controls that always show something (a date); [lead] is an icon before the text.
 */
export function formField(label, control, { hint, always, lead, cls } = {}) {
  if (!control.id) control.id = 'ff-' + (++fieldSeq);
  return h('m3e-form-field', { class: cls, 'hide-subscript': hint ? null : 'always', 'float-label': always ? 'always' : null },
    lead ? slotIcon(lead, 'prefix') : null,
    label ? h('label', { slot: 'label', for: control.id }, label) : null,
    control,
    hint ? h('span', { slot: 'hint' }, hint) : null);
}

/** The value an m3e-select treats as empty shows only the label: the "all" choice of a filter is ALL, read back as ''. */
export const ALL = '*';

/** Chooses [value] in an m3e-select: works before the select is on the page too, where its own value does not. */
export function pick(select, value) {
  for (const o of select.querySelectorAll('m3e-option')) o.selected = o.getAttribute('value') === (value || ALL);
}

/** The chosen value of an m3e-select, '' for its "all" choice or none. */
export function picked(select) {
  const v = select.value;
  return v == null || v === ALL ? '' : v;
}

function append(el, children) {
  for (const c of children.flat(Infinity)) {
    if (c === null || c === undefined || c === false) continue;
    el.append(c instanceof Node ? c : document.createTextNode(String(c)));
  }
}

/** A Material Rounded icon from the sprite; decorative unless [label] is given. */
export function icon(name, label) {
  const svg = document.createElementNS(SVG, 'svg');
  svg.setAttribute('class', 'icon');
  svg.setAttribute('viewBox', '0 0 24 24');
  if (label) { svg.setAttribute('role', 'img'); svg.setAttribute('aria-label', label); }
  else svg.setAttribute('aria-hidden', 'true');
  const use = document.createElementNS(SVG, 'use');
  use.setAttribute('href', `/icons.svg#i-${name}`);
  svg.append(use);
  return svg;
}

/** [icon] placed in a slot of an M3E component (its icon slot unless [slot] says another). */
export function slotIcon(name, slot = 'icon', label) {
  const svg = icon(name, label);
  svg.setAttribute('slot', slot);
  return svg;
}

/** Replaces [el]'s children: lists are flattened, null, undefined and false left out (replaceChildren would write them). */
export function fill(el, ...children) {
  el.replaceChildren();
  append(el, children);
  return el;
}

export function clear(el) { while (el.firstChild) el.firstChild.remove(); return el; }
