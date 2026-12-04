// Past-workout editor: the whole workout changed in the browser (a draft) and saved to the phone at once, like the
// routine editor. The phone refuses a save over a workout that changed since it was read and keeps the last save to
// take back. What a set was done against (program, mini-sets, techniques) shows but changes only on the phone; a whole
// workout is deleted only on the phone.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon, fill } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, chip, equipmentName, tagColor, starsText } from '../parts.js';
import { navigate } from '../router.js';
import { parseClock, clockText, num, toKg, fromKg, fieldNum } from '../fields.js';
import { confirmDialog } from '../dialog.js';

let exerciseCache = null;

const pad = (n) => String(n).padStart(2, '0');
/** Epoch ms → the value of a datetime-local field, in the browser's time zone. */
function localInput(ms) {
  const d = new Date(ms);
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}
/** "1:05" (hours and minutes) or "65" (minutes) → ms; '' → null; NaN when it cannot be read. */
function parseDuration(text) {
  const s = String(text).trim();
  if (s === '') return null;
  const m = s.match(/^(\d{1,2}):(\d{2})$/);
  if (m) return (Number(m[1]) * 60 + Number(m[2])) * 60000;
  return /^\d{1,4}$/.test(s) ? Number(s) * 60000 : NaN;
}
const durationText = (ms) => (ms == null ? '' : `${Math.floor(ms / 3600000)}:${pad(Math.round(ms / 60000) % 60)}`);
const newKey = () => 'k' + Math.random().toString(36).slice(2);

export async function renderWorkoutEditor(main, { id }) {
  const back = { href: `/workouts/${id}`, label: t('nav.workouts') };
  fill(main, h('div', { class: 'page' }, pageHead({ title: '', back }), loading()));
  let w;
  try {
    [w] = await Promise.all([api(`/workouts/${encodeURIComponent(id)}/edit`), api('/exercises').then((x) => { exerciseCache = x; })]);
  } catch (e) {
    fill(main, h('div', { class: 'page' }, pageHead({ title: t('wedit.title'), back }), errorState(e, () => renderWorkoutEditor(main, { id }))));
    return;
  }
  new WorkoutEditor(main, w).draw();
}

class WorkoutEditor {
  constructor(main, w) {
    this.main = main;
    this.load(w);
    this.message = null;
    this.problems = [];
    this.onKey = (e) => this.key(e);
    this.onLeave = (e) => { if (this.dirty()) { e.preventDefault(); e.returnValue = ''; } };
    document.addEventListener('keydown', this.onKey);
    window.addEventListener('beforeunload', this.onLeave);
  }

  /** The workout as read: the draft starts from it. Fields are text as typed; the originals stay to send back untouched values as they were. */
  load(w) {
    this.w = w;
    this.draft = {
      name: w.name,
      date: localInput(w.timestamp),
      duration: durationText(w.durationMs),
      deload: w.deload,
      rating: w.journal.rating ?? null,
      note: w.journal.note || '',
      tagIds: [...w.journal.tagIds],
      items: w.items.map((it) => (it.kind === 'cardio' ? {
        kind: 'cardio', exerciseId: it.cardio.exerciseId, name: it.cardio.name,
        sets: it.cardio.sets.map((s) => ({ id: s.id, duration: clockText(s.seconds), km: fieldNum(s.km), kmValue: s.km, rpe: s.rpe != null ? String(s.rpe) : '', note: s.note || '' })),
      } : {
        kind: 'run', exerciseId: it.run.exerciseId, fromOrder: it.run.order, name: it.run.name, category: it.run.category,
        equipment: it.run.equipment, piece: it.run.equipmentPiece, type: it.run.kind, supersetKey: it.run.supersetId,
        advanced: it.run.advanced, hidden: it.run.isHidden,
        sets: it.run.sets.map((s) => ({
          id: s.id, weight: fromKg(s.weightKg), weightKg: s.weightKg, reps: String(s.reps),
          duration: s.durationSeconds != null ? clockText(s.durationSeconds) : '', rpe: s.rpe != null ? String(s.rpe) : '',
          warmup: s.isWarmup, note: s.note || '', badges: s.badges,
        })),
      })),
    };
    this.original = JSON.stringify(this.draft);
    this.history = [];
  }

  dirty() { return JSON.stringify(this.draft) !== this.original; }

  remember() {
    const snap = JSON.stringify(this.draft);
    if (this.history[this.history.length - 1] !== snap) this.history.push(snap);
    if (this.history.length > 100) this.history.shift();
  }

  key(e) {
    if (!this.main.isConnected) { this.dispose(); return; }
    const mod = e.metaKey || e.ctrlKey;
    if (mod && e.key.toLowerCase() === 's') { e.preventDefault(); this.save(); }
    else if (mod && e.key.toLowerCase() === 'z' && !e.shiftKey && !(e.target && e.target.matches && e.target.matches('input, textarea') && e.target.value !== e.target.defaultValue)) {
      if (this.history.length) { e.preventDefault(); this.draft = JSON.parse(this.history.pop()); this.draw(); }
    }
  }

  dispose() {
    document.removeEventListener('keydown', this.onKey);
    window.removeEventListener('beforeunload', this.onLeave);
  }

  // region Drawing

  draw() {
    const w = this.w, d = this.draft;
    const title = d.name.trim() || w.routineName || t('wedit.title');
    document.title = `${t('wedit.title')} · ${title} · Trainable`;
    const focus = document.activeElement && this.main.contains(document.activeElement) ? document.activeElement.dataset.focus : null;
    this.statusEl = h('span', { class: 'editor-status', role: 'status' });
    const text = (key, attrs) => h('input', {
      ...attrs, value: d[key], dataset: { focus: key }, 'aria-invalid': this.bad(-1, key === 'date' ? 'timestamp' : key) ? 'true' : null,
      onfocus: () => this.remember(), oninput: (e) => { d[key] = e.target.value; this.status(); },
    });
    const head = h('section', { class: 'card editor-head' },
      h('a', { class: 'back-link', href: `/workouts/${w.id}`, onclick: (e) => this.leave(e) }, icon('arrow_back'), t('wedit.back')),
      h('div', { class: 'editor-head-row' },
        h('div', { class: 'field grow' },
          h('label', { class: 'field-label', for: 'we-name' }, t('wedit.name')),
          text('name', { class: 'editor-name', id: 'we-name', maxlength: '100', placeholder: w.routineName || t('wedit.namePlaceholder') })),
        h('div', { class: 'editor-actions' },
          this.statusEl,
          h('button', { type: 'button', class: 'btn', onclick: () => this.reset() }, t('editor.discard')),
          h('button', { type: 'button', class: 'btn btn-primary', onclick: () => this.save() }, icon('check'), t('editor.save')),
        ),
      ),
      h('div', { class: 'we-details' },
        h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'we-date' }, t('wedit.date')),
          text('date', { class: 'text-field', id: 'we-date', type: 'datetime-local', required: true })),
        h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'we-duration' }, t('wedit.duration')),
          text('duration', { class: 'text-field narrow', id: 'we-duration', inputmode: 'numeric', placeholder: 'h:mm' })),
        h('label', { class: 'check' },
          h('input', { type: 'checkbox', checked: d.deload, dataset: { focus: 'deload' }, onchange: (e) => { this.remember(); d.deload = e.target.checked; this.status(); } }),
          t('wedit.deload')),
      ),
      w.routineName && !d.name.trim() ? h('p', { class: 'body-s' }, t('wedit.followsRoutine', { name: w.routineName })) : null,
    );

    const notices = [];
    if (this.message) notices.push(this.message);
    if (w.undoAvailable) notices.push(h('div', { class: 'data-note' }, icon('history'), h('span', {}, t('wedit.undoHint')),
      h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.undoSave() }, t('editor.undoSave'))));

    fill(this.main, h('div', { class: 'page editor' },
      head,
      notices,
      w.journalEnabled ? this.journal() : null,
      h('section', { class: 'we-items', 'aria-label': t('wedit.exercises') },
        d.items.length ? d.items.map((it, i) => (it.kind === 'cardio' ? this.cardio(it, i) : this.run(it, i))) : h('p', { class: 'card empty-inline' }, t('wedit.empty')),
      ),
      h('section', { class: 'card' }, this.adder()),
      h('p', { class: 'editor-keys body-s' },
        h('span', {}, h('b', {}, '⌘S'), ' ', t('editor.keySave')),
        h('span', {}, h('b', {}, '⌘Z'), ' ', t('editor.keyUndo')),
        h('span', {}, h('b', {}, 'Alt ↑↓'), ' ', t('editor.keyMove')),
        h('span', { class: 'ss-key' }, h('span', { class: 'ss-bar', 'aria-hidden': 'true' }), t('routines.superset')),
      ),
      h('p', { class: 'body-s' }, t('wedit.phoneOnly')),
    ));
    this.status();
    if (focus) this.main.querySelector(`[data-focus="${CSS.escape(focus)}"]`)?.focus();
  }

  journal() {
    const w = this.w, d = this.draft;
    const stars = w.ratingEnabled ? h('div', { class: 'we-stars', role: 'group', 'aria-label': t('wedit.rating') },
      [1, 2, 3, 4, 5].map((n) => h('button', {
        type: 'button', class: 'star-btn' + (d.rating && n <= d.rating ? ' on' : ''), 'aria-pressed': String(d.rating === n),
        'aria-label': t('common.rating', { n }), dataset: { focus: 'star-' + n },
        onclick: () => { this.remember(); d.rating = d.rating === n ? null : n; this.draw(); },
      }, '★')),
      d.rating ? h('span', { class: 'body-s' }, starsText(d.rating)) : null,
    ) : null;
    const tags = w.tags.length ? h('div', { class: 'chip-row', role: 'group', 'aria-label': t('wedit.tags') },
      w.tags.map((tag) => {
        const on = d.tagIds.includes(tag.id);
        return h('button', {
          type: 'button', class: 'filter-chip tag-toggle', 'aria-pressed': String(on), dataset: { focus: 'tag-' + tag.id },
          style: `--tag: ${tagColor(tag)}`,
          onclick: () => { this.remember(); d.tagIds = on ? d.tagIds.filter((x) => x !== tag.id) : [...d.tagIds, tag.id].sort((a, b) => a - b); this.draw(); },
        }, h('span', { class: 'tag-dot', 'aria-hidden': 'true' }), tag.name);
      })) : null;
    return h('section', { class: 'card stack', 'aria-labelledby': 'we-journal' },
      h('h2', { id: 'we-journal', class: 'card-eyebrow' }, t('wedit.journal')),
      stars,
      tags,
      h('textarea', {
        class: 'editor-note', rows: '3', placeholder: t('wedit.journalNote'), 'aria-label': t('wedit.journalNote'), dataset: { focus: 'jnote' },
        onfocus: () => this.remember(), oninput: (e) => { d.note = e.target.value; this.status(); },
      }, d.note),
    );
  }

  bad(index, field) { return this.problems.some((p) => p.index === index && (p.field === field || (field === 'exercise' && p.field.startsWith('s') && p.code === 'gone'))); }

  status() {
    if (!this.statusEl) return;
    const dirty = this.dirty();
    this.statusEl.textContent = dirty ? t('editor.unsaved') : this.saved ? t('editor.saved') : t('editor.noChanges');
    this.statusEl.className = 'editor-status' + (dirty ? ' dirty' : this.saved ? ' saved' : '');
  }

  tools(it, i, linkable) {
    const items = this.draft.items;
    const next = items[i + 1];
    const linkedNext = linkable && it.supersetKey && next && next.kind === 'run' && next.supersetKey === it.supersetKey;
    return h('span', { class: 'row-tools' },
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('editor.moveUp', { name: it.name }), disabled: i === 0, onclick: () => this.move(i, -1) }, h('span', { 'aria-hidden': 'true' }, '↑')),
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('editor.moveDown', { name: it.name }), disabled: !next, onclick: () => this.move(i, 1) }, h('span', { 'aria-hidden': 'true' }, '↓')),
      linkable && next && next.kind === 'run' ? h('button', {
        type: 'button', class: 'icon-btn small' + (linkedNext ? ' on' : ''), 'aria-pressed': String(!!linkedNext),
        'aria-label': t(linkedNext ? 'editor.unlink' : 'editor.link', { name: it.name }), title: t(linkedNext ? 'editor.unlink' : 'editor.link', { name: it.name }),
        onclick: () => this.toggleLink(i),
      }, icon('link')) : null,
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('wedit.removeExercise', { name: it.name }), title: t('wedit.removeExercise', { name: it.name }), onclick: () => this.removeItem(i) }, icon('close')),
    );
  }

  /** A field of set k of item i. */
  cell(it, i, s, k, key, label, { mode = 'text', width = '', field = key } = {}) {
    return h('input', {
      class: 'cell' + (width ? ' ' + width : ''), value: s[key] ?? '', inputmode: mode,
      'aria-label': `${label} · ${t('exercise.setN', { n: k + 1 })} · ${it.name}`,
      dataset: { focus: `${i}-${k}-${key}` }, 'aria-invalid': this.bad(i, `s${k}.${field}`) ? 'true' : null,
      onfocus: () => this.remember(),
      oninput: (e) => { s[key] = e.target.value; this.status(); },
    });
  }

  rpeSelect(it, i, s, k) {
    const values = [...this.w.rpeValues];
    const current = num(s.rpe);
    if (current != null && !values.includes(current)) values.push(current);
    return h('select', {
      class: 'cell rpe', 'aria-label': `RPE · ${t('exercise.setN', { n: k + 1 })} · ${it.name}`, dataset: { focus: `${i}-${k}-rpe` },
      onfocus: () => this.remember(), onchange: (e) => { s.rpe = e.target.value; this.status(); },
    }, h('option', { value: '' }, '—'), values.sort((a, b) => a - b).map((v) => h('option', { value: String(v), selected: current === v }, fieldNum(v, 1))));
  }

  showRpe(it) { return this.w.rpeEnabled || it.sets.some((s) => s.rpe !== ''); }

  run(it, i) {
    const d = this.draft;
    const prev = d.items[i - 1], next = d.items[i + 1];
    const inSuperset = it.supersetKey && ((prev && prev.kind === 'run' && prev.supersetKey === it.supersetKey) || (next && next.kind === 'run' && next.supersetKey === it.supersetKey));
    const unit = f.weightUnit();
    const weight = it.type !== 'time_and_reps', reps = it.type !== 'time_and_weight', timed = it.type !== 'strength', rpe = this.showRpe(it);
    const cols = ['28px', '44px', weight ? '92px' : null, reps ? '76px' : null, timed ? '84px' : null, rpe ? '80px' : null, 'minmax(120px, 1fr)', '40px'].filter(Boolean).join(' ');
    const meta = [it.category, equipmentName(it.equipment), it.piece, it.type !== 'strength' ? t('editor.type_' + it.type) : null].filter(Boolean).join(' · ');
    let working = 0;
    return h('article', {
      class: 'card we-item' + (inSuperset ? ' superset' : ''), 'aria-label': it.name, 'aria-invalid': this.bad(i, 'exercise') ? 'true' : null,
      onkeydown: (e) => this.altMove(e, i),
    },
      h('div', { class: 'we-item-head' },
        h('span', { class: 'ed-num', 'aria-hidden': 'true' }, String(i + 1)),
        h('div', { class: 'ed-name' },
          h('strong', {}, it.name),
          meta ? h('span', { class: 'row-meta' }, meta) : null,
          h('span', { class: 'chip-row' },
            it.fromOrder == null ? chip(t('editor.new'), 'chip-tonal') : null,
            it.hidden ? chip(t('workouts.hiddenExercise'), 'chip-quiet') : null,
            it.advanced ? chip(t('wedit.advanced'), 'chip-quiet') : null),
        ),
        this.tools(it, i, true),
      ),
      h('div', { class: 'we-sets', role: 'table', 'aria-label': t('wedit.setsOf', { name: it.name }) },
        h('div', { class: 'we-set we-head', role: 'row', style: `grid-template-columns: ${cols}` },
          h('span', { role: 'columnheader' }, '#'), h('span', { role: 'columnheader', title: t('exercise.warmup') }, t('exercise.warmupShort')),
          weight ? h('span', { role: 'columnheader' }, unit) : null, reps ? h('span', { role: 'columnheader' }, t('editor.colReps')) : null,
          timed ? h('span', { role: 'columnheader' }, t('wedit.time')) : null, rpe ? h('span', { role: 'columnheader' }, 'RPE') : null,
          h('span', { role: 'columnheader' }, t('wedit.note')), h('span', {})),
        it.sets.map((s, k) => {
          const badge = s.warmup ? t('exercise.warmupShort') : String(++working);
          return [
            h('div', { class: 'we-set' + (s.warmup ? ' warmup' : ''), role: 'row', style: `grid-template-columns: ${cols}` },
              h('span', { class: 'set-badge', role: 'cell' }, badge),
              h('span', { role: 'cell', class: 'center' }, h('input', {
                type: 'checkbox', checked: s.warmup, 'aria-label': `${t('exercise.warmup')} · ${t('exercise.setN', { n: k + 1 })} · ${it.name}`,
                dataset: { focus: `${i}-${k}-warmup` }, onchange: (e) => { this.remember(); s.warmup = e.target.checked; this.draw(); },
              })),
              weight ? this.cell(it, i, s, k, 'weight', t('wedit.weight', { unit }), { mode: 'decimal' }) : null,
              reps ? this.cell(it, i, s, k, 'reps', t('editor.colReps'), { mode: 'numeric' }) : null,
              timed ? this.cell(it, i, s, k, 'duration', t('wedit.time'), { mode: 'numeric' }) : null,
              rpe ? this.rpeSelect(it, i, s, k) : null,
              this.cell(it, i, s, k, 'note', t('wedit.note'), { width: 'left' }),
              h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('wedit.removeSet', { n: k + 1, name: it.name }), onclick: () => this.removeSet(i, k) }, icon('close')),
            ),
            s.badges && s.badges.length ? h('p', { class: 'we-badges body-s' }, s.badges.join(' · ')) : null,
          ];
        }),
      ),
      h('button', { type: 'button', class: 'btn btn-quiet we-add-set', onclick: () => this.addSet(i) }, icon('add'), t('wedit.addSet')),
    );
  }

  cardio(it, i) {
    const rpe = this.showRpe(it);
    const cols = ['28px', '96px', '92px', rpe ? '80px' : null, 'minmax(120px, 1fr)', '40px'].filter(Boolean).join(' ');
    return h('article', { class: 'card we-item', 'aria-label': it.name, onkeydown: (e) => this.altMove(e, i) },
      h('div', { class: 'we-item-head' },
        h('span', { class: 'ed-num', 'aria-hidden': 'true' }, String(i + 1)),
        h('div', { class: 'ed-name' }, h('strong', {}, it.name), h('span', { class: 'row-meta' }, t('editor.type_cardio')),
          it.sets.every((s) => s.id == null) ? h('span', { class: 'chip-row' }, chip(t('editor.new'), 'chip-tonal')) : null),
        this.tools(it, i, false),
      ),
      h('div', { class: 'we-sets', role: 'table', 'aria-label': t('wedit.setsOf', { name: it.name }) },
        h('div', { class: 'we-set we-head', role: 'row', style: `grid-template-columns: ${cols}` },
          h('span', { role: 'columnheader' }, '#'), h('span', { role: 'columnheader' }, t('wedit.time')), h('span', { role: 'columnheader' }, 'km'),
          rpe ? h('span', { role: 'columnheader' }, 'RPE') : null, h('span', { role: 'columnheader' }, t('wedit.note')), h('span', {})),
        it.sets.map((s, k) => h('div', { class: 'we-set', role: 'row', style: `grid-template-columns: ${cols}` },
          h('span', { class: 'set-badge', role: 'cell' }, String(k + 1)),
          this.cell(it, i, s, k, 'duration', t('wedit.time'), { mode: 'numeric' }),
          this.cell(it, i, s, k, 'km', t('editor.distance'), { mode: 'decimal', field: 'distance' }),
          rpe ? this.rpeSelect(it, i, s, k) : null,
          this.cell(it, i, s, k, 'note', t('wedit.note'), { width: 'left' }),
          h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('wedit.removeSet', { n: k + 1, name: it.name }), onclick: () => this.removeSet(i, k) }, icon('close')),
        )),
      ),
      h('button', { type: 'button', class: 'btn btn-quiet we-add-set', onclick: () => this.addSet(i) }, icon('add'), t('wedit.addSet')),
    );
  }

  adder() {
    const listId = 'we-exercises';
    const options = (exerciseCache || []).filter((e) => !e.isHidden);
    const type = h('select', { class: 'select small', 'aria-label': t('wedit.newType') },
      ['strength', 'time_and_reps', 'time_and_weight'].map((k) => h('option', { value: k }, k === 'strength' ? t('wedit.type_strength') : t('editor.type_' + k))));
    const input = h('input', {
      class: 'search-input', list: listId, placeholder: t('editor.addPlaceholder'), 'aria-label': t('editor.add'), dataset: { focus: 'add' },
      onkeydown: (e) => { if (e.key === 'Enter') { e.preventDefault(); pick(); } },
      onchange: () => pick(),
    });
    const pick = () => {
      const text = input.value.trim().toLocaleLowerCase();
      if (!text) return;
      const found = options.find((e) => e.name.toLocaleLowerCase() === text) || options.find((e) => e.name.toLocaleLowerCase().startsWith(text));
      if (!found) { input.setAttribute('aria-invalid', 'true'); return; }
      // Enter also sends a change event: emptied here, the second call finds nothing to add
      input.value = '';
      this.remember();
      if (found.isCardio) {
        this.draft.items.push({ kind: 'cardio', exerciseId: found.id, name: found.name, sets: [{ id: null, duration: '10:00', km: '0', rpe: '', note: '' }] });
      } else {
        const kind = type.value;
        this.draft.items.push({
          kind: 'run', exerciseId: found.id, fromOrder: null, name: found.name, category: found.category, equipment: found.equipment, piece: null,
          type: kind, supersetKey: null, advanced: false, hidden: false,
          sets: [{ id: null, weight: '', weightKg: null, reps: kind === 'time_and_weight' ? '0' : '8', duration: kind === 'strength' ? '' : '0:45', rpe: '', warmup: false, note: '', badges: [] }],
        });
      }
      this.draw();
      this.main.querySelector('[data-focus="add"]')?.focus();
    };
    return h('div', { class: 'we-adder' },
      h('div', { class: 'ed-add grow' }, icon('add'), input),
      type,
      h('datalist', { id: listId }, options.map((e) => h('option', { value: e.name }, [e.category, equipmentName(e.equipment)].filter(Boolean).join(' · ')))));
  }

  // endregion

  // region Changes

  altMove(e, i) {
    if (!e.altKey || (e.key !== 'ArrowUp' && e.key !== 'ArrowDown')) return;
    e.preventDefault();
    const delta = e.key === 'ArrowUp' ? -1 : 1;
    const key = e.target.dataset.focus;
    this.move(i, delta);
    // The focus stays on the same field, now in the item's new place
    if (key) this.main.querySelector(`[data-focus="${CSS.escape(key.replace(/^\d+/, String(i + delta)))}"]`)?.focus();
  }

  move(i, delta) {
    const j = i + delta, items = this.draft.items;
    if (j < 0 || j >= items.length) return;
    this.remember();
    [items[i], items[j]] = [items[j], items[i]];
    this.draw();
  }

  async removeItem(i) {
    const it = this.draft.items[i];
    if (it.sets.some((s) => s.id != null) && !(await confirmDialog({ title: t('wedit.removeTitle'), text: t('wedit.removeConfirm', { name: it.name }), ok: t('wedit.remove'), danger: true }))) return;
    this.remember();
    this.draft.items.splice(i, 1);
    this.draw();
  }

  removeSet(i, k) {
    this.remember();
    const it = this.draft.items[i];
    it.sets.splice(k, 1);
    // No sets left: the exercise goes, as in the app
    if (!it.sets.length) this.draft.items.splice(i, 1);
    this.draw();
  }

  /** One more set, starting from the values of the last one (not its note or RPE), as the app does. */
  addSet(i) {
    this.remember();
    const it = this.draft.items[i];
    const last = it.sets[it.sets.length - 1];
    if (it.kind === 'cardio') {
      it.sets.push({ id: null, duration: last ? last.duration : '10:00', km: last ? last.km : '0', kmValue: last ? last.kmValue : null, rpe: '', note: '' });
    } else {
      it.sets.push({
        id: null, weight: last ? last.weight : '', weightKg: last ? last.weightKg : null, reps: last ? last.reps : '8',
        duration: last ? last.duration : '', rpe: '', warmup: false, note: '', badges: [],
      });
    }
    this.draw();
    this.main.querySelector(`[data-focus="${i}-${it.sets.length - 1}-${it.kind === 'cardio' ? 'duration' : it.type === 'time_and_reps' ? 'reps' : 'weight'}"]`)?.focus();
  }

  toggleLink(i) {
    const items = this.draft.items;
    this.remember();
    const a = items[i], b = items[i + 1];
    if (a.supersetKey && a.supersetKey === b.supersetKey) {
      const key = newKey();
      for (let k = i + 1; k < items.length && items[k].kind === 'run' && items[k].supersetKey === a.supersetKey; k++) items[k].supersetKey = key;
    } else {
      const key = a.supersetKey || b.supersetKey || newKey();
      a.supersetKey = key;
      b.supersetKey = key;
    }
    this.draw();
  }

  async reset() {
    if (this.dirty() && !(await confirmDialog({ title: t('editor.discard'), text: t('editor.discardConfirm'), ok: t('editor.discard'), danger: true }))) return;
    this.draft = JSON.parse(this.original);
    this.problems = [];
    this.message = null;
    this.draw();
  }

  leave(e) {
    if (!this.dirty()) { this.dispose(); return; }
    e.preventDefault();
    e.stopPropagation();
    const href = e.currentTarget.getAttribute('href');
    confirmDialog({ title: t('editor.leaveTitle'), text: t('editor.leaveConfirm'), ok: t('editor.leave'), danger: true }).then((yes) => {
      if (!yes) return;
      this.dispose();
      navigate(href);
    });
  }

  /** The draft as the phone takes it; problems for the fields it could not read. */
  body() {
    const d = this.draft, w = this.w;
    const problems = [];
    const timestamp = d.date ? new Date(d.date).getTime() : NaN;
    if (!Number.isFinite(timestamp)) problems.push({ index: -1, field: 'timestamp' });
    // A date left alone keeps its seconds
    const ts = d.date === localInput(w.timestamp) ? w.timestamp : timestamp;
    // A duration left alone keeps its seconds (the field shows whole minutes)
    const durationMs = d.duration === durationText(w.durationMs) ? (w.durationMs ?? null) : parseDuration(d.duration);
    if (Number.isNaN(durationMs)) problems.push({ index: -1, field: 'duration' });
    const items = d.items.map((it, i) => {
      if (it.kind === 'cardio') {
        return {
          kind: 'cardio', exerciseId: it.exerciseId,
          cardio: it.sets.map((s, k) => {
            const seconds = parseClock(s.duration);
            const km = s.kmValue != null && s.km === fieldNum(s.kmValue) ? s.kmValue : s.km === '' ? 0 : num(s.km);
            if (seconds == null) problems.push({ index: i, field: `s${k}.duration` });
            if (km == null) problems.push({ index: i, field: `s${k}.distance` });
            return { id: s.id, seconds: seconds ?? 0, km: km ?? 0, rpe: num(s.rpe), note: s.note.trim() || null };
          }),
        };
      }
      return {
        kind: 'run', exerciseId: it.exerciseId, fromOrder: it.fromOrder, type: it.type, supersetKey: it.supersetKey,
        sets: it.sets.map((s, k) => {
          const weight = s.weight === '' ? 0 : num(s.weight);
          const reps = s.reps === '' ? 0 : Number(s.reps);
          const duration = it.type === 'strength' ? null : parseClock(s.duration);
          if (weight == null) problems.push({ index: i, field: `s${k}.weight` });
          if (!Number.isInteger(reps) || reps < 0) problems.push({ index: i, field: `s${k}.reps` });
          if (it.type !== 'strength' && duration == null) problems.push({ index: i, field: `s${k}.duration` });
          // A weight left as it was read goes back as it was (pounds there and back would move it a little)
          const weightKg = s.weightKg != null && s.weight === fromKg(s.weightKg) ? s.weightKg : toKg(weight ?? 0);
          return { id: s.id, weightKg, reps: Number.isInteger(reps) ? reps : 0, durationSeconds: duration, rpe: num(s.rpe), isWarmup: s.warmup, note: s.note.trim() || null };
        }),
      };
    });
    if (problems.length) return { problems };
    return {
      save: {
        fingerprint: w.fingerprint, name: d.name, timestamp: ts, durationMs, deload: d.deload,
        journal: w.journalEnabled ? { rating: d.rating, note: d.note.trim() || null, tagIds: d.tagIds } : null,
        items,
      },
    };
  }

  async save() {
    if (this.busy) return;
    const built = this.body();
    if (built.problems) { this.problems = built.problems; this.message = this.error(t('editor.fixFields')); this.draw(); return; }
    this.busy = true;
    let result;
    try {
      result = await api(`/workouts/${this.w.id}`, { method: 'PUT', body: built.save });
    } catch (e) {
      result = e.data;
      if (!result) { this.busy = false; this.message = this.error(t(e.code === 'read_only' ? 'editor.readOnly' : 'error.genericText')); this.draw(); return; }
    }
    this.busy = false;
    await this.handle(result);
  }

  async handle(result) {
    switch (result.state) {
      case 'saved': {
        this.problems = [];
        this.load(await api(`/workouts/${this.w.id}/edit`));
        this.saved = true;
        this.message = h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('editor.savedOnPhone'), ' ',
          h('a', { href: `/workouts/${this.w.id}`, onclick: () => this.dispose() }, t('wedit.open')));
        this.draw();
        break;
      }
      case 'conflict':
        this.message = h('div', { class: 'data-note warn', role: 'alert' }, icon('info'), h('span', {}, t('wedit.conflict')),
          h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.reload(false) }, t('editor.reloadDiscard')),
          h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.reload(true) }, t('editor.reloadKeep')));
        this.draw();
        break;
      case 'invalid':
        this.problems = result.problems;
        this.message = this.error(t(result.problems.some((p) => p.code === 'gone') ? 'wedit.gone' : 'editor.fixFields'));
        this.draw();
        break;
      default:
        this.message = this.error(t('error.notFound'));
        this.draw();
    }
  }

  /**
   * After a conflict: the workout as it is now. With [keep], what this browser changed goes on top of it, set by set
   * (a field left alone takes the phone's value); sets removed elsewhere are dropped, sets and exercises added here
   * stay, exercises the phone added since come last.
   */
  async reload(keep) {
    const fresh = await api(`/workouts/${this.w.id}/edit`);
    const mine = this.draft;
    const base = JSON.parse(this.original);
    this.load(fresh);
    if (keep) {
      const theirs = this.draft;
      const pick = (field) => (JSON.stringify(mine[field]) !== JSON.stringify(base[field]) ? mine[field] : theirs[field]);
      const setsOf = (draft) => {
        const map = new Map();
        draft.items.forEach((it) => it.sets.forEach((s) => { if (s.id != null) map.set(it.kind + s.id, { item: it, set: s }); }));
        return map;
      };
      const baseSets = setsOf(base), theirSets = setsOf(theirs);
      const used = new Set();
      const items = [];
      for (const it of mine.items) {
        const sets = [];
        let home = null;
        for (const s of it.sets) {
          if (s.id == null) { sets.push(s); continue; }
          const now = theirSets.get(it.kind + s.id);
          if (!now) continue;
          home = home || now.item;
          const was = (baseSets.get(it.kind + s.id) || { set: s }).set;
          const merged = { ...now.set };
          for (const key of Object.keys(s)) if (JSON.stringify(s[key]) !== JSON.stringify(was[key])) merged[key] = s[key];
          sets.push(merged);
        }
        if (!sets.length) continue;
        if (home) used.add(home);
        // An exercise that was there takes its place as the phone has it now
        items.push({ ...it, ...(home ? { fromOrder: home.fromOrder, exerciseId: home.exerciseId } : {}), sets });
      }
      for (const it of theirs.items) if (!used.has(it) && it.sets.every((s) => s.id == null || !baseSets.has(it.kind + s.id))) items.push(it);
      this.draft = { name: pick('name'), date: pick('date'), duration: pick('duration'), deload: pick('deload'), rating: pick('rating'), note: pick('note'), tagIds: pick('tagIds'), items };
    }
    this.problems = [];
    this.message = keep ? h('p', { class: 'data-note', role: 'status' }, icon('info'), h('span', {}, t('wedit.keptDraft'))) : null;
    this.draw();
  }

  async undoSave() {
    if (this.dirty() && !(await confirmDialog({ title: t('editor.undoSave'), text: t('editor.discardConfirm'), ok: t('editor.undoSave'), danger: true }))) return;
    let result;
    try {
      result = await api(`/workouts/${this.w.id}/undo`, { method: 'POST' });
    } catch (e) {
      result = e.data || { state: 'error' };
    }
    if (result.state === 'saved') {
      this.load(await api(`/workouts/${this.w.id}/edit`));
      this.saved = false;
      this.message = h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('wedit.undone'));
    } else {
      this.message = this.error(t(result.state === 'conflict' ? 'wedit.undoConflict' : 'error.genericText'));
    }
    this.draw();
  }

  error(text) { return h('p', { class: 'form-error', role: 'alert' }, text); }

  // endregion
}
