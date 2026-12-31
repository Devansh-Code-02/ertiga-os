package com.ertigaos.headunit.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.ertigaos.headunit.R
import com.ertigaos.headunit.theme.CarPlayPalette

/**
 * Slim CarPlay-style bottom navigation bar & status strip tuned for 1280x720 landscape height.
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
        TabItem("gallery", "Gallery", R.drawable.ic_gallery),
        TabItem("settings", "Settings", R.drawable.ic_settings)
    )

    private val tabViews = mutableListOf<Triple<String, LinearLayout, Pair<ImageView, TextView>>>()
    private val dateText: TextView
    private val themeBtn: ImageView

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(UiKit.dp(context, 10), UiKit.dp(context, 4), UiKit.dp(context, 10), UiKit.dp(context, 4))

        tabs.forEach { t ->
            val item = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(UiKit.dp(context, 10), UiKit.dp(context, 6), UiKit.dp(context, 10), UiKit.dp(context, 6))
                isClickable = true
                isFocusable = true
                setOnClickListener { onNavigate(t.key) }
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, UiKit.dp(context, 36)).apply {
                    marginEnd = UiKit.dp(context, 4)
                }
            }
            val iv = ImageView(context).apply {
                setImageResource(t.iconRes)
                layoutParams = LayoutParams(UiKit.dp(context, 16), UiKit.dp(context, 16)).apply {
                    marginEnd = UiKit.dp(context, 6)
                }
            }
            val tv = UiKit.text(context, t.label, 12f, 0xFFFFFFFF.toInt(), bold = true, singleLine = true)
            item.addView(iv)
            item.addView(tv)
            addView(item)
            tabViews.add(Triple(t.key, item, iv to tv))
        }

        addView(View(context), LayoutParams(0, 1, 1f))

        dateText = UiKit.text(context, "Thu, 31 Dec", 12f, 0xFFFFFFFF.toInt(), bold = false, tabular = true, singleLine = true).apply {
            setPadding(UiKit.dp(context, 8), 0, UiKit.dp(context, 10), 0)
        }
        addView(dateText)

        themeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_moon)
            val sz = UiKit.dp(context, 32)
            layoutParams = LayoutParams(sz, sz)
            val pad = UiKit.dp(context, 7)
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
            radiusPx = UiKit.dp(context, 18).toFloat(),
            strokeColor = p.dockBorder,
            strokeWidthPx = UiKit.dp(context, 1).coerceAtLeast(1)
        )
        tabViews.forEach { (key, box, pair) ->
            val (iv, tv) = pair
            val selected = key == activeScreen
            box.background = if (selected) {
                UiKit.ripple(UiKit.roundedBg(p.accentSoft, UiKit.dp(context, 14).toFloat()), p.isDark)
            } else {
                UiKit.ripple(UiKit.roundedBg(0x00000000, UiKit.dp(context, 14).toFloat()), p.isDark)
            }
            val fg = if (selected) p.accent else p.textSecondary
            iv.setColorFilter(fg)
            tv.setTextColor(fg)
        }
        dateText.text = dateLabel
        dateText.setTextColor(p.textSecondary)
        themeBtn.setImageResource(if (p.isDark) R.drawable.ic_sun else R.drawable.ic_moon)
        themeBtn.setColorFilter(p.textPrimary)
        themeBtn.background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.dp(context, 16).toFloat()), p.isDark)
    }
}
