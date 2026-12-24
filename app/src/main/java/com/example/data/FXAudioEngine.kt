package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxMode(val key: String) {
    OFF("OFF"),
    SUBTLE("SUBTLE"),
    FULL("FULL");

    companion object {
        fun from(raw: String?): SfxMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FULL
    }
}

enum class SfxType {
    GUN_SHOT,
    RELOAD_LOCK,
    HITMARKER,
    COIN_CHIME,
    BOOYAH_FANFARE,
    ALERT_TICK,
    UI_TAP
}

/**
 * Zero-bloat synthesized tactical esports audio & haptic engine.
 * Generates short 16-bit PCM mono buffers once in memory and plays them off the UI thread.
 */
object FXAudioEngine {
    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()
    private val cache = ConcurrentHashMap<SfxType, ShortArray>()

    @Volatile
    private var currentMode: SfxMode = SfxMode.FULL

    fun setMode(mode: SfxMode) {
        currentMode = mode
    }

    fun getMode(): SfxMode = currentMode

    fun play(
        context: Context,
        type: SfxType,
        forcePreview: Boolean = false
    ) {
        val mode = if (forcePreview) SfxMode.FULL else currentMode
        if (mode == SfxMode.OFF) return
        if (mode == SfxMode.SUBTLE && type == SfxType.UI_TAP) return

        val volume = if (mode == SfxMode.SUBTLE) 0.35f else 0.78f
        val appContext = context.applicationContext

        // Fire crisp paired haptic on main-safe vibrator
        triggerHaptic(appContext, type, subtle = (mode == SfxMode.SUBTLE))

        executor.execute {
            try {
                val samples = cache.getOrPut(type) { synthesize(type) }
                playPcm(samples, volume)
            } catch (_: Throwable) {
                // Never crash UI if audio hardware is busy/unavailable
            }
        }
    }

    private fun triggerHaptic(context: Context, type: SfxType, subtle: Boolean) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return

            val ampScale = if (subtle) 0.5f else 1.0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (type) {
                    SfxType.GUN_SHOT -> VibrationEffect.createWaveform(
                        longArrayOf(0, 28, 18, 18),
                        intArrayOf(0, (240 * ampScale).toInt(), 0, (140 * ampScale).toInt()),
                        -1
                    )
                    SfxType.RELOAD_LOCK -> VibrationEffect.createWaveform(
                        longArrayOf(0, 16, 42, 22),
                        intArrayOf(0, (150 * ampScale).toInt(), 0, (210 * ampScale).toInt()),
                        -1
                    )
                    SfxType.HITMARKER -> VibrationEffect.createOneShot(18L, (200 * ampScale).toInt())
                    SfxType.COIN_CHIME -> VibrationEffect.createWaveform(
                        longArrayOf(0, 16, 35, 16),
                        intArrayOf(0, (120 * ampScale).toInt(), 0, (170 * ampScale).toInt()),
                        -1
                    )
                    SfxType.BOOYAH_FANFARE -> VibrationEffect.createWaveform(
                        longArrayOf(0, 35, 45, 35, 45, 70),
                        intArrayOf(0, (180 * ampScale).toInt(), 0, (210 * ampScale).toInt(), 0, (255 * ampScale).toInt()),
                        -1
                    )
                    SfxType.ALERT_TICK -> VibrationEffect.createWaveform(
                        longArrayOf(0, 26, 45, 26),
                        intArrayOf(0, (190 * ampScale).toInt(), 0, (190 * ampScale).toInt()),
                        -1
                    )
                    SfxType.UI_TAP -> VibrationEffect.createOneShot(8L, (80 * ampScale).toInt())
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                when (type) {
                    SfxType.BOOYAH_FANFARE -> vibrator.vibrate(80L)
                    SfxType.GUN_SHOT -> vibrator.vibrate(32L)
                    SfxType.UI_TAP -> vibrator.vibrate(8L)
                    else -> vibrator.vibrate(20L)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun playPcm(samples: ShortArray, volume: Float) {
        val byteLen = samples.size * 2
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(byteLen.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.setVolume(volume.coerceIn(0f, 1f))
        track.play()

        // Sleep slightly beyond clip duration before releasing static buffer
        val durationMs = ((samples.size * 1000L) / SAMPLE_RATE) + 45L
        Thread.sleep(durationMs.coerceAtLeast(60L))
        track.stop()
        track.release()
    }

    private fun synthesize(type: SfxType): ShortArray = when (type) {
        SfxType.GUN_SHOT -> synthGunShot()
        SfxType.RELOAD_LOCK -> synthReloadLock()
        SfxType.HITMARKER -> synthHitmarker()
        SfxType.COIN_CHIME -> synthCoinChime()
        SfxType.BOOYAH_FANFARE -> synthBooyahFanfare()
        SfxType.ALERT_TICK -> synthAlertTick()
        SfxType.UI_TAP -> synthUiTap()
    }

    /** Punchy tactical rifle shot: crisp filtered noise crack + fast low-end thump */
    private fun synthGunShot(): ShortArray {
        val n = (SAMPLE_RATE * 0.19).toInt()
        val out = ShortArray(n)
        val rng = Random(42)
        var phase = 0.0
        var prevNoise = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val rawNoise = rng.nextDouble(-1.0, 1.0)
            // One-pole low-pass for body + raw crack in first 25ms
            val lp = prevNoise * 0.68 + rawNoise * 0.32
            prevNoise = lp
            val crackEnv = exp(-t * 58.0)
            val tailEnv = exp(-t * 16.0)
            val freq = 148.0 * exp(-t * 22.0) + 42.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val thump = sin(phase) * exp(-t * 24.0) * 0.72
            val crack = rawNoise * crackEnv * 0.75 + lp * tailEnv * 0.42
            val sample = (thump + crack).coerceIn(-1.0, 1.0)
            out[i] = (sample * 30000.0).toInt().toShort()
        }
        return out
    }

    /** Mechanical bolt slide & lock click (two crisp metallic transients) */
    private fun synthReloadLock(): ShortArray {
        val n = (SAMPLE_RATE * 0.24).toInt()
        val out = ShortArray(n)
        val rng = Random(7)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var sig = 0.0
            // Click 1: slide pull at t=0.00
            if (t < 0.045) {
                sig += (rng.nextDouble(-1.0, 1.0) * 0.55 + sin(2.0 * PI * 1850.0 * t) * 0.45) * exp(-t * 110.0)
            }
            // Slide body shimmer at t=0.045..0.11
            if (t in 0.04..0.115) {
                val lt = t - 0.04
                sig += (rng.nextDouble(-1.0, 1.0) * 0.25 + sin(2.0 * PI * (620.0 + lt * 3500.0) * lt) * 0.25) *
                    exp(-lt * 34.0)
            }
            // Click 2: solid bolt lock at t=0.12
            if (t >= 0.12) {
                val lt = t - 0.12
                sig += (rng.nextDouble(-1.0, 1.0) * 0.5 + sin(2.0 * PI * 2450.0 * lt) * 0.55 + sin(2.0 * PI * 520.0 * lt) * 0.35) *
                    exp(-lt * 92.0)
            }
            out[i] = (sig.coerceIn(-1.0, 1.0) * 26000.0).toInt().toShort()
        }
        return out
    }

    /** Crisp esports headshot hitmarker tick + subtle bell ping */
    private fun synthHitmarker(): ShortArray {
        val n = (SAMPLE_RATE * 0.11).toInt()
        val out = ShortArray(n)
        val rng = Random(99)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val tick = rng.nextDouble(-1.0, 1.0) * exp(-t * 280.0) * 0.55
            val ping = (sin(2.0 * PI * 2480.0 * t) * 0.6 + sin(2.0 * PI * 3720.0 * t) * 0.35) * exp(-t * 42.0)
            out[i] = ((tick + ping).coerceIn(-1.0, 1.0) * 25000.0).toInt().toShort()
        }
        return out
    }

    /** Bright coin reward chime (E6 -> B6) */
    private fun synthCoinChime(): ShortArray {
        val n = (SAMPLE_RATE * 0.30).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var sig = 0.0
            if (t < 0.16) {
                sig += (sin(2.0 * PI * 1318.5 * t) * 0.7 + sin(2.0 * PI * 2637.0 * t) * 0.25) * exp(-t * 16.0)
            }
            if (t >= 0.075) {
                val lt = t - 0.075
                sig += (sin(2.0 * PI * 1975.5 * lt) * 0.75 + sin(2.0 * PI * 3951.0 * lt) * 0.2) * exp(-lt * 11.5)
            }
            out[i] = (sig.coerceIn(-1.0, 1.0) * 24000.0).toInt().toShort()
        }
        return out
    }

    /** Energetic Booyah victory chord fanfare (C5 - E5 - G5 - C6) */
    private fun synthBooyahFanfare(): ShortArray {
        val n = (SAMPLE_RATE * 0.62).toInt()
        val out = ShortArray(n)
        val notes = listOf(
            0.00 to 523.25,
            0.085 to 659.25,
            0.17 to 783.99,
            0.26 to 1046.50
        )
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var sig = 0.0
            notes.forEachIndexed { idx, (start, freq) ->
                if (t >= start) {
                    val lt = t - start
                    val decay = if (idx == 3) 4.2 else 7.5
                    val tone = sin(2.0 * PI * freq * lt) * 0.55 +
                        sin(2.0 * PI * (freq * 1.5) * lt) * 0.18 +
                        sin(2.0 * PI * (freq * 2.0) * lt) * 0.15
                    sig += tone * exp(-lt * decay) * (if (idx == 3) 0.55 else 0.34)
                }
            }
            out[i] = (sig.coerceIn(-1.0, 1.0) * 28000.0).toInt().toShort()
        }
        return out
    }

    /** Urgent radar double-blip alert */
    private fun synthAlertTick(): ShortArray {
        val n = (SAMPLE_RATE * 0.22).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var sig = 0.0
            if (t < 0.065) sig += sin(2.0 * PI * 920.0 * t) * exp(-t * 28.0) * 0.7
            if (t in 0.10..0.19) {
                val lt = t - 0.10
                sig += sin(2.0 * PI * 740.0 * lt) * exp(-lt * 26.0) * 0.75
            }
            out[i] = (sig.coerceIn(-1.0, 1.0) * 24000.0).toInt().toShort()
        }
        return out
    }

    /** Subtle mechanical UI click */
    private fun synthUiTap(): ShortArray {
        val n = (SAMPLE_RATE * 0.025).toInt()
        val out = ShortArray(n)
        val rng = Random(12)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val sig = (rng.nextDouble(-1.0, 1.0) * 0.4 + sin(2.0 * PI * 1400.0 * t) * 0.6) * exp(-t * 220.0)
            out[i] = (sig.coerceIn(-1.0, 1.0) * 16000.0).toInt().toShort()
        }
        return out
    }
}
