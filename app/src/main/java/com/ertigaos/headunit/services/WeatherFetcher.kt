package com.ertigaos.headunit.services

import com.ertigaos.headunit.data.PrefsManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

data class DailyForecast(
    val dayLabel: String,
    val condition: String,
    val highC: Int,
    val lowC: Int
)

data class WeatherSnapshot(
    val available: Boolean = false,
    val isCached: Boolean = false,
    val locationLabel: String = "India",
    val tempC: Int = 0,
    val feelsLikeC: Int = 0,
    val humidityPct: Int = 0,
    val windKmh: Int = 0,
    val condition: String = "Offline",
    val updatedText: String = "",
    val forecast: List<DailyForecast> = emptyList()
)

/**
 * Fetches REAL weather from Open-Meteo (free, no API key required) using live GPS coordinates
 * or New Delhi fallback label clearly marked when GPS hasn't acquired a fix yet.
 * Caches last successful JSON locally for offline driving.
 */
class WeatherFetcher(private val prefs: PrefsManager) {
    private val executor = Executors.newSingleThreadExecutor()

    fun loadCached(): WeatherSnapshot {
        val raw = prefs.cachedWeatherJson ?: return WeatherSnapshot()
        return parse(raw, isCached = true) ?: WeatherSnapshot()
    }

    fun fetch(
        lat: Double?,
        lon: Double?,
        locationName: String,
        onResult: (WeatherSnapshot) -> Unit
    ) {
        val useLat = lat ?: 28.6139
        val useLon = lon ?: 77.2090
        val label = if (lat != null && lon != null) locationName else "New Delhi (Default)"

        executor.execute {
            var conn: HttpURLConnection? = null
            try {
                val urlStr = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${String.format(Locale.US, "%.4f", useLat)}" +
                    "&longitude=${String.format(Locale.US, "%.4f", useLon)}" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                    "&timezone=auto&forecast_days=4"
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "ErtigaOS-HeadUnit/1.0")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val obj = JSONObject(body)
                    obj.put("_ertiga_loc", label)
                    obj.put("_ertiga_ts", System.currentTimeMillis())
                    val enriched = obj.toString()
                    prefs.cachedWeatherJson = enriched
                    prefs.cachedWeatherTime = System.currentTimeMillis()
                    val parsed = parse(enriched, isCached = false)
                    if (parsed != null) {
                        onResult(parsed)
                        return@execute
                    }
                }
            } catch (_: Throwable) {
            } finally {
                conn?.disconnect()
            }
            onResult(loadCached())
        }
    }

    private fun parse(raw: String, isCached: Boolean): WeatherSnapshot? {
        return try {
            val obj = JSONObject(raw)
            val cur = obj.getJSONObject("current")
            val loc = obj.optString("_ertiga_loc", "GPS Location")
            val ts = obj.optLong("_ertiga_ts", prefs.cachedWeatherTime)
            val updated = if (ts > 0L) {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
            } else ""
            val days = mutableListOf<DailyForecast>()
            val daily = obj.optJSONObject("daily")
            if (daily != null) {
                val dates = daily.optJSONArray("time")
                val codes = daily.optJSONArray("weather_code")
                val highs = daily.optJSONArray("temperature_2m_max")
                val lows = daily.optJSONArray("temperature_2m_min")
                val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
                if (dates != null && codes != null && highs != null && lows != null) {
                    for (i in 0 until minOf(dates.length(), 4)) {
                        val dayStr = if (i == 0) "Today" else {
                            runCatching { outFmt.format(inFmt.parse(dates.getString(i))!!) }
                                .getOrDefault(dates.getString(i))
                        }
                        days.add(
                            DailyForecast(
                                dayLabel = dayStr,
                                condition = wmoLabel(codes.getInt(i)),
                                highC = Math.round(highs.getDouble(i)).toInt(),
                                lowC = Math.round(lows.getDouble(i)).toInt()
                            )
                        )
                    }
                }
            }
            WeatherSnapshot(
                available = true,
                isCached = isCached,
                locationLabel = loc,
                tempC = Math.round(cur.getDouble("temperature_2m")).toInt(),
                feelsLikeC = Math.round(cur.getDouble("apparent_temperature")).toInt(),
                humidityPct = cur.getInt("relative_humidity_2m"),
                windKmh = Math.round(cur.getDouble("wind_speed_10m")).toInt(),
                condition = wmoLabel(cur.getInt("weather_code")),
                updatedText = updated,
                forecast = days
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun wmoLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog / Mist"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }

    fun shutdown() {
        executor.shutdownNow()
    }
}
