package com.ertigaos.headunit.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import com.ertigaos.headunit.data.ErtigaPhoto
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Memory-safe image loader tuned for TS7 Android 10 head units (2GB–3GB RAM).
 * Resolution order:
 *   1. LruCache in RAM (capped at 18 MB max to prevent OOM)
 *   2. Offline bundled APK asset (assets/ertiga_photos/<id>.jpg)
 *   3. Local disk cache (filesDir/ertiga_photos/<id>.jpg)
 *   4. Live HTTPS fetch from verified Wikimedia Commons URL when online
 * Always decodes with RGB_565 + inSampleSize so a 1280x720 photo uses only ~1.8 MB RAM!
 */
class PhotoLoader(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newFixedThreadPool(2)
    private val cacheDir = File(context.filesDir, "ertiga_photos").apply { mkdirs() }

    private val memCache: LruCache<String, Bitmap> = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val budgetKb = minOf(maxKb / 8, 18 * 1024).coerceAtLeast(4 * 1024)
        object : LruCache<String, Bitmap>(budgetKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    fun isAvailableLocally(photo: ErtigaPhoto): Boolean {
        if (File(cacheDir, "${photo.id}.jpg").exists()) return true
        return try {
            context.assets.open(photo.assetPath).use { true }
        } catch (_: Throwable) {
            false
        }
    }

    fun load(
        photo: ErtigaPhoto,
        maxWidth: Int = 1280,
        allowNetwork: Boolean = true,
        onReady: (Bitmap?, Boolean) -> Unit // bitmap, fromOfflineCache
    ) {
        val cacheKey = "${photo.id}_$maxWidth"
        memCache.get(cacheKey)?.let {
            onReady(it, true)
            return
        }

        executor.execute {
            // 1. Check bundled APK assets (offline real Ertiga photo pack)
            val assetBmp = decodeFromAsset(photo.assetPath, maxWidth)
            if (assetBmp != null) {
                memCache.put(cacheKey, assetBmp)
                mainHandler.post { onReady(assetBmp, true) }
                return@execute
            }

            // 2. Check internal disk cache
            val localFile = File(cacheDir, "${photo.id}.jpg")
            if (localFile.exists() && localFile.length() > 1024L) {
                val diskBmp = decodeFromFile(localFile, maxWidth)
                if (diskBmp != null) {
                    memCache.put(cacheKey, diskBmp)
                    mainHandler.post { onReady(diskBmp, true) }
                    return@execute
                }
            }

            // 3. Optional live fetch from verified Wikimedia Commons URL
            if (allowNetwork && downloadFile(photo.remoteUrl, localFile)) {
                val netBmp = decodeFromFile(localFile, maxWidth)
                if (netBmp != null) {
                    memCache.put(cacheKey, netBmp)
                    mainHandler.post { onReady(netBmp, false) }
                    return@execute
                }
            }

            mainHandler.post { onReady(null, false) }
        }
    }

    fun loadCustomFile(path: String, maxWidth: Int = 1280, onReady: (Bitmap?) -> Unit) {
        val key = "custom_${path}_$maxWidth"
        memCache.get(key)?.let {
            onReady(it)
            return
        }
        executor.execute {
            val f = File(path)
            val bmp = if (f.exists()) decodeFromFile(f, maxWidth) else null
            if (bmp != null) memCache.put(key, bmp)
            mainHandler.post { onReady(bmp) }
        }
    }

    fun clearMemoryCache() {
        memCache.evictAll()
    }

    fun cacheSizeBytes(): Long {
        return cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearDiskCache() {
        cacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        memCache.evictAll()
    }

    private fun downloadFile(urlStr: String, target: File): Boolean {
        var current = urlStr
        var redirects = 0
        while (redirects < 5) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 9000
                    readTimeout = 12000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "ErtigaOS-HeadUnit/1.0 (Android; Educational/Personal)")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return false
                    current = loc
                    redirects++
                    continue
                }
                if (code != 200) return false
                val tmp = File(target.parentFile, "${target.name}.tmp")
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out ->
                        input.copyTo(out, 16 * 1024)
                    }
                }
                if (tmp.length() > 4096L) {
                    tmp.renameTo(target)
                    return true
                } else {
                    tmp.delete()
                    return false
                }
            } catch (_: Throwable) {
                return false
            } finally {
                conn?.disconnect()
            }
        }
        return false
    }

    private fun decodeFromAsset(assetPath: String, maxWidth: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, maxWidth)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeFromFile(file: File, maxWidth: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, maxWidth)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun computeSampleSize(srcWidth: Int, reqWidth: Int): Int {
        var sample = 1
        while (srcWidth / (sample * 2) >= reqWidth) {
            sample *= 2
        }
        return sample
    }

    fun shutdown() {
        executor.shutdownNow()
        memCache.evictAll()
    }
}
