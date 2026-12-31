package com.ertigaos.headunit.ui.screens

import android.content.Context
import android.graphics.Color
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import com.ertigaos.headunit.R
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.data.ErtigaPhotoCatalog
import com.ertigaos.headunit.data.PhotoViewAngle
import com.ertigaos.headunit.theme.CarPlayPalette
import com.ertigaos.headunit.theme.ThemeEngine
import com.ertigaos.headunit.ui.UiKit

object GalleryAndSettingsScreens {

    // ====================== WEATHER ======================
    fun buildWeather(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val w = s.weather
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Weather", if (w.available) "${w.locationLabel} · ${if (w.isCached) "Offline Cache" else "Live"}" else "Connect to Wi-Fi for live forecast") {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        val current = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 20), UiKit.dp(ctx, 20), UiKit.dp(ctx, 20))
        }
        current.addView(UiKit.squircleIcon(ctx, R.drawable.ic_weather, 0xFF5AC8FA.toInt(), 0xFF007AFF.toInt(), 68, 0.22f))
        current.addView(UiKit.text(ctx, if (w.available) "${w.tempC}°C" else "--°C", 48f, p.textPrimary, bold = true, tabular = true).apply {
            setPadding(0, UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 4))
        })
        current.addView(UiKit.text(ctx, if (w.available) w.condition else "No Weather Data", 17f, p.textSecondary, bold = true))
        if (w.available) {
            current.addView(UiKit.text(ctx, "Feels ${w.feelsLikeC}°C · Humidity ${w.humidityPct}% · Wind ${w.windKmh} km/h", 12f, p.textMuted).apply {
                setPadding(0, UiKit.sdp(ctx, 6f), 0, UiKit.sdp(ctx, 4f))
            })
        }
        val sunLat = if (s.gps.hasFix) s.gps.latitude else s.prefs.homeCityLat
        val sunLon = if (s.gps.hasFix) s.gps.longitude else s.prefs.homeCityLon
        current.addView(UiKit.text(ctx, com.ertigaos.headunit.services.DayNightHelper.sunriseSunsetText(sunLat, sunLon), 11.5f, p.accent, bold = true).apply {
            setPadding(0, 0, 0, UiKit.sdp(ctx, 12f))
        })
        val btnRowW = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        btnRowW.addView(UiKit.pillButton(ctx, "Refresh Now", R.drawable.ic_refresh, p.accent, Color.WHITE, true, 42) {
            host.onRefreshWeather()
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.sdp(ctx, 42f)).apply { marginEnd = UiKit.sdp(ctx, 8f) } })
        btnRowW.addView(UiKit.pillButton(ctx, "City: ${s.prefs.homeCityName}", R.drawable.ic_pin, p.chipBg, p.textPrimary, p.isDark, 42) {
            host.pickHomeCity()
        })
        current.addView(btnRowW)
        row.addView(current, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.48f).apply { marginEnd = gap })

        val fc = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 18), UiKit.dp(ctx, 18), UiKit.dp(ctx, 18))
        }
        fc.addView(UiKit.text(ctx, "4-DAY FORECAST (OPEN-METEO)", 11f, p.accent, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(ctx, 12))
        })
        if (w.forecast.isEmpty()) {
            fc.addView(UiKit.text(ctx, "No cached forecast yet. When internet is connected, weather updates automatically using real GPS coordinates.", 13f, p.textSecondary))
        } else {
            w.forecast.forEach { d ->
                val line = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = UiKit.roundedBg(p.chipBg, UiKit.dp(ctx, 14).toFloat())
                    setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 12), UiKit.dp(ctx, 14), UiKit.dp(ctx, 12))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = UiKit.dp(ctx, 8)
                    }
                }
                line.addView(UiKit.text(ctx, d.dayLabel, 14f, p.textPrimary, bold = true), LinearLayout.LayoutParams(UiKit.dp(ctx, 74), LinearLayout.LayoutParams.WRAP_CONTENT))
                line.addView(UiKit.text(ctx, d.condition, 13f, p.textSecondary, singleLine = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                line.addView(UiKit.text(ctx, "${d.highC}° / ${d.lowC}°", 14f, p.textPrimary, bold = true, tabular = true))
                fc.addView(line)
            }
        }
        row.addView(fc, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.52f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== REAL ERTIGA GALLERY & VEHICLE PERSONALISATION ======================
    private var selectedAngleFilter: PhotoViewAngle? = null

    fun buildGallery(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val gen = ErtigaCatalog.findGeneration(s.prefs.selectedGenId)
        val col = ErtigaCatalog.findColour(gen, s.prefs.selectedColourId)

        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(
            ctx, p,
            "Maruti Suzuki Ertiga Gallery",
            "${s.prefs.selectedYear} ${gen.label} · ${s.prefs.selectedVariant} · ${col.name}"
        ) { host.navigate("home") })

        val mainRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        // LEFT: Real Photo Showcase + Angle Filter + Attribution
        val left = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12), UiKit.dp(ctx, 12))
        }

        val genPhotosAll = ErtigaPhotoCatalog.forGeneration(gen.id)
        val filtered = selectedAngleFilter?.let { ang -> genPhotosAll.filter { it.angle == ang } }
            ?.takeIf { it.isNotEmpty() } ?: genPhotosAll
        val currentPhoto = filtered.firstOrNull { it.id == s.prefs.selectedPhotoId } ?: filtered.first()

        // Photo preview box
        val photoFrame = FrameLayout(ctx).apply {
            background = UiKit.gradientBg(col.hex, p.bgBottom, UiKit.dp(ctx, 18).toFloat(), p.cardBorder, 1)
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }
        val iv = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        val statusLabel = UiKit.text(ctx, "Loading real Ertiga photograph...", 12.5f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 10), UiKit.dp(ctx, 16), UiKit.dp(ctx, 10))
            background = UiKit.roundedBg(0xAA0B0E14.toInt(), UiKit.dp(ctx, 14).toFloat())
        }
        photoFrame.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        photoFrame.addView(statusLabel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        host.getPhotoLoader().load(currentPhoto, 1280, allowNetwork = s.wifi.hasInternet || s.prefs.autoFetchPhotosWifi) { bmp, _ ->
            if (bmp != null) {
                iv.setImageBitmap(bmp)
                statusLabel.visibility = View.GONE
            } else {
                statusLabel.visibility = View.VISIBLE
                statusLabel.text = "Offline: Photo not yet cached\n${currentPhoto.title}\nConnect Wi-Fi or run fetch_ertiga_photos.py"
            }
        }

        // Caption overlay at bottom of photo
        val cap = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.roundedBg(0xB8090C12.toInt(), UiKit.dp(ctx, 14).toFloat())
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 7), UiKit.dp(ctx, 12), UiKit.dp(ctx, 7))
        }
        val capTxt = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        capTxt.addView(UiKit.text(ctx, "${currentPhoto.title}  ·  ${currentPhoto.angle.label}", 12.5f, Color.WHITE, bold = true, singleLine = true))
        capTxt.addView(UiKit.text(ctx, "Photo: ${currentPhoto.author} (${currentPhoto.license}) · Wikimedia Commons", 10f, 0xCCFFFFFF.toInt(), singleLine = true))
        cap.addView(capTxt, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        cap.addView(UiKit.pillButton(ctx, "Use BG", null, p.accent, Color.WHITE, true, 30) {
            s.prefs.selectedPhotoId = currentPhoto.id
            s.prefs.customWallpaperPath = null
            s.prefs.usePhotoAsBackground = true
            host.onBackgroundChanged()
            host.showToast("Set ${currentPhoto.title} as background")
        })
        photoFrame.addView(cap, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
            setMargins(UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 8), UiKit.dp(ctx, 8))
        })

        left.addView(photoFrame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Angle filter chips
        val angScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val angRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 6)) }
        angRow.addView(chip(ctx, p, "All (${genPhotosAll.size})", selectedAngleFilter == null) {
            selectedAngleFilter = null; host.navigate("gallery")
        })
        PhotoViewAngle.values().forEach { ang ->
            val cnt = genPhotosAll.count { it.angle == ang }
            if (cnt > 0) {
                angRow.addView(chip(ctx, p, "${ang.label} ($cnt)", selectedAngleFilter == ang) {
                    selectedAngleFilter = ang; host.navigate("gallery")
                })
            }
        }
        angScroll.addView(angRow)
        left.addView(angScroll)

        // Photo selector strip
        val stripScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val stripRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        filtered.forEach { ph ->
            val sel = ph.id == currentPhoto.id
            stripRow.addView(chip(ctx, p, "${ph.year} ${ph.angle.label}", sel) {
                s.prefs.selectedPhotoId = ph.id
                host.onBackgroundChanged()
                host.navigate("gallery")
            })
        }
        stripScroll.addView(stripRow)
        left.addView(stripScroll)

        mainRow.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f).apply { marginEnd = gap })

        // RIGHT: 4-Step Real Maruti Suzuki Ertiga Personalisation Selector
        val rightScroll = ScrollView(ctx).apply {
            background = UiKit.card(ctx, p, 24f)
            isVerticalScrollBarEnabled = false
        }
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14))
        }

        // 1. Generation
        right.addView(UiKit.text(ctx, "1. GENERATION", 10.5f, p.accent, bold = true))
        val genScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val genRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.dp(ctx, 6), 0, UiKit.dp(ctx, 10)) }
        ErtigaCatalog.generations.forEach { g ->
            genRow.addView(chip(ctx, p, "${g.shortLabel} (${g.yearRange})", g.id == gen.id) {
                s.prefs.selectedGenId = g.id
                s.prefs.selectedYear = g.years.last()
                s.prefs.selectedVariant = g.variants.first()
                s.prefs.selectedColourId = g.colours.first().id
                s.prefs.selectedPhotoId = ErtigaPhotoCatalog.forGeneration(g.id).first().id
                selectedAngleFilter = null
                host.onThemeChanged()
                host.onBackgroundChanged()
                host.navigate("gallery")
            })
        }
        genScroll.addView(genRow)
        right.addView(genScroll)

        // 2. Model Year
        right.addView(UiKit.text(ctx, "2. MODEL YEAR", 10.5f, p.accent, bold = true))
        val yrScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val yrRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.dp(ctx, 6), 0, UiKit.dp(ctx, 10)) }
        gen.years.forEach { y ->
            yrRow.addView(chip(ctx, p, y, y == s.prefs.selectedYear) {
                s.prefs.selectedYear = y; host.navigate("gallery")
            })
        }
        yrScroll.addView(yrRow)
        right.addView(yrScroll)

        // 3. Variant
        right.addView(UiKit.text(ctx, "3. VARIANT", 10.5f, p.accent, bold = true))
        val varScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val varRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.dp(ctx, 6), 0, UiKit.dp(ctx, 10)) }
        gen.variants.forEach { v ->
            varRow.addView(chip(ctx, p, v, v == s.prefs.selectedVariant) {
                s.prefs.selectedVariant = v; host.navigate("gallery")
            })
        }
        varScroll.addView(varRow)
        right.addView(varScroll)

        // 4. Exterior Colour (strictly accurate for selected generation!)
        right.addView(UiKit.text(ctx, "4. OFFICIAL EXTERIOR COLOUR (${gen.colours.size})", 10.5f, p.accent, bold = true))
        val colWrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, UiKit.dp(ctx, 6), 0, UiKit.dp(ctx, 10)) }
        gen.colours.forEach { c ->
            val sel = c.id == col.id
            val rowItem = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = UiKit.ripple(UiKit.roundedBg(if (sel) p.accentSoft else p.chipBg, UiKit.dp(ctx, 12).toFloat()), p.isDark)
                setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 7), UiKit.dp(ctx, 10), UiKit.dp(ctx, 7))
                isClickable = true
                setOnClickListener {
                    s.prefs.selectedColourId = c.id
                    host.onThemeChanged()
                    host.navigate("gallery")
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = UiKit.dp(ctx, 5)
                }
            }
            rowItem.addView(View(ctx).apply {
                val sz = UiKit.dp(ctx, 20)
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = UiKit.dp(ctx, 10) }
                background = UiKit.roundedBg(c.hex, sz / 2f, p.cardBorder, 2)
            })
            val tc = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            tc.addView(UiKit.text(ctx, c.name, 12.5f, if (sel) p.accent else p.textPrimary, bold = sel, singleLine = true))
            if (c.note.isNotBlank()) tc.addView(UiKit.text(ctx, c.note, 10f, p.textMuted, singleLine = true))
            rowItem.addView(tc, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (sel) rowItem.addView(UiKit.text(ctx, "ACTIVE", 10f, p.accent, bold = true))
            colWrap.addView(rowItem)
        }
        right.addView(colWrap)

        right.addView(UiKit.text(ctx, "${gen.platformNote}\n${gen.engineNote}\n${gen.wheelNote}", 11f, p.textSecondary).apply {
            setPadding(0, 0, 0, UiKit.dp(ctx, 10))
        })

        right.addView(UiKit.pillButton(ctx, "Pick Custom Wallpaper", R.drawable.ic_gallery, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.onPickCustomWallpaper()
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 40)))

        rightScroll.addView(right)
        mainRow.addView(rightScroll, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f))
        wrap.addView(mainRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== QUICK SETTINGS ======================
    fun buildQuickSettings(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Quick Settings", "Instant touch controls for driving") {
            host.navigate("home")
        })

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 18), UiKit.dp(ctx, 20), UiKit.dp(ctx, 18))
        }

        // Brightness bar
        card.addView(UiKit.text(ctx, "SCREEN BRIGHTNESS (${(s.prefs.windowBrightness * 100).toInt()}%)", 11f, p.accent, bold = true))
        val sb = SeekBar(ctx).apply {
            max = 85
            progress = ((s.prefs.windowBrightness - 0.15f) * 100f).toInt().coerceIn(0, 85)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) host.onBrightnessChanged(0.15f + progress / 100f)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        card.addView(sb, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = UiKit.dp(ctx, 8); bottomMargin = UiKit.dp(ctx, 16)
        })

        // Themes quick switch
        card.addView(UiKit.text(ctx, "THEME (INSTANT SWITCH)", 11f, p.accent, bold = true))
        val themeRow = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
        val tr = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 16)) }
        ThemeEngine.allThemes.forEach { (id, name) ->
            tr.addView(chip(ctx, p, name, s.prefs.themeId == id) {
                s.prefs.themeId = id; host.onThemeChanged()
            })
        }
        themeRow.addView(tr)
        card.addView(themeRow)

        // Toggle Pills
        val toggles = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        toggles.addView(UiKit.pillButton(ctx, if (s.prefs.dockOnRight) "Dock: Right (RHD)" else "Dock: Left (CarPlay)", R.drawable.ic_dashboard, p.chipBg, p.textPrimary, p.isDark, 44) {
            s.prefs.dockOnRight = !s.prefs.dockOnRight; host.onDockSideChanged()
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f).apply { marginEnd = UiKit.dp(ctx, 10) })
        toggles.addView(UiKit.pillButton(ctx, if (s.prefs.speedUnitMph) "Speed: MPH" else "Speed: KM/H", R.drawable.ic_car, p.chipBg, p.textPrimary, p.isDark, 44) {
            s.prefs.speedUnitMph = !s.prefs.speedUnitMph; host.navigate("quick")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f).apply { marginEnd = UiKit.dp(ctx, 10) })
        toggles.addView(UiKit.pillButton(ctx, if (s.prefs.use24Hour) "Clock: 24h" else "Clock: 12h", R.drawable.ic_clock, p.chipBg, p.textPrimary, p.isDark, 44) {
            s.prefs.use24Hour = !s.prefs.use24Hour; host.navigate("quick")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f))
        card.addView(toggles)

        card.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))

        // System Shortcuts Row
        val sysRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        sysRow.addView(UiKit.pillButton(ctx, "Wi-Fi", R.drawable.ic_wifi, p.accentSoft, p.accent, p.isDark, 44) {
            host.openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f).apply { marginEnd = UiKit.dp(ctx, 8) })
        sysRow.addView(UiKit.pillButton(ctx, "Bluetooth", R.drawable.ic_bluetooth, p.accentSoft, p.accent, p.isDark, 44) {
            host.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f).apply { marginEnd = UiKit.dp(ctx, 8) })
        sysRow.addView(UiKit.pillButton(ctx, "Sound", R.drawable.ic_music, p.accentSoft, p.accent, p.isDark, 44) {
            host.openSystemSettings(Settings.ACTION_SOUND_SETTINGS)
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f).apply { marginEnd = UiKit.dp(ctx, 8) })
        sysRow.addView(UiKit.pillButton(ctx, "All Settings", R.drawable.ic_settings, p.accent, Color.WHITE, true, 44) {
            host.navigate("settings")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 44), 1f))
        card.addView(sysRow)

        wrap.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== FULL 11-SECTION SETTINGS ======================
    private var selectedSettingsTab = "general"

    fun buildSettings(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Settings", "ERtiga OS v2.0.0 Universal · ${s.headUnit.platform} · ${s.display.label}") {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.sdp(ctx, 12f)

        val tabs = listOf(
            "general" to "General",
            "display" to "Display",
            "theme" to "Themes",
            "dock" to "Dock Slots",
            "wallpaper" to "Wallpaper",
            "gps" to "GPS & Speed",
            "bt" to "Bluetooth",
            "wifi" to "Wi-Fi",
            "music" to "Audio & EQ",
            "startup" to "Startup",
            "perms" to "Permissions",
            "about" to "About"
        )

        val tabScroll = ScrollView(ctx).apply {
            background = UiKit.card(ctx, p, 22f)
            isVerticalScrollBarEnabled = false
        }
        val tabCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.sdp(ctx, 8f), UiKit.sdp(ctx, 8f), UiKit.sdp(ctx, 8f), UiKit.sdp(ctx, 8f))
        }
        tabs.forEach { (id, lbl) ->
            val sel = id == selectedSettingsTab
            tabCol.addView(UiKit.text(ctx, lbl, 13f, if (sel) Color.WHITE else p.textPrimary, bold = sel).apply {
                background = UiKit.ripple(UiKit.roundedBg(if (sel) p.accent else 0x00000000, UiKit.sdp(ctx, 12f).toFloat()), if (sel) true else p.isDark)
                setPadding(UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f), UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f))
                isClickable = true
                setOnClickListener { selectedSettingsTab = id; host.navigate("settings") }
            })
        }
        tabScroll.addView(tabCol)
        row.addView(tabScroll, LinearLayout.LayoutParams(UiKit.sdp(ctx, 160f), LinearLayout.LayoutParams.MATCH_PARENT).apply { marginEnd = gap })

        val detailScroll = ScrollView(ctx).apply { background = UiKit.card(ctx, p, 24f) }
        val detail = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.sdp(ctx, 18f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 18f), UiKit.sdp(ctx, 16f))
        }

        when (selectedSettingsTab) {
            "general" -> {
                detail.addView(secTitle(ctx, p, "General Settings"))
                detail.addView(toggleRow(ctx, p, "Dock Position", if (s.prefs.dockOnRight) "Right (India RHD)" else "Left (Apple CarPlay)") {
                    s.prefs.dockOnRight = !s.prefs.dockOnRight; host.onDockSideChanged()
                })
                detail.addView(toggleRow(ctx, p, "Speed Units", if (s.prefs.speedUnitMph) "MPH" else "KM/H") {
                    s.prefs.speedUnitMph = !s.prefs.speedUnitMph; host.navigate("settings")
                })
                detail.addView(toggleRow(ctx, p, "24-Hour Clock", if (s.prefs.use24Hour) "Enabled" else "12-Hour AM/PM") {
                    s.prefs.use24Hour = !s.prefs.use24Hour; host.navigate("settings")
                })
                detail.addView(UiKit.text(ctx, "Dashboard Layout", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 10f), 0, UiKit.sdp(ctx, 6f)) })
                val lr = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
                val lrIn = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                listOf("classic" to "CarPlay Classic", "balanced" to "50/50 Split", "media_focus" to "Media Focus").forEach { (id, lbl) ->
                    lrIn.addView(chip(ctx, p, lbl, s.prefs.dashboardLayout == id) { s.prefs.dashboardLayout = id; host.navigate("settings") })
                }
                lr.addView(lrIn)
                detail.addView(lr)
                detail.addView(actionBtn(ctx, p, "Open Head Unit Hub (${s.headUnit.platform})") { host.navigate("hub") })
            }
            "display" -> {
                detail.addView(secTitle(ctx, p, "Universal Display & Orientation"))
                detail.addView(UiKit.text(ctx, "Screen Orientation", 12f, p.textSecondary, bold = true).apply { setPadding(0, 0, 0, UiKit.sdp(ctx, 6f)) })
                val orScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
                val orRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                listOf("auto" to "Auto", "landscape" to "Landscape", "rev_landscape" to "Rev Landscape", "portrait" to "Portrait (Tesla)").forEach { (id, lbl) ->
                    orRow.addView(chip(ctx, p, lbl, s.prefs.orientationMode == id) { s.prefs.orientationMode = id; host.onOrientationChanged() })
                }
                orScroll.addView(orRow)
                detail.addView(orScroll)

                detail.addView(UiKit.text(ctx, "UI Scale (fixes wrong factory LCD DPI)", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 10f), 0, UiKit.sdp(ctx, 6f)) })
                val scRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                listOf(0.85f to "85%", 1.0f to "100%", 1.15f to "115%", 1.30f to "130%").forEach { (sc, lbl) ->
                    scRow.addView(chip(ctx, p, lbl, kotlin.math.abs(s.prefs.uiScaleOverride - sc) < 0.04f) {
                        s.prefs.uiScaleOverride = sc; host.onUiScaleChanged()
                    })
                }
                detail.addView(scRow)

                detail.addView(UiKit.text(ctx, "App Icon Size", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 10f), 0, UiKit.sdp(ctx, 6f)) })
                val ir = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                listOf("compact" to "Compact", "standard" to "Standard", "large" to "Large").forEach { (id, lbl) ->
                    ir.addView(chip(ctx, p, lbl, s.prefs.iconSizeMode == id) { s.prefs.iconSizeMode = id; host.navigate("settings") })
                }
                detail.addView(ir)

                detail.addView(UiKit.text(ctx, "Night Anti-Glare Dimmer (${(s.prefs.nightDimAlpha * 100).toInt()}%)", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 12f), 0, UiKit.sdp(ctx, 4f)) })
                detail.addView(SeekBar(ctx).apply {
                    max = 55
                    progress = (s.prefs.nightDimAlpha * 100f).toInt().coerceIn(0, 55)
                    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                            if (fromUser) host.onNightDimChanged(v / 100f)
                        }
                        override fun onStartTrackingTouch(sb: SeekBar?) {}
                        override fun onStopTrackingTouch(sb: SeekBar?) {}
                    })
                })
                detail.addView(actionBtn(ctx, p, "System Display Settings") { host.openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) })
                detail.addView(actionBtn(ctx, p, "Allow System Brightness Write Access") { host.openWriteSettings() })
            }
            "theme" -> {
                detail.addView(secTitle(ctx, p, "Themes (No Restart Needed)"))
                detail.addView(toggleRow(ctx, p, "Auto Solar Day / Night Mode", if (s.prefs.autoDayNight) "Active (GPS / Time)" else "Manual") {
                    s.prefs.autoDayNight = !s.prefs.autoDayNight; host.onThemeChanged()
                })
                ThemeEngine.allThemes.forEach { (id, name) ->
                    detail.addView(toggleRow(ctx, p, name, if (s.prefs.themeId == id) "Active" else "Tap to apply") {
                        s.prefs.themeId = id; host.onThemeChanged()
                    })
                }
                detail.addView(toggleRow(ctx, p, "Sync Accent to Ertiga Paint Colour", if (s.prefs.syncAccentToPaint) "On" else "Off") {
                    s.prefs.syncAccentToPaint = !s.prefs.syncAccentToPaint; host.onThemeChanged()
                })
            }
            "dock" -> {
                detail.addView(secTitle(ctx, p, "Customize CarPlay Dock Slots"))
                val choices = listOf("nav", "music", "phone", "radio", "vehicle", "obd", "gallery", "weather", "carplay")
                listOf(1 to s.prefs.dockSlot1, 2 to s.prefs.dockSlot2, 3 to s.prefs.dockSlot3).forEach { (idx, cur) ->
                    detail.addView(UiKit.text(ctx, "Slot $idx (currently: ${cur.uppercase()})", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 8f), 0, UiKit.sdp(ctx, 4f)) })
                    val hs = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
                    val hr = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                    choices.forEach { key ->
                        hr.addView(chip(ctx, p, key.replaceFirstChar { it.uppercase() }, key == cur) {
                            when (idx) { 1 -> s.prefs.dockSlot1 = key; 2 -> s.prefs.dockSlot2 = key; else -> s.prefs.dockSlot3 = key }
                            host.onDockSideChanged()
                        })
                    }
                    hs.addView(hr)
                    detail.addView(hs)
                }
            }
            "wallpaper" -> {
                detail.addView(secTitle(ctx, p, "Wallpaper Studio & Ertiga Photos"))
                detail.addView(UiKit.text(ctx, "BUNDLED 1920×1080 HD CARPLAY & ERTIGA WALLPAPERS (OFFLINE)", 10.5f, p.accent, bold = true).apply { setPadding(0, 0, 0, UiKit.sdp(ctx, 6f)) })
                val wpScroll = HorizontalScrollView(ctx).apply { isHorizontalScrollBarEnabled = false }
                val wpRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, UiKit.sdp(ctx, 10f)) }
                com.ertigaos.headunit.data.WallpaperCatalog.items.forEach { wp ->
                    val sel = s.prefs.selectedWallpaperId == wp.id && s.prefs.customWallpaperPath == null
                    wpRow.addView(chip(ctx, p, wp.title, sel) {
                        s.prefs.selectedWallpaperId = wp.id
                        s.prefs.customWallpaperPath = null
                        s.prefs.usePhotoAsBackground = true
                        host.onBackgroundChanged()
                        host.showToast("Applied ${wp.title}")
                        host.navigate("settings")
                    })
                }
                wpScroll.addView(wpRow)
                detail.addView(wpScroll)
                detail.addView(toggleRow(ctx, p, "Show Wallpaper / Real Ertiga Photo Background", if (s.prefs.usePhotoAsBackground) "Enabled" else "Gradient Only") {
                    s.prefs.usePhotoAsBackground = !s.prefs.usePhotoAsBackground; host.onBackgroundChanged(); host.navigate("settings")
                })
                detail.addView(toggleRow(ctx, p, "Auto-Fetch Wikimedia Photos on Wi-Fi", if (s.prefs.autoFetchPhotosWifi) "On" else "Off") {
                    s.prefs.autoFetchPhotosWifi = !s.prefs.autoFetchPhotosWifi; host.navigate("settings")
                })
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Disk Cache", host.getPhotoCacheInfo()))
                detail.addView(actionBtn(ctx, p, "Open Real Ertiga Photo Gallery") { host.navigate("gallery") })
                detail.addView(actionBtn(ctx, p, "Choose Custom Wallpaper from Storage") { host.onPickCustomWallpaper() })
                detail.addView(actionBtn(ctx, p, "Clear Cached Photos") { host.onClearPhotoCache() })
            }
            "gps" -> {
                detail.addView(secTitle(ctx, p, "GPS, Live Map & Overspeed"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "GPS Status", s.gps.statusText))
                detail.addView(toggleRow(ctx, p, "Live Street Map Tiles (Carto Dark/Light)", if (s.prefs.liveMapTilesEnabled) "Enabled" else "Grid Only") {
                    s.prefs.liveMapTilesEnabled = !s.prefs.liveMapTilesEnabled; host.navigate("settings")
                })
                detail.addView(UiKit.text(ctx, "Overspeed Chime (real GPS speed)", 12f, p.textSecondary, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 10f), 0, UiKit.sdp(ctx, 6f)) })
                val osRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                listOf(0 to "Off", 80 to "80 km/h", 100 to "100 km/h", 120 to "120 km/h").forEach { (kmh, lbl) ->
                    osRow.addView(chip(ctx, p, lbl, s.prefs.overspeedAlertKmh == kmh) { s.prefs.overspeedAlertKmh = kmh; host.navigate("settings") })
                }
                detail.addView(osRow)
                detail.addView(actionBtn(ctx, p, "Open Android Location Settings") { host.openSystemSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS) })
                detail.addView(actionBtn(ctx, p, "Request Location Permission") { host.requestPermissionsNow() })
                detail.addView(actionBtn(ctx, p, "Reset Trip Odometer") { host.onResetTrip() })
            }
            "bt" -> {
                detail.addView(secTitle(ctx, p, "Bluetooth & OBD-II"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Status", s.bt.statusText))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Paired Devices", "${s.bt.pairedDevices.size}"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "OBD-II Adapter", s.obd.statusText))
                detail.addView(actionBtn(ctx, p, "Open OBD-II Live Diagnostics") { host.navigate("obd") })
                detail.addView(actionBtn(ctx, p, "Open Android Bluetooth Settings") { host.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) })
            }
            "wifi" -> {
                detail.addView(secTitle(ctx, p, "Wi-Fi & Internet"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Wi-Fi", if (s.wifi.wifiEnabled) "Enabled" else "Disabled"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Network", s.wifi.statusText))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Internet", if (s.wifi.hasInternet) "Connected" else "Offline"))
                detail.addView(actionBtn(ctx, p, "Open Android Wi-Fi Settings") { host.openSystemSettings(Settings.ACTION_WIFI_SETTINGS) })
            }
            "music" -> {
                detail.addView(secTitle(ctx, p, "Music, Volume & Equalizer"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Active Source", s.media.source))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Local Tracks", "${s.media.localCount}"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "EQ Preset", s.prefs.eqPreset))
                detail.addView(actionBtn(ctx, p, "Open Sound & Equalizer Mixer") { host.navigate("audio") })
                detail.addView(actionBtn(ctx, p, "Rescan Local Music Library") { host.onScanMusic() })
                detail.addView(actionBtn(ctx, p, "Enable Now Playing Sync (Notification Access)") { host.openNotificationListenerSettings() })
                detail.addView(actionBtn(ctx, p, "Android Sound & Volume Settings") { host.openSystemSettings(Settings.ACTION_SOUND_SETTINGS) })
            }
            "startup" -> {
                detail.addView(secTitle(ctx, p, "Automatic Startup"))
                detail.addView(toggleRow(ctx, p, "Auto-Launch on Head Unit Boot", if (s.prefs.autoStartOnBoot) "Enabled" else "Disabled") {
                    s.prefs.autoStartOnBoot = !s.prefs.autoStartOnBoot; host.navigate("settings")
                })
                detail.addView(toggleRow(ctx, p, "Show Fast Startup Splash", if (s.prefs.showStartupSplash) "On" else "Off") {
                    s.prefs.showStartupSplash = !s.prefs.showStartupSplash; host.navigate("settings")
                })
                detail.addView(actionBtn(ctx, p, "Set ERtiga OS as Default Home Launcher") { host.openHomeLauncherPicker() })
                detail.addView(UiKit.text(ctx, "Tip: Setting ERtiga OS as your Android HOME launcher is the most reliable way to auto-start on TS7 Android 10 units after ignition.", 11.5f, p.textMuted).apply {
                    setPadding(0, UiKit.dp(ctx, 10), 0, 0)
                })
            }
            "perms" -> {
                detail.addView(secTitle(ctx, p, "Permissions & Privacy"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Location (GPS + Wi-Fi SSID)", if (s.gps.hasPermission) "Granted" else "Not granted"))
                detail.addView(UiKit.text(ctx, "• Location: Used solely for live GPS speed/coordinates, weather near your car, and Android 10 Wi-Fi SSID display.\n• Storage: Used to scan local MP3/M4A music and pick custom wallpapers.\n• Bluetooth: Shows real connected phone/audio status only.\n• Notification Access (Optional): Displays active Spotify / YouTube Music / Bluetooth track titles.", 12f, p.textSecondary).apply {
                    setPadding(0, UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 12))
                })
                detail.addView(actionBtn(ctx, p, "Request Runtime Permissions") { host.requestPermissionsNow() })
                detail.addView(actionBtn(ctx, p, "Open App Info & Permissions") {
                    host.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                })
            }
            "about" -> {
                detail.addView(secTitle(ctx, p, "About ERtiga OS"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Version", "3.1.0 Liquid Glass Pro (API 24–34+)"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Bundled Pack", "12 HD Wallpapers · 8 WAV Chimes · 90 Cities"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Detected Platform", s.headUnit.platform))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Display Profile", s.display.label))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Memory", host.getSystemMemoryInfo()))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Runtime", "Native Kotlin + Zero Bloat"))
                detail.addView(MediaAndDriveScreens.infoLine(ctx, p, "Photo Credits", "Wikimedia Commons (CC / PD)"))
                detail.addView(actionBtn(ctx, p, "View Diagnostics / Last Crash Log") {
                    android.app.AlertDialog.Builder(ctx)
                        .setTitle("ERtiga OS Crash Log")
                        .setMessage(host.readCrashLog())
                        .setPositiveButton("Close", null)
                        .setNegativeButton("Clear Log") { _, _ -> host.clearCrashLog() }
                        .show()
                })
                detail.addView(UiKit.text(ctx, "Universal aftermarket Apple CarPlay-inspired interface built for the Maruti Suzuki Ertiga. Compatible with TS7/TS10/TS18, FYT/SYU, MTK 8227L/AC8257, Rockchip PX3/PX5/PX6, Allwinner, Qualcomm & Tesla portrait displays.", 11.5f, p.textMuted).apply {
                    setPadding(0, UiKit.sdp(ctx, 12f), 0, 0)
                })
            }
        }

        detailScroll.addView(detail)
        row.addView(detailScroll, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun secTitle(ctx: Context, p: CarPlayPalette, text: String) =
        UiKit.text(ctx, text, 18f, p.textPrimary, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(ctx, 12))
        }

    private fun toggleRow(ctx: Context, p: CarPlayPalette, title: String, value: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.dp(ctx, 14).toFloat()), p.isDark)
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 12), UiKit.dp(ctx, 14), UiKit.dp(ctx, 12))
            isClickable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(ctx, 8)
            }
            addView(UiKit.text(ctx, title, 13.5f, p.textPrimary, bold = true), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(UiKit.text(ctx, value, 12.5f, p.accent, bold = true))
        }

    private fun actionBtn(ctx: Context, p: CarPlayPalette, label: String, onClick: () -> Unit): LinearLayout =
        UiKit.pillButton(ctx, label, null, p.accentSoft, p.accent, p.isDark, 42, onClick).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 42)).apply {
                topMargin = UiKit.dp(ctx, 10)
            }
        }

    private fun chip(ctx: Context, p: CarPlayPalette, label: String, selected: Boolean, onClick: () -> Unit): LinearLayout =
        UiKit.pillButton(ctx, label, null, if (selected) p.accent else p.chipBg, if (selected) Color.WHITE else p.textPrimary, if (selected) true else p.isDark, 34, onClick).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 34)).apply {
                marginEnd = UiKit.dp(ctx, 6)
            }
        }
}
