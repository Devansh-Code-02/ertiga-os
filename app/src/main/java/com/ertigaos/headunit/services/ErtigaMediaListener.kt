package com.ertigaos.headunit.services

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController as SysMediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Optional NotificationListenerService that mirrors REAL active MediaSession metadata
 * from Bluetooth A2DP, Spotify, YouTube Music, Wynk, etc. when the user grants Notification Access.
 */
class ErtigaMediaListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        pollActiveSession()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        pollActiveSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        pollActiveSession()
    }

    fun pollActiveSession() {
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val comp = ComponentName(this, ErtigaMediaListener::class.java)
            val sessions = mgr.getActiveSessions(comp)
            val best = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            if (best != null) {
                emitFromController(best)
            } else {
                onExternalUpdate?.invoke(null)
            }
        } catch (_: Throwable) {
        }
    }

    private fun emitFromController(ctrl: SysMediaController) {
        val md = ctrl.metadata
        val st = ctrl.playbackState
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) return
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ctrl.packageName
        val art: Bitmap? = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val dur = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pos = st?.position ?: 0L
        val playing = st?.state == PlaybackState.STATE_PLAYING
        onExternalUpdate?.invoke(
            ExternalTrackInfo(
                packageName = ctrl.packageName,
                title = title,
                artist = artist,
                durationMs = dur.coerceAtLeast(0L),
                positionMs = pos.coerceAtLeast(0L),
                isPlaying = playing,
                albumArt = art
            )
        )
    }

    companion object {
        @Volatile var instance: ErtigaMediaListener? = null
        @Volatile var onExternalUpdate: ((ExternalTrackInfo?) -> Unit)? = null
    }
}

data class ExternalTrackInfo(
    val packageName: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val albumArt: Bitmap?
)
