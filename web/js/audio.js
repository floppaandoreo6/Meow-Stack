// Pure Web Audio API 8-bit chiptune sound effect synthesizer.
// Zero external audio files needed — matches RetroAudio.kt waveforms and pitch sweeps.

export class RetroAudio {
  constructor(enabled = true) {
    this.enabled = enabled;
    this.ctx = null;
  }

  unlock() {
    if (typeof window === 'undefined') return;
    if (!this.ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return;
      this.ctx = new AC();
    }
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
  }

  _ready() {
    if (!this.enabled) return false;
    this.unlock();
    return Boolean(this.ctx && this.ctx.state === 'running');
  }

  _sweep(startFreq, endFreq, durationSec, vol, type) {
    if (!this._ready()) return;
    const ctx = this.ctx;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(startFreq, now);
    osc.frequency.linearRampToValueAtTime(endFreq, now + durationSec);

    gain.gain.setValueAtTime(vol * 0.45, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + durationSec);

    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + durationSec + 0.01);
  }

  _arpeggio(freqs, noteDur, vol) {
    if (!this._ready()) return;
    const ctx = this.ctx;
    const base = ctx.currentTime;
    freqs.forEach((freq, i) => {
      const t0 = base + i * noteDur;
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'square';
      osc.frequency.setValueAtTime(freq, t0);
      gain.gain.setValueAtTime(vol * 0.28, t0);
      gain.gain.exponentialRampToValueAtTime(0.001, t0 + noteDur * 0.95);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(t0);
      osc.stop(t0 + noteDur);
    });
  }

  playClick() { this._sweep(680, 920, 0.055, 0.22, 'square'); }
  playFlip() { this._sweep(420, 780, 0.08, 0.22, 'triangle'); }
  playDrop() { this._sweep(580, 260, 0.14, 0.24, 'triangle'); }
  playTumble() { this._sweep(490, 110, 0.36, 0.26, 'sawtooth'); }
  playLaser() { this._sweep(1480, 620, 0.11, 0.18, 'square'); }

  playNip() { this._arpeggio([523, 659, 784, 1046, 1318], 0.055, 0.22); }
  playMilestone() { this._arpeggio([523, 659, 784, 1046], 0.085, 0.24); }
  playPurrfect() { this._arpeggio([587, 880, 1174], 0.065, 0.25); }
  playNyan() { this._arpeggio([659, 740, 880, 988, 1175, 1319, 1480, 1760], 0.055, 0.25); }

  playLand(combo = 0) {
    if (!this._ready()) return;
    const pitchMult = combo <= 1 ? 1 : 1 + Math.min(combo, 8) * 0.07;
    const ctx = this.ctx;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'triangle';
    osc.frequency.setValueAtTime(190 * pitchMult, now);
    osc.frequency.linearRampToValueAtTime(289 * pitchMult, now + 0.05);
    osc.frequency.linearRampToValueAtTime(190 * pitchMult, now + 0.11);
    gain.gain.setValueAtTime(0.16, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.11);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + 0.12);
  }

  playBoing() {
    if (!this._ready()) return;
    const ctx = this.ctx;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const lfo = ctx.createOscillator();
    const lfoGain = ctx.createGain();
    const gain = ctx.createGain();

    osc.type = 'sine';
    osc.frequency.setValueAtTime(240, now);
    osc.frequency.linearRampToValueAtTime(500, now + 0.28);

    lfo.type = 'sine';
    lfo.frequency.setValueAtTime(6.5, now);
    lfoGain.gain.setValueAtTime(110, now);
    lfoGain.gain.exponentialRampToValueAtTime(1, now + 0.28);

    gain.gain.setValueAtTime(0.16, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.28);

    lfo.connect(lfoGain);
    lfoGain.connect(osc.frequency);
    osc.connect(gain);
    gain.connect(ctx.destination);

    lfo.start(now);
    osc.start(now);
    lfo.stop(now + 0.29);
    osc.stop(now + 0.29);
  }
}
