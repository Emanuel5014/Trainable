// Dialogs of the page, in place of the browser's confirm() and prompt(): the app's look, the app's words, and the
// keyboard (Esc cancels, Enter confirms in a one-line field). Each resolves when it closes.

import { t } from './i18n.js';
import { h, icon } from './ui.js';

/**
 * Opens a dialog with [content] and a footer; resolves with what [result] gives on confirm, or null on cancel.
 * [result] may throw or return undefined to keep the dialog open (a field that needs fixing).
 */
export function openDialog({ title, content, ok, danger = false, result = () => true, initialFocus, cancel = true }) {
  return new Promise((resolve) => {
    let done = false;
    const titleId = 'dlg-' + Math.random().toString(36).slice(2);
    const error = h('p', { class: 'form-error', role: 'alert', hidden: true });
    const okBtn = h('button', { type: 'submit', class: 'btn ' + (danger ? 'btn-danger' : 'btn-primary') }, ok || t('common.confirm'));
    const form = h('form', { method: 'dialog', class: 'dialog-form', onsubmit: (e) => {
      e.preventDefault();
      let value;
      try { value = result(error); } catch (err) { error.textContent = err.message; error.hidden = false; return; }
      if (value === undefined) return;
      finish(value);
    } },
      h('div', { class: 'sheet-head' },
        h('h2', { id: titleId, class: 'title-l' }, title),
        h('button', { type: 'button', class: 'icon-btn', 'aria-label': t('common.close'), onclick: () => finish(null) }, icon('close')),
      ),
      h('div', { class: 'sheet-body' }, content, error),
      h('div', { class: 'sheet-foot' },
        cancel ? h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => finish(null) }, t('common.cancel')) : h('span'),
        okBtn,
      ),
    );
    const el = h('dialog', { class: 'sheet small-dialog', 'aria-labelledby': titleId }, form);
    el.addEventListener('cancel', (e) => { e.preventDefault(); finish(null); });
    el.addEventListener('click', (e) => { if (e.target === el) finish(null); });
    function finish(value) {
      if (done) return;
      done = true;
      el.close();
      el.remove();
      resolve(value);
    }
    document.body.append(el);
    el.showModal();
    (initialFocus ? el.querySelector(initialFocus) : null)?.focus();
  });
}

/** Asks a yes or no; resolves true or false. */
export async function confirmDialog({ title, text, ok, danger = false }) {
  const value = await openDialog({ title, content: h('p', { class: 'pre' }, text), ok, danger });
  return value === true;
}

/** Tells something that needs no answer (a save that failed). */
export async function showMessage({ title, text }) {
  await openDialog({ title, content: h('p', { class: 'pre' }, text), ok: t('common.ok'), cancel: false });
}

/** Asks for a line (or with [multiline], a text); resolves with it trimmed, or null. An empty answer is allowed only with [allowEmpty]. */
export async function askText({ title, label, value = '', ok, maxlength = 100, multiline = false, allowEmpty = false, hint }) {
  const id = 'dlg-field-' + Math.random().toString(36).slice(2);
  const input = multiline
    ? h('textarea', { id, class: 'editor-note', rows: '5', maxlength: String(maxlength) }, value)
    : h('input', { id, class: 'text-field', value, maxlength: String(maxlength), autocomplete: 'off' });
  const content = h('div', { class: 'field' },
    h('label', { class: 'field-label', for: id }, label),
    input,
    hint ? h('p', { class: 'body-s' }, hint) : null,
  );
  return openDialog({
    title, content, ok, initialFocus: '#' + CSS.escape(id),
    result: () => {
      const text = input.value.trim();
      if (!text && !allowEmpty) { input.setAttribute('aria-invalid', 'true'); input.focus(); return undefined; }
      return text;
    },
  });
}
