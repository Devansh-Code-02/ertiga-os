package com.ertigaos.headunit.theme

import android.graphics.Color
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.data.PrefsManager
import com.ertigaos.headunit.services.DayNightHelper

data class CarPlayPalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bgTop: Int,
    val bgBottom: Int,
    val dockBg: Int,
    val dockBorder: Int,
    val cardBg: Int,
    val cardBgAlt: Int,
    val cardBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val positive: Int,
    val warning: Int,
    val danger: Int,
    val mapBg: Int,
    val mapRoad: Int,
    val mapRoadMinor: Int,
    val chipBg: Int,
    val photoScrim: Int
)

object ThemeEngine {

    val allThemes: List<Pair<String, String>> = listOf(
        "carplay_dark" to "CarPlay Dark",
        "carplay_light" to "CarPlay Light",
        "premium_black" to "Premium Black",
        "blue_luxury" to "Blue Luxury",
        "silver_metallic" to "Silver Theme",
        "sunset_warm" to "Sunset Night"
    )

    fun resolve(prefs: PrefsManager, gpsLat: Double? = null, gpsLon: Double? = null): CarPlayPalette {
        val effectiveId = if (prefs.autoDayNight) {
            if (DayNightHelper.isNightTime(gpsLat, gpsLon)) {
                if (prefs.themeId == "carplay_light" || prefs.themeId == "silver_metallic") "carplay_dark" else prefs.themeId
            } else {
                if (prefs.themeId == "carplay_dark" || prefs.themeId == "premium_black" || prefs.themeId == "sunset_warm") "carplay_light" else prefs.themeId
            }
        } else {
            prefs.themeId
        }

        val base = when (effectiveId) {
            "carplay_light" -> CarPlayPalette(
                id = "carplay_light",
                name = "CarPlay Light",
                isDark = false,
                bgTop = 0xFFE9EEF5.toInt(),
                bgBottom = 0xFFD8E1EC.toInt(),
                dockBg = 0xE6F7F9FC.toInt(),
                dockBorder = 0x26000000,
                cardBg = 0xEBFFFFFF.toInt(),
                cardBgAlt = 0xD9F1F4F9.toInt(),
                cardBorder = 0x1F0F172A,
                textPrimary = 0xFF0F172A.toInt(),
                textSecondary = 0xFF475569.toInt(),
                textMuted = 0xFF64748B.toInt(),
                accent = 0xFF007AFF.toInt(),
                accentSoft = 0x24007AFF,
                positive = 0xFF16A34A.toInt(),
                warning = 0xFFD97706.toInt(),
                danger = 0xFFDC2626.toInt(),
                mapBg = 0xFFE5EAF0.toInt(),
                mapRoad = 0xFFFFFFFF.toInt(),
                mapRoadMinor = 0xFFD0D9E4.toInt(),
                chipBg = 0x140F172A,
                photoScrim = 0x99F1F5F9.toInt()
            )
            "premium_black" -> CarPlayPalette(
                id = "premium_black",
                name = "Premium Black",
                isDark = true,
                bgTop = 0xFF000000.toInt(),
                bgBottom = 0xFF0A0A0D.toInt(),
                dockBg = 0xE60B0B0F.toInt(),
                dockBorder = 0x24FFFFFF,
                cardBg = 0xD9121216.toInt(),
                cardBgAlt = 0xD919191F.toInt(),
                cardBorder = 0x22FFFFFF,
                textPrimary = 0xFFF8FAFC.toInt(),
                textSecondary = 0xFFA1A1AA.toInt(),
                textMuted = 0xFF71717A.toInt(),
                accent = 0xFF30D158.toInt(),
                accentSoft = 0x2E30D158,
                positive = 0xFF30D158.toInt(),
                warning = 0xFFFFD60A.toInt(),
                danger = 0xFFFF453A.toInt(),
                mapBg = 0xFF0A0C0E.toInt(),
                mapRoad = 0xFF282D35.toInt(),
                mapRoadMinor = 0xFF171A1F.toInt(),
                chipBg = 0x1FFFFFFF,
                photoScrim = 0xB8000000.toInt()
            )
            "blue_luxury" -> CarPlayPalette(
                id = "blue_luxury",
                name = "Blue Luxury",
                isDark = true,
                bgTop = 0xFF061529.toInt(),
                bgBottom = 0xFF0A2447.toInt(),
                dockBg = 0xE6071A33.toInt(),
                dockBorder = 0x2E38BDF8,
                cardBg = 0xD40B203D.toInt(),
                cardBgAlt = 0xD4102B4F.toInt(),
                cardBorder = 0x2E60A5FA,
                textPrimary = 0xFFF1F5F9.toInt(),
                textSecondary = 0xFFA9C3E6.toInt(),
                textMuted = 0xFF7094BF.toInt(),
                accent = 0xFF38BDF8.toInt(),
                accentSoft = 0x3338BDF8,
                positive = 0xFF34D399.toInt(),
                warning = 0xFFFBBF24.toInt(),
                danger = 0xFFFB7185.toInt(),
                mapBg = 0xFF071930.toInt(),
                mapRoad = 0xFF1E3F6B.toInt(),
                mapRoadMinor = 0xFF102A4B.toInt(),
                chipBg = 0x2438BDF8,
                photoScrim = 0xAD061529.toInt()
            )
            "silver_metallic" -> CarPlayPalette(
                id = "silver_metallic",
                name = "Silver Theme",
                isDark = false,
                bgTop = 0xFFD9DFE7.toInt(),
                bgBottom = 0xFFBEC6D1.toInt(),
                dockBg = 0xE6DCE1E8.toInt(),
                dockBorder = 0x2E1E293B,
                cardBg = 0xE6EFF2F6.toInt(),
                cardBgAlt = 0xDFE2E7EE.toInt(),
                cardBorder = 0x2B334155,
                textPrimary = 0xFF111827.toInt(),
                textSecondary = 0xFF374151.toInt(),
                textMuted = 0xFF6B7280.toInt(),
                accent = 0xFF2563EB.toInt(),
                accentSoft = 0x262563EB,
                positive = 0xFF15803D.toInt(),
                warning = 0xFFB45309.toInt(),
                danger = 0xFFB91C1C.toInt(),
                mapBg = 0xFFD5DCE5.toInt(),
                mapRoad = 0xFFFFFFFF.toInt(),
                mapRoadMinor = 0xFFC0C9D4.toInt(),
                chipBg = 0x18111827,
                photoScrim = 0x99DDE3EB.toInt()
            )
            "sunset_warm" -> CarPlayPalette(
                id = "sunset_warm",
                name = "Sunset Night",
                isDark = true,
                bgTop = 0xFF140D09.toInt(),
                bgBottom = 0xFF0A0605.toInt(),
                dockBg = 0xEB1B120D.toInt(),
                dockBorder = 0x2EFF9F0A,
                cardBg = 0xDF221712.toInt(),
                cardBgAlt = 0xDF2B1D16.toInt(),
                cardBorder = 0x26FFB340,
                textPrimary = 0xFFFFF4E6.toInt(),
                textSecondary = 0xFFD6B99B.toInt(),
                textMuted = 0xFF9C8066.toInt(),
                accent = 0xFFFF9F0A.toInt(),
                accentSoft = 0x33FF9F0A,
                positive = 0xFF4ADE80.toInt(),
                warning = 0xFFFBBF24.toInt(),
                danger = 0xFFFB7185.toInt(),
                mapBg = 0xFF17100C.toInt(),
                mapRoad = 0xFF3E2D22.toInt(),
                mapRoadMinor = 0xFF241A13.toInt(),
                chipBg = 0x24FFB340,
                photoScrim = 0xB80E0805.toInt()
            )
            else -> CarPlayPalette(
                id = "carplay_dark",
                name = "CarPlay Dark",
                isDark = true,
                bgTop = 0xFF11151E.toInt(),
                bgBottom = 0xFF0A0D14.toInt(),
                dockBg = 0xEB181C26.toInt(),
                dockBorder = 0x22FFFFFF,
                cardBg = 0xDF1C212E.toInt(),
                cardBgAlt = 0xDF242A3A.toInt(),
                cardBorder = 0x1FFFFFFF,
                textPrimary = 0xFFF8FAFC.toInt(),
                textSecondary = 0xFFB4BED0.toInt(),
                textMuted = 0xFF7D889D.toInt(),
                accent = 0xFF0A84FF.toInt(),
                accentSoft = 0x2E0A84FF,
                positive = 0xFF30D158.toInt(),
                warning = 0xFFFF9F0A.toInt(),
                danger = 0xFFFF453A.toInt(),
                mapBg = 0xFF151C26.toInt(),
                mapRoad = 0xFF303B4E.toInt(),
                mapRoadMinor = 0xFF1F2735.toInt(),
                chipBg = 0x1DFFFFFF,
                photoScrim = 0xA80B0E14.toInt()
            )
        }

        if (!prefs.syncAccentToPaint) return base

        val gen = ErtigaCatalog.findGeneration(prefs.selectedGenId)
        val col = ErtigaCatalog.findColour(gen, prefs.selectedColourId)
        val raw = col.hex
        val r = Color.red(raw)
        val g = Color.green(raw)
        val b = Color.blue(raw)
        val lum = (0.299 * r + 0.587 * g + 0.114 * b)
        val safeAccent = when {
            base.isDark && lum < 55 -> Color.rgb((r + 120).coerceAtMost(255), (g + 120).coerceAtMost(255), (b + 120).coerceAtMost(255))
            !base.isDark && lum > 215 -> base.accent
            else -> raw
        }
        val soft = Color.argb(if (base.isDark) 52 else 38, Color.red(safeAccent), Color.green(safeAccent), Color.blue(safeAccent))
        return base.copy(accent = safeAccent, accentSoft = soft)
    }
}
