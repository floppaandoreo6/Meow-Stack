// Entry point: connects GameEngine, GameRenderer, DOM overlays, pointer/touch drag, and keyboard controls.

import { RetroAudio } from './audio.js';
import { GameEngine } from './engine.js';
import { PIECE_KINDS, SCREEN_STATE, StatsStore, spriteUrlFor } from './models.js';
import { GameRenderer } from './renderer.js';

const canvas = document.getElementById('game-canvas');
const statsStore = new StatsStore();
const audio = new RetroAudio(statsStore.stats.soundEnabled);
const renderer = new GameRenderer(canvas);

// DOM references
const titleOverlay = document.getElementById('title-overlay');
const topHud = document.getElementById('top-hud');
const bottomBar = document.getElementById('bottom-bar');
const pauseOverlay = document.getElementById('pause-overlay');
const gameoverOverlay = document.getElementById('gameover-overlay');
const dexOverlay = document.getElementById('dex-overlay');
const dexGrid = document.getElementById('dex-grid');
const dexSummary = document.getElementById('dex-summary');

const modeDesc = document.getElementById('mode-desc');
const guideBtnText = document.getElementById('guide-btn-text');
const titleSoundBtn = document.getElementById('title-sound-btn');
const hudSoundBtn = document.getElementById('hud-sound-btn');

const hudScore = document.getElementById('hud-score');
const hudHeight = document.getElementById('hud-height');
const hudVitals = document.getElementById('hud-vitals');
const hudBiome = document.getElementById('hud-biome');
const hudWind = document.getElementById('hud-wind');
const hudCombo = document.getElementById('hud-combo');
const controlsHint = document.getElementById('controls-hint');

const nextSprite = document.getElementById('next-sprite');
const nipFill = document.getElementById('nip-fill');
const nipBtn = document.getElementById('nip-btn');
const nipBtnLabel = document.getElementById('nip-btn-label');

const goBestBadge = document.getElementById('go-new-best');
const goTitle = document.getElementById('go-title');
const goScore = document.getElementById('go-score');
const goHeight = document.getElementById('go-height');
const goStacked = document.getElementById('go-stacked');
const goBestLine = document.getElementById('go-best-line');
const goGuideLabel = document.getElementById('go-guide-label');

const modeButtons = Array.from(document.querySelectorAll('[data-mode]'));

const engine = new GameEngine({
  audio,
  statsStore,
  onHudChange: updateHud,
});

function setSoundIcon(btn, enabled) {
  btn.textContent = enabled ? 'SFX' : 'MUTE';
  btn.classList.toggle('is-muted', !enabled);
  btn.setAttribute('aria-label', enabled ? 'Mute sound effects' : 'Unmute sound effects');
}

function renderVitals(snap) {
  hudVitals.innerHTML = '';
  if (snap.mode.id === 'STACK' || snap.mode.id === 'BENGAL') {
    const wrap = document.createElement('div');
    wrap.className = 'hearts-pill';
    for (let i = 0; i < snap.maxLives; i++) {
      const heart = document.createElement('span');
      heart.className = i < snap.lives ? 'heart full' : 'heart empty';
      heart.textContent = '♥';
      wrap.appendChild(heart);
    }
    hudVitals.appendChild(wrap);
  } else if (snap.mode.id === 'GOOF') {
    const badge = document.createElement('div');
    badge.className = snap.timeRemainingSec <= 10 ? 'timer-pill urgent' : 'timer-pill';
    badge.textContent = `${snap.timeRemainingSec}s`;
    hudVitals.appendChild(badge);
  } else {
    const badge = document.createElement('div');
    badge.className = 'zen-pill';
    badge.textContent = 'ZEN';
    hudVitals.appendChild(badge);
  }
}

function renderDex(stats) {
  dexSummary.textContent = `FOUND ${stats.discoveredIds.length}/${PIECE_KINDS.length} · MAX ALTITUDE ${stats.maxHeightMeters}m`;
  dexGrid.innerHTML = '';

  for (const kind of PIECE_KINDS) {
    const found = stats.discoveredIds.includes(kind.id);
    const card = document.createElement('div');
    card.className = found ? 'dex-card found' : 'dex-card locked';
    card.style.borderColor = found ? kind.accentColor : '';

    const topRow = document.createElement('div');
    topRow.className = 'dex-card-top';

    const catTag = document.createElement('span');
    catTag.className = `cat-badge cat-${kind.category.toLowerCase()}${found ? '' : ' locked'}`;
    catTag.textContent = kind.category;

    const pts = document.createElement('span');
    pts.className = 'dex-pts';
    pts.textContent = found ? `+${kind.points}` : '?';

    topRow.append(catTag, pts);

    const img = document.createElement('img');
    img.src = spriteUrlFor(kind);
    img.alt = found ? kind.displayName : 'Undiscovered piece';
    img.className = found ? 'dex-sprite' : 'dex-sprite silhouette';

    const name = document.createElement('div');
    name.className = 'dex-name';
    name.textContent = found ? kind.displayName : '???';

    card.append(topRow, img, name);

    if (found) {
      const bio = document.createElement('div');
      bio.className = 'dex-bio';
      bio.textContent = kind.bio;
      card.appendChild(bio);

      const bars = [
        ['WT', kind.massRating, 'bar-orange'],
        ['BOING', kind.bounceRating, 'bar-pink'],
        ['GRIP', kind.gripRating, 'bar-mint'],
      ];
      for (const [label, val, cls] of bars) {
        const row = document.createElement('div');
        row.className = 'stat-row';
        const l = document.createElement('span');
        l.className = 'stat-label';
        l.textContent = label;
        const pips = document.createElement('div');
        pips.className = 'stat-pips';
        for (let i = 0; i < 5; i++) {
          const pip = document.createElement('span');
          pip.className = i < val ? `pip ${cls}` : 'pip';
          pips.appendChild(pip);
        }
        row.append(l, pips);
        card.appendChild(row);
      }
    } else {
      const hint = document.createElement('div');
      hint.className = 'dex-bio locked';
      hint.textContent = 'Keep stacking to discover!';
      card.appendChild(hint);
    }

    dexGrid.appendChild(card);
  }
}

let lastDexCount = -1;

function updateHud(snap) {
  const isTitle = snap.screen === SCREEN_STATE.TITLE;
  const isPlaying = snap.screen === SCREEN_STATE.PLAYING;
  const isPaused = snap.screen === SCREEN_STATE.PAUSED;
  const isGameOver = snap.screen === SCREEN_STATE.GAME_OVER;

  titleOverlay.hidden = !isTitle;
  topHud.hidden = !(isPlaying || isPaused);
  bottomBar.hidden = !(isPlaying || isPaused);
  pauseOverlay.hidden = !isPaused;
  gameoverOverlay.hidden = !isGameOver;
  dexOverlay.hidden = !snap.showGuide;

  setSoundIcon(titleSoundBtn, snap.stats.soundEnabled);
  setSoundIcon(hudSoundBtn, snap.stats.soundEnabled);

  // Mode buttons
  for (const btn of modeButtons) {
    const mId = btn.dataset.mode;
    const selected = snap.mode.id === mId;
    btn.classList.toggle('selected', selected);
    const hiEl = btn.querySelector('.mode-hi');
    if (hiEl) {
      const hi =
        mId === 'STACK' ? snap.stats.bestStack
          : mId === 'GOOF' ? snap.stats.bestGoof
            : mId === 'ZEN' ? snap.stats.bestZen
              : snap.stats.bestBengal;
      hiEl.textContent = `HI ${hi}`;
    }
  }
  modeDesc.textContent = snap.mode.desc;
  guideBtnText.textContent = `DEX ${snap.stats.discoveredIds.length}/${PIECE_KINDS.length}`;

  // Active HUD
  hudScore.textContent = String(snap.score);
  hudHeight.textContent = `${snap.heightMeters}m`;
  hudBiome.textContent = snap.biome;
  renderVitals(snap);

  if (Math.abs(snap.windStrength) > 0.14) {
    hudWind.hidden = false;
    hudWind.textContent = snap.windStrength > 0 ? '→ GUST!' : '← GUST!';
  } else {
    hudWind.hidden = true;
  }

  if (snap.combo >= 2) {
    hudCombo.hidden = false;
    hudCombo.textContent = `x${snap.combo}`;
  } else {
    hudCombo.hidden = true;
  }

  controlsHint.hidden = !snap.showControlsHint;

  // Next sprite preview & Catnip meter
  const nextSrc = spriteUrlFor(snap.nextKind);
  if (nextSprite.getAttribute('src') !== nextSrc) {
    nextSprite.setAttribute('src', nextSrc);
    nextSprite.alt = snap.nextKind.displayName;
  }

  const pct = snap.catnipArmed ? 100 : Math.round(snap.catnipCharge * 100);
  nipFill.style.width = `${pct}%`;
  const nipReady = snap.catnipCharge >= 1 || snap.catnipArmed;
  nipBtn.disabled = !nipReady || snap.catnipArmed;
  nipBtn.classList.toggle('ready', nipReady);
  nipBtnLabel.textContent = snap.catnipArmed ? 'ON' : 'NIP';

  // Game Over
  if (isGameOver) {
    goBestBadge.hidden = !snap.isNewBest;
    goTitle.textContent = snap.isTimeUp ? 'TIME UP!' : 'TUMBLED!';
    goTitle.className = snap.isTimeUp ? 'go-title time-up' : 'go-title';
    goScore.textContent = String(snap.score);
    goHeight.textContent = `${snap.heightMeters}m`;
    goStacked.textContent = String(snap.stackedCount);
    goBestLine.textContent = `BEST (${snap.mode.label}): ${Math.max(snap.score, snap.bestForMode)}`;
    goGuideLabel.textContent = `DEX (${snap.stats.discoveredIds.length}/${PIECE_KINDS.length})`;
  }

  if (snap.showGuide && lastDexCount !== snap.stats.discoveredIds.length) {
    lastDexCount = snap.stats.discoveredIds.length;
    renderDex(snap.stats);
  } else if (snap.showGuide && dexGrid.children.length === 0) {
    renderDex(snap.stats);
  }
}

// Button handlers
for (const btn of modeButtons) {
  btn.addEventListener('click', () => engine.selectMode(btn.dataset.mode));
}

document.getElementById('play-btn').addEventListener('click', () => engine.startGame());
document.getElementById('guide-btn').addEventListener('click', () => engine.setGuideOpen(true));
document.getElementById('go-guide-btn').addEventListener('click', () => engine.setGuideOpen(true));
document.getElementById('dex-close-btn').addEventListener('click', () => engine.setGuideOpen(false));
document.getElementById('title-sound-btn').addEventListener('click', () => engine.toggleSound());
document.getElementById('hud-sound-btn').addEventListener('click', () => engine.toggleSound());
document.getElementById('pause-btn').addEventListener('click', () => engine.pauseGame());
document.getElementById('resume-btn').addEventListener('click', () => engine.resumeGame());
document.getElementById('pause-retry-btn').addEventListener('click', () => engine.startGame());
document.getElementById('pause-menu-btn').addEventListener('click', () => engine.returnToTitle());
document.getElementById('go-retry-btn').addEventListener('click', () => engine.startGame());
document.getElementById('go-menu-btn').addEventListener('click', () => engine.returnToTitle());

document.getElementById('flip-btn').addEventListener('click', () => engine.flipCurrentPiece());
document.getElementById('drop-btn').addEventListener('click', () => engine.dropCurrentPiece());
document.getElementById('nip-btn').addEventListener('click', () => engine.activateCatnip());

// Close dex overlay on backdrop click
dexOverlay.addEventListener('click', (e) => {
  if (e.target === dexOverlay) engine.setGuideOpen(false);
});

// Pointer drag-to-aim & quick tap-to-drop on canvas
let activePointerId = null;
let dragTotal = 0;
let lastPointerX = 0;
let lastPointerY = 0;

canvas.addEventListener('pointerdown', (e) => {
  if (engine.screen !== SCREEN_STATE.PLAYING) return;
  audio.unlock();
  activePointerId = e.pointerId;
  canvas.setPointerCapture(e.pointerId);
  dragTotal = 0;
  lastPointerX = e.clientX;
  lastPointerY = e.clientY;
  engine.setCraneTargetX(renderer.screenXToWorldX(e.clientX));
});

canvas.addEventListener('pointermove', (e) => {
  if (engine.screen !== SCREEN_STATE.PLAYING) return;
  if (activePointerId === e.pointerId) {
    dragTotal += Math.abs(e.clientX - lastPointerX) + Math.abs(e.clientY - lastPointerY);
    lastPointerX = e.clientX;
    lastPointerY = e.clientY;
    engine.setCraneTargetX(renderer.screenXToWorldX(e.clientX));
  }
});

canvas.addEventListener('pointerup', (e) => {
  if (activePointerId !== e.pointerId) return;
  activePointerId = null;
  if (engine.screen === SCREEN_STATE.PLAYING && dragTotal < 18) {
    engine.dropCurrentPiece();
  }
});

canvas.addEventListener('pointercancel', () => {
  activePointerId = null;
});

// Keyboard support for desktop players
const keysHeld = new Set();
window.addEventListener('keydown', (e) => {
  if (e.repeat && ['Space', 'Enter', 'ArrowDown', 'ArrowUp', 'KeyR', 'KeyW', 'KeyE', 'KeyN', 'KeyP', 'Escape'].includes(e.code)) {
    return;
  }
  keysHeld.add(e.code);

  if (e.code === 'Escape') {
    if (engine.showGuide) { engine.setGuideOpen(false); return; }
    if (engine.screen === SCREEN_STATE.PLAYING) { engine.pauseGame(); return; }
    if (engine.screen === SCREEN_STATE.PAUSED) { engine.resumeGame(); return; }
  }
  if (e.code === 'KeyP') {
    if (engine.screen === SCREEN_STATE.PLAYING) engine.pauseGame();
    else if (engine.screen === SCREEN_STATE.PAUSED) engine.resumeGame();
  }
  if (engine.screen === SCREEN_STATE.PLAYING && !engine.showGuide) {
    if (e.code === 'Space' || e.code === 'ArrowDown' || e.code === 'Enter') {
      e.preventDefault();
      engine.dropCurrentPiece();
    } else if (e.code === 'KeyR' || e.code === 'ArrowUp' || e.code === 'KeyW') {
      e.preventDefault();
      engine.flipCurrentPiece();
    } else if (e.code === 'KeyE' || e.code === 'KeyN') {
      engine.activateCatnip();
    }
  }
});

window.addEventListener('keyup', (e) => {
  keysHeld.delete(e.code);
});

window.addEventListener('resize', () => renderer.resize());

// Main loop
let lastTs = performance.now();
function loop(ts) {
  const dt = Math.min(0.045, Math.max(0, (ts - lastTs) / 1000));
  lastTs = ts;

  if (engine.screen === SCREEN_STATE.PLAYING) {
    const moveSpeed = 5.4;
    if (keysHeld.has('ArrowLeft') || keysHeld.has('KeyA')) {
      engine.nudgeCrane(-moveSpeed * dt);
    }
    if (keysHeld.has('ArrowRight') || keysHeld.has('KeyD')) {
      engine.nudgeCrane(moveSpeed * dt);
    }
  }

  engine.tick(dt);
  renderer.render(engine);
  requestAnimationFrame(loop);
}

requestAnimationFrame(loop);
