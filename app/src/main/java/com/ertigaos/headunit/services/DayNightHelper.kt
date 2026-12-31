package com.ertigaos.headunit.services

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Lightweight solar sunrise/sunset estimator for automatic Day/Night CarPlay switching.
 * Uses real GPS latitude/longitude when available; defaults safely to 06:15–18:30 local time.
 */
object DayNightHelper {

    fun isNightTime(lat: Double?, lon: Double?): Boolean {
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (lat == null || lon == null) {
            return nowMinutes < (6 * 60 + 15) || nowMinutes >= (18 * 60 + 30)
        }
        return try {
            val doy = cal.get(Calendar.DAY_OF_YEAR)
            val tzOffsetHrs = TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0
            val declRad = Math.toRadians(23.44 * sin(Math.toRadians((360.0 / 365.0) * (doy - 81))))
            val latRad = Math.toRadians(lat.coerceIn(-65.0, 65.0))
            val cosH = (cos(Math.toRadians(90.833)) / (cos(latRad) * cos(declRad))) - tan(latRad) * tan(declRad)
            val halfDayHrs = Math.toDegrees(acos(cosH.coerceIn(-1.0, 1.0))) / 15.0
            val solarNoonHrs = 12.0 + tzOffsetHrs - (lon / 15.0)
            val sunriseMin = ((solarNoonHrs - halfDayHrs) * 60.0).toInt()
            val sunsetMin = ((solarNoonHrs + halfDayHrs) * 60.0).toInt()
            nowMinutes < sunriseMin || nowMinutes >= sunsetMin
        } catch (_: Throwable) {
            nowMinutes < (6 * 60 + 15) || nowMinutes >= (18 * 60 + 30)
        }
    }
}
