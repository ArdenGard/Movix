/**
 * Movix — Interactive intersection simulation (hero section)
 *
 * An ILLUSTRATIVE visualisation, not the production AI. Two identical
 * intersections receive exactly the same random vehicle arrivals:
 *   - "fixed":    traditional fixed-time signal plan
 *   - "adaptive": demand-responsive controller that reacts to queues
 * Only one is drawn at a time, but both run so their average waits can be
 * compared live. The real Movix agent is trained with PPO inside SUMO.
 *
 * Structure:
 *   CONFIG / GEOMETRY   — tunable constants and road layout
 *   Intersection        — pure traffic model (no DOM), easy to test
 *   TrafficSimulation   — canvas rendering, controls and metrics UI
 */
(function (Movix) {
  'use strict';

  /* ------------------------------------------------------------------ */
  /* Configuration                                                       */
  /* ------------------------------------------------------------------ */

  const CONFIG = {
    width: 480,
    height: 360,
    roadHalf: 40,
    laneOffset: 20,

    carLength: 16,
    carWidth: 9,
    gap: 6,
    maxSpeed: 70, // world units / s
    accel: 45,
    decel: 110,
    stoppedSpeed: 3,

    yellow: 2.5, // s
    allRed: 1.5,
    fixedGreen: 12,
    minGreen: 5,
    maxGreen: 24,
    gapOutRange: 70, // detection distance for "cars still arriving"
    detectionRange: 150,
    switchMargin: 4,

    demandPeriod: 80, // the heavy direction alternates every half period
    heavyRate: 0.5, // vehicles / s per approach
    lightRate: 0.1,
    maxBacklog: 40,

    step: 1 / 60,
    simSpeed: 1.6,
    prewarm: 120, // simulated seconds run before the first frame
    metricsInterval: 300, // ms
    minSamples: 5,
  };

  const CX = CONFIG.width / 2;
  const CY = CONFIG.height / 2;
  const APPROACHES = ['N', 'S', 'W', 'E'];
  const AXIS_OF = { N: 'NS', S: 'NS', W: 'EW', E: 'EW' };
  const OTHER_AXIS = { NS: 'EW', EW: 'NS' };

  /**
   * Per-approach geometry. `s` is the distance travelled by the car front
   * from its spawn point. Right-hand traffic.
   */
  const GEOMETRY = (() => {
    const { roadHalf, laneOffset, carLength, width, height } = CONFIG;
    const margin = 20;
    const make = (start, dir, stopS) => ({
      start,
      dir,
      stopS,
      exitS: stopS + roadHalf * 2 + carLength * 2 + Math.max(width, height),
      right: { x: -dir.y, y: dir.x },
    });

    return {
      N: make({ x: CX - laneOffset, y: -margin }, { x: 0, y: 1 }, CY - roadHalf - 4 + margin),
      S: make({ x: CX + laneOffset, y: height + margin }, { x: 0, y: -1 }, CY - roadHalf - 4 + margin),
      W: make({ x: -margin, y: CY + laneOffset }, { x: 1, y: 0 }, CX - roadHalf - 4 + margin),
      E: make({ x: width + margin, y: CY - laneOffset }, { x: -1, y: 0 }, CX - roadHalf - 4 + margin),
    };
  })();

  /** Small deterministic PRNG (mulberry32). */
  function createRandom(seed) {
    let a = seed >>> 0;
    return function random() {
      a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  /** Arrival rate for an approach at simulation time `time`. */
  function arrivalRate(approach, time) {
    const heavyAxis = time % CONFIG.demandPeriod < CONFIG.demandPeriod / 2 ? 'EW' : 'NS';
    return AXIS_OF[approach] === heavyAxis ? CONFIG.heavyRate : CONFIG.lightRate;
  }

  /* ------------------------------------------------------------------ */
  /* Model                                                               */
  /* ------------------------------------------------------------------ */

  class Intersection {
    constructor(mode) {
      this.mode = mode; // 'fixed' | 'adaptive'
      this.reset();
    }

    reset() {
      this.lanes = { N: [], S: [], W: [], E: [] }; // cars ordered front-most first
      this.backlog = { N: [], S: [], W: [], E: [] }; // queued off-screen (wait times)
      this.signal = { axis: 'NS', stage: 'green', time: 0 };
      this.stats = { served: 0, totalWait: 0 };
    }

    addArrival(approach) {
      const queue = this.backlog[approach];
      if (queue.length < CONFIG.maxBacklog) queue.push(0);
    }

    lightFor(axis) {
      const { axis: active, stage } = this.signal;
      if (axis !== active || stage === 'allRed') return 'red';
      return stage; // 'green' | 'yellow'
    }

    /** Vehicles that have not crossed the stop line within `range`. */
    demand(axis, range) {
      let count = 0;
      APPROACHES.forEach((approach) => {
        if (AXIS_OF[approach] !== axis) return;
        const { stopS } = GEOMETRY[approach];
        this.lanes[approach].forEach((car) => {
          if (!car.passed && stopS - car.s <= range) count += 1;
        });
        if (range >= CONFIG.detectionRange) count += this.backlog[approach].length;
      });
      return count;
    }

    shouldSwitch() {
      const elapsed = this.signal.time;
      if (this.mode === 'fixed') return elapsed >= CONFIG.fixedGreen;

      const current = this.signal.axis;
      const waitingOther = this.demand(OTHER_AXIS[current], CONFIG.detectionRange);

      if (elapsed < CONFIG.minGreen || waitingOther === 0) return false;
      if (elapsed >= CONFIG.maxGreen) return true;
      if (this.demand(current, CONFIG.gapOutRange) === 0) return true;

      return waitingOther >= this.demand(current, CONFIG.detectionRange) + CONFIG.switchMargin;
    }

    updateSignal(dt) {
      const signal = this.signal;
      signal.time += dt;

      if (signal.stage === 'green' && this.shouldSwitch()) {
        signal.stage = 'yellow';
        signal.time = 0;
      } else if (signal.stage === 'yellow' && signal.time >= CONFIG.yellow) {
        signal.stage = 'allRed';
        signal.time = 0;
      } else if (signal.stage === 'allRed' && signal.time >= CONFIG.allRed) {
        signal.axis = OTHER_AXIS[signal.axis];
        signal.stage = 'green';
        signal.time = 0;
      }
    }

    spawn(approach) {
      const queue = this.backlog[approach];
      if (!queue.length) return;

      const lane = this.lanes[approach];
      const last = lane[lane.length - 1];
      const room = last ? last.s - CONFIG.carLength - CONFIG.gap : Infinity;
      if (room < 0) return;

      lane.push({
        s: 0,
        v: Math.min(CONFIG.maxSpeed, Math.sqrt(2 * CONFIG.decel * Math.max(room, 0))),
        wait: queue.shift(),
        passed: false,
        goOnYellow: null,
      });
    }

    updateLane(approach, dt) {
      const { stopS, exitS } = GEOMETRY[approach];
      const light = this.lightFor(AXIS_OF[approach]);
      const lane = this.lanes[approach];

      lane.forEach((car, index) => {
        const leader = lane[index - 1];
        let limit = leader ? leader.s - CONFIG.carLength - CONFIG.gap : Infinity;

        if (!car.passed) {
          // Decide once per yellow whether stopping is still possible.
          if (light === 'green') car.goOnYellow = null;
          if (light === 'yellow' && car.goOnYellow === null) {
            const brakingDistance = (car.v * car.v) / (2 * CONFIG.decel);
            car.goOnYellow = stopS - car.s <= brakingDistance + 2;
          }
          if (light !== 'green' && !car.goOnYellow) limit = Math.min(limit, stopS);
        }

        const room = Math.max(0, limit - car.s);
        car.v = Math.min(car.v + CONFIG.accel * dt, CONFIG.maxSpeed, Math.sqrt(2 * CONFIG.decel * room));
        car.s = Math.min(car.s + car.v * dt, Math.max(car.s, limit));

        if (!car.passed) {
          if (car.v < CONFIG.stoppedSpeed) car.wait += dt;
          if (car.s > stopS) {
            car.passed = true;
            this.stats.served += 1;
            this.stats.totalWait += car.wait;
          }
        }
      });

      while (lane.length && lane[0].s > exitS) lane.shift();
    }

    step(dt) {
      this.updateSignal(dt);
      APPROACHES.forEach((approach) => {
        this.backlog[approach].forEach((_, i, queue) => (queue[i] += dt));
        this.spawn(approach);
        this.updateLane(approach, dt);
      });
    }

    averageWait() {
      return this.stats.served >= CONFIG.minSamples ? this.stats.totalWait / this.stats.served : null;
    }

    stoppedCount() {
      let count = 0;
      APPROACHES.forEach((approach) => {
        count += this.backlog[approach].length;
        this.lanes[approach].forEach((car) => {
          if (!car.passed && car.v < CONFIG.stoppedSpeed) count += 1;
        });
      });
      return count;
    }
  }

  /** Runs both controllers side by side with identical arrivals. */
  class Scenario {
    constructor(seed) {
      this.random = createRandom(seed);
      this.time = 0;
      this.models = { fixed: new Intersection('fixed'), adaptive: new Intersection('adaptive') };
    }

    tick(dt) {
      this.time += dt;
      APPROACHES.forEach((approach) => {
        if (this.random() < arrivalRate(approach, this.time) * dt) {
          this.models.fixed.addArrival(approach);
          this.models.adaptive.addArrival(approach);
        }
      });
      this.models.fixed.step(dt);
      this.models.adaptive.step(dt);
    }

    run(seconds) {
      const steps = Math.round(seconds / CONFIG.step);
      for (let i = 0; i < steps; i += 1) this.tick(CONFIG.step);
    }
  }

  /* ------------------------------------------------------------------ */
  /* View                                                                */
  /* ------------------------------------------------------------------ */

  const COLOR_TOKENS = {
    ground: '--sim-ground',
    road: '--sim-road',
    marking: '--sim-marking',
    curb: '--sim-curb',
    zone: '--sim-zone',
    car: '--sim-car',
    carStopped: '--sim-car-stopped',
    green: '--signal-green',
    yellow: '--signal-yellow',
    red: '--signal-red',
  };

  class TrafficSimulation {
    constructor(root) {
      this.root = root;
      this.canvas = root.querySelector('[data-sim-canvas]');
      this.ctx = this.canvas.getContext('2d');
      this.modeButtons = Array.from(root.querySelectorAll('[data-sim-mode]'));
      this.toggleButton = root.querySelector('[data-sim-toggle]');
      this.resetButton = root.querySelector('[data-sim-reset]');
      this.output = {
        waitFixed: root.querySelector('[data-sim-wait="fixed"]'),
        waitAdaptive: root.querySelector('[data-sim-wait="adaptive"]'),
        barFixed: root.querySelector('[data-sim-bar="fixed"]'),
        barAdaptive: root.querySelector('[data-sim-bar="adaptive"]'),
        stopped: root.querySelector('[data-sim-stopped]'),
      };

      this.view = 'adaptive';
      this.playing = !Movix.prefersReducedMotion();
      this.inView = true;
      this.frameId = null;
      this.lastFrame = 0;
      this.accumulator = 0;
      this.lastMetrics = 0;

      this.readColors();
      this.createScenario();
      this.bindEvents();
      this.resize();
      this.updateControls();
      this.render();
      this.updateMetrics();
      this.syncLoop();
    }

    createScenario() {
      this.scenario = new Scenario(Math.floor(Math.random() * 1e9));
      this.scenario.run(CONFIG.prewarm);
    }

    get model() {
      return this.scenario.models[this.view];
    }

    /* ---- Setup ---- */

    bindEvents() {
      this.modeButtons.forEach((button) => {
        button.addEventListener('click', () => {
          this.view = button.dataset.simMode;
          this.updateControls();
          this.render();
          this.updateMetrics();
        });
      });

      this.toggleButton.addEventListener('click', () => {
        this.playing = !this.playing;
        this.updateControls();
        this.syncLoop();
      });

      this.resetButton.addEventListener('click', () => {
        this.createScenario();
        this.render();
        this.updateMetrics();
      });

      if ('ResizeObserver' in window) {
        new ResizeObserver(() => {
          this.resize();
          this.render();
        }).observe(this.canvas);
      } else {
        window.addEventListener('resize', () => {
          this.resize();
          this.render();
        });
      }

      if ('IntersectionObserver' in window) {
        new IntersectionObserver((entries) => {
          this.inView = entries[0].isIntersecting;
          this.syncLoop();
        }).observe(this.root);
      }

      document.addEventListener('visibilitychange', () => this.syncLoop());

      Movix.on(Movix.events.THEME_CHANGE, () => {
        this.readColors();
        this.render();
      });
      Movix.on(Movix.events.LANGUAGE_CHANGE, () => {
        this.updateControls();
        this.updateMetrics();
      });
    }

    readColors() {
      const styles = getComputedStyle(this.root);
      this.colors = {};
      Object.keys(COLOR_TOKENS).forEach((name) => {
        this.colors[name] = styles.getPropertyValue(COLOR_TOKENS[name]).trim();
      });
    }

    resize() {
      const rect = this.canvas.getBoundingClientRect();
      if (!rect.width) return;
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      this.canvas.width = Math.round(rect.width * dpr);
      this.canvas.height = Math.round(rect.height * dpr);
      this.scale = this.canvas.width / CONFIG.width;
    }

    updateControls() {
      this.modeButtons.forEach((button) => {
        button.setAttribute('aria-pressed', String(button.dataset.simMode === this.view));
      });
      this.root.classList.toggle('is-paused', !this.playing);
      this.toggleButton.dataset.i18nAttr = `aria-label:${this.playing ? 'sim.pause' : 'sim.play'};title:${
        this.playing ? 'sim.pause' : 'sim.play'
      }`;
      Movix.i18n.translateElement(this.toggleButton);
    }

    /* ---- Loop ---- */

    syncLoop() {
      const shouldRun = this.playing && this.inView && !document.hidden;
      if (shouldRun && !this.frameId) {
        this.lastFrame = performance.now();
        this.frameId = requestAnimationFrame((now) => this.frame(now));
      } else if (!shouldRun && this.frameId) {
        cancelAnimationFrame(this.frameId);
        this.frameId = null;
      }
    }

    frame(now) {
      const elapsed = Math.min(now - this.lastFrame, 100) / 1000;
      this.lastFrame = now;
      this.accumulator += elapsed * CONFIG.simSpeed;

      while (this.accumulator >= CONFIG.step) {
        this.scenario.tick(CONFIG.step);
        this.accumulator -= CONFIG.step;
      }

      this.render();
      if (now - this.lastMetrics > CONFIG.metricsInterval) {
        this.updateMetrics();
        this.lastMetrics = now;
      }

      this.frameId = requestAnimationFrame((time) => this.frame(time));
    }

    /* ---- Metrics ---- */

    formatSeconds(value) {
      if (value === null) return '—';
      const formatter = new Intl.NumberFormat(Movix.i18n.getLocale(), {
        minimumFractionDigits: 1,
        maximumFractionDigits: 1,
      });
      return `${formatter.format(value)} s`;
    }

    updateMetrics() {
      const fixed = this.scenario.models.fixed.averageWait();
      const adaptive = this.scenario.models.adaptive.averageWait();
      const max = Math.max(fixed || 0, adaptive || 0) || 1;

      this.output.waitFixed.textContent = this.formatSeconds(fixed);
      this.output.waitAdaptive.textContent = this.formatSeconds(adaptive);
      this.output.barFixed.style.width = `${((fixed || 0) / max) * 100}%`;
      this.output.barAdaptive.style.width = `${((adaptive || 0) / max) * 100}%`;
      this.output.stopped.textContent = String(this.model.stoppedCount());
    }

    /* ---- Rendering ---- */

    render() {
      if (!this.scale) return;
      const { ctx } = this;
      ctx.setTransform(this.scale, 0, 0, this.scale, 0, 0);

      this.drawRoads();
      if (this.view === 'adaptive') this.drawDetectionZones();
      this.drawStopLines();
      this.drawCars();
      this.drawSignals();
    }

    drawRoads() {
      const { ctx, colors } = this;
      const { width, height, roadHalf } = CONFIG;

      ctx.fillStyle = colors.ground;
      ctx.fillRect(0, 0, width, height);

      ctx.fillStyle = colors.curb;
      ctx.fillRect(CX - roadHalf - 3, 0, roadHalf * 2 + 6, height);
      ctx.fillRect(0, CY - roadHalf - 3, width, roadHalf * 2 + 6);

      ctx.fillStyle = colors.road;
      ctx.fillRect(CX - roadHalf, 0, roadHalf * 2, height);
      ctx.fillRect(0, CY - roadHalf, width, roadHalf * 2);

      ctx.save();
      ctx.strokeStyle = colors.marking;
      ctx.lineWidth = 1.5;
      ctx.setLineDash([10, 10]);
      ctx.beginPath();
      ctx.moveTo(CX, 0);
      ctx.lineTo(CX, CY - roadHalf);
      ctx.moveTo(CX, CY + roadHalf);
      ctx.lineTo(CX, height);
      ctx.moveTo(0, CY);
      ctx.lineTo(CX - roadHalf, CY);
      ctx.moveTo(CX + roadHalf, CY);
      ctx.lineTo(width, CY);
      ctx.stroke();
      ctx.restore();
    }

    pointAt(approach, s, lateral) {
      const { start, dir, right } = GEOMETRY[approach];
      return {
        x: start.x + dir.x * s + right.x * (lateral || 0),
        y: start.y + dir.y * s + right.y * (lateral || 0),
      };
    }

    drawDetectionZones() {
      const { ctx } = this;
      ctx.fillStyle = this.colors.zone;
      APPROACHES.forEach((approach) => {
        const { stopS } = GEOMETRY[approach];
        const a = this.pointAt(approach, stopS - CONFIG.detectionRange, -12);
        const b = this.pointAt(approach, stopS, 12);
        ctx.fillRect(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.abs(b.x - a.x), Math.abs(b.y - a.y));
      });
    }

    drawStopLines() {
      const { ctx } = this;
      ctx.lineWidth = 3;
      ctx.lineCap = 'butt';
      APPROACHES.forEach((approach) => {
        const { stopS } = GEOMETRY[approach];
        const a = this.pointAt(approach, stopS + 2, -18);
        const b = this.pointAt(approach, stopS + 2, 18);
        ctx.strokeStyle = this.colors[this.model.lightFor(AXIS_OF[approach])];
        ctx.beginPath();
        ctx.moveTo(a.x, a.y);
        ctx.lineTo(b.x, b.y);
        ctx.stroke();
      });
    }

    drawSignals() {
      const { ctx } = this;
      APPROACHES.forEach((approach) => {
        const { stopS } = GEOMETRY[approach];
        const p = this.pointAt(approach, stopS - 6, 30);
        const color = this.colors[this.model.lightFor(AXIS_OF[approach])];

        ctx.fillStyle = this.colors.road;
        ctx.beginPath();
        ctx.arc(p.x, p.y, 7.5, 0, Math.PI * 2);
        ctx.fill();

        ctx.fillStyle = color;
        ctx.beginPath();
        ctx.arc(p.x, p.y, 4.5, 0, Math.PI * 2);
        ctx.fill();
      });
    }

    drawCars() {
      const { ctx } = this;
      const { carLength, carWidth } = CONFIG;

      APPROACHES.forEach((approach) => {
        const horizontal = GEOMETRY[approach].dir.y === 0;
        const w = horizontal ? carLength : carWidth;
        const h = horizontal ? carWidth : carLength;

        this.model.lanes[approach].forEach((car) => {
          const center = this.pointAt(approach, car.s - carLength / 2, 0);
          const stopped = !car.passed && car.v < CONFIG.stoppedSpeed;
          ctx.fillStyle = stopped ? this.colors.carStopped : this.colors.car;
          ctx.beginPath();
          if (ctx.roundRect) ctx.roundRect(center.x - w / 2, center.y - h / 2, w, h, 2.5);
          else ctx.rect(center.x - w / 2, center.y - h / 2, w, h);
          ctx.fill();
        });
      });
    }
  }

  function init() {
    const root = document.querySelector('[data-sim]');
    if (!root) return;
    Movix.trafficSim.instance = new TrafficSimulation(root);
  }

  Movix.trafficSim = { init, Intersection, Scenario, CONFIG };
})(window.Movix);
