package com.ertigaos.headunit.services

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.audiofx.Equalizer

/**
 * Real Android audio volume, mute, equalizer presets, and gentle overspeed chime helper.
 * Gracefully falls back when vendor DSP hardware owns audio exclusively.
 */
class AudioManagerHelper(context: Context) {
    private val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var eq: Equalizer? = null

    val presets: List<String> = listOf("Flat", "Bass Boost", "Vocal", "Rock", "Pop", "Jazz", "Drive")

    fun mediaVolume(): Int = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
    fun mediaMax(): Int = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15).coerceAtLeast(1)

    fun setMediaVolume(value: Int) {
        runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, mediaMax()), 0) }
    }

    fun callVolume(): Int = runCatching { am.getStreamVolume(AudioManager.STREAM_VOICE_CALL) }.getOrDefault(0)
    fun callMax(): Int = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL) }.getOrDefault(5).coerceAtLeast(1)

    fun setCallVolume(value: Int) {
        runCatching { am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, value.coerceIn(0, callMax()), 0) }
    }

    fun isMuted(): Boolean = mediaVolume() == 0

    fun toggleMute() {
        runCatching {
            val flag = if (isMuted()) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, 0)
        }
    }

    fun adjustVolume(direction: Int) {
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI) }
    }

    /** Attempts to apply real Android Equalizer curves (session 0 = global output mix where permitted). */
    fun applyEqPreset(name: String): Boolean {
        return try {
            val e = eq ?: Equalizer(0, 0).also {
                it.enabled = true
                eq = it
            }
            val bands = e.numberOfBands.toInt()
            if (bands <= 0) return false
            val range = e.bandLevelRange
            val max = range[1].toInt()
            val min = range[0].toInt()

            val curve: FloatArray = when (name) {
                "Bass Boost" -> floatArrayOf(0.8f, 0.5f, 0.0f, 0.1f, 0.2f)
                "Vocal" -> floatArrayOf(-0.2f, 0.1f, 0.6f, 0.5f, 0.1f)
                "Rock" -> floatArrayOf(0.6f, 0.2f, -0.1f, 0.4f, 0.6f)
                "Pop" -> floatArrayOf(0.3f, 0.5f, 0.2f, 0.4f, 0.3f)
                "Jazz" -> floatArrayOf(0.3f, 0.2f, 0.0f, 0.25f, 0.4f)
                "Drive" -> floatArrayOf(0.7f, 0.35f, 0.2f, 0.4f, 0.55f)
                else -> floatArrayOf(0f, 0f, 0f, 0f, 0f)
            }
            for (i in 0 until bands) {
                val frac = curve[(i * curve.size) / bands]
                val lvl = (if (frac >= 0f) frac * max else -frac * min).toInt().coerceIn(min, max)
                e.setBandLevel(i.toShort(), lvl.toShort())
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun playOverspeedChime() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { tg.release() }
            }, 350L)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        runCatching { eq?.release() }
        eq = null
    }
}
