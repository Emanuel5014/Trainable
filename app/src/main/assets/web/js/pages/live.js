// Live screen: the workout open on the phone, full screen and always dark, for a tablet or a TV in the gym. It follows
// the phone through a stream of Server-Sent Events and counts the timers down by itself (from the phone's clock), so
// nothing is sent every second. It has no buttons that change the workout: the phone does that.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon, fill } from '../ui.js';
import * as f from '../format.js';
import { titleText } from '../parts.js';

let live = null;

/** Stops the stream, the clock and the screen lock of the live screen (leaving it, or unpaired). */
export function stopLive() {
  if (live) live.stop();
  live = null;
}

window.addEventListener('trainable:unpaired', stopLive);

export function renderLive(main) {
  stopLive();
  live = new LiveScreen(main);
  live.start();
}

// The rest / timer ring: a wavy line (as M3 Expressive's wavy progress) over a thin flat track, drawn every frame so
// the wave keeps travelling and the arc shrinks smoothly instead of a step a second.
const R = 120, AMP = 3.2, WAVES = 24, STEPS = 360;
const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

function wavyCircle(phase, amp) {
  let d = '';
  for (let i = 0; i <= STEPS; i++) {
    const a = (i / STEPS) * Math.PI * 2 - Math.PI / 2;
    const r = R + amp * Math.sin(a * WAVES + phase);
    d += `${i ? 'L' : 'M'}${(140 + r * Math.cos(a)).toFixed(2)} ${(140 + r * Math.sin(a)).toFixed(2)}`;
  }
  return d;
}

/** Shapes the background and the "your turn" card morph through, one after the other. */
const MORPH = ['sunny', '4-leaf-clover', 'soft-burst', '9-sided-cookie', 'flower', 'pentagon', 'very-sunny', 'puffy-diamond'];

/** "52,5 kg" in the user's unit, or "" for no weight. */
const load = (kg) => (kg > 0 ? f.weight(kg) : '');

/** One set as the screen writes it: "52,5 kg × 8", "45 s · 20 kg", "20:00 · 3,2 km". */
function setText(s, cardio) {
  if (cardio) return [s.seconds ? f.clock(s.seconds) : null, s.km ? f.km(s.km) : null].filter(Boolean).join(' · ') || '—';
  const reps = s.repsRange || (s.reps ? String(s.reps) : '');
  if (s.seconds != null) return [f.clock(s.seconds), s.weightKg > 0 ? load(s.weightKg) : null, s.reps ? t('exercise.repsN', { n: s.reps }) : null].filter(Boolean).join(' · ');
  if (s.weightKg > 0) return `${load(s.weightKg)} × ${reps || 0}`;
  return t('exercise.repsN', { n: reps || 0 });
}

/** The last time in one line: "50 kg × 8, 8, 7" when the weight stays, else each set. */
function lastTimeText(sets, cardio) {
  const working = sets.filter((s) => !s.warmup);
  if (!working.length) return null;
  if (!cardio && working.every((s) => s.seconds == null && s.weightKg === working[0].weightKg)) {
    const reps = working.map((s) => s.reps).join(', ');
    return working[0].weightKg > 0 ? `${load(working[0].weightKg)} × ${reps}` : `${reps} ${t('live.reps')}`;
  }
  return working.map((s) => setText(s, cardio)).join(', ');
}

class LiveScreen {
  constructor(main) {
    this.main = main;
    this.state = null;
    this.offset = 0;
    this.connected = false;
    this.awake = 'off';
  }

  now() { return Date.now() + this.offset; }

  start() {
    fill(this.main, h('div', { class: 'live-screen' }, h('div', { class: 'page-loading', role: 'status', 'aria-label': t('common.loading') }, h('m3e-loading-indicator', { variant: 'contained', 'aria-hidden': 'true' }))));
    this.source = new EventSource('/api/v2/live/stream');
    this.source.onmessage = (e) => {
      let s;
      try { s = JSON.parse(e.data); } catch { return; }
      this.offset = s.serverNow - Date.now();
      this.connected = true;
      this.state = s;
      this.draw();
    };
    this.source.onopen = () => { this.connected = true; this.drawStatus(); };
    this.source.onerror = () => {
      this.connected = false;
      this.drawStatus();
      // Closed for good (a refusal, not a dropped connection): ask once, so a revoked browser goes back to pairing
      if (this.source && this.source.readyState === EventSource.CLOSED) api('/live').catch(() => {});
    };
    this.tick = setInterval(() => this.update(), 250);
    // The background shapes and the "your turn" shape change form every few seconds (M3E shapes morph by themselves)
    this.morphStep = 0;
    this.morphTimer = setInterval(() => {
      if (reduceMotion.matches) return;
      this.morphStep++;
      this.main.querySelectorAll('m3e-shape[data-morph]').forEach((el, i) => el.setAttribute('name', MORPH[(this.morphStep + i * 3) % MORPH.length]));
    }, 4000);
    this.onVisible = () => { if (document.visibilityState === 'visible') this.keepAwake(); };
    document.addEventListener('visibilitychange', this.onVisible);
    this.keepAwake();
  }

  stop() {
    if (this.source) this.source.close();
    this.source = null;
    clearInterval(this.tick);
    clearInterval(this.morphTimer);
    cancelAnimationFrame(this.frame);
    this.frame = 0;
    document.removeEventListener('visibilitychange', this.onVisible);
    if (this.lock) this.lock.release().catch(() => {});
    this.lock = null;
    if (this.video) { this.video.pause(); this.video.remove(); }
    this.video = null;
  }

  // region Screen always on

  /** The Wake Lock API where the browser allows it (HTTPS or localhost); else a muted video in a loop, which keeps most screens on. */
  async keepAwake() {
    if ('wakeLock' in navigator && window.isSecureContext) {
      try {
        this.lock = await navigator.wakeLock.request('screen');
        this.lock.addEventListener('release', () => { this.lock = null; });
        this.awake = 'lock';
        this.drawStatus();
        return;
      } catch { /* refused: try the video */ }
    }
    if (!this.video) {
      this.video = h('video', { class: 'live-awake', src: '/media/awake.mp4', muted: true, loop: true, playsinline: true, 'aria-hidden': 'true', tabindex: '-1' });
      this.video.muted = true;
      document.body.append(this.video);
    }
    try {
      await this.video.play();
      this.awake = 'video';
    } catch {
      // Autoplay refused: the first tap on the page starts it
      this.awake = 'off';
      document.addEventListener('pointerdown', () => this.keepAwake(), { once: true });
    }
    this.drawStatus();
  }

  // endregion

  // region Drawing

  /** The phase at this moment: a rest or warm-up that ran out on the browser's clock is over even before the phone says so. */
  phase() {
    const s = this.state, now = this.now();
    if (s.restEndsAt && s.restEndsAt > now) return 'REST';
    if (s.warmupEndsAt && s.warmupEndsAt > now) return 'WARMUP';
    if (s.phase === 'REST' || s.phase === 'WARMUP') {
      return s.exercises.length && s.exercises.every((e) => e.done >= e.total) ? 'ALL_DONE' : 'LIFTING';
    }
    return s.phase;
  }

  draw() {
    const s = this.state;
    this.phaseEl = null;
    this.clockEl = null;
    if (!s || !s.active) {
      document.title = `${t('nav.live')} · Trainable`;
      fill(this.main, h('div', { class: 'live-screen live-empty' },
        this.background(),
        this.header(null),
        h('section', { class: 'live-idle' },
          h('m3e-shape', { class: 'live-idle-icon', name: 'sunny', dataset: { morph: '' }, 'aria-hidden': 'true' }, icon('tv')),
          h('h1', { class: 'live-idle-title', tabindex: '-1' }, t('live.idleTitle')),
          h('p', {}, t('live.idleText')),
        ),
      ));
      this.drawStatus();
      return;
    }
    document.title = `${titleText(s.title)} · ${t('nav.live')} · Trainable`;
    if (s.waiting) {
      fill(this.main, h('div', { class: 'live-screen live-empty' },
        this.background(),
        this.header(s),
        h('section', { class: 'live-idle' },
          h('m3e-shape', { class: 'live-idle-icon', name: '4-leaf-clover', dataset: { morph: '' }, 'aria-hidden': 'true' }, icon('fitness_center')),
          h('h1', { class: 'live-idle-title', tabindex: '-1' }, titleText(s.title)),
          h('p', {}, t('live.waitingText')),
        ),
      ));
      this.drawStatus();
      this.update();
      return;
    }
    const index = s.next ? s.next.exerciseIndex : s.currentIndex;
    const ex = s.exercises[index];
    // Only a new exercise or a new set comes in with a move: the phone may send the same state again
    const exKey = `${index}|${s.next ? s.next.setNumber : 'end'}`;
    this.entering = this.lastExKey !== undefined && exKey !== this.lastExKey ? (this.lastExIndex !== index ? 'enter-ex' : 'enter-set') : '';
    this.lastExKey = exKey;
    this.lastExIndex = index;
    const doneNow = s.sets.map((x) => x.done);
    this.popped = new Set(this.prevSetsIndex === index && this.prevDone ? doneNow.map((d, k) => (d && !this.prevDone[k] ? k : -1)).filter((k) => k >= 0) : []);
    this.prevDone = doneNow;
    this.prevSetsIndex = index;
    fill(this.main, h('div', { class: 'live-screen' },
      this.background(),
      this.header(s),
      h('div', { class: 'live-grid' },
        this.exerciseCard(s, ex, index),
        h('div', { class: 'live-side' },
          this.phaseEl = h('section', { class: 'live-phase', 'aria-live': 'polite' }),
          this.thenCard(s),
        ),
      ),
    ));
    this.lastPhase = null;
    this.ringEl = null;
    this.drawStatus();
    this.update();
  }

  /** Big soft shapes drifting behind the cards, in the theme's colours: the screen looks alive from across the gym. */
  background() {
    return h('div', { class: 'live-bg', 'aria-hidden': 'true' },
      ['sunny', '4-leaf-clover', 'soft-burst'].map((name, i) => h('m3e-shape', { class: 'live-blob b' + i, name, dataset: { morph: '' } })));
  }

  header(s) {
    // The whole workout as one segment per exercise, as long as its sets: done ones filled, the one on screen thicker
    // and filling up set by set, the ones to come in the track colour.
    let strip = h('div', { class: 'live-progress' });
    if (s && s.exercises.length) {
      const total = s.exercises.reduce((n, e) => n + Math.max(0, e.total), 0) || 1;
      const doneSets = s.exercises.reduce((n, e) => n + Math.min(e.done, e.total), 0);
      const allDone = s.exercises.every((x) => x.total > 0 && x.done >= x.total);
      const currentIndex = allDone ? -1 : (s.next ? s.next.exerciseIndex : s.currentIndex);
      // The screen is redrawn on every change: the current segment grows from where it was, not from empty
      const prev = this.prevSeg;
      const segs = s.exercises.map((e, i) => {
        const done = e.total > 0 && e.done >= e.total;
        const state = i === currentIndex ? 'now' : done ? 'done' : 'todo';
        if (state !== 'now') return h('span', { class: 'live-seg ' + state, style: `flex-grow:${Math.max(1, e.total)}`, title: e.name });
        const frac = e.total > 0 ? Math.min(1, e.done / e.total) : 0;
        const from = prev && prev.index === i && prev.frac < frac ? prev.frac : frac;
        this.prevSeg = { index: i, frac };
        const enter = !prev || prev.index !== i ? ' enter' : '';
        return h('span', { class: 'live-seg now' + enter, style: `flex-grow:${Math.max(1, e.total)}`, title: e.name },
          h('span', { class: 'live-seg-fill', style: `--f:${frac};--f0:${from}` }));
      });
      if (currentIndex < 0) this.prevSeg = null;
      strip = h('div', { class: 'live-progress', role: 'img', 'aria-label': t('live.progress', { n: currentIndex + 1, total: s.exercises.length }) + ' · ' + t('live.setsDone', { n: doneSets, total }) },
        h('div', { class: 'live-segs' }, segs),
        h('span', { class: 'live-progress-text num', 'aria-hidden': 'true' }, t('live.setsDone', { n: doneSets, total })),
      );
    }
    const eyebrow = s ? [s.routine && titleText(s.title) !== s.routine ? s.routine : titleText(s.title), s.week ? t('workouts.week', { n: s.week }) : null].filter(Boolean).join(' · ') : 'Trainable';
    this.statusEl = h('span', { class: 'live-status', role: 'status' });
    this.clockEl = h('span', { class: 'live-clock num', 'aria-label': t('live.elapsed') });
    return h('header', { class: 'live-head' },
      h('div', { class: 'live-head-text' }, h('span', { class: 'live-eyebrow' }, eyebrow), this.statusEl),
      strip,
      s ? this.clockEl : null,
      h('div', { class: 'live-tools' },
        document.fullscreenEnabled ? h('m3e-icon-button', {
          'aria-label': t('live.fullscreen'), title: t('live.fullscreen'),
          onclick: () => (document.fullscreenElement ? document.exitFullscreen() : document.documentElement.requestFullscreen()).catch(() => {}),
        }, icon('fullscreen')) : null,
        h('m3e-icon-button', { href: '/', 'aria-label': t('live.exit'), title: t('live.exit') }, icon('close')),
      ),
    );
  }

  drawStatus() {
    if (!this.statusEl) return;
    const parts = [];
    parts.push(h('span', { class: 'live-dot' + (this.connected ? '' : ' off'), 'aria-hidden': 'true' }), this.connected ? t('live.connected') : t('live.reconnecting'));
    if (this.awake === 'off') parts.push(h('span', { class: 'live-warn' }, ' · ', t('live.mayDim')));
    fill(this.statusEl, parts);
  }

  exerciseCard(s, ex, index) {
    const n = s.next;
    const cardio = ex ? ex.isCardio : n && n.kind === 'CARDIO';
    const head = n ? t('live.position', { i: n.exerciseIndex + 1, n: s.exercises.length, s: n.setNumber, m: n.setsInExercise })
      : ex ? t('live.exerciseOf', { i: index + 1, n: s.exercises.length }) : '';
    let big;
    if (!n) big = h('span', { class: 'live-load' }, t('live.allDone'));
    else if (n.kind === 'EMOM') big = h('span', { class: 'live-load' }, n.text || setText({ weightKg: n.weightKg, reps: n.reps, repsRange: n.repsLabel }, false));
    else if (n.text) big = h('span', { class: 'live-load' }, n.text);
    else if (n.weightKg > 0) big = h('span', { class: 'live-load' }, f.weightValue(n.weightKg), h('span', { class: 'live-unit' }, ' ' + f.weightUnit()), ` × ${n.repsLabel || n.reps}`);
    else big = h('span', { class: 'live-load' }, String(n.repsLabel || n.reps), h('span', { class: 'live-unit' }, ' ' + t('live.reps')));
    const last = lastTimeText(s.lastTime, cardio);
    let working = 0;
    const currentSet = n && ex && n.exerciseIndex === index ? n.setNumber - 1 : -1;
    return h('section', { class: 'live-card live-exercise ' + this.entering, 'aria-labelledby': 'live-ex-name' },
      h('m3e-shape', { class: 'live-ex-shape', name: cardio ? 'puffy' : 'very-sunny', 'aria-hidden': 'true' }),
      h('span', { class: 'live-eyebrow' }, head),
      h('h1', { id: 'live-ex-name', class: 'live-name', tabindex: '-1' }, n ? n.exerciseName : ex ? ex.name : titleText(s.title)),
      big,
      n && n.kind === 'EMOM' && n.emomRound ? h('span', { class: 'live-sub' }, t('live.emomRound', { r: n.emomRound, n: n.emomRounds || n.emomRound })) : null,
      last ? h('span', { class: 'live-sub' }, t('live.lastTime', { text: last })) : null,
      s.sets.length ? h('ol', { class: 'live-sets', 'aria-label': t('live.sets') }, s.sets.map((set, k) => {
        const badge = set.warmup ? t('exercise.warmupShort') : String(++working);
        const now = k === currentSet && !set.done;
        return h('li', { class: 'live-set' + (set.done ? ' done' : now ? ' now' : '') + (set.warmup ? ' warmup' : '') + (this.popped.has(k) ? ' pop' : ''), style: `--k:${k}` },
          h('m3e-shape', { class: 'live-badge', name: set.done ? (set.warmup ? '4-sided-cookie' : 'sunny') : now ? 'circle' : 'square', 'aria-hidden': 'true' }, h('span', {}, badge)),
          h('span', { class: 'num' }, setText(set, cardio)),
          h('span', { class: 'live-set-extra' }, now ? t('live.now') : set.done && set.rpe != null ? 'RPE ' + f.num(set.rpe, 1) : ''),
        );
      })) : null,
    );
  }

  thenCard(s) {
    return h('section', { class: 'live-card live-then', 'aria-labelledby': 'live-then' },
      h('span', { id: 'live-then', class: 'live-eyebrow muted' }, s.thenSuperset ? t('live.thenSuperset') : t('live.then')),
      s.then.length ? h('div', { class: 'live-then-list' + (s.thenSuperset ? ' ss' : '') }, s.then.map((name, i) => h('strong', { style: `--i:${i}` }, name)))
        : h('strong', {}, t('live.lastExercise')),
    );
  }

  /** What changes with the clock: elapsed time, the ring, the phase card. Redrawn only when its text changes. */
  update() {
    const s = this.state;
    if (!s || !s.active || !this.main.isConnected) return;
    const now = this.now();
    if (this.clockEl) this.clockEl.textContent = f.clock(Math.max(0, (now - s.startedAt) / 1000));
    if (!this.phaseEl) return;
    const phase = this.phase();
    let key, content, cls = '';
    if (phase === 'REST' || phase === 'WARMUP') {
      const end = phase === 'REST' ? s.restEndsAt : s.warmupEndsAt;
      const leftMs = Math.max(0, end - now);
      const left = Math.ceil(leftMs / 1000);
      const total = Math.max(left, (phase === 'REST' ? s.restTotalSeconds : s.warmupTotalSeconds) || left);
      // The rest fills up as it runs (full = time to lift), as the app's card does
      this.ringFrac = total ? () => Math.min(1, Math.max(0, 1 - (end - this.now()) / (total * 1000))) : () => 1;
      this.ringTexts(phase, t(phase === 'REST' ? 'live.rest' : 'live.warmup'), f.clock(left), t('live.of', { total: f.clock(total) }), 'amber', left <= 5 && left > 0);
      return;
    }
    if (phase === 'SET_TIMER' || phase === 'CARDIO') {
      const run = s.timerSeconds + (s.timerStartedAt ? Math.max(0, Math.floor((now - s.timerStartedAt) / 1000)) : 0);
      const target = s.timerTarget;
      this.ringFrac = () => {
        if (!target) return 1;
        const ms = s.timerSeconds * 1000 + (s.timerStartedAt ? Math.max(0, this.now() - s.timerStartedAt) : 0);
        return Math.min(1, ms / (target * 1000));
      };
      this.ringTexts(phase, t(phase === 'CARDIO' ? 'live.cardio' : 'live.setTimer'), f.clock(run),
        s.timerStartedAt ? (target ? t('live.of', { total: f.clock(target) }) : '') : t('live.paused'), 'primary', false, !s.timerStartedAt);
      return;
    }
    this.ringEl = null;
    if (phase === 'ALL_DONE') {
      key = phase;
      cls = ' done';
      content = [
        h('div', { class: 'live-burst', 'aria-hidden': 'true' }, ['sunny', 'soft-burst', '4-leaf-clover', 'flower', '9-sided-cookie', 'very-sunny'].map((name, i) => h('m3e-shape', { name, style: `--a:${i * 60}deg` }))),
        h('m3e-shape', { class: 'live-done-shape', name: 'soft-burst', dataset: { morph: '' }, 'aria-hidden': 'true' }, icon('check')),
        h('span', { class: 'live-eyebrow' }, t('live.allDone')),
        h('span', { class: 'live-phase-big' }, t('live.allDoneText')),
      ];
    } else {
      // Lifting: amber, with how long ago the rest ran out
      const since = s.restEndsAt && s.restEndsAt <= now && now - s.restEndsAt < 30 * 60000 ? Math.floor((now - s.restEndsAt) / 1000) : null;
      key = phase + (since ?? '') + (s.next ? s.next.setNumber : '');
      cls = ' go';
      const setKey = phase + (s.next ? s.next.setNumber : '');
      const keepShape = this.goShape && this.goKey === setKey;
      if (!keepShape) {
        this.goShape = h('m3e-shape', { class: 'live-go-shape', name: 'very-sunny', dataset: { morph: '' }, 'aria-hidden': 'true' });
        this.goKey = setKey;
      }
      content = [
        this.goShape,
        h('span', { class: 'live-eyebrow' }, phase === 'EMOM' ? 'EMOM' : t('live.yourTurn')),
        h('span', { class: 'live-phase-big' + (keepShape ? '' : ' enter') }, s.next ? t('exercise.setN', { n: s.next.setNumber }) : '—'),
        since != null ? h('span', { class: 'live-phase-sub' }, t('live.restOverFor', { time: f.clock(since) })) : null,
      ];
    }
    if (key === this.lastPhase) return;
    // The ring's numbers change every second: only its parts are replaced, so a screen reader is not flooded
    const announce = phase !== this.lastPhaseName;
    this.lastPhase = key;
    this.lastPhaseName = phase;
    this.phaseEl.className = 'live-phase' + cls;
    this.phaseEl.setAttribute('aria-live', announce ? 'polite' : 'off');
    fill(this.phaseEl, content);
  }

  /**
   * The ring for a rest, a warm-up or a timer: built once per phase, then only its texts change (a screen reader
   * hears the phase once, not every second) while the wave is drawn frame by frame.
   */
  ringTexts(phase, label, value, sub, color, ending = false, paused = false) {
    if (!this.ringEl || this.ringEl.phase !== phase) {
      const NS = 'http://www.w3.org/2000/svg';
      const svg = document.createElementNS(NS, 'svg');
      svg.setAttribute('viewBox', '0 0 280 280');
      svg.setAttribute('class', 'live-ring-svg');
      svg.setAttribute('aria-hidden', 'true');
      const track = document.createElementNS(NS, 'circle');
      Object.entries({ cx: 140, cy: 140, r: R, fill: 'none', class: 'live-ring-track', 'stroke-width': 6 }).forEach(([k, v]) => track.setAttribute(k, v));
      const wave = document.createElementNS(NS, 'path');
      Object.entries({ fill: 'none', class: 'live-ring-fill ' + color, 'stroke-width': 11, 'stroke-linecap': 'round', pathLength: 1 }).forEach(([k, v]) => wave.setAttribute(k, v));
      svg.append(track, wave);
      const labelEl = h('span', { class: 'live-eyebrow muted' });
      const valueEl = h('span', { class: 'live-ring-value num' });
      const subEl = h('span', { class: 'live-phase-sub muted' });
      const box = h('div', { class: 'live-ring' }, svg, h('div', { class: 'live-ring-text' }, labelEl, valueEl, subEl));
      this.ringEl = { phase, wave, labelEl, valueEl, subEl, box, shown: null };
      this.lastPhase = null;
      this.lastPhaseName = phase;
      this.phaseEl.className = 'live-phase ring';
      this.phaseEl.setAttribute('aria-live', 'polite');
      fill(this.phaseEl, box);
      this.loop();
    } else {
      this.phaseEl.setAttribute('aria-live', 'off');
    }
    const r = this.ringEl;
    r.labelEl.textContent = label;
    if (r.valueEl.textContent !== value) {
      r.valueEl.textContent = value;
      // In the last seconds of a rest every second lands with a beat
      if (ending) { r.valueEl.classList.remove('beat'); void r.valueEl.offsetWidth; r.valueEl.classList.add('beat'); }
    }
    r.subEl.textContent = sub;
    r.box.classList.toggle('ending', ending);
    r.box.classList.toggle('paused', paused);
  }

  /** Draws the wavy ring every frame while one is on screen: the wave travels, the arc follows the clock. */
  loop() {
    if (this.frame) return;
    let shown = null;
    const step = (ts) => {
      this.frame = 0;
      const r = this.ringEl;
      if (!r || !r.wave.isConnected) return;
      const target = this.ringFrac ? this.ringFrac() : 0;
      shown = shown == null ? target : shown + (target - shown) * 0.25;
      const still = reduceMotion.matches || r.box.classList.contains('paused');
      const phase = still ? 0 : (ts / 1000) * 2.2;
      // The wave calms down as the arc runs out, as the M3 wavy indicator does near its ends
      const amp = still ? AMP * 0.6 : AMP * Math.min(1, shown * 6 + 0.2);
      r.wave.setAttribute('d', wavyCircle(phase, amp));
      r.wave.setAttribute('stroke-dasharray', `${Math.max(0, shown).toFixed(4)} 1`);
      r.wave.style.opacity = shown <= 0.001 ? '0' : '1';
      this.frame = requestAnimationFrame(step);
    };
    this.frame = requestAnimationFrame(step);
  }

  // endregion
}
