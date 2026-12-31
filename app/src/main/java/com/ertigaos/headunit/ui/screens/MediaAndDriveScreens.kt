package com.ertigaos.headunit.ui.screens

import android.content.Context
import android.graphics.Color
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import com.ertigaos.headunit.R
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.ui.MapRadarCanvas
import com.ertigaos.headunit.ui.SpeedGaugeView
import com.ertigaos.headunit.ui.UiKit
import java.util.Locale

object MediaAndDriveScreens {

    // ====================== GPS & NAVIGATION ======================
    fun buildNav(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Navigation & GPS", s.gps.statusText) {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        // Left: Live Radar/Map Card + Speed Gauge
        val mapCard = FrameLayout(ctx).apply {
            background = UiKit.card(ctx, p, 24f)
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }
        val mc = MapRadarCanvas(ctx).apply { update(p, s.gps.hasFix, s.gps.bearingDeg, s.gps.accuracyMeters) }
        mapCard.addView(mc, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        if (s.prefs.liveMapTilesEnabled) {
            mapCard.addView(com.ertigaos.headunit.ui.OsmMapView(ctx).apply {
                update(
                    p = p,
                    latitude = if (s.gps.hasFix) s.gps.latitude else s.prefs.homeCityLat,
                    longitude = if (s.gps.hasFix) s.gps.longitude else s.prefs.homeCityLon,
                    hasFix = s.gps.hasFix,
                    bearing = s.gps.bearingDeg,
                    online = s.wifi.hasInternet
                )
            }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }

        val gaugeBox = FrameLayout(ctx).apply {
            background = UiKit.roundedBg(p.cardBg, UiKit.dp(ctx, 20).toFloat(), p.cardBorder, 1)
        }
        val speedVal = s.gps.speedKmh?.let { if (s.prefs.speedUnitMph) it * 0.621371f else it }
        gaugeBox.addView(SpeedGaugeView(ctx).apply { update(p, speedVal, s.prefs.speedUnitMph) })
        mapCard.addView(gaugeBox, FrameLayout.LayoutParams(UiKit.dp(ctx, 142), UiKit.dp(ctx, 142), Gravity.BOTTOM or Gravity.START).apply {
            setMargins(UiKit.dp(ctx, 14), 0, 0, UiKit.dp(ctx, 14))
        })

        row.addView(mapCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f).apply { marginEnd = gap })

        // Right: Telemetry + Real App Launchers
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 16), UiKit.dp(ctx, 16), UiKit.dp(ctx, 16))
        }
        right.addView(UiKit.text(ctx, "LIVE GPS TELEMETRY", 11f, p.accent, bold = true))
        right.addView(infoLine(ctx, p, "Signal", s.gps.statusText))
        right.addView(infoLine(ctx, p, "Latitude", if (s.gps.hasFix) String.format(Locale.US, "%.5f°", s.gps.latitude) else "Unavailable"))
        right.addView(infoLine(ctx, p, "Longitude", if (s.gps.hasFix) String.format(Locale.US, "%.5f°", s.gps.longitude) else "Unavailable"))
        right.addView(infoLine(ctx, p, "Altitude", if (s.gps.altitudeMeters != null) "${s.gps.altitudeMeters.toInt()} m" else "Unavailable"))
        right.addView(infoLine(ctx, p, "Heading", if (s.gps.bearingDeg != null) "${s.gps.bearingDeg.toInt()}°" else "Unavailable"))

        if (!s.gps.hasPermission) {
            right.addView(UiKit.pillButton(ctx, "Grant Location Permission", R.drawable.ic_gps, p.warning, Color.WHITE, true, 42) {
                host.requestPermissionsNow()
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 42)).apply { topMargin = UiKit.dp(ctx, 10) } })
        } else if (!s.gps.gpsEnabled) {
            right.addView(UiKit.pillButton(ctx, "Enable Device GPS", R.drawable.ic_gps, p.warning, Color.WHITE, true, 42) {
                host.openSystemSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 42)).apply { topMargin = UiKit.dp(ctx, 10) } })
        }

        right.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))
        right.addView(UiKit.text(ctx, "LAUNCH NAVIGATION APP", 11f, p.textMuted, bold = true).apply {
            setPadding(0, UiKit.dp(ctx, 8), 0, UiKit.dp(ctx, 8))
        })
        right.addView(UiKit.pillButton(ctx, "Open Google Maps", R.drawable.ic_nav, p.accent, Color.WHITE, true, 44) {
            host.launchGoogleMaps()
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 44)).apply { bottomMargin = UiKit.dp(ctx, 8) })

        val altRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        altRow.addView(UiKit.pillButton(ctx, "Waze", null, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.launchPackageOrFallback("com.waze", "Waze")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 40), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        altRow.addView(UiKit.pillButton(ctx, "Mappls", null, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.launchPackageOrFallback("com.mmi.maps", "Mappls (MapmyIndia)")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 40), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        altRow.addView(UiKit.pillButton(ctx, "HERE", null, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.launchPackageOrFallback("com.here.app.maps", "HERE WeGo")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 40), 1f))
        right.addView(altRow)

        row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== MUSIC & ENTERTAINMENT ======================
    fun buildMusic(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Music & Audio", "Source: ${s.media.source} · ${s.media.localCount} local tracks") {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        // Left: Now Playing Panel
        val player = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 20), UiKit.dp(ctx, 20), UiKit.dp(ctx, 20), UiKit.dp(ctx, 16))
        }
        val artSize = UiKit.dp(ctx, 126)
        val artFrame = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(artSize, artSize)
            clipToOutline = true
        }
        if (s.media.albumArt != null) {
            artFrame.background = UiKit.roundedBg(p.chipBg, UiKit.dp(ctx, 20).toFloat())
            artFrame.addView(ImageView(ctx).apply {
                setImageBitmap(s.media.albumArt)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        } else {
            artFrame.addView(UiKit.squircleIcon(ctx, R.drawable.ic_music, 0xFFFF375F.toInt(), 0xFFFA2D48.toInt(), 126, 0.25f))
        }
        player.addView(artFrame)
        player.addView(UiKit.text(ctx, s.media.title, 20f, p.textPrimary, bold = true, singleLine = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(ctx, 14), 0, UiKit.dp(ctx, 4))
        })
        player.addView(UiKit.text(ctx, s.media.artist, 14f, p.textSecondary, singleLine = true).apply {
            gravity = Gravity.CENTER
        })

        val dur = s.media.durationMs.toInt().coerceAtLeast(1)
        val pos = s.media.positionMs.toInt().coerceIn(0, dur)
        val seek = SeekBar(ctx).apply {
            max = dur
            progress = pos
            isEnabled = s.media.source == "Local Library"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) host.onSeekMusic(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        player.addView(seek, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = UiKit.dp(ctx, 14)
        })
        val timeRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        timeRow.addView(UiKit.text(ctx, fmtTime(s.media.positionMs), 11f, p.textMuted, tabular = true))
        timeRow.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))
        timeRow.addView(UiKit.text(ctx, fmtTime(s.media.durationMs), 11f, p.textMuted, tabular = true))
        player.addView(timeRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val ctrls = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(ctx, 14), 0, 0)
        }
        ctrls.addView(UiKit.iconCircleButton(ctx, R.drawable.ic_prev, p.chipBg, p.textPrimary, p.isDark, 52) { host.onPrevTrack() })
        ctrls.addView(View(ctx), LinearLayout.LayoutParams(UiKit.dp(ctx, 22), 1))
        ctrls.addView(UiKit.iconCircleButton(ctx, if (s.media.isPlaying) R.drawable.ic_pause else R.drawable.ic_play, p.accent, Color.WHITE, true, 60) { host.onPlayPause() })
        ctrls.addView(View(ctx), LinearLayout.LayoutParams(UiKit.dp(ctx, 22), 1))
        ctrls.addView(UiKit.iconCircleButton(ctx, R.drawable.ic_next, p.chipBg, p.textPrimary, p.isDark, 52) { host.onNextTrack() })
        player.addView(ctrls)
        row.addView(player, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.48f).apply { marginEnd = gap })

        // Right: Apps + Local Library
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14))
        }
        right.addView(UiKit.text(ctx, "QUICK MUSIC APPS", 11f, p.accent, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(ctx, 8))
        })
        val appRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        appRow.addView(UiKit.pillButton(ctx, "Spotify", null, 0xFF1DB954.toInt(), Color.WHITE, true, 38) {
            host.launchPackageOrFallback("com.spotify.music", "Spotify")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 38), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        appRow.addView(UiKit.pillButton(ctx, "YT Music", null, 0xFFFF0033.toInt(), Color.WHITE, true, 38) {
            host.launchPackageOrFallback("com.google.android.apps.youtube.music", "YouTube Music")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 38), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        appRow.addView(UiKit.pillButton(ctx, "VLC", null, 0xFFFF8800.toInt(), Color.WHITE, true, 38) {
            host.launchPackageOrFallback("org.videolan.vlc", "VLC")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 38), 1f))
        right.addView(appRow)

        val syncBtn = UiKit.pillButton(ctx, "Enable Live BT / Spotify Track Sync", R.drawable.ic_bluetooth, p.chipBg, p.textPrimary, p.isDark, 36) {
            host.openNotificationListenerSettings()
        }
        right.addView(syncBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 36)).apply {
            topMargin = UiKit.dp(ctx, 8)
            bottomMargin = UiKit.dp(ctx, 10)
        })

        val libHeader = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        libHeader.addView(UiKit.text(ctx, "LOCAL LIBRARY", 11f, p.textMuted, bold = true))
        libHeader.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))
        libHeader.addView(UiKit.pillButton(ctx, "Scan", R.drawable.ic_refresh, p.chipBg, p.textPrimary, p.isDark, 30) {
            host.onScanMusic()
        })
        right.addView(libHeader)

        val tracks = host.getLocalTracks()
        val scroll = ScrollView(ctx)
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (tracks.isEmpty()) {
            list.addView(UiKit.text(ctx, "No local MP3/M4A files found yet. Grant Storage permission in Settings and tap Scan, or stream via Bluetooth audio.", 12.5f, p.textSecondary).apply {
                setPadding(0, UiKit.dp(ctx, 12), 0, 0)
            })
        } else {
            tracks.take(60).forEachIndexed { idx, tr ->
                val isCur = idx == s.media.localIndex && s.media.source == "Local Library"
                val item = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    background = UiKit.ripple(UiKit.roundedBg(if (isCur) p.accentSoft else 0x00000000, UiKit.dp(ctx, 12).toFloat()), p.isDark)
                    setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 8), UiKit.dp(ctx, 10), UiKit.dp(ctx, 8))
                    isClickable = true
                    setOnClickListener { host.onPlayLocalTrack(idx) }
                }
                item.addView(UiKit.text(ctx, tr.title, 13.5f, if (isCur) p.accent else p.textPrimary, bold = isCur, singleLine = true))
                item.addView(UiKit.text(ctx, "${tr.artist} · ${fmtTime(tr.durationMs)}", 11f, p.textSecondary, singleLine = true))
                list.addView(item)
            }
        }
        scroll.addView(list)
        right.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = UiKit.dp(ctx, 6)
        })

        row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.52f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== BLUETOOTH ======================
    fun buildBluetooth(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Bluetooth", if (s.bt.isConnected) "Connected to ${s.bt.statusText}" else s.bt.statusText) {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        val statusCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 18), UiKit.dp(ctx, 18), UiKit.dp(ctx, 18))
        }
        val icon = UiKit.squircleIcon(ctx, R.drawable.ic_bluetooth, if (s.bt.isConnected) p.accent else 0xFF475569.toInt(), if (s.bt.isConnected) 0xFF0051B5.toInt() else 0xFF1E293B.toInt(), 64, 0.24f)
        statusCard.addView(icon)
        statusCard.addView(UiKit.text(ctx, s.bt.statusText, 20f, p.textPrimary, bold = true, singleLine = true).apply {
            setPadding(0, UiKit.dp(ctx, 12), 0, UiKit.dp(ctx, 4))
        })
        statusCard.addView(infoLine(ctx, p, "Adapter", if (!s.bt.supported) "Not supported" else if (s.bt.enabled) "ON" else "OFF"))
        statusCard.addView(infoLine(ctx, p, "A2DP Audio", if (s.bt.a2dpConnected) "Connected" else "Inactive"))
        statusCard.addView(infoLine(ctx, p, "Hands-Free (HFP)", if (s.bt.hfpConnected) "Connected" else "Inactive"))
        statusCard.addView(UiKit.text(ctx, "Note: Some TS7 head units manage calls/audio in a separate OEM MCU Bluetooth app. This screen reports real Android Bluetooth status only.", 11f, p.textMuted).apply {
            setPadding(0, UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 10))
        })
        statusCard.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))
        statusCard.addView(UiKit.pillButton(ctx, "Open Bluetooth Settings", R.drawable.ic_settings, p.accent, Color.WHITE, true, 44) {
            host.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 44)))
        row.addView(statusCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f).apply { marginEnd = gap })

        val listCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 16), UiKit.dp(ctx, 16), UiKit.dp(ctx, 16))
        }
        listCard.addView(UiKit.text(ctx, "PAIRED DEVICES (${s.bt.pairedDevices.size})", 11f, p.accent, bold = true).apply {
            setPadding(0, 0, 0, UiKit.dp(ctx, 10))
        })
        val scroll = ScrollView(ctx)
        val inner = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (s.bt.pairedDevices.isEmpty()) {
            inner.addView(UiKit.text(ctx, "No paired Bluetooth devices found. Pair your phone via Android Bluetooth Settings.", 13f, p.textSecondary))
        } else {
            s.bt.pairedDevices.forEach { dev ->
                val item = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = UiKit.roundedBg(if (dev.connected) p.accentSoft else p.chipBg, UiKit.dp(ctx, 14).toFloat())
                    setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 10), UiKit.dp(ctx, 12), UiKit.dp(ctx, 10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = UiKit.dp(ctx, 8)
                    }
                }
                val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
                col.addView(UiKit.text(ctx, dev.name, 14f, p.textPrimary, bold = true, singleLine = true))
                col.addView(UiKit.text(ctx, "${dev.address} · ${dev.profileHint}", 11f, if (dev.connected) p.positive else p.textSecondary, singleLine = true))
                item.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                item.addView(UiKit.statusDot(ctx, if (dev.connected) p.positive else p.textMuted, 10))
                inner.addView(item)
            }
        }
        scroll.addView(inner)
        listCard.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        row.addView(listCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== PHONE DASHBOARD ======================
    fun buildPhone(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Phone & Hands-Free", if (s.bt.hfpConnected || s.bt.isConnected) "Bluetooth: ${s.bt.statusText}" else "Bluetooth not connected") {
            host.navigate("home")
        })

        val grid = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)
        listOf(
            Triple("Dialer", "Open keypad", R.drawable.ic_phone) to { host.openDialer() },
            Triple("Contacts", "Saved contacts", R.drawable.ic_apps) to { host.openContacts() },
            Triple("Recents", "Call history", R.drawable.ic_clock) to { host.openCallLog() },
            Triple("BT Audio", s.bt.statusText, R.drawable.ic_bluetooth) to { host.navigate("bluetooth") }
        ).forEachIndexed { idx, (meta, action) ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = UiKit.ripple(UiKit.card(ctx, p, 24f), p.isDark)
                setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 20), UiKit.dp(ctx, 14), UiKit.dp(ctx, 20))
                isClickable = true
                setOnClickListener { action() }
            }
            val c1 = when (idx) { 0 -> 0xFF32D74B.toInt(); 1 -> 0xFF0A84FF.toInt(); 2 -> 0xFFFF9F0A.toInt(); else -> 0xFF5856D6.toInt() }
            val c2 = when (idx) { 0 -> 0xFF1F9D38.toInt(); 1 -> 0xFF0051B5.toInt(); 2 -> 0xFFFF6B00.toInt(); else -> 0xFF3634A3.toInt() }
            card.addView(UiKit.squircleIcon(ctx, meta.third, c1, c2, 68, 0.25f))
            card.addView(UiKit.text(ctx, meta.first, 17f, p.textPrimary, bold = true).apply { setPadding(0, UiKit.dp(ctx, 12), 0, UiKit.dp(ctx, 3)) })
            card.addView(UiKit.text(ctx, meta.second, 12f, p.textSecondary, singleLine = true))
            grid.addView(card, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                if (idx < 3) marginEnd = gap
            })
        }
        wrap.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.68f).apply { bottomMargin = gap })

        val note = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.card(ctx, p, 20f)
            setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 12), UiKit.dp(ctx, 18), UiKit.dp(ctx, 12))
        }
        note.addView(UiKit.text(ctx, "Uses Android's built-in calling & OEM head unit Bluetooth dialer. If your TS7 has a separate BT Phone app, launch it from Head Unit Apps.", 12.5f, p.textSecondary),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(ctx, 12) })
        note.addView(UiKit.pillButton(ctx, "All Apps", R.drawable.ic_apps, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.navigate("all_apps")
        })
        wrap.addView(note, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.32f))
        return wrap
    }

    // ====================== RADIO ======================
    fun buildRadio(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "FM & Online Radio", "Hardware FM launcher + streaming shortcuts") {
            host.navigate("home")
        })

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 28), UiKit.dp(ctx, 24), UiKit.dp(ctx, 28), UiKit.dp(ctx, 24))
        }
        card.addView(UiKit.squircleIcon(ctx, R.drawable.ic_radio, 0xFFFF9F0A.toInt(), 0xFFFF5E00.toInt(), 76, 0.24f))
        card.addView(UiKit.text(ctx, "TS7 Factory FM Tuner", 22f, p.textPrimary, bold = true).apply {
            setPadding(0, UiKit.dp(ctx, 14), 0, UiKit.dp(ctx, 6))
        })
        card.addView(UiKit.text(ctx, "Android does not expose a standard public API for aftermarket FM tuner chips. Tap below to open your head unit's built-in Radio app (if installed) or pick it from Head Unit Apps.", 13f, p.textSecondary).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, UiKit.dp(ctx, 18))
        })
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        row.addView(UiKit.pillButton(ctx, "Launch OEM Radio", R.drawable.ic_radio, p.accent, Color.WHITE, true, 46) {
            host.launchOemRadio()
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 46)).apply { marginEnd = UiKit.dp(ctx, 10) } })
        row.addView(UiKit.pillButton(ctx, "All Apps", R.drawable.ic_apps, p.chipBg, p.textPrimary, p.isDark, 46) {
            host.navigate("all_apps")
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 46)).apply { marginEnd = UiKit.dp(ctx, 10) } })
        row.addView(UiKit.pillButton(ctx, "TuneIn / Web", null, p.chipBg, p.textPrimary, p.isDark, 46) {
            host.openUrl("https://radio.garden")
        })
        card.addView(row)
        wrap.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== VEHICLE DASHBOARD ======================
    fun buildVehicle(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val gen = ErtigaCatalog.findGeneration(s.prefs.selectedGenId)
        val col = ErtigaCatalog.findColour(gen, s.prefs.selectedColourId)

        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Vehicle Dashboard", "${s.prefs.selectedYear} Maruti Suzuki Ertiga · ${s.prefs.selectedVariant}") {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.dp(ctx, 12)

        // Left: Real Speed Gauge + Trip Stats
        val left = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 16), UiKit.dp(ctx, 18), UiKit.dp(ctx, 16))
        }
        val speedVal = s.gps.speedKmh?.let { if (s.prefs.speedUnitMph) it * 0.621371f else it }
        val gauge = SpeedGaugeView(ctx).apply { update(p, speedVal, s.prefs.speedUnitMph) }
        left.addView(gauge, LinearLayout.LayoutParams(UiKit.dp(ctx, 196), UiKit.dp(ctx, 196)))

        val tripRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        tripRow.addView(metricBox(ctx, p, "Trip", String.format(Locale.US, "%.2f km", s.gps.tripDistanceKm)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tripRow.addView(metricBox(ctx, p, "Time", fmtDuration(s.gps.tripDurationSec)), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tripRow.addView(metricBox(ctx, p, "Max", "${s.gps.tripMaxSpeedKmh.toInt()} km/h"), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        left.addView(tripRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = UiKit.dp(ctx, 8)
            bottomMargin = UiKit.dp(ctx, 10)
        })
        left.addView(UiKit.pillButton(ctx, "Reset Trip", R.drawable.ic_refresh, p.chipBg, p.textPrimary, p.isDark, 38) {
            host.onResetTrip()
        })
        row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.48f).apply { marginEnd = gap })

        // Right: Honest Hardware Sensors & Vehicle Specs
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 18), UiKit.dp(ctx, 16), UiKit.dp(ctx, 18), UiKit.dp(ctx, 16))
        }
        right.addView(UiKit.text(ctx, "HARDWARE & CONNECTION STATUS", 11f, p.accent, bold = true))
        right.addView(infoLine(ctx, p, "GPS Signal", s.gps.statusText))
        right.addView(infoLine(ctx, p, "Avg Trip Speed", if (s.gps.tripAvgSpeedKmh > 0f) "${s.gps.tripAvgSpeedKmh.toInt()} km/h" else "--"))
        right.addView(infoLine(ctx, p, "Head Unit Supply", host.getBatteryInfo()))
        right.addView(infoLine(ctx, p, "Bluetooth", s.bt.statusText))
        right.addView(infoLine(ctx, p, "Wi-Fi", s.wifi.statusText))

        right.addView(UiKit.dividerH(ctx, p.cardBorder).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = UiKit.dp(ctx, 8); bottomMargin = UiKit.dp(ctx, 8)
            }
        })
        right.addView(UiKit.text(ctx, "SELECTED VEHICLE", 11f, p.accent, bold = true))
        right.addView(infoLine(ctx, p, "Generation", "${gen.label} (${gen.yearRange})"))
        right.addView(infoLine(ctx, p, "Variant / Colour", "${s.prefs.selectedVariant} · ${col.name}"))
        right.addView(UiKit.text(ctx, if (s.obd.connected) "OBD-II Live: ${s.obd.rpm ?: "--"} RPM · ${s.obd.coolantC ?: "--"}°C · ${s.obd.batteryVoltage ?: "--"}" else "Connect an ELM327 Bluetooth adapter for real RPM, coolant temp, load, throttle & fuel level.", 11f, if (s.obd.connected) p.positive else p.textMuted).apply {
            setPadding(0, UiKit.sdp(ctx, 8f), 0, UiKit.sdp(ctx, 10f))
        })
        val qRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        qRow.addView(UiKit.pillButton(ctx, "OBD-II Live", R.drawable.ic_obd, p.accent, Color.WHITE, true, 38) {
            host.navigate("obd")
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f).apply { marginEnd = UiKit.sdp(ctx, 8f) })
        qRow.addView(UiKit.pillButton(ctx, "Park & Service", R.drawable.ic_pin, p.chipBg, p.textPrimary, p.isDark, 38) {
            host.navigate("utilities")
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f))
        right.addView(qRow)
        row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.52f))
        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun metricBox(ctx: Context, p: com.ertigaos.headunit.theme.CarPlayPalette, label: String, value: String) =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(UiKit.text(ctx, value, 15f, p.textPrimary, bold = true, tabular = true, singleLine = true))
            addView(UiKit.text(ctx, label, 11f, p.textMuted))
        }

    fun infoLine(ctx: Context, p: com.ertigaos.headunit.theme.CarPlayPalette, label: String, value: String): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiKit.dp(ctx, 6), 0, UiKit.dp(ctx, 6))
            addView(UiKit.text(ctx, label, 12.5f, p.textSecondary), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.44f))
            addView(UiKit.text(ctx, value, 12.5f, p.textPrimary, bold = true, singleLine = true).apply { gravity = Gravity.END },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.56f))
        }

    private fun fmtTime(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val total = ms / 1000L
        return String.format(Locale.US, "%d:%02d", total / 60L, total % 60L)
    }

    private fun fmtDuration(sec: Long): String {
        val m = sec / 60L
        val h = m / 60L
        return if (h > 0) String.format(Locale.US, "%dh %02dm", h, m % 60L)
        else String.format(Locale.US, "%02d:%02d", m, sec % 60L)
    }
}
