package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural synthesizer replicating all 15 sound chime presets
 * from the Study Timer HTML app (including cast-bronze Temple Bell & PA tubular chimes).
 */
class SoundEngine {
    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playPreset(presetId: String) {
        if (presetId.isBlank() || presetId == "none") return
        scope.launch {
            try {
                val durationSec = when (presetId) {
                    "temple_bell" -> 3.3
                    "announcement_chime" -> 2.7
                    "airport_ding_dong" -> 2.3
                    "high_bell" -> 1.6
                    "school_bell" -> 1.2
                    "double_ding" -> 1.2
                    "bright_chime" -> 1.1
                    "gentle_bell" -> 0.9
                    "zen_bowl" -> 1.5
                    "marimba" -> 0.7
                    "crystal" -> 0.85
                    "digital_ping" -> 0.55
                    "lofi_chord" -> 1.15
                    "ascending" -> 0.9
                    else -> 0.9
                }
                val numSamples = (sampleRate * durationSec).toInt()
                val mix = DoubleArray(numSamples)

                when (presetId) {
                    "temple_bell" -> {
                        addBronzeBellStrike(mix, 880.0, 0.0, 2.2, 1.0)
                        addBronzeBellStrike(mix, 880.0, 0.72, 2.5, 0.92)
                    }
                    "announcement_chime" -> {
                        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                        notes.forEachIndexed { idx, freq ->
                            addTubularChime(mix, freq, idx * 0.24, if (idx == 3) 1.9 else 1.15, 0.95)
                        }
                    }
                    "airport_ding_dong" -> {
                        addTubularChime(mix, 783.99, 0.0, 1.3, 1.0)
                        addTubularChime(mix, 659.25, 0.34, 1.85, 1.0)
                    }
                    "high_bell" -> {
                        doubleArrayOf(0.0, 0.42).forEach { off ->
                            addTone(mix, 1567.98, off, 1.05, Wave.SINE, 0.22)
                            addTone(mix, 2349.32, off, 0.72, Wave.SINE, 0.11)
                            addTone(mix, 3135.96, off, 0.55, Wave.TRIANGLE, 0.09)
                            addTone(mix, 4210.0, off, 0.22, Wave.SINE, 0.05)
                        }
                    }
                    "school_bell" -> {
                        doubleArrayOf(0.0, 0.55).forEach { burst ->
                            for (i in 0 until 6) {
                                val t = burst + i * 0.062
                                addTone(mix, 1760.0, t, 0.09, Wave.TRIANGLE, 0.17)
                                addTone(mix, 2217.46, t + 0.015, 0.09, Wave.SINE, 0.14)
                                addTone(mix, 3520.0, t, 0.07, Wave.SINE, 0.07)
                            }
                        }
                    }
                    "double_ding" -> {
                        doubleArrayOf(0.0, 0.28).forEach { off ->
                            addTone(mix, 2093.0, off, 0.85, Wave.SINE, 0.2)
                            addTone(mix, 2637.02, off + 0.02, 0.75, Wave.SINE, 0.14)
                            addTone(mix, 4186.0, off, 0.35, Wave.TRIANGLE, 0.07)
                        }
                    }
                    "bright_chime" -> {
                        doubleArrayOf(1318.51, 1760.0, 2093.0).forEachIndexed { i, f ->
                            val t = i * 0.15
                            addTone(mix, f, t, 0.65, Wave.SINE, 0.2)
                            addTone(mix, f * 2.0, t, 0.35, Wave.TRIANGLE, 0.08)
                        }
                    }
                    "gentle_bell" -> {
                        addTone(mix, 523.25, 0.0, 0.55, Wave.SINE, 0.16)
                        addTone(mix, 659.25, 0.16, 0.65, Wave.SINE, 0.14)
                    }
                    "zen_bowl" -> {
                        addTone(mix, 261.63, 0.0, 1.4, Wave.SINE, 0.2)
                        addTone(mix, 523.25, 0.0, 1.1, Wave.SINE, 0.08)
                        addTone(mix, 784.88, 0.02, 0.9, Wave.SINE, 0.05)
                    }
                    "marimba" -> {
                        addTone(mix, 440.0, 0.0, 0.22, Wave.TRIANGLE, 0.2)
                        addTone(mix, 554.37, 0.11, 0.22, Wave.TRIANGLE, 0.2)
                        addTone(mix, 659.25, 0.22, 0.35, Wave.TRIANGLE, 0.18)
                    }
                    "crystal" -> {
                        doubleArrayOf(783.99, 987.77, 1174.66, 1567.98).forEachIndexed { i, f ->
                            addTone(mix, f, i * 0.09, 0.45, Wave.TRIANGLE, 0.14)
                        }
                    }
                    "digital_ping" -> {
                        addTone(mix, 880.0, 0.0, 0.16, Wave.SINE, 0.16)
                        addTone(mix, 1318.5, 0.14, 0.28, Wave.SINE, 0.15)
                    }
                    "lofi_chord" -> {
                        doubleArrayOf(329.63, 392.0, 493.88, 587.33).forEachIndexed { i, f ->
                            addTone(mix, f, i * 0.04, 0.95, Wave.SINE, 0.11)
                        }
                    }
                    "ascending" -> {
                        doubleArrayOf(587.33, 880.0, 1174.66).forEachIndexed { i, f ->
                            addTone(mix, f, i * 0.14, 0.48, Wave.SINE, 0.18)
                        }
                    }
                    else -> {
                        addTone(mix, 587.33, 0.0, 0.48, Wave.SINE, 0.16)
                    }
                }

                // Soft limiter & convert to 16-bit PCM
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val sample = (mix[i] * 0.85).coerceIn(-0.98, 0.98)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }

                playPcm(pcm)
            } catch (_: Exception) {
                // Ignore audio hardware issues on restricted devices/emulators
            }
        }
    }

    private enum class Wave { SINE, TRIANGLE }

    private fun addTone(
        buffer: DoubleArray,
        freq: Double,
        startOffset: Double,
        duration: Double,
        wave: Wave,
        peakGain: Double,
        attackSec: Double = 0.012
    ) {
        val startIdx = (startOffset * sampleRate).toInt().coerceAtLeast(0)
        val totalSamples = (duration * sampleRate).toInt()
        val endIdx = min(buffer.size, startIdx + totalSamples)
        val attackSamples = max(1, (attackSec * sampleRate).toInt())
        val twoPiF = 2.0 * PI * freq / sampleRate

        for (i in startIdx until endIdx) {
            val local = i - startIdx
            val env = if (local < attackSamples) {
                local.toDouble() / attackSamples
            } else {
                val t = (local - attackSamples).toDouble() / max(1, totalSamples - attackSamples)
                exp(-6.5 * t)
            }
            val raw = when (wave) {
                Wave.SINE -> sin(twoPiF * local)
                Wave.TRIANGLE -> {
                    val phase = (freq * local / sampleRate) % 1.0
                    4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                }
            }
            buffer[i] += raw * peakGain * env
        }
    }

    // Metallic clapper transient bandpass-like burst for authentic bell strikes
    private fun addMetallicStrike(
        buffer: DoubleArray,
        startOffset: Double,
        centerFreq: Double,
        peakGain: Double
    ) {
        val startIdx = (startOffset * sampleRate).toInt().coerceAtLeast(0)
        val len = (0.035 * sampleRate).toInt()
        val endIdx = min(buffer.size, startIdx + len)
        val twoPiF = 2.0 * PI * centerFreq / sampleRate
        val rng = Random(42)

        for (i in startIdx until endIdx) {
            val local = i - startIdx
            val env = exp(-local.toDouble() / (len * 0.22))
            val shimmer = sin(twoPiF * local) * 0.65 + (rng.nextDouble() * 2.0 - 1.0) * 0.35
            buffer[i] += shimmer * peakGain * env
        }
    }

    private fun addBronzeBellStrike(
        buffer: DoubleArray,
        fundamental: Double,
        startOffset: Double,
        decay: Double,
        gainScale: Double
    ) {
        addMetallicStrike(buffer, startOffset, fundamental * 3.8, 0.14 * gainScale)
        val partials = listOf(
            Triple(0.5, 0.11, decay * 1.15),
            Triple(1.0, 0.24, decay),
            Triple(1.0032, 0.16, decay * 0.95),
            Triple(1.192, 0.10, decay * 0.72),
            Triple(1.502, 0.09, decay * 0.65),
            Triple(2.004, 0.15, decay * 0.8),
            Triple(2.758, 0.10, decay * 0.52),
            Triple(3.995, 0.06, decay * 0.35)
        )
        for ((ratio, gain, dur) in partials) {
            addTone(buffer, fundamental * ratio, startOffset, dur, Wave.SINE, gain * gainScale, 0.006)
        }
    }

    private fun addTubularChime(
        buffer: DoubleArray,
        freq: Double,
        startOffset: Double,
        decay: Double,
        gainScale: Double
    ) {
        addMetallicStrike(buffer, startOffset, freq * 3.0, 0.09 * gainScale)
        val partials = listOf(
            Triple(1.0, 0.24, decay),
            Triple(2.0, 0.11, decay * 0.7),
            Triple(2.76, 0.08, decay * 0.45),
            Triple(4.07, 0.04, decay * 0.25)
        )
        for ((ratio, gain, dur) in partials) {
            addTone(buffer, freq * ratio, startOffset, dur, Wave.SINE, gain * gainScale, 0.007)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        val byteLen = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
            .setBufferSizeInBytes(max(byteLen, minBuf))
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        val sleepMs = (pcm.size * 1000L / sampleRate) + 120L
        Thread.sleep(sleepMs)
        track.stop()
        track.release()
    }
}
