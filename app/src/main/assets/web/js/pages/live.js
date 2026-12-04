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

const RING = 2 * Math.PI * 122;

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
    fill(this.main, h('div', { class: 'live-screen' }, h('div', { class: 'page-loading', role: 'status', 'aria-label': t('common.loading') }, h('span', { class: 'spinner', 'aria-hidden': 'true' }))));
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
    fill(this.main, h('div', { class: 'live-screen' },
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
    this.drawStatus();
    this.update();
  }

  header(s) {
    const strip = s && s.exercises.length ? h('div', { class: 'live-strip', role: 'img', 'aria-label': t('live.progress', { n: (s.next ? s.next.exerciseIndex : s.currentIndex) + 1, total: s.exercises.length }) },
      s.exercises.map((e, i) => {
        const current = i === (s.next ? s.next.exerciseIndex : s.currentIndex);
        const done = e.total > 0 && e.done >= e.total;
        return h('span', { class: 'live-bar' + (current ? ' now' : done ? ' done' : '') + (e.supersetId ? ' ss' : '') });
      })) : h('div', { class: 'live-strip' });
    const eyebrow = s ? [s.routine && titleText(s.title) !== s.routine ? s.routine : titleText(s.title), s.week ? t('workouts.week', { n: s.week }) : null].filter(Boolean).join(' · ') : 'Trainable';
    this.statusEl = h('span', { class: 'live-status', role: 'status' });
    this.clockEl = h('span', { class: 'live-clock num', 'aria-label': t('live.elapsed') });
    return h('header', { class: 'live-head' },
      h('div', { class: 'live-head-text' }, h('span', { class: 'live-eyebrow' }, eyebrow), this.statusEl),
      strip,
      s ? this.clockEl : null,
      h('div', { class: 'live-tools' },
        document.fullscreenEnabled ? h('button', {
          type: 'button', class: 'icon-btn', 'aria-label': t('live.fullscreen'), title: t('live.fullscreen'),
          onclick: () => (document.fullscreenElement ? document.exitFullscreen() : document.documentElement.requestFullscreen()).catch(() => {}),
        }, icon('fullscreen')) : null,
        h('a', { class: 'icon-btn', href: '/', 'aria-label': t('live.exit'), title: t('live.exit') }, icon('close')),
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
    return h('section', { class: 'live-card live-exercise', 'aria-labelledby': 'live-ex-name' },
      h('span', { class: 'live-eyebrow' }, head),
      h('h1', { id: 'live-ex-name', class: 'live-name', tabindex: '-1' }, n ? n.exerciseName : ex ? ex.name : titleText(s.title)),
      big,
      n && n.kind === 'EMOM' && n.emomRound ? h('span', { class: 'live-sub' }, t('live.emomRound', { r: n.emomRound, n: n.emomRounds || n.emomRound })) : null,
      last ? h('span', { class: 'live-sub' }, t('live.lastTime', { text: last })) : null,
      s.sets.length ? h('ol', { class: 'live-sets', 'aria-label': t('live.sets') }, s.sets.map((set, k) => {
        const badge = set.warmup ? t('exercise.warmupShort') : String(++working);
        const now = k === currentSet && !set.done;
        return h('li', { class: 'live-set' + (set.done ? ' done' : now ? ' now' : '') + (set.warmup ? ' warmup' : '') },
          h('span', { class: 'live-badge', 'aria-hidden': 'true' }, badge),
          h('span', { class: 'num' }, setText(set, cardio)),
          h('span', { class: 'live-set-extra' }, now ? t('live.now') : set.done && set.rpe != null ? 'RPE ' + f.num(set.rpe, 1) : ''),
        );
      })) : null,
    );
  }

  thenCard(s) {
    return h('section', { class: 'live-card live-then', 'aria-labelledby': 'live-then' },
      h('span', { id: 'live-then', class: 'live-eyebrow muted' }, s.thenSuperset ? t('live.thenSuperset') : t('live.then')),
      s.then.length ? h('div', { class: 'live-then-list' + (s.thenSuperset ? ' ss' : '') }, s.then.map((name) => h('strong', {}, name)))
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
      const left = Math.max(0, Math.ceil((end - now) / 1000));
      const total = Math.max(left, (phase === 'REST' ? s.restTotalSeconds : s.warmupTotalSeconds) || left);
      key = phase + left;
      const offset = total ? RING * (1 - left / total) : 0;
      content = this.ring(t(phase === 'REST' ? 'live.rest' : 'live.warmup'), f.clock(left), t('live.of', { total: f.clock(total) }), offset, 'amber');
    } else if (phase === 'SET_TIMER' || phase === 'CARDIO') {
      const run = s.timerSeconds + (s.timerStartedAt ? Math.max(0, Math.floor((now - s.timerStartedAt) / 1000)) : 0);
      key = phase + run + !!s.timerStartedAt;
      const target = s.timerTarget;
      const offset = target ? RING * (1 - Math.min(1, run / target)) : RING;
      content = this.ring(t(phase === 'CARDIO' ? 'live.cardio' : 'live.setTimer'), f.clock(run),
        s.timerStartedAt ? (target ? t('live.of', { total: f.clock(target) }) : '') : t('live.paused'), offset, 'primary');
    } else if (phase === 'ALL_DONE') {
      key = phase;
      cls = ' done';
      content = [h('span', { class: 'live-eyebrow' }, t('live.allDone')), h('span', { class: 'live-phase-big' }, t('live.allDoneText'))];
    } else {
      // Lifting: amber, with how long ago the rest ran out
      const since = s.restEndsAt && s.restEndsAt <= now && now - s.restEndsAt < 30 * 60000 ? Math.floor((now - s.restEndsAt) / 1000) : null;
      key = phase + (since ?? '') + (s.next ? s.next.setNumber : '');
      cls = ' go';
      content = [
        h('span', { class: 'live-eyebrow' }, phase === 'EMOM' ? 'EMOM' : t('live.yourTurn')),
        h('span', { class: 'live-phase-big' }, s.next ? t('exercise.setN', { n: s.next.setNumber }) : '—'),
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

  ring(label, value, sub, offset, color) {
    const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
    svg.setAttribute('viewBox', '0 0 280 280');
    svg.setAttribute('class', 'live-ring-svg');
    svg.setAttribute('aria-hidden', 'true');
    svg.innerHTML = `<circle cx="140" cy="140" r="122" fill="none" class="live-ring-track" stroke-width="20"></circle>`
      + `<circle cx="140" cy="140" r="122" fill="none" class="live-ring-fill ${color}" stroke-width="20" stroke-linecap="round" stroke-dasharray="${RING.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}" transform="rotate(-90 140 140)"></circle>`;
    return h('div', { class: 'live-ring' }, svg,
      h('div', { class: 'live-ring-text' },
        h('span', { class: 'live-eyebrow muted' }, label),
        h('span', { class: 'live-ring-value num' }, value),
        sub ? h('span', { class: 'live-phase-sub muted' }, sub) : null,
      ));
  }

  // endregion
}
