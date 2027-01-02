package com.example.ui

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.AppDatabase
import com.example.data.AppSettingsEntity
import com.example.data.ClockRepository
import com.example.data.SavedCityEntity
import com.example.data.SavedStopwatchEntity
import com.example.data.StopwatchLapEntity
import com.example.data.TimerEntity
import com.example.data.WidgetPresetEntity
import com.example.ui.components.RingAlertState
import com.example.widgets.WidgetPinHelper
import com.example.world.WorldCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class ClockViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ClockRepository(AppDatabase.getInstance(application))
    private val initialSettings = loadFastSettings(application)

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    val settings: StateFlow<AppSettingsEntity> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialSettings)

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCities: StateFlow<List<SavedCityEntity>> = repository.savedCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timers: StateFlow<List<TimerEntity>> = repository.timers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stopwatchLaps: StateFlow<List<StopwatchLapEntity>> = repository.stopwatchLaps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedStopwatches: StateFlow<List<SavedStopwatchEntity>> = repository.savedStopwatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val widgetPresetsMap: StateFlow<Map<String, WidgetPresetEntity>> = repository.widgetPresets
        .map { list -> list.associateBy { it.styleId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val weatherRepository = com.example.world.LiveWeatherRepository(
        application,
        AppDatabase.getInstance(application).cachedWeatherDao()
    )

    private val _deviceCity = MutableStateFlow<WorldCity?>(null)
    val deviceCity: StateFlow<WorldCity?> = _deviceCity.asStateFlow()

    // Active full-screen ring/preview overlay (Alarm or Timer done!)
    private val _activeAlert = MutableStateFlow<RingAlertState?>(null)
    val activeAlert: StateFlow<RingAlertState?> = _activeAlert.asStateFlow()

    // High-precision monotonic stopwatch state
    private val _isStopwatchRunning = MutableStateFlow(false)
    val isStopwatchRunning: StateFlow<Boolean> = _isStopwatchRunning.asStateFlow()

    private val _stopwatchElapsedMs = MutableStateFlow(0L)
    val stopwatchElapsedMs: StateFlow<Long> = _stopwatchElapsedMs.asStateFlow()

    private val _currentLapMs = MutableStateFlow(0L)
    val currentLapMs: StateFlow<Long> = _currentLapMs.asStateFlow()

    private var accumulatedMs = 0L
    private var lastLapTotalMs = 0L
    private var lastLapNumber = 0
    private var runStartRealtime = 0L
    private var stopwatchJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
            repository.getEnabledAlarms().forEach { alarm ->
                AlarmScheduler.scheduleAlarm(getApplication(), alarm)
            }
            if (weatherRepository.hasLocationPermission()) {
                refreshDeviceLocation()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.settings.collect { latest ->
                saveFastSettings(getApplication(), latest)
            }
        }
        viewModelScope.launch {
            AlarmScheduler.liveAlertFlow.collect { incoming ->
                if (incoming != null) {
                    AlarmScheduler.stopPreview()
                    _activeAlert.value = incoming
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                // Check running timers for completion while app is foregrounded
                val currentTimers = timers.value
                var hasRunningTimer = false
                currentTimers.forEach { timer ->
                    if (timer.isRunning) {
                        hasRunningTimer = true
                        if (timer.endAtEpochMs in 1L..now) {
                            AlarmScheduler.cancelTimer(getApplication(), timer.id)
                            AlarmScheduler.stopPreview()
                            val reset = timer.copy(isRunning = false, remainingMs = timer.durationMs, endAtEpochMs = 0L)
                            repository.saveTimer(reset)
                            _activeAlert.value = RingAlertState(
                                title = timer.label.ifBlank { "Time's Up" },
                                displayTime = "00:00",
                                isTimer = true,
                                bgColorArgb = timer.bgColorArgb,
                                bgImageUri = timer.bgImageUri,
                                bgAnimation = timer.bgAnimation,
                                soundName = timer.soundName,
                                soundUri = timer.soundUri,
                                waveformEnabled = settings.value.ringWaveformEnabled,
                                notifId = timer.id.toInt() + 800,
                                vibrate = true,
                                durationLabel = AlarmScheduler.formatDurationCompact(timer.durationMs)
                            )
                        }
                    }
                }
                delay(if (hasRunningTimer) 250L else 1000L)
            }
        }
    }

    // ==================== LOCATION & WEATHER ====================
    fun refreshDeviceLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            val found = weatherRepository.getCurrentDeviceCity()
            if (found != null) {
                _deviceCity.value = found
                val curr = settings.value
                val changed = curr.lastKnownCity != found.name ||
                    abs(curr.lastKnownLat - found.latitude) > 0.005 ||
                    abs(curr.lastKnownLon - found.longitude) > 0.005
                if (changed) {
                    val updated = curr.copy(
                        lastKnownLat = found.latitude,
                        lastKnownLon = found.longitude,
                        lastKnownCity = found.name
                    )
                    saveFastSettings(getApplication(), updated)
                    repository.saveSettings(updated)
                }
            }
        }
    }

    fun setLocationTracking(enabled: Boolean) {
        viewModelScope.launch {
            val curr = settings.value
            val updated = curr.copy(locationTrackingEnabled = enabled, locationPromptHandled = true)
            saveFastSettings(getApplication(), updated)
            repository.saveSettings(updated)
            if (enabled) refreshDeviceLocation()
        }
    }

    fun dismissLocationPrompt() {
        viewModelScope.launch {
            val updated = settings.value.copy(locationPromptHandled = true)
            saveFastSettings(getApplication(), updated)
            repository.saveSettings(updated)
        }
    }

    // ==================== SETTINGS ====================
    fun updateSettings(newSettings: AppSettingsEntity) {
        saveFastSettings(getApplication(), newSettings)
        viewModelScope.launch { repository.saveSettings(newSettings) }
    }

    companion object {
        private const val FAST_PREFS_NAME = "solstice_fast_prefs"

        private fun loadFastSettings(context: Context): AppSettingsEntity {
            val defaults = AppSettingsEntity()
            val prefs = context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.contains("accent_argb")) return defaults
            return defaults.copy(
                accentColorArgb = prefs.getLong("accent_argb", defaults.accentColorArgb),
                globalBgImageUri = prefs.getString("bg_image_uri", defaults.globalBgImageUri).orEmpty(),
                globalBgOpacity = prefs.getFloat("bg_opacity", defaults.globalBgOpacity),
                globalBgAnimation = prefs.getString("bg_anim", defaults.globalBgAnimation) ?: defaults.globalBgAnimation,
                defaultSoundName = prefs.getString("default_sound_name", defaults.defaultSoundName) ?: defaults.defaultSoundName,
                defaultSoundUri = prefs.getString("default_sound_uri", defaults.defaultSoundUri).orEmpty(),
                vibrateDefault = prefs.getBoolean("vibrate_default", defaults.vibrateDefault),
                use24Hour = prefs.getBoolean("use_24h", defaults.use24Hour),
                useCelsius = prefs.getBoolean("use_celsius", defaults.useCelsius),
                locationTrackingEnabled = prefs.getBoolean("loc_tracking", defaults.locationTrackingEnabled),
                locationPromptHandled = prefs.getBoolean("loc_prompt_handled", defaults.locationPromptHandled),
                lastKnownLat = java.lang.Double.longBitsToDouble(
                    prefs.getLong("last_lat_bits", java.lang.Double.doubleToRawLongBits(defaults.lastKnownLat))
                ),
                lastKnownLon = java.lang.Double.longBitsToDouble(
                    prefs.getLong("last_lon_bits", java.lang.Double.doubleToRawLongBits(defaults.lastKnownLon))
                ),
                lastKnownCity = prefs.getString("last_city", defaults.lastKnownCity) ?: defaults.lastKnownCity,
                isDarkMode = prefs.getBoolean("is_dark_mode", defaults.isDarkMode),
                useCustomBgColor = prefs.getBoolean("use_custom_bg", defaults.useCustomBgColor),
                customBgColorArgb = prefs.getLong("custom_bg_argb", defaults.customBgColorArgb),
                globalBgAnimationEnabled = prefs.getBoolean("bg_anim_enabled", defaults.globalBgAnimationEnabled),
                ringWaveformEnabled = prefs.getBoolean("ring_waveform", defaults.ringWaveformEnabled)
            )
        }

        private fun saveFastSettings(context: Context, s: AppSettingsEntity) {
            context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putLong("accent_argb", s.accentColorArgb)
                .putString("bg_image_uri", s.globalBgImageUri)
                .putFloat("bg_opacity", s.globalBgOpacity)
                .putString("bg_anim", s.globalBgAnimation)
                .putString("default_sound_name", s.defaultSoundName)
                .putString("default_sound_uri", s.defaultSoundUri)
                .putBoolean("vibrate_default", s.vibrateDefault)
                .putBoolean("use_24h", s.use24Hour)
                .putBoolean("use_celsius", s.useCelsius)
                .putBoolean("loc_tracking", s.locationTrackingEnabled)
                .putBoolean("loc_prompt_handled", s.locationPromptHandled)
                .putLong("last_lat_bits", java.lang.Double.doubleToRawLongBits(s.lastKnownLat))
                .putLong("last_lon_bits", java.lang.Double.doubleToRawLongBits(s.lastKnownLon))
                .putString("last_city", s.lastKnownCity)
                .putBoolean("is_dark_mode", s.isDarkMode)
                .putBoolean("use_custom_bg", s.useCustomBgColor)
                .putLong("custom_bg_argb", s.customBgColorArgb)
                .putBoolean("bg_anim_enabled", s.globalBgAnimationEnabled)
                .putBoolean("ring_waveform", s.ringWaveformEnabled)
                .apply()
        }
    }

    // ==================== ALERTS ====================
    fun showAlertPreview(state: RingAlertState) {
        AlarmScheduler.stopAllAudio()
        _activeAlert.value = state.copy(isPreview = true)
    }

    fun dismissAlert() {
        val current = _activeAlert.value
        val app = getApplication<Application>()
        AlarmScheduler.stopAllAudio()
        AlarmScheduler.clearLiveAlert()
        AlarmReceiver.stopVibration(app)
        if (current != null && current.notifId > 0) {
            val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(current.notifId)
        }
        _activeAlert.value = null
    }

    fun snoozeAlert() {
        val current = _activeAlert.value
        val app = getApplication<Application>()
        AlarmScheduler.stopAllAudio()
        AlarmScheduler.clearLiveAlert()
        AlarmReceiver.stopVibration(app)
        if (current != null) {
            if (current.notifId > 0) {
                val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(current.notifId)
            }
            if (!current.isPreview && !current.isTimer && current.alarmId > 0L) {
                AlarmScheduler.scheduleSnooze(
                    context = getApplication(),
                    alarmId = current.alarmId,
                    label = current.title,
                    snoozeMinutes = current.snoozeMinutes,
                    remainingCount = current.snoozeRemaining,
                    vibrate = current.vibrate,
                    soundName = current.soundName,
                    soundUri = current.soundUri
                )
            }
        }
        _activeAlert.value = null
    }

    // ==================== ALARMS ====================
    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val nextDate = if (enabled) {
                AlarmScheduler.normalizeTargetDateForSave(
                    hour24 = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysMask = alarm.repeatDaysMask,
                    targetDateYmd = alarm.targetDateYmd
                )
            } else {
                alarm.targetDateYmd
            }
            val updated = alarm.copy(enabled = enabled, targetDateYmd = nextDate)
            val id = repository.saveAlarm(updated)
            AlarmScheduler.scheduleAlarm(getApplication(), updated.copy(id = id))
            if (!enabled && _activeAlert.value?.alarmId == alarm.id) {
                dismissAlert()
            }
        }
    }

    fun saveAlarm(alarm: AlarmEntity) {
        AlarmScheduler.stopPreview()
        viewModelScope.launch {
            val id = repository.saveAlarm(alarm)
            AlarmScheduler.scheduleAlarm(getApplication(), alarm.copy(id = id))
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        AlarmScheduler.stopPreview()
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(getApplication(), alarm.id)
            if (_activeAlert.value?.alarmId == alarm.id) {
                dismissAlert()
            }
            repository.deleteAlarm(alarm)
        }
    }

    fun setAlarmsEnabled(selectedAlarms: List<AlarmEntity>, enabled: Boolean) {
        if (selectedAlarms.isEmpty()) return
        val ids = selectedAlarms.map { it.id }
        viewModelScope.launch {
            repository.setAlarmsEnabled(ids, enabled)
            val app = getApplication<Application>()
            selectedAlarms.forEach { alarm ->
                AlarmScheduler.scheduleAlarm(app, alarm.copy(enabled = enabled))
            }
            if (!enabled && _activeAlert.value?.alarmId in ids) {
                dismissAlert()
            }
        }
    }

    fun deleteAlarms(selectedAlarms: List<AlarmEntity>) {
        if (selectedAlarms.isEmpty()) return
        AlarmScheduler.stopPreview()
        val ids = selectedAlarms.map { it.id }
        viewModelScope.launch {
            val app = getApplication<Application>()
            ids.forEach { AlarmScheduler.cancelAlarm(app, it) }
            if (_activeAlert.value?.alarmId in ids) {
                dismissAlert()
            }
            repository.deleteAlarmsByIds(ids)
        }
    }

    // ==================== TIMERS ====================
    fun saveTimer(timer: TimerEntity) {
        AlarmScheduler.stopPreview()
        viewModelScope.launch { repository.saveTimer(timer) }
    }

    fun startPauseTimer(timer: TimerEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (timer.isRunning) {
                val left = (timer.endAtEpochMs - now).coerceAtLeast(1000L)
                AlarmScheduler.cancelTimer(getApplication(), timer.id)
                repository.saveTimer(timer.copy(isRunning = false, remainingMs = left, endAtEpochMs = 0L))
            } else {
                val rem = timer.remainingMs.takeIf { it > 0L } ?: timer.durationMs
                val endAt = now + rem
                val savedId = repository.saveTimer(timer.copy(isRunning = true, remainingMs = rem, endAtEpochMs = endAt))
                AlarmScheduler.scheduleTimer(getApplication(), savedId, timer.label, endAt, timer.soundName, timer.soundUri, timer.durationMs)
            }
        }
    }

    fun resetTimer(timer: TimerEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelTimer(getApplication(), timer.id)
            if (_activeAlert.value?.notifId == timer.id.toInt() + 800) {
                dismissAlert()
            }
            repository.saveTimer(timer.copy(isRunning = false, remainingMs = timer.durationMs, endAtEpochMs = 0L))
        }
    }

    fun addMinuteToTimer(timer: TimerEntity) {
        viewModelScope.launch {
            val newEnd = timer.endAtEpochMs + 60_000L
            val newDuration = timer.durationMs + 60_000L
            repository.saveTimer(timer.copy(endAtEpochMs = newEnd, durationMs = newDuration))
            AlarmScheduler.scheduleTimer(getApplication(), timer.id, timer.label, newEnd, timer.soundName, timer.soundUri, newDuration)
        }
    }

    fun deleteTimer(timerId: Long) {
        AlarmScheduler.stopPreview()
        viewModelScope.launch {
            AlarmScheduler.cancelTimer(getApplication(), timerId)
            if (_activeAlert.value?.notifId == timerId.toInt() + 800) {
                dismissAlert()
            }
            repository.deleteTimer(timerId)
        }
    }

    fun startTimers(selectedTimers: List<TimerEntity>) {
        if (selectedTimers.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val app = getApplication<Application>()
            selectedTimers.forEach { timer ->
                if (!timer.isRunning) {
                    val rem = timer.remainingMs.takeIf { it > 0L } ?: timer.durationMs
                    val endAt = now + rem
                    val savedId = repository.saveTimer(timer.copy(isRunning = true, remainingMs = rem, endAtEpochMs = endAt))
                    AlarmScheduler.scheduleTimer(app, savedId, timer.label, endAt, timer.soundName, timer.soundUri, timer.durationMs)
                }
            }
        }
    }

    fun pauseTimers(selectedTimers: List<TimerEntity>) {
        if (selectedTimers.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val app = getApplication<Application>()
            selectedTimers.forEach { timer ->
                if (timer.isRunning) {
                    val left = (timer.endAtEpochMs - now).coerceAtLeast(1000L)
                    AlarmScheduler.cancelTimer(app, timer.id)
                    repository.saveTimer(timer.copy(isRunning = false, remainingMs = left, endAtEpochMs = 0L))
                }
            }
        }
    }

    fun deleteTimers(selectedTimers: List<TimerEntity>) {
        if (selectedTimers.isEmpty()) return
        AlarmScheduler.stopPreview()
        val ids = selectedTimers.map { it.id }
        val notifIds = ids.map { it.toInt() + 800 }.toSet()
        viewModelScope.launch {
            val app = getApplication<Application>()
            ids.forEach { AlarmScheduler.cancelTimer(app, it) }
            if (_activeAlert.value?.notifId in notifIds) {
                dismissAlert()
            }
            repository.deleteTimersByIds(ids)
        }
    }

    // ==================== WORLD CITIES ====================
    fun saveCity(city: WorldCity) {
        viewModelScope.launch {
            repository.saveCity(
                SavedCityEntity(
                    id = city.id,
                    name = city.name,
                    country = city.country,
                    zoneId = city.zoneId,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    sortOrder = savedCities.value.size
                )
            )
        }
    }

    fun deleteCity(cityId: String) {
        viewModelScope.launch { repository.deleteCity(cityId) }
    }

    // ==================== STOPWATCH ====================
    fun toggleStopwatch() {
        if (_isStopwatchRunning.value) {
            accumulatedMs += SystemClock.elapsedRealtime() - runStartRealtime
            _stopwatchElapsedMs.value = accumulatedMs
            _currentLapMs.value = (accumulatedMs - lastLapTotalMs).coerceAtLeast(0L)
            _isStopwatchRunning.value = false
            stopwatchJob?.cancel()
        } else {
            runStartRealtime = SystemClock.elapsedRealtime()
            _isStopwatchRunning.value = true
            stopwatchJob = viewModelScope.launch {
                while (isActive && _isStopwatchRunning.value) {
                    val total = accumulatedMs + (SystemClock.elapsedRealtime() - runStartRealtime)
                    _stopwatchElapsedMs.value = total
                    _currentLapMs.value = (total - lastLapTotalMs).coerceAtLeast(0L)
                    delay(33L)
                }
            }
        }
    }

    fun lapOrResetStopwatch() {
        if (_isStopwatchRunning.value) {
            val total = accumulatedMs + (SystemClock.elapsedRealtime() - runStartRealtime)
            val lapDuration = (total - lastLapTotalMs).coerceAtLeast(0L)
            lastLapTotalMs = total
            val currentMax = stopwatchLaps.value.maxOfOrNull { it.lapNumber } ?: 0
            val nextNumber = maxOf(lastLapNumber, currentMax) + 1
            lastLapNumber = nextNumber
            _currentLapMs.value = 0L
            viewModelScope.launch {
                repository.addLap(
                    StopwatchLapEntity(
                        lapNumber = nextNumber,
                        lapDurationMs = lapDuration,
                        totalElapsedMs = total
                    )
                )
            }
        } else {
            accumulatedMs = 0L
            lastLapTotalMs = 0L
            lastLapNumber = 0
            _stopwatchElapsedMs.value = 0L
            _currentLapMs.value = 0L
            viewModelScope.launch { repository.clearLaps() }
        }
    }

    fun saveStopwatchSession(title: String) {
        val total = _stopwatchElapsedMs.value
        val currentLaps = stopwatchLaps.value.sortedBy { it.lapNumber }
        val serialized = currentLaps.joinToString("|") { "${it.lapNumber}:${it.lapDurationMs}" }
        viewModelScope.launch {
            repository.saveStopwatchSession(
                SavedStopwatchEntity(
                    title = title,
                    totalElapsedMs = total,
                    lapCount = currentLaps.size,
                    lapsSerialized = serialized
                )
            )
        }
    }

    fun deleteStopwatchSession(id: Long) {
        viewModelScope.launch { repository.deleteStopwatchSession(id) }
    }

    // ==================== WIDGETS ====================
    fun saveWidgetPreset(preset: WidgetPresetEntity) {
        viewModelScope.launch {
            repository.upsertWidgetPreset(preset.copy(updatedAt = System.currentTimeMillis()))
            WidgetPinHelper.refreshAllWidgets(getApplication())
        }
    }

    fun resetWidgetPreset(styleId: String) {
        viewModelScope.launch {
            repository.resetWidgetPreset(styleId)
            WidgetPinHelper.refreshAllWidgets(getApplication())
        }
    }
}
