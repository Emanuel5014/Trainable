// Dati: the full backup (download, and restore with the phone's yes), the history as CSV (export with the app's
// choices, import with a preview and undo), and the routines: the HTML report and their .trainableplan files.

import { api, upload } from '../api.js';
import { t } from '../i18n.js';
import { h, icon, fill } from '../ui.js';
import * as f from '../format.js';
import { pageHead, loading, errorState, chip } from '../parts.js';

export async function renderData(main) {
  const head = pageHead({ eyebrow: t('eyebrow.data'), title: t('nav.data') });
  fill(main, h('div', { class: 'page' }, head, loading()));
  let summary, session;
  try {
    // The permissions as the phone has them now (they may have changed since the page was opened)
    [summary, session] = await Promise.all([api('/data'), api('/session')]);
  } catch (e) {
    fill(main, h('div', { class: 'page' }, head, errorState(e, () => renderData(main))));
    return;
  }
  const can = { edit: !!(session.browser && session.browser.canEdit), body: !!(session.browser && session.browser.canSeeBody) };
  fill(main, h('div', { class: 'page' },
    head,
    h('div', { class: 'grid-2 data-grid' }, backupCard(summary, can), csvExportCard()),
    csvImportCard(can),
    routinesCard(summary, can),
  ));
}

function card(id, eyebrow, ...children) {
  return h('section', { class: 'card stack', 'aria-labelledby': id }, h('h2', { id, class: 'card-eyebrow' }, eyebrow), ...children);
}

function note(text, iconName = 'info') {
  return h('p', { class: 'data-note' }, icon(iconName), h('span', {}, text));
}

/** A hidden file input opened by a button. */
function filePicker(accept, onFile) {
  const input = h('input', { type: 'file', accept, class: 'visually-hidden', tabindex: '-1', 'aria-hidden': 'true' });
  input.addEventListener('change', () => { const file = input.files[0]; input.value = ''; if (file) onFile(file); });
  return input;
}

function sizeText(bytes) {
  if (bytes >= 1024 * 1024 * 1024) return f.num(bytes / 1024 / 1024 / 1024, 1) + ' GB';
  if (bytes >= 1024 * 1024) return f.num(bytes / 1024 / 1024, 1) + ' MB';
  return f.num(Math.max(1, bytes / 1024), 0) + ' KB';
}

// region Backup and restore

function backupCard(s, can) {
  const facts = [t('overview.workoutsN', { n: s.workouts }), t('data.routinesN', { n: s.routines })];
  if (s.checkPhotos) facts.push(t('body.photosN', { n: s.checkPhotos }));
  const withPhotos = h('input', { type: 'checkbox', checked: true });
  const download = h('a', { class: 'btn btn-primary', href: '/api/v2/data/backup?images=1', download: '' }, icon('import_export'), t('data.downloadBackup'));
  withPhotos.addEventListener('change', () => { download.href = '/api/v2/data/backup?images=' + (withPhotos.checked ? '1' : '0'); });
  const restoreBox = h('div', { class: 'stack', 'aria-live': 'polite' });

  return card('backup-title', t('data.backup'),
    h('p', { class: 'title-l' }, facts.join(' · ')),
    h('p', { class: 'body-s' }, t(s.autoBackup ? 'data.autoOn' : 'data.autoOff')),
    can.body
      ? h('div', { class: 'stack' },
        h('label', { class: 'check' }, withPhotos, t('data.withPhotos')),
        h('div', { class: 'chip-row' }, download),
        h('p', { class: 'body-s' }, t('data.backupNote')))
      : note(t('data.backupNeedsBody'), 'lock'),
    h('hr', { class: 'divider' }),
    h('h3', { class: 'title-s' }, t('data.restore')),
    can.edit ? restoreBox : note(t('data.needsEdit'), 'lock'),
    can.edit ? restoreFlow(restoreBox, s) : null,
  );
}

/** Upload → waiting for the phone's yes → restoring (the phone starts again) → done, with the copy made before. */
function restoreFlow(box, s) {
  let timer = null;
  const picker = filePicker('.zip,application/zip', (file) => confirmUpload(file));

  function idle(message) {
    clearTimeout(timer);
    fill(box, ...[
      message,
      h('p', { class: 'body-s' }, t(s.backupFolder ? 'data.restoreNoteFolder' : 'data.restoreNoteDownloads')),
      h('div', { class: 'chip-row' }, h('button', { type: 'button', class: 'btn', onclick: () => picker.click() }, t('data.restoreFromFile'))),
      picker,
    ].filter(Boolean));
  }

  function confirmUpload(file) {
    fill(box, 
      h('div', { class: 'confirm-box', role: 'alertdialog', 'aria-labelledby': 'rc-title' },
        h('p', { id: 'rc-title', class: 'title-s' }, t('data.restoreConfirmTitle', { name: file.name })),
        h('p', { class: 'body-s' }, t('data.restoreConfirmText', { size: sizeText(file.size) })),
        h('div', { class: 'chip-row' },
          h('button', { type: 'button', class: 'btn btn-primary', onclick: () => send(file) }, t('data.restoreSend')),
          h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => idle() }, t('common.cancel')),
        ),
      ),
    );
    box.querySelector('.btn-primary').focus();
  }

  async function send(file) {
    const bar = h('progress', { max: '1', value: '0', class: 'progress' });
    fill(box, h('p', {}, t('data.uploading', { name: file.name })), bar);
    try {
      await upload('/data/restore', file, { onProgress: (p) => { bar.value = p; }, headers: { 'Content-Type': 'application/zip' } });
      poll();
    } catch (e) {
      idle(h('p', { class: 'form-error', role: 'alert' }, t(e.code === 'not_a_backup' ? 'data.notABackup' : e.code === 'too_large' ? 'data.tooLarge' : 'error.genericText')));
    }
  }

  async function cancel() {
    try { await api('/data/restore/cancel', { method: 'POST' }); } catch { /* gone anyway */ }
    idle();
  }

  // While the phone restores it starts again: calls fail for a while, then the server comes back with the result
  let restoring = false;
  async function poll() {
    clearTimeout(timer);
    let st;
    try {
      st = await api('/data/restore');
    } catch {
      if (!box.isConnected) return;
      if (restoring) fill(box, h('p', { class: 'restore-state' }, h('span', { class: 'spinner small', 'aria-hidden': 'true' }), t('data.restarting')));
      timer = setTimeout(poll, 2500);
      return;
    }
    if (!box.isConnected) return;
    switch (st.state) {
      case 'waiting':
        fill(box, 
          h('p', { class: 'restore-state' }, h('span', { class: 'spinner small', 'aria-hidden': 'true' }), t('data.waitingPhone')),
          h('p', { class: 'body-s' }, t('data.waitingNote')),
          h('div', { class: 'chip-row' }, h('button', { type: 'button', class: 'btn btn-quiet', onclick: cancel }, t('data.restoreCancel'))),
        );
        timer = setTimeout(poll, 2000);
        break;
      case 'restoring':
        restoring = true;
        fill(box, h('p', { class: 'restore-state' }, h('span', { class: 'spinner small', 'aria-hidden': 'true' }), t('data.restoringNow')));
        timer = setTimeout(poll, 2000);
        break;
      case 'done':
        fill(box, 
          h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('data.restored')),
          st.safetyCopy ? h('p', { class: 'body-s' }, t(st.safetyPlace === 'folder' ? 'data.copyInFolder' : 'data.copyInDownloads', { name: st.safetyCopy })) : null,
          h('div', { class: 'chip-row' }, h('button', { type: 'button', class: 'btn btn-primary', onclick: () => location.reload() }, icon('refresh'), t('data.reload'))),
        );
        break;
      case 'declined':
        idle(h('p', { class: 'form-error', role: 'alert' }, t('data.declined')));
        break;
      case 'failed':
        idle(h('p', { class: 'form-error', role: 'alert' }, t(st.safetyPlace === 'copy' ? 'data.failedCopy' : 'data.failedRestore')));
        break;
      default:
        if (restoring) { timer = setTimeout(poll, 2000); break; }
        idle();
    }
  }

  // Coming back to the page while a restore waits (or right after one)
  api('/data/restore').then((st) => {
    if (st && st.state !== 'none') poll(); else idle();
  }).catch(() => idle());
  return null;
}

// endregion

// region CSV export

const EXPORT_PERIODS = ['all', '30d', '3m', 'thisYear', 'lastYear', 'custom'];

function csvExportCard() {
  const sel = { routine: '', period: 'all', from: '', to: '', kinds: 'ALL', warmup: true, deload: true };
  const routine = h('select', { class: 'select', id: 'x-routine' });
  const period = h('select', { class: 'select', id: 'x-period' }, EXPORT_PERIODS.map((p) => h('option', { value: p }, t('data.period_' + p))));
  const dates = h('div', { class: 'date-pair', hidden: true },
    h('label', { class: 'field' }, h('span', { class: 'field-label' }, t('workouts.from')), h('input', { type: 'date', class: 'select', dataset: { k: 'from' } })),
    h('label', { class: 'field' }, h('span', { class: 'field-label' }, t('workouts.to')), h('input', { type: 'date', class: 'select', dataset: { k: 'to' } })),
  );
  const kinds = ['ALL', 'STRENGTH', 'CARDIO'].map((k) => h('button', { type: 'button', dataset: { k }, onclick: () => { sel.kinds = k; refresh(); } }, t('data.kind_' + k)));
  const warm = h('input', { type: 'checkbox', checked: true });
  const deload = h('input', { type: 'checkbox', checked: true });
  const count = h('p', { class: 'title-l', role: 'status' });
  const fileName = h('p', { class: 'body-s' });
  const button = h('a', { class: 'btn btn-primary', download: '' }, icon('import_export'), t('data.exportCsv'));

  function range() {
    const now = new Date();
    const day0 = (d) => { const x = new Date(d); x.setHours(0, 0, 0, 0); return x.getTime(); };
    const day1 = (d) => { const x = new Date(d); x.setHours(23, 59, 59, 999); return x.getTime(); };
    switch (sel.period) {
      case '30d': return [day0(now.getTime() - 29 * 86400000), day1(now)];
      case '3m': return [day0(now.getTime() - 89 * 86400000), day1(now)];
      case 'thisYear': return [new Date(now.getFullYear(), 0, 1).getTime(), new Date(now.getFullYear() + 1, 0, 1).getTime() - 1];
      case 'lastYear': return [new Date(now.getFullYear() - 1, 0, 1).getTime(), new Date(now.getFullYear(), 0, 1).getTime() - 1];
      case 'custom': return [sel.from ? day0(sel.from + 'T00:00') : null, sel.to ? day1(sel.to + 'T00:00') : null];
      default: return [null, null];
    }
  }

  function query() {
    const q = new URLSearchParams();
    if (sel.routine === 'none') q.set('noRoutine', '1');
    else if (sel.routine.startsWith('p:')) q.set('plans', sel.routine.slice(2));
    else if (sel.routine.startsWith('g:')) q.set('groups', sel.routine.slice(2));
    const [from, to] = range();
    if (from != null) q.set('from', String(from));
    if (to != null) q.set('to', String(to));
    if (sel.kinds !== 'ALL') q.set('kinds', sel.kinds);
    if (!sel.warmup) q.set('warmup', '0');
    if (!sel.deload) q.set('deload', '0');
    return q.toString();
  }

  let asked = 0;
  async function refresh() {
    kinds.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.k === sel.kinds)));
    dates.hidden = sel.period !== 'custom';
    const n = ++asked;
    const q = query();
    let p;
    try {
      p = await api('/data/csv/preview' + (q ? '?' + q : ''));
    } catch (e) {
      count.textContent = t('error.genericText');
      return;
    }
    if (n !== asked) return;
    // The routines the history has, in the blocks of the app's export sheet
    const keep = routine.value;
    fill(routine, 
      h('option', { value: '' }, `${t('workouts.allRoutines')} (${p.anyRoutineWorkouts})`),
      p.noRoutineWorkouts != null ? h('option', { value: 'none' }, `${t('workouts.noRoutine')} (${p.noRoutineWorkouts})`) : null,
      p.routineBlocks.map((b) => h('optgroup', { label: b.group ? b.group.name : t(b.archived ? 'workouts.archivedRoutines' : 'workouts.routines') },
        b.group ? h('option', { value: 'g:' + b.group.id }, t('workouts.wholeGroup', { name: b.group.name, n: b.routines.reduce((x, r) => x + r.workouts, 0) })) : null,
        b.routines.map((r) => h('option', { value: 'p:' + r.id }, `${r.name}${r.from ? ' · ' + f.date(r.from, { month: 'short', year: 'numeric' }) : ''} (${r.workouts})`)))),
    );
    routine.value = keep;
    count.textContent = t('data.csvCount', { rows: f.num(p.rows, 0), n: p.workouts });
    fileName.textContent = p.workouts ? p.fileName : '';
    warm.parentElement.lastChild.textContent = ' ' + t('data.warmupSets', { n: p.warmupSets });
    deload.parentElement.lastChild.textContent = ' ' + t('data.deloadWorkouts', { n: p.deloadWorkouts });
    button.href = '/api/v2/data/csv' + (q ? '?' + q : '');
    button.toggleAttribute('aria-disabled', p.rows === 0);
    button.classList.toggle('disabled', p.rows === 0);
  }

  routine.addEventListener('change', () => { sel.routine = routine.value; refresh(); });
  period.addEventListener('change', () => { sel.period = period.value; refresh(); });
  dates.addEventListener('change', (e) => { sel[e.target.dataset.k] = e.target.value; refresh(); });
  warm.addEventListener('change', () => { sel.warmup = warm.checked; refresh(); });
  deload.addEventListener('change', () => { sel.deload = deload.checked; refresh(); });
  button.addEventListener('click', (e) => { if (button.classList.contains('disabled')) e.preventDefault(); });
  refresh();

  return card('csv-title', t('data.csvExport'),
    h('div', { class: 'date-pair' },
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'x-routine' }, t('workouts.routine')), routine),
      h('div', { class: 'field' }, h('label', { class: 'field-label', for: 'x-period' }, t('workouts.period')), period),
    ),
    dates,
    h('div', { class: 'segmented', role: 'group', 'aria-label': t('data.kinds') }, kinds),
    h('div', { class: 'checks' },
      h('label', { class: 'check' }, warm, h('span', {}, '')),
      h('label', { class: 'check' }, deload, h('span', {}, '')),
    ),
    count,
    fileName,
    h('div', { class: 'chip-row' }, button, h('span', { class: 'body-s' }, t('data.sameColumns'))),
  );
}

// endregion

// region CSV import

const ISSUE_CODES = ['MISSING_DATE', 'INVALID_DATE', 'MISSING_EXERCISE', 'INVALID_NUMBER', 'VALUE_TOO_LARGE', 'NO_VALUES', 'MISSING_REPS',
  'MISSING_DURATION', 'MISSING_CARDIO_VALUES', 'CARDIO_NOT_CARDIO_EXERCISE', 'UNKNOWN_TYPE', 'IGNORED_VALUE', 'FUTURE_DATE'];

function csvImportCard(can) {
  const body = h('div', { class: 'stack', 'aria-live': 'polite' });
  const section = card('imp-title', t('data.csvImport'), can.edit ? body : note(t('data.needsEdit'), 'lock'));
  if (!can.edit) return section;
  const picker = filePicker('.csv,text/csv,text/plain', (file) => load(file));
  section.append(picker);
  let busy = false;

  function start(message) {
    fill(body, ...[
      message,
      h('p', { class: 'body-s' }, t('data.importIntro')),
      h('div', { class: 'chip-row' }, h('button', { type: 'button', class: 'btn btn-primary', onclick: () => picker.click() }, t('data.chooseCsv'))),
    ].filter(Boolean));
  }

  async function call(promise) {
    if (busy) return;
    busy = true;
    body.querySelectorAll('button, input').forEach((b) => { b.disabled = true; });
    try {
      draw(await promise);
    } catch (e) {
      start(h('p', { class: 'form-error', role: 'alert' }, t(e.code === 'too_large' ? 'data.csvTooLarge' : 'error.genericText')));
    } finally {
      busy = false;
    }
  }

  function load(file) {
    fill(body, loading());
    call(api('/data/csv/import', { method: 'POST', raw: file, headers: { 'Content-Type': 'text/csv', 'X-File-Name': encodeURIComponent(file.name) } }));
  }

  const options = (o) => call(api('/data/csv/import/options', { method: 'POST', body: o }));

  function draw(s) {
    if (s.state === 'idle') return start();
    if (s.state === 'failed') {
      const extra = s.failure === 'not_a_history' && s.missingColumns.length ? ' ' + t('data.missingColumns', { list: s.missingColumns.join(', ') }) : '';
      return start(h('p', { class: 'form-error', role: 'alert' }, t('data.fail_' + s.failure) + extra));
    }
    if (s.state === 'done') return done(s.result);
    preview(s);
  }

  function preview(s) {
    const o = s.options;
    const tile = (value, label, cls = '') => h('div', { class: 'tile' }, h('strong', { class: cls }, value), h('span', { class: 'tile-label' }, label));
    const unit = ['kg', 'lb'].map((u) => h('button', { type: 'button', 'aria-pressed': String(o.weightUnit === u), onclick: () => options({ ...o, weightUnit: u }) }, u));
    const toggle = (key, label) => h('label', { class: 'check' },
      h('input', { type: 'checkbox', checked: o[key], onchange: (e) => options({ ...o, [key]: e.target.checked }) }), label);
    const newEx = s.exercises.filter((e) => e.isNew).length;
    const routines = s.routines.filter((r) => r.status !== 'EXISTING');
    fill(body, 
      h('p', { class: 'body-s' }, t('data.fileRead', { name: s.fileName, n: f.num(s.records, 0) })),
      h('div', { class: 'tiles tiles-tight' },
        tile(f.num(s.toImport, 0), t('data.workoutsToImport')),
        tile(f.num(s.sets, 0), t('data.setsToImport')),
        tile(f.num(s.duplicates, 0), t(o.skipDuplicates ? 'data.duplicatesSkipped' : 'data.duplicatesKept')),
        tile(String(newEx), t('data.newExercises'), newEx ? 'warn' : ''),
      ),
      s.firstDate ? h('p', { class: 'body-s' }, t('data.importSpan', { from: f.date(s.firstDate + 'T12:00'), to: f.date(s.lastDate + 'T12:00'), volume: f.volume(s.volumeKg) })) : null,
      h('div', { class: 'import-options' },
        h('div', { class: 'field' }, h('span', { class: 'field-label' }, t(s.unitFromFile ? 'data.unitFromFile' : 'data.unitOfFile')),
          h('div', { class: 'segmented', role: 'group', 'aria-label': t('data.unitOfFile') }, unit)),
        toggle('skipDuplicates', t('data.skipDuplicates')),
        toggle('fillNewRoutines', t('data.fillNewRoutines')),
      ),
      routines.length ? h('div', { class: 'stack' },
        h('h3', { class: 'title-s' }, t('data.routinesInFile')),
        h('ul', { class: 'plain-list' }, routines.map((r) => h('li', {}, h('label', { class: 'check' },
          h('input', {
            type: 'checkbox', checked: r.status === 'NEW',
            onchange: (e) => options({ ...o, declinedRoutines: e.target.checked ? o.declinedRoutines.filter((k) => k !== r.key) : [...o.declinedRoutines, r.key] }),
          }),
          h('span', {}, t('data.createRoutine', { name: r.name, n: r.workouts })))))),
      ) : null,
      s.exercises.length ? h('details', { class: 'import-details', open: newEx > 0 },
        h('summary', {}, t('data.exercisesInFile', { n: s.exercises.length })),
        h('div', { class: 'table-scroll' }, h('table', { class: 'compare import-table' },
          h('thead', {}, h('tr', {}, h('th', { scope: 'col' }, t('data.inFile')), h('th', { scope: 'col' }, t('data.inTrainable')), h('th', { scope: 'col', class: 'num' }, t('workouts.setsLabel')))),
          h('tbody', {}, s.exercises.map((e) => h('tr', {},
            h('th', { scope: 'row' }, e.fileName),
            h('td', {}, e.name, ' ', e.isNew ? chip(t('data.newExercise'), 'chip-warn') : e.viaTranslation ? chip(t('data.viaTranslation'), 'chip-quiet') : null),
            h('td', { class: 'num' }, String(e.sets)),
          ))),
        )),
        newEx ? h('p', { class: 'body-s' }, t('data.newExercisesNote')) : null,
      ) : null,
      s.issues.length ? h('details', { class: 'import-details' },
        h('summary', {}, t('data.issues', { errors: s.errors, warnings: s.warnings })),
        h('ul', { class: 'plain-list issue-list' }, s.issues.map((i) => h('li', { class: i.error ? 'error' : '' },
          h('strong', {}, t('data.line', { n: i.line })), ' ',
          ISSUE_CODES.includes(i.code) ? t('data.issue_' + i.code) : i.code,
          i.value ? h('span', { class: 'body-s' }, ` · “${i.value}”`) : null))),
        s.skippedRows ? h('p', { class: 'body-s' }, t('data.skippedRows', { n: s.skippedRows })) : null,
      ) : null,
      s.importError ? h('p', { class: 'form-error', role: 'alert' }, t('data.importFailed')) : null,
      h('div', { class: 'chip-row' },
        h('button', { type: 'button', class: 'btn btn-primary', disabled: s.toImport === 0, onclick: () => call(api('/data/csv/import/apply', { method: 'POST' })) },
          s.toImport ? t('data.importN', { n: s.toImport }) : t('data.nothingToImport')),
        h('button', { type: 'button', class: 'btn', onclick: () => picker.click() }, t('data.otherFile')),
      ),
    );
  }

  function done(r) {
    fill(body, 
      h('p', { class: 'restore-done', role: 'status' }, icon('check'), r.undone ? t('data.importUndone') : t('data.imported', { n: r.workouts, sets: f.num(r.sets, 0) })),
      !r.undone ? h('p', { class: 'body-s' }, [
        r.newExercises ? t('data.newExercisesN', { n: r.newExercises }) : null,
        r.newRoutines ? t('data.newRoutinesN', { n: r.newRoutines }) : null,
        r.skippedDuplicates ? t('data.skippedN', { n: r.skippedDuplicates }) : null,
      ].filter(Boolean).join(' · ')) : null,
      r.undoError ? h('p', { class: 'form-error', role: 'alert' }, t('data.undoFailed')) : null,
      h('div', { class: 'chip-row' },
        !r.undone ? h('button', { type: 'button', class: 'btn', onclick: () => call(api('/data/csv/import/undo', { method: 'POST' })) }, t('data.undoImport')) : null,
        h('button', { type: 'button', class: 'btn btn-quiet', onclick: () => call(api('/data/csv/import/reset', { method: 'POST' })) }, t('data.importAnother')),
      ),
    );
  }

  // An import of this browser may already be open (the page was left and opened again)
  api('/data/csv/import').then(draw).catch(() => start());
  return section;
}

// endregion

// region Routines: report and files

function routinesCard(s, can) {
  const picked = new Set();
  const groupName = new Map(s.groups.map((g) => [g.id, g.name]));
  const box = (r) => h('label', { class: 'check routine-check' },
    h('input', { type: 'checkbox', value: String(r.id), onchange: (e) => { if (e.target.checked) picked.add(r.id); else picked.delete(r.id); update(); } }),
    h('span', {}, r.name, r.groupId != null && groupName.has(r.groupId) ? h('span', { class: 'body-s' }, ' · ' + groupName.get(r.groupId)) : null,
      h('span', { class: 'body-s' }, ' · ' + t('overview.workoutsN', { n: r.workouts }))));
  const active = s.routineList.filter((r) => !r.archived);
  const archived = s.routineList.filter((r) => r.archived);
  const images = h('input', { type: 'checkbox', checked: true, onchange: () => update() });
  const maxes = h('input', { type: 'checkbox', onchange: () => update() });
  const report = h('a', { class: 'btn btn-primary', target: '_blank', rel: 'noopener' }, icon('insights'), t('data.openReport'));
  const file = h('a', { class: 'btn', download: '' }, icon('import_export'), t('data.downloadRoutines'));
  const hint = h('p', { class: 'body-s', role: 'status' });
  const result = h('div', { 'aria-live': 'polite' });

  function update() {
    const ids = [...picked].join(',');
    const none = picked.size === 0;
    report.href = '/api/v2/data/report?plans=' + ids;
    file.href = `/api/v2/data/routines/export?plans=${ids}&images=${images.checked ? 1 : 0}&maxes=${maxes.checked ? 1 : 0}`;
    [report, file].forEach((a) => { a.classList.toggle('disabled', none); a.toggleAttribute('aria-disabled', none); });
    hint.textContent = none ? t('data.pickRoutines') : t('data.routinesPicked', { n: picked.size });
  }
  [report, file].forEach((a) => a.addEventListener('click', (e) => { if (a.classList.contains('disabled')) e.preventDefault(); }));

  const picker = filePicker('.trainableplan,.json,application/json', async (f2) => {
    fill(result, loading());
    try {
      const names = await api('/data/routines/import', { method: 'POST', raw: await f2.text(), headers: { 'Content-Type': 'text/plain' } });
      fill(result, h('p', { class: 'restore-done', role: 'status' }, icon('check'), t('data.routinesImported', { n: names.length, names: names.join(', ') })));
    } catch (e) {
      fill(result, h('p', { class: 'form-error', role: 'alert' }, t(e.code === 'bad_file' ? 'data.notRoutines' : 'error.genericText')));
    }
  });
  update();

  return card('rt-title', t('data.routines'),
    h('p', { class: 'body-s' }, t('data.routinesIntro')),
    s.routineList.length
      ? h('div', { class: 'routine-picks' },
        h('div', { class: 'stack' }, active.map(box)),
        archived.length ? h('details', { class: 'import-details' }, h('summary', {}, t('routines.archived', { n: archived.length })), h('div', { class: 'stack' }, archived.map(box))) : null)
      : h('p', { class: 'empty-inline' }, t('routines.emptyText')),
    hint,
    h('div', { class: 'chip-row' }, report, file),
    h('div', { class: 'checks' },
      h('label', { class: 'check' }, images, t('data.withRoutineImages')),
      h('label', { class: 'check' }, maxes, t('data.withMaxes')),
    ),
    h('hr', { class: 'divider' }),
    h('h3', { class: 'title-s' }, t('data.importRoutines')),
    can.edit
      ? h('div', { class: 'stack' }, h('div', { class: 'chip-row' }, h('button', { type: 'button', class: 'btn', onclick: () => picker.click() }, t('data.chooseRoutines'))), picker, result)
      : note(t('data.needsEdit'), 'lock'),
  );
}

// endregion
