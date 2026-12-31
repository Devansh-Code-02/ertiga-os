package com.ertigaos.headunit.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ertigaos.headunit.theme.CarPlayPalette

/**
 * Apple CarPlay-inspired lightweight native UI primitives scaled dynamically
 * via DisplayAdapter for EVERY aftermarket Android car display.
 */
object UiKit {

    fun dp(ctx: Context, value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, ctx.resources.displayMetrics).toInt()

    fun dp(ctx: Context, value: Int): Int = dp(ctx, value.toFloat())

    fun sdp(ctx: Context, value: Float): Int {
        val scale = DisplayAdapter.measure(ctx).scale
        return dp(ctx, value * scale)
    }

    fun roundedBg(
        fillColor: Int,
        radiusPx: Float,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidthPx: Int = 0
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        setColor(fillColor)
        if (strokeWidthPx > 0 && strokeColor != Color.TRANSPARENT) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun gradientBg(
        topColor: Int,
        bottomColor: Int,
        radiusPx: Float = 0f,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidthPx: Int = 0,
        orientation: GradientDrawable.Orientation = GradientDrawable.Orientation.TL_BR
    ): GradientDrawable = GradientDrawable(orientation, intArrayOf(topColor, bottomColor)).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        if (strokeWidthPx > 0 && strokeColor != Color.TRANSPARENT) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun ripple(base: GradientDrawable, isDark: Boolean): RippleDrawable {
        val rippleColor = if (isDark) 0x36FFFFFF else 0x22000000
        return RippleDrawable(ColorStateList.valueOf(rippleColor), base, base)
    }

    fun card(ctx: Context, p: CarPlayPalette, radiusDp: Float = 26f, alt: Boolean = false): GradientDrawable {
        val base = if (alt) p.cardBgAlt else p.cardBg
        val r = Color.red(base)
        val g = Color.green(base)
        val b = Color.blue(base)
        val a = Color.alpha(base)
        val topGlass = Color.argb((a + 18).coerceAtMost(245), (r + if (p.isDark) 20 else 10).coerceAtMost(255), (g + if (p.isDark) 22 else 10).coerceAtMost(255), (b + if (p.isDark) 28 else 12).coerceAtMost(255))
        val botGlass = Color.argb((a - 14).coerceAtLeast(155), r, g, b)
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(topGlass, botGlass)).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = sdp(ctx, radiusDp).toFloat()
            setStroke(dp(ctx, 1.2f).coerceAtLeast(1), p.cardBorder)
        }
    }

    fun text(
        ctx: Context,
        value: String,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        tabular: Boolean = false,
        singleLine: Boolean = false
    ): TextView = TextView(ctx).apply {
        val scale = DisplayAdapter.measure(ctx).scale
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, (sizeSp * scale).coerceAtLeast(9.5f))
        setTextColor(color)
        typeface = Typeface.create(
            if (bold) "sans-serif-medium" else "sans-serif",
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
        if (tabular) fontFeatureSettings = "tnum"
        if (singleLine) {
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        includeFontPadding = false
    }

    fun squircleIcon(
        ctx: Context,
        iconRes: Int,
        topColor: Int,
        bottomColor: Int,
        sizeDp: Int,
        iconInsetRatio: Float = 0.24f,
        glyphTint: Int = Color.WHITE
    ): FrameLayout {
        val px = sdp(ctx, sizeDp.toFloat())
        val radius = px * 0.24f
        val box = FrameLayout(ctx).apply {
            background = ripple(
                gradientBg(topColor, bottomColor, radius, 0x30FFFFFF, 1),
                isDark = true
            )
            layoutParams = LinearLayout.LayoutParams(px, px)
            clipToOutline = true
        }
        val iv = ImageView(ctx).apply {
            setImageResource(iconRes)
            setColorFilter(glyphTint)
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = (px * iconInsetRatio).toInt()
            setPadding(pad, pad, pad, pad)
        }
        box.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return box
    }

    fun pillButton(
        ctx: Context,
        label: String,
        iconRes: Int?,
        bgColor: Int,
        fgColor: Int,
        isDark: Boolean,
        heightDp: Int = 44,
        onClick: () -> Unit
    ): LinearLayout {
        val h = sdp(ctx, heightDp.toFloat()).coerceAtLeast(dp(ctx, 28))
        val btn = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(sdp(ctx, 13f), 0, sdp(ctx, 15f), 0)
            background = ripple(roundedBg(bgColor, h / 2f, if (isDark) 0x1FFFFFFF else 0x14000000, 1), isDark)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        if (iconRes != null) {
            val iv = ImageView(ctx).apply {
                setImageResource(iconRes)
                setColorFilter(fgColor)
                val sz = sdp(ctx, 17f)
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    marginEnd = sdp(ctx, 6f)
                }
            }
            btn.addView(iv)
        }
        btn.addView(text(ctx, label, 13f, fgColor, bold = true, singleLine = true))
        return btn
    }

    fun iconCircleButton(
        ctx: Context,
        iconRes: Int,
        bgColor: Int,
        fgColor: Int,
        isDark: Boolean,
        sizeDp: Int = 46,
        onClick: () -> Unit
    ): FrameLayout {
        val px = sdp(ctx, sizeDp.toFloat()).coerceAtLeast(dp(ctx, 28))
        val fl = FrameLayout(ctx).apply {
            background = ripple(roundedBg(bgColor, px / 2f), isDark)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val iv = ImageView(ctx).apply {
            setImageResource(iconRes)
            setColorFilter(fgColor)
            val pad = (px * 0.25f).toInt()
            setPadding(pad, pad, pad, pad)
        }
        fl.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return fl
    }

    fun statusDot(ctx: Context, color: Int, sizeDp: Int = 8): View = View(ctx).apply {
        val px = sdp(ctx, sizeDp.toFloat()).coerceAtLeast(dp(ctx, 4))
        layoutParams = LinearLayout.LayoutParams(px, px)
        background = roundedBg(color, px / 2f)
    }

    fun dividerH(ctx: Context, color: Int): View = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 1).coerceAtLeast(1))
        setBackgroundColor(color)
    }
}
