// "Connect this browser": the 6-digit code shown on the phone, what the browser may do, remember or not.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h } from '../ui.js';

export function renderPair(root, { onPaired }) {
  let code = '';
  let canEdit = false;
  let busy = false;

  const boxes = Array.from({ length: 6 }, () => h('span'));
  const input = h('input', {
    id: 'pin', type: 'text', inputmode: 'numeric', autocomplete: 'one-time-code', maxlength: '6',
    'aria-describedby': 'pin-error', spellcheck: 'false',
    oninput: () => { code = input.value.replace(/\D/g, '').slice(0, 6); input.value = code; draw(); },
    onkeydown: (e) => { if (e.key === 'Enter') submit(); },
  });
  const error = h('p', { id: 'pin-error', class: 'form-error', role: 'alert' });
  const submitBtn = h('button', { type: 'button', class: 'btn btn-primary btn-wide', onclick: () => submit() }, t('pair.submit'));
  const modeButtons = [false, true].map((edit) => h('button', {
    type: 'button',
    onclick: () => { canEdit = edit; draw(); },
  }, t(edit ? 'pair.edit' : 'pair.read')));
  const remember = h('input', { type: 'checkbox', checked: true });

  function draw() {
    boxes.forEach((b, i) => {
      b.textContent = code[i] || '';
      b.classList.toggle('current', i === Math.min(code.length, 5) && document.activeElement === input);
    });
    modeButtons.forEach((b, i) => b.setAttribute('aria-pressed', String((i === 1) === canEdit)));
    submitBtn.disabled = busy || code.length !== 6;
  }
  input.addEventListener('focus', draw);
  input.addEventListener('blur', draw);

  async function submit() {
    if (busy || code.length !== 6) return;
    busy = true; error.textContent = ''; draw();
    try {
      await api('/pair', { method: 'POST', body: { pin: code, canEdit, remember: remember.checked } });
      onPaired();
      return;
    } catch (e) {
      error.textContent = message(e);
      code = ''; input.value = '';
      input.focus();
    }
    busy = false; draw();
  }

  root.replaceChildren(
    h('main', { id: 'main', class: 'pair-wrap' },
      h('section', { class: 'pair-card', 'aria-labelledby': 'pair-title' },
        h('img', { class: 'logo', src: '/icon.svg', alt: '' }),
        h('div', { style: 'display:flex;flex-direction:column;gap:8px' },
          h('p', { class: 'eyebrow' }, t('pair.eyebrow')),
          h('h1', { id: 'pair-title' }, t('pair.title')),
          h('p', { class: 'body-s', style: 'font-size:16px;line-height:24px' }, t('pair.intro')),
        ),
        h('label', { class: 'field-label', for: 'pin' }, t('pair.codeLabel')),
        h('div', { class: 'pin' }, h('div', { class: 'pin-boxes', 'aria-hidden': 'true' }, boxes), input),
        error,
        h('fieldset', { style: 'border:0;margin:0;padding:0;display:flex;flex-direction:column;gap:8px' },
          h('legend', { class: 'field-label', style: 'padding:0 0 8px' }, t('pair.modeLabel')),
          h('div', { class: 'segmented' }, modeButtons),
        ),
        h('label', { class: 'check' }, remember, t('pair.remember')),
        submitBtn,
        h('p', { class: 'body-s' }, t('pair.note')),
      ),
    ),
  );
  draw();
  input.focus();
}

function message(e) {
  switch (e.code) {
    case 'wrong_pin': {
      const left = e.detail && e.detail.attemptsLeft;
      return left === 1 ? t('pair.wrongOne') : t('pair.wrong', { n: left ?? '' });
    }
    case 'locked': {
      const until = e.detail && e.detail.until ? new Date(e.detail.until) : null;
      const time = until ? until.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '';
      return t('pair.locked', { time });
    }
    case 'no_pin': return t('pair.noPin');
    case 'offline': return t('error.offline');
    default: return t('pair.generic');
  }
}
