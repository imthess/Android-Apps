package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmScheduler
import com.example.ui.ClockViewModel
import com.example.ui.components.AnimatedBackdropBox
import com.example.ui.components.RingAlertOverlay
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.WorldClockScreen
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.SolsticeClockTheme
import com.example.ui.theme.visibleAccentOutline
import kotlinx.coroutines.launch

enum class ClockDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    ALARM("Alarm", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "nav_alarm"),
    WORLD("World", Icons.Rounded.Public, Icons.Outlined.Public, "nav_world"),
    STOPWATCH("Watch", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_stopwatch"),
    TIMER("Timer", Icons.Rounded.HourglassBottom, Icons.Outlined.HourglassBottom, "nav_timer")
}

class MainActivity : ComponentActivity() {
    private val viewModel: ClockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val customBg = if (settings.useCustomBgColor) Color(settings.customBgColorArgb) else null
            val effectiveIsDark = customBg?.let { it.luminance() < 0.45f } ?: settings.isDarkMode
            LaunchedEffect(effectiveIsDark) {
                val barStyle = if (effectiveIsDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }
            SolsticeClockTheme(
                accentColor = Color(settings.accentColorArgb),
                isDarkMode = settings.isDarkMode,
                customBackgroundColor = customBg
            ) {
                SolsticeClockApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.isAppInForeground = true
    }

    override fun onPause() {
        AlarmScheduler.isAppInForeground = false
        AlarmScheduler.stopPreview()
        super.onPause()
    }
}

@Composable
private fun SolsticeClockApp(viewModel: ClockViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()
    val deviceCity by viewModel.deviceCity.collectAsStateWithLifecycle()
    val laps by viewModel.stopwatchLaps.collectAsStateWithLifecycle()
    val savedStopwatches by viewModel.savedStopwatches.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val isRunning by viewModel.isStopwatchRunning.collectAsStateWithLifecycle()
    val elapsedMs by viewModel.stopwatchElapsedMs.collectAsStateWithLifecycle()
    val currentLapMs by viewModel.currentLapMs.collectAsStateWithLifecycle()
    val activeAlert by viewModel.activeAlert.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(ClockDestination.ALARM) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val settingsLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.setLocationTracking(true)
            viewModel.refreshDeviceLocation()
        } else {
            viewModel.setLocationTracking(false)
        }
    }

    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)
    val customBg = if (settings.useCustomBgColor) Color(settings.customBgColorArgb) else null
    val effectiveIsDark = customBg?.let { it.luminance() < 0.45f } ?: settings.isDarkMode
    val onToggleTheme: () -> Unit = {
        viewModel.updateSettings(
            settings.copy(
                isDarkMode = !effectiveIsDark,
                useCustomBgColor = false
            )
        )
    }

    if (showSettings) {
        BackHandler { showSettings = false }
    } else if (currentTab != ClockDestination.ALARM) {
        BackHandler { currentTab = ClockDestination.ALARM }
    }

    AnimatedBackdropBox(
        baseColor = MaterialTheme.colorScheme.background,
        imageUri = settings.globalBgImageUri,
        imageOpacity = settings.globalBgOpacity,
        animationKey = settings.globalBgAnimation,
        accentColor = accent,
        animationEnabled = settings.globalBgAnimationEnabled,
        modifier = Modifier.fillMaxSize()
    ) {
        if (showSettings) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    SettingsScreen(
                        settings = settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onRequestLocationTracking = { enabled ->
                            if (enabled && !viewModel.weatherRepository.hasLocationPermission()) {
                                settingsLocationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            } else {
                                viewModel.setLocationTracking(enabled)
                            }
                        },
                        onBack = { showSettings = false }
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val screenContent: @Composable (Modifier) -> Unit = { contentModifier ->
                    Crossfade(targetState = currentTab, modifier = contentModifier.fillMaxSize(), label = "tab_crossfade") { destination ->
                        when (destination) {
                            ClockDestination.ALARM -> AlarmScreen(
                                alarms = alarms,
                                nowMillis = nowMillis,
                                use24Hour = settings.use24Hour,
                                isDarkMode = effectiveIsDark,
                                defaultSoundName = settings.defaultSoundName,
                                defaultSoundUri = settings.defaultSoundUri,
                                ringWaveformEnabled = settings.ringWaveformEnabled,
                                isAlertActive = activeAlert != null,
                                onToggleAlarm = { alarm, enabled ->
                                    viewModel.toggleAlarm(alarm, enabled)
                                    if (enabled) {
                                        val msg = AlarmScheduler.formatAlarmSavedMessage(alarm, settings.use24Hour)
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onSaveAlarm = {
                                    viewModel.saveAlarm(it)
                                    val msg = AlarmScheduler.formatAlarmSavedMessage(it, settings.use24Hour)
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onDeleteAlarm = {
                                    viewModel.deleteAlarm(it)
                                    scope.launch { snackbarHostState.showSnackbar("Deleted") }
                                },
                                onSetAlarmsEnabled = { selected, enabled ->
                                    viewModel.setAlarmsEnabled(selected, enabled)
                                    val count = selected.size
                                    val msg = if (enabled) {
                                        if (count == 1) "Turned on 1 alarm" else "Turned on $count alarms"
                                    } else {
                                        if (count == 1) "Turned off 1 alarm" else "Turned off $count alarms"
                                    }
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onDeleteAlarms = { selected ->
                                    viewModel.deleteAlarms(selected)
                                    val count = selected.size
                                    val msg = if (count == 1) "Deleted 1 alarm" else "Deleted $count alarms"
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onPreviewAlert = viewModel::showAlertPreview,
                                onToggleTheme = onToggleTheme,
                                onOpenSettings = { showSettings = true }
                            )
                            ClockDestination.WORLD -> Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
                                WorldClockScreen(
                                    settings = settings,
                                    savedCities = savedCities,
                                    deviceCity = deviceCity,
                                    weatherRepository = viewModel.weatherRepository,
                                    nowMillis = nowMillis,
                                    onSaveCity = {
                                        viewModel.saveCity(it)
                                        scope.launch { snackbarHostState.showSnackbar("${it.name} pinned") }
                                    },
                                    onDeleteCity = viewModel::deleteCity,
                                    onSetLocationTracking = viewModel::setLocationTracking,
                                    onDismissLocationPrompt = viewModel::dismissLocationPrompt,
                                    onRefreshLocation = viewModel::refreshDeviceLocation,
                                    onToggleTheme = onToggleTheme,
                                    onOpenSettings = { showSettings = true }
                                )
                            }
                            ClockDestination.STOPWATCH -> Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
                                StopwatchScreen(
                                    elapsedMs = elapsedMs,
                                    currentLapMs = currentLapMs,
                                    isRunning = isRunning,
                                    laps = laps,
                                    savedSessions = savedStopwatches,
                                    isDarkMode = effectiveIsDark,
                                    onStartPause = viewModel::toggleStopwatch,
                                    onLapOrReset = viewModel::lapOrResetStopwatch,
                                    onSaveSession = { title ->
                                        viewModel.saveStopwatchSession(title)
                                        scope.launch { snackbarHostState.showSnackbar("Saved $title") }
                                    },
                                    onDeleteSession = viewModel::deleteStopwatchSession,
                                    onToggleTheme = onToggleTheme,
                                    onOpenSettings = { showSettings = true }
                                )
                            }
                            ClockDestination.TIMER -> Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
                                TimerScreen(
                                    timers = timers,
                                    nowMillis = nowMillis,
                                    isDarkMode = effectiveIsDark,
                                    defaultSoundName = settings.defaultSoundName,
                                    defaultSoundUri = settings.defaultSoundUri,
                                    ringWaveformEnabled = settings.ringWaveformEnabled,
                                    isAlertActive = activeAlert != null,
                                    onSaveTimer = {
                                        viewModel.saveTimer(it)
                                        scope.launch { snackbarHostState.showSnackbar("Timer saved") }
                                    },
                                    onStartPauseTimer = viewModel::startPauseTimer,
                                    onResetTimer = viewModel::resetTimer,
                                    onAddMinute = viewModel::addMinuteToTimer,
                                    onDeleteTimer = viewModel::deleteTimer,
                                    onStartTimers = { selected ->
                                        viewModel.startTimers(selected)
                                        val count = selected.size
                                        val msg = if (count == 1) "Started 1 timer" else "Started $count timers"
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onPauseTimers = { selected ->
                                        viewModel.pauseTimers(selected)
                                        val count = selected.size
                                        val msg = if (count == 1) "Paused 1 timer" else "Paused $count timers"
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onDeleteTimers = { selected ->
                                        viewModel.deleteTimers(selected)
                                        val count = selected.size
                                        val msg = if (count == 1) "Deleted 1 timer" else "Deleted $count timers"
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onPreviewAlert = viewModel::showAlertPreview,
                                    onToggleTheme = onToggleTheme,
                                    onOpenSettings = { showSettings = true }
                                )
                            }
                        }
                    }
                }

                if (useRail) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f), modifier = Modifier.fillMaxHeight()) {
                                ClockDestination.entries.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = dest },
                                        icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = onAccent,
                                            selectedTextColor = visAccent,
                                            indicatorColor = accent,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                            screenContent(Modifier.weight(1f))
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f), tonalElevation = 8.dp) {
                                ClockDestination.entries.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = dest },
                                        icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                                        label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = onAccent,
                                            selectedTextColor = visAccent,
                                            indicatorColor = accent,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        screenContent(Modifier.padding(innerPadding))
                    }
                }
            }
        }

        // Full-screen Dialog ensures Alarm/Timer Ring always renders ABOVE every ModalBottomSheet or Popup.
        activeAlert?.let { alert ->
            Dialog(
                onDismissRequest = { /* Require explicit Dismiss or Snooze action */ },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                )
            ) {
                RingAlertOverlay(
                    state = alert,
                    onSnooze = viewModel::snoozeAlert,
                    onDismiss = viewModel::dismissAlert
                )
            }
        }
    }
}
