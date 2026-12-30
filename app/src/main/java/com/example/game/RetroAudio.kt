package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure-Kotlin 8-bit chiptune sound effect synthesizer.
 * Zero external audio assets needed — builds crisp retro square/triangle/sine PCM buffers.
 */
class RetroAudio {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    private val clickPcm by lazy {
        synthSweep(startFreq = 680f, endFreq = 920f, durationSec = 0.055f, vol = 0.22f, wave = Wave.SQUARE)
    }
    private val flipPcm by lazy {
        synthSweep(startFreq = 420f, endFreq = 780f, durationSec = 0.08f, vol = 0.22f, wave = Wave.TRIANGLE)
    }
    private val dropPcm by lazy {
        synthSweep(startFreq = 580f, endFreq = 260f, durationSec = 0.14f, vol = 0.24f, wave = Wave.TRIANGLE)
    }
    private val boingPcm by lazy {
        synthBoing()
    }
    private val tumblePcm by lazy {
        synthSweep(startFreq = 490f, endFreq = 110f, durationSec = 0.36f, vol = 0.26f, wave = Wave.SAWTOOTH)
    }
    private val nipPcm by lazy {
        synthArpeggio(listOf(523f, 659f, 784f, 1046f, 1318f), noteDur = 0.055f, vol = 0.22f)
    }
    private val milestonePcm by lazy {
        synthArpeggio(listOf(523f, 659f, 784f, 1046f), noteDur = 0.085f, vol = 0.24f)
    }
    private val purrfectPcm by lazy {
        synthArpeggio(listOf(587f, 880f, 1174f), noteDur = 0.065f, vol = 0.25f)
    }
    private val laserPcm by lazy {
        synthSweep(startFreq = 1480f, endFreq = 620f, durationSec = 0.11f, vol = 0.18f, wave = Wave.SQUARE)
    }
    private val landBasePcm by lazy {
        synthLand(1.0f)
    }
    private val nyanPcm by lazy {
        synthArpeggio(
            listOf(659f, 740f, 880f, 988f, 1175f, 1319f, 1480f, 1760f),
            noteDur = 0.055f,
            vol = 0.25f
        )
    }

    private enum class Wave { SINE, SQUARE, TRIANGLE, SAWTOOTH }

    fun playClick() = play(clickPcm)
    fun playFlip() = play(flipPcm)
    fun playDrop() = play(dropPcm)
    fun playBoing() = play(boingPcm)
    fun playTumble() = play(tumblePcm)
    fun playNip() = play(nipPcm)
    fun playMilestone() = play(milestonePcm)
    fun playPurrfect() = play(purrfectPcm)
    fun playLaser() = play(laserPcm)
    fun playNyan() = play(nyanPcm)

    fun playLand(combo: Int = 0) {
        if (!enabled) return
        if (combo <= 1) {
            play(landBasePcm)
        } else {
            val pitch = (1f + minOf(combo, 8) * 0.07f)
            scope.launch { playSync(synthLand(pitch)) }
        }
    }

    private fun play(pcm: ShortArray) {
        if (!enabled) return
        scope.launch { playSync(pcm) }
    }

    private fun playSync(pcm: ShortArray) {
        if (!enabled || pcm.isEmpty()) return
        try {
            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio unavailable in headless / Robolectric environments
        }
    }

    private fun synthLand(pitchMult: Float): ShortArray {
        val dur = 0.11f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = (190f + if (t < 0.45f) t * 220f else (1f - t) * 140f) * pitchMult
            phase += freq / sampleRate
            val env = (1f - t) * (1f - t)
            val s = sample(Wave.TRIANGLE, phase) * 0.65f + sample(Wave.SINE, phase * 1.5) * 0.35f
            out[i] = (s * env * 0.25f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBoing(): ShortArray {
        val dur = 0.28f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val wob = sin(t * 2.0 * PI * 6.5).toFloat() * 140f * (1f - t)
            val freq = 240f + t * 260f + wob
            phase += freq / sampleRate
            val env = (1f - t)
            out[i] = (sample(Wave.SINE, phase) * env * 0.28f * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSweep(
        startFreq: Float,
        endFreq: Float,
        durationSec: Float,
        vol: Float,
        wave: Wave
    ): ShortArray {
        val n = (sampleRate * durationSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = startFreq + (endFreq - startFreq) * t
            phase += freq / sampleRate
            val env = (1f - t * t)
            out[i] = (sample(wave, phase) * env * vol * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(freqs: List<Float>, noteDur: Float, vol: Float): ShortArray {
        val perNote = (sampleRate * noteDur).toInt()
        val out = ShortArray(perNote * freqs.size)
        var phase = 0.0
        freqs.forEachIndexed { idx, freq ->
            val start = idx * perNote
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                phase += freq / sampleRate
                val env = (1f - t * 0.7f)
                out[start + i] = (sample(Wave.SQUARE, phase) * env * vol * 0.55f * Short.MAX_VALUE)
                    .toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun sample(wave: Wave, phase: Double): Float {
        val f = (phase - phase.toInt().toDouble()).let { if (it < 0) it + 1.0 else it }
        return when (wave) {
            Wave.SINE -> sin(f * 2.0 * PI).toFloat()
            Wave.SQUARE -> if (f < 0.5) 1f else -1f
            Wave.TRIANGLE -> (1.0 - 4.0 * kotlin.math.abs(f - 0.5)).toFloat()
            Wave.SAWTOOTH -> (2.0 * f - 1.0).toFloat()
        }
    }
}
