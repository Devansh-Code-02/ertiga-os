package com.ertigaos.headunit.services

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController as SysMediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

data class ExternalTrackInfo(
    val packageName: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val albumArt: Bitmap?
)

data class NavTurnInfo(
    val active: Boolean = false,
    val appName: String = "",
    val instruction: String = "",
    val road: String = "",
    val eta: String = ""
)

data class IncomingCallInfo(
    val active: Boolean = false,
    val caller: String = "Incoming Call"
)

/**
 * Optional NotificationListenerService mirroring:
 *   1. Real active MediaSession metadata (Spotify, YouTube Music, Bluetooth A2DP)
 *   2. Real active Turn-by-Turn Navigation from Google Maps / Waze notifications
 *   3. Real Incoming Call notifications (CarPlay-style glass banner)
 */
class ErtigaMediaListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        pollAll()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        pollAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        pollAll()
    }

    fun pollAll() {
        pollActiveSession()
        pollNavigationAndCalls()
    }

    fun pollActiveSession() {
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val comp = ComponentName(this, ErtigaMediaListener::class.java)
            val sessions = mgr.getActiveSessions(comp)
            val best = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            if (best != null) emitFromController(best)
            else onExternalUpdate?.invoke(null)
        } catch (_: Throwable) {}
    }

    private fun pollNavigationAndCalls() {
        try {
            val list = activeNotifications ?: emptyArray()
            var navInfo: NavTurnInfo? = null
            var callInfo: IncomingCallInfo? = null

            for (sbn in list) {
                val pkg = sbn.packageName ?: continue
                val n = sbn.notification ?: continue
                val extras = n.extras ?: continue
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val sub = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

                if (navInfo == null && (pkg == "com.google.android.apps.maps" || pkg == "com.waze" || pkg == "com.mmi.maps")) {
                    if (sbn.isOngoing && (title.isNotBlank() || text.isNotBlank())) {
                        navInfo = NavTurnInfo(
                            active = true,
                            appName = when (pkg) {
                                "com.waze" -> "Waze"
                                "com.mmi.maps" -> "Mappls"
                                else -> "Maps"
                            },
                            instruction = title.ifBlank { text },
                            road = if (title.isNotBlank()) text else "",
                            eta = sub
                        )
                    }
                }

                if (callInfo == null && n.category == Notification.CATEGORY_CALL && sbn.isOngoing) {
                    callInfo = IncomingCallInfo(
                        active = true,
                        caller = title.ifBlank { "Incoming Call" }
                    )
                }
            }

            onNavTurnUpdate?.invoke(navInfo ?: NavTurnInfo())
            onCallUpdate?.invoke(callInfo ?: IncomingCallInfo())
        } catch (_: Throwable) {}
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
            ExternalTrackInfo(ctrl.packageName, title, artist, dur.coerceAtLeast(0L), pos.coerceAtLeast(0L), playing, art)
        )
    }

    companion object {
        @Volatile var instance: ErtigaMediaListener? = null
        @Volatile var onExternalUpdate: ((ExternalTrackInfo?) -> Unit)? = null
        @Volatile var onNavTurnUpdate: ((NavTurnInfo) -> Unit)? = null
        @Volatile var onCallUpdate: ((IncomingCallInfo) -> Unit)? = null
    }
}
