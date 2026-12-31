package com.ertigaos.headunit.data

import android.content.Context
import android.content.SharedPreferences

/** Local persistent settings tailored for universal Android car head units (zero DB bloat). */
class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ertiga_os_prefs", Context.MODE_PRIVATE)

    var themeId: String
        get() = prefs.getString("theme_id", "carplay_dark") ?: "carplay_dark"
        set(v) = prefs.edit().putString("theme_id", v).apply()

    var autoDayNight: Boolean
        get() = prefs.getBoolean("auto_day_night", false)
        set(v) = prefs.edit().putBoolean("auto_day_night", v).apply()

    var syncAccentToPaint: Boolean
        get() = prefs.getBoolean("sync_paint_accent", false)
        set(v) = prefs.edit().putBoolean("sync_paint_accent", v).apply()

    var dockOnRight: Boolean
        get() = prefs.getBoolean("dock_on_right", false)
        set(v) = prefs.edit().putBoolean("dock_on_right", v).apply()

    var dashboardLayout: String
        get() = prefs.getString("dashboard_layout", "classic") ?: "classic"
        set(v) = prefs.edit().putString("dashboard_layout", v).apply()

    var orientationMode: String
        get() = prefs.getString("orientation_mode", "auto") ?: "auto" // auto, landscape, rev_landscape, portrait
        set(v) = prefs.edit().putString("orientation_mode", v).apply()

    var uiScaleOverride: Float
        get() = prefs.getFloat("ui_scale_override", 1.0f).coerceIn(0.8f, 1.35f)
        set(v) = prefs.edit().putFloat("ui_scale_override", v.coerceIn(0.8f, 1.35f)).apply()

    var clockStyle: String
        get() = prefs.getString("clock_style", "minimal") ?: "minimal"
        set(v) = prefs.edit().putString("clock_style", v).apply()

    var use24Hour: Boolean
        get() = prefs.getBoolean("use_24h", false)
        set(v) = prefs.edit().putBoolean("use_24h", v).apply()

    var iconSizeMode: String
        get() = prefs.getString("icon_size", "standard") ?: "standard"
        set(v) = prefs.edit().putString("icon_size", v).apply()

    var windowBrightness: Float
        get() = prefs.getFloat("win_brightness", 0.85f).coerceIn(0.15f, 1.0f)
        set(v) = prefs.edit().putFloat("win_brightness", v.coerceIn(0.15f, 1.0f)).apply()

    var nightDimAlpha: Float
        get() = prefs.getFloat("night_dim_alpha", 0f).coerceIn(0f, 0.55f)
        set(v) = prefs.edit().putFloat("night_dim_alpha", v.coerceIn(0f, 0.55f)).apply()

    var autoStartOnBoot: Boolean
        get() = prefs.getBoolean("auto_start_boot", false)
        set(v) = prefs.edit().putBoolean("auto_start_boot", v).apply()

    var usePhotoAsBackground: Boolean
        get() = prefs.getBoolean("use_photo_bg", true)
        set(v) = prefs.edit().putBoolean("use_photo_bg", v).apply()

    var customWallpaperPath: String?
        get() = prefs.getString("custom_wallpaper", null)
        set(v) = prefs.edit().putString("custom_wallpaper", v).apply()

    var overspeedAlertKmh: Int
        get() = prefs.getInt("overspeed_kmh", 0) // 0 = off, 80, 100, 120
        set(v) = prefs.edit().putInt("overspeed_kmh", v).apply()

    var eqPreset: String
        get() = prefs.getString("eq_preset", "Flat") ?: "Flat"
        set(v) = prefs.edit().putString("eq_preset", v).apply()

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

    var speedUnitMph: Boolean
        get() = prefs.getBoolean("speed_mph", false)
        set(v) = prefs.edit().putBoolean("speed_mph", v).apply()

    var autoFetchPhotosWifi: Boolean
        get() = prefs.getBoolean("auto_fetch_photos", true)
        set(v) = prefs.edit().putBoolean("auto_fetch_photos", v).apply()

    // Parking locator
    var parkedLat: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("parked_lat", java.lang.Double.doubleToRawLongBits(Double.NaN)))
        set(v) = prefs.edit().putLong("parked_lat", java.lang.Double.doubleToRawLongBits(v)).apply()

    var parkedLon: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("parked_lon", java.lang.Double.doubleToRawLongBits(Double.NaN)))
        set(v) = prefs.edit().putLong("parked_lon", java.lang.Double.doubleToRawLongBits(v)).apply()

    var parkedTimeMs: Long
        get() = prefs.getLong("parked_ts", 0L)
        set(v) = prefs.edit().putLong("parked_ts", v).apply()

    fun hasParkedPin(): Boolean = !parkedLat.isNaN() && !parkedLon.isNaN() && parkedTimeMs > 0L

    // Trip log (JSON array string)
    var tripHistoryJson: String
        get() = prefs.getString("trip_history", "[]") ?: "[]"
        set(v) = prefs.edit().putString("trip_history", v).apply()

    // Ertiga Maintenance / Service tracker
    var lastOdometerKm: Int
        get() = prefs.getInt("odo_km", 0)
        set(v) = prefs.edit().putInt("odo_km", v).apply()

    var nextOilServiceKm: Int
        get() = prefs.getInt("next_oil_km", 10000)
        set(v) = prefs.edit().putInt("next_oil_km", v).apply()

    var insuranceExpiry: String
        get() = prefs.getString("ins_expiry", "Not set") ?: "Not set"
        set(v) = prefs.edit().putString("ins_expiry", v).apply()

    var pucExpiry: String
        get() = prefs.getString("puc_expiry", "Not set") ?: "Not set"
        set(v) = prefs.edit().putString("puc_expiry", v).apply()

    var cngHydroExpiry: String
        get() = prefs.getString("cng_expiry", "Not applicable") ?: "Not applicable"
        set(v) = prefs.edit().putString("cng_expiry", v).apply()

    // Saved ELM327 OBD-II device
    var obdAddress: String
        get() = prefs.getString("obd_addr", "") ?: ""
        set(v) = prefs.edit().putString("obd_addr", v).apply()

    var obdName: String
        get() = prefs.getString("obd_name", "") ?: ""
        set(v) = prefs.edit().putString("obd_name", v).apply()

    // Customizable CarPlay dock pinned app keys (3 slots)
    var dockSlot1: String
        get() = prefs.getString("dock_s1", "nav") ?: "nav"
        set(v) = prefs.edit().putString("dock_s1", v).apply()

    var dockSlot2: String
        get() = prefs.getString("dock_s2", "music") ?: "music"
        set(v) = prefs.edit().putString("dock_s2", v).apply()

    var dockSlot3: String
        get() = prefs.getString("dock_s3", "phone") ?: "phone"
        set(v) = prefs.edit().putString("dock_s3", v).apply()

    // Bundled HD CarPlay / Ertiga wallpapers & automotive sound pack (v2.1.0)
    var selectedWallpaperId: String
        get() = prefs.getString("bundled_wp_id", "liquid_glass_dark") ?: "liquid_glass_dark"
        set(v) = prefs.edit().putString("bundled_wp_id", v).apply()

    var soundEffectsEnabled: Boolean
        get() = prefs.getBoolean("sfx_enabled", true)
        set(v) = prefs.edit().putBoolean("sfx_enabled", v).apply()

    var homeCityName: String
        get() = prefs.getString("home_city_name", "New Delhi") ?: "New Delhi"
        set(v) = prefs.edit().putString("home_city_name", v).apply()

    var homeCityLat: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("home_city_lat", java.lang.Double.doubleToRawLongBits(28.6139)))
        set(v) = prefs.edit().putLong("home_city_lat", java.lang.Double.doubleToRawLongBits(v)).apply()

    var homeCityLon: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong("home_city_lon", java.lang.Double.doubleToRawLongBits(77.2090)))
        set(v) = prefs.edit().putLong("home_city_lon", java.lang.Double.doubleToRawLongBits(v)).apply()

    // v3.1.0 Liquid Glass Pro: Live street tiles & Ertiga S-CNG / Petrol calculator
    var liveMapTilesEnabled: Boolean
        get() = prefs.getBoolean("live_map_tiles", true)
        set(v) = prefs.edit().putBoolean("live_map_tiles", v).apply()

    var petrolPriceRs: Float
        get() = prefs.getFloat("petrol_rs", 104.0f)
        set(v) = prefs.edit().putFloat("petrol_rs", v).apply()

    var petrolKmpl: Float
        get() = prefs.getFloat("petrol_kmpl", 16.5f)
        set(v) = prefs.edit().putFloat("petrol_kmpl", v).apply()

    var cngPriceRs: Float
        get() = prefs.getFloat("cng_rs", 75.0f)
        set(v) = prefs.edit().putFloat("cng_rs", v).apply()

    var cngKmkg: Float
        get() = prefs.getFloat("cng_kmkg", 26.0f)
        set(v) = prefs.edit().putFloat("cng_kmkg", v).apply()
}
