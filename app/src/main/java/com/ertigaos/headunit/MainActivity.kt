package com.ertigaos.headunit

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import com.ertigaos.headunit.data.ErtigaCatalog
import com.ertigaos.headunit.data.ErtigaPhotoCatalog
import com.ertigaos.headunit.data.PrefsManager
import com.ertigaos.headunit.services.BluetoothMonitor
import com.ertigaos.headunit.services.BluetoothSnapshot
import com.ertigaos.headunit.services.ErtigaMusicController
import com.ertigaos.headunit.services.GpsSnapshot
import com.ertigaos.headunit.services.LocalTrack
import com.ertigaos.headunit.services.LocationTracker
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
import com.ertigaos.headunit.ui.UiKit
import com.ertigaos.headunit.ui.screens.AppEntry
import com.ertigaos.headunit.ui.screens.DashboardScreens
import com.ertigaos.headunit.ui.screens.GalleryAndSettingsScreens
import com.ertigaos.headunit.ui.screens.MediaAndDriveScreens
import com.ertigaos.headunit.ui.screens.ScreenHost
import com.ertigaos.headunit.ui.screens.UiState
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), ScreenHost {

    private lateinit var prefs: PrefsManager
    private lateinit var palette: CarPlayPalette
    private lateinit var locationTracker: LocationTracker
    private lateinit var btMonitor: BluetoothMonitor
    private lateinit var wifiMonitor: WifiMonitor
    private lateinit var musicCtrl: ErtigaMusicController
    private lateinit var weatherFetcher: WeatherFetcher
    private lateinit var photoLoader: PhotoLoader

    private lateinit var rootFrame: FrameLayout
    private lateinit var bgImageView: ImageView
    private lateinit var bgScrimView: View
    private lateinit var shellRow: LinearLayout
    private lateinit var dockView: CarPlayDockView
    private lateinit var mainCol: LinearLayout
    private lateinit var contentFrame: FrameLayout
    private lateinit var bottomBar: BottomBarView

    private val handler = Handler(Looper.getMainLooper())
    private var activeScreen = "home"
    private var gpsState = GpsSnapshot()
    private var btState = BluetoothSnapshot()
    private var wifiState = WifiSnapshot()
    private var mediaState = PlaybackSnapshot()
    private var weatherState = WeatherSnapshot()
    private var lastWeatherAttemptMs = 0L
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
            if (temp > -50 && temp < 1200) parts.add("${temp / 10}°C")
            batterySummary = if (parts.isNotEmpty()) parts.joinToString(" · ") else "Not reported by MCU"
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            musicCtrl.tickProgress()
            updateChrome()
            // Re-render live clock/home/nav/vehicle every second only when active, avoiding layout churn on settings
            if (activeScreen == "clock") {
                renderScreen(animate = false)
            }
            // Auto-refresh weather when online every 30 min
            if (wifiState.hasInternet && (System.currentTimeMillis() - lastWeatherAttemptMs) > 1_800_000L) {
                onRefreshWeather()
            }
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        prefs = PrefsManager(this)
        palette = ThemeEngine.resolve(prefs)
        photoLoader = PhotoLoader(this)
        weatherFetcher = WeatherFetcher(prefs)
        weatherState = weatherFetcher.loadCached()

        locationTracker = LocationTracker(this) { snap ->
            handler.post {
                val hadFix = gpsState.hasFix
                gpsState = snap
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
                if (activeScreen == "bluetooth" || activeScreen == "phone" || activeScreen == "home") {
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

        buildShell()
        applyWindowBrightness(prefs.windowBrightness)
        applyImmersiveMode()
        refreshBackground()
        updateChrome()
        renderScreen(animate = false)

        if (prefs.showStartupSplash) {
            showStartupSplashOverlay()
        }

        // Gentle first-run permission check only if missing location
        if (!locationTracker.hasLocationPermission() && prefs.cachedWeatherJson.isNullOrEmpty()) {
            handler.postDelayed({ showPermissionRationaleIfNeeded() }, 900L)
        }
    }

    private fun buildShell() {
        rootFrame = FrameLayout(this)

        bgImageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        bgScrimView = View(this)
        rootFrame.addView(bgImageView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        rootFrame.addView(bgScrimView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        shellRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val pad = UiKit.dp(this@MainActivity, 12)
            setPadding(pad, pad, pad, pad)
        }

        dockView = CarPlayDockView(
            context = this,
            onNavigate = { target -> navigate(target) },
            onGridOrHome = {
                navigate(if (activeScreen == "home") "apps" else "home")
            },
            onClockClick = { navigate("clock") }
        )

        mainCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentFrame = FrameLayout(this)
        bottomBar = BottomBarView(
            context = this,
            onNavigate = { target -> navigate(target) },
            onToggleTheme = {
                prefs.themeId = if (palette.isDark) "carplay_light" else "carplay_dark"
                onThemeChanged()
            }
        )

        mainCol.addView(contentFrame, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            bottomMargin = UiKit.dp(this@MainActivity, 10)
        })
        mainCol.addView(bottomBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this, 44)))

        attachDockAndMain()
        rootFrame.addView(shellRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        setContentView(rootFrame)
    }

    private fun attachDockAndMain() {
        shellRow.removeAllViews()
        val dockW = UiKit.dp(this, 82)
        val gap = UiKit.dp(this, 12)
        if (prefs.dockOnRight) {
            shellRow.addView(mainCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply { marginEnd = gap })
            shellRow.addView(dockView, LinearLayout.LayoutParams(dockW, LinearLayout.LayoutParams.MATCH_PARENT))
        } else {
            shellRow.addView(dockView, LinearLayout.LayoutParams(dockW, LinearLayout.LayoutParams.MATCH_PARENT).apply { marginEnd = gap })
            shellRow.addView(mainCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        }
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
            setPadding(0, UiKit.dp(this@MainActivity, 14), 0, UiKit.dp(this@MainActivity, 4))
        })
        splash.addView(UiKit.text(this, "Maruti Suzuki Ertiga · ${gen.label}", 13.5f, palette.textSecondary))
        rootFrame.addView(splash, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        handler.postDelayed({
            splash.animate().alpha(0f).setDuration(240L).withEndAction {
                rootFrame.removeView(splash)
            }.start()
        }, 650L)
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
        photoLoader.load(photo, 1280, allowNetwork = prefs.autoFetchPhotosWifi) { bmp, _ ->
            bgImageView.setImageBitmap(bmp)
            bgScrimView.setBackgroundColor(if (bmp != null) palette.photoScrim else Color.TRANSPARENT)
        }
    }

    private fun updateChrome() {
        val now = Date()
        val clockFmt = SimpleDateFormat(if (prefs.use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        dockView.applyState(
            p = palette,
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
            "weather" -> GalleryAndSettingsScreens.buildWeather(this, state, this)
            "gallery" -> GalleryAndSettingsScreens.buildGallery(this, state, this)
            "quick" -> GalleryAndSettingsScreens.buildQuickSettings(this, state, this)
            "settings" -> GalleryAndSettingsScreens.buildSettings(this, state, this)
            else -> DashboardScreens.buildHome(this, state, this)
        }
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
        ErtigaMediaListenerCompat.poll()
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
        musicCtrl.release()
        weatherFetcher.shutdown()
        photoLoader.shutdown()
    }

    override fun onBackPressed() {
        if (activeScreen != "home") {
            navigate("home")
        }
        // When used as HOME launcher, don't exit on back press.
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
        // Optional system brightness sync if user granted WRITE_SETTINGS
        if (Settings.System.canWrite(this)) {
            runCatching {
                Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, (fraction * 255).toInt().coerceIn(25, 255))
            }
        }
    }

    private fun showPermissionRationaleIfNeeded() {
        AlertDialog.Builder(this)
            .setTitle("Permissions for ERtiga OS")
            .setMessage("ERtiga OS requests Location (for real GPS speed, coordinates, weather & Wi-Fi SSID on Android 10) and Storage (for your local MP3 library). You can skip any permission and enable it later in Settings.")
            .setPositiveButton("Allow") { _, _ -> requestPermissionsNow() }
            .setNegativeButton("Later", null)
            .show()
    }

    override fun requestPermissionsNow() {
        val wanted = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ).filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isNotEmpty()) {
            requestPermissions(wanted.toTypedArray(), 101)
        } else {
            showToast("Core permissions already granted")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        locationTracker.start()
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
        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(mapsIntent)
        } catch (_: Throwable) {
            // Fallback to any installed navigation app supporting geo:
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                showToast("No navigation app installed. Install Google Maps or Waze.")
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
            } catch (_: Throwable) {
            }
        }
        if (fallbackAction != null) {
            openSystemSettings(fallbackAction)
        } else {
            showToast("$label is not installed on this head unit")
        }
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
        if (!musicCtrl.hasStoragePermission()) {
            requestPermissionsNow()
        } else {
            musicCtrl.scanLocalLibrary()
            showToast("Scanning local audio files...")
        }
    }

    override fun onResetTrip() {
        locationTracker.resetTrip()
        showToast("Trip odometer reset")
    }

    override fun onRefreshWeather() {
        lastWeatherAttemptMs = System.currentTimeMillis()
        weatherFetcher.fetch(
            lat = if (gpsState.hasFix) gpsState.latitude else null,
            lon = if (gpsState.hasFix) gpsState.longitude else null,
            locationName = "Current GPS Location"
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

    override fun onThemeChanged() {
        palette = ThemeEngine.resolve(prefs)
        refreshBackground()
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

    override fun openNotificationListenerSettings() {
        openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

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

    override fun getPhotoCacheInfo(): String {
        val bytes = photoLoader.cacheSizeBytes()
        return String.format(Locale.US, "%.1f MB cached offline", bytes / (1024f * 1024f))
    }

    override fun getLocalTracks(): List<LocalTrack> = musicCtrl.getTracks()
    override fun getPhotoLoader(): PhotoLoader = photoLoader

    private object ErtigaMediaListenerCompat {
        fun poll() {
            com.ertigaos.headunit.services.ErtigaMediaListener.instance?.pollActiveSession()
        }
    }
}
