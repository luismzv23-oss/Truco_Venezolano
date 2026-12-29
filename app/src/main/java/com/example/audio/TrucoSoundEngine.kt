package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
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
import kotlin.math.abs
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
 * Motor de audio de cartas físicas sobre paño y madera (SoundPool + WAV locales PCM 16-bit 44.1 kHz).
 * Todos los efectos se construyen con acústica de cartulina, fricción sobre paño, barajado riffle,
 * golpes de mesa y chasquido de piedras — sin tonos electrónicos ni pitidos.
 */
class TrucoSoundEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var ambienceEnabled: Boolean = true

    private val appContext = context.applicationContext
    private val sampleRate = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val released = AtomicBoolean(false)

    private val soundIds = ConcurrentHashMap<TrucoSoundEffect, Int>()
    private val idToEffect = ConcurrentHashMap<Int, TrucoSoundEffect>()
    private val loadedEffects = ConcurrentHashMap.newKeySet<TrucoSoundEffect>()
    private val pendingPlays = ConcurrentHashMap<TrucoSoundEffect, Long>()
    private var ambiencePlayer: MediaPlayer? = null
    private val ambienceDesired = AtomicBoolean(false)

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
                            runCatching { pool.play(sampleId, 0.96f, 0.96f, 1, 0, 1.0f) }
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
            // Clean old versions so only crisp card WAV files remain in cache
            dir.listFiles()?.forEach { f ->
                if (!f.name.endsWith(WAV_VERSION_SUFFIX)) {
                    runCatching { f.delete() }
                }
            }
            for (effect in TrucoSoundEffect.entries) {
                if (released.get()) return@launch
                runCatching {
                    val wavFile = File(dir, "${effect.name.lowercase()}$WAV_VERSION_SUFFIX")
                    if (!wavFile.exists() || wavFile.length() <= WAV_HEADER_SIZE) {
                        writeWavFile(wavFile, normalize(synthesize(effect), targetPeak = 0.92), sampleRate)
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

    fun play(effect: TrucoSoundEffect, volume: Float = 0.96f) {
        if (!enabled || released.get()) return
        val pool = soundPool ?: return
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        val rate = naturalPlaybackRate(effect)
        val id = soundIds[effect]
        if (id != null && effect in loadedEffects) {
            runCatching { pool.play(id, safeVol, safeVol, 1, 0, rate) }
        } else {
            pendingPlays[effect] = System.currentTimeMillis()
            if (id == null) {
                scope.launch {
                    if (released.get() || soundIds.containsKey(effect)) return@launch
                    val dir = File(appContext.cacheDir, SFX_CACHE_DIR).apply { mkdirs() }
                    val wavFile = File(dir, "${effect.name.lowercase()}$WAV_VERSION_SUFFIX")
                    runCatching {
                        if (!wavFile.exists() || wavFile.length() <= WAV_HEADER_SIZE) {
                            writeWavFile(wavFile, normalize(synthesize(effect), targetPeak = 0.92), sampleRate)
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
     * Inicia o pausa suavemente el sonido ambiental de cantina/patio (sin pitidos ni estática dura).
     */
    fun updateAmbienceState(shouldPlay: Boolean) {
        ambienceDesired.set(shouldPlay)
        if (released.get()) return
        if (!shouldPlay || !enabled || !ambienceEnabled) {
            runCatching {
                ambiencePlayer?.let { mp ->
                    if (mp.isPlaying) mp.pause()
                }
            }
            return
        }
        scope.launch {
            if (released.get() || !ambienceDesired.get() || !enabled || !ambienceEnabled) return@launch
            val dir = File(appContext.cacheDir, SFX_CACHE_DIR).apply { mkdirs() }
            val ambFile = File(dir, "ambience_bed$WAV_VERSION_SUFFIX")
            if (!ambFile.exists() || ambFile.length() <= WAV_HEADER_SIZE) {
                runCatching {
                    writeWavFile(ambFile, normalize(synthesizeAmbienceBed(), targetPeak = 0.38), 22050)
                }.onFailure {
                    Log.w(TAG, "Failed generating ambience bed", it)
                    return@launch
                }
            }
            synchronized(this@TrucoSoundEngine) {
                if (released.get() || !ambienceDesired.get() || !enabled || !ambienceEnabled) return@synchronized
                runCatching {
                    val player = ambiencePlayer ?: MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(ambFile.absolutePath)
                        isLooping = true
                        setVolume(0.11f, 0.11f)
                        prepare()
                    }.also { ambiencePlayer = it }
                    if (!player.isPlaying) {
                        player.start()
                    }
                }.onFailure {
                    Log.w(TAG, "Unable to play ambience bed", it)
                }
            }
        }
    }

    private fun naturalPlaybackRate(effect: TrucoSoundEffect): Float = when (effect) {
        TrucoSoundEffect.CARD_PLAY -> 0.93f + Random.nextFloat() * 0.14f
        TrucoSoundEffect.CARD_DEAL -> 0.95f + Random.nextFloat() * 0.10f
        TrucoSoundEffect.STONE_SCORE -> 0.94f + Random.nextFloat() * 0.12f
        TrucoSoundEffect.CHANT_CALL, TrucoSoundEffect.CHANT_WANT -> 0.96f + Random.nextFloat() * 0.08f
        else -> 1.0f
    }

    /**
     * Prueba acústica real de cartas: reparto rápido, golpe de carta en paño y toque de Truco en mesa.
     */
    fun playTestSequence(): Boolean {
        if (released.get()) return false
        val hasVolume = !isMediaVolumeZero()
        val prevEnabled = enabled
        enabled = true
        scope.launch {
            play(TrucoSoundEffect.CARD_DEAL, 1.0f)
            delay(460L)
            play(TrucoSoundEffect.CARD_PLAY, 1.0f)
            delay(240L)
            play(TrucoSoundEffect.CHANT_CALL, 1.0f)
            delay(500L)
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
        synchronized(this) {
            runCatching { ambiencePlayer?.stop() }
            runCatching { ambiencePlayer?.release() }
            ambiencePlayer = null
        }
        runCatching { soundPool?.release() }
        scope.cancel()
    }

    private fun synthesize(effect: TrucoSoundEffect): DoubleArray = when (effect) {
        // Golpe limpio de carta lanzada sobre el paño
        TrucoSoundEffect.CARD_PLAY -> cardSnapOnFelt(seed = 101, intensity = 1.0, slideMs = 45.0, woodWeight = 0.55)

        // Barajado/reparto rápido de cartas (ráfaga de cartulina + deslizamientos)
        TrucoSoundEffect.CARD_DEAL -> mix(
            0.000 to cardFlick(seed = 11, intensity = 0.72),
            0.068 to cardFlick(seed = 22, intensity = 0.80),
            0.132 to cardSlide(seed = 33, durationSec = 0.085, brightness = 0.65, gain = 0.58),
            0.185 to cardFlick(seed = 44, intensity = 0.86),
            0.255 to cardSnapOnFelt(seed = 55, intensity = 0.78, slideMs = 35.0, woodWeight = 0.30),
            0.335 to cardSnapOnFelt(seed = 66, intensity = 0.92, slideMs = 40.0, woodWeight = 0.35)
        )

        // Recoger baza ganada: barrido sobre el paño + doble acomodo del mazo
        TrucoSoundEffect.TRICK_WIN -> mix(
            0.000 to cardSlide(seed = 71, durationSec = 0.145, brightness = 0.72, gain = 0.72),
            0.105 to cardSlide(seed = 72, durationSec = 0.095, brightness = 0.58, gain = 0.65),
            0.185 to deckTap(seed = 73, intensity = 0.85, resonanceHz = 210.0),
            0.255 to deckTap(seed = 74, intensity = 0.95, resonanceHz = 240.0)
        )

        // Baza perdida: carta recogida suave boca abajo
        TrucoSoundEffect.TRICK_LOSE -> mix(
            0.000 to cardSlide(seed = 81, durationSec = 0.140, brightness = 0.38, gain = 0.60),
            0.115 to cardSnapOnFelt(seed = 82, intensity = 0.55, slideMs = 28.0, woodWeight = 0.25)
        )

        // Parda: dos cartas golpeando plano sobre la mesa
        TrucoSoundEffect.PARDA -> mix(
            0.000 to cardSnapOnFelt(seed = 91, intensity = 0.76, slideMs = 22.0, woodWeight = 0.42),
            0.095 to cardSnapOnFelt(seed = 92, intensity = 0.68, slideMs = 22.0, woodWeight = 0.36)
        )

        // Piedra anotada: chasquido seco de piedra/ficha sobre madera
        TrucoSoundEffect.STONE_SCORE -> mix(
            0.000 to stoneClick(seed = 121, pitchA = 1420.0, pitchB = 2280.0, gain = 0.95),
            0.052 to stoneClick(seed = 122, pitchA = 1180.0, pitchB = 1940.0, gain = 0.62)
        )

        // Canto (Truco / Envido / Flor): doble golpe de carta en la mesa + chasquido firme
        TrucoSoundEffect.CHANT_CALL -> mix(
            0.000 to tableKnock(seed = 131, freqHz = 165.0, gain = 0.85),
            0.105 to tableKnock(seed = 132, freqHz = 185.0, gain = 0.95),
            0.112 to cardFlick(seed = 133, intensity = 0.80)
        )

        // ¡Quiero!: golpe seco firme de carta/puño sobre la mesa de madera
        TrucoSoundEffect.CHANT_WANT -> mix(
            0.000 to cardSnapOnFelt(seed = 141, intensity = 1.0, slideMs = 30.0, woodWeight = 0.85),
            0.006 to tableKnock(seed = 142, freqHz = 145.0, gain = 1.0)
        )

        // No quiero / Al mazo: deslizamiento de las tres cartas al mazo
        TrucoSoundEffect.CHANT_NO_WANT -> mix(
            0.000 to cardSlide(seed = 151, durationSec = 0.175, brightness = 0.42, gain = 0.72),
            0.080 to cardSlide(seed = 152, durationSec = 0.145, brightness = 0.34, gain = 0.65),
            0.195 to deckTap(seed = 153, intensity = 0.60, resonanceHz = 165.0)
        )

        // Seña: toque sutil en la esquina de la carta
        TrucoSoundEffect.SIGNAL_WINK -> mix(
            0.000 to cardCornerTick(seed = 161, intensity = 0.78),
            0.075 to cardCornerTick(seed = 162, intensity = 0.62)
        )

        // Reacción rápida: ligero chasquido de cartulina
        TrucoSoundEffect.REACTION_POP -> cardFlick(seed = 171, intensity = 0.74)

        // Tic del reloj: golpe seco del borde de una carta sobre madera
        TrucoSoundEffect.TIMER_TICK -> cardCornerTick(seed = 181, intensity = 0.66)

        // Victoria: barajado riffle de celebración + cascada limpia + golpe de cierre
        TrucoSoundEffect.MATCH_WIN -> riffleFlourish(seed = 201)

        // Derrota: recoger cartas despacio y dejar caer el mazo sobre el paño
        TrucoSoundEffect.MATCH_LOSE -> mix(
            0.000 to cardSlide(seed = 211, durationSec = 0.21, brightness = 0.35, gain = 0.65),
            0.140 to cardSlide(seed = 212, durationSec = 0.18, brightness = 0.28, gain = 0.55),
            0.290 to deckTap(seed = 213, intensity = 0.72, resonanceHz = 140.0)
        )
    }

    /**
     * Carta real lanzada sobre mesa con paño verde:
     * 1) Fricción de cartulina en el aire (band-pass ~2.2 kHz)
     * 2) Chasquido agudo de impacto (transient ~1.2–3.8 kHz, decay rápido)
     * 3) Cuerpo grave del paño/madera (120–210 Hz, muy amortiguado)
     */
    private fun cardSnapOnFelt(seed: Int, intensity: Double, slideMs: Double, woodWeight: Double): DoubleArray {
        val durationSec = 0.165
        val count = (durationSec * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)

        val slideLen = ((slideMs / 1000.0) * sampleRate).toInt().coerceAtLeast(1)
        val impactIdx = (0.018 * sampleRate).toInt()

        var lp1 = 0.0
        var lp2 = 0.0
        var prevRaw = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            // Crisp high-passed paper texture
            val hp = raw - prevRaw * 0.78
            prevRaw = raw
            // Mid-band cardboard body filter
            lp1 += 0.24 * (raw - lp1)
            lp2 += 0.08 * (raw - lp2)
            val midBand = lp1 - lp2

            // Air brush just before slap
            val brushEnv = if (i < slideLen) {
                val p = i.toDouble() / slideLen
                sin(p * PI) * 0.30
            } else 0.0

            // Sharp slap transient when card hits the baize
            val impactT = (i - impactIdx).toDouble() / sampleRate
            val snapEnv = if (impactT >= 0.0) exp(-impactT * 140.0) * 0.95 else 0.0
            val bodyEnv = if (impactT >= 0.0) exp(-impactT * 52.0) * 0.65 else 0.0
            // Very damped wood/felt thump (decays in ~35 ms, no ringing sine!)
            val thump = if (impactT >= 0.0) {
                val f = 185.0 - (impactT * 1400.0).coerceAtMost(75.0)
                sin(2.0 * PI * f * impactT) * exp(-impactT * 78.0) * woodWeight * 0.65
            } else 0.0

            out[i] = (hp * (brushEnv + snapEnv) + midBand * bodyEnv + thump) * intensity
        }
        return out
    }

    /**
     * Chasquido seco y corto de una carta al salir del pulgar (flick).
     */
    private fun cardFlick(seed: Int, intensity: Double): DoubleArray {
        val count = (0.068 * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)
        var lp = 0.0
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.85
            prev = raw
            lp += 0.32 * (hp - lp)
            val attack = (i / (sampleRate * 0.0022)).coerceAtMost(1.0)
            val env = attack * exp(-t * 115.0)
            val bodyClick = sin(2.0 * PI * (340.0 - t * 1800.0).coerceAtLeast(150.0) * t) * exp(-t * 140.0) * 0.28
            out[i] = (lp * 1.15 + hp * 0.35 + bodyClick) * env * intensity
        }
        return out
    }

    /**
     * Fricción de cartulina deslizándose sobre paño verde.
     */
    private fun cardSlide(seed: Int, durationSec: Double, brightness: Double, gain: Double): DoubleArray {
        val count = (durationSec * sampleRate).toInt().coerceAtLeast(512)
        val out = DoubleArray(count)
        val rng = Random(seed)
        val alphaHigh = (0.35 + brightness * 0.45).coerceIn(0.2, 0.88)
        val alphaLow = (0.06 + brightness * 0.14).coerceIn(0.04, 0.28)
        var lpFast = 0.0
        var lpSlow = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val raw = rng.nextDouble() * 2.0 - 1.0
            lpFast += alphaHigh * (raw - lpFast)
            lpSlow += alphaLow * (raw - lpSlow)
            val textured = lpFast - lpSlow
            // Asymmetric swell for natural swipe feel
            val env = sin(p * PI) * (0.65 + 0.35 * sin(p * PI * 0.85))
            // Subtle micro-flutter of card paper grain
            val grain = 0.82 + 0.18 * sin(2.0 * PI * 42.0 * (i.toDouble() / sampleRate))
            out[i] = textured * env * grain * gain
        }
        return out
    }

    /**
     * Golpe corto del mazo o carta plana sobre madera/paño.
     */
    private fun deckTap(seed: Int, intensity: Double, resonanceHz: Double): DoubleArray {
        val count = (0.095 * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            lp += 0.22 * (raw - lp)
            val noiseEnv = exp(-t * 95.0)
            val wood = sin(2.0 * PI * resonanceHz * t) * exp(-t * 68.0) * 0.55 +
                sin(2.0 * PI * (resonanceHz * 1.9) * t) * exp(-t * 115.0) * 0.20
            out[i] = (lp * noiseEnv * 0.85 + wood) * intensity
        }
        return out
    }

    /**
     * Golpe de nudillo / canto en la mesa de madera (Truco / Envido / ¡Quiero!).
     */
    private fun tableKnock(seed: Int, freqHz: Double, gain: Double): DoubleArray {
        val count = (0.12 * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            lp += 0.28 * (raw - lp)
            val click = lp * exp(-t * 145.0) * 0.90
            val woodBody = sin(2.0 * PI * freqHz * t) * exp(-t * 48.0) * 0.72 +
                sin(2.0 * PI * (freqHz * 2.35) * t) * exp(-t * 92.0) * 0.24
            out[i] = (click + woodBody) * gain
        }
        return out
    }

    /**
     * Toque muy sutil en la esquina de la carta (seña privada o tic de reloj).
     */
    private fun cardCornerTick(seed: Int, intensity: Double): DoubleArray {
        val count = (0.042 * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.88
            prev = raw
            val env = exp(-t * 185.0)
            val tap = sin(2.0 * PI * 760.0 * t) * exp(-t * 210.0) * 0.22
            out[i] = (hp * env * 0.82 + tap) * intensity
        }
        return out
    }

    /**
     * Chasquido seco de piedras/fichas criollas de madera/piedra (sin pitido sinusoidal).
     */
    private fun stoneClick(seed: Int, pitchA: Double, pitchB: Double, gain: Double): DoubleArray {
        val count = (0.075 * sampleRate).toInt()
        val out = DoubleArray(count)
        val rng = Random(seed)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.80
            prev = raw
            val transient = hp * exp(-t * 220.0) * 0.85
            val clack = sin(2.0 * PI * pitchA * t) * exp(-t * 125.0) * 0.35 +
                sin(2.0 * PI * pitchB * t) * exp(-t * 165.0) * 0.22
            out[i] = (transient + clack) * gain
        }
        return out
    }

    /**
     * Barajado riffle de celebración (cascada de 14 micro-chasquidos de cartulina + golpe final del mazo).
     */
    private fun riffleFlourish(seed: Int): DoubleArray {
        val parts = mutableListOf<Pair<Double, DoubleArray>>()
        val rng = Random(seed)
        var offset = 0.0
        for (i in 0 until 13) {
            val gap = 0.018 + (i / 13.0) * 0.008 + rng.nextDouble(0.0, 0.006)
            val vol = 0.45 + (i / 13.0) * 0.38
            parts += offset to cardFlick(seed + i * 7, intensity = vol)
            offset += gap
        }
        parts += (offset + 0.03) to cardSlide(seed + 111, durationSec = 0.14, brightness = 0.72, gain = 0.65)
        parts += (offset + 0.13) to deckTap(seed + 112, intensity = 0.92, resonanceHz = 200.0)
        parts += (offset + 0.20) to deckTap(seed + 113, intensity = 1.0, resonanceHz = 225.0)
        return mix(*parts.toTypedArray())
    }

    private fun mix(vararg parts: Pair<Double, DoubleArray>): DoubleArray {
        val totalLen = parts.maxOfOrNull { (it.first * sampleRate).toInt() + it.second.size } ?: 1024
        val out = DoubleArray(totalLen)
        for ((offsetSec, samples) in parts) {
            val start = (offsetSec * sampleRate).toInt()
            for (i in samples.indices) {
                if (start + i >= totalLen) break
                out[start + i] += samples[i]
            }
        }
        return out
    }

    private fun normalize(samples: DoubleArray, targetPeak: Double): ShortArray {
        var peak = 0.0
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val gain = if (peak > 1e-4) (targetPeak / peak).coerceAtMost(3.5) else 1.0
        return ShortArray(samples.size) { i ->
            val v = (samples[i] * gain).coerceIn(-0.98, 0.98)
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRateHz: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(WAV_HEADER_SIZE + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(36 + dataSize)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRateHz)
        buffer.putInt(sampleRateHz * 2)
        buffer.putShort(2)
        buffer.putShort(16)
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

    /**
     * Bucle ambiental de salón criollo / patio de madera (4.0 s a 22.05 kHz):
     * aire cálido filtrado pasa-bajo + leve respiración + toques de madera lejanos, totalmente sin costuras.
     */
    private fun synthesizeAmbienceBed(): DoubleArray {
        val sr = 22050
        val len = sr * 4
        val rng = Random(404)
        val out = DoubleArray(len)
        var brown = 0.0
        var lp1 = 0.0
        var lp2 = 0.0
        for (i in 0 until len) {
            val white = rng.nextDouble() * 2.0 - 1.0
            brown = (brown + 0.025 * white).coerceIn(-1.0, 1.0)
            lp1 += 0.045 * (brown - lp1)
            lp2 += 0.018 * (lp1 - lp2)
            val t = i.toDouble() / len.toDouble()
            // Gentle slow breathing swell (periodic so loop stays seamless)
            val swell = 0.72 + 0.28 * sin(2.0 * PI * t * 2.0)
            val air = lp2 * 1.45 * swell
            // Extremely soft distant warm room resonance
            val roomTone = 0.035 * sin(2.0 * PI * 92.0 * (i.toDouble() / sr)) * (0.6 + 0.4 * sin(2.0 * PI * t))
            out[i] = air + roomTone
        }
        // Crossfade first/last 400 samples for seamless looping
        val fade = 400
        for (i in 0 until fade) {
            val mixRatio = i.toDouble() / fade
            val tailIdx = len - fade + i
            val blended = out[tailIdx] * (1.0 - mixRatio) + out[i] * mixRatio
            out[i] = blended
            out[tailIdx] = blended
        }
        return out
    }

    companion object {
        private const val TAG = "TrucoSoundEngine"
        private const val SFX_CACHE_DIR = "truco_sfx"
        private const val WAV_HEADER_SIZE = 44
        private const val WAV_VERSION_SUFFIX = "_v4_hd.wav"
    }
}
