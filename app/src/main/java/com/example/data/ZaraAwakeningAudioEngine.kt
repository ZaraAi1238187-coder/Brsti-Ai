package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * High-graphics real-time PCM audio synthesizer for Zara Ai's cosmic awakening:
 * - Soft continuous cosmic ambient pad + gentle shimmering chimes playing beneath voice
 * - Orb touch resonant swell, neural constellation crystalline bloom, feature icon pops,
 *   implosion suction whoosh, and triumphant welcome chord.
 */
class ZaraAwakeningAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambientJob: Job? = null
    private var ambientTrack: AudioTrack? = null

    @Volatile
    var muted: Boolean = false
        set(value) {
            field = value
            if (value) {
                stopCosmicAmbientPad()
            }
        }

    private val sampleRate = 22050

    fun startCosmicAmbientPad() {
        if (muted || ambientJob?.isActive == true) return
        ambientJob = scope.launch {
            val loopSeconds = 8
            val totalSamples = sampleRate * loopSeconds
            val pcm = ShortArray(totalSamples)
            // Warm dreamy Cmaj9 / Am9 cosmic chord drone with soft bell harmonics
            val freqs = doubleArrayOf(130.81, 196.00, 246.94, 293.66, 329.63, 392.00)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val breath = 0.65 + 0.35 * sin(2.0 * PI * (t / loopSeconds.toDouble()))
                var mix = 0.0
                freqs.forEachIndexed { idx, f ->
                    val detune = 1.0 + (idx - 2.5) * 0.0012
                    val slowMod = 0.75 + 0.25 * sin(2.0 * PI * (0.25 + idx * 0.11) * t)
                    mix += sin(2.0 * PI * f * detune * t) * slowMod * (0.042 / (1.0 + idx * 0.2))
                }
                // Delicate periodic stardust sparkle bell inside the ambient loop
                val bellTimes = doubleArrayOf(1.2, 3.6, 5.8)
                val bellFreqs = doubleArrayOf(1046.50, 1318.51, 987.77)
                for (b in bellTimes.indices) {
                    val dt = t - bellTimes[b]
                    if (dt >= 0.0 && dt < 1.6) {
                        val env = exp(-dt * 3.6) * (1.0 - exp(-dt * 60.0))
                        mix += sin(2.0 * PI * bellFreqs[b] * dt) * env * 0.028
                    }
                }
                val sample = (mix * breath).coerceIn(-0.45, 0.45)
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            ambientTrack = track
            try {
                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, totalSamples, -1)
                if (!muted && isActive) {
                    track.play()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stopCosmicAmbientPad() {
        ambientJob?.cancel()
        ambientJob = null
        val t = ambientTrack
        ambientTrack = null
        try {
            t?.stop()
        } catch (_: Exception) {
        }
        try {
            t?.release()
        } catch (_: Exception) {
        }
    }

    fun playOrbTouchSwell() {
        if (muted) return
        scope.launch {
            playSynthesized(durationMs = 1100) { t, dur ->
                val env = sin(PI * (t / dur)).toFloat() * exp(-t * 1.15).toFloat()
                val freq = 174.0 + 360.0 * (t / dur)
                val base = sin(2.0 * PI * freq * t)
                val harmonic = 0.5 * sin(2.0 * PI * (freq * 1.5) * t)
                val shimmer = 0.3 * sin(2.0 * PI * 987.77 * t) * exp(-t * 3.5)
                ((base + harmonic + shimmer) * env * 0.24).toFloat()
            }
        }
    }

    fun playConstellationBloom() {
        if (muted) return
        scope.launch {
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1318.50)
            playSynthesized(durationMs = 1550) { t, dur ->
                var sample = 0.0
                for (i in notes.indices) {
                    val start = i * 0.17
                    if (t >= start) {
                        val dt = t - start
                        val env = exp(-dt * 3.2) * (1.0 - exp(-dt * 60.0))
                        sample += sin(2.0 * PI * notes[i] * dt) * env * 0.16
                    }
                }
                val pad = sin(2.0 * PI * 261.63 * t) * sin(PI * (t / dur)) * 0.10
                (sample + pad).toFloat()
            }
        }
    }

    fun playFeatureIconPop(index: Int) {
        if (muted) return
        scope.launch {
            val scale = doubleArrayOf(587.33, 659.25, 739.99, 783.99, 880.0, 987.77, 1174.66)
            val freq = scale[index % scale.size]
            playSynthesized(durationMs = 280) { t, _ ->
                val env = exp(-t * 13.0) * (1.0 - exp(-t * 120.0))
                val tone = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 2.0 * t)
                (tone * env * 0.20).toFloat()
            }
        }
    }

    fun playCollapseWhoosh() {
        if (muted) return
        scope.launch {
            playSynthesized(durationMs = 760) { t, dur ->
                val p = t / dur
                val env = sin(PI * p)
                val sweepFreq = 640.0 * (1.0 - 0.74 * p) + 135.0
                val wave = sin(2.0 * PI * sweepFreq * t) + 0.4 * sin(2.0 * PI * (sweepFreq * 0.5) * t)
                (wave * env * 0.24).toFloat()
            }
        }
    }

    fun playIdentityChord() {
        if (muted) return
        scope.launch {
            playSynthesized(durationMs = 1250) { t, dur ->
                val env = (1.0 - exp(-t * 16.0)) * exp(-t * 1.9) * sin(PI * (t / dur)).coerceAtLeast(0.0)
                val c4 = sin(2.0 * PI * 261.63 * t)
                val e4 = sin(2.0 * PI * 329.63 * t)
                val g4 = sin(2.0 * PI * 392.00 * t)
                val b4 = sin(2.0 * PI * 493.88 * t) * 0.75
                val d5 = sin(2.0 * PI * 587.33 * t) * 0.55
                ((c4 + e4 + g4 + b4 + d5) * 0.12 * env).toFloat()
            }
        }
    }

    private fun playSynthesized(durationMs: Int, generator: (tSec: Double, totalSec: Double) -> Float) {
        val totalSamples = (sampleRate * durationMs) / 1000
        if (totalSamples <= 0) return
        val totalSec = durationMs / 1000.0
        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val v = generator(t, totalSec).coerceIn(-0.95f, 0.95f)
            pcm[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
        } catch (_: Exception) {
            return
        }

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 60L)
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopCosmicAmbientPad()
        scope.cancel()
    }
}
