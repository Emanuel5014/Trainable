// Live screen: the workout open on the phone, full screen and always dark, for a tablet or a TV in the gym. It follows
// the phone through a stream of Server-Sent Events and counts the timers down by itself (from the phone's clock), so
// nothing is sent every second. It has no buttons that change the workout: the phone does that.

import { api } from '../api.js';
import { t } from '../i18n.js';
import { h, icon, fill } from '../ui.js';
import * as f from '../format.js';
import { titleText } from '../parts.js';
import { arc, cookie, isRitmo, svg, wavyArc } from '../shapes.js';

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

// The rest / timer ring, with the measures of the app's own (RestRing.kt, on a side of 240): in Ritmo the trail of a
// comet, thin where it starts and thick at its head, with a soft glow that breathes and a thin circle inside that lights
// up with it; in Material 3 the travelling wave. Drawn every frame, so it creeps instead of jumping once a second.
const C = 120, R = 100, TOP = -Math.PI / 2, TURN = Math.PI * 2;
const HEAD = 11, TAIL = 2.5, BREATH = 2, DISC = (84 / 124) * 240 / 2, BREATH_MS = 2800;
/** Google's wavy ring as the app draws it: 13 crests of [amp] around [mid], over a flat track along their tops. */
const WAVE = { stroke: 12, track: 102, mid: 97, amp: 5, crests: 13 };
const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

/** The arc clockwise from the top, [shown] of the whole circle, as an outline that thins the further it is from its head, down to its least [span] of the circle behind. */
function cometPath(shown, more = 0, span = 1) {
  const half = (behind) => (HEAD - (HEAD - TAIL) * (behind / span) + more) / 2;
  const point = (part, r) => { const a = TOP + part * TURN; return `${(C + r * Math.cos(a)).toFixed(2)} ${(C + r * Math.sin(a)).toFixed(2)}`; };
  const steps = Math.floor(shown * 120) + 1, outer = [], inner = [];
  for (let i = 0; i <= steps; i++) {
    const part = (shown * i) / steps, w = half(shown - part);
    outer.push(point(part, R + w));
    inner.unshift(point(part, R - w));
  }
  const cap = (w, to) => `A${w.toFixed(2)} ${w.toFixed(2)} 0 0 1 ${to}`;
  return `M${outer.join('L')}${cap(half(0), inner[0])}L${inner.join('L')}${cap(half(shown), outer[0])}Z`;
}

/** 0 to 1 and back every [BREATH_MS], as the app's breath. */
function breathAt(ts) {
  const x = Math.abs(((ts / (BREATH_MS / 2)) % 2) - 1);
  return x * x * (3 - 2 * x);
}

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
    this.onVisible = () => { if (document.visibilityState === 'visible') this.keepAwake(); };
    document.addEventListener('visibilitychange', this.onVisible);
    this.keepAwake();
  }

  stop() {
    if (this.source) this.source.close();
    this.source = null;
    clearInterval(this.tick);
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
          h('span', { class: 'live-idle-icon', 'aria-hidden': 'true' }, icon('tv')),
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
          h('span', { class: 'live-idle-icon', 'aria-hidden': 'true' }, icon('fitness_center')),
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

  /** Three soft lights in the theme's colours behind everything: lower while resting, up again when it is time to lift. */
  background() {
    return h('div', { class: 'live-bg', 'aria-hidden': 'true' }, [0, 1, 2].map((i) => h('i', { class: 'live-light b' + i })));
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
    if (!n) big = h('span', { class: 'live-load long' }, t('live.allDone'));
    else if (n.kind === 'EMOM') big = h('span', { class: 'live-load long' }, n.text || setText({ weightKg: n.weightKg, reps: n.reps, repsRange: n.repsLabel }, false));
    else if (n.text) big = h('span', { class: 'live-load' + (n.text.length > 8 ? ' long' : '') }, n.text);
    else if (n.weightKg > 0) big = h('span', { class: 'live-load' }, f.weightValue(n.weightKg), h('span', { class: 'live-unit' }, ' ' + f.weightUnit()), ` × ${n.repsLabel || n.reps}`);
    else big = h('span', { class: 'live-load' }, String(n.repsLabel || n.reps), h('span', { class: 'live-unit' }, ' ' + t('live.reps')));
    const last = lastTimeText(s.lastTime, cardio);
    let working = 0;
    const currentSet = n && ex && n.exerciseIndex === index ? n.setNumber - 1 : -1;
    return h('section', { class: 'live-exercise ' + this.entering, 'aria-labelledby': 'live-ex-name' },
      h('span', { class: 'live-eyebrow' }, head),
      h('h1', { id: 'live-ex-name', class: 'live-name', tabindex: '-1' }, n ? n.exerciseName : ex ? ex.name : titleText(s.title)),
      big,
      n && n.kind === 'EMOM' && n.emomRound ? h('span', { class: 'live-sub' }, t('live.emomRound', { r: n.emomRound, n: n.emomRounds || n.emomRound })) : null,
      last ? h('span', { class: 'live-sub' }, t('live.lastTime', { text: last })) : null,
      s.sets.length ? h('ol', { class: 'live-sets', 'aria-label': t('live.sets') }, s.sets.map((set, k) => {
        const badge = set.warmup ? t('exercise.warmupShort') : String(++working);
        const now = k === currentSet && !set.done;
        return h('li', { class: 'live-set' + (set.done ? ' done' : now ? ' now' : '') + (set.warmup ? ' warmup' : '') + (this.popped.has(k) ? ' pop' : ''), style: `--k:${k}` },
          h('span', { class: 'live-badge', 'aria-hidden': 'true' }, badge),
          h('span', { class: 'num' }, setText(set, cardio)),
          set.done && set.rpe != null ? h('span', { class: 'live-set-extra' }, 'RPE ' + f.num(set.rpe, 1)) : null,
          now ? h('span', { class: 'visually-hidden' }, t('live.now')) : null,
          h('span', { class: 'live-tick', 'aria-hidden': 'true' }, set.done ? icon('check') : null),
        );
      })) : null,
    );
  }

  thenCard(s) {
    return h('section', { class: 'live-then', 'aria-labelledby': 'live-then' },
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
    // The lights are up only when it is the lifter's turn
    this.main.querySelector('.live-screen').classList.toggle('calm', !['LIFTING', 'EMOM', 'SET_TIMER', 'CARDIO'].includes(phase));
    let key, content, cls = '';
    if (phase === 'REST' || phase === 'WARMUP') {
      const end = phase === 'REST' ? s.restEndsAt : s.warmupEndsAt;
      const leftMs = Math.max(0, end - now);
      const left = Math.ceil(leftMs / 1000);
      const total = Math.max(left, (phase === 'REST' ? s.restTotalSeconds : s.warmupTotalSeconds) || left);
      // The rest fills up as it runs (full = time to lift), as the app's card does
      this.ringFrac = total ? () => Math.min(1, Math.max(0, 1 - (end - this.now()) / (total * 1000))) : () => 1;
      this.ringTexts(phase, t(phase === 'REST' ? 'live.rest' : 'live.warmup'), f.clock(left), t('live.of', { total: f.clock(total) }));
      return;
    }
    if (phase === 'SET_TIMER' || phase === 'CARDIO') {
      const run = s.timerSeconds + (s.timerStartedAt ? Math.max(0, Math.floor((now - s.timerStartedAt) / 1000)) : 0);
      const target = s.timerTarget;
      this.ringFrac = () => {
        const ms = s.timerSeconds * 1000 + (s.timerStartedAt ? Math.max(0, this.now() - s.timerStartedAt) : 0);
        // Without a time to reach the ring goes round once a minute
        if (!target) return (ms % 60000) / 60000;
        return Math.min(1, ms / (target * 1000));
      };
      this.ringTexts(phase, t(phase === 'CARDIO' ? 'live.cardio' : 'live.setTimer'), f.clock(run),
        s.timerStartedAt ? (target ? t('live.of', { total: f.clock(target) }) : '') : t('live.paused'), !s.timerStartedAt);
      return;
    }
    this.ringEl = null;
    if (phase === 'ALL_DONE') {
      key = phase;
      cls = ' done';
      content = [
        h('span', { class: 'live-done-shape', 'aria-hidden': 'true' }, icon('check')),
        h('span', { class: 'live-eyebrow' }, t('live.allDone')),
        h('span', { class: 'live-phase-big' }, t('live.allDoneText')),
      ];
    } else {
      // Lifting: the ring full of the theme's colour, with how long ago the rest ran out
      const since = s.restEndsAt && s.restEndsAt <= now && now - s.restEndsAt < 30 * 60000 ? Math.floor((now - s.restEndsAt) / 1000) : null;
      key = phase + (since ?? '') + (s.next ? s.next.setNumber : '');
      cls = ' go';
      const setKey = phase + (s.next ? s.next.setNumber : '');
      const keepShape = this.goShape && this.goKey === setKey;
      if (!keepShape) {
        this.goShape = h('span', { class: 'live-go-shape', 'aria-hidden': 'true' }, isRitmo() ? null : cookie(200));
        this.goKey = setKey;
      }
      // Built only when it is drawn: the shape stays the same element, so it keeps turning
      content = () => h('div', { class: 'live-go' },
        this.goShape,
        h('div', { class: 'live-go-text' },
          h('span', { class: 'live-eyebrow' }, phase === 'EMOM' ? 'EMOM' : t('live.yourTurn')),
          h('span', { class: 'live-phase-big' }, s.next ? t('exercise.setN', { n: s.next.setNumber }) : '—'),
          since != null ? h('span', { class: 'live-phase-sub' }, t('live.restOverFor', { time: f.clock(since) })) : null,
        ),
      );
    }
    if (key === this.lastPhase) return;
    // The ring's numbers change every second: only its parts are replaced, so a screen reader is not flooded
    const announce = phase !== this.lastPhaseName;
    this.lastPhase = key;
    this.lastPhaseName = phase;
    this.phaseEl.className = 'live-phase' + cls;
    this.phaseEl.setAttribute('aria-live', announce ? 'polite' : 'off');
    fill(this.phaseEl, typeof content === 'function' ? content() : content);
  }

  /**
   * The ring for a rest, a warm-up or a timer: built once per phase, then only its texts change (a screen reader
   * hears the phase once, not every second) while the ring is drawn frame by frame.
   */
  ringTexts(phase, label, value, sub, paused = false) {
    if (!this.ringEl || this.ringEl.phase !== phase) {
      // In Ritmo a rest and the cardio have the comet, a warm-up and a timed set a plain line
      const kind = !isRitmo() ? 'wave' : phase === 'REST' || phase === 'CARDIO' ? 'comet' : 'line';
      const line = (w, cls, attrs = {}) => svg('path', { fill: 'none', class: cls, 'stroke-width': w, 'stroke-linecap': 'round', 'stroke-linejoin': 'round', ...attrs });
      const circle = (radius, attrs) => svg('circle', { cx: C, cy: C, r: radius, ...attrs });
      const parts = {};
      let ring;
      if (kind === 'comet') {
        // The thin circle is brightest by the head: a conic gradient (which SVG lacks) cut to a ring, turned with the arc
        parts.inner = h('i', { class: 'live-ring-inner', 'aria-hidden': 'true' });
        parts.glow = line(9, 'live-ring-glow', { filter: 'url(#live-glow)' });
        parts.lap = svg('path', { class: 'live-ring-lap' });
        parts.shape = svg('path', { class: 'live-ring-comet' });
        ring = [
          svg('defs', {}, svg('filter', { id: 'live-glow', filterUnits: 'userSpaceOnUse', x: -20, y: -20, width: 280, height: 280 }, svg('feGaussianBlur', { stdDeviation: 5 }))),
          circle(R, { fill: 'none', class: 'live-ring-track', 'stroke-width': 3 }), circle(DISC, { class: 'live-ring-core' }), parts.glow, parts.shape, parts.lap,
        ];
      } else if (kind === 'line') {
        const w = (8 / 132) * 240;
        parts.radius = C - w / 2;
        parts.shape = line(w, 'live-ring-fill');
        ring = [circle(parts.radius, { fill: 'none', class: 'live-ring-flat', 'stroke-width': w }), parts.shape];
      } else {
        parts.track = line(WAVE.stroke, 'live-ring-flat');
        parts.shape = line(WAVE.stroke, 'live-ring-fill');
        ring = [parts.track, parts.shape];
      }
      ring = svg('svg', { viewBox: '0 0 240 240', class: 'live-ring-svg', 'aria-hidden': 'true' }, ...ring);
      const labelEl = h('span', { class: 'live-eyebrow' });
      const valueEl = h('span', { class: 'live-ring-value num' });
      const subEl = h('span', { class: 'live-ring-total' });
      const box = h('div', { class: 'live-ring ' + kind }, ring, parts.inner, h('div', { class: 'live-ring-text' }, valueEl, subEl));
      this.ringEl = { ...parts, phase, kind, labelEl, valueEl, subEl, box, text: null, paused, lapFrom: null };
      this.lastPhase = null;
      this.lastPhaseName = phase;
      this.phaseEl.className = 'live-phase ring';
      this.phaseEl.setAttribute('aria-live', 'polite');
      fill(this.phaseEl, [labelEl, box]);
      this.loop();
    } else {
      this.phaseEl.setAttribute('aria-live', 'off');
    }
    const r = this.ringEl;
    r.labelEl.textContent = label;
    if (r.text !== value) {
      // What counts is big: in the comet the minutes, and the seconds in the last one. The digits that change roll in
      const minutes = value.lastIndexOf(':') > 0 && !/^0?0:/.test(value);
      const split = r.kind === 'comet' ? value.lastIndexOf(':') : -1;
      const old = (r.text || '').padStart(value.length);
      fill(r.valueEl, [...value].map((c, i) => h('span', {
        class: (split < 0 || (minutes ? i < split : i > split) ? '' : 'small ') + (r.text != null && c !== ':' && old[i] !== c ? 'roll' : ''),
      }, c)));
      r.valueEl.classList.toggle('long', value.length > 5);
      r.text = value;
    }
    r.subEl.textContent = sub;
    r.box.classList.toggle('paused', paused);
    // A timer that starts sends its light twice round the ring, one that stops once
    if (r.paused !== paused) r.lapFrom = reduceMotion.matches ? null : performance.now();
    r.paused = paused;
  }

  /** Draws the ring every frame while one is on screen: it follows the clock, and Material's wave travels along it. */
  loop() {
    if (this.frame) return;
    let shown = null, alive = null, before = null;
    const step = (ts) => {
      this.frame = 0;
      const r = this.ringEl;
      if (!r || !r.shape.isConnected) return;
      const still = reduceMotion.matches;
      const target = Math.max(0, Math.min(1, this.ringFrac ? this.ringFrac() : 0));
      const k = before == null ? 1 : 1 - Math.exp(-(ts - before) / 70);
      before = ts;
      shown = shown == null ? target : shown + (target - shown) * k;
      alive = alive == null || still ? (r.paused ? 0 : 1) : alive + ((r.paused ? 0 : 1) - alive) * k * 0.3;
      const visible = shown > 0.002, sweep = TURN * shown;
      if (r.kind === 'comet') {
        const breath = still ? 0 : breathAt(ts) * alive;
        r.shape.setAttribute('d', visible ? cometPath(Math.min(shown, 0.9995), BREATH * breath) : '');
        r.glow.setAttribute('d', visible ? arc(R, TOP, sweep, C) : '');
        r.glow.style.opacity = ((still ? 0.35 : 0.18 + 0.57 * breath) * (0.5 + 0.5 * alive)).toFixed(3);
        r.inner.style.setProperty('--head', `${(shown * 360).toFixed(2)}deg`);
        r.inner.style.setProperty('--back', `${((1 - Math.min(0.98, Math.max(0.02, shown))) * 360).toFixed(2)}deg`);
        r.inner.style.opacity = visible ? breath.toFixed(3) : '0';
        this.drawLap(r, shown);
      } else if (r.kind === 'line') {
        r.shape.setAttribute('d', visible ? arc(r.radius, TOP, sweep, C) : '');
      } else {
        // Flat when it is about to start or to end, as Google's
        const amp = WAVE.amp * Math.min(1, Math.max(0, Math.min(shown, 1 - shown) - 0.01) / 0.03);
        const radius = WAVE.track + (WAVE.mid - WAVE.track) * (amp / WAVE.amp), gap = visible ? (1.7 * WAVE.stroke) / WAVE.track : 0;
        this.waveAt = (this.waveAt || 0) + (still || r.paused || !this.waveTs ? 0 : ((ts - this.waveTs) / 1000) * Math.PI);
        this.waveTs = ts;
        r.shape.setAttribute('d', visible ? wavyArc(radius, TOP, sweep, C, amp, WAVE.crests, -this.waveAt, false) : '');
        r.track.setAttribute('d', arc(WAVE.track, TOP + sweep + gap, TURN - sweep - 2 * gap, C));
      }
      this.frame = requestAnimationFrame(step);
    };
    this.frame = requestAnimationFrame(step);
  }

  /** The light of a timer that starts or stops: slower and slower round the ring, until it is the head of the arc. */
  drawLap(r, shown) {
    const time = r.lapFrom == null ? 1 : (performance.now() - r.lapFrom) / (r.paused ? 900 : 1500);
    if (time >= 1) { r.lap.setAttribute('d', ''); r.lapFrom = null; return; }
    const round = 1 - (1 - time) ** 3, tail = 0.42 + (0.06 - 0.42) * round;
    r.lap.setAttribute('d', cometPath(tail, 0, tail));
    r.lap.setAttribute('transform', `rotate(${(360 * (shown - tail - (1 - round) * (r.paused ? 1 : 2))).toFixed(2)} ${C} ${C})`);
    r.lap.style.opacity = Math.min(1, time / 0.08, (1 - time) / 0.3).toFixed(3);
  }

  // endregion
}
