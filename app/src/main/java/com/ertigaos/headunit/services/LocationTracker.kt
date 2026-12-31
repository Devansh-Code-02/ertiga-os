package com.ertigaos.headunit.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock

data class GpsSnapshot(
    val hasPermission: Boolean = false,
    val gpsEnabled: Boolean = false,
    val hasFix: Boolean = false,
    val provider: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = -1f,
    val speedKmh: Float? = null, // null when no reliable speed fix
    val bearingDeg: Float? = null,
    val altitudeMeters: Double? = null,
    val fixTimestampMs: Long = 0L,
    val tripDistanceKm: Float = 0f,
    val tripDurationSec: Long = 0L,
    val tripMaxSpeedKmh: Float = 0f,
    val tripAvgSpeedKmh: Float = 0f
) {
    val statusText: String
        get() = when {
            !hasPermission -> "Permission needed"
            !gpsEnabled -> "GPS disabled"
            !hasFix -> "Searching satellites..."
            accuracyMeters > 0 && accuracyMeters <= 12f -> "Strong fix (±${accuracyMeters.toInt()}m)"
            accuracyMeters > 0 && accuracyMeters <= 35f -> "Good fix (±${accuracyMeters.toInt()}m)"
            else -> "Weak fix (±${accuracyMeters.toInt()}m)"
        }
}

/**
 * Real Android LocationManager GPS tracker.
 * Never fabricates coordinates or speed. Speed is reported only when Android confirms hasSpeed()
 * with acceptable horizontal accuracy.
 */
class LocationTracker(private val context: Context, private val onUpdate: (GpsSnapshot) -> Unit) {
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var listening = false
    private var lastLocation: Location? = null
    private var tripStartElapsedMs: Long = 0L
    private var tripDistanceMeters: Float = 0f
    private var tripMaxSpeedKmh: Float = 0f
    private var lastSnapshot = GpsSnapshot()

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }
        @Deprecated("Deprecated in API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
            emitState()
        }
        override fun onProviderEnabled(provider: String) {
            emitState()
        }
        override fun onProviderDisabled(provider: String) {
            emitState()
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isGpsEnabled(): Boolean = try {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
    } catch (_: Throwable) {
        false
    }

    fun snapshot(): GpsSnapshot = lastSnapshot

    fun start() {
        if (listening) {
            emitState()
            return
        }
        if (!hasLocationPermission()) {
            lastSnapshot = GpsSnapshot(hasPermission = false, gpsEnabled = isGpsEnabled())
            onUpdate(lastSnapshot)
            return
        }
        try {
            if (tripStartElapsedMs == 0L) tripStartElapsedMs = SystemClock.elapsedRealtime()
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener)
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f, listener)
            }
            listening = true
            // Use genuine last known location ONLY if recent enough (< 10 mins)
            val best = listOfNotNull(
                runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
                runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            ).maxByOrNull { it.time }
            if (best != null && (System.currentTimeMillis() - best.time) < 600_000L) {
                handleLocation(best, countTrip = false)
            } else {
                emitState()
            }
        } catch (_: SecurityException) {
            lastSnapshot = GpsSnapshot(hasPermission = false, gpsEnabled = isGpsEnabled())
            onUpdate(lastSnapshot)
        } catch (_: Throwable) {
            emitState()
        }
    }

    fun stop() {
        if (!listening) return
        try {
            lm.removeUpdates(listener)
        } catch (_: Throwable) {
        }
        listening = false
    }

    fun resetTrip() {
        tripDistanceMeters = 0f
        tripMaxSpeedKmh = 0f
        tripStartElapsedMs = SystemClock.elapsedRealtime()
        lastLocation = null
        emitState()
    }

    private fun handleLocation(loc: Location, countTrip: Boolean = true) {
        val acc = if (loc.hasAccuracy()) loc.accuracy else -1f
        val reliableSpeed: Float? = if (loc.hasSpeed() && acc > 0f && acc <= 40f) {
            val kmh = (loc.speed * 3.6f)
            if (kmh < 2.2f) 0f else kmh.coerceAtMost(240f)
        } else null

        if (countTrip) {
            val prev = lastLocation
            if (prev != null && acc > 0f && acc <= 35f && loc.provider == LocationManager.GPS_PROVIDER) {
                val delta = prev.distanceTo(loc)
                // Filter GPS jitter while parked and absurd jumps
                if (delta in 3f..350f) {
                    tripDistanceMeters += delta
                }
            }
            if (loc.provider == LocationManager.GPS_PROVIDER && acc in 0.1f..35f) {
                lastLocation = loc
            }
            if (reliableSpeed != null && reliableSpeed > tripMaxSpeedKmh && reliableSpeed < 220f) {
                tripMaxSpeedKmh = reliableSpeed
            }
        }

        val durSec = if (tripStartElapsedMs > 0L) {
            ((SystemClock.elapsedRealtime() - tripStartElapsedMs) / 1000L).coerceAtLeast(0L)
        } else 0L
        val distKm = tripDistanceMeters / 1000f
        val avgKmh = if (durSec >= 10L && distKm > 0.02f) {
            distKm / (durSec / 3600f)
        } else 0f

        lastSnapshot = GpsSnapshot(
            hasPermission = true,
            gpsEnabled = isGpsEnabled(),
            hasFix = true,
            provider = loc.provider ?: "gps",
            latitude = loc.latitude,
            longitude = loc.longitude,
            accuracyMeters = acc,
            speedKmh = reliableSpeed,
            bearingDeg = if (loc.hasBearing()) loc.bearing else null,
            altitudeMeters = if (loc.hasAltitude()) loc.altitude else null,
            fixTimestampMs = System.currentTimeMillis(),
            tripDistanceKm = distKm,
            tripDurationSec = durSec,
            tripMaxSpeedKmh = tripMaxSpeedKmh,
            tripAvgSpeedKmh = avgKmh
        )
        onUpdate(lastSnapshot)
    }

    private fun emitState() {
        lastSnapshot = lastSnapshot.copy(
            hasPermission = hasLocationPermission(),
            gpsEnabled = isGpsEnabled()
        )
        onUpdate(lastSnapshot)
    }
}
