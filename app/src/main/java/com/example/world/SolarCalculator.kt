package com.example.world

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class DayPhase {
    NIGHT,
    TWILIGHT,
    GOLDEN_HOUR,
    DAY
}

data class SubsolarPoint(
    val latitude: Double,
    val longitude: Double
)

data class SolarInfo(
    val altitudeDeg: Double,
    val dayPhase: DayPhase,
    val isDaytime: Boolean,
    val sunriseText: String,
    val sunsetText: String,
    val dayProgress: Float // 0..1 from local midnight
)

object SolarCalculator {
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    /**
     * Computes the approximate subsolar point (where the Sun is directly overhead)
     * for any UTC epoch timestamp using standard NOAA/astronomical approximations.
     */
    fun getSubsolarPoint(epochMillis: Long): SubsolarPoint {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMillis
        }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val utcHours = hour + minute / 60.0 + second / 3600.0

        // Fractional year in radians
        val gamma = (2.0 * PI / 365.0) * (dayOfYear - 1 + (utcHours - 12.0) / 24.0)

        // Equation of time in minutes
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        // Solar declination in radians
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        val subsolarLat = decl * RAD_TO_DEG
        // Solar noon at Greenwich occurs at 12:00 - eqTime/60
        var subsolarLon = -((utcHours - 12.0) * 15.0 + eqTime * 0.25)
        while (subsolarLon > 180.0) subsolarLon -= 360.0
        while (subsolarLon < -180.0) subsolarLon += 360.0

        return SubsolarPoint(subsolarLat, subsolarLon)
    }

    /**
     * Computes solar elevation angle in degrees at a given geographic point.
     */
    fun getSolarAltitudeDeg(
        latitude: Double,
        longitude: Double,
        subsolar: SubsolarPoint
    ): Double {
        val latRad = latitude * DEG_TO_RAD
        val declRad = subsolar.latitude * DEG_TO_RAD
        val hourAngleRad = (longitude - subsolar.longitude) * DEG_TO_RAD
        val sinAlt = sin(latRad) * sin(declRad) + cos(latRad) * cos(declRad) * cos(hourAngleRad)
        return asin(sinAlt.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    }

    object SubsolarHelper {
        fun shiftLongitude(base: SubsolarPoint, deltaHours: Double): SubsolarPoint {
            var lon = base.longitude - deltaHours * 15.0
            lon %= 360.0
            if (lon > 180.0) lon -= 360.0
            if (lon < -180.0) lon += 360.0
            return SubsolarPoint(base.latitude, lon)
        }
    }

    fun getSolarInfo(
        latitude: Double,
        longitude: Double,
        zoneId: String,
        epochMillis: Long,
        is24Hour: Boolean = false
    ): SolarInfo {
        val subsolar = getSubsolarPoint(epochMillis)
        val altitude = getSolarAltitudeDeg(latitude, longitude, subsolar)
        val phase = when {
            altitude >= 8.0 -> DayPhase.DAY
            altitude >= -1.0 -> DayPhase.GOLDEN_HOUR
            altitude >= -10.0 -> DayPhase.TWILIGHT
            else -> DayPhase.NIGHT
        }

        val tz = resolveTimeZone(zoneId, longitude)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val dayProgress = (cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)) / 86400f

        // Compute sunrise & sunset in local clock time
        val declRad = subsolar.latitude * DEG_TO_RAD
        val latRad = latitude.coerceIn(-66.0, 66.0) * DEG_TO_RAD
        val cosH0 = (cos(90.833 * DEG_TO_RAD) / (cos(latRad) * cos(declRad))) -
            tan(latRad) * tan(declRad)

        val (sunriseText, sunsetText) = when {
            cosH0 < -1.0 -> "Midnight Sun" to "No Sunset"
            cosH0 > 1.0 -> "Polar Night" to "No Sunrise"
            else -> {
                val haDeg = acos(cosH0.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
                val offsetHours = tz.getOffset(epochMillis) / 3_600_000.0
                val solarNoonLocal = 12.0 + offsetHours - (longitude / 15.0)
                val b = (2.0 * PI / 365.0) * (dayOfYear - 81)
                val eqMin = 9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)
                val noonAdjusted = solarNoonLocal - (eqMin / 60.0)
                val riseH = normalizeHour(noonAdjusted - haDeg / 15.0)
                val setH = normalizeHour(noonAdjusted + haDeg / 15.0)
                formatDecimalHour(riseH, is24Hour) to formatDecimalHour(setH, is24Hour)
            }
        }

        return SolarInfo(
            altitudeDeg = altitude,
            dayPhase = phase,
            isDaytime = altitude >= -1.0,
            sunriseText = sunriseText,
            sunsetText = sunsetText,
            dayProgress = dayProgress.coerceIn(0f, 1f)
        )
    }

    /**
     * Returns the terminator latitude (in degrees) for a given longitude,
     * useful for drawing the day/night dividing curve across an equirectangular map.
     */
    fun getTerminatorLatitude(longitude: Double, subsolar: SubsolarPoint): Double {
        val decl = subsolar.latitude * DEG_TO_RAD
        // Guard against exact equinox singularity
        val safeTan = if (kotlin.math.abs(tan(decl)) < 0.002) {
            if (decl >= 0) 0.002 else -0.002
        } else {
            tan(decl)
        }
        val ha = (longitude - subsolar.longitude) * DEG_TO_RAD
        val latRad = atan(-cos(ha) / safeTan)
        return (latRad * RAD_TO_DEG).coerceIn(-85.0, 85.0)
    }

    fun resolveTimeZone(zoneId: String, fallbackLongitude: Double = 0.0): TimeZone {
        if (zoneId.isNotBlank()) {
            val tz = TimeZone.getTimeZone(zoneId)
            // TimeZone.getTimeZone returns GMT if unknown; verify if user asked for GMT or valid id
            if (tz.id == zoneId || zoneId.equals("GMT", true) || zoneId.equals("UTC", true)) {
                return tz
            }
        }
        val offsetHours = (fallbackLongitude / 15.0).roundToInt().coerceIn(-12, 14)
        val sign = if (offsetHours >= 0) "+" else "-"
        return TimeZone.getTimeZone("GMT$sign${kotlin.math.abs(offsetHours)}")
    }

    fun formatLocalTime(
        epochMillis: Long,
        zoneId: String,
        longitude: Double = 0.0,
        is24Hour: Boolean = false,
        showSeconds: Boolean = false
    ): String {
        val pattern = when {
            is24Hour && showSeconds -> "HH:mm:ss"
            is24Hour -> "HH:mm"
            showSeconds -> "h:mm:ss a"
            else -> "h:mm a"
        }
        val sdf = SimpleDateFormat(pattern, Locale.getDefault())
        sdf.timeZone = resolveTimeZone(zoneId, longitude)
        return sdf.format(Date(epochMillis))
    }

    fun formatShortDate(
        epochMillis: Long,
        zoneId: String,
        longitude: Double = 0.0
    ): String {
        val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        sdf.timeZone = resolveTimeZone(zoneId, longitude)
        return sdf.format(Date(epochMillis))
    }

    fun getRelativeOffsetLabel(
        epochMillis: Long,
        zoneId: String,
        longitude: Double = 0.0
    ): String {
        val localTz = TimeZone.getDefault()
        val targetTz = resolveTimeZone(zoneId, longitude)
        val diffMin = (targetTz.getOffset(epochMillis) - localTz.getOffset(epochMillis)) / 60_000
        if (diffMin == 0) return "Same as local time"
        val sign = if (diffMin > 0) "+" else "-"
        val absMin = kotlin.math.abs(diffMin)
        val hrs = absMin / 60
        val mins = absMin % 60
        val amount = if (mins == 0) "${hrs}h" else "${hrs}h ${mins}m"
        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = epochMillis }
        val targetCal = Calendar.getInstance(targetTz).apply { timeInMillis = epochMillis }
        val dayLabel = when {
            targetCal.get(Calendar.YEAR) > localCal.get(Calendar.YEAR) ||
                targetCal.get(Calendar.DAY_OF_YEAR) > localCal.get(Calendar.DAY_OF_YEAR) -> "Tomorrow"
            targetCal.get(Calendar.YEAR) < localCal.get(Calendar.YEAR) ||
                targetCal.get(Calendar.DAY_OF_YEAR) < localCal.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
            else -> "Today"
        }
        return "$dayLabel • $sign$amount"
    }

    fun getUtcOffsetString(epochMillis: Long, zoneId: String, longitude: Double = 0.0): String {
        val tz = resolveTimeZone(zoneId, longitude)
        val offsetMin = tz.getOffset(epochMillis) / 60_000
        val sign = if (offsetMin >= 0) "+" else "-"
        val abs = kotlin.math.abs(offsetMin)
        val h = abs / 60
        val m = abs % 60
        return if (m == 0) "UTC$sign$h" else "UTC$sign$h:${m.toString().padStart(2, '0')}"
    }

    private fun normalizeHour(h: Double): Double {
        var out = h % 24.0
        if (out < 0) out += 24.0
        return out
    }

    fun formatTimeForClockMode(raw: String, is24Hour: Boolean): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return raw
        val candidates = listOf(
            SimpleDateFormat("HH:mm", Locale.US),
            SimpleDateFormat("h:mm a", Locale.US),
            SimpleDateFormat("h:mm a", Locale.getDefault())
        )
        val parsed = candidates.firstNotNullOfOrNull { fmt ->
            fmt.isLenient = false
            runCatching { fmt.parse(trimmed) }.getOrNull()
        } ?: return raw
        val outPattern = if (is24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(outPattern, Locale.getDefault()).format(parsed)
    }

    private fun formatDecimalHour(hourDecimal: Double, is24Hour: Boolean): String {
        val totalMin = (hourDecimal * 60.0).roundToInt() % 1440
        val h24 = (totalMin / 60) % 24
        val m = totalMin % 60
        if (is24Hour) {
            return "${h24.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
        }
        val amPm = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "$h12:${m.toString().padStart(2, '0')} $amPm"
    }
}
