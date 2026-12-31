package com.ertigaos.headunit.services

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent
import java.util.concurrent.Executors

data class LocalTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri
)

data class PlaybackSnapshot(
    val source: String = "Idle", // "Local", "Bluetooth / App", "Idle"
    val title: String = "Not Playing",
    val artist: String = "Tap Play or connect Bluetooth audio",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val albumArt: Bitmap? = null,
    val localCount: Int = 0,
    val localIndex: Int = -1
)

/**
 * Lightweight native music controller supporting:
 * 1. Real local MediaStore audio playback (MP3/M4A/FLAC/WAV) via Android MediaPlayer
 * 2. Real Bluetooth AVRCP / Spotify / YT Music hardware media key dispatch
 * 3. Live metadata sync via optional ErtigaMediaListener
 */
class ErtigaMusicController(
    private val context: Context,
    private val onUpdate: (PlaybackSnapshot) -> Unit
) {
    private val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val executor = Executors.newSingleThreadExecutor()
    private var mediaPlayer: MediaPlayer? = null
    private var tracks: List<LocalTrack> = emptyList()
    private var currentIndex = -1
    private var currentArt: Bitmap? = null
    private var localMode = false
    private var externalTrack: ExternalTrackInfo? = null

    init {
        ErtigaMediaListener.onExternalUpdate = { ext ->
            externalTrack = ext
            if (!localMode || mediaPlayer?.isPlaying != true) {
                emit()
            }
        }
    }

    fun getTracks(): List<LocalTrack> = tracks

    fun hasStoragePermission(): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.checkSelfPermission("android.permission.READ_MEDIA_AUDIO") == PackageManager.PERMISSION_GRANTED
        } else {
            context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

    fun scanLocalLibrary() {
        if (!hasStoragePermission()) {
            emit()
            return
        }
        executor.execute {
            val found = mutableListOf<LocalTrack>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION
            )
            val sel = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            try {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    sel,
                    null,
                    "${MediaStore.Audio.Media.TITLE} ASC"
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    var count = 0
                    while (c.moveToNext() && count < 500) {
                        val id = c.getLong(idCol)
                        val dur = c.getLong(durCol)
                        if (dur < 3000L) continue
                        found.add(
                            LocalTrack(
                                id = id,
                                title = c.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track",
                                artist = c.getString(artistCol)?.takeIf { it != "<unknown>" && it.isNotBlank() } ?: "Unknown Artist",
                                album = c.getString(albumCol) ?: "",
                                durationMs = dur,
                                uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                            )
                        )
                        count++
                    }
                }
            } catch (_: Throwable) {
            }
            tracks = found
            if (currentIndex < 0 && tracks.isNotEmpty()) currentIndex = 0
            emit()
        }
    }

    fun playLocalIndex(index: Int) {
        if (index !in tracks.indices) return
        val track = tracks[index]
        currentIndex = index
        localMode = true
        try {
            releasePlayer()
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, track.uri)
                setOnCompletionListener { next() }
                prepare()
                start()
            }
            mediaPlayer = mp
            loadArtAsync(track.uri)
        } catch (_: Throwable) {
            releasePlayer()
        }
        emit()
    }

    fun playPause() {
        val mp = mediaPlayer
        if (localMode && mp != null) {
            try {
                if (mp.isPlaying) mp.pause() else mp.start()
            } catch (_: Throwable) {}
            emit()
            return
        }
        if (externalTrack != null || tracks.isEmpty()) {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            emit()
            return
        }
        if (currentIndex in tracks.indices) {
            playLocalIndex(currentIndex)
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun next() {
        if (localMode && tracks.isNotEmpty()) {
            playLocalIndex((currentIndex + 1) % tracks.size)
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun previous() {
        if (localMode && tracks.isNotEmpty()) {
            val mp = mediaPlayer
            if (mp != null && runCatching { mp.currentPosition > 4000 }.getOrDefault(false)) {
                runCatching { mp.seekTo(0) }
                emit()
            } else {
                val prevIdx = if (currentIndex <= 0) tracks.lastIndex else currentIndex - 1
                playLocalIndex(prevIdx)
            }
        } else {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(ms: Int) {
        if (localMode) {
            try { mediaPlayer?.seekTo(ms) } catch (_: Throwable) {}
            emit()
        }
    }

    fun sendMediaKey(keyCode: Int) {
        try {
            val now = SystemClock.uptimeMillis()
            audioMgr.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioMgr.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Throwable) {
        }
    }

    fun tickProgress() {
        if (localMode && mediaPlayer?.isPlaying == true) emit()
    }

    fun snapshot(): PlaybackSnapshot {
        val mp = mediaPlayer
        if (localMode && currentIndex in tracks.indices && mp != null) {
            val t = tracks[currentIndex]
            return PlaybackSnapshot(
                source = "Local Library",
                title = t.title,
                artist = t.artist,
                isPlaying = runCatching { mp.isPlaying }.getOrDefault(false),
                positionMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L),
                durationMs = t.durationMs,
                albumArt = currentArt,
                localCount = tracks.size,
                localIndex = currentIndex
            )
        }
        val ext = externalTrack
        if (ext != null) {
            val prettyPkg = when {
                ext.packageName.contains("spotify") -> "Spotify"
                ext.packageName.contains("youtube.music") -> "YT Music"
                ext.packageName.contains("bluetooth") -> "Bluetooth Audio"
                ext.packageName.contains("jio") || ext.packageName.contains("saavn") -> "JioSaavn"
                else -> "Media / BT"
            }
            return PlaybackSnapshot(
                source = prettyPkg,
                title = ext.title,
                artist = ext.artist,
                isPlaying = ext.isPlaying,
                positionMs = ext.positionMs,
                durationMs = ext.durationMs,
                albumArt = ext.albumArt,
                localCount = tracks.size,
                localIndex = currentIndex
            )
        }
        if (tracks.isNotEmpty() && currentIndex in tracks.indices) {
            val t = tracks[currentIndex]
            return PlaybackSnapshot(
                source = "Local Ready",
                title = t.title,
                artist = t.artist,
                isPlaying = false,
                positionMs = 0L,
                durationMs = t.durationMs,
                albumArt = currentArt,
                localCount = tracks.size,
                localIndex = currentIndex
            )
        }
        return PlaybackSnapshot(
            source = if (audioMgr.isMusicActive) "Active Audio" else "Ready",
            title = if (audioMgr.isMusicActive) "External Audio Playing" else "No Track Selected",
            artist = if (audioMgr.isMusicActive) "Enable Media Sync in Settings for title" else "Connect Bluetooth or open Music app",
            isPlaying = audioMgr.isMusicActive,
            localCount = tracks.size
        )
    }

    private fun emit() = onUpdate(snapshot())

    private fun loadArtAsync(uri: Uri) {
        currentArt = null
        executor.execute {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                val bytes = mmr.embeddedPicture
                if (bytes != null) {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    currentArt = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    emit()
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { mmr.release() }
            }
        }
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {}
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {}
        mediaPlayer = null
    }

    fun release() {
        ErtigaMediaListener.onExternalUpdate = null
        releasePlayer()
        executor.shutdownNow()
    }
}
