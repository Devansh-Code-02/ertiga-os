package com.ertigaos.headunit.ui

import android.content.Context
import android.util.DisplayMetrics

data class DisplayProfile(
    val widthPx: Int,
    val heightPx: Int,
    val density: Float,
    val widthDp: Float,
    val heightDp: Float,
    val aspect: Float,
    val isPortrait: Boolean,
    val isUltrawide: Boolean,
    val isCompact: Boolean,
    val isHighRes: Boolean,
    val scale: Float,
    val label: String
)

/**
 * Universal screen & DPI adapter for ALL aftermarket Android car displays:
 *   - Compact 7"/9" (1024x600)
 *   - Standard HD (1280x720)
 *   - Ultrawide BMW/Audi/Merc bar (1280x480, 1920x720)
 *   - 2K QLED (2000x1200)
 *   - Tesla-style vertical portrait (768x1024, 1080x1920)
 * Also honors a user UI Scale multiplier for units reporting incorrect LCD DPI.
 */
object DisplayAdapter {
    @Volatile
    var userScaleOverride: Float = 1.0f

    fun measure(ctx: Context): DisplayProfile {
        val dm: DisplayMetrics = ctx.resources.displayMetrics
        val wPx = dm.widthPixels.coerceAtLeast(320)
        val hPx = dm.heightPixels.coerceAtLeast(320)
        val d = dm.density.coerceAtLeast(0.75f)
        val wDp = wPx / d
        val hDp = hPx / d
        val aspect = wPx.toFloat() / hPx.toFloat()
        val portrait = hPx > wPx
        val ultrawide = aspect >= 2.15f
        val compact = (!portrait && (hDp <= 460f || wDp <= 760f)) || (portrait && wDp <= 520f)
        val highRes = maxOf(wPx, hPx) >= 1900 && minOf(wPx, hPx) >= 1000

        // Gentle auto-scale so 1024x600 never overflows and 2K QLED stays crisp & touch-friendly
        val autoScale = when {
            portrait -> (wDp / 768f).coerceIn(0.82f, 1.15f)
            ultrawide -> (hDp / 540f).coerceIn(0.78f, 1.05f)
            compact -> (minOf(wDp / 960f, hDp / 560f)).coerceIn(0.80f, 0.96f)
            highRes -> 1.12f
            else -> 1.0f
        }
        val finalScale = (autoScale * userScaleOverride).coerceIn(0.72f, 1.38f)

        val lbl = when {
            portrait -> "Portrait (Tesla-Style) · ${wPx}×${hPx}"
            ultrawide -> "Ultrawide · ${wPx}×${hPx}"
            highRes -> "2K QLED / FHD · ${wPx}×${hPx}"
            compact -> "Compact · ${wPx}×${hPx}"
            else -> "Standard HD · ${wPx}×${hPx}"
        }

        return DisplayProfile(
            widthPx = wPx,
            heightPx = hPx,
            density = d,
            widthDp = wDp,
            heightDp = hDp,
            aspect = aspect,
            isPortrait = portrait,
            isUltrawide = ultrawide,
            isCompact = compact,
            isHighRes = highRes,
            scale = finalScale,
            label = lbl
        )
    }

    fun dockThicknessDp(profile: DisplayProfile): Int =
        ((if (profile.isPortrait) 74f else 82f) * profile.scale).toInt().coerceIn(60, 104)

    fun bottomBarHeightDp(profile: DisplayProfile): Int =
        ((if (profile.isCompact || profile.isUltrawide) 38f else 44f) * profile.scale).toInt().coerceIn(34, 56)

    fun appsGridColumns(profile: DisplayProfile): Int = when {
        profile.isPortrait -> 3
        profile.isUltrawide -> 6
        profile.widthDp >= 1100f -> 5
        else -> 4
    }

    fun allAppsGridColumns(profile: DisplayProfile): Int = when {
        profile.isPortrait -> 4
        profile.isUltrawide -> 7
        else -> 5
    }
}
