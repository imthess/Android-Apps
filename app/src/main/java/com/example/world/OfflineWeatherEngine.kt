package com.example.world

import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WeatherCondition(val label: String, val shortLabel: String) {
    SUNNY("Bright Sunny", "Sunny"),
    PARTLY_CLOUDY("Partly Cloudy", "Cloudy"),
    RAIN("Light Rain", "Rain"),
    MONSOON_STORM("Heavy Rain", "Storm"),
    SNOW("Snowfall", "Snow"),
    FOG("Misty Fog", "Fog"),
    CLEAR_NIGHT("Clear Night", "Clear"),
    CLOUDY_NIGHT("Cloudy Night", "Cloudy");

    val isPrecipitating: Boolean
        get() = this == RAIN || this == MONSOON_STORM || this == SNOW

    val isRainy: Boolean
        get() = this == RAIN || this == MONSOON_STORM
}

enum class WeatherPreviewOverride(val label: String) {
    AUTO("Auto"),
    SUNNY("Sunny"),
    RAIN("Rain"),
    STORM("Storm"),
    SNOW("Snow"),
    FOG("Fog")
}

data class WeatherInfo(
    val condition: WeatherCondition,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val uvIndex: Int,
    val isSimulatedPreview: Boolean = false
) {
    val temperatureF: Int
        get() = (temperatureC * 9.0 / 5.0 + 32.0).roundToInt()

    fun displayTemp(useCelsius: Boolean): String =
        if (useCelsius) "${temperatureC}°C" else "${temperatureF}°F"

    fun displayShortTemp(useCelsius: Boolean): String =
        if (useCelsius) "${temperatureC}°" else "${temperatureF}°"
}

/**
 * Deterministic offline climate & seasonal weather model.
 * Computes realistic regional temperature, humidity, wind, and sky state
 * from latitude, longitude, date, solar phase, and a smooth hourly wave
 * with zero network calls.
 */
object OfflineWeatherEngine {

    fun estimateWeather(
        latitude: Double,
        longitude: Double,
        zoneId: String,
        epochMillis: Long,
        solarInfo: SolarInfo,
        override: WeatherPreviewOverride = WeatherPreviewOverride.AUTO
    ): WeatherInfo {
        val tz = SolarCalculator.resolveTimeZone(zoneId, longitude)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        // Seasonal wave: peaks around day 200 in Northern Hemisphere, day 15 in Southern
        val hemiSign = if (latitude >= 0) 1.0 else -1.0
        val seasonalWave = hemiSign * sin(2.0 * PI * (dayOfYear - 105) / 365.0)

        // Base annual temperature decreasing from equator toward poles
        val absLat = abs(latitude)
        val annualBase = 30.5 - (absLat * 0.48) - (absLat * absLat * 0.0022)
        val seasonalAmp = (absLat / 60.0).coerceIn(0.15, 1.0) * 14.5
        val diurnalWave = -cos(2.0 * PI * ((hour - 3).coerceAtLeast(0)) / 24.0) * 4.8

        // Deterministic micro-climate variation by coordinates and day
        val hashSeed = abs(
            sin(latitude * 12.9898 + longitude * 78.233 + (dayOfYear / 3) * 1.37) * 43758.5453
        )
        val frac = hashSeed - hashSeed.toInt()

        var tempC = (annualBase + seasonalWave * seasonalAmp + diurnalWave + (frac - 0.5) * 5.0)
            .roundToInt()
            .coerceIn(-28, 44)

        // Determine regional humidity & rain tendency
        val isSouthAsiaMonsoon = latitude in 8.0..30.0 && longitude in 68.0..98.0
        val isTropicalBelt = absLat < 22.0
        val isAridBelt = (latitude in 18.0..34.0 && longitude in -15.0..60.0) ||
            (latitude in -30.0..-19.0 && longitude in 115.0..145.0)

        var humidity = when {
            isAridBelt -> (22 + frac * 22).roundToInt()
            isSouthAsiaMonsoon && cal.get(Calendar.MONTH) in 4..9 -> (74 + frac * 22).roundToInt()
            isTropicalBelt -> (62 + frac * 28).roundToInt()
            else -> (44 + frac * 38).roundToInt()
        }

        // Extra humidity at night
        if (!solarInfo.isDaytime) humidity = (humidity + 9).coerceAtMost(96)

        val rainScore = when {
            isSouthAsiaMonsoon && cal.get(Calendar.MONTH) in 5..8 -> 0.72 + frac * 0.25
            isSouthAsiaMonsoon -> 0.35 + frac * 0.40
            isTropicalBelt -> 0.45 + frac * 0.42
            isAridBelt -> frac * 0.22
            else -> frac * 0.85
        }

        val condition = when (override) {
            WeatherPreviewOverride.SUNNY -> {
                humidity = 38
                if (tempC < 16) tempC = 24
                WeatherCondition.SUNNY
            }
            WeatherPreviewOverride.RAIN -> {
                humidity = 84
                WeatherCondition.RAIN
            }
            WeatherPreviewOverride.STORM -> {
                humidity = 93
                WeatherCondition.MONSOON_STORM
            }
            WeatherPreviewOverride.SNOW -> {
                humidity = 78
                if (tempC > -1) tempC = -3
                WeatherCondition.SNOW
            }
            WeatherPreviewOverride.FOG -> {
                humidity = 91
                WeatherCondition.FOG
            }
            WeatherPreviewOverride.AUTO -> when {
                tempC <= 0 && rainScore > 0.48 -> WeatherCondition.SNOW
                rainScore > 0.82 && !isAridBelt -> WeatherCondition.MONSOON_STORM
                rainScore > 0.63 && !isAridBelt -> WeatherCondition.RAIN
                humidity >= 88 && absLat > 35.0 && frac > 0.55 -> WeatherCondition.FOG
                solarInfo.isDaytime && rainScore > 0.45 -> WeatherCondition.PARTLY_CLOUDY
                solarInfo.isDaytime -> WeatherCondition.SUNNY
                rainScore > 0.50 -> WeatherCondition.CLOUDY_NIGHT
                else -> WeatherCondition.CLEAR_NIGHT
            }
        }

        val windKmh = when (condition) {
            WeatherCondition.MONSOON_STORM -> (24 + frac * 22).roundToInt()
            WeatherCondition.RAIN -> (12 + frac * 14).roundToInt()
            WeatherCondition.SNOW -> (14 + frac * 16).roundToInt()
            else -> (5 + frac * 16).roundToInt()
        }

        val uvIndex = if (!solarInfo.isDaytime || condition.isPrecipitating) {
            0
        } else {
            val altFactor = (solarInfo.altitudeDeg / 75.0).coerceIn(0.0, 1.0)
            val cloudFactor = if (condition == WeatherCondition.PARTLY_CLOUDY) 0.65 else 1.0
            (altFactor * 11.0 * cloudFactor).roundToInt().coerceIn(0, 11)
        }

        val feelsLike = when {
            tempC >= 27 && humidity >= 65 -> tempC + ((humidity - 55) / 10)
            tempC <= 6 && windKmh >= 15 -> tempC - 3
            else -> tempC
        }

        return WeatherInfo(
            condition = condition,
            temperatureC = tempC,
            feelsLikeC = feelsLike,
            humidityPercent = humidity,
            windKmh = windKmh,
            uvIndex = uvIndex,
            isSimulatedPreview = override != WeatherPreviewOverride.AUTO
        )
    }

    fun formatCoordinates(lat: Double, lon: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lonDir = if (lon >= 0) "E" else "W"
        return String.format(Locale.US, "%.1f°%s, %.1f°%s", abs(lat), latDir, abs(lon), lonDir)
    }
}
