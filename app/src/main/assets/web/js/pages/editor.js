// Routine editor: the whole routine as a table, changed in the browser (a draft) and saved to the phone at once.
// The phone refuses a save over a routine that changed since it was read, asks before saving one a workout is
// running on, and keeps the last save to take back. Advanced exercises change only the numbers of their blocks.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon, fill } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, chip, equipmentName } from '../parts.js';
import { navigate } from '../router.js';
import { parseClock, clockText, num, toKg, fromKg, fieldNum } from '../fields.js';
import { confirmDialog, askText } from '../dialog.js';

let exerciseCache = null;

export async function renderRoutineEditor(main, { id }) {
  const back = { href: `/routines/${id}`, label: t('nav.routines') };
  fill(main, h('div', { class: 'page' }, pageHead({ title: '', back }), loading()));
  let r;
  try {
    [r] = await Promise.all([api(`/routines/${encodeURIComponent(id)}/edit`), api('/exercises').then((x) => { exerciseCache = x; })]);
  } catch (e) {
    fill(main, h('div', { class: 'page' }, pageHead({ title: t('editor.title'), back }), errorState(e, () => renderRoutineEditor(main, { id }))));
    return;
  }
  document.title = `${t('editor.title')} · ${r.name} · Trainable`;
  new Editor(main, r).draw();
}

class Editor {
  constructor(main, r) {
    this.main = main;
    this.load(r);
    this.week = Math.min(Math.max(1, r.currentWeek), r.weeksCount);
    this.message = null;
    this.problems = [];
    this.onKey = (e) => this.key(e);
    this.onLeave = (e) => { if (this.dirty()) { e.preventDefault(); e.returnValue = ''; } };
    document.addEventListener('keydown', this.onKey);
    window.addEventListener('beforeunload', this.onLeave);
  }

  /** The routine as read: the draft starts from it. */
  load(r) {
    this.r = r;
    this.draft = {
      name: r.name,
      note: r.note || '',
      currentWeek: r.currentWeek,
      rows: r.exercises.map((e) => ({
        planExerciseId: e.planExerciseId, exerciseId: e.exerciseId, name: e.name, category: e.category, equipment: e.equipment,
        type: e.type, sets: String(e.sets), reps: e.reps, rest: clockText(e.restSeconds),
        weight: fromKg(e.weightPresetKg), weightKg: e.weightPresetKg ?? null, duration: e.durationSeconds ? clockText(e.durationSeconds) : '',
        distance: e.distanceKm != null ? fieldNum(e.distanceKm) : '', supersetKey: e.supersetId,
        blocks: Object.keys(e.blocks).length ? JSON.parse(JSON.stringify(e.blocks)) : null,
      })),
    };
    this.original = JSON.stringify(this.draft);
    this.history = [];
  }

  dirty() { return JSON.stringify(this.draft) !== this.original; }

  /** Keeps the draft as it was before a change, for ⌘Z. */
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
    const r = this.r, d = this.draft;
    document.title = `${t('editor.title')} · ${r.name} · Trainable`;
    const focus = document.activeElement && this.main.contains(document.activeElement) ? document.activeElement.dataset.focus : null;
    const name = h('input', {
      class: 'editor-name', id: 'ed-name', value: d.name, maxlength: '100', dataset: { focus: 'name' }, 'aria-invalid': this.bad(-1, 'name') ? 'true' : null,
      onfocus: () => this.remember(), oninput: (e) => { d.name = e.target.value; this.status(); },
    });
    const note = h('textarea', {
      class: 'editor-note', rows: '2', placeholder: t('editor.notePlaceholder'), dataset: { focus: 'note' },
      onfocus: () => this.remember(), oninput: (e) => { d.note = e.target.value; this.status(); },
    }, d.note);
    this.statusEl = h('span', { class: 'editor-status', role: 'status' });
    const head = h('section', { class: 'card editor-head' },
      h('a', { class: 'back-link', href: `/routines/${r.id}`, onclick: (e) => this.leave(e) }, icon('arrow_back'), t('editor.back')),
      h('div', { class: 'editor-head-row' },
        h('div', { class: 'field grow' }, h('label', { class: 'field-label', for: 'ed-name' }, t('editor.name')), name),
        h('div', { class: 'editor-actions' },
          this.statusEl,
          h('button', { type: 'button', class: 'btn', onclick: () => this.reset() }, t('editor.discard')),
          h('button', { type: 'button', class: 'btn btn-primary', onclick: () => this.save() }, icon('check'), t('editor.save')),
        ),
      ),
      note,
    );

    const notices = [];
    if (this.message) notices.push(this.message);
    if (r.workoutRunning) notices.push(h('p', { class: 'data-note warn' }, icon('info'), h('span', {}, t('editor.running'))));
    if (r.archived) notices.push(h('p', { class: 'data-note' }, icon('info'), h('span', {}, t('editor.archivedNote'))));
    if (r.undoAvailable) notices.push(h('div', { class: 'data-note' }, icon('history'), h('span', {}, t('editor.undoHint')),
      h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.undoSave() }, t('editor.undoSave'))));

    const weeks = r.weeksCount > 1 ? h('div', { class: 'week-bar' },
      h('div', { class: 'segmented', role: 'group', 'aria-label': t('routines.programWeek') },
        Array.from({ length: r.weeksCount }, (_, i) => h('button', {
          type: 'button', 'aria-pressed': String(this.week === i + 1), onclick: () => { this.week = i + 1; this.draw(); },
        }, 'W' + (i + 1)))),
      h('label', { class: 'check' }, t('editor.currentWeek'),
        h('select', {
          class: 'select small', dataset: { focus: 'week' },
          onchange: (e) => { this.remember(); d.currentWeek = Number(e.target.value); this.status(); },
        }, Array.from({ length: r.weeksCount }, (_, i) => h('option', { value: String(i + 1), selected: d.currentWeek === i + 1 }, 'W' + (i + 1))))),
      h('span', { class: 'body-s' }, t('editor.weekNote')),
    ) : null;

    fill(this.main, h('div', { class: 'page editor' },
      head,
      notices,
      weeks,
      h('section', { class: 'card editor-table-card', 'aria-label': t('routines.exercises') }, this.table(), this.adder()),
      h('p', { class: 'editor-keys body-s' },
        h('span', {}, h('b', {}, 'Tab'), ' ', t('editor.keyTab')),
        h('span', {}, h('b', {}, '⌘S'), ' ', t('editor.keySave')),
        h('span', {}, h('b', {}, '⌘Z'), ' ', t('editor.keyUndo')),
        h('span', {}, h('b', {}, 'Alt ↑↓'), ' ', t('editor.keyMove')),
        h('span', { class: 'ss-key' }, h('span', { class: 'ss-bar', 'aria-hidden': 'true' }), t('routines.superset')),
      ),
    ));
    this.status();
    if (focus) this.main.querySelector(`[data-focus="${CSS.escape(focus)}"]`)?.focus();
  }

  bad(index, field) { return this.problems.some((p) => p.index === index && p.field === field); }

  status() {
    if (!this.statusEl) return;
    const dirty = this.dirty();
    this.statusEl.textContent = dirty ? t('editor.unsaved') : this.saved ? t('editor.saved') : t('editor.noChanges');
    this.statusEl.className = 'editor-status' + (dirty ? ' dirty' : this.saved ? ' saved' : '');
  }

  table() {
    const r = this.r, d = this.draft;
    const weightCol = r.startingWeights;
    const unit = f.weightUnit();
    const cols = h('div', { class: 'ed-row ed-head' + (weightCol ? ' with-weight' : ''), 'aria-hidden': 'true' },
      h('span', {}), h('span', {}, t('editor.colExercise')), h('span', {}, t('editor.colSets')), h('span', {}, t('editor.colReps')),
      weightCol ? h('span', {}, t('editor.colStart', { unit })) : null, h('span', {}, t('editor.colRest')), h('span', {}));
    if (!d.rows.length) return h('div', {}, cols, h('p', { class: 'empty-inline' }, t('editor.empty')));
    return h('div', { class: 'ed-table', role: 'list' }, cols, d.rows.map((row, i) => this.row(row, i, weightCol)));
  }

  input(row, i, key, label, { width, onchange, mode = 'text' } = {}) {
    return h('input', {
      class: 'cell' + (width ? ' ' + width : ''), value: row[key] ?? '', 'aria-label': `${label} · ${row.name}`, inputmode: mode,
      dataset: { focus: `${key}-${i}` }, 'aria-invalid': this.bad(i, key === 'weight' ? 'weight' : key) ? 'true' : null,
      onfocus: () => this.remember(),
      oninput: (e) => { row[key] = e.target.value; if (onchange) onchange(); this.status(); },
    });
  }

  row(row, i, weightCol) {
    const d = this.draft;
    const prev = d.rows[i - 1], next = d.rows[i + 1];
    const inSuperset = row.supersetKey && ((prev && prev.supersetKey === row.supersetKey) || (next && next.supersetKey === row.supersetKey));
    const linkedNext = row.supersetKey && next && next.supersetKey === row.supersetKey;
    const meta = [row.category, equipmentName(row.equipment), row.type !== 'strength' ? t('editor.type_' + row.type) : null].filter(Boolean).join(' · ');
    const tools = h('span', { class: 'row-tools' },
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('editor.moveUp', { name: row.name }), disabled: i === 0, onclick: () => this.move(i, -1) }, h('span', { 'aria-hidden': 'true' }, '↑')),
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('editor.moveDown', { name: row.name }), disabled: !next, onclick: () => this.move(i, 1) }, h('span', { 'aria-hidden': 'true' }, '↓')),
      next ? h('button', {
        type: 'button', class: 'icon-btn small' + (linkedNext ? ' on' : ''), 'aria-pressed': String(!!linkedNext),
        'aria-label': t(linkedNext ? 'editor.unlink' : 'editor.link', { name: row.name }), title: t(linkedNext ? 'editor.unlink' : 'editor.link', { name: row.name }),
        onclick: () => this.toggleLink(i),
      }, icon('link')) : h('span', { class: 'icon-btn small', 'aria-hidden': 'true' }),
      h('button', { type: 'button', class: 'icon-btn small', 'aria-label': t('editor.remove', { name: row.name }), title: t('editor.remove', { name: row.name }), onclick: () => this.remove(i) }, icon('close')),
    );
    const name = h('span', { class: 'ed-name' + (inSuperset ? ' superset' : '') },
      h('strong', {}, row.name), meta ? h('span', { class: 'row-meta' }, meta) : null,
      row.planExerciseId == null ? chip(t('editor.new'), 'chip-tonal') : null);

    let middle;
    if (row.blocks) {
      middle = h('span', { class: 'ed-blocks' }, this.blocks(row, i));
    } else if (row.type === 'cardio') {
      middle = [
        this.input(row, i, 'sets', t('editor.colSets'), { width: 'narrow', mode: 'numeric' }),
        h('span', { class: 'pair' }, this.input(row, i, 'duration', t('editor.duration'), { mode: 'numeric' }), this.input(row, i, 'distance', t('editor.distance'), { mode: 'decimal' }), h('span', { class: 'unit' }, 'km')),
        weightCol ? h('span', {}) : null,
      ];
    } else if (row.type !== 'strength') {
      middle = [
        this.input(row, i, 'sets', t('editor.colSets'), { width: 'narrow', mode: 'numeric' }),
        h('span', { class: 'pair' }, this.input(row, i, 'duration', t('editor.duration'), { mode: 'numeric' }), h('span', { class: 'unit' }, t('editor.timeUnit'))),
        weightCol ? h('span', {}) : null,
      ];
    } else {
      middle = [
        this.input(row, i, 'sets', t('editor.colSets'), { width: 'narrow', mode: 'numeric' }),
        this.input(row, i, 'reps', t('editor.colReps')),
        weightCol ? this.input(row, i, 'weight', t('editor.colStart', { unit: f.weightUnit() }), { mode: 'decimal' }) : null,
      ];
    }
    return h('div', {
      class: 'ed-row' + (weightCol ? ' with-weight' : '') + (row.blocks ? ' advanced' : ''), role: 'listitem', dataset: { index: String(i) },
      onkeydown: (e) => { if (e.altKey && (e.key === 'ArrowUp' || e.key === 'ArrowDown')) { e.preventDefault(); this.move(i, e.key === 'ArrowUp' ? -1 : 1, e.target.dataset.focus); } },
    },
      h('span', { class: 'ed-num', 'aria-hidden': 'true' }, String(i + 1)),
      name,
      middle,
      this.input(row, i, 'rest', t('editor.colRest'), { width: 'narrow', mode: 'numeric' }),
      tools,
    );
  }

  /** The blocks of the week shown, with their numbers editable; kind and techniques as the app writes them. */
  blocks(row, i) {
    const list = row.blocks[this.week] || row.blocks[String(this.week)];
    if (!list || !list.length) return h('span', { class: 'body-s' }, t('editor.noBlocksWeek', { n: this.week }));
    const unit = f.weightUnit();
    return [
      ...list.map((b, k) => {
        const label = `${row.name} · W${this.week} · ${t('editor.block', { n: k + 1 })}`;
        const field = (key, value, aria, set) => h('input', {
          class: 'cell tiny', value, 'aria-label': `${aria} · ${label}`, dataset: { focus: `b${i}-${this.week}-${k}-${key}` },
          'aria-invalid': this.bad(i, 'blocks') ? 'true' : null, onfocus: () => this.remember(),
          oninput: (e) => { set(e.target.value); this.status(); },
        });
        const intensity = b.intensityType === 'none' ? null : b.intensityType === 'weight' || b.intensityType === 'bodyweight'
          ? [field('i', fromKg(b.intensityValue), t('editor.intensity_weight'), (v) => { b.intensityValue = toKg(num(v)); }), h('span', { class: 'unit' }, b.intensityType === 'bodyweight' ? '+' + unit : unit)]
          : [field('i', b.intensityValue ?? '', t('editor.intensity_' + b.intensityType), (v) => { b.intensityValue = num(v); }), h('span', { class: 'unit' }, b.intensityType === 'percent' ? '%' : 'RPE')];
        return h('span', { class: 'block-line', title: b.text },
          b.repMode === 'total'
            ? [field('t', b.totalReps ?? '', t('editor.totalReps'), (v) => { b.totalReps = num(v); }), h('span', { class: 'unit' }, t('editor.repsTotal'))]
            : [field('s', b.sets, t('editor.colSets'), (v) => { b.sets = v; }), h('span', { class: 'unit' }, '×'),
              b.repMode === 'amrap' ? h('span', { class: 'unit' }, 'MAX') : field('r', b.reps, t('editor.colReps'), (v) => { b.reps = v; })],
          intensity ? [h('span', { class: 'unit' }, '@'), intensity] : null,
          h('span', { class: 'block-text body-s' }, b.text),
        );
      }),
      h('span', { class: 'body-s' }, t('editor.blocksNote')),
    ];
  }

  adder() {
    const listId = 'ed-exercises';
    const options = (exerciseCache || []).filter((e) => !e.isHidden);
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
      const cardio = found.isCardio || /cardio/i.test(found.category);
      this.draft.rows.push({
        planExerciseId: null, exerciseId: found.id, name: found.name, category: found.category, equipment: found.equipment,
        type: cardio ? 'cardio' : 'strength', sets: cardio ? '1' : '3', reps: '10', rest: cardio ? '0:00' : '1:30', weight: '', duration: '', distance: '',
        supersetKey: null, blocks: null,
      });
      this.draw();
      this.main.querySelector('[data-focus="add"]')?.focus();
    };
    return h('div', { class: 'ed-add' }, icon('add'), input,
      h('datalist', { id: listId }, options.map((e) => h('option', { value: e.name }, [e.category, equipmentName(e.equipment)].filter(Boolean).join(' · ')))));
  }

  // endregion

  // region Changes

  move(i, delta, focusKey) {
    const j = i + delta, rows = this.draft.rows;
    if (j < 0 || j >= rows.length) return;
    this.remember();
    [rows[i], rows[j]] = [rows[j], rows[i]];
    this.draw();
    if (focusKey) this.main.querySelector(`[data-focus="${CSS.escape(focusKey.replace(/-\d+$/, '-' + j))}"]`)?.focus();
  }

  remove(i) {
    this.remember();
    this.draft.rows.splice(i, 1);
    this.draw();
  }

  /** Joins row i and the next one in a superset, or splits them. */
  toggleLink(i) {
    const rows = this.draft.rows;
    this.remember();
    const a = rows[i], b = rows[i + 1];
    if (a.supersetKey && a.supersetKey === b.supersetKey) {
      const key = 'k' + Math.random().toString(36).slice(2);
      for (let k = i + 1; k < rows.length && rows[k].supersetKey === a.supersetKey; k++) rows[k].supersetKey = key;
    } else {
      const key = a.supersetKey || b.supersetKey || 'k' + Math.random().toString(36).slice(2);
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

  /** The draft as the phone takes it; null with the fields it could not read marked. */
  body(confirmRunning) {
    const d = this.draft;
    const problems = [];
    const exercises = d.rows.map((row, i) => {
      const sets = Number(row.sets);
      const rest = parseClock(row.rest);
      if (rest == null) problems.push({ index: i, field: 'rest' });
      const duration = row.duration === '' ? null : parseClock(row.duration);
      if (row.duration !== '' && duration == null) problems.push({ index: i, field: 'duration' });
      const distance = row.distance === '' ? null : num(row.distance);
      if (row.distance !== '' && distance == null) problems.push({ index: i, field: 'distance' });
      const weight = row.weight === '' ? null : num(row.weight);
      if (row.weight !== '' && weight == null) problems.push({ index: i, field: 'weight' });
      if (!Number.isInteger(sets)) problems.push({ index: i, field: 'sets' });
      return {
        planExerciseId: row.planExerciseId, exerciseId: row.exerciseId, type: row.type, sets: Number.isInteger(sets) ? sets : 0,
        reps: row.reps, restSeconds: rest ?? 0,
        // A weight left as it was read goes back as it was (pounds there and back would move it a little)
        weightPresetKg: row.weightKg != null && row.weight === fromKg(row.weightKg) ? row.weightKg : toKg(weight), durationSeconds: duration, distanceKm: distance,
        supersetKey: row.supersetKey,
        blocks: row.blocks ? Object.fromEntries(Object.entries(row.blocks).map(([w, list]) => [w, list.map((b) => ({
          sets: Number(b.sets) || 0, reps: String(b.reps ?? ''), totalReps: b.totalReps ?? null, intensityValue: b.intensityValue ?? null, restSeconds: b.restSeconds ?? null,
        }))])) : null,
      };
    });
    if (problems.length) return { problems };
    return { save: { fingerprint: this.r.fingerprint, name: d.name, note: d.note || null, currentWeek: d.currentWeek, exercises, confirmRunning } };
  }

  async save(confirmRunning = false) {
    if (this.busy) return;
    const built = this.body(confirmRunning);
    if (built.problems) { this.problems = built.problems; this.message = this.error(t('editor.fixFields')); this.draw(); return; }
    this.busy = true;
    let result;
    try {
      result = await api(`/routines/${this.r.id}`, { method: 'PUT', body: built.save });
    } catch (e) {
      this.busy = false;
      // A refused save (409, 422) still says why in its data
      result = e.data;
      if (!result) { this.message = this.error(t(e.code === 'read_only' ? 'editor.readOnly' : 'error.genericText')); this.draw(); return; }
    }
    this.busy = false;
    await this.handle(result);
  }

  async handle(result) {
    switch (result.state) {
      case 'saved': {
        this.problems = [];
        const fresh = await api(`/routines/${this.r.id}/edit`);
        this.load(fresh);
        this.saved = true;
        this.message = h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('editor.savedOnPhone'));
        this.draw();
        break;
      }
      case 'running':
        if (await confirmDialog({ title: t('editor.runningTitle'), text: t('editor.runningConfirm'), ok: t('editor.saveAnyway') })) return this.save(true);
        break;
      case 'conflict':
        this.message = h('div', { class: 'data-note warn', role: 'alert' }, icon('info'), h('span', {}, t('editor.conflict')),
          h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.reload(false) }, t('editor.reloadDiscard')),
          h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => this.reload(true) }, t('editor.reloadKeep')));
        this.draw();
        break;
      case 'invalid':
        this.problems = result.problems;
        this.message = this.error(t('editor.fixFields'));
        this.draw();
        break;
      default:
        this.message = this.error(t('error.notFound'));
        this.draw();
    }
  }

  /**
   * After a conflict: the routine as it is now. With [keep], what this browser changed goes on top of it, field by
   * field (a field left alone takes the phone's value); exercises removed elsewhere are dropped, added ones come last.
   */
  async reload(keep) {
    const fresh = await api(`/routines/${this.r.id}/edit`);
    const mine = this.draft;
    const base = JSON.parse(this.original);
    this.load(fresh);
    if (keep) {
      const theirs = this.draft;
      const pick = (field) => (JSON.stringify(mine[field]) !== JSON.stringify(base[field]) ? mine[field] : theirs[field]);
      const baseRows = new Map(base.rows.filter((x) => x.planExerciseId != null).map((x) => [x.planExerciseId, x]));
      const theirRows = new Map(theirs.rows.filter((x) => x.planExerciseId != null).map((x) => [x.planExerciseId, x]));
      const rows = [];
      for (const row of mine.rows) {
        if (row.planExerciseId == null) { rows.push(row); continue; }
        const now = theirRows.get(row.planExerciseId);
        if (!now) continue;
        const was = baseRows.get(row.planExerciseId) || row;
        const merged = { ...now };
        for (const key of Object.keys(row)) if (JSON.stringify(row[key]) !== JSON.stringify(was[key])) merged[key] = row[key];
        rows.push(merged);
      }
      // Exercises the phone added since: last, as they are
      for (const row of theirs.rows) if (!baseRows.has(row.planExerciseId) && !rows.some((x) => x.planExerciseId === row.planExerciseId)) rows.push(row);
      this.draft = { name: pick('name'), note: pick('note'), currentWeek: pick('currentWeek'), rows };
    }
    this.message = keep ? h('p', { class: 'data-note', role: 'status' }, icon('info'), h('span', {}, t('editor.keptDraft'))) : null;
    this.draw();
  }

  async undoSave() {
    if (this.dirty() && !(await confirmDialog({ title: t('editor.undoSave'), text: t('editor.discardConfirm'), ok: t('editor.undoSave'), danger: true }))) return;
    let result;
    try {
      result = await api(`/routines/${this.r.id}/undo`, { method: 'POST' });
    } catch (e) {
      result = e.data || { state: 'error' };
    }
    if (result.state === 'saved') {
      this.load(await api(`/routines/${this.r.id}/edit`));
      this.message = h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('editor.undone'));
    } else {
      this.message = this.error(t(result.state === 'conflict' ? 'editor.undoConflict' : 'error.genericText'));
    }
    this.draw();
  }

  error(text) { return h('p', { class: 'form-error', role: 'alert' }, text); }

  // endregion
}

/** Asks for a name and makes a new empty routine, then opens it in the editor. */
export async function newRoutine() {
  const name = await askText({ title: t('editor.newRoutine'), label: t('editor.newName'), ok: t('editor.create') });
  if (!name) return;
  const id = await api('/routines', { method: 'POST', body: { name } });
  navigate(`/routines/${id}/edit`);
}
