package com.ertigaos.headunit

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.data.ErtigaPhotoCatalog
import com.ertigaos.headunit.data.PrefsManager
import com.ertigaos.headunit.services.AudioManagerHelper
import com.ertigaos.headunit.services.BluetoothMonitor
import com.ertigaos.headunit.services.BluetoothSnapshot
import com.ertigaos.headunit.services.ErtigaMusicController
import com.ertigaos.headunit.services.GpsSnapshot
import com.ertigaos.headunit.services.HeadUnitDetector
import com.ertigaos.headunit.services.HeadUnitInfo
import com.ertigaos.headunit.services.LocalTrack
import com.ertigaos.headunit.services.LocationTracker
import com.ertigaos.headunit.services.ObdManager
import com.ertigaos.headunit.services.ObdSnapshot
import com.ertigaos.headunit.services.OemCategory
import com.ertigaos.headunit.services.PhotoLoader
import com.ertigaos.headunit.services.PlaybackSnapshot
import com.ertigaos.headunit.services.WeatherFetcher
import com.ertigaos.headunit.services.WeatherSnapshot
import com.ertigaos.headunit.services.WifiMonitor
import com.ertigaos.headunit.services.WifiSnapshot
import com.ertigaos.headunit.theme.CarPlayPalette
import com.ertigaos.headunit.theme.ThemeEngine
import com.ertigaos.headunit.ui.BottomBarView
import com.ertigaos.headunit.ui.CarPlayDockView
import com.ertigaos.headunit.ui.DisplayAdapter
import com.ertigaos.headunit.ui.DisplayProfile
import com.ertigaos.headunit.ui.UiKit
import com.ertigaos.headunit.ui.screens.AppEntry
import com.ertigaos.headunit.ui.screens.DashboardScreens
import com.ertigaos.headunit.ui.screens.ExtraScreens
import com.ertigaos.headunit.ui.screens.GalleryAndSettingsScreens
import com.ertigaos.headunit.ui.screens.MediaAndDriveScreens
import com.ertigaos.headunit.ui.screens.ScreenHost
import com.ertigaos.headunit.ui.screens.UiState
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), ScreenHost {

    private lateinit var prefs: PrefsManager
    private lateinit var palette: CarPlayPalette
    private lateinit var displayProfile: DisplayProfile
    private lateinit var headUnitInfo: HeadUnitInfo
    private lateinit var locationTracker: LocationTracker
    private lateinit var btMonitor: BluetoothMonitor
    private lateinit var wifiMonitor: WifiMonitor
    private lateinit var musicCtrl: ErtigaMusicController
    private lateinit var weatherFetcher: WeatherFetcher
    private lateinit var photoLoader: PhotoLoader
    private lateinit var audioHelper: AudioManagerHelper
    private lateinit var soundFx: com.ertigaos.headunit.services.SoundFx
    private lateinit var obdManager: ObdManager

    private lateinit var rootFrame: FrameLayout
    private lateinit var bgImageView: ImageView
    private lateinit var bgScrimView: View
    private lateinit var shellBox: LinearLayout
    private lateinit var dockView: CarPlayDockView
    private lateinit var mainCol: LinearLayout
    private lateinit var contentFrame: FrameLayout
    private lateinit var bottomBar: BottomBarView
    private lateinit var nightDimOverlay: View
    private lateinit var callBannerView: LinearLayout

    private val handler = Handler(Looper.getMainLooper())
    private var activeScreen = "home"
    private var gpsState = GpsSnapshot()
    private var btState = BluetoothSnapshot()
    private var wifiState = WifiSnapshot()
    private var mediaState = PlaybackSnapshot()
    private var weatherState = WeatherSnapshot()
    private var obdState = ObdSnapshot()
    private var navTurnState = com.ertigaos.headunit.services.NavTurnInfo()
    private var callDismissed = false
    private var lastWeatherAttemptMs = 0L
    private var lastOverspeedChimeMs = 0L
    private var lastDayNightCheckMs = 0L
    private var overspeedActive = false
    private var batterySummary = "Not reported"
    private var cachedInstalledApps: List<AppEntry>? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val mv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
            val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val parts = mutableListOf<String>()
            if (mv > 500) parts.add(String.format(Locale.US, "%.2f V", mv / 1000f))
            if (lvl in 0..100) parts.add("$lvl%")
            if (temp in -49..1199) parts.add("${temp / 10}°C")
            batterySummary = if (parts.isNotEmpty()) parts.joinToString(" · ") else "Not reported by MCU"
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            musicCtrl.tickProgress()
            updateChrome()
            if (activeScreen == "clock") {
                renderScreen(animate = false)
            }
            val nowMs = System.currentTimeMillis()
            if (prefs.autoDayNight && (nowMs - lastDayNightCheckMs) > 60_000L) {
                lastDayNightCheckMs = nowMs
                val updated = ThemeEngine.resolve(prefs, if (gpsState.hasFix) gpsState.latitude else null, if (gpsState.hasFix) gpsState.longitude else null)
                if (updated.id != palette.id) {
                    palette = updated
                    refreshBackground()
                    updateChrome()
                    renderScreen(animate = false)
                }
            }
            if (wifiState.hasInternet && (nowMs - lastWeatherAttemptMs) > 1_800_000L) {
                onRefreshWeather()
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        prefs = PrefsManager(this)
        applyOrientationPreference()
        DisplayAdapter.userScaleOverride = prefs.uiScaleOverride
        displayProfile = DisplayAdapter.measure(this)
        headUnitInfo = HeadUnitDetector.detect(this)
        palette = ThemeEngine.resolve(prefs)

        photoLoader = PhotoLoader(this)
        weatherFetcher = WeatherFetcher(prefs)
        weatherState = weatherFetcher.loadCached()
        audioHelper = AudioManagerHelper(this)
        soundFx = com.ertigaos.headunit.services.SoundFx(this).apply { enabled = prefs.soundEffectsEnabled }
        obdManager = ObdManager(this) { snap ->
            val wasConnected = obdState.connected
            obdState = snap
            if (!wasConnected && snap.connected) soundFx.play("obd_connected", 0.85f)
            if (activeScreen == "obd" || activeScreen == "vehicle") {
                renderScreen(animate = false)
            }
        }

        locationTracker = LocationTracker(this) { snap ->
            handler.post {
                val hadFix = gpsState.hasFix
                gpsState = snap
                val limit = prefs.overspeedAlertKmh
                val over = limit > 0 && snap.speedKmh != null && snap.speedKmh > limit
                if (over && (System.currentTimeMillis() - lastOverspeedChimeMs) > 15_000L) {
                    lastOverspeedChimeMs = System.currentTimeMillis()
                    soundFx.play("overspeed_chime", 0.9f)
                }
                overspeedActive = over
                updateChrome()
                if (activeScreen == "home" || activeScreen == "nav" || activeScreen == "vehicle") {
                    renderScreen(animate = false)
                }
                if (!hadFix && snap.hasFix && wifiState.hasInternet) {
                    onRefreshWeather()
                }
            }
        }
        btMonitor = BluetoothMonitor(this) { snap ->
            handler.post {
                btState = snap
                updateChrome()
                if (activeScreen == "bluetooth" || activeScreen == "phone" || activeScreen == "home" || activeScreen == "obd") {
                    renderScreen(animate = false)
                }
            }
        }
        wifiMonitor = WifiMonitor(this) { snap ->
            handler.post {
                val wasOnline = wifiState.hasInternet
                wifiState = snap
                updateChrome()
                if (!wasOnline && snap.hasInternet) {
                    onRefreshWeather()
                    if (prefs.autoFetchPhotosWifi) refreshBackground()
                }
                if (activeScreen == "home" || activeScreen == "settings") {
                    renderScreen(animate = false)
                }
            }
        }
        musicCtrl = ErtigaMusicController(this) { snap ->
            handler.post {
                mediaState = snap
                if (activeScreen == "home" || activeScreen == "music") {
                    renderScreen(animate = false)
                }
            }
        }
        com.ertigaos.headunit.services.ErtigaMediaListener.onNavTurnUpdate = { info ->
            handler.post {
                navTurnState = info
                if (activeScreen == "home" || activeScreen == "nav") {
                    renderScreen(animate = false)
                }
            }
        }
        com.ertigaos.headunit.services.ErtigaMediaListener.onCallUpdate = { info ->
            handler.post { updateIncomingCallBanner(info) }
        }

        buildShell()
        applyWindowBrightness(prefs.windowBrightness)
        applyNightDim(prefs.nightDimAlpha)
        applyImmersiveMode()
        refreshBackground()
        updateChrome()
        renderScreen(animate = false)

        if (prefs.showStartupSplash) {
            soundFx.play("startup_ertiga_luxury", 0.72f)
            showStartupSplashOverlay()
        }

        if (!locationTracker.hasLocationPermission() && prefs.cachedWeatherJson.isNullOrEmpty()) {
            handler.postDelayed({ showPermissionRationaleIfNeeded() }, 900L)
        }
    }

    private fun installCrashLogger() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, ex ->
            runCatching {
                File(filesDir, "last_crash.txt").writeText("${Date()}\n${ex.javaClass.name}: ${ex.message}\n${ex.stackTraceToString().take(3000)}")
            }
            prev?.uncaughtException(thread, ex)
        }
    }

    private fun applyOrientationPreference() {
        requestedOrientation = when (prefs.orientationMode) {
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "rev_landscape" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun buildShell() {
        rootFrame = FrameLayout(this)

        bgImageView = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        bgScrimView = View(this)
        rootFrame.addView(bgImageView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        rootFrame.addView(bgScrimView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        shellBox = LinearLayout(this).apply {
            val pad = UiKit.sdp(this@MainActivity, 10f)
            setPadding(pad, pad, pad, pad)
        }

        dockView = CarPlayDockView(
            context = this,
            onNavigate = { target ->
                if (target == "carplay") launchCarPlayBridge() else navigate(target)
            },
            onGridOrHome = { navigate(if (activeScreen == "home") "apps" else "home") },
            onClockClick = { navigate("clock") },
            onVoiceClick = { launchVoiceAssistant() }
        )

        mainCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        contentFrame = FrameLayout(this)
        bottomBar = BottomBarView(
            context = this,
            onNavigate = { target -> navigate(target) },
            onToggleTheme = {
                prefs.themeId = if (palette.isDark) "carplay_light" else "carplay_dark"
                prefs.autoDayNight = false
                onThemeChanged()
            }
        )

        val barH = UiKit.dp(this, DisplayAdapter.bottomBarHeightDp(displayProfile))
        mainCol.addView(contentFrame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            bottomMargin = UiKit.sdp(this@MainActivity, 8f)
        })
        mainCol.addView(bottomBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, barH))

        attachDockAndMain()
        rootFrame.addView(shellBox, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Non-interactive anti-glare night dimmer overlay
        nightDimOverlay = View(this).apply {
            isClickable = false
            isFocusable = false
        }
        rootFrame.addView(nightDimOverlay, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Floating Liquid Glass Incoming Call Banner (shown only when a call notification arrives)
        callBannerView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            setPadding(UiKit.sdp(this@MainActivity, 16f), UiKit.sdp(this@MainActivity, 10f), UiKit.sdp(this@MainActivity, 12f), UiKit.sdp(this@MainActivity, 10f))
        }
        rootFrame.addView(callBannerView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = UiKit.sdp(this@MainActivity, 14f)
        })

        setContentView(rootFrame)
    }

    private fun attachDockAndMain() {
        displayProfile = DisplayAdapter.measure(this)
        shellBox.removeAllViews()
        val gap = UiKit.sdp(this, 10f)
        val dockDp = DisplayAdapter.dockThicknessDp(displayProfile)
        val dockPx = UiKit.dp(this, dockDp)

        if (displayProfile.isPortrait) {
            shellBox.orientation = LinearLayout.VERTICAL
            shellBox.addView(dockView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dockPx).apply { bottomMargin = gap })
            shellBox.addView(mainCol, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        } else {
            shellBox.orientation = LinearLayout.HORIZONTAL
            if (prefs.dockOnRight) {
                shellBox.addView(mainCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginEnd = gap })
                shellBox.addView(dockView, LinearLayout.LayoutParams(dockPx, LinearLayout.LayoutParams.MATCH_PARENT))
            } else {
                shellBox.addView(dockView, LinearLayout.LayoutParams(dockPx, LinearLayout.LayoutParams.MATCH_PARENT).apply { marginEnd = gap })
                shellBox.addView(mainCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        displayProfile = DisplayAdapter.measure(this)
        attachDockAndMain()
        updateChrome()
        renderScreen(animate = false)
    }

    // Handle hardware Steering Wheel Controls (SWC) & physical media keys across all head units
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { onPlayPause(); return true }
                KeyEvent.KEYCODE_MEDIA_NEXT -> { onNextTrack(); return true }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { onPrevTrack(); return true }
                KeyEvent.KEYCODE_VOICE_ASSIST, KeyEvent.KEYCODE_SEARCH -> { launchVoiceAssistant(); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun showStartupSplashOverlay() {
        val gen = ErtigaCatalog.findGeneration(prefs.selectedGenId)
        val splash = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = UiKit.gradientBg(palette.bgTop, palette.bgBottom)
            isClickable = true
        }
        splash.addView(UiKit.squircleIcon(this, R.drawable.ic_launcher_ertiga, 0xFF0E172A.toInt(), 0xFF0A84FF.toInt(), 92, 0.08f))
        splash.addView(UiKit.text(this, "ERtiga OS", 30f, palette.textPrimary, bold = true).apply {
            setPadding(0, UiKit.sdp(this@MainActivity, 14f), 0, UiKit.sdp(this@MainActivity, 4f))
        })
        splash.addView(UiKit.text(this, "Maruti Suzuki Ertiga · ${gen.label} · v2.0 Universal", 13f, palette.textSecondary))
        rootFrame.addView(splash, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        handler.postDelayed({
            splash.animate().alpha(0f).setDuration(220L).withEndAction {
                rootFrame.removeView(splash)
            }.start()
        }, 600L)
    }

    private fun refreshBackground() {
        rootFrame.background = UiKit.gradientBg(palette.bgTop, palette.bgBottom)
        if (!prefs.usePhotoAsBackground) {
            bgImageView.setImageDrawable(null)
            bgScrimView.setBackgroundColor(Color.TRANSPARENT)
            return
        }
        val customPath = prefs.customWallpaperPath
        if (!customPath.isNullOrBlank()) {
            photoLoader.loadCustomFile(customPath, 1280) { bmp ->
                bgImageView.setImageBitmap(bmp)
                bgScrimView.setBackgroundColor(if (bmp != null) palette.photoScrim else Color.TRANSPARENT)
            }
            return
        }
        val photo = ErtigaPhotoCatalog.findById(prefs.selectedPhotoId)
            ?: ErtigaPhotoCatalog.forGeneration(prefs.selectedGenId).first()
        val wp = com.ertigaos.headunit.data.WallpaperCatalog.find(prefs.selectedWallpaperId)
            ?: com.ertigaos.headunit.data.WallpaperCatalog.items.first()
        // Show crisp offline 1920x1080 CarPlay/Ertiga wallpaper immediately while checking for real Ertiga photo
        com.ertigaos.headunit.data.WallpaperCatalog.loadAsync(this, wp, 1280) { wpBmp ->
            if (wpBmp != null) {
                bgImageView.setImageBitmap(wpBmp)
                bgScrimView.setBackgroundColor(if (palette.isDark) 0x42000000 else 0x26FFFFFF)
            }
        }
        if (photoLoader.isAvailableLocally(photo) || prefs.autoFetchPhotosWifi) {
            photoLoader.load(photo, 1280, allowNetwork = prefs.autoFetchPhotosWifi) { bmp, _ ->
                if (bmp != null) {
                    bgImageView.setImageBitmap(bmp)
                    bgScrimView.setBackgroundColor(palette.photoScrim)
                }
            }
        }
    }

    private fun updateChrome() {
        val now = Date()
        val clockFmt = SimpleDateFormat(if (prefs.use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        dockView.applyState(
            p = palette,
            isPortrait = displayProfile.isPortrait,
            slots = Triple(prefs.dockSlot1, prefs.dockSlot2, prefs.dockSlot3),
            clockText = clockFmt.format(now),
            activeScreen = activeScreen,
            wifiOn = wifiState.wifiEnabled,
            hasInternet = wifiState.hasInternet,
            btConnected = btState.isConnected,
            btEnabled = btState.enabled,
            gpsFix = gpsState.hasFix
        )
        bottomBar.applyState(palette, activeScreen, dateFmt.format(now))
    }

    private fun renderScreen(animate: Boolean) {
        val state = UiState(
            palette = palette,
            prefs = prefs,
            gps = gpsState,
            bt = btState,
            wifi = wifiState,
            media = mediaState,
            weather = weatherState,
            obd = obdState,
            display = displayProfile,
            headUnit = headUnitInfo,
            navTurn = navTurnState,
            overspeedActive = overspeedActive,
            activeScreen = activeScreen
        )
        val view = when (activeScreen) {
            "apps" -> DashboardScreens.buildAppsGrid(this, state, this)
            "all_apps" -> DashboardScreens.buildAllApps(this, state, this)
            "clock" -> DashboardScreens.buildClock(this, state, this)
            "nav" -> MediaAndDriveScreens.buildNav(this, state, this)
            "music" -> MediaAndDriveScreens.buildMusic(this, state, this)
            "bluetooth" -> MediaAndDriveScreens.buildBluetooth(this, state, this)
            "phone" -> MediaAndDriveScreens.buildPhone(this, state, this)
            "radio" -> MediaAndDriveScreens.buildRadio(this, state, this)
            "vehicle" -> MediaAndDriveScreens.buildVehicle(this, state, this)
            "obd" -> ExtraScreens.buildObd(this, state, this)
            "audio" -> ExtraScreens.buildAudio(this, state, this)
            "hub" -> ExtraScreens.buildHeadUnitHub(this, state, this)
            "utilities" -> ExtraScreens.buildUtilities(this, state, this)
            "weather" -> GalleryAndSettingsScreens.buildWeather(this, state, this)
            "gallery" -> GalleryAndSettingsScreens.buildGallery(this, state, this)
            "quick" -> GalleryAndSettingsScreens.buildQuickSettings(this, state, this)
            "settings" -> GalleryAndSettingsScreens.buildSettings(this, state, this)
            else -> DashboardScreens.buildHome(this, state, this)
        }
        bottomBar.visibility = if (activeScreen == "home") View.GONE else View.VISIBLE
        contentFrame.removeAllViews()
        if (animate) {
            view.alpha = 0f
            contentFrame.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            view.animate().alpha(1f).setDuration(140L).start()
        } else {
            contentFrame.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveMode()
        locationTracker.start()
        btMonitor.start()
        wifiMonitor.start()
        musicCtrl.scanLocalLibrary()
        runCatching { registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        com.ertigaos.headunit.services.ErtigaMediaListener.instance?.pollActiveSession()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tickRunnable)
        locationTracker.stop()
        btMonitor.stop()
        wifiMonitor.stop()
        runCatching { unregisterReceiver(batteryReceiver) }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        com.ertigaos.headunit.services.ErtigaMediaListener.onNavTurnUpdate = null
        com.ertigaos.headunit.services.ErtigaMediaListener.onCallUpdate = null
        musicCtrl.release()
        weatherFetcher.shutdown()
        photoLoader.shutdown()
        audioHelper.release()
        soundFx.release()
        obdManager.shutdown()
    }

    override fun onBackPressed() {
        if (activeScreen != "home") navigate("home")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveMode()
    }

    @Suppress("DEPRECATION")
    private fun applyImmersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    private fun applyWindowBrightness(fraction: Float) {
        val lp = window.attributes
        lp.screenBrightness = fraction.coerceIn(0.15f, 1.0f)
        window.attributes = lp
        if (Settings.System.canWrite(this)) {
            runCatching {
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, (fraction * 255).toInt().coerceIn(25, 255))
            }
        }
    }

    private fun applyNightDim(alpha: Float) {
        val a = (alpha.coerceIn(0f, 0.55f) * 255).toInt()
        nightDimOverlay.setBackgroundColor(Color.argb(a, 0, 0, 0))
    }

    private fun showPermissionRationaleIfNeeded() {
        AlertDialog.Builder(this)
            .setTitle("Permissions for ERtiga OS")
            .setMessage("ERtiga OS requests Location (for real GPS speed, coordinates, weather, solar Day/Night & Wi-Fi SSID), Storage/Audio (for local MP3 music), and Bluetooth Connect (on Android 12+ for real BT status & ELM327 OBD-II). Every permission is optional.")
            .setPositiveButton("Allow") { _, _ -> requestPermissionsNow() }
            .setNegativeButton("Later", null)
            .show()
    }

    override fun requestPermissionsNow() {
        val reqs = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) {
            reqs.add("android.permission.READ_MEDIA_AUDIO")
        } else {
            reqs.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT >= 31) {
            reqs.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        val missing = reqs.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 101)
        } else {
            showToast("Core permissions already granted")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        locationTracker.start()
        btMonitor.refresh()
        wifiMonitor.refresh()
        musicCtrl.scanLocalLibrary()
        renderScreen(animate = false)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 202 && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                val out = File(filesDir, "custom_wallpaper.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(out).use { fos -> input.copyTo(fos) }
                }
                prefs.customWallpaperPath = out.absolutePath
                prefs.usePhotoAsBackground = true
                refreshBackground()
                showToast("Custom wallpaper applied")
            } catch (_: Throwable) {
                showToast("Could not load selected image")
            }
        }
    }

    // ==================== ScreenHost Callbacks ====================
    override fun navigate(screen: String) {
        if (screen == "carplay_bridge") {
            launchCarPlayBridge()
            return
        }
        val animate = screen != activeScreen
        activeScreen = screen
        updateChrome()
        renderScreen(animate = animate)
    }

    override fun launchGoogleMaps(query: String?) {
        val uri = if (query.isNullOrBlank()) {
            if (gpsState.hasFix) Uri.parse("geo:${gpsState.latitude},${gpsState.longitude}?z=15")
            else Uri.parse("geo:0,0?q=")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                showToast("No navigation app installed.")
            }
        }
    }

    override fun launchPackageOrFallback(pkg: String, label: String, fallbackAction: String?) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null) {
            try {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
                return
            } catch (_: Throwable) {}
        }
        if (fallbackAction != null) openSystemSettings(fallbackAction)
        else showToast("$label is not installed on this head unit")
    }

    override fun launchCarPlayBridge() {
        val bridge = headUnitInfo.firstFor(OemCategory.CARPLAY)
        if (bridge != null) {
            launchPackageOrFallback(bridge.packageName, bridge.label)
        } else {
            showToast("No CarPlay/AA link app found (ZLink/TLink/AutoKit/HUR). Check Head Unit Hub.")
            navigate("hub")
        }
    }

    override fun launchOemRadio() {
        val r = headUnitInfo.firstFor(OemCategory.RADIO)
        if (r != null) {
            launchPackageOrFallback(r.packageName, r.label)
        } else {
            showToast("No vendor FM Radio matched. Pick yours from All Apps.")
            navigate("all_apps")
        }
    }

    override fun launchVoiceAssistant() {
        val intents = listOf(
            Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent("android.intent.action.ASSIST").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        for (i in intents) {
            try {
                startActivity(i)
                return
            } catch (_: Throwable) {}
        }
        showToast("No Voice Assistant installed (Google Assistant / Gemini)")
    }

    override fun openSystemSettings(action: String) {
        try {
            val intent = if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                Intent(action, Uri.parse("package:$packageName"))
            } else {
                Intent(action)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Throwable) {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    override fun onPlayPause() = musicCtrl.playPause()
    override fun onNextTrack() = musicCtrl.next()
    override fun onPrevTrack() = musicCtrl.previous()
    override fun onSeekMusic(ms: Int) = musicCtrl.seekTo(ms)
    override fun onPlayLocalTrack(index: Int) = musicCtrl.playLocalIndex(index)
    override fun onScanMusic() {
        if (!musicCtrl.hasStoragePermission()) requestPermissionsNow()
        else {
            musicCtrl.scanLocalLibrary()
            showToast("Scanning local audio files...")
        }
    }

    override fun onResetTrip() {
        locationTracker.resetTrip()
        showToast("Trip odometer reset")
    }

    override fun saveCurrentTrip() {
        if (gpsState.tripDistanceKm < 0.05f && gpsState.tripDurationSec < 15L) {
            showToast("Drive a bit with GPS active before saving trip")
            return
        }
        val arr = runCatching { JSONArray(prefs.tripHistoryJson) }.getOrNull() ?: JSONArray()
        val m = gpsState.tripDurationSec / 60L
        val obj = JSONObject().apply {
            put("date", SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(Date()))
            put("dist", String.format(Locale.US, "%.2f", gpsState.tripDistanceKm))
            put("dur", String.format(Locale.US, "%dm %02ds", m, gpsState.tripDurationSec % 60L))
            put("avg", gpsState.tripAvgSpeedKmh.toInt())
            put("max", gpsState.tripMaxSpeedKmh.toInt())
        }
        arr.put(obj)
        // Keep last 30 trips cleanly
        val trimmed = JSONArray()
        val start = (arr.length() - 30).coerceAtLeast(0)
        for (i in start until arr.length()) trimmed.put(arr.get(i))
        prefs.tripHistoryJson = trimmed.toString()
        soundFx.play("trip_saved", 0.85f)
        showToast("Trip saved to history")
        navigate("utilities")
    }

    override fun saveParkingLocation() {
        if (!gpsState.hasFix) {
            showToast("Wait for GPS fix to save parking spot")
            return
        }
        prefs.parkedLat = gpsState.latitude
        prefs.parkedLon = gpsState.longitude
        prefs.parkedTimeMs = System.currentTimeMillis()
        soundFx.play("park_saved", 0.85f)
        showToast("Parked spot saved!")
        navigate("utilities")
    }

    override fun navigateToParkedCar() {
        if (!prefs.hasParkedPin()) {
            showToast("No parked pin saved")
            return
        }
        val uri = Uri.parse("google.navigation:q=${prefs.parkedLat},${prefs.parkedLon}&mode=w")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            launchGoogleMaps("${prefs.parkedLat},${prefs.parkedLon}")
        }
    }

    override fun onRefreshWeather() {
        lastWeatherAttemptMs = System.currentTimeMillis()
        weatherFetcher.fetch(
            lat = if (gpsState.hasFix) gpsState.latitude else prefs.homeCityLat,
            lon = if (gpsState.hasFix) gpsState.longitude else prefs.homeCityLon,
            locationName = if (gpsState.hasFix) "Current GPS Location" else prefs.homeCityName
        ) { snap ->
            handler.post {
                weatherState = snap
                if (activeScreen == "home" || activeScreen == "weather" || activeScreen == "clock") {
                    renderScreen(animate = false)
                }
            }
        }
    }

    override fun onBrightnessChanged(fraction: Float) {
        prefs.windowBrightness = fraction
        applyWindowBrightness(fraction)
    }

    override fun onNightDimChanged(alpha: Float) {
        prefs.nightDimAlpha = alpha
        applyNightDim(alpha)
    }

    override fun onThemeChanged() {
        palette = ThemeEngine.resolve(prefs, if (gpsState.hasFix) gpsState.latitude else null, if (gpsState.hasFix) gpsState.longitude else null)
        if (prefs.selectedWallpaperId == "liquid_glass_dark" || prefs.selectedWallpaperId == "liquid_glass_light") {
            prefs.selectedWallpaperId = if (palette.isDark) "liquid_glass_dark" else "liquid_glass_light"
        }
        refreshBackground()
        updateChrome()
        renderScreen(animate = false)
    }

    override fun onOrientationChanged() {
        applyOrientationPreference()
        displayProfile = DisplayAdapter.measure(this)
        attachDockAndMain()
        updateChrome()
        renderScreen(animate = false)
    }

    override fun onUiScaleChanged() {
        DisplayAdapter.userScaleOverride = prefs.uiScaleOverride
        displayProfile = DisplayAdapter.measure(this)
        attachDockAndMain()
        updateChrome()
        renderScreen(animate = false)
    }

    override fun onBackgroundChanged() = refreshBackground()

    override fun onPickCustomWallpaper() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(intent, 202)
        } catch (_: Throwable) {
            showToast("No file picker found on this head unit")
        }
    }

    override fun onDockSideChanged() {
        attachDockAndMain()
        updateChrome()
        renderScreen(animate = false)
    }

    override fun onClearPhotoCache() {
        photoLoader.clearDiskCache()
        showToast("Cached Ertiga photos cleared")
        renderScreen(animate = false)
    }

    override fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun getInstalledApps(): List<AppEntry> {
        cachedInstalledApps?.let { return it }
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val entries = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                AppEntry(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = runCatching { it.loadIcon(pm) }.getOrNull()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
        cachedInstalledApps = entries
        return entries
    }

    override fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            showToast("No browser installed")
        }
    }

    override fun openDialer() {
        runCatching { startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { showToast("No dialer app available") }
    }

    override fun openContacts() {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { showToast("No contacts app available") }
    }

    override fun openCallLog() {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, CallLog.Calls.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { showToast("No call log app available") }
    }

    override fun openNotificationListenerSettings() = openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    override fun openWriteSettings() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
        } catch (_: Throwable) {
            openSystemSettings(Settings.ACTION_SETTINGS)
        }
    }

    override fun openHomeLauncherPicker() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            showToast("Open Android Settings → Apps → Default Apps → Home App")
        }
    }

    override fun getBatteryInfo(): String = batterySummary

    override fun getSystemMemoryInfo(): String {
        return try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val availMb = mi.availMem / (1024 * 1024)
            val totalMb = mi.totalMem / (1024 * 1024)
            "$availMb MB free / $totalMb MB total"
        } catch (_: Throwable) {
            "Unavailable"
        }
    }

    override fun getPhotoCacheInfo(): String {
        val bytes = photoLoader.cacheSizeBytes()
        return String.format(Locale.US, "%.1f MB cached offline", bytes / (1024f * 1024f))
    }

    override fun getLocalTracks(): List<LocalTrack> = musicCtrl.getTracks()
    override fun getPhotoLoader(): PhotoLoader = photoLoader
    override fun getAudioHelper(): AudioManagerHelper = audioHelper
    override fun getSoundFx(): com.ertigaos.headunit.services.SoundFx = soundFx

    override fun pickHomeCity() {
        val cities = com.ertigaos.headunit.data.IndiaCities.list(this)
        val names = cities.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select Home City (Offline DB)")
            .setItems(names) { _, which ->
                val c = cities[which]
                prefs.homeCityName = c.name
                prefs.homeCityLat = c.lat
                prefs.homeCityLon = c.lon
                showToast("Home city set to ${c.name}")
                onRefreshWeather()
                navigate("weather")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun connectObd(address: String, name: String) {
        prefs.obdAddress = address
        prefs.obdName = name
        obdManager.connect(address, name)
    }

    override fun disconnectObd() = obdManager.disconnect()

    override fun showQuickHud() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = UiKit.sdp(this@MainActivity, 18f)
            setPadding(pad, pad, pad, pad)
        }
        box.addView(UiKit.text(this, "Brightness (${(prefs.windowBrightness * 100).toInt()}%)", 13f, palette.textPrimary, bold = true))
        box.addView(android.widget.SeekBar(this).apply {
            max = 85
            progress = ((prefs.windowBrightness - 0.15f) * 100f).toInt().coerceIn(0, 85)
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) onBrightnessChanged(0.15f + v / 100f)
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {}
            })
        })
        box.addView(UiKit.text(this, "Media Volume (${audioHelper.mediaVolume()} / ${audioHelper.mediaMax()})", 13f, palette.textPrimary, bold = true).apply {
            setPadding(0, UiKit.sdp(this@MainActivity, 14f), 0, 0)
        })
        box.addView(android.widget.SeekBar(this).apply {
            max = audioHelper.mediaMax()
            progress = audioHelper.mediaVolume()
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar?, v: Int, fromUser: Boolean) {
                    if (fromUser) audioHelper.setMediaVolume(v)
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {}
            })
        })
        AlertDialog.Builder(this)
            .setTitle("Quick Controls")
            .setView(box)
            .setPositiveButton("Done", null)
            .setNeutralButton("Full Settings") { _, _ -> navigate("settings") }
            .show()
    }

    override fun readCrashLog(): String {
        val f = File(filesDir, "last_crash.txt")
        return if (f.exists() && f.length() > 0L) f.readText().take(2500) else "No crashes recorded — ERtiga OS is running cleanly."
    }

    override fun clearCrashLog() {
        runCatching { File(filesDir, "last_crash.txt").delete() }
        showToast("Crash log cleared")
    }

    private fun updateIncomingCallBanner(info: com.ertigaos.headunit.services.IncomingCallInfo) {
        if (!info.active) {
            callDismissed = false
            callBannerView.visibility = View.GONE
            return
        }
        if (callDismissed) return
        callBannerView.removeAllViews()
        callBannerView.background = UiKit.card(this, palette, 24f, alt = true)
        callBannerView.addView(UiKit.squircleIcon(this, R.drawable.ic_phone, 0xFF32D74B.toInt(), 0xFF1F9D38.toInt(), 36, 0.24f).apply {
            layoutParams = LinearLayout.LayoutParams(UiKit.sdp(this@MainActivity, 36f), UiKit.sdp(this@MainActivity, 36f)).apply {
                marginEnd = UiKit.sdp(this@MainActivity, 12f)
            }
        })
        val tc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tc.addView(UiKit.text(this, info.caller, 14f, palette.textPrimary, bold = true, singleLine = true))
        tc.addView(UiKit.text(this, "Incoming Call", 11f, palette.positive, bold = true))
        callBannerView.addView(tc, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = UiKit.sdp(this@MainActivity, 14f)
        })
        callBannerView.addView(UiKit.pillButton(this, "Open", null, palette.accent, Color.WHITE, true, 32) {
            openDialer()
        }.apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, UiKit.sdp(this@MainActivity, 32f)).apply { marginEnd = UiKit.sdp(this@MainActivity, 6f) } })
        callBannerView.addView(UiKit.pillButton(this, "Hide", null, palette.chipBg, palette.textPrimary, palette.isDark, 32) {
            callDismissed = true
            callBannerView.visibility = View.GONE
        })
        callBannerView.visibility = View.VISIBLE
    }
}
