package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Bitmask: bit 0 = Sun, bit 1 = Mon, ..., bit 6 = Sat */
    val repeatDaysMask: Int = 0,
    /** Optional specific local date encoded as YYYYMMDD (0 = none) */
    val targetDateYmd: Int = 0,
    val vibrate: Boolean = true,
    /** Custom snooze interval in minutes (1..60) */
    val snoozeMinutes: Int = 10,
    /** Max snooze count: 1..10, or -1 for Forever */
    val snoozeMaxCount: Int = 3,
    val soundName: String = "Aurora",
    val soundUri: String = "",
    val bgColorArgb: Long = 0xFF0F172A,
    val bgImageUri: String = "",
    /** none | pulse | aurora | ripple | stars | rain */
    val bgAnimation: String = "aurora",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isDayEnabled(dayIndexSun0: Int): Boolean =
        (repeatDaysMask and (1 shl dayIndexSun0)) != 0
}

@Entity(tableName = "saved_cities")
data class SavedCityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val zoneId: String,
    val latitude: Double,
    val longitude: Double,
    val sortOrder: Int = 0,
    val isHome: Boolean = false
)

@Entity(tableName = "stopwatch_laps")
data class StopwatchLapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lapNumber: Int,
    val lapDurationMs: Long,
    val totalElapsedMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_stopwatch_sessions")
data class SavedStopwatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val totalElapsedMs: Long,
    val lapCount: Int,
    /** Pipe-delimited lap durations for zero-dependency offline persistence */
    val lapsSerialized: String = "",
    val savedAt: Long = System.currentTimeMillis()
) {
    fun parsedLaps(): List<Pair<Int, Long>> {
        if (lapsSerialized.isBlank()) return emptyList()
        return lapsSerialized.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val n = parts[0].toIntOrNull()
                val d = parts[1].toLongOrNull()
                if (n != null && d != null) n to d else null
            } else null
        }
    }
}

@Entity(tableName = "timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "",
    val durationMs: Long,
    val remainingMs: Long = durationMs,
    val isRunning: Boolean = false,
    val endAtEpochMs: Long = 0L,
    val soundName: String = "Solar Chime",
    val soundUri: String = "",
    val bgColorArgb: Long = 0xFF1E1B4B,
    val bgImageUri: String = "",
    val bgAnimation: String = "pulse",
    val isSavedPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "widget_presets")
data class WidgetPresetEntity(
    @PrimaryKey val styleId: String,
    val customLabel: String = "",
    val fontKey: String = "outfit",
    val textColorArgb: Long = 0xFFF8FAFC,
    val textOpacity: Float = 1.0f,
    val accentColorArgb: Long = 0xFFFBBF24,
    val accentOpacity: Float = 1.0f,
    val secondaryColorArgb: Long = 0xFF94A3B8,
    val secondaryOpacity: Float = 0.85f,
    val backgroundColorArgb: Long = 0xFF0F172A,
    val backgroundOpacity: Float = 0.88f,
    val borderColorArgb: Long = 0xFFF8FAFC,
    val borderOpacity: Float = 0.16f,
    val borderWidthDp: Float = 1.5f,
    val cornerRadiusDp: Float = 28f,
    val textScale: Float = 1.0f,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = true,
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val zoneId: String = "",
    val cityName: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cached_weather_slots",
    primaryKeys = ["locationKey", "hourEpochMs"]
)
data class CachedWeatherSlotEntity(
    val locationKey: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val hourEpochMs: Long,
    val tempC: Int,
    val feelsLikeC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunriseText: String,
    val sunsetText: String,
    val fetchedAtMs: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val accentColorArgb: Long = 0xFFFBBF24,
    val globalBgImageUri: String = "",
    val globalBgOpacity: Float = 0.30f,
    /** none | glow | stars | aurora | rain */
    val globalBgAnimation: String = "none",
    val defaultSoundName: String = "Aurora",
    val defaultSoundUri: String = "",
    val vibrateDefault: Boolean = true,
    val use24Hour: Boolean = false,
    val useCelsius: Boolean = true,
    val locationTrackingEnabled: Boolean = false,
    val locationPromptHandled: Boolean = false,
    val lastKnownLat: Double = 23.8103,
    val lastKnownLon: Double = 90.4125,
    val lastKnownCity: String = "Dhaka",
    val isDarkMode: Boolean = true,
    val useCustomBgColor: Boolean = false,
    val customBgColorArgb: Long = 0xFF060A14,
    val globalBgAnimationEnabled: Boolean = true,
    val ringWaveformEnabled: Boolean = true
)
