package com.ertigaos.headunit.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ertigaos.headunit.R
import com.ertigaos.headunit.theme.CarPlayPalette

/**
 * Slim universal CarPlay bottom navigation bar.
 * Scrolls gracefully on narrow/portrait/compact 1024x600 displays so zero items ever clip.
 */
class BottomBarView(
    context: Context,
    private val onNavigate: (String) -> Unit,
    private val onToggleTheme: () -> Unit
) : LinearLayout(context) {

    private data class TabItem(val key: String, val label: String, val iconRes: Int)

    private val tabs = listOf(
        TabItem("home", "Home", R.drawable.ic_dashboard),
        TabItem("apps", "Apps", R.drawable.ic_grid),
        TabItem("nav", "Nav", R.drawable.ic_nav),
        TabItem("music", "Music", R.drawable.ic_music),
        TabItem("phone", "Phone", R.drawable.ic_phone),
        TabItem("vehicle", "Ertiga", R.drawable.ic_car),
        TabItem("obd", "OBD", R.drawable.ic_obd),
        TabItem("gallery", "Gallery", R.drawable.ic_gallery),
        TabItem("settings", "Settings", R.drawable.ic_settings)
    )

    private val tabViews = mutableListOf<Triple<String, LinearLayout, Pair<ImageView, TextView>>>()
    private val dateText: TextView
    private val themeBtn: ImageView

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(UiKit.sdp(context, 8f), UiKit.sdp(context, 3f), UiKit.sdp(context, 8f), UiKit.sdp(context, 3f))

        val hScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        val tabRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        tabs.forEach { t ->
            val item = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(UiKit.sdp(context, 9f), UiKit.sdp(context, 5f), UiKit.sdp(context, 9f), UiKit.sdp(context, 5f))
                isClickable = true
                isFocusable = true
                setOnClickListener { onNavigate(t.key) }
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, UiKit.sdp(context, 34f)).apply {
                    marginEnd = UiKit.sdp(context, 3f)
                }
            }
            val iv = ImageView(context).apply {
                setImageResource(t.iconRes)
                val sz = UiKit.sdp(context, 15f)
                layoutParams = LayoutParams(sz, sz).apply { marginEnd = UiKit.sdp(context, 5f) }
            }
            val tv = UiKit.text(context, t.label, 11.5f, 0xFFFFFFFF.toInt(), bold = true, singleLine = true)
            item.addView(iv)
            item.addView(tv)
            tabRow.addView(item)
            tabViews.add(Triple(t.key, item, iv to tv))
        }
        hScroll.addView(tabRow)
        addView(hScroll, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        dateText = UiKit.text(context, "Thu, 31 Dec", 11.5f, 0xFFFFFFFF.toInt(), bold = false, tabular = true, singleLine = true).apply {
            setPadding(UiKit.sdp(context, 8f), 0, UiKit.sdp(context, 8f), 0)
        }
        addView(dateText)

        themeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_moon)
            val sz = UiKit.sdp(context, 30f)
            layoutParams = LayoutParams(sz, sz)
            val pad = UiKit.sdp(context, 6f)
            setPadding(pad, pad, pad, pad)
            isClickable = true
            isFocusable = true
            setOnClickListener { onToggleTheme() }
        }
        addView(themeBtn)
    }

    fun applyState(p: CarPlayPalette, activeScreen: String, dateLabel: String) {
        background = UiKit.roundedBg(
            fillColor = p.dockBg,
            radiusPx = UiKit.sdp(context, 18f).toFloat(),
            strokeColor = p.dockBorder,
            strokeWidthPx = UiKit.dp(context, 1).coerceAtLeast(1)
        )
        tabViews.forEach { (key, box, pair) ->
            val (iv, tv) = pair
            val selected = key == activeScreen
            box.background = if (selected) {
                UiKit.ripple(UiKit.roundedBg(p.accentSoft, UiKit.sdp(context, 14f).toFloat()), p.isDark)
            } else {
                UiKit.ripple(UiKit.roundedBg(0x00000000, UiKit.sdp(context, 14f).toFloat()), p.isDark)
            }
            val fg = if (selected) p.accent else p.textSecondary
            iv.setColorFilter(fg)
            tv.setTextColor(fg)
        }
        dateText.text = dateLabel
        dateText.setTextColor(p.textSecondary)
        themeBtn.setImageResource(if (p.isDark) R.drawable.ic_sun else R.drawable.ic_moon)
        themeBtn.setColorFilter(p.textPrimary)
        themeBtn.background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.sdp(context, 15f).toFloat()), p.isDark)
    }
}
