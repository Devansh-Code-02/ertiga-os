package com.ertigaos.headunit.data

import android.content.Context
import android.content.SharedPreferences

/** Local persistent settings tailored for TS7 head units (fast SharedPreferences, zero DB bloat). */
class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ertiga_os_prefs", Context.MODE_PRIVATE)

    var themeId: String
        get() = prefs.getString("theme_id", "carplay_dark") ?: "carplay_dark"
        set(v) = prefs.edit().putString("theme_id", v).apply()

    var syncAccentToPaint: Boolean
        get() = prefs.getBoolean("sync_paint_accent", false)
        set(v) = prefs.edit().putBoolean("sync_paint_accent", v).apply()

    var dockOnRight: Boolean
        get() = prefs.getBoolean("dock_on_right", false)
        set(v) = prefs.edit().putBoolean("dock_on_right", v).apply()

    var dashboardLayout: String
        get() = prefs.getString("dashboard_layout", "classic") ?: "classic"
        set(v) = prefs.edit().putString("dashboard_layout", v).apply()

    var clockStyle: String
        get() = prefs.getString("clock_style", "minimal") ?: "minimal"
        set(v) = prefs.edit().putString("clock_style", v).apply()

    var use24Hour: Boolean
        get() = prefs.getBoolean("use_24h", false)
        set(v) = prefs.edit().putBoolean("use_24h", v).apply()

    var iconSizeMode: String
        get() = prefs.getString("icon_size", "standard") ?: "standard" // compact, standard, large
        set(v) = prefs.edit().putString("icon_size", v).apply()

    var windowBrightness: Float
        get() = prefs.getFloat("win_brightness", 0.85f).coerceIn(0.15f, 1.0f)
        set(v) = prefs.edit().putFloat("win_brightness", v.coerceIn(0.15f, 1.0f)).apply()

    var autoStartOnBoot: Boolean
        get() = prefs.getBoolean("auto_start_boot", false)
        set(v) = prefs.edit().putBoolean("auto_start_boot", v).apply()

    var usePhotoAsBackground: Boolean
        get() = prefs.getBoolean("use_photo_bg", true)
        set(v) = prefs.edit().putBoolean("use_photo_bg", v).apply()

    var customWallpaperPath: String?
        get() = prefs.getString("custom_wallpaper", null)
        set(v) = prefs.edit().putString("custom_wallpaper", v).apply()

    // Vehicle personalization
    var selectedGenId: String
        get() = prefs.getString("veh_gen", "gen2_fl") ?: "gen2_fl"
        set(v) = prefs.edit().putString("veh_gen", v).apply()

    var selectedYear: String
        get() = prefs.getString("veh_year", "2024") ?: "2024"
        set(v) = prefs.edit().putString("veh_year", v).apply()

    var selectedVariant: String
        get() = prefs.getString("veh_variant", "ZXi+ AT") ?: "ZXi+ AT"
        set(v) = prefs.edit().putString("veh_variant", v).apply()

    var selectedColourId: String
        get() = prefs.getString("veh_colour", "pearl_arctic_white") ?: "pearl_arctic_white"
        set(v) = prefs.edit().putString("veh_colour", v).apply()

    var selectedPhotoId: String
        get() = prefs.getString("veh_photo_id", "g2fl_2022_maruti_lxi") ?: "g2fl_2022_maruti_lxi"
        set(v) = prefs.edit().putString("veh_photo_id", v).apply()

    var showStartupSplash: Boolean
        get() = prefs.getBoolean("show_splash", true)
        set(v) = prefs.edit().putBoolean("show_splash", v).apply()

    // Cached weather JSON for offline availability
    var cachedWeatherJson: String?
        get() = prefs.getString("weather_json", null)
        set(v) = prefs.edit().putString("weather_json", v).apply()

    var cachedWeatherTime: Long
        get() = prefs.getLong("weather_time", 0L)
        set(v) = prefs.edit().putLong("weather_time", v).apply()

    var preferredNavPkg: String
        get() = prefs.getString("nav_pkg", "com.google.android.apps.maps") ?: "com.google.android.apps.maps"
        set(v) = prefs.edit().putString("nav_pkg", v).apply()

    var preferredMusicPkg: String
        get() = prefs.getString("music_pkg", "") ?: ""
        set(v) = prefs.edit().putString("music_pkg", v).apply()

    var speedUnitMph: Boolean
        get() = prefs.getBoolean("speed_mph", false)
        set(v) = prefs.edit().putBoolean("speed_mph", v).apply()

    var autoFetchPhotosWifi: Boolean
        get() = prefs.getBoolean("auto_fetch_photos", true)
        set(v) = prefs.edit().putBoolean("auto_fetch_photos", v).apply()
}
