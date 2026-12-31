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
 * Authentic Apple CarPlay vertical frosted-glass dock (86dp wide).
 * Supports Left-hand (default) or Right-hand (India RHD friendly) mounting.
 */
class CarPlayDockView(
    context: Context,
    private val onNavigate: (String) -> Unit,
    private val onGridOrHome: () -> Unit,
    private val onClockClick: () -> Unit
) : LinearLayout(context) {

    private val clockView: TextView
    private val wifiIcon: ImageView
    private val gpsDot: View
    private val btIcon: ImageView
    private val navSlot: FrameLayout
    private val musicSlot: FrameLayout
    private val phoneSlot: FrameLayout
    private val gridBtn: FrameLayout
    private val gridIcon: ImageView
    private val activeIndicatorNav: View
    private val activeIndicatorMusic: View
    private val activeIndicatorPhone: View

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(UiKit.dp(context, 8), UiKit.dp(context, 12), UiKit.dp(context, 8), UiKit.dp(context, 12))

        // Top: CarPlay Clock + Signal stack
        clockView = UiKit.text(context, "10:15", 19f, 0xFFFFFFFF.toInt(), bold = true, tabular = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(context, 4), 0, UiKit.dp(context, 6))
            isClickable = true
            setOnClickListener { onClockClick() }
        }
        addView(clockView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val sigRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, UiKit.dp(context, 12))
        }
        wifiIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_wifi)
            layoutParams = LayoutParams(UiKit.dp(context, 14), UiKit.dp(context, 14)).apply { marginEnd = UiKit.dp(context, 6) }
        }
        btIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_bluetooth)
            layoutParams = LayoutParams(UiKit.dp(context, 14), UiKit.dp(context, 14)).apply { marginEnd = UiKit.dp(context, 6) }
        }
        gpsDot = UiKit.statusDot(context, 0xFF64748B.toInt(), 7)
        sigRow.addView(wifiIcon)
        sigRow.addView(btIcon)
        sigRow.addView(gpsDot)
        addView(sigRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        // Flexible spacer
        addView(View(context), LayoutParams(1, 0, 1f))

        // 3 Pinned Apple CarPlay Recents Icons (Maps / Music / Phone)
        activeIndicatorNav = UiKit.statusDot(context, 0xFFFFFFFF.toInt(), 4)
        activeIndicatorMusic = UiKit.statusDot(context, 0xFFFFFFFF.toInt(), 4)
        activeIndicatorPhone = UiKit.statusDot(context, 0xFFFFFFFF.toInt(), 4)

        navSlot = makeDockItem(R.drawable.ic_nav, 0xFF34C759.toInt(), 0xFF0A84FF.toInt(), activeIndicatorNav) { onNavigate("nav") }
        musicSlot = makeDockItem(R.drawable.ic_music, 0xFFFF375F.toInt(), 0xFFFA2D48.toInt(), activeIndicatorMusic) { onNavigate("music") }
        phoneSlot = makeDockItem(R.drawable.ic_phone, 0xFF32D74B.toInt(), 0xFF20A53A.toInt(), activeIndicatorPhone) { onNavigate("phone") }

        addView(navSlot)
        addView(spacer(14))
        addView(musicSlot)
        addView(spacer(14))
        addView(phoneSlot)

        addView(View(context), LayoutParams(1, 0, 1f))

        // Bottom: Iconic CarPlay Grid / Split Dashboard button
        gridBtn = FrameLayout(context).apply {
            val sz = UiKit.dp(context, 50)
            layoutParams = LayoutParams(sz, sz)
            isClickable = true
            isFocusable = true
            setOnClickListener { onGridOrHome() }
        }
        gridIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_grid)
            val pad = UiKit.dp(context, 12)
            setPadding(pad, pad, pad, pad)
        }
        gridBtn.addView(gridIcon, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        addView(gridBtn)
    }

    private fun makeDockItem(
        iconRes: Int,
        topCol: Int,
        botCol: Int,
        indicator: View,
        onClick: () -> Unit
    ): FrameLayout {
        val wrap = FrameLayout(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, UiKit.dp(context, 56))
            isClickable = true
            setOnClickListener { onClick() }
        }
        val icon = UiKit.squircleIcon(context, iconRes, topCol, botCol, 52, 0.23f)
        icon.setOnClickListener { onClick() }
        wrap.addView(icon, FrameLayout.LayoutParams(UiKit.dp(context, 52), UiKit.dp(context, 52), Gravity.CENTER))
        wrap.addView(indicator, FrameLayout.LayoutParams(UiKit.dp(context, 5), UiKit.dp(context, 5), Gravity.START or Gravity.CENTER_VERTICAL))
        return wrap
    }

    private fun spacer(dp: Int) = View(context).apply { layoutParams = LayoutParams(1, UiKit.dp(context, dp)) }

    fun applyState(
        p: CarPlayPalette,
        clockText: String,
        activeScreen: String,
        wifiOn: Boolean,
        hasInternet: Boolean,
        btConnected: Boolean,
        btEnabled: Boolean,
        gpsFix: Boolean
    ) {
        background = UiKit.roundedBg(
            fillColor = p.dockBg,
            radiusPx = UiKit.dp(context, 24).toFloat(),
            strokeColor = p.dockBorder,
            strokeWidthPx = UiKit.dp(context, 1).coerceAtLeast(1)
        )
        clockView.text = clockText
        clockView.setTextColor(p.textPrimary)

        wifiIcon.setColorFilter(
            when {
                hasInternet -> p.positive
                wifiOn -> p.textPrimary
                else -> p.textMuted
            }
        )
        btIcon.setColorFilter(
            when {
                btConnected -> p.accent
                btEnabled -> p.textSecondary
                else -> p.textMuted
            }
        )
        gpsDot.background = UiKit.roundedBg(
            if (gpsFix) p.positive else p.warning,
            UiKit.dp(context, 4).toFloat()
        )

        activeIndicatorNav.visibility = if (activeScreen == "nav") View.VISIBLE else View.INVISIBLE
        activeIndicatorMusic.visibility = if (activeScreen == "music") View.VISIBLE else View.INVISIBLE
        activeIndicatorPhone.visibility = if (activeScreen == "phone") View.VISIBLE else View.INVISIBLE
        activeIndicatorNav.background = UiKit.roundedBg(p.accent, 4f)
        activeIndicatorMusic.background = UiKit.roundedBg(p.accent, 4f)
        activeIndicatorPhone.background = UiKit.roundedBg(p.accent, 4f)

        gridIcon.setImageResource(
            if (activeScreen == "home") R.drawable.ic_grid else R.drawable.ic_dashboard
        )
        gridIcon.setColorFilter(p.textPrimary)
        gridBtn.background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.dp(context, 15).toFloat()), p.isDark)
    }
}
