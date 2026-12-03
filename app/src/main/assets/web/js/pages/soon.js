// The sections that arrive with the next steps of the new dashboard: a header and one line.

import { t } from '../i18n.js';
import { h, icon } from '../ui.js';

export function renderSoon(main, { title, eyebrow, iconName }) {
  main.replaceChildren(
    h('div', { class: 'page' },
      h('header', { class: 'page-head' },
        h('div', {},
          h('p', { class: 'eyebrow' }, eyebrow),
          h('h1', { class: 'screen-title', tabindex: '-1' }, title),
        ),
      ),
      h('section', { class: 'card empty' },
        icon(iconName),
        h('h2', { class: 'title-l' }, t('soon.title')),
        h('p', {}, t('soon.text')),
      ),
    ),
  );
}
