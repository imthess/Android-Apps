package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ClockRepository(private val db: AppDatabase) {
    private val alarmDao = db.alarmDao()
    private val savedCityDao = db.savedCityDao()
    private val lapDao = db.stopwatchLapDao()
    private val savedStopwatchDao = db.savedStopwatchDao()
    private val timerDao = db.timerDao()
    private val widgetPresetDao = db.widgetPresetDao()
    private val settingsDao = db.appSettingsDao()
    val cachedWeatherDao = db.cachedWeatherDao()

    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()
    val savedCities: Flow<List<SavedCityEntity>> = savedCityDao.observeAll()
    val stopwatchLaps: Flow<List<StopwatchLapEntity>> = lapDao.observeAll()
    val savedStopwatches: Flow<List<SavedStopwatchEntity>> = savedStopwatchDao.observeAll()
    val timers: Flow<List<TimerEntity>> = timerDao.observeAll()
    val widgetPresets: Flow<List<WidgetPresetEntity>> = widgetPresetDao.observeAll()
    val settings: Flow<AppSettingsEntity> = settingsDao.observe().map { it ?: AppSettingsEntity() }

    suspend fun ensureSeeded() {
        if (settingsDao.get() == null) {
            settingsDao.upsert(AppSettingsEntity())
        }
        if (savedCityDao.count() == 0) {
            savedCityDao.insertAll(
                listOf(
                    SavedCityEntity("dhaka", "Dhaka", "Bangladesh", "Asia/Dhaka", 23.8103, 90.4125, 0, true),
                    SavedCityEntity("new_york", "New York", "United States", "America/New_York", 40.7128, -74.0060, 1),
                    SavedCityEntity("london", "London", "United Kingdom", "Europe/London", 51.5074, -0.1278, 2),
                    SavedCityEntity("tokyo", "Tokyo", "Japan", "Asia/Tokyo", 35.6762, 139.6503, 3)
                )
            )
        }
        if (alarmDao.count() == 0) {
            alarmDao.insert(
                AlarmEntity(
                    hour = 6,
                    minute = 30,
                    label = "Morning",
                    enabled = true,
                    repeatDaysMask = 0b0111110,
                    vibrate = true,
                    snoozeMinutes = 5,
                    snoozeMaxCount = 3,
                    soundName = "Aurora",
                    bgColorArgb = 0xFF1E1B4B,
                    bgAnimation = "aurora"
                )
            )
            alarmDao.insert(
                AlarmEntity(
                    hour = 8,
                    minute = 0,
                    label = "Weekend",
                    enabled = false,
                    repeatDaysMask = 0b1000001,
                    vibrate = true,
                    snoozeMinutes = 10,
                    snoozeMaxCount = -1,
                    soundName = "Morning Dew",
                    bgColorArgb = 0xFF064E3B,
                    bgAnimation = "pulse"
                )
            )
        }
        if (timerDao.count() == 0) {
            timerDao.insert(
                TimerEntity(
                    label = "Focus",
                    durationMs = 25 * 60_000L,
                    remainingMs = 25 * 60_000L,
                    soundName = "Solar Chime",
                    bgColorArgb = 0xFF0C4A6E,
                    bgAnimation = "ripple",
                    isSavedPreset = true
                )
            )
            timerDao.insert(
                TimerEntity(
                    label = "Tea",
                    durationMs = 4 * 60_000L,
                    remainingMs = 4 * 60_000L,
                    soundName = "Morning Dew",
                    bgColorArgb = 0xFF450A0A,
                    bgAnimation = "pulse",
                    isSavedPreset = true
                )
            )
            timerDao.insert(
                TimerEntity(
                    label = "Break",
                    durationMs = 10 * 60_000L,
                    remainingMs = 10 * 60_000L,
                    soundName = "Horizon",
                    bgColorArgb = 0xFF1E1B4B,
                    bgAnimation = "stars",
                    isSavedPreset = true
                )
            )
        }
    }

    suspend fun saveAlarm(alarm: AlarmEntity): Long =
        if (alarm.id == 0L) alarmDao.insert(alarm) else {
            alarmDao.update(alarm)
            alarm.id
        }

    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.delete(alarm)

    suspend fun setAlarmsEnabled(ids: List<Long>, enabled: Boolean) {
        if (ids.isNotEmpty()) alarmDao.setEnabledForIds(ids, enabled)
    }

    suspend fun deleteAlarmsByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) alarmDao.deleteByIds(ids)
    }

    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()

    suspend fun saveCity(city: SavedCityEntity) = savedCityDao.insert(city)

    suspend fun deleteCity(cityId: String) = savedCityDao.deleteById(cityId)

    suspend fun addLap(lap: StopwatchLapEntity) = lapDao.insert(lap)

    suspend fun clearLaps() = lapDao.clearAll()

    suspend fun saveStopwatchSession(session: SavedStopwatchEntity): Long =
        savedStopwatchDao.insert(session)

    suspend fun deleteStopwatchSession(id: Long) = savedStopwatchDao.deleteById(id)

    suspend fun saveTimer(timer: TimerEntity): Long =
        if (timer.id == 0L) timerDao.insert(timer) else {
            timerDao.update(timer)
            timer.id
        }

    suspend fun deleteTimer(id: Long) = timerDao.deleteById(id)

    suspend fun deleteTimersByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) timerDao.deleteByIds(ids)
    }

    suspend fun getTimerById(id: Long): TimerEntity? = timerDao.getById(id)

    suspend fun upsertWidgetPreset(preset: WidgetPresetEntity) = widgetPresetDao.upsert(preset)

    suspend fun resetWidgetPreset(styleId: String) = widgetPresetDao.deleteByStyleId(styleId)

    suspend fun saveSettings(settings: AppSettingsEntity) = settingsDao.upsert(settings)
}
