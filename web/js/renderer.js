// High-DPI HTML5 Canvas renderer for Meow Stack.
// Mirrors GameCanvas.kt: biome sky lerps, rooftop pixel backdrop, clouds, stars, moon,
// wind streaks, altitude markers, wooden rooftop table with daisies, cat-paw crane,
// dotted aim guide, all 17 realistic meme cats with squash & stretch, particles, and popups.

import { COLORS, EXPRESSION, PIECE_KINDS, RAINBOW_COLORS, SCREEN_STATE, spriteUrlFor } from './models.js';
import { clamp } from './physics.js';

function hexToRgb(hex) {
  const n = parseInt(hex.slice(1), 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function lerpHex(a, b, t) {
  const [r1, g1, b1] = hexToRgb(a);
  const [r2, g2, b2] = hexToRgb(b);
  const r = Math.round(r1 + (r2 - r1) * t);
  const g = Math.round(g1 + (g2 - g1) * t);
  const bl = Math.round(b1 + (b2 - b1) * t);
  return `rgb(${r},${g},${bl})`;
}

export class GameRenderer {
  constructor(canvas) {
    this.canvas = canvas;
    this.ctx = canvas.getContext('2d');
    this.sprites = new Map();
    this.backdrop = new Image();
    this.backdropLoaded = false;
    this.backdrop.onload = () => { this.backdropLoaded = true; };
    this.backdrop.src = 'assets/sky_backdrop.jpg';

    this.width = 1;
    this.height = 1;
    this.dpr = 1;
    this.worldWidth = 10.6;
    this.pxPerUnit = 1;

    for (const kind of PIECE_KINDS) {
      const img = new Image();
      img.src = spriteUrlFor(kind);
      this.sprites.set(kind.id, img);
    }

    this.resize();
  }

  resize() {
    const rect = this.canvas.parentElement.getBoundingClientRect();
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.width = Math.max(1, rect.width);
    this.height = Math.max(1, rect.height);
    this.canvas.width = Math.floor(this.width * this.dpr);
    this.canvas.height = Math.floor(this.height * this.dpr);
    // Responsive framing: keep the cozy tower centered on wide desktop monitors too!
    const effectivePlayWidth = Math.min(this.width, Math.max(420, this.height * 0.62));
    this.pxPerUnit = Math.max(24, effectivePlayWidth / this.worldWidth);
  }

  screenXToWorldX(clientX) {
    const rect = this.canvas.getBoundingClientRect();
    const lx = clientX - rect.left;
    return (lx - this.width * 0.5) / this.pxPerUnit;
  }

  render(engine) {
    const ctx = this.ctx;
    const w = this.width;
    const h = this.height;
    const px = this.pxPerUnit;

    ctx.save();
    ctx.scale(this.dpr, this.dpr);
    ctx.clearRect(0, 0, w, h);

    // 1. Rooftop pixel backdrop image
    const camY = engine.cameraY;
    const altitudeAlpha = clamp(1 - (camY - 3.2) / 8, 0, 1);
    if (this.backdropLoaded && altitudeAlpha > 0.02) {
      ctx.save();
      ctx.globalAlpha = engine.screen === SCREEN_STATE.TITLE ? 1 : altitudeAlpha * 0.85;
      const imgRatio = this.backdrop.width / this.backdrop.height;
      const canRatio = w / h;
      let dw = w;
      let dh = h;
      let dx = 0;
      let dy = 0;
      if (canRatio > imgRatio) {
        dh = w / imgRatio;
        dy = (h - dh) * 0.5;
      } else {
        dw = h * imgRatio;
        dx = (w - dw) * 0.5;
      }
      ctx.drawImage(this.backdrop, dx, dy, dw, dh);
      ctx.restore();
    }

    // 2. Dynamic Biome Sky Gradient
    const skyOverlayAlpha = clamp(
      (camY - 3.2) / 6,
      engine.screen === SCREEN_STATE.TITLE ? 0.14 : 0.18,
      1
    );
    this._drawBiomeSky(ctx, w, h, camY, engine.frameClock, skyOverlayAlpha);

    // 3. Clouds & twinkling stars
    this._drawCloudsAndStars(ctx, w, h, camY, engine.frameClock);

    // 4. Wind streaks
    if (Math.abs(engine.windStrength) > 0.08) {
      this._drawWindStreaks(ctx, w, h, engine.windStrength, engine.frameClock);
    }

    // Shake transform
    const shakeX =
      engine.screenShake > 0 ? Math.sin(engine.frameClock * 58) * engine.screenShake * 10 : 0;
    const shakeY =
      engine.screenShake > 0 ? Math.cos(engine.frameClock * 64) * engine.screenShake * 8 : 0;
    const centerX = w * 0.5 + shakeX;
    const centerY = h * 0.54 + shakeY;

    const toSX = (wx) => centerX + wx * px;
    const toSY = (wy) => centerY - (wy - camY) * px;

    // 5. Altitude markers on left edge of play lane
    this._drawAltitudeMarkers(ctx, camY, h, toSY);

    // 6. Wooden rooftop table + pixel grass & daisies
    this._drawTable(ctx, h, engine.physics.tableWidth, engine.physics.tableHeight, px, toSX, toSY, engine.frameClock);

    // 7. Crane & dotted aim guide (during play / pause)
    if (engine.screen === SCREEN_STATE.PLAYING || engine.screen === SCREEN_STATE.PAUSED) {
      const dropY = engine.getDropperY();
      const dropSX = toSX(engine.craneVisualX);
      const dropSY = toSY(dropY);

      if (engine.hasActiveDropper) {
        const support = engine.physics.getTopSupportBodyAtX(engine.craneVisualX);
        const landY = support.isStatic ? 0 : support.topY();
        const landSY = Math.min(toSY(landY), h);
        let gy = dropSY + engine.currentKind.height * px * 0.45;
        ctx.fillStyle = engine.catnipArmed ? COLORS.butterGold : 'rgba(255,246,229,0.72)';
        while (gy < landSY - 4) {
          ctx.fillRect(dropSX - 2, gy, 4, 7);
          gy += 14;
        }
        ctx.fillStyle = engine.catnipArmed ? COLORS.butterGold : COLORS.bubblegumPink;
        ctx.fillRect(dropSX - 5, landSY - 5, 10, 10);
      }

      this._drawCranePaw(
        ctx,
        dropSX,
        dropSY - engine.currentKind.height * px * 0.62,
        -(engine.craneSwingAngle * 180) / Math.PI,
        engine.hasActiveDropper
      );

      if (engine.hasActiveDropper) {
        const pw = engine.currentKind.width * px;
        const ph = engine.currentKind.height * px;
        const rotRad =
          -(engine.currentRotationQuarter * Math.PI * 0.5 + engine.craneSwingAngle);

        if (engine.currentKind.isSpecialNyan) {
          this._drawRainbowRibbon(ctx, dropSX, dropSY, pw, ph, engine.frameClock);
        } else if (engine.catnipArmed || engine.currentKind.stickyOnContact) {
          const pulse = 1.15 + Math.sin(engine.frameClock * 10) * 0.1;
          ctx.save();
          ctx.globalAlpha = 0.34;
          ctx.fillStyle = COLORS.butterGold;
          ctx.beginPath();
          ctx.arc(dropSX, dropSY, Math.max(pw, ph) * 0.56 * pulse, 0, Math.PI * 2);
          ctx.fill();
          ctx.restore();
        }

        const sprite = this.sprites.get(engine.currentKind.id);
        if (sprite && sprite.complete && sprite.naturalWidth > 0) {
          ctx.save();
          ctx.translate(dropSX, dropSY);
          ctx.rotate(rotRad);
          ctx.drawImage(sprite, -pw * 0.5, -ph * 0.5, pw, ph);
          ctx.restore();
        }
      }
    }

    // 8. Stacked cats & goofs
    for (const body of engine.physics.bodies) {
      if (body.fellOut) continue;
      const sx = toSX(body.x);
      const sy = toSY(body.y);
      const bw = body.customW * px;
      const bh = body.customH * px;
      const rotRad = -body.angle;

      // Ground shadow when near table
      if (body.y < 1.3 && body.y > -0.2) {
        const shadowScale = clamp(1 - body.y * 0.35, 0.3, 1);
        ctx.save();
        ctx.fillStyle = `rgba(34,26,44,${0.28 * shadowScale})`;
        ctx.beginPath();
        ctx.ellipse(sx, toSY(0.03), bw * 0.44 * shadowScale, 5, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }

      if (body.kind.isSpecialNyan) {
        this._drawRainbowRibbon(ctx, sx, sy, bw, bh, engine.frameClock);
      } else if (body.glued || body.hasCatnipGlue) {
        const alpha = 0.24 + Math.sin(engine.frameClock * 7 + body.id) * 0.08;
        ctx.save();
        ctx.globalAlpha = alpha;
        ctx.fillStyle = COLORS.butterGold;
        ctx.beginPath();
        ctx.arc(sx, sy, Math.max(bw, bh) * 0.56, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
      }

      const sxScale = 1 + body.squash * 0.62;
      const syScale = 1 - body.squash * 0.48;
      const sprite = this.sprites.get(body.kind.id);
      if (sprite && sprite.complete && sprite.naturalWidth > 0) {
        ctx.save();
        ctx.translate(sx, sy);
        ctx.rotate(rotRad);
        ctx.scale(sxScale, syScale);
        ctx.drawImage(sprite, -bw * 0.5, -bh * 0.5, bw, bh);
        ctx.restore();
      }

      if (body.expression === EXPRESSION.PANIC) {
        const dx = sx + bw * 0.34;
        const dy = sy - bh * 0.36 + Math.sin(engine.frameClock * 18 + body.id) * 3;
        ctx.fillStyle = COLORS.plumOutline;
        ctx.beginPath(); ctx.arc(dx, dy + 1, 6, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = COLORS.skyCyan;
        ctx.beginPath(); ctx.arc(dx, dy + 1, 4.2, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#FFFFFF';
        ctx.beginPath(); ctx.arc(dx - 1.5, dy - 0.5, 1.5, 0, Math.PI * 2); ctx.fill();
      } else if (body.happyTimer > 0.2) {
        const spX = sx + bw * 0.36;
        const spY = sy - bh * 0.34;
        ctx.fillStyle = COLORS.butterGold;
        ctx.fillRect(spX - 5, spY - 1.5, 10, 3);
        ctx.fillRect(spX - 1.5, spY - 5, 3, 10);
      }

      if (engine.laserDot && body.kind.category === 'CAT' && body.hasLanded) {
        ctx.font = '10px "Press Start 2P", monospace';
        ctx.fillStyle = COLORS.tomatoRed;
        ctx.textAlign = 'center';
        ctx.fillText('!', sx, sy - bh * 0.62);
      }
    }

    // 9. Goofy Laser Pointer Dot
    if (engine.laserDot) {
      const lx = toSX(engine.laserDot.x);
      const ly = toSY(engine.laserDot.y);
      ctx.fillStyle = 'rgba(255,82,82,0.35)';
      ctx.beginPath(); ctx.arc(lx, ly, 14, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = COLORS.tomatoRed;
      ctx.beginPath(); ctx.arc(lx, ly, 6, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#FFFFFF';
      ctx.beginPath(); ctx.arc(lx, ly, 2.5, 0, Math.PI * 2); ctx.fill();
    }

    // 10. Pixel Particles
    for (const p of engine.particles) {
      const pX = toSX(p.x);
      const pY = toSY(p.y);
      const alpha = clamp(p.life / p.maxLife, 0, 1);
      const ps = Math.max(4, p.size * px);
      ctx.save();
      ctx.globalAlpha = alpha;
      ctx.fillStyle = p.color;
      if (p.kind === 1) {
        ctx.fillRect(pX - ps * 0.5, pY - ps * 0.3, ps * 0.45, ps * 0.45);
        ctx.fillRect(pX + ps * 0.05, pY - ps * 0.3, ps * 0.45, ps * 0.45);
        ctx.fillRect(pX - ps * 0.25, pY + ps * 0.1, ps * 0.5, ps * 0.45);
      } else if (p.kind === 2) {
        ctx.fillRect(pX - ps * 0.6, pY - ps * 0.2, ps * 1.2, ps * 0.4);
        ctx.fillRect(pX - ps * 0.2, pY - ps * 0.6, ps * 0.4, ps * 1.2);
      } else {
        ctx.fillRect(pX - ps * 0.5, pY - ps * 0.5, ps, ps);
      }
      ctx.restore();
    }

    // 11. Floating score popups
    ctx.font = '11px "Press Start 2P", monospace';
    ctx.textAlign = 'center';
    for (const pop of engine.popups) {
      const popX = clamp(toSX(pop.x), 68, w - 68);
      const popY = toSY(pop.y);
      const alpha = clamp(pop.life / pop.maxLife, 0, 1);
      ctx.save();
      ctx.globalAlpha = alpha;
      ctx.fillStyle = COLORS.plumOutline;
      ctx.fillText(pop.text, popX + 2, popY + 2);
      ctx.fillStyle = pop.color;
      ctx.fillText(pop.text, popX, popY);
      ctx.restore();
    }

    ctx.restore();
  }

  _drawBiomeSky(ctx, w, h, camY, clock, alpha) {
    const meters = Math.max(0, (camY - 3.2) * 3.8);
    let top; let mid; let bot;
    if (meters < 25) {
      const t = clamp(meters / 25, 0, 1);
      top = lerpHex(COLORS.roofSky[0], COLORS.sunsetSky[0], t);
      mid = lerpHex(COLORS.roofSky[1], COLORS.sunsetSky[1], t);
      bot = lerpHex(COLORS.roofSky[2], COLORS.sunsetSky[2], t);
    } else if (meters < 55) {
      const t = clamp((meters - 25) / 30, 0, 1);
      top = lerpHex(COLORS.sunsetSky[0], COLORS.cloudSky[0], t);
      mid = lerpHex(COLORS.sunsetSky[1], COLORS.cloudSky[1], t);
      bot = lerpHex(COLORS.sunsetSky[2], COLORS.cloudSky[2], t);
    } else if (meters < 90) {
      const t = clamp((meters - 55) / 35, 0, 1);
      top = lerpHex(COLORS.cloudSky[0], COLORS.spaceSky[0], t);
      mid = lerpHex(COLORS.cloudSky[1], COLORS.spaceSky[1], t);
      bot = lerpHex(COLORS.cloudSky[2], COLORS.spaceSky[2], t);
    } else {
      [top, mid, bot] = COLORS.spaceSky;
    }

    ctx.save();
    ctx.globalAlpha = alpha;
    const grad = ctx.createLinearGradient(0, 0, 0, h);
    grad.addColorStop(0, top);
    grad.addColorStop(0.5, mid);
    grad.addColorStop(1, bot);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, h);
    ctx.restore();

    if (meters > 40) {
      const mAlpha = clamp((meters - 40) / 25, 0, 1);
      const mx = w * 0.8;
      const my = h * 0.22 + Math.sin(clock * 0.5) * 4;
      ctx.save();
      ctx.globalAlpha = mAlpha;
      ctx.fillStyle = COLORS.creamMilk;
      ctx.beginPath(); ctx.arc(mx, my, 26, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = top;
      ctx.beginPath(); ctx.arc(mx - 9, my - 5, 22, 0, Math.PI * 2); ctx.fill();
      ctx.restore();
    }
  }

  _drawCloudsAndStars(ctx, w, h, camY, clock) {
    const meters = Math.max(0, (camY - 3.2) * 3.8);
    const cloudAlpha = clamp(1 - (meters - 55) / 30, 0.15, 0.82);
    ctx.save();
    ctx.fillStyle = COLORS.creamMilk;
    for (let i = 0; i < 6; i++) {
      const speed = 10 + (i % 3) * 6;
      const cx = ((i * w * 0.27 + clock * speed) % (w + 180)) - 90;
      const cy = ((i * 150 + camY * 18) % (h + 100)) - 50;
      const cw = 64 + (i % 2) * 24;
      ctx.globalAlpha = cloudAlpha;
      ctx.fillRect(cx, cy, cw, 18);
      ctx.fillRect(cx + 12, cy - 12, cw - 24, 14);
      ctx.globalAlpha = cloudAlpha * 0.5;
      ctx.fillRect(cx + 6, cy + 14, cw - 12, 4);
    }
    ctx.restore();

    const starBase = clamp((meters - 35) / 28, 0, 1);
    if (starBase > 0.05) {
      ctx.save();
      for (let i = 0; i < 32; i++) {
        const sx = (i * 137.5) % w;
        const sy = (i * 91.3 + camY * 10) % h;
        const tw = (0.45 + 0.55 * Math.sin(clock * 3.5 + i * 1.9)) * starBase;
        const sz = i % 4 === 0 ? 5 : 3;
        ctx.globalAlpha = tw;
        ctx.fillStyle = i % 5 === 0 ? COLORS.butterGold : COLORS.creamMilk;
        ctx.fillRect(sx, sy, sz, sz);
      }
      ctx.restore();
    }
  }

  _drawWindStreaks(ctx, w, h, wind, clock) {
    const dir = wind > 0 ? 1 : -1;
    const alpha = clamp(Math.abs(wind) * 0.72, 0.15, 0.7);
    ctx.save();
    ctx.globalAlpha = alpha;
    for (let i = 0; i < 9; i++) {
      const raw = ((clock * 280 * Math.abs(wind) + i * 165) % (w + 140)) - 70;
      const x = dir > 0 ? raw : w - raw;
      const y = (i * h * 0.11 + 80) % Math.max(120, h - 140);
      ctx.fillStyle = COLORS.creamMilk;
      ctx.fillRect(x, y, 28 + (i % 3) * 12, 3);
      if (i % 2 === 0) {
        ctx.fillStyle = COLORS.grassTop;
        ctx.fillRect(x + 10, y + Math.sin(clock * 6 + i) * 7, 6, 4);
      }
    }
    ctx.restore();
  }

  _drawAltitudeMarkers(ctx, camY, h, toSY) {
    const baseM = Math.max(10, Math.floor((camY - 6) * 3.8));
    const startM = Math.floor(baseM / 10) * 10;
    ctx.save();
    ctx.font = '8px "Press Start 2P", monospace';
    ctx.textAlign = 'left';
    for (let m = startM; m <= startM + 40; m += 10) {
      if (m <= 0) continue;
      const sy = toSY(m / 3.8);
      if (sy >= 80 && sy <= h - 90) {
        ctx.fillStyle = 'rgba(255,246,229,0.42)';
        ctx.fillRect(0, sy, 16, 2.5);
        ctx.fillStyle = 'rgba(255,246,229,0.62)';
        ctx.fillText(`${m}m`, 22, sy + 3);
      }
    }
    ctx.restore();
  }

  _drawTable(ctx, h, tableW, tableH, px, toSX, toSY, clock) {
    const left = toSX(-tableW * 0.5);
    const top = toSY(0);
    const tw = tableW * px;
    const th = tableH * px;

    // Legs
    const legW = Math.max(18, tw * 0.08);
    ctx.fillStyle = COLORS.woodDark;
    ctx.fillRect(left + legW * 0.8, top + th - 4, legW, h);
    ctx.fillRect(left + tw - legW * 1.8, top + th - 4, legW, h);

    // Beam
    ctx.fillStyle = COLORS.plumOutline;
    ctx.fillRect(left - 4, top - 4, tw + 8, th + 8);
    ctx.fillStyle = COLORS.woodMid;
    ctx.fillRect(left, top, tw, th);
    ctx.fillStyle = COLORS.woodTop;
    ctx.fillRect(left, top, tw, th * 0.3);
    ctx.fillStyle = COLORS.woodDark;
    ctx.fillRect(left, top + th * 0.72, tw, th * 0.28);

    // Seams & nails
    ctx.fillStyle = COLORS.woodDark;
    ctx.fillRect(left + tw * 0.33, top + 4, 3, th - 8);
    ctx.fillRect(left + tw * 0.66, top + 4, 3, th - 8);
    ctx.fillStyle = COLORS.plumOutline;
    ctx.fillRect(left + 10, top + 10, 5, 5);
    ctx.fillRect(left + tw - 15, top + 10, 5, 5);

    // Grass trim + daisies
    let gx = left + 4;
    let idx = 0;
    while (gx < left + tw - 12) {
      ctx.fillStyle = COLORS.grassDark;
      ctx.fillRect(gx, top - 4, 12, 7);
      ctx.fillStyle = COLORS.grassTop;
      ctx.fillRect(gx + 2, top - 7, 7, 5);
      if (idx % 6 === 2) {
        const sway = Math.sin(clock * 2.4 + idx) * 2;
        ctx.fillStyle = COLORS.creamMilk;
        ctx.fillRect(gx + 2 + sway, top - 12, 5, 5);
        ctx.fillStyle = COLORS.butterGold;
        ctx.fillRect(gx + 3.5 + sway, top - 10.5, 2, 2);
      }
      gx += 19;
      idx++;
    }
  }

  _drawCranePaw(ctx, x, y, swingDeg, holding) {
    let cy = 0;
    while (cy < y - 6) {
      ctx.fillStyle = COLORS.plumOutline;
      ctx.fillRect(x - 4, cy, 8, 8);
      ctx.fillStyle = COLORS.creamMilk;
      ctx.fillRect(x - 2, cy + 2, 4, 4);
      cy += 12;
    }

    ctx.save();
    ctx.translate(x, y);
    ctx.rotate((swingDeg * Math.PI) / 180);
    ctx.fillStyle = COLORS.plumOutline;
    ctx.fillRect(-19, -12, 38, 21);
    ctx.fillStyle = COLORS.creamMilk;
    ctx.fillRect(-15, -8, 30, 13);

    // Pink toe beans
    ctx.fillStyle = COLORS.bubblegumPink;
    ctx.fillRect(-10, -2, 5, 5);
    ctx.fillRect(-2.5, -4, 5, 5);
    ctx.fillRect(5, -2, 5, 5);

    const spread = holding ? 13 : 20;
    ctx.fillStyle = COLORS.plumOutline;
    ctx.fillRect(-spread - 3, 6, 8, 10);
    ctx.fillRect(spread - 5, 6, 8, 10);
    ctx.restore();
  }

  _drawRainbowRibbon(ctx, cx, cy, bw, bh, clock) {
    const bandH = (bh * 0.62) / RAINBOW_COLORS.length;
    const startY = cy - bh * 0.31;
    const segW = bw * 0.22;
    ctx.save();
    for (let seg = 0; seg < 5; seg++) {
      const waveY = Math.sin(clock * 10 - seg * 1.15) * 5;
      const x = cx - bw * 0.48 - (seg + 1) * segW * 0.92;
      ctx.globalAlpha = Math.max(0.18, 0.92 - seg * 0.16);
      for (let idx = 0; idx < RAINBOW_COLORS.length; idx++) {
        ctx.fillStyle = RAINBOW_COLORS[idx];
        ctx.fillRect(x, startY + idx * bandH + waveY, segW, bandH + 0.8);
      }
    }
    ctx.restore();
  }
}
