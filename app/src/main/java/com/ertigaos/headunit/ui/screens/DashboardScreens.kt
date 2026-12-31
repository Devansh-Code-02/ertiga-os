package com.ertigaos.headunit.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.ertigaos.headunit.R
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.data.PrefsManager
import com.ertigaos.headunit.services.BluetoothSnapshot
import com.ertigaos.headunit.services.GpsSnapshot
import com.ertigaos.headunit.services.PlaybackSnapshot
import com.ertigaos.headunit.services.WeatherSnapshot
import com.ertigaos.headunit.services.WifiSnapshot
import com.ertigaos.headunit.theme.CarPlayPalette
import com.ertigaos.headunit.ui.MapRadarCanvas
import com.ertigaos.headunit.ui.UiKit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiState(
    val palette: CarPlayPalette,
    val prefs: PrefsManager,
    val gps: GpsSnapshot,
    val bt: BluetoothSnapshot,
    val wifi: WifiSnapshot,
    val media: PlaybackSnapshot,
    val weather: WeatherSnapshot,
    val obd: com.ertigaos.headunit.services.ObdSnapshot,
    val display: com.ertigaos.headunit.ui.DisplayProfile,
    val headUnit: com.ertigaos.headunit.services.HeadUnitInfo,
    val overspeedActive: Boolean,
    val activeScreen: String
)

interface ScreenHost {
    fun navigate(screen: String)
    fun launchGoogleMaps(query: String? = null)
    fun launchPackageOrFallback(pkg: String, label: String, fallbackAction: String? = null)
    fun launchCarPlayBridge()
    fun launchOemRadio()
    fun launchVoiceAssistant()
    fun openSystemSettings(action: String)
    fun requestPermissionsNow()
    fun onPlayPause()
    fun onNextTrack()
    fun onPrevTrack()
    fun onSeekMusic(ms: Int)
    fun onPlayLocalTrack(index: Int)
    fun onScanMusic()
    fun onResetTrip()
    fun saveCurrentTrip()
    fun saveParkingLocation()
    fun navigateToParkedCar()
    fun onRefreshWeather()
    fun onBrightnessChanged(fraction: Float)
    fun onNightDimChanged(alpha: Float)
    fun onThemeChanged()
    fun onOrientationChanged()
    fun onUiScaleChanged()
    fun onBackgroundChanged()
    fun onPickCustomWallpaper()
    fun onDockSideChanged()
    fun onClearPhotoCache()
    fun showToast(msg: String)
    fun getInstalledApps(): List<AppEntry>
    fun openUrl(url: String)
    fun openDialer()
    fun openContacts()
    fun openCallLog()
    fun openNotificationListenerSettings()
    fun openWriteSettings()
    fun openHomeLauncherPicker()
    fun getBatteryInfo(): String
    fun getSystemMemoryInfo(): String
    fun getPhotoCacheInfo(): String
    fun getLocalTracks(): List<com.ertigaos.headunit.services.LocalTrack>
    fun getPhotoLoader(): com.ertigaos.headunit.services.PhotoLoader
    fun getAudioHelper(): com.ertigaos.headunit.services.AudioManagerHelper
    fun getSoundFx(): com.ertigaos.headunit.services.SoundFx
    fun pickHomeCity()
    fun connectObd(address: String, name: String)
    fun disconnectObd()
}

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable?
)

object DashboardScreens {

    fun buildHome(ctx: Context, s: UiState, host: ScreenHost): View {
        val gap = UiKit.sdp(ctx, 12f)
        val mapCard = buildMapHeroCard(ctx, s, host)
        val rightCol = buildRightStack(ctx, s, host)

        if (s.display.isPortrait) {
            return LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
                addView(mapCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.46f).apply {
                    bottomMargin = gap
                })
                addView(rightCol, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.54f))
            }
        }

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        when {
            s.display.isUltrawide -> {
                root.addView(mapCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.60f).apply { marginEnd = gap })
                root.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.40f))
            }
            s.prefs.dashboardLayout == "media_focus" -> {
                val leftCol = buildMediaFocusLeft(ctx, s, host)
                root.addView(leftCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f).apply { marginEnd = gap })
                root.addView(mapCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f))
            }
            s.prefs.dashboardLayout == "balanced" -> {
                root.addView(mapCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.50f).apply { marginEnd = gap })
                root.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.50f))
            }
            else -> {
                root.addView(mapCard, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.57f).apply { marginEnd = gap })
                root.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.43f))
            }
        }
        return root
    }

    private fun buildMapHeroCard(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val frame = FrameLayout(ctx).apply {
            background = UiKit.card(ctx, p, 24f)
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
        }

        // Apple Maps-style lightweight backdrop
        val mapCanvas = MapRadarCanvas(ctx).apply {
            update(p, s.gps.hasFix, s.gps.bearingDeg, s.gps.accuracyMeters)
        }
        frame.addView(mapCanvas, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Top floating CarPlay navigation pill + Digital Clock/Date badge
        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), UiKit.dp(ctx, 14), 0)
        }

        val navPill = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.ripple(UiKit.roundedBg(p.cardBg, UiKit.dp(ctx, 18).toFloat(), p.cardBorder, 1), p.isDark)
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 8), UiKit.dp(ctx, 14), UiKit.dp(ctx, 8))
            isClickable = true
            setOnClickListener { host.launchGoogleMaps() }
        }
        val arrowIv = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_nav)
            setColorFilter(p.accent)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 20), UiKit.dp(ctx, 20)).apply { marginEnd = UiKit.dp(ctx, 8) }
        }
        val navTextCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        navTextCol.addView(UiKit.text(ctx, "Google Maps", 13.5f, p.textPrimary, bold = true, singleLine = true))
        navTextCol.addView(UiKit.text(ctx, s.gps.statusText, 11f, if (s.gps.hasFix) p.positive else p.textSecondary, singleLine = true))
        navPill.addView(arrowIv)
        navPill.addView(navTextCol)
        topRow.addView(navPill, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = UiKit.dp(ctx, 10)
        })

        // Live Speed Pill (shows real speed or honest --)
        val spdUnit = if (s.prefs.speedUnitMph) "mph" else "km/h"
        val spdVal = s.gps.speedKmh?.let { if (s.prefs.speedUnitMph) (it * 0.621371f).toInt().toString() else it.toInt().toString() } ?: "--"
        val speedPill = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.roundedBg(if (s.overspeedActive) p.danger else p.cardBg, UiKit.sdp(ctx, 18f).toFloat(), p.cardBorder, 1)
            setPadding(UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 6f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 6f))
            isClickable = true
            setOnClickListener { host.navigate("vehicle") }
        }
        speedPill.addView(UiKit.text(ctx, spdVal, 20f, if (s.overspeedActive) Color.WHITE else p.textPrimary, bold = true, tabular = true))
        speedPill.addView(UiKit.text(ctx, if (s.overspeedActive) "SLOW!" else spdUnit, 10f, if (s.overspeedActive) Color.WHITE else p.textSecondary, bold = true))
        topRow.addView(speedPill)

        frame.addView(topRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP))

        // Bottom overlay bar: Big digital clock + Date + quick Nav buttons
        val bottomOverlay = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.gradientBg(
                0x00000000,
                if (p.isDark) 0xD90A0D14.toInt() else 0xD9E9EEF5.toInt(),
                0f,
                orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
            )
            setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 22), UiKit.dp(ctx, 16), UiKit.dp(ctx, 14))
        }

        val clockRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            isClickable = true
            setOnClickListener { host.navigate("clock") }
        }
        val timeFmt = SimpleDateFormat(if (s.prefs.use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
        val now = Date()

        clockRow.addView(UiKit.text(ctx, timeFmt.format(now), 38f, p.textPrimary, bold = true, tabular = true))
        if (!s.prefs.use24Hour) {
            clockRow.addView(UiKit.text(ctx, amPmFmt.format(now), 13f, p.textSecondary, bold = true).apply {
                setPadding(UiKit.dp(ctx, 6), 0, 0, UiKit.dp(ctx, 6))
            })
        }
        clockRow.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))
        val dateCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        dateCol.addView(UiKit.text(ctx, dateFmt.format(now), 12.5f, p.textPrimary, bold = true, singleLine = true))
        if (s.gps.hasFix) {
            dateCol.addView(
                UiKit.text(
                    ctx,
                    String.format(Locale.US, "%.4f, %.4f", s.gps.latitude, s.gps.longitude),
                    11f, p.textSecondary, tabular = true, singleLine = true
                )
            )
        } else {
            dateCol.addView(UiKit.text(ctx, "Tap Navigate for Maps", 11f, p.textSecondary, singleLine = true))
        }
        clockRow.addView(dateCol)
        bottomOverlay.addView(clockRow)

        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(ctx, 10), 0, 0)
        }
        btnRow.addView(
            UiKit.pillButton(ctx, "Navigate", R.drawable.ic_nav, p.accent, Color.WHITE, true, 40) {
                host.launchGoogleMaps()
            },
            LinearLayout.LayoutParams(0, UiKit.dp(ctx, 40), 1f).apply { marginEnd = UiKit.dp(ctx, 8) }
        )
        btnRow.addView(
            UiKit.pillButton(ctx, "GPS Info", R.drawable.ic_gps, p.chipBg, p.textPrimary, p.isDark, 40) {
                host.navigate("nav")
            },
            LinearLayout.LayoutParams(0, UiKit.dp(ctx, 40), 1f)
        )
        bottomOverlay.addView(btnRow)

        frame.addView(bottomOverlay, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        return frame
    }

    private fun buildRightStack(ctx: Context, s: UiState, host: ScreenHost): View {
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
        }
        val gap = UiKit.dp(ctx, 12)

        // 1. Now Playing Card (exact CarPlay top-right card!)
        col.addView(
            buildMediaCard(ctx, s, host),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.44f).apply {
                bottomMargin = gap
            }
        )

        // 2. Ertiga + Weather Card (middle-right)
        val midRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        midRow.addView(
            buildErtigaMiniCard(ctx, s, host),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f).apply { marginEnd = gap }
        )
        midRow.addView(
            buildWeatherMiniCard(ctx, s, host),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f)
        )
        col.addView(
            midRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.30f).apply {
                bottomMargin = gap
            }
        )

        // 3. Quick Connectivity & Brightness Strip (bottom-right)
        col.addView(
            buildQuickStatusCard(ctx, s, host),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.26f)
        )
        return col
    }

    private fun buildMediaFocusLeft(ctx: Context, s: UiState, host: ScreenHost): View {
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val gap = UiKit.dp(ctx, 12)
        col.addView(
            buildMediaCard(ctx, s, host),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.50f).apply { bottomMargin = gap }
        )
        col.addView(
            buildErtigaMiniCard(ctx, s, host),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.25f).apply { bottomMargin = gap }
        )
        col.addView(
            buildQuickStatusCard(ctx, s, host),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.25f)
        )
        return col
    }

    private fun buildMediaCard(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.card(ctx, p, 24f)
            setPadding(UiKit.dp(ctx, 16), UiKit.dp(ctx, 14), UiKit.dp(ctx, 16), UiKit.dp(ctx, 12))
            isClickable = true
            setOnClickListener { host.navigate("music") }
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Album Art Squircle
        val artSize = UiKit.dp(ctx, 56)
        val artView = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(artSize, artSize).apply { marginEnd = UiKit.dp(ctx, 12) }
            clipToOutline = true
        }
        val bmp = s.media.albumArt
        if (bmp != null) {
            artView.background = UiKit.roundedBg(p.chipBg, UiKit.dp(ctx, 14).toFloat())
            val iv = ImageView(ctx).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            artView.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        } else {
            val sq = UiKit.squircleIcon(ctx, R.drawable.ic_music, 0xFFFF375F.toInt(), 0xFFFA2D48.toInt(), 56, 0.26f)
            artView.addView(sq, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        topRow.addView(artView)

        val meta = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        meta.addView(UiKit.text(ctx, s.media.source.uppercase(Locale.getDefault()), 10f, p.accent, bold = true, singleLine = true))
        meta.addView(UiKit.text(ctx, s.media.title, 16f, p.textPrimary, bold = true, singleLine = true).apply {
            setPadding(0, UiKit.dp(ctx, 2), 0, UiKit.dp(ctx, 2))
        })
        meta.addView(UiKit.text(ctx, s.media.artist, 12.5f, p.textSecondary, singleLine = true))
        topRow.addView(meta, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(topRow)

        // Progress bar (interactive when local music is playing)
        val dur = s.media.durationMs.coerceAtLeast(1L)
        val pos = s.media.positionMs.coerceIn(0L, dur)
        val pct = ((pos * 100L) / dur).toInt()
        val bar = View(ctx).apply {
            background = UiKit.roundedBg(p.chipBg, UiKit.dp(ctx, 3).toFloat())
        }
        val barWrap = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(ctx, 5)).apply {
                topMargin = UiKit.dp(ctx, 12)
                bottomMargin = UiKit.dp(ctx, 8)
            }
        }
        barWrap.addView(bar, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        val fillRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        if (s.media.durationMs > 0L) {
            fillRow.addView(View(ctx).apply {
                background = UiKit.roundedBg(p.accent, UiKit.dp(ctx, 3).toFloat())
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, pct.coerceAtLeast(2).toFloat()))
            fillRow.addView(View(ctx), LinearLayout.LayoutParams(0, 1, (100 - pct).coerceAtLeast(0).toFloat()))
        }
        barWrap.addView(fillRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        card.addView(barWrap)

        // Large touchscreen transport controls
        val ctrlRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        ctrlRow.addView(
            UiKit.iconCircleButton(ctx, R.drawable.ic_prev, p.chipBg, p.textPrimary, p.isDark, 44) { host.onPrevTrack() }
        )
        ctrlRow.addView(View(ctx), LinearLayout.LayoutParams(UiKit.dp(ctx, 20), 1))
        ctrlRow.addView(
            UiKit.iconCircleButton(
                ctx,
                if (s.media.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                p.accent, Color.WHITE, true, 50
            ) { host.onPlayPause() }
        )
        ctrlRow.addView(View(ctx), LinearLayout.LayoutParams(UiKit.dp(ctx, 20), 1))
        ctrlRow.addView(
            UiKit.iconCircleButton(ctx, R.drawable.ic_next, p.chipBg, p.textPrimary, p.isDark, 44) { host.onNextTrack() }
        )
        card.addView(ctrlRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return card
    }

    private fun buildErtigaMiniCard(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val gen = ErtigaCatalog.findGeneration(s.prefs.selectedGenId)
        val col = ErtigaCatalog.findColour(gen, s.prefs.selectedColourId)

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.ripple(UiKit.card(ctx, p, 22f), p.isDark)
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 10), UiKit.dp(ctx, 14), UiKit.dp(ctx, 10))
            isClickable = true
            setOnClickListener { host.navigate("gallery") }
        }
        val hdr = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        hdr.addView(View(ctx).apply {
            val sz = UiKit.dp(ctx, 12)
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = UiKit.dp(ctx, 7) }
            background = UiKit.roundedBg(col.hex, sz / 2f, p.cardBorder, 2)
        })
        hdr.addView(UiKit.text(ctx, "MARUTI ERTIGA", 10f, p.accent, bold = true, singleLine = true))
        card.addView(hdr)
        card.addView(UiKit.text(ctx, "${s.prefs.selectedYear} ${gen.shortLabel}", 16f, p.textPrimary, bold = true, singleLine = true).apply {
            setPadding(0, UiKit.dp(ctx, 4), 0, UiKit.dp(ctx, 2))
        })
        card.addView(UiKit.text(ctx, "${s.prefs.selectedVariant} · ${col.name}", 11.5f, p.textSecondary, singleLine = true))
        return card
    }

    private fun buildWeatherMiniCard(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val w = s.weather
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.ripple(UiKit.card(ctx, p, 22f), p.isDark)
            setPadding(UiKit.dp(ctx, 14), UiKit.dp(ctx, 10), UiKit.dp(ctx, 14), UiKit.dp(ctx, 10))
            isClickable = true
            setOnClickListener { host.navigate("weather") }
        }
        val top = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iv = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_weather)
            setColorFilter(if (w.available) p.accent else p.textMuted)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 18), UiKit.dp(ctx, 18)).apply { marginEnd = UiKit.dp(ctx, 6) }
        }
        top.addView(iv)
        top.addView(UiKit.text(ctx, if (w.available) "${w.tempC}°C" else "--°", 20f, p.textPrimary, bold = true, tabular = true))
        card.addView(top)
        card.addView(UiKit.text(ctx, if (w.available) w.condition else "Offline", 12f, p.textSecondary, bold = true, singleLine = true).apply {
            setPadding(0, UiKit.dp(ctx, 3), 0, UiKit.dp(ctx, 1))
        })
        card.addView(
            UiKit.text(
                ctx,
                if (w.available) (if (w.isCached) "Cached ${w.updatedText}" else w.locationLabel) else "Tap to refresh",
                10.5f, p.textMuted, singleLine = true
            )
        )
        return card
    }

    private fun buildQuickStatusCard(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.card(ctx, p, 22f)
            setPadding(UiKit.dp(ctx, 12), UiKit.dp(ctx, 8), UiKit.dp(ctx, 12), UiKit.dp(ctx, 8))
        }

        // Top row: BT, Wi-Fi, Phone, Quick Settings chips
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(miniStatusChip(ctx, p, R.drawable.ic_bluetooth, s.bt.statusText, s.bt.isConnected) {
            host.navigate("bluetooth")
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 34), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        row.addView(miniStatusChip(ctx, p, R.drawable.ic_wifi, s.wifi.statusText, s.wifi.hasInternet) {
            host.openSystemSettings(android.provider.Settings.ACTION_WIFI_SETTINGS)
        }, LinearLayout.LayoutParams(0, UiKit.dp(ctx, 34), 1f).apply { marginEnd = UiKit.dp(ctx, 6) })
        row.addView(UiKit.iconCircleButton(ctx, R.drawable.ic_sliders, p.chipBg, p.textPrimary, p.isDark, 34) {
            host.navigate("quick")
        })
        card.addView(row)

        // Bottom row: Instant Head Unit Brightness Slider
        val brightRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiKit.dp(ctx, 2), UiKit.dp(ctx, 6), 0, 0)
        }
        val sunIv = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_sun)
            setColorFilter(p.textSecondary)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 16), UiKit.dp(ctx, 16)).apply { marginEnd = UiKit.dp(ctx, 6) }
        }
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
        brightRow.addView(sunIv)
        brightRow.addView(sb, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(brightRow)
        return card
    }

    private fun miniStatusChip(
        ctx: Context,
        p: CarPlayPalette,
        iconRes: Int,
        label: String,
        active: Boolean,
        onClick: () -> Unit
    ): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = UiKit.ripple(UiKit.roundedBg(if (active) p.accentSoft else p.chipBg, UiKit.dp(ctx, 14).toFloat()), p.isDark)
        setPadding(UiKit.dp(ctx, 9), 0, UiKit.dp(ctx, 9), 0)
        isClickable = true
        setOnClickListener { onClick() }
        val iv = ImageView(ctx).apply {
            setImageResource(iconRes)
            setColorFilter(if (active) p.accent else p.textSecondary)
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 15), UiKit.dp(ctx, 15)).apply { marginEnd = UiKit.dp(ctx, 5) }
        }
        addView(iv)
        addView(UiKit.text(ctx, label, 11f, if (active) p.accent else p.textPrimary, bold = true, singleLine = true))
    }

    // ====================== CARPLAY APP GRID ======================
    fun buildAppsGrid(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        data class CarPlayTile(val key: String, val label: String, val icon: Int, val c1: Int, val c2: Int)

        val tiles = listOf(
            CarPlayTile("nav", "Navigation", R.drawable.ic_nav, 0xFF34C759.toInt(), 0xFF0A84FF.toInt()),
            CarPlayTile("music", "Music", R.drawable.ic_music, 0xFFFF375F.toInt(), 0xFFFA2D48.toInt()),
            CarPlayTile("phone", "Phone", R.drawable.ic_phone, 0xFF32D74B.toInt(), 0xFF1F9D38.toInt()),
            CarPlayTile("bluetooth", "Bluetooth", R.drawable.ic_bluetooth, 0xFF0A84FF.toInt(), 0xFF0051B5.toInt()),
            CarPlayTile("radio", "Radio", R.drawable.ic_radio, 0xFFFF9F0A.toInt(), 0xFFFF6B00.toInt()),
            CarPlayTile("vehicle", "Vehicle", R.drawable.ic_car, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt()),
            CarPlayTile("obd", "OBD-II Live", R.drawable.ic_obd, 0xFFFF6B35.toInt(), 0xFFD9480F.toInt()),
            CarPlayTile("weather", "Weather", R.drawable.ic_weather, 0xFF5AC8FA.toInt(), 0xFF007AFF.toInt()),
            CarPlayTile("gallery", "Ertiga Gallery", R.drawable.ic_gallery, 0xFFBF5AF2.toInt(), 0xFF8E44AD.toInt()),
            CarPlayTile("audio", "Sound & EQ", R.drawable.ic_volume, 0xFFFF453A.toInt(), 0xFFC026D3.toInt()),
            CarPlayTile("utilities", "Park & Service", R.drawable.ic_pin, 0xFF10B981.toInt(), 0xFF047857.toInt()),
            CarPlayTile("carplay_bridge", "CarPlay / AA", R.drawable.ic_dashboard, 0xFF0EA5E9.toInt(), 0xFF2563EB.toInt()),
            CarPlayTile("hub", "Head Unit Hub", R.drawable.ic_sliders, 0xFF6366F1.toInt(), 0xFF4338CA.toInt()),
            CarPlayTile("quick", "Quick Controls", R.drawable.ic_sliders, 0xFF64748B.toInt(), 0xFF334155.toInt()),
            CarPlayTile("clock", "Dash Clock", R.drawable.ic_clock, 0xFF1E293B.toInt(), 0xFF0F172A.toInt()),
            CarPlayTile("all_apps", "All Apps", R.drawable.ic_apps, 0xFF14B8A6.toInt(), 0xFF0F766E.toInt()),
            CarPlayTile("settings", "Settings", R.drawable.ic_settings, 0xFF8E8E93.toInt(), 0xFF48484A.toInt())
        )

        val iconDp = when (s.prefs.iconSizeMode) {
            "compact" -> 64
            "large" -> 86
            else -> 74
        }

        val scroll = ScrollView(ctx).apply { isVerticalScrollBarEnabled = false }
        val grid = GridLayout(ctx).apply {
            columnCount = com.ertigaos.headunit.ui.DisplayAdapter.appsGridColumns(s.display)
            useDefaultMargins = false
            setPadding(UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 14f), UiKit.sdp(ctx, 16f), UiKit.sdp(ctx, 16f))
        }

        tiles.forEach { t ->
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(UiKit.dp(ctx, 10), UiKit.dp(ctx, 14), UiKit.dp(ctx, 10), UiKit.dp(ctx, 14))
                background = UiKit.ripple(UiKit.roundedBg(0x00000000, UiKit.dp(ctx, 20).toFloat()), p.isDark)
                isClickable = true
                setOnClickListener { host.navigate(t.key) }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            }
            val sq = UiKit.squircleIcon(ctx, t.icon, t.c1, t.c2, iconDp, 0.24f)
            sq.setOnClickListener { host.navigate(t.key) }
            cell.addView(sq)
            cell.addView(UiKit.text(ctx, t.label, 13.5f, p.textPrimary, bold = true, singleLine = true).apply {
                setPadding(0, UiKit.dp(ctx, 9), 0, 0)
            })
            grid.addView(cell)
        }

        scroll.addView(grid)
        return scroll
    }

    // ====================== ALL INSTALLED ANDROID APPS ======================
    fun buildAllApps(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val apps = host.getInstalledApps()
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(screenHeader(ctx, p, "Head Unit Apps (${apps.size})", "${s.headUnit.platform} · ${s.display.label}") {
            host.navigate("apps")
        })
        val scroll = ScrollView(ctx)
        val grid = GridLayout(ctx).apply {
            columnCount = com.ertigaos.headunit.ui.DisplayAdapter.allAppsGridColumns(s.display)
            setPadding(UiKit.sdp(ctx, 8f), UiKit.sdp(ctx, 6f), UiKit.sdp(ctx, 8f), UiKit.sdp(ctx, 16f))
        }
        apps.forEach { app ->
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(UiKit.dp(ctx, 8), UiKit.dp(ctx, 12), UiKit.dp(ctx, 8), UiKit.dp(ctx, 12))
                background = UiKit.ripple(UiKit.roundedBg(0x00000000, UiKit.dp(ctx, 16).toFloat()), p.isDark)
                isClickable = true
                setOnClickListener {
                    host.launchPackageOrFallback(app.packageName, app.label, null)
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            }
            val iv = ImageView(ctx).apply {
                setImageDrawable(app.icon)
                val sz = UiKit.dp(ctx, 52)
                layoutParams = LinearLayout.LayoutParams(sz, sz)
            }
            cell.addView(iv)
            cell.addView(UiKit.text(ctx, app.label, 12f, p.textPrimary, bold = false, singleLine = true).apply {
                gravity = Gravity.CENTER
                setPadding(0, UiKit.dp(ctx, 6), 0, 0)
            })
            grid.addView(cell)
        }
        scroll.addView(grid)
        wrap.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    // ====================== FULLSCREEN DASH CLOCK ======================
    fun buildClock(ctx: Context, s: UiState, host: ScreenHost): View {
        val p = s.palette
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.card(ctx, p, 26f)
            setPadding(UiKit.dp(ctx, 28), UiKit.dp(ctx, 24), UiKit.dp(ctx, 28), UiKit.dp(ctx, 24))
        }
        val now = Date()
        val timeFmt = SimpleDateFormat(
            when {
                s.prefs.clockStyle == "classic" && s.prefs.use24Hour -> "HH:mm:ss"
                s.prefs.clockStyle == "classic" -> "h:mm:ss a"
                s.prefs.use24Hour -> "HH:mm"
                else -> "h:mm a"
            },
            Locale.getDefault()
        )
        val dateFmt = SimpleDateFormat("EEEE · d MMMM yyyy", Locale.getDefault())
        val gen = ErtigaCatalog.findGeneration(s.prefs.selectedGenId)

        val timeTv = UiKit.text(
            ctx, timeFmt.format(now),
            when (s.prefs.clockStyle) {
                "compact" -> 64f
                "led" -> 86f
                else -> 92f
            },
            if (s.prefs.clockStyle == "led") p.accent else p.textPrimary,
            bold = true,
            tabular = true
        ).apply {
            if (s.prefs.clockStyle == "led") typeface = Typeface.MONOSPACE
        }
        root.addView(timeTv)
        root.addView(UiKit.text(ctx, dateFmt.format(now), 20f, p.textSecondary, bold = false).apply {
            setPadding(0, UiKit.dp(ctx, 10), 0, UiKit.dp(ctx, 20))
        })
        val infoRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        if (s.weather.available) {
            infoRow.addView(UiKit.pillButton(ctx, "${s.weather.tempC}°C  ${s.weather.condition}", R.drawable.ic_weather, p.chipBg, p.textPrimary, p.isDark, 40) {
                host.navigate("weather")
            })
            infoRow.addView(View(ctx), LinearLayout.LayoutParams(UiKit.dp(ctx, 12), 1))
        }
        infoRow.addView(UiKit.pillButton(ctx, "${s.prefs.selectedYear} Ertiga ${gen.shortLabel}", R.drawable.ic_car, p.chipBg, p.textPrimary, p.isDark, 40) {
            host.navigate("gallery")
        })
        root.addView(infoRow)

        val styleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(ctx, 22), 0, 0)
        }
        listOf("minimal" to "Minimal", "led" to "Digital LED", "classic" to "Classic", "compact" to "Compact").forEach { (id, lbl) ->
            val sel = s.prefs.clockStyle == id
            styleRow.addView(
                UiKit.pillButton(ctx, lbl, null, if (sel) p.accent else p.chipBg, if (sel) Color.WHITE else p.textPrimary, if (sel) true else p.isDark, 36) {
                    s.prefs.clockStyle = id
                    host.navigate("clock")
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.dp(ctx, 36)).apply {
                        marginEnd = UiKit.dp(ctx, 8)
                    }
                }
            )
        }
        root.addView(styleRow)
        return root
    }

    fun screenHeader(ctx: Context, p: CarPlayPalette, title: String, subtitle: String, onBack: () -> Unit): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, UiKit.dp(ctx, 10))
        }
        row.addView(UiKit.iconCircleButton(ctx, R.drawable.ic_back, p.chipBg, p.textPrimary, p.isDark, 40, onBack).apply {
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(ctx, 40), UiKit.dp(ctx, 40)).apply { marginEnd = UiKit.dp(ctx, 12) }
        })
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.text(ctx, title, 20f, p.textPrimary, bold = true, singleLine = true))
        col.addView(UiKit.text(ctx, subtitle, 12f, p.textSecondary, singleLine = true))
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }
}
