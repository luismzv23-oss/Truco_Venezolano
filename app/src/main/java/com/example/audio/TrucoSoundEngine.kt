package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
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
 * Motor de audio sintetizado de baja latencia basado en SoundPool + archivos WAV locales (PCM 16-bit mono 22.05 kHz).
 * - Sin archivos externos ni permisos adicionales.
 * - Pre-carga garantizada con cola de reproducción pendiente si el efecto aún está terminando de cargar.
 * - Detección de volumen multimedia en 0 para avisar al usuario en pruebas de sonido.
 */
class TrucoSoundEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val released = AtomicBoolean(false)

    private val soundIds = ConcurrentHashMap<TrucoSoundEffect, Int>()
    private val idToEffect = ConcurrentHashMap<Int, TrucoSoundEffect>()
    private val loadedEffects = ConcurrentHashMap.newKeySet<TrucoSoundEffect>()
    private val pendingPlays = ConcurrentHashMap<TrucoSoundEffect, Long>()

    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
            .apply {
                setOnLoadCompleteListener { pool, sampleId, status ->
                    if (released.get()) return@setOnLoadCompleteListener
                    val effect = idToEffect[sampleId] ?: return@setOnLoadCompleteListener
                    if (status == 0) {
                        loadedEffects.add(effect)
                        val queuedAt = pendingPlays.remove(effect)
                        if (queuedAt != null && enabled && System.currentTimeMillis() - queuedAt < 1800L) {
                            runCatching { pool.play(sampleId, 0.92f, 0.92f, 1, 0, 1.0f) }
                        }
                    } else {
                        Log.w(TAG, "SoundPool failed to load $effect (status=$status)")
                    }
                }
            }
    }.onFailure {
        Log.e(TAG, "Unable to initialize SoundPool", it)
    }.getOrNull()

    init {
        preloadAllAsync()
    }

    private fun preloadAllAsync() {
        val pool = soundPool ?: return
        scope.launch {
            if (released.get()) return@launch
            val dir = File(appContext.cacheDir, SFX_CACHE_DIR).apply { mkdirs() }
            for (effect in TrucoSoundEffect.entries) {
                if (released.get()) return@launch
                runCatching {
                    val wavFile = File(dir, "${effect.name.lowercase()}_v2.wav")
                    if (!wavFile.exists() || wavFile.length() <= WAV_HEADER_SIZE) {
                        val pcm = synthesize(effect)
                        writeWavFile(wavFile, pcm, sampleRate)
                    }
                    val id = pool.load(wavFile.absolutePath, 1)
                    if (id > 0) {
                        soundIds[effect] = id
                        idToEffect[id] = effect
                    }
                }.onFailure {
                    Log.w(TAG, "Failed preparing SFX $effect", it)
                }
            }
        }
    }

    fun isMediaVolumeZero(): Boolean {
        val mgr = audioManager ?: return false
        return runCatching { mgr.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0 }.getOrDefault(false)
    }

    fun play(effect: TrucoSoundEffect, volume: Float = 0.92f) {
        if (!enabled || released.get()) return
        val pool = soundPool ?: return
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        val id = soundIds[effect]
        if (id != null && effect in loadedEffects) {
            runCatching { pool.play(id, safeVol, safeVol, 1, 0, 1.0f) }
        } else {
            pendingPlays[effect] = System.currentTimeMillis()
            // In case preload wasn't finished for this effect yet, ensure cache generation continues
            if (id == null) {
                scope.launch {
                    if (released.get() || soundIds.containsKey(effect)) return@launch
                    val dir = File(appContext.cacheDir, SFX_CACHE_DIR).apply { mkdirs() }
                    val wavFile = File(dir, "${effect.name.lowercase()}_v2.wav")
                    runCatching {
                        if (!wavFile.exists() || wavFile.length() <= WAV_HEADER_SIZE) {
                            writeWavFile(wavFile, synthesize(effect), sampleRate)
                        }
                        val loadedId = pool.load(wavFile.absolutePath, 1)
                        if (loadedId > 0) {
                            soundIds[effect] = loadedId
                            idToEffect[loadedId] = effect
                        }
                    }
                }
            }
        }
    }

    /**
     * Reproduce una secuencia corta de prueba (carta, piedra y canto).
     * Retorna false si el volumen multimedia del dispositivo está en 0.
     */
    fun playTestSequence(): Boolean {
        if (released.get()) return false
        val hasVolume = !isMediaVolumeZero()
        val prevEnabled = enabled
        enabled = true
        scope.launch {
            play(TrucoSoundEffect.CARD_PLAY, 1.0f)
            delay(180L)
            play(TrucoSoundEffect.STONE_SCORE, 1.0f)
            delay(200L)
            play(TrucoSoundEffect.CHANT_CALL, 1.0f)
            delay(450L)
            enabled = prevEnabled
        }
        return hasVolume
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        pendingPlays.clear()
        loadedEffects.clear()
        soundIds.clear()
        idToEffect.clear()
        runCatching { soundPool?.release() }
        scope.cancel()
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRateHz: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(WAV_HEADER_SIZE + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF header
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(36 + dataSize)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())
        // fmt chunk
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16) // Subchunk1Size for PCM
        buffer.putShort(1) // AudioFormat = PCM
        buffer.putShort(1) // NumChannels = Mono
        buffer.putInt(sampleRateHz)
        buffer.putInt(sampleRateHz * 2) // ByteRate
        buffer.putShort(2) // BlockAlign
        buffer.putShort(16) // BitsPerSample
        // data chunk
        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(dataSize)
        for (sample in pcm) {
            buffer.putShort(sample)
        }
        FileOutputStream(file).use { out ->
            out.write(buffer.array())
            out.flush()
        }
    }

    private fun synthesize(effect: TrucoSoundEffect): ShortArray = when (effect) {
        TrucoSoundEffect.CARD_PLAY -> cardSlap(0.11, gain = 0.85)
        TrucoSoundEffect.CARD_DEAL -> mergeSequences(
            listOf(
                0.0 to cardSlap(0.06, gain = 0.55),
                0.075 to cardSlap(0.06, gain = 0.65),
                0.15 to cardSlap(0.07, gain = 0.78)
            )
        )
        TrucoSoundEffect.TRICK_WIN -> toneSequence(
            listOf(
                0.0 to ToneSpec(587.3, 622.2, 0.12, 0.45),
                0.095 to ToneSpec(880.0, 880.0, 0.18, 0.52)
            )
        )
        TrucoSoundEffect.TRICK_LOSE -> toneSequence(
            listOf(
                0.0 to ToneSpec(360.0, 240.0, 0.20, 0.42)
            )
        )
        TrucoSoundEffect.PARDA -> toneSequence(
            listOf(
                0.0 to ToneSpec(440.0, 420.0, 0.08, 0.36),
                0.09 to ToneSpec(440.0, 420.0, 0.08, 0.32)
            )
        )
        TrucoSoundEffect.STONE_SCORE -> stoneClack()
        TrucoSoundEffect.CHANT_CALL -> toneSequence(
            listOf(
                0.0 to ToneSpec(440.0, 440.0, 0.09, 0.44),
                0.075 to ToneSpec(554.4, 554.4, 0.10, 0.48),
                0.15 to ToneSpec(659.3, 675.0, 0.20, 0.52)
            )
        )
        TrucoSoundEffect.CHANT_WANT -> toneSequence(
            listOf(
                0.0 to ToneSpec(493.9, 587.3, 0.10, 0.50),
                0.085 to ToneSpec(784.0, 784.0, 0.17, 0.54)
            )
        )
        TrucoSoundEffect.CHANT_NO_WANT -> toneSequence(
            listOf(
                0.0 to ToneSpec(329.6, 220.0, 0.21, 0.45),
                0.13 to ToneSpec(207.7, 174.6, 0.18, 0.36)
            )
        )
        TrucoSoundEffect.SIGNAL_WINK -> toneSequence(
            listOf(
                0.0 to ToneSpec(1046.5, 1318.5, 0.09, 0.32),
                0.07 to ToneSpec(1568.0, 1568.0, 0.09, 0.28)
            )
        )
        TrucoSoundEffect.REACTION_POP -> toneSequence(
            listOf(
                0.0 to ToneSpec(520.0, 790.0, 0.095, 0.36)
            )
        )
        TrucoSoundEffect.TIMER_TICK -> toneSequence(
            listOf(
                0.0 to ToneSpec(1020.0, 660.0, 0.065, 0.34)
            )
        )
        TrucoSoundEffect.MATCH_WIN -> toneSequence(
            listOf(
                0.0 to ToneSpec(523.3, 523.3, 0.13, 0.42),
                0.11 to ToneSpec(659.3, 659.3, 0.13, 0.46),
                0.22 to ToneSpec(784.0, 784.0, 0.15, 0.48),
                0.34 to ToneSpec(1046.5, 1046.5, 0.32, 0.54)
            )
        )
        TrucoSoundEffect.MATCH_LOSE -> toneSequence(
            listOf(
                0.0 to ToneSpec(392.0, 392.0, 0.15, 0.38),
                0.14 to ToneSpec(349.2, 349.2, 0.15, 0.36),
                0.28 to ToneSpec(311.1, 261.6, 0.28, 0.38)
            )
        )
    }

    private data class ToneSpec(
        val startFreq: Double,
        val endFreq: Double,
        val durationSec: Double,
        val gain: Double
    )

    private fun cardSlap(durationSec: Double, gain: Double = 0.85): ShortArray {
        val count = (durationSec * sampleRate).toInt().coerceAtLeast(1024)
        val out = ShortArray(count)
        val rng = Random(42)
        var lastNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 36.0)
            val raw = (rng.nextDouble() * 2.0 - 1.0)
            lastNoise = lastNoise * 0.52 + raw * 0.48
            val thump = sin(2.0 * PI * (210.0 - t * 650.0).coerceAtLeast(85.0) * t) * exp(-t * 50.0) * 0.55
            val sample = (lastNoise * 0.72 + thump) * env * gain
            out[i] = toPcm16(sample)
        }
        return out
    }

    private fun stoneClack(): ShortArray {
        val count = (0.12 * sampleRate).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 42.0)
            val body = sin(2.0 * PI * 920.0 * t) * 0.48 +
                sin(2.0 * PI * 1480.0 * t) * 0.30 +
                sin(2.0 * PI * 420.0 * t) * 0.36
            out[i] = toPcm16(body * env * 0.78)
        }
        return out
    }

    private fun toneSequence(specs: List<Pair<Double, ToneSpec>>): ShortArray {
        val totalSec = specs.maxOfOrNull { it.first + it.second.durationSec } ?: 0.1
        val count = (totalSec * sampleRate).toInt().coerceAtLeast(1024)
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
                val decay = exp(-progress * 3.4)
                val wave = sin(phase) * 0.82 + sin(phase * 2.0) * 0.18
                mix[idx] += wave * attack * decay * spec.gain
            }
        }
        return ShortArray(count) { i -> toPcm16(mix[i]) }
    }

    private fun mergeSequences(parts: List<Pair<Double, ShortArray>>): ShortArray {
        val totalLen = (parts.maxOfOrNull { (it.first * sampleRate).toInt() + it.second.size } ?: 1024).coerceAtLeast(1024)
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

    companion object {
        private const val TAG = "TrucoSoundEngine"
        private const val SFX_CACHE_DIR = "truco_sfx"
        private const val WAV_HEADER_SIZE = 44
    }
}
