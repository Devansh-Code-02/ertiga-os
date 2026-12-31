package com.ertigaos.headunit.ui.screens

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import com.ertigaos.headunit.R
import com.ertigaos.headunit.services.OemCategory
import com.ertigaos.headunit.ui.UiKit
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExtraScreens {

    // ====================== LIVE BLUETOOTH ELM327 OBD-II ======================
    fun buildObd(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val o = s.obd
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "OBD-II Live Diagnostics", o.statusText) {
            host.navigate("vehicle")
        })

        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val gap = UiKit.sdp(ctx, 12f)

        // Left: Live real ECU telemetry grid
        val left = ScrollView(ctx).apply {
            background = UiKit.card(ctx, p, 24f)
            isVerticalScrollBarEnabled = false
        }
        val grid = GridLayout(ctx).apply {
            columnCount = if (s.display.isPortrait) 2 else 4
            setPadding(UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f))
        }
        val metrics = listOf(
            "RPM" to (o.rpm?.toString() ?: "--"),
            "ECU Speed" to (o.speedKmh?.let { "$it km/h" } ?: "--"),
            "Coolant" to (o.coolantC?.let { "$it °C" } ?: "--"),
            "Throttle" to (o.throttlePct?.let { "$it%" } ?: "--"),
            "Engine Load" to (o.engineLoadPct?.let { "$it%" } ?: "--"),
            "Battery" to (o.batteryVoltage ?: "--"),
            "Intake Air" to (o.intakeAirC?.let { "$it °C" } ?: "--"),
            "Fuel Level" to (o.fuelLevelPct?.let { "$it%" } ?: "--")
        )
        metrics.forEach { (lbl, valStr) ->
            val tile = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = UiKit.roundedBg(p.chipBg, UiKit.sdp(ctx, 16f).toFloat())
                setPadding(UiKit.sdp(ctx, 10f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 10f), UiKit.sdp(ctx, 16f))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(UiKit.sdp(ctx, 5f), UiKit.sdp(ctx, 5f), UiKit.sdp(ctx, 5f), UiKit.sdp(ctx, 5f))
                }
            }
            tile.addView(UiKit.text(ctx, valStr, 22f, if (o.connected && valStr != "--") p.accent else p.textPrimary, bold = true, tabular = true, singleLine = true))
            tile.addView(UiKit.text(ctx, lbl, 11.5f, p.textSecondary).apply { setPadding(0, UiKit.sdp(ctx, 4f), 0, 0) })
            grid.addView(tile)
        }
        left.addView(grid)
        row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.62f).apply { marginEnd = gap })

        // Right: Connect paired ELM327 Bluetooth device
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 14f))
        }
        right.addView(UiKit.text(ctx, "BLUETOOTH ELM327 ADAPTER", 11f, p.accent, bold = true))
        right.addView(UiKit.text(ctx, "Real RFCOMM SPP OBD-II readings only. Pair your ELM327 dongle in Bluetooth Settings first.", 11.5f, p.textSecondary).apply {
            setPadding(0, UiKit.sdp(ctx, 4f), 0, UiKit.sdp(ctx, 10f))
        })

        if (o.connected || o.connecting) {
            right.addView(UiKit.pillButton(ctx, "Disconnect OBD-II", R.drawable.ic_obd, p.danger, Color.WHITE, true, 40) {
                host.disconnectObd()
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.sdp(ctx, 40f)).apply { bottomMargin = UiKit.sdp(ctx, 8f) })
        }

        val devScroll = ScrollView(ctx)
        val devList = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (s.bt.pairedDevices.isEmpty()) {
            devList.addView(UiKit.text(ctx, "No paired Bluetooth devices. Open Bluetooth Settings to pair an ELM327 adapter.", 12f, p.textMuted))
        } else {
            s.bt.pairedDevices.forEach { dev ->
                devList.addView(UiKit.pillButton(ctx, dev.name, R.drawable.ic_bluetooth, p.chipBg, p.textPrimary, p.isDark, 38) {
                    host.connectObd(dev.address, dev.name)
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.sdp(ctx, 38f)).apply { bottomMargin = UiKit.sdp(ctx, 6f) }
                })
            }
        }
        devScroll.addView(devList)
        right.addView(devScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.38f))

        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== AUDIO & EQUALIZER ======================
    fun buildAudio(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val audio = host.getAudioHelper()
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Sound & Equalizer", "Preset: ${s.prefs.eqPreset} · Works with Android DSP") {
            host.navigate("quick")
        })

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.sdp(ctx, 20f), UiKit.sdp(ctx, 18f), UiKit.sdp(ctx, 20f), UiKit.sdp(ctx, 18f))
        }

        // Media Volume
        val mv = audio.mediaVolume()
        val mm = audio.mediaMax()
        card.addView(UiKit.text(ctx, "MEDIA VOLUME ($mv / $mm)", 11f, p.accent, bold = true))
        card.addView(SeekBar(ctx).apply {
            max = mm
            progress = mv
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) audio.setMediaVolume(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = UiKit.sdp(ctx, 6f); bottomMargin = UiKit.sdp(ctx, 14f)
        })

        // Call Volume
        val cv = audio.callVolume()
        val cm = audio.callMax()
        card.addView(UiKit.text(ctx, "CALL VOLUME ($cv / $cm)", 11f, p.accent, bold = true))
        card.addView(SeekBar(ctx).apply {
            max = cm
            progress = cv
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) audio.setCallVolume(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = UiKit.sdp(ctx, 6f); bottomMargin = UiKit.sdp(ctx, 16f)
        })

        card.addView(UiKit.text(ctx, "EQUALIZER PRESETS", 11f, p.accent, bold = true).apply { setPadding(0, 0, 0, UiKit.sdp(ctx, 8f)) })
        val pGrid = GridLayout(ctx).apply { columnCount = if (s.display.isPortrait) 3 else 4 }
        audio.presets.forEach { preset ->
            val sel = s.prefs.eqPreset == preset
            pGrid.addView(UiKit.pillButton(ctx, preset, null, if (sel) p.accent else p.chipBg, if (sel) Color.WHITE else p.textPrimary, if (sel) true else p.isDark, 40) {
                s.prefs.eqPreset = preset
                val ok = audio.applyEqPreset(preset)
                host.showToast(if (ok) "Applied $preset EQ" else "Saved $preset (use OEM DSP if locked)")
                host.navigate("audio")
            }.apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(UiKit.sdp(ctx, 4f), UiKit.sdp(ctx, 4f), UiKit.sdp(ctx, 4f), UiKit.sdp(ctx, 4f))
                }
            })
        }
        card.addView(pGrid)

        val sfx = host.getSoundFx()
        val sfxRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, UiKit.sdp(ctx, 10f), 0, 0) }
        sfxRow.addView(UiKit.pillButton(ctx, if (sfx.isAmbientPlaying()) "Stop Cabin Rain" else "Cabin Rain Loop", R.drawable.ic_weather, if (sfx.isAmbientPlaying()) p.accentSoft else p.chipBg, if (sfx.isAmbientPlaying()) p.accent else p.textPrimary, p.isDark, 38) {
            sfx.toggleCabinRain(); host.navigate("audio")
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f).apply { marginEnd = UiKit.sdp(ctx, 8f) })
        sfxRow.addView(UiKit.pillButton(ctx, "Test Startup Chime", R.drawable.ic_music, p.chipBg, p.textPrimary, p.isDark, 38) {
            sfx.play("startup_ertiga_luxury", 0.9f)
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f))
        card.addView(sfxRow)

        card.addView(View(ctx), LinearLayout.LayoutParams(1, 0, 1f))
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(UiKit.pillButton(ctx, if (audio.isMuted()) "Unmute Audio" else "Mute Audio", R.drawable.ic_volume, p.chipBg, p.textPrimary, p.isDark, 44) {
            audio.toggleMute(); host.navigate("audio")
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 44f), 1f).apply { marginEnd = UiKit.sdp(ctx, 10f) })
        val oemEq = s.headUnit.firstFor(OemCategory.EQ)
        row.addView(UiKit.pillButton(ctx, oemEq?.label ?: "OEM DSP / Sound", R.drawable.ic_sliders, p.accent, Color.WHITE, true, 44) {
            if (oemEq != null) host.launchPackageOrFallback(oemEq.packageName, oemEq.label)
            else host.openSystemSettings(android.provider.Settings.ACTION_SOUND_SETTINGS)
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 44f), 1f))
        card.addView(row)

        wrap.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== OEM HEAD UNIT HUB & CARPLAY BRIDGE ======================
    fun buildHeadUnitHub(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val hu = s.headUnit
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Head Unit Hub", "${hu.platform} · ${hu.androidVersion}") {
            host.navigate("apps")
        })

        val scroll = ScrollView(ctx)
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

        // Platform Summary Card
        val infoCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 22f)
            setPadding(UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 14f))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = UiKit.sdp(ctx, 12f) }
        }
        infoCard.addView(UiKit.text(ctx, "AUTO-DETECTED HARDWARE", 11f, p.accent, bold = true))
        infoCard.addView(MediaAndDriveScreens.infoLine(ctx, p, "Platform", hu.platform))
        infoCard.addView(MediaAndDriveScreens.infoLine(ctx, p, "Device", hu.deviceSummary))
        infoCard.addView(MediaAndDriveScreens.infoLine(ctx, p, "Display", s.display.label))
        infoCard.addView(MediaAndDriveScreens.infoLine(ctx, p, "Memory (RAM)", host.getSystemMemoryInfo()))
        col.addView(infoCard)

        // Detected OEM Apps by Vendor Category
        val appCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 22f)
            setPadding(UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 14f))
        }
        appCard.addView(UiKit.text(ctx, "DETECTED OEM APPS & CARPLAY BRIDGES", 11f, p.accent, bold = true).apply { setPadding(0, 0, 0, UiKit.sdp(ctx, 8f)) })
        var anyFound = false
        hu.detectedApps.forEach { (cat, list) ->
            if (list.isNotEmpty()) {
                anyFound = true
                appCard.addView(UiKit.text(ctx, cat.label.uppercase(Locale.US), 10.5f, p.textMuted, bold = true).apply { setPadding(0, UiKit.sdp(ctx, 6f), 0, UiKit.sdp(ctx, 4f)) })
                list.forEach { oem ->
                    appCard.addView(UiKit.pillButton(ctx, "${oem.label}  (${oem.packageName})", R.drawable.ic_apps, p.chipBg, p.textPrimary, p.isDark, 40) {
                        host.launchPackageOrFallback(oem.packageName, oem.label)
                    }.apply {
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.sdp(ctx, 40f)).apply { bottomMargin = UiKit.sdp(ctx, 6f) }
                    })
                }
            }
        }
        if (!anyFound) {
            appCard.addView(UiKit.text(ctx, "No vendor-specific OEM packages matched (ZLink, TLink, SYU, Topway, MTC, XYAuto). You can launch any installed head unit app from 'All Apps'.", 12.5f, p.textSecondary))
        }
        appCard.addView(UiKit.pillButton(ctx, "Browse All Installed Apps", R.drawable.ic_grid, p.accent, Color.WHITE, true, 42) {
            host.navigate("all_apps")
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.sdp(ctx, 42f)).apply { topMargin = UiKit.sdp(ctx, 10f) }
        })
        col.addView(appCard)

        scroll.addView(col)
        wrap.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== PARKING LOCATOR, TRIP LOG & SERVICE TRACKER ======================
    fun buildUtilities(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(DashboardScreens.screenHeader(ctx, p, "Ertiga Drive Utilities", "Parking pin, trip log & maintenance reminders") {
            host.navigate("home")
        })

        val row = LinearLayout(ctx).apply { orientation = if (s.display.isPortrait) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL }
        val gap = UiKit.sdp(ctx, 12f)

        // Left: Parking Locator + Service Tracker
        val left = ScrollView(ctx).apply { background = UiKit.card(ctx, p, 24f) }
        val lCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f))
        }
        lCol.addView(UiKit.text(ctx, "PARKING LOCATOR", 11f, p.accent, bold = true))
        val hasPin = s.prefs.hasParkedPin()
        val pinTxt = if (hasPin) {
            val ts = SimpleDateFormat("EEE, d MMM HH:mm", Locale.getDefault()).format(Date(s.prefs.parkedTimeMs))
            String.format(Locale.US, "Saved %.5f, %.5f\n%s", s.prefs.parkedLat, s.prefs.parkedLon, ts)
        } else "No parked location saved yet."
        lCol.addView(UiKit.text(ctx, pinTxt, 12.5f, p.textSecondary).apply { setPadding(0, UiKit.sdp(ctx, 6f), 0, UiKit.sdp(ctx, 10f)) })
        val pRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        pRow.addView(UiKit.pillButton(ctx, "Park Here", R.drawable.ic_pin, p.accent, Color.WHITE, true, 38) {
            host.saveParkingLocation()
        }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f).apply { marginEnd = UiKit.sdp(ctx, 6f) })
        if (hasPin) {
            pRow.addView(UiKit.pillButton(ctx, "Navigate", R.drawable.ic_nav, p.chipBg, p.textPrimary, p.isDark, 38) {
                host.navigateToParkedCar()
            }, LinearLayout.LayoutParams(0, UiKit.sdp(ctx, 38f), 1f))
        }
        lCol.addView(pRow)

        lCol.addView(UiKit.dividerH(ctx, p.cardBorder).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply { topMargin = UiKit.sdp(ctx, 14f); bottomMargin = UiKit.sdp(ctx, 12f) }
        })
        lCol.addView(UiKit.text(ctx, "ERTIGA SERVICE & REMINDERS", 11f, p.accent, bold = true))
        lCol.addView(editableRow(ctx, p, "Odometer (km)", "${s.prefs.lastOdometerKm} km") {
            promptEdit(ctx, "Current Odometer (km)", s.prefs.lastOdometerKm.toString()) { v ->
                v.toIntOrNull()?.let { s.prefs.lastOdometerKm = it; host.navigate("utilities") }
            }
        })
        lCol.addView(editableRow(ctx, p, "Next Oil Service", "${s.prefs.nextOilServiceKm} km") {
            promptEdit(ctx, "Next Oil Service (km)", s.prefs.nextOilServiceKm.toString()) { v ->
                v.toIntOrNull()?.let { s.prefs.nextOilServiceKm = it; host.navigate("utilities") }
            }
        })
        lCol.addView(editableRow(ctx, p, "Insurance Expiry", s.prefs.insuranceExpiry) {
            promptEdit(ctx, "Insurance Expiry Date", s.prefs.insuranceExpiry) { v ->
                s.prefs.insuranceExpiry = v.ifBlank { "Not set" }; host.navigate("utilities")
            }
        })
        lCol.addView(editableRow(ctx, p, "PUC Expiry", s.prefs.pucExpiry) {
            promptEdit(ctx, "PUC Certificate Expiry", s.prefs.pucExpiry) { v ->
                s.prefs.pucExpiry = v.ifBlank { "Not set" }; host.navigate("utilities")
            }
        })
        lCol.addView(editableRow(ctx, p, "CNG Hydro-Test", s.prefs.cngHydroExpiry) {
            promptEdit(ctx, "CNG Cylinder Hydro-Test Date", s.prefs.cngHydroExpiry) { v ->
                s.prefs.cngHydroExpiry = v.ifBlank { "Not applicable" }; host.navigate("utilities")
            }
        })
        left.addView(lCol)

        // Right: Saved Trip History
        val right = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f))
        }
        val tHdr = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        tHdr.addView(UiKit.text(ctx, "SAVED TRIP LOG", 11f, p.accent, bold = true))
        tHdr.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))
        tHdr.addView(UiKit.pillButton(ctx, "Save Trip", null, p.accentSoft, p.accent, p.isDark, 30) {
            host.saveCurrentTrip()
        })
        right.addView(tHdr)

        val tScroll = ScrollView(ctx)
        val tList = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(0, UiKit.sdp(ctx, 10f), 0, 0) }
        val arr = runCatching { JSONArray(s.prefs.tripHistoryJson) }.getOrNull() ?: JSONArray()
        if (arr.length() == 0) {
            tList.addView(UiKit.text(ctx, "No saved trips yet. Drive with GPS active and tap 'Save Trip' to archive distance, duration, and speed.", 12.5f, p.textSecondary))
        } else {
            for (i in arr.length() - 1 downTo 0) {
                val obj = arr.optJSONObject(i) ?: continue
                val box = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    background = UiKit.roundedBg(p.chipBg, UiKit.sdp(ctx, 14f).toFloat())
                    setPadding(UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f), UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = UiKit.sdp(ctx, 6f) }
                }
                box.addView(UiKit.text(ctx, "${obj.optString("date")} · ${obj.optString("dist")} km", 13.5f, p.textPrimary, bold = true))
                box.addView(UiKit.text(ctx, "Duration ${obj.optString("dur")} · Avg ${obj.optInt("avg")} km/h · Max ${obj.optInt("max")} km/h", 11f, p.textSecondary))
                tList.addView(box)
            }
        }
        tScroll.addView(tList)
        right.addView(tScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Ertiga S-CNG vs Petrol Live Cost & Savings Calculator
        val distKm = s.gps.tripDistanceKm.coerceAtLeast(10f)
        val pCost = (distKm / s.prefs.petrolKmpl.coerceAtLeast(1f)) * s.prefs.petrolPriceRs
        val cCost = (distKm / s.prefs.cngKmkg.coerceAtLeast(1f)) * s.prefs.cngPriceRs
        val saved = (pCost - cCost).coerceAtLeast(0f)
        val calcBox = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.roundedBg(p.accentSoft, UiKit.sdp(ctx, 14f).toFloat())
            setPadding(UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f), UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f))
            isClickable = true
            setOnClickListener {
                promptEdit(ctx, "CNG Price (₹/kg) — Petrol: ₹${s.prefs.petrolPriceRs.toInt()}/L", s.prefs.cngPriceRs.toString()) { v ->
                    v.toFloatOrNull()?.let { s.prefs.cngPriceRs = it.coerceIn(20f, 300f); host.navigate("utilities") }
                }
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = UiKit.sdp(ctx, 8f) }
        }
        val distLbl = if (s.gps.tripDistanceKm >= 0.5f) String.format(Locale.US, "%.1f km trip", s.gps.tripDistanceKm) else "10 km sample"
        calcBox.addView(UiKit.text(ctx, "S-CNG vs PETROL ($distLbl)", 10f, p.accent, bold = true))
        calcBox.addView(UiKit.text(ctx, String.format(Locale.US, "Petrol ₹%.0f  ·  CNG ₹%.0f  ·  Save ₹%.0f", pCost, cCost, saved), 12.5f, p.textPrimary, bold = true))
        calcBox.addView(UiKit.text(ctx, String.format(Locale.US, "Tap to edit ₹/kg (%.0f km/kg · %.1f km/L)", s.prefs.cngKmkg, s.prefs.petrolKmpl), 10f, p.textSecondary))
        right.addView(calcBox)

        if (s.display.isPortrait) {
            row.addView(left, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.56f).apply { bottomMargin = gap })
            row.addView(right, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.44f))
        } else {
            row.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.52f).apply { marginEnd = gap })
            row.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.48f))
        }

        wrap.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun editableRow(ctx: Context, p: com.ertigaos.headunit.theme.CarPlayPalette, label: String, value: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.ripple(UiKit.roundedBg(p.chipBg, UiKit.sdp(ctx, 12f).toFloat()), p.isDark)
            setPadding(UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f), UiKit.sdp(ctx, 12f), UiKit.sdp(ctx, 9f))
            isClickable = true
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = UiKit.sdp(ctx, 6f) }
            addView(UiKit.text(ctx, label, 12f, p.textSecondary), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(UiKit.text(ctx, value, 12.5f, p.accent, bold = true))
        }

    private fun promptEdit(ctx: Context, title: String, initial: String, onSave: (String) -> Unit) {
        val input = EditText(ctx).apply { setText(initial) }
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Save") { _, _ -> onSave(input.text.toString().trim()) }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
