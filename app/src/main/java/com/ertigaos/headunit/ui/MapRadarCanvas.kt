package com.ertigaos.headunit.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.ertigaos.headunit.theme.CarPlayPalette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Lightweight 2D Canvas Apple Maps-inspired vector grid + real GPS bearing puck.
 * Note: Decorative road geometry is purely abstract UI texture — never claims fake locations or streets.
 */
class MapRadarCanvas(context: Context) : View(context) {
    private var palette: CarPlayPalette? = null
    private var hasFix = false
    private var bearingDeg: Float? = null
    private var accuracyM: Float = -1f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val minorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val majorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val puckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()

    fun update(p: CarPlayPalette, fix: Boolean, bearing: Float?, accuracy: Float) {
        palette = p
        hasFix = fix
        bearingDeg = bearing
        accuracyM = accuracy
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = palette ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val d = resources.displayMetrics.density
        bgPaint.color = p.mapBg
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle Apple Maps-style stylized city grid backdrop
        minorPaint.color = p.mapRoadMinor
        minorPaint.strokeWidth = 1.6f * d
        val step = 46f * d
        var x = -h * 0.25f
        while (x < w + h) {
            canvas.drawLine(x, 0f, x + h * 0.22f, h, minorPaint)
            x += step
        }
        var y = 0f
        while (y < h + step) {
            canvas.drawLine(0f, y, w, y - w * 0.06f, minorPaint)
            y += step * 0.85f
        }

        // Major arterial lines
        majorPaint.color = p.mapRoad
        majorPaint.strokeWidth = 7f * d
        canvas.drawLine(0f, h * 0.68f, w, h * 0.36f, majorPaint)
        canvas.drawLine(w * 0.24f, 0f, w * 0.42f, h, majorPaint)
        canvas.drawLine(w * 0.72f, 0f, w * 0.60f, h, majorPaint)

        // Accent guidance curve when GPS is locked
        val cx = w * 0.50f
        val cy = h * 0.56f
        if (hasFix) {
            routePaint.color = p.accent
            routePaint.alpha = 200
            routePaint.strokeWidth = 5.5f * d
            path.reset()
            path.moveTo(cx - w * 0.14f, h * 0.96f)
            path.quadTo(cx - w * 0.02f, cy + 20f * d, cx, cy)
            path.quadTo(cx + w * 0.03f, cy - 60f * d, cx + w * 0.18f, h * 0.10f)
            canvas.drawPath(path, routePaint)
        }

        // Radar / accuracy circle around puck
        val baseR = min(w, h) * 0.16f
        ringPaint.color = if (hasFix) p.accent else p.textMuted
        ringPaint.alpha = if (hasFix) 65 else 40
        ringPaint.strokeWidth = 1.5f * d
        canvas.drawCircle(cx, cy, baseR, ringPaint)
        canvas.drawCircle(cx, cy, baseR * 1.65f, ringPaint)

        // Soft halo
        haloPaint.color = if (hasFix) p.accent else p.textMuted
        haloPaint.alpha = if (hasFix) 58 else 28
        canvas.drawCircle(cx, cy, 24f * d, haloPaint)

        // Direction cone when bearing is valid
        if (hasFix && bearingDeg != null) {
            val rad = Math.toRadians((bearingDeg!! - 90f).toDouble())
            val tipX = cx + (cos(rad) * 28f * d).toFloat()
            val tipY = cy + (sin(rad) * 28f * d).toFloat()
            val leftRad = rad - 0.55
            val rightRad = rad + 0.55
            path.reset()
            path.moveTo(tipX, tipY)
            path.lineTo(cx + (cos(leftRad) * 10f * d).toFloat(), cy + (sin(leftRad) * 10f * d).toFloat())
            path.lineTo(cx + (cos(rightRad) * 10f * d).toFloat(), cy + (sin(rightRad) * 10f * d).toFloat())
            path.close()
            puckPaint.color = p.accent
            canvas.drawPath(path, puckPaint)
        }

        // Center white-bordered CarPlay GPS puck
        puckPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(cx, cy, 11f * d, puckPaint)
        puckPaint.color = if (hasFix) p.accent else p.textMuted
        canvas.drawCircle(cx, cy, 7.5f * d, puckPaint)
    }
}
