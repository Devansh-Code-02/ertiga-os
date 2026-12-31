package com.ertigaos.headunit.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ertigaos.headunit.R
import com.ertigaos.headunit.theme.CarPlayPalette

/**
 * Universal Apple CarPlay frosted-glass dock.
 * - Landscape / Ultrawide / 2K: Vertical rail (Left or Right for India RHD).
 * - Portrait (Tesla-Style): Horizontal top dock bar.
 * Includes customizable 3 pinned slots, live Voice Assistant mic button, and Grid/Dashboard toggle.
 */
class CarPlayDockView(
    context: Context,
    private val onNavigate: (String) -> Unit,
    private val onGridOrHome: () -> Unit,
    private val onClockClick: () -> Unit,
    private val onVoiceClick: () -> Unit
) : LinearLayout(context) {

    private var lastPortrait: Boolean? = null
    private var lastSlots: Triple<String, String, String>? = null

    private var clockView: TextView? = null
    private var wifiIcon: ImageView? = null
    private var btIcon: ImageView? = null
    private var gpsDot: View? = null
    private var micBtn: FrameLayout? = null
    private var micIcon: ImageView? = null
    private var gridBtn: FrameLayout? = null
    private var gridIcon: ImageView? = null
    private val slotIndicators = mutableMapOf<String, View>()

    private fun slotMeta(key: String): Triple<Int, Int, Int> = when (key) {
        "music" -> Triple(R.drawable.ic_music, 0xFFFF375F.toInt(), 0xFFFA2D48.toInt())
        "phone" -> Triple(R.drawable.ic_phone, 0xFF32D74B.toInt(), 0xFF20A53A.toInt())
        "radio" -> Triple(R.drawable.ic_radio, 0xFFFF9F0A.toInt(), 0xFFFF5E00.toInt())
        "vehicle" -> Triple(R.drawable.ic_car, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt())
        "gallery" -> Triple(R.drawable.ic_gallery, 0xFFBF5AF2.toInt(), 0xFF8E44AD.toInt())
        "weather" -> Triple(R.drawable.ic_weather, 0xFF5AC8FA.toInt(), 0xFF007AFF.toInt())
        "obd" -> Triple(R.drawable.ic_obd, 0xFFFF6B35.toInt(), 0xFFD9480F.toInt())
        "carplay" -> Triple(R.drawable.ic_dashboard, 0xFF34C759.toInt(), 0xFF0A84FF.toInt())
        else -> Triple(R.drawable.ic_nav, 0xFF34C759.toInt(), 0xFF0A84FF.toInt())
    }

    private fun rebuild(isPortrait: Boolean, slots: Triple<String, String, String>) {
        removeAllViews()
        slotIndicators.clear()
        lastPortrait = isPortrait
        lastSlots = slots

        orientation = if (isPortrait) HORIZONTAL else VERTICAL
        gravity = Gravity.CENTER
        val padH = UiKit.sdp(context, if (isPortrait) 12f else 8f)
        val padV = UiKit.sdp(context, if (isPortrait) 8f else 10f)
        setPadding(padH, padV, padH, padV)

        // Clock + Signal cluster
        val clockCluster = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { onClockClick() }
        }
        val clk = UiKit.text(context, "10:15", if (isPortrait) 17f else 18f, 0xFFFFFFFF.toInt(), bold = true, tabular = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, UiKit.sdp(context, 4f))
        }
        val sigRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        val wf = ImageView(context).apply {
            setImageResource(R.drawable.ic_wifi)
            val sz = UiKit.sdp(context, 13f)
            layoutParams = LayoutParams(sz, sz).apply { marginEnd = UiKit.sdp(context, 5f) }
        }
        val bt = ImageView(context).apply {
            setImageResource(R.drawable.ic_bluetooth)
            val sz = UiKit.sdp(context, 13f)
            layoutParams = LayoutParams(sz, sz).apply { marginEnd = UiKit.sdp(context, 5f) }
        }
        val gd = UiKit.statusDot(context, 0xFF64748B.toInt(), 7)
        sigRow.addView(wf); sigRow.addView(bt); sigRow.addView(gd)
        clockCluster.addView(clk)
        clockCluster.addView(sigRow)
        addView(clockCluster, if (isPortrait) LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT) else LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        clockView = clk; wifiIcon = wf; btIcon = bt; gpsDot = gd

        addView(View(context), if (isPortrait) LayoutParams(0, 1, 1f) else LayoutParams(1, 0, 1f))

        // 3 customizable pinned squircle icons
        val iconDp = if (isPortrait) 44 else 48
        listOf(slots.first, slots.second, slots.third).forEachIndexed { i, key ->
            val (iconRes, c1, c2) = slotMeta(key)
            val indicator = UiKit.statusDot(context, 0xFFFFFFFF.toInt(), 4)
            slotIndicators[key] = indicator

            val wrap = FrameLayout(context).apply {
                val sz = UiKit.sdp(context, (iconDp + 6).toFloat())
                layoutParams = if (isPortrait) LayoutParams(sz, sz) else LayoutParams(LayoutParams.MATCH_PARENT, sz)
                isClickable = true
                setOnClickListener { onNavigate(key) }
            }
            val sq = UiKit.squircleIcon(context, iconRes, c1, c2, iconDp, 0.23f)
            sq.setOnClickListener { onNavigate(key) }
            wrap.addView(sq, FrameLayout.LayoutParams(UiKit.sdp(context, iconDp.toFloat()), UiKit.sdp(context, iconDp.toFloat()), Gravity.CENTER))
            wrap.addView(indicator, FrameLayout.LayoutParams(UiKit.sdp(context, 5f), UiKit.sdp(context, 5f), if (isPortrait) Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL else Gravity.START or Gravity.CENTER_VERTICAL))
            addView(wrap)
            if (i < 2) {
                val gap = UiKit.sdp(context, 10f)
                addView(View(context), if (isPortrait) LayoutParams(gap, 1) else LayoutParams(1, gap))
            }
        }

        addView(View(context), if (isPortrait) LayoutParams(0, 1, 1f) else LayoutParams(1, 0, 1f))

        // Voice Assistant Mic Button
        val btnSz = UiKit.sdp(context, 42f)
        val mb = FrameLayout(context).apply {
            layoutParams = if (isPortrait) LayoutParams(btnSz, btnSz).apply { marginEnd = UiKit.sdp(context, 8f) } else LayoutParams(btnSz, btnSz).apply { bottomMargin = UiKit.sdp(context, 8f) }
            isClickable = true
            isFocusable = true
            setOnClickListener { onVoiceClick() }
        }
        val mi = ImageView(context).apply {
            setImageResource(R.drawable.ic_mic)
            val pad = UiKit.sdp(context, 10f)
            setPadding(pad, pad, pad, pad)
        }
        mb.addView(mi, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        addView(mb)
        micBtn = mb; micIcon = mi

        // Grid / Split Dashboard Toggle
        val gb = FrameLayout(context).apply {
            layoutParams = LayoutParams(btnSz, btnSz)
            isClickable = true
            isFocusable = true
            setOnClickListener { onGridOrHome() }
        }
        val gi = ImageView(context).apply {
            setImageResource(R.drawable.ic_grid)
            val pad = UiKit.sdp(context, 10f)
            setPadding(pad, pad, pad, pad)
        }
        gb.addView(gi, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        addView(gb)
        gridBtn = gb; gridIcon = gi
    }

    fun applyState(
        p: CarPlayPalette,
        isPortrait: Boolean,
        slots: Triple<String, String, String>,
        clockText: String,
        activeScreen: String,
        wifiOn: Boolean,
        hasInternet: Boolean,
        btConnected: Boolean,
        btEnabled: Boolean,
        gpsFix: Boolean
    ) {
        if (lastPortrait != isPortrait || lastSlots != slots) {
            rebuild(isPortrait, slots)
        }
        background = UiKit.roundedBg(
            fillColor = p.dockBg,
            radiusPx = UiKit.sdp(context, 22f).toFloat(),
            strokeColor = p.dockBorder,
            strokeWidthPx = UiKit.dp(context, 1).coerceAtLeast(1)
        )
        clockView?.text = clockText
        clockView?.setTextColor(p.textPrimary)

        wifiIcon?.setColorFilter(when { hasInternet -> p.positive; wifiOn -> p.textPrimary; else -> p.textMuted })
        btIcon?.setColorFilter(when { btConnected -> p.accent; btEnabled -> p.textSecondary; else -> p.textMuted })
        gpsDot?.background = UiKit.roundedBg(if (gpsFix) p.positive else p.warning, UiKit.sdp(context, 4f).toFloat())

        slotIndicators.forEach { (key, dot) ->
            dot.visibility = if (activeScreen == key) View.VISIBLE else View.INVISIBLE
            dot.background = UiKit.roundedBg(p.accent, 6f)
        }

        micIcon?.setColorFilter(p.accent)
        micBtn?.background = UiKit.ripple(UiKit.roundedBg(p.accentSoft, UiKit.sdp(context, 21f).toFloat()), p.isDark)

        gridIcon?.setImageResource(if (activeScreen == "home") R.drawable.ic_grid else R.drawable.ic_dashboard)
        gridIcon?.setColorFilter(p.textPrimary)
        gridBtn?.background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.sdp(context, 14f).toFloat()), p.isDark)
    }
}
