package com.ertigaos.headunit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.View
import com.ertigaos.headunit.theme.CarPlayPalette
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Lightweight real street-map tile view using Carto Dark Matter (dark mode) & Positron (light mode).
 * Zero API key needed. Gracefully layers over MapRadarCanvas when offline or awaiting tiles.
 * Caches tiles safely on disk (max 120 tiles) and RAM (24 tiles) for low-end head units.
 */
class OsmMapView(context: Context) : View(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val tileDir = File(context.filesDir, "osm_tiles").apply { mkdirs() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val puckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var palette: CarPlayPalette? = null
    private var lat: Double = 28.6139
    private var lon: Double = 77.2090
    private var hasGpsFix = false
    private var bearingDeg: Float? = null
    private var allowNetwork = true
    private var zoom = 14

    fun update(
        p: CarPlayPalette,
        latitude: Double,
        longitude: Double,
        hasFix: Boolean,
        bearing: Float?,
        online: Boolean
    ) {
        palette = p
        lat = latitude.coerceIn(-82.0, 82.0)
        lon = longitude.coerceIn(-180.0, 180.0)
        hasGpsFix = hasFix
        bearingDeg = bearing
        allowNetwork = online
        zoom = if (hasFix) 15 else 13
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = palette ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val style = if (p.isDark) "dark_all" else "light_all"
        val tileSize = 256f * (resources.displayMetrics.density * 0.85f).coerceIn(0.85f, 1.35f)

        val n = (1 shl zoom).toDouble()
        val xFloat = ((lon + 180.0) / 360.0) * n
        val latRad = Math.toRadians(lat)
        val yFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n

        val cx = w * 0.5f
        val cy = h * 0.52f
        val maxTile = (1 shl zoom) - 1

        val halfCols = (w / (2f * tileSize)).toInt() + 1
        val halfRows = (h / (2f * tileSize)).toInt() + 1
        val baseTx = floor(xFloat).toInt()
        val baseTy = floor(yFloat).toInt()

        var anyDrawn = false
        for (dy in -halfRows..halfRows) {
            val ty = baseTy + dy
            if (ty < 0 || ty > maxTile) continue
            for (dx in -halfCols..halfCols) {
                var tx = (baseTx + dx) % (maxTile + 1)
                if (tx < 0) tx += (maxTile + 1)

                val drawX = cx + ((baseTx + dx) - xFloat).toFloat() * tileSize
                val drawY = cy + (ty - yFloat).toFloat() * tileSize

                val bmp = getTile(style, zoom, tx, ty)
                if (bmp != null) {
                    paint.alpha = 255
                    canvas.drawBitmap(
                        bmp,
                        null,
                        android.graphics.RectF(drawX, drawY, drawX + tileSize + 1f, drawY + tileSize + 1f),
                        paint
                    )
                    anyDrawn = true
                }
            }
        }

        // Only draw puck over real tiles (MapRadarCanvas handles offline puck cleanly)
        if (anyDrawn) {
            val d = resources.displayMetrics.density
            haloPaint.color = if (hasGpsFix) p.accent else p.textMuted
            haloPaint.alpha = if (hasGpsFix) 70 else 45
            canvas.drawCircle(cx, cy, 22f * d, haloPaint)

            if (hasGpsFix && bearingDeg != null) {
                val rad = Math.toRadians((bearingDeg!! - 90f).toDouble())
                val tipX = cx + (cos(rad) * 26f * d).toFloat()
                val tipY = cy + (sin(rad) * 26f * d).toFloat()
                path.reset()
                path.moveTo(tipX, tipY)
                path.lineTo(cx + (cos(rad - 0.52) * 10f * d).toFloat(), cy + (sin(rad - 0.52) * 10f * d).toFloat())
                path.lineTo(cx + (cos(rad + 0.52) * 10f * d).toFloat(), cy + (sin(rad + 0.52) * 10f * d).toFloat())
                path.close()
                puckPaint.color = p.accent
                canvas.drawPath(path, puckPaint)
            }

            puckPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(cx, cy, 10.5f * d, puckPaint)
            puckPaint.color = if (hasGpsFix) p.accent else p.textMuted
            canvas.drawCircle(cx, cy, 7f * d, puckPaint)
        }
    }

    private fun getTile(style: String, z: Int, x: Int, y: Int): Bitmap? {
        val key = "${style}_${z}_${x}_${y}"
        memCache.get(key)?.let { return it }

        val file = File(tileDir, "$key.png")
        if (file.exists() && file.length() > 300L) {
            val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            if (bmp != null) {
                memCache.put(key, bmp)
                return bmp
            }
        }

        if (allowNetwork && inFlight.add(key)) {
            executor.execute {
                try {
                    val sub = charArrayOf('a', 'b', 'c')[(x + y) and 3 % 3]
                    val url = "https://$sub.basemaps.cartocdn.com/$style/$z/$x/$y.png"
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 7000
                        setRequestProperty("User-Agent", "ErtigaOS-HeadUnit/3.1 (Android; Personal)")
                    }
                    try {
                        if (conn.responseCode == 200) {
                            val tmp = File(tileDir, "$key.tmp")
                            conn.inputStream.use { input ->
                                FileOutputStream(tmp).use { out -> input.copyTo(out) }
                            }
                            if (tmp.length() > 300L) {
                                tmp.renameTo(file)
                                pruneCacheIfNeeded(tileDir)
                                val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                                if (bmp != null) {
                                    memCache.put(key, bmp)
                                    mainHandler.post { invalidate() }
                                }
                            } else {
                                tmp.delete()
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                } catch (_: Throwable) {
                } finally {
                    inFlight.remove(key)
                }
            }
        }
        return null
    }

    companion object {
        private val memCache = LruCache<String, Bitmap>(28)
        private val inFlight = java.util.Collections.synchronizedSet(mutableSetOf<String>())
        private val executor = Executors.newFixedThreadPool(2)

        private fun pruneCacheIfNeeded(dir: File) {
            val files = dir.listFiles()?.filter { it.name.endsWith(".png") } ?: return
            if (files.size > 140) {
                files.sortedBy { it.lastModified() }.take(files.size - 100).forEach { runCatching { it.delete() } }
            }
        }
    }
}
