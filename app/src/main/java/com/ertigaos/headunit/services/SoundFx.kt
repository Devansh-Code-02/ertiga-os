package com.ertigaos.headunit.services

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/**
 * Plays ERtiga OS bundled uncompressed stereo automotive WAV chimes directly from assets/audio/.
 * Zero RAM retained when idle; safe no-op if audio device is unavailable.
 */
class SoundFx(private val context: Context) {
    private var ambientPlayer: MediaPlayer? = null
    var enabled: Boolean = true

    fun play(name: String, volume: Float = 0.85f) {
        if (!enabled) return
        try {
            val afd = context.assets.openFd("audio/$name.wav")
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(volume, volume)
                setOnCompletionListener { runCatching { it.release() } }
                setOnErrorListener { player, _, _ -> runCatching { player.release() }; true }
                prepare()
                start()
            }
            if (!mp.isPlaying) runCatching { mp.release() }
        } catch (_: Throwable) {
        }
    }

    fun isAmbientPlaying(): Boolean = ambientPlayer?.isPlaying == true

    fun toggleCabinRain(): Boolean {
        return if (isAmbientPlaying()) {
            stopAmbient()
            false
        } else {
            try {
                stopAmbient()
                val afd = context.assets.openFd("audio/ambient_cabin_rain.wav")
                ambientPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    isLooping = true
                    setVolume(0.45f, 0.45f)
                    prepare()
                    start()
                }
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun stopAmbient() {
        try { ambientPlayer?.stop() } catch (_: Throwable) {}
        try { ambientPlayer?.release() } catch (_: Throwable) {}
        ambientPlayer = null
    }

    fun release() = stopAmbient()
}
