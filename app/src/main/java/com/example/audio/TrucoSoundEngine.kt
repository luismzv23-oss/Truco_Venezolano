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
import kotlin.math.sin
import kotlin.random.Random

enum class TrucoSoundEffect {
    CARD_PLAY,
    CARD_DEAL,
    TRICK_WIN,
    TRICK_LOSE,
    PARDA,
    STONE_SCORE,
    CHANT_CALL,
    CHANT_WANT,
    CHANT_NO_WANT,
    SIGNAL_WINK,
    REACTION_POP,
    TIMER_TICK,
    MATCH_WIN,
    MATCH_LOSE
}

/**
 * Motor de audio sintetizado ligero (PCM local vía AudioTrack).
 * - Cero archivos de audio externos y cero permisos.
 * - Síntesis rápida en segundo plano con liberación segura tras reproducir.
 */
class TrucoSoundEngine {

    @Volatile
    var enabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val cache = HashMap<TrucoSoundEffect, ShortArray>()

    fun play(effect: TrucoSoundEffect) {
        if (!enabled) return
        scope.launch {
            if (!enabled) return@launch
            try {
                val pcm = synchronized(cache) {
                    cache.getOrPut(effect) { synthesize(effect) }
                }
                val bytes = pcm.size * 2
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
                    .setBufferSizeInBytes(bytes)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume(0.75f)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Fail silently on headless devices or interrupted playback
            }
        }
    }

    private fun synthesize(effect: TrucoSoundEffect): ShortArray = when (effect) {
        TrucoSoundEffect.CARD_PLAY -> cardSlap(0.095)
        TrucoSoundEffect.CARD_DEAL -> mergeSequences(
            listOf(
                0.0 to cardSlap(0.055, gain = 0.45),
                0.065 to cardSlap(0.055, gain = 0.55),
                0.13 to cardSlap(0.065, gain = 0.65)
            )
        )
        TrucoSoundEffect.TRICK_WIN -> toneSequence(
            listOf(
                0.0 to ToneSpec(587.3, 620.0, 0.11, 0.38),
                0.09 to ToneSpec(880.0, 880.0, 0.15, 0.42)
            )
        )
        TrucoSoundEffect.TRICK_LOSE -> toneSequence(
            listOf(
                0.0 to ToneSpec(360.0, 260.0, 0.16, 0.35)
            )
        )
        TrucoSoundEffect.PARDA -> toneSequence(
            listOf(
                0.0 to ToneSpec(420.0, 410.0, 0.06, 0.30),
                0.075 to ToneSpec(420.0, 410.0, 0.06, 0.25)
            )
        )
        TrucoSoundEffect.STONE_SCORE -> stoneClack()
        TrucoSoundEffect.CHANT_CALL -> toneSequence(
            listOf(
                0.0 to ToneSpec(440.0, 440.0, 0.08, 0.35),
                0.07 to ToneSpec(554.4, 554.4, 0.09, 0.38),
                0.14 to ToneSpec(659.3, 670.0, 0.16, 0.42)
            )
        )
        TrucoSoundEffect.CHANT_WANT -> toneSequence(
            listOf(
                0.0 to ToneSpec(493.9, 587.3, 0.09, 0.42),
                0.08 to ToneSpec(784.0, 784.0, 0.14, 0.45)
            )
        )
        TrucoSoundEffect.CHANT_NO_WANT -> toneSequence(
            listOf(
                0.0 to ToneSpec(311.1, 220.0, 0.19, 0.38),
                0.12 to ToneSpec(207.7, 174.6, 0.16, 0.30)
            )
        )
        TrucoSoundEffect.SIGNAL_WINK -> toneSequence(
            listOf(
                0.0 to ToneSpec(1046.5, 1318.5, 0.08, 0.22),
                0.065 to ToneSpec(1568.0, 1568.0, 0.07, 0.18)
            )
        )
        TrucoSoundEffect.REACTION_POP -> toneSequence(
            listOf(
                0.0 to ToneSpec(520.0, 760.0, 0.075, 0.26)
            )
        )
        TrucoSoundEffect.TIMER_TICK -> toneSequence(
            listOf(
                0.0 to ToneSpec(980.0, 620.0, 0.04, 0.22)
            )
        )
        TrucoSoundEffect.MATCH_WIN -> toneSequence(
            listOf(
                0.0 to ToneSpec(523.3, 523.3, 0.12, 0.35),
                0.10 to ToneSpec(659.3, 659.3, 0.12, 0.38),
                0.20 to ToneSpec(784.0, 784.0, 0.14, 0.40),
                0.31 to ToneSpec(1046.5, 1046.5, 0.28, 0.45)
            )
        )
        TrucoSoundEffect.MATCH_LOSE -> toneSequence(
            listOf(
                0.0 to ToneSpec(392.0, 392.0, 0.14, 0.32),
                0.13 to ToneSpec(349.2, 349.2, 0.14, 0.30),
                0.26 to ToneSpec(311.1, 261.6, 0.24, 0.32)
            )
        )
    }

    private data class ToneSpec(
        val startFreq: Double,
        val endFreq: Double,
        val durationSec: Double,
        val gain: Double
    )

    private fun cardSlap(durationSec: Double, gain: Double = 0.72): ShortArray {
        val count = (durationSec * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(42)
        var lastNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 42.0)
            // Softened filtered noise + subtle cardboard thump
            val raw = (rng.nextDouble() * 2.0 - 1.0)
            lastNoise = lastNoise * 0.55 + raw * 0.45
            val thump = sin(2.0 * PI * (190.0 - t * 650.0).coerceAtLeast(80.0) * t) * exp(-t * 58.0) * 0.45
            val sample = (lastNoise * 0.65 + thump) * env * gain
            out[i] = toPcm16(sample)
        }
        return out
    }

    private fun stoneClack(): ShortArray {
        val count = (0.095 * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 52.0)
            val body = sin(2.0 * PI * 920.0 * t) * 0.45 +
                sin(2.0 * PI * 1480.0 * t) * 0.28 +
                sin(2.0 * PI * 420.0 * t) * 0.32
            out[i] = toPcm16(body * env * 0.62)
        }
        return out
    }

    private fun toneSequence(specs: List<Pair<Double, ToneSpec>>): ShortArray {
        val totalSec = specs.maxOfOrNull { it.first + it.second.durationSec } ?: 0.1
        val count = (totalSec * sampleRate).toInt().coerceAtLeast(1)
        val mix = DoubleArray(count)
        for ((offsetSec, spec) in specs) {
            val startIdx = (offsetSec * sampleRate).toInt()
            val noteCount = (spec.durationSec * sampleRate).toInt()
            var phase = 0.0
            for (j in 0 until noteCount) {
                val idx = startIdx + j
                if (idx >= count) break
                val progress = j.toDouble() / noteCount.coerceAtLeast(1)
                val freq = spec.startFreq + (spec.endFreq - spec.startFreq) * progress
                phase += 2.0 * PI * freq / sampleRate
                val attack = (j / (sampleRate * 0.008)).coerceAtMost(1.0)
                val decay = exp(-progress * 3.8)
                val wave = sin(phase) * 0.8 + sin(phase * 2.0) * 0.16
                mix[idx] += wave * attack * decay * spec.gain
            }
        }
        return ShortArray(count) { i -> toPcm16(mix[i]) }
    }

    private fun mergeSequences(parts: List<Pair<Double, ShortArray>>): ShortArray {
        val totalLen = parts.maxOfOrNull { (it.first * sampleRate).toInt() + it.second.size } ?: 1
        val mix = DoubleArray(totalLen)
        for ((offsetSec, samples) in parts) {
            val start = (offsetSec * sampleRate).toInt()
            for (i in samples.indices) {
                if (start + i >= totalLen) break
                mix[start + i] += samples[i] / 32767.0
            }
        }
        return ShortArray(totalLen) { i -> toPcm16(mix[i]) }
    }

    private fun toPcm16(value: Double): Short =
        (value.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
}
