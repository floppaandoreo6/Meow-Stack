// Exact web port of GameEngine.kt: crane aiming/sway, combos, catnip glue,
// wind gusts, laser pointer goof events, particles, popups, camera, and screen shake.

import {
  CATEGORY,
  COLORS,
  GAME_MODES,
  PIECE_BY_ID,
  PIECE_KINDS,
  RAINBOW_COLORS,
  SCREEN_STATE,
  getBiomeFromMeters,
} from './models.js';
import { PhysicsWorld, Vec2, clamp, normalizeAngle } from './physics.js';

export class GameEngine {
  constructor({ audio, statsStore, onHudChange }) {
    this.audio = audio;
    this.statsStore = statsStore;
    this.onHudChange = onHudChange;

    this.physics = new PhysicsWorld();
    this.particles = [];
    this.popups = [];

    this.frameClock = 0;
    this.cameraY = 3.2;
    this.targetCameraY = 3.2;
    this.screenShake = 0;

    this.craneBaseX = 0;
    this.craneVisualX = 0;
    this.craneSwingAngle = 0;
    this.hasActiveDropper = true;
    this.dropCooldown = 0;
    this.userAimedManually = false;
    this.autoSwayPhase = 0;

    this.currentKind = PIECE_BY_ID.mochi_tabby;
    this.nextKind = PIECE_BY_ID.box_cat;
    this.currentRotationQuarter = 0;
    this.catnipArmed = false;
    this.catnipCharge = 0;

    this.screen = SCREEN_STATE.TITLE;
    this.mode = GAME_MODES.STACK;
    this.score = 0;
    this.heightMeters = 0;
    this.maxHeightMetersRun = 0;
    this.lives = 3;
    this.timeRemainingSec = 60;
    this.combo = 0;
    this.isNewBest = false;
    this.isTimeUp = false;
    this.lastBiome = 'ROOFTOP';
    this.nextMilestoneM = 15;
    this.showControlsHint = true;
    this.showGuide = false;
    this.runDiscovered = new Set();

    this.windStrength = 0;
    this.windPhase = 0;
    this.laserDot = null;
    this.laserTimer = 16;
    this.laserActiveRemaining = 0;
    this.pendingFirstCheckBody = null;
    this.titleDemoTimer = 0;

    this._lastHudPush = 0;
    this.audio.enabled = this.statsStore.stats.soundEnabled;
    this.seedTitleDemo();
    this.pushHud(true);
  }

  getDropperY() {
    return Math.max(5.6, this.physics.getMaxTowerHeight() + 3.6);
  }

  selectMode(modeId) {
    const next = GAME_MODES[modeId];
    if (!next) return;
    this.mode = next;
    this.audio.playClick();
    if (this.screen === SCREEN_STATE.TITLE) {
      this.seedTitleDemo();
    }
    this.pushHud(true);
  }

  setGuideOpen(open) {
    this.audio.playClick();
    this.showGuide = open;
    this.pushHud(true);
  }

  toggleSound() {
    const enabled = this.statsStore.toggleSound();
    this.audio.enabled = enabled;
    if (enabled) this.audio.playClick();
    this.pushHud(true);
  }

  startGame(modeId = this.mode.id) {
    this.audio.unlock();
    this.audio.playClick();
    this.mode = GAME_MODES[modeId] || this.mode;
    this.screen = SCREEN_STATE.PLAYING;
    this.showGuide = false;
    this.physics.reset();
    this.particles = [];
    this.popups = [];

    this.score = 0;
    this.heightMeters = 0;
    this.maxHeightMetersRun = 0;
    this.lives = this.mode.id === 'STACK' || this.mode.id === 'BENGAL' ? 3 : 0;
    this.timeRemainingSec = 60;
    this.combo = 0;
    this.catnipCharge = 0;
    this.catnipArmed = false;
    this.isNewBest = false;
    this.isTimeUp = false;
    this.lastBiome = 'ROOFTOP';
    this.nextMilestoneM = 15;
    this.showControlsHint = true;
    this.runDiscovered.clear();

    this.cameraY = 3.2;
    this.targetCameraY = 3.2;
    this.screenShake = 0;
    this.craneBaseX = 0;
    this.craneVisualX = 0;
    this.craneSwingAngle = 0;
    this.userAimedManually = false;
    this.autoSwayPhase = 0;
    this.dropCooldown = 0;
    this.hasActiveDropper = true;
    this.windStrength = 0;
    this.windPhase = 0;
    this.laserDot = null;
    this.laserTimer = this.mode.id === 'GOOF' ? 9 : 18;
    this.laserActiveRemaining = 0;
    this.pendingFirstCheckBody = null;

    this.currentKind =
      this.mode.id === 'BENGAL' ? PIECE_BY_ID.silver_bengal : PIECE_BY_ID.mochi_tabby;
    this.nextKind =
      this.mode.id === 'BENGAL' ? PIECE_BY_ID.brown_bengal : this._pickNextKind();
    this.currentRotationQuarter = 0;
    this._discover(this.currentKind);
    this.pushHud(true);
  }

  pauseGame() {
    if (this.screen === SCREEN_STATE.PLAYING) {
      this.screen = SCREEN_STATE.PAUSED;
      this.audio.playClick();
      this.pushHud(true);
    }
  }

  resumeGame() {
    if (this.screen === SCREEN_STATE.PAUSED) {
      this.screen = SCREEN_STATE.PLAYING;
      this.audio.playClick();
      this.pushHud(true);
    }
  }

  returnToTitle() {
    this.audio.playClick();
    this.screen = SCREEN_STATE.TITLE;
    this.showGuide = false;
    this.seedTitleDemo();
    this.pushHud(true);
  }

  setCraneTargetX(worldX) {
    if (this.screen !== SCREEN_STATE.PLAYING) return;
    const maxSpan = 3.7;
    const clamped = clamp(worldX, -maxSpan, maxSpan);
    const delta = clamped - this.craneBaseX;
    this.craneSwingAngle = clamp(this.craneSwingAngle + delta * 0.085, -0.42, 0.42);
    this.craneBaseX = clamped;
    this.userAimedManually = true;
  }

  nudgeCrane(deltaWorldX) {
    this.setCraneTargetX(this.craneBaseX + deltaWorldX);
  }

  flipCurrentPiece() {
    if (this.screen !== SCREEN_STATE.PLAYING || !this.hasActiveDropper) return;
    this.currentRotationQuarter = (this.currentRotationQuarter + 1) % 4;
    this.craneSwingAngle += 0.14;
    this.audio.playFlip();
    this.pushHud(true);
  }

  activateCatnip() {
    if (this.screen !== SCREEN_STATE.PLAYING || !this.hasActiveDropper) return;
    if (this.catnipCharge >= 1 && !this.catnipArmed) {
      this.catnipArmed = true;
      this.catnipCharge = 0;
      this.audio.playNip();
      const spawnY = this.getDropperY();
      this._spawnBurst(this.craneVisualX, spawnY, COLORS.butterGold, 16, 2);
      this.popups.push({
        x: this.craneVisualX,
        y: spawnY + 0.9,
        vy: 1.6,
        life: 1.15,
        maxLife: 1.15,
        text: 'STICKY!',
        color: COLORS.butterGold,
      });
      this.pushHud(true);
    }
  }

  dropCurrentPiece() {
    if (this.screen !== SCREEN_STATE.PLAYING || !this.hasActiveDropper || this.dropCooldown > 0) {
      return;
    }
    this.audio.unlock();
    this.showControlsHint = false;
    const spawnY = this.getDropperY();
    const angle = this.currentRotationQuarter * (Math.PI / 2) + this.craneSwingAngle * 0.45;
    const isBall = this.currentKind.isRound;
    const rollDir = this.craneSwingAngle >= 0 ? 1 : -1;
    const vx = this.craneSwingAngle * 1.1 + (isBall ? rollDir * (0.45 + Math.random() * 0.45) : 0);
    const omega = isBall
      ? -rollDir * (2.6 + Math.random() * 2.2)
      : this.craneSwingAngle * 0.65;
    const sticky = this.catnipArmed || this.currentKind.stickyOnContact;

    const spawned = this.physics.spawnBody(
      this.currentKind,
      this.craneVisualX,
      spawnY,
      angle,
      vx,
      this.currentKind.isSpecialNyan ? -0.8 : -1.6,
      omega,
      sticky
    );

    this.pendingFirstCheckBody = spawned;
    this._discover(this.currentKind);
    this.catnipArmed = false;
    this.hasActiveDropper = false;
    this.dropCooldown = this.mode.id === 'GOOF' ? 0.42 : 0.62;
    this.audio.playDrop();

    this.currentKind = this.nextKind;
    this.nextKind = this._pickNextKind();
    this.currentRotationQuarter = 0;
    this.pushHud(true);
  }

  tick(rawDt) {
    const dt = clamp(rawDt, 0, 0.045);
    this.frameClock += dt;

    if (this.screenShake > 0) {
      this.screenShake = Math.max(0, this.screenShake - dt * 2.8);
    }

    this._updateParticlesAndPopups(dt);

    if (this.screen === SCREEN_STATE.TITLE) {
      this._tickTitleDemo(dt);
      return;
    }

    if (this.screen !== SCREEN_STATE.PLAYING) return;

    if (this.mode.id === 'GOOF') {
      this.timeRemainingSec -= dt;
      if (this.timeRemainingSec <= 0) {
        this.timeRemainingSec = 0;
        this._finishGame(true);
        return;
      }
    }

    this.autoSwayPhase += dt * (this.mode.id === 'GOOF' ? 1.55 : 1.12);
    if (!this.userAimedManually) {
      const amp = Math.min(2.85, 1.35 + this.heightMeters * 0.02);
      this.craneBaseX = Math.sin(this.autoSwayPhase) * amp;
    }
    this.craneVisualX += (this.craneBaseX - this.craneVisualX) * 14 * dt;
    this.craneSwingAngle *= clamp(1 - dt * 3.8, 0, 1);
    this.craneSwingAngle += Math.sin(this.frameClock * 3.2) * 0.008;

    if (!this.hasActiveDropper) {
      this.dropCooldown -= dt;
      if (this.dropCooldown <= 0) {
        this.hasActiveDropper = true;
        this.pushHud(true);
      }
    }

    const windStart = this.mode.id === 'GOOF' ? 6 : 14;
    if (this.heightMeters >= windStart) {
      this.windPhase += dt * 0.42;
      const baseAmp = clamp((this.heightMeters - windStart) * 0.032, 0.28, 1.0);
      this.windStrength = Math.sin(this.windPhase) * baseAmp;
    } else {
      this.windStrength *= 0.92;
    }

    this.laserTimer -= dt;
    if (this.laserTimer <= 0 && this.laserActiveRemaining <= 0 && this.physics.bodies.length >= 3) {
      this.laserActiveRemaining = 3.6;
      this.laserTimer =
        this.mode.id === 'GOOF' ? Math.random() * 8 + 9 : Math.random() * 12 + 16;
      this.audio.playLaser();
      this.popups.push({
        x: 0,
        y: this.getDropperY() - 1.1,
        vy: 0.8,
        life: 1.2,
        maxLife: 1.2,
        text: 'LASER!',
        color: COLORS.tomatoRed,
      });
    }
    if (this.laserActiveRemaining > 0) {
      this.laserActiveRemaining -= dt;
      const t = this.frameClock * 2.8;
      this.laserDot = new Vec2(
        Math.sin(t * 1.7) * 3.4,
        Math.max(1.5, this.physics.getMaxTowerHeight()) - 0.6 + Math.cos(t * 2.9) * 1.2
      );
    } else {
      this.laserDot = null;
    }

    if (this.hasActiveDropper && this.currentKind.isSpecialNyan && Math.random() < 0.35) {
      this._spawnRainbowSpark(this.craneVisualX - 0.65, this.getDropperY() + (Math.random() - 0.5) * 0.8);
    }
    for (const b of this.physics.bodies) {
      if (b.kind.isSpecialNyan && (!b.hasLanded || Math.random() < 0.08)) {
        this._spawnRainbowSpark(b.x - 0.55, b.y + (Math.random() - 0.5) * 0.8);
      }
    }

    const fellOut = this.physics.step(dt, this.windStrength, this.laserDot, (ev) => {
      this._handleCollisionEvent(ev);
    });
    for (const body of fellOut) {
      this._handlePieceTumbled(body);
    }

    const rawH = this.physics.getMaxTowerHeight();
    const currentMeters = Math.max(0, Math.floor(rawH * 3.8));
    if (currentMeters > this.maxHeightMetersRun) {
      this.maxHeightMetersRun = currentMeters;
    }
    this.heightMeters = currentMeters;

    const newBiome = getBiomeFromMeters(this.heightMeters);
    if (newBiome !== this.lastBiome) {
      this.lastBiome = newBiome;
      this.audio.playMilestone();
      this._spawnBurst(0, rawH + 1.5, COLORS.butterGold, 24, 2);
      this.popups.push({
        x: 0,
        y: rawH + 2.0,
        vy: 1.4,
        life: 1.6,
        maxLife: 1.6,
        text: `${newBiome}!`,
        color: COLORS.skyCyan,
      });
      if (this.mode.id === 'GOOF') this.timeRemainingSec += 10;
    } else if (this.heightMeters >= this.nextMilestoneM) {
      this.nextMilestoneM += 15;
      this.score += 250;
      this.audio.playMilestone();
      if (this.mode.id === 'GOOF') this.timeRemainingSec += 6;
      this.popups.push({
        x: 0,
        y: rawH + 1.6,
        vy: 1.3,
        life: 1.3,
        maxLife: 1.3,
        text: `${this.heightMeters}m +250`,
        color: COLORS.mintLeaf,
      });
    }

    this.targetCameraY = Math.max(3.2, rawH * 0.85 + 1.8);
    this.cameraY += (this.targetCameraY - this.cameraY) * clamp(dt * 3.8, 0, 1);

    this.pushHud(false);
  }

  _handleCollisionEvent(ev) {
    const landed = ev.firstLandingBody;
    if (landed) {
      const other = landed === ev.bodyA ? ev.bodyB : ev.bodyA;
      if (landed === this.pendingFirstCheckBody) this.pendingFirstCheckBody = null;

      const centerDiff = Math.abs(landed.x - other.x);
      const isPerfect = other.isStatic
        ? centerDiff < 0.75
        : centerDiff < 0.42 && Math.abs(normalizeAngle(landed.angle - other.angle)) < 0.22;

      if (landed.kind.isSpecialNyan) {
        this.catnipCharge = Math.min(1, this.catnipCharge + 0.6);
        this.score += 500;
        this.audio.playNyan();
        if (this.mode.id === 'GOOF') this.timeRemainingSec += 5;
        this._spawnRainbowBurst(landed.x, landed.y, 26);
        this.popups.push({
          x: landed.x,
          y: landed.y + 1.35,
          vy: 1.9,
          life: 1.45,
          maxLife: 1.45,
          text: 'NYAN! +500',
          color: COLORS.bubblegumPink,
        });
      } else if (isPerfect) {
        this.combo = Math.min(8, this.combo + 1);
        this.catnipCharge = Math.min(1, this.catnipCharge + 0.34);
        this.audio.playPurrfect();
        const bonus = landed.kind.points * this.combo;
        this.score += bonus;
        this._spawnBurst(landed.x, landed.y + 0.4, COLORS.butterGold, 14, 2);
        this._spawnBurst(landed.x, landed.y + 0.6, COLORS.bubblegumPink, 6, 1);
        this.popups.push({
          x: landed.x,
          y: landed.y + 1.1,
          vy: 1.8,
          life: 1.1,
          maxLife: 1.1,
          text: this.combo > 1 ? `PURR-FECT x${this.combo}!` : 'PURR-FECT!',
          color: COLORS.butterGold,
        });
      } else {
        this.catnipCharge = Math.min(
          1,
          this.catnipCharge + (landed.kind.category === CATEGORY.GOOF ? 0.22 : 0.14)
        );
        this.combo = Math.max(0, this.combo - 1);
        const earned = landed.kind.points;
        this.score += earned;
        this.audio.playLand(this.combo);
        this._spawnBurst(ev.point.x, ev.point.y, landed.kind.accentColor, 8, 0);
        this.popups.push({
          x: landed.x,
          y: landed.y + 0.9,
          vy: 1.35,
          life: 0.85,
          maxLife: 0.85,
          text: `+${earned}`,
          color: COLORS.creamMilk,
        });
      }

      if (landed.glued) {
        this._spawnBurst(ev.point.x, ev.point.y, COLORS.butterGold, 12, 2);
      }

      if (ev.impactSpeed > 4.5) {
        this.screenShake = Math.max(
          this.screenShake,
          Math.min(0.42, ev.impactSpeed * 0.045 * landed.mass)
        );
      }
      this.pushHud(true);
    } else if (ev.impactSpeed > 2.8) {
      const isBouncy = ev.bodyA.kind.restitution > 0.35 || ev.bodyB.kind.restitution > 0.35;
      if (isBouncy) {
        this.audio.playBoing();
        this._spawnBurst(ev.point.x, ev.point.y, '#FFEA52', 6, 0);
      }
    }
  }

  _handlePieceTumbled(body) {
    this.combo = 0;
    this.screenShake = Math.max(this.screenShake, 0.36);
    this.audio.playTumble();
    this.popups.push({
      x: clamp(body.x, -3.2, 3.2),
      y: Math.max(0.4, this.cameraY - 2.1),
      vy: 1.0,
      life: 1.0,
      maxLife: 1.0,
      text: 'MEOW!!',
      color: COLORS.tomatoRed,
    });

    if (this.mode.id === 'STACK' || this.mode.id === 'BENGAL') {
      this.lives = Math.max(0, this.lives - 1);
      if (this.lives <= 0) {
        this._finishGame(false);
        return;
      }
    } else if (this.mode.id === 'GOOF') {
      this.score = Math.max(0, this.score - 50);
    }
    this.pushHud(true);
  }

  _finishGame(timeUp) {
    this.screen = SCREEN_STATE.GAME_OVER;
    this.isTimeUp = timeUp;
    this.isNewBest = this.score > this.statsStore.bestFor(this.mode.id);
    this.statsStore.recordRun(
      this.mode.id,
      this.score,
      this.maxHeightMetersRun,
      this.physics.getStackedCount()
    );
    this.pushHud(true);
  }

  _pickNextKind() {
    if (this.mode.id === 'BENGAL') {
      if (this.nextKind.id === 'silver_bengal') {
        return Math.random() < 0.72 ? PIECE_BY_ID.brown_bengal : PIECE_BY_ID.silver_bengal;
      }
      return Math.random() < 0.72 ? PIECE_BY_ID.silver_bengal : PIECE_BY_ID.brown_bengal;
    }

    const weightFor = (k) => {
      if (this.mode.id === 'GOOF' && k.category === CATEGORY.GOOF) return k.spawnWeight * 1.9;
      if (this.mode.id === 'GOOF' && k.category === CATEGORY.RARE) return k.spawnWeight * 1.5;
      if (this.heightMeters < 8 && k.category === CATEGORY.GOOF) return k.spawnWeight * 0.55;
      return k.spawnWeight;
    };

    const total = PIECE_KINDS.reduce((sum, k) => sum + weightFor(k), 0);
    let roll = Math.random() * total;
    for (const k of PIECE_KINDS) {
      roll -= weightFor(k);
      if (roll <= 0) return k;
    }
    return PIECE_BY_ID.mochi_tabby;
  }

  _discover(kind) {
    if (this.statsStore.markDiscovered(kind.id)) {
      this.runDiscovered.add(kind.id);
    }
  }

  seedTitleDemo() {
    this.physics.reset();
    this.particles = [];
    this.popups = [];
    this.cameraY = 2.8;
    this.targetCameraY = 2.8;
    this.windStrength = 0;
    this.laserDot = null;
    this.titleDemoTimer = 0;

    if (this.mode.id === 'BENGAL') {
      const b1 = this.physics.spawnBody(PIECE_BY_ID.brown_bengal, -1.2, 0.85);
      b1.hasLanded = true; b1.settled = true;
      const b2 = this.physics.spawnBody(PIECE_BY_ID.silver_bengal, 1.25, 0.85);
      b2.hasLanded = true; b2.settled = true;
      const b3 = this.physics.spawnBody(PIECE_BY_ID.silver_bengal, -0.9, 2.48, -0.02);
      b3.hasLanded = true;
      const b4 = this.physics.spawnBody(PIECE_BY_ID.brown_bengal, 0.9, 2.48, 0.02);
      b4.hasLanded = true;
      const b5 = this.physics.spawnBody(PIECE_BY_ID.silver_bengal, 0, 4.15);
      b5.hasLanded = true;
      return;
    }

    const b1 = this.physics.spawnBody(PIECE_BY_ID.brown_bengal, -1.25, 0.84);
    b1.hasLanded = true; b1.settled = true;
    const b2 = this.physics.spawnBody(PIECE_BY_ID.silver_bengal, 1.32, 0.84);
    b2.hasLanded = true; b2.settled = true;
    const b3 = this.physics.spawnBody(PIECE_BY_ID.noodle_tux, 0, 2.55);
    b3.hasLanded = true; b3.settled = true;
    const b4 = this.physics.spawnBody(PIECE_BY_ID.butter_toast, -0.78, 3.98, -0.03);
    b4.hasLanded = true;
    const b5 = this.physics.spawnBody(PIECE_BY_ID.bongo_cat, 1.02, 4.05, 0.04);
    b5.hasLanded = true;
    const b6 = this.physics.spawnBody(PIECE_BY_ID.nyan_cat, -0.02, 5.88);
    b6.hasLanded = true;
  }

  _tickTitleDemo(dt) {
    this.titleDemoTimer += dt;
    this.physics.step(dt, 0, null, (ev) => {
      if (ev.impactSpeed > 1.8 && Math.random() < 0.2) {
        this._spawnBurst(ev.point.x, ev.point.y, COLORS.butterGold, 3, 2);
      }
    });
    if (this.titleDemoTimer > 12 || this.physics.bodies.length < 4) {
      this.seedTitleDemo();
    }
  }

  _spawnRainbowSpark(x, y) {
    const color = RAINBOW_COLORS[Math.floor(Math.random() * RAINBOW_COLORS.length)];
    this.particles.push({
      x,
      y,
      vx: -1.6 - Math.random() * 1.4,
      vy: (Math.random() - 0.5) * 0.9,
      life: 0.48,
      maxLife: 0.48,
      size: 0.16,
      color,
      gravity: 0.2,
      kind: Math.random() < 0.5 ? 2 : 0,
    });
  }

  _spawnRainbowBurst(x, y, count) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = Math.random() * 5.0 + 1.5;
      this.particles.push({
        x,
        y,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd + 2.1,
        life: Math.random() * 0.5 + 0.45,
        maxLife: 0.95,
        size: Math.random() * 0.16 + 0.11,
        color: RAINBOW_COLORS[i % RAINBOW_COLORS.length],
        gravity: 4.6,
        kind: i % 3 === 0 ? 2 : 0,
      });
    }
  }

  _spawnBurst(x, y, color, count, kind) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = Math.random() * 4.2 + 1.1;
      this.particles.push({
        x,
        y,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd + 1.8,
        life: Math.random() * 0.45 + 0.35,
        maxLife: 0.8,
        size: Math.random() * 0.14 + 0.1,
        color,
        gravity: kind === 1 ? -2.2 : 6.8,
        kind,
      });
    }
  }

  _updateParticlesAndPopups(dt) {
    const aliveP = [];
    for (const p of this.particles) {
      p.life -= dt;
      if (p.life > 0) {
        p.vy -= p.gravity * dt;
        p.x += p.vx * dt;
        p.y += p.vy * dt;
        aliveP.push(p);
      }
    }
    this.particles = aliveP;

    const alivePop = [];
    for (const pop of this.popups) {
      pop.life -= dt;
      if (pop.life > 0) {
        pop.y += pop.vy * dt;
        pop.vy *= clamp(1 - dt * 1.4, 0, 1);
        alivePop.push(pop);
      }
    }
    this.popups = alivePop;
  }

  getSnapshot() {
    return {
      screen: this.screen,
      mode: this.mode,
      score: this.score,
      heightMeters: this.heightMeters,
      stackedCount: this.physics.getStackedCount(),
      lives: this.lives,
      maxLives: 3,
      timeRemainingSec: Math.max(0, Math.floor(this.timeRemainingSec)),
      combo: this.combo,
      catnipCharge: this.catnipCharge,
      catnipArmed: this.catnipArmed,
      isNewBest: this.isNewBest,
      currentKind: this.currentKind,
      nextKind: this.nextKind,
      currentRotationQuarter: this.currentRotationQuarter,
      biome: getBiomeFromMeters(this.heightMeters),
      windStrength: this.windStrength,
      laserActive: this.laserActiveRemaining > 0,
      showGuide: this.showGuide,
      showControlsHint: this.showControlsHint,
      isTimeUp: this.isTimeUp,
      stats: this.statsStore.stats,
      bestForMode: this.statsStore.bestFor(this.mode.id),
    };
  }

  pushHud(force) {
    if (!this.onHudChange) return;
    const now = performance.now();
    if (!force && now - this._lastHudPush < 50) return;
    this._lastHudPush = now;
    this.onHudChange(this.getSnapshot());
  }
}
