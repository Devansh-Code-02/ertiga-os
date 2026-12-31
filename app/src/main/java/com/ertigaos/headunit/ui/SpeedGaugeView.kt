package com.ertigaos.headunit.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.ertigaos.headunit.theme.CarPlayPalette
import kotlin.math.min

/**
 * Lightweight 2D Canvas automotive speedometer arc.
 * Shows "--" honestly when no reliable GPS speed fix is available.
 */
class SpeedGaugeView(context: Context) : View(context) {
    private var palette: CarPlayPalette? = null
    private var speed: Float? = null
    private var unitLabel: String = "km/h"
    private var maxSpeed: Float = 160f

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        fontFeatureSettings = "tnum"
    }
    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val oval = RectF()

    fun update(p: CarPlayPalette, speedVal: Float?, isMph: Boolean) {
        palette = p
        speed = speedVal
        unitLabel = if (isMph) "mph" else "km/h"
        maxSpeed = if (isMph) 110f else 180f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = palette ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val sz = min(w, h)
        if (sz <= 0f) return

        val d = resources.displayMetrics.density
        val stroke = sz * 0.085f
        val pad = stroke * 0.7f
        val cx = w / 2f
        val cy = h / 2f
        oval.set(cx - sz / 2f + pad, cy - sz / 2f + pad, cx + sz / 2f - pad, cy + sz / 2f - pad)

        trackPaint.color = p.chipBg
        trackPaint.strokeWidth = stroke
        canvas.drawArc(oval, 135f, 270f, false, trackPaint)

        val sv = speed
        if (sv != null) {
            val frac = (sv / maxSpeed).coerceIn(0f, 1f)
            valuePaint.color = if (sv > maxSpeed * 0.65f) p.warning else p.accent
            valuePaint.strokeWidth = stroke
            canvas.drawArc(oval, 135f, 270f * frac, false, valuePaint)
        }

        numPaint.color = p.textPrimary
        numPaint.textSize = sz * 0.30f
        val label = if (sv != null) "${sv.toInt()}" else "--"
        canvas.drawText(label, cx, cy + sz * 0.08f, numPaint)

        unitPaint.color = p.textSecondary
        unitPaint.textSize = sz * 0.11f
        canvas.drawText(unitLabel, cx, cy + sz * 0.24f, unitPaint)

        if (sv == null) {
            unitPaint.color = p.textMuted
            unitPaint.textSize = sz * 0.075f
            canvas.drawText("NO GPS FIX", cx, cy + sz * 0.36f, unitPaint)
        } else if (d > 0) {
            unitPaint.color = p.positive
            unitPaint.textSize = sz * 0.075f
            canvas.drawText("GPS LIVE", cx, cy + sz * 0.36f, unitPaint)
        }
    }
}
