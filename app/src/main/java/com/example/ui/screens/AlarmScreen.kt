package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.ui.components.BACKGROUND_ANIMATION_OPTIONS
import com.example.ui.components.HsvColorPicker
import com.example.ui.components.InlineAlarmTimeEditor
import com.example.ui.components.InlineTimeSegment
import com.example.ui.components.RingAlertState
import com.example.ui.components.normalizeAnimationKey
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.solsticeSwitchColors
import com.example.ui.theme.visibleAccentOutline
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    alarms: List<AlarmEntity>,
    nowMillis: Long,
    use24Hour: Boolean,
    isDarkMode: Boolean,
    defaultSoundName: String,
    defaultSoundUri: String,
    ringWaveformEnabled: Boolean = true,
    isAlertActive: Boolean = false,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onSetAlarmsEnabled: (List<AlarmEntity>, Boolean) -> Unit,
    onDeleteAlarms: (List<AlarmEntity>) -> Unit,
    onPreviewAlert: (RingAlertState) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val exitSelectionMode = {
        isSelectionMode = false
        selectedIds = emptySet()
        showBulkDeleteConfirm = false
    }

    LaunchedEffect(alarms) {
        val validIds = alarms.map { it.id }.toSet()
        if (validIds.isEmpty()) {
            exitSelectionMode()
        } else {
            val pruned = selectedIds.intersect(validIds)
            if (pruned.size != selectedIds.size) {
                selectedIds = pruned
            }
        }
    }

    LaunchedEffect(isAlertActive) {
        if (isAlertActive) {
            AlarmScheduler.stopPreview()
            showEditor = false
            showBulkDeleteConfirm = false
        }
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }

    val selectedAlarms = remember(alarms, selectedIds) {
        alarms.filter { it.id in selectedIds }
    }
    val allSelected = alarms.isNotEmpty() && selectedIds.size == alarms.size

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val nextAlarmPair = remember(alarms, nowMillis / 15_000L) {
        alarms.filter { it.enabled }
            .map { it to AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
            .minByOrNull { it.second }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero") {
                AlarmHeroHeader(
                    nowMillis = nowMillis,
                    use24Hour = use24Hour,
                    isDarkMode = isDarkMode,
                    nextAlarm = nextAlarmPair?.first,
                    nextTriggerMillis = nextAlarmPair?.second,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings
                )
            }

            if (alarms.isNotEmpty()) {
                item(key = "alarms_toolbar") {
                    if (isSelectionMode) {
                        AlarmSelectionToolbar(
                            selectedCount = selectedIds.size,
                            allSelected = allSelected,
                            onClose = exitSelectionMode,
                            onToggleSelectAll = {
                                selectedIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    alarms.map { it.id }.toSet()
                                }
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.alarms_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    isSelectionMode = true
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.testTag("alarm_select_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = null,
                                    tint = visAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.alarms_select),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = visAccent
                                )
                            }
                        }
                    }
                }
            }

            if (alarms.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.AlarmOff, contentDescription = null, tint = visAccent, modifier = Modifier.size(44.dp))
                            Text("No Alarms", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            } else {
                items(items = alarms, key = { it.id }) { alarm ->
                    val isSelected = alarm.id in selectedIds
                    AlarmCard(
                        alarm = alarm,
                        nowMillis = nowMillis,
                        use24Hour = use24Hour,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onToggle = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onToggleAlarm(alarm, enabled)
                        },
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) {
                                    selectedIds - alarm.id
                                } else {
                                    selectedIds + alarm.id
                                }
                            } else {
                                editingAlarm = alarm
                                showEditor = true
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedIds = setOf(alarm.id)
                            } else {
                                selectedIds = if (isSelected) {
                                    selectedIds - alarm.id
                                } else {
                                    selectedIds + alarm.id
                                }
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(96.dp)) }
        }

        AnimatedVisibility(
            visible = !isSelectionMode,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    editingAlarm = AlarmEntity(
                        hour = 7,
                        minute = 0,
                        soundName = defaultSoundName,
                        soundUri = defaultSoundUri,
                        enabled = true
                    )
                    showEditor = true
                },
                containerColor = accent,
                contentColor = onAccent,
                shape = CircleShape,
                modifier = Modifier
                    .size(60.dp)
                    .testTag("add_alarm_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add alarm", modifier = Modifier.size(28.dp))
            }
        }

        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            AlarmBulkActionBar(
                enabled = selectedAlarms.isNotEmpty(),
                onTurnOn = {
                    requestNotifPermissionIfNeeded()
                    onSetAlarmsEnabled(selectedAlarms, true)
                    exitSelectionMode()
                },
                onTurnOff = {
                    onSetAlarmsEnabled(selectedAlarms, false)
                    exitSelectionMode()
                },
                onDelete = {
                    showBulkDeleteConfirm = true
                }
            )
        }
    }

    if (showBulkDeleteConfirm && selectedAlarms.isNotEmpty()) {
        val count = selectedAlarms.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = if (count == 1) {
                        stringResource(R.string.alarms_delete_confirm_title_single)
                    } else {
                        stringResource(R.string.alarms_delete_confirm_title, count)
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.alarms_delete_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAlarms(selectedAlarms)
                        exitSelectionMode()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralPulse,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("alarm_delete_confirm_button")
                ) {
                    Text(stringResource(R.string.alarms_delete))
                }
            }
        )
    }

    if (showEditor && editingAlarm != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                AlarmScheduler.stopPreview()
                showEditor = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AlarmEditorContent(
                initialAlarm = editingAlarm!!,
                use24Hour = use24Hour,
                onCancel = {
                    AlarmScheduler.stopPreview()
                    showEditor = false
                },
                onSave = { updated ->
                    AlarmScheduler.stopPreview()
                    requestNotifPermissionIfNeeded()
                    onSaveAlarm(updated)
                    showEditor = false
                },
                onDelete = { toDelete ->
                    AlarmScheduler.stopPreview()
                    onDeleteAlarm(toDelete)
                    showEditor = false
                },
                onPreview = { draft ->
                    AlarmScheduler.stopPreview()
                    val (t, ap) = AlarmScheduler.formatTimeParts(draft.hour, draft.minute, use24Hour)
                    onPreviewAlert(
                        RingAlertState(
                            title = draft.label.ifBlank { "Alarm" },
                            displayTime = if (ap.isBlank()) t else "$t $ap",
                            isTimer = false,
                            bgColorArgb = draft.bgColorArgb,
                            bgImageUri = draft.bgImageUri,
                            bgAnimation = draft.bgAnimation,
                            snoozeMinutes = draft.snoozeMinutes,
                            snoozeRemainingLabel = "Snooze: ${AlarmScheduler.formatSnoozeCount(draft.snoozeMaxCount)}",
                            soundName = draft.soundName,
                            soundUri = draft.soundUri,
                            waveformEnabled = ringWaveformEnabled
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun AlarmHeroHeader(
    nowMillis: Long,
    use24Hour: Boolean,
    isDarkMode: Boolean,
    nextAlarm: AlarmEntity?,
    nextTriggerMillis: Long?,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val accent = LocalSolsticeAccent.current
    val visAccent = visibleAccentOutline(accent)
    val pattern = if (use24Hour) "HH:mm" else "h:mm"
    val timeText = remember(nowMillis / 1000L, pattern) {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val amPmText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    val heroGradient = if (isDarkMode) {
        listOf(Color(0xFF152038).copy(alpha = 0.88f), Color(0xFF0A1120).copy(alpha = 0.92f))
    } else {
        listOf(Color(0xFFFFFFFF).copy(alpha = 0.95f), Color(0xFFE6EEF9).copy(alpha = 0.94f))
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(heroGradient))
                .padding(20.dp)
        ) {
            Canvas(modifier = Modifier.align(Alignment.BottomEnd).size(96.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(visAccent.copy(alpha = 0.22f), Color.Transparent)),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.72f, size.height * 0.72f)
                )
                drawArc(
                    color = visAccent.copy(alpha = 0.35f),
                    startAngle = 160f,
                    sweepAngle = 210f,
                    useCenter = false,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Row(modifier = Modifier.align(Alignment.TopEnd)) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(dateText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!use24Hour) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = amPmText,
                            style = MaterialTheme.typography.titleLarge,
                            color = visAccent,
                            modifier = Modifier.padding(bottom = 11.dp)
                        )
                    }
                }

                if (nextAlarm != null && nextTriggerMillis != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = visAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = AlarmScheduler.formatCountdown(nextTriggerMillis, nowMillis),
                            style = MaterialTheme.typography.titleSmall,
                            color = visAccent
                        )
                    }
                } else {
                    Text("No active alarms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AlarmSelectionToolbar(
    selectedCount: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, visAccent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("alarm_selection_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.alarms_exit_selection),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.alarms_selected_count, selectedCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(
                onClick = onToggleSelectAll,
                modifier = Modifier.testTag("alarm_select_all_button")
            ) {
                Text(
                    text = stringResource(
                        if (allSelected) R.string.alarms_clear_selection else R.string.alarms_select_all
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = visAccent
                )
            }
        }
    }
}

@Composable
private fun AlarmBulkActionBar(
    enabled: Boolean,
    onTurnOn: () -> Unit,
    onTurnOff: () -> Unit,
    onDelete: () -> Unit
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.98f),
            tonalElevation = 10.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .border(1.dp, visAccent.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BulkActionButton(
                    icon = Icons.Outlined.AlarmOn,
                    label = stringResource(R.string.alarms_turn_on),
                    tint = AuroraEmerald,
                    enabled = enabled,
                    onClick = onTurnOn,
                    modifier = Modifier.weight(1f).testTag("alarm_bulk_on_button")
                )
                BulkActionButton(
                    icon = Icons.Outlined.AlarmOff,
                    label = stringResource(R.string.alarms_turn_off),
                    tint = MaterialTheme.colorScheme.onSurface,
                    enabled = enabled,
                    onClick = onTurnOff,
                    modifier = Modifier.weight(1f).testTag("alarm_bulk_off_button")
                )
                BulkActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.alarms_delete),
                    tint = CoralPulse,
                    enabled = enabled,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).testTag("alarm_bulk_delete_button")
                )
            }
        }
    }
}

@Composable
private fun BulkActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier.height(56.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    nowMillis: Long,
    use24Hour: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)
    val (timeStr, amPm) = AlarmScheduler.formatTimeParts(alarm.hour, alarm.minute, use24Hour)
    val contentAlpha = if (alarm.enabled || isSelected) 1f else 0.52f
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> visAccent
            alarm.enabled -> visAccent.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "alarm_border"
    )
    val cardColor by animateColorAsState(
        targetValue = when {
            isSelected -> visAccent.copy(alpha = 0.16f)
            alarm.enabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
            else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
        },
        label = "alarm_bg"
    )
    val dayInitials = listOf("S", "M", "T", "W", "T", "F", "S")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("alarm_card_${alarm.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(visible = isSelectionMode) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(end = 14.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) accent else Color.Transparent)
                            .border(
                                width = if (isSelected) 0.dp else 2.dp,
                                color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).alpha(contentAlpha)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (amPm.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = amPm,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (alarm.enabled) visAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }
                    if (alarm.label.isNotBlank()) {
                        Text(alarm.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                    }
                }

                if (!isSelectionMode) {
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = onToggle,
                        colors = solsticeSwitchColors(),
                        modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().alpha(contentAlpha),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (alarm.repeatDaysMask == 0 && alarm.targetDateYmd > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (alarm.enabled) visAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (alarm.enabled) visAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = if (alarm.enabled) visAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = AlarmScheduler.formatYmdShort(alarm.targetDateYmd, nowMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alarm.enabled) visAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        dayInitials.forEachIndexed { idx, letter ->
                            val active = alarm.isDayEnabled(idx)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (active && alarm.enabled) visAccent.copy(alpha = 0.2f) else Color.Transparent)
                                    .border(1.dp, if (active) (if (alarm.enabled) visAccent else MaterialTheme.colorScheme.onSurfaceVariant) else MaterialTheme.colorScheme.outline, CircleShape)
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) (if (alarm.enabled) visAccent else MaterialTheme.colorScheme.onSurfaceVariant) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${alarm.snoozeMinutes}m × ${AlarmScheduler.formatSnoozeCount(alarm.snoozeMaxCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (alarm.enabled) {
                        val nextMs = AlarmScheduler.computeNextTriggerMillis(alarm, nowMillis)
                        Text(
                            text = AlarmScheduler.formatCountdown(nextMs, nowMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraEmerald
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorContent(
    initialAlarm: AlarmEntity,
    use24Hour: Boolean,
    onCancel: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: (AlarmEntity) -> Unit,
    onPreview: (AlarmEntity) -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        onDispose { AlarmScheduler.stopPreview() }
    }
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    var hour24 by remember(initialAlarm) { mutableIntStateOf(initialAlarm.hour.coerceIn(0, 23)) }
    var minute by remember(initialAlarm) { mutableIntStateOf(initialAlarm.minute) }
    val isPm = hour24 >= 12
    val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
    var label by remember(initialAlarm) { mutableStateOf(initialAlarm.label) }
    var repeatMask by remember(initialAlarm) { mutableIntStateOf(initialAlarm.repeatDaysMask) }
    var targetDateYmd by remember(initialAlarm) { mutableIntStateOf(initialAlarm.targetDateYmd) }
    var showDatePicker by remember { mutableStateOf(false) }
    var inlineEditFocus by remember { mutableStateOf<InlineTimeSegment?>(null) }
    var vibrate by remember(initialAlarm) { mutableStateOf(initialAlarm.vibrate) }
    var snoozeMin by remember(initialAlarm) { mutableIntStateOf(initialAlarm.snoozeMinutes) }
    var snoozeMax by remember(initialAlarm) { mutableIntStateOf(initialAlarm.snoozeMaxCount) }
    var soundName by remember(initialAlarm) { mutableStateOf(initialAlarm.soundName) }
    var soundUri by remember(initialAlarm) { mutableStateOf(initialAlarm.soundUri) }
    var useCustomBgColor by remember(initialAlarm) { mutableStateOf(initialAlarm.bgColorArgb != 0L) }
    var bgColorArgb by remember(initialAlarm) {
        mutableLongStateOf(
            if (initialAlarm.bgColorArgb != 0L) initialAlarm.bgColorArgb
            else accent.toArgb().toLong() and 0xFFFFFFFFL
        )
    }
    var bgImageUri by remember(initialAlarm) { mutableStateOf(initialAlarm.bgImageUri) }
    var bgAnimation by remember(initialAlarm) { mutableStateOf(initialAlarm.bgAnimation) }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            bgImageUri = uri.toString()
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            soundUri = uri.toString()
            soundName = "Custom"
            AlarmScheduler.previewTone(context, "Custom", uri.toString())
        }
    }

    fun buildDraft(): AlarmEntity {
        val normalizedDate = AlarmScheduler.normalizeTargetDateForSave(
            hour24 = hour24.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            repeatDaysMask = repeatMask,
            targetDateYmd = targetDateYmd
        )
        return initialAlarm.copy(
            hour = hour24.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = label.trim(),
            enabled = true,
            repeatDaysMask = repeatMask,
            targetDateYmd = normalizedDate,
            vibrate = vibrate,
            snoozeMinutes = snoozeMin,
            snoozeMaxCount = snoozeMax,
            soundName = soundName,
            soundUri = soundUri,
            bgColorArgb = if (useCustomBgColor) bgColorArgb else 0L,
            bgImageUri = bgImageUri,
            bgAnimation = bgAnimation
        )
    }

    val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")
    val dateSummary = remember(hour24, minute, repeatMask, targetDateYmd) {
        AlarmScheduler.formatAlarmDateSummary(hour24, minute, repeatMask, targetDateYmd)
    }
    val editorCountdown = remember(hour24, minute, repeatMask, targetDateYmd) {
        AlarmScheduler.formatAlarmEditorCountdown(hour24, minute, repeatMask, targetDateYmd)
    }

    val amPmButtons: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("alarm_ampm_picker")) {
            listOf(false to "AM", true to "PM").forEach { (pmVal, txt) ->
                val selected = isPm == pmVal
                Surface(
                    onClick = {
                        hour24 = when {
                            !pmVal && hour12 == 12 -> 0
                            pmVal && hour12 == 12 -> 12
                            pmVal -> hour12 + 12
                            else -> hour12
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.minimumInteractiveComponentSize().width(58.dp).height(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(txt, style = MaterialTheme.typography.titleSmall, color = if (selected) onAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(if (initialAlarm.id == 0L) "New Alarm" else "Edit Alarm", style = MaterialTheme.typography.titleLarge)
            Row {
                IconButton(onClick = {
                    inlineEditFocus = null
                    onPreview(buildDraft())
                }, modifier = Modifier.testTag("alarm_preview_button")) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Preview", tint = visAccent)
                }
                if (initialAlarm.id != 0L) {
                    IconButton(onClick = { onDelete(initialAlarm) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = CoralPulse)
                    }
                }
            }
        }

        // Scroll Wheel Picker <-> Inline Auto-Advancing Number Keypad Editor
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (inlineEditFocus != null) 1.5.dp else 1.dp,
                    color = if (inlineEditFocus != null) visAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            if (inlineEditFocus != null) {
                InlineAlarmTimeEditor(
                    hourValue = if (use24Hour) hour24 else hour12,
                    hourRange = if (use24Hour) 0..23 else 1..12,
                    minuteValue = minute,
                    initialFocus = inlineEditFocus!!,
                    onHourChanged = { typedHour ->
                        hour24 = if (use24Hour) {
                            typedHour.coerceIn(0, 23)
                        } else {
                            val clamped12 = typedHour.coerceIn(1, 12)
                            when {
                                !isPm && clamped12 == 12 -> 0
                                isPm && clamped12 == 12 -> 12
                                isPm -> clamped12 + 12
                                else -> clamped12
                            }
                        }
                    },
                    onMinuteChanged = { typedMin ->
                        minute = typedMin.coerceIn(0, 59)
                    },
                    onDone = { inlineEditFocus = null },
                    trailingContent = if (!use24Hour) amPmButtons else null
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (use24Hour) {
                        WheelNumberPicker(
                            values = (0..23).toList(),
                            selectedValue = hour24,
                            formatter = { it.toString().padStart(2, '0') },
                            onValueSelected = { hour24 = it },
                            onCenterTap = { inlineEditFocus = InlineTimeSegment.HOUR },
                            modifier = Modifier.weight(1f).testTag("alarm_hour_picker_24")
                        )
                    } else {
                        WheelNumberPicker(
                            values = (1..12).toList(),
                            selectedValue = hour12,
                            formatter = { it.toString().padStart(2, '0') },
                            onValueSelected = { picked12 ->
                                hour24 = when {
                                    !isPm && picked12 == 12 -> 0
                                    isPm && picked12 == 12 -> 12
                                    isPm -> picked12 + 12
                                    else -> picked12
                                }
                            },
                            onCenterTap = { inlineEditFocus = InlineTimeSegment.HOUR },
                            modifier = Modifier.weight(1f).testTag("alarm_hour_picker_12")
                        )
                    }
                    Text(":", style = MaterialTheme.typography.displayMedium.copy(fontFamily = OutfitFamily), color = visAccent)
                    WheelNumberPicker(
                        values = (0..59).toList(),
                        selectedValue = minute,
                        formatter = { it.toString().padStart(2, '0') },
                        onValueSelected = { minute = it },
                        onCenterTap = { inlineEditFocus = InlineTimeSegment.MINUTE },
                        modifier = Modifier.weight(1f).testTag("alarm_minute_picker")
                    )
                    if (!use24Hour) {
                        Spacer(Modifier.width(10.dp))
                        amPmButtons()
                    }
                }
            }
        }

        // Date Summary + Calendar Date Picker Button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dateSummary,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (targetDateYmd > 0 && repeatMask == 0) visAccent else MaterialTheme.colorScheme.onSurface
                        )
                        if (editorCountdown != null) {
                            Text(
                                text = editorCountdown,
                                style = MaterialTheme.typography.labelMedium,
                                color = AuroraEmerald,
                                modifier = Modifier.testTag("alarm_editor_countdown")
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (targetDateYmd > 0 && repeatMask == 0) {
                            IconButton(
                                onClick = { targetDateYmd = 0 },
                                modifier = Modifier.testTag("alarm_clear_date_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear selected date",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.testTag("alarm_calendar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick alarm date",
                                tint = visAccent
                            )
                        }
                    }
                }

                // Repeat Days
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    dayLabels.forEachIndexed { idx, letter ->
                        val bit = 1 shl idx
                        val selected = (repeatMask and bit) != 0
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (selected) accent else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, if (selected) visAccent else MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable {
                                    targetDateYmd = 0
                                    repeatMask = repeatMask xor bit
                                }
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) onAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (showDatePicker) {
            val todayUtc = remember { AlarmScheduler.todayUtcStartMillis() }
            val initialUtc = remember(targetDateYmd, todayUtc) {
                if (targetDateYmd > 0) {
                    maxOf(AlarmScheduler.ymdToUtcMillis(targetDateYmd), todayUtc)
                } else {
                    todayUtc
                }
            }
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = initialUtc,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        return utcTimeMillis >= todayUtc
                    }
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val selected = datePickerState.selectedDateMillis
                            if (selected != null) {
                                targetDateYmd = AlarmScheduler.utcMillisToYmd(selected)
                                repeatMask = 0
                            }
                            showDatePicker = false
                        },
                        modifier = Modifier.testTag("alarm_date_picker_done")
                    ) {
                        Text("Done", color = visAccent, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                DatePicker(
                    state = datePickerState,
                    colors = DatePickerDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedDayContainerColor = accent,
                        selectedDayContentColor = onAccent,
                        todayContentColor = visAccent,
                        todayDateBorderColor = visAccent
                    )
                )
            }
        }

        OutlinedTextField(
            value = label,
            onValueChange = { label = it.take(36) },
            label = { Text("Label") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = visAccent, unfocusedBorderColor = MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().testTag("alarm_label_input")
        )

        // Custom Snooze Interval (1..60 min)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null, tint = visAccent, modifier = Modifier.size(18.dp))
                        Text("Snooze Interval", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (snoozeMin > 1) snoozeMin-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text("${snoozeMin}m", style = MaterialTheme.typography.titleMedium, color = visAccent)
                        IconButton(onClick = { if (snoozeMin < 60) snoozeMin++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AlarmScheduler.QUICK_SNOOZE_MINUTES) { m ->
                        FilterChip(
                            selected = snoozeMin == m,
                            onClick = { snoozeMin = m },
                            label = { Text("${m}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = visAccent.copy(alpha = 0.24f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                // Snooze Repeat Count: 1..10 or Forever (-1)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Snooze Limit", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = AlarmScheduler.formatSnoozeCount(snoozeMax),
                        style = MaterialTheme.typography.titleMedium,
                        color = visAccent
                    )
                }
                val sliderPos = if (snoozeMax < 0) 11f else snoozeMax.toFloat()
                Slider(
                    value = sliderPos,
                    onValueChange = { v ->
                        val i = v.toInt().coerceIn(1, 11)
                        snoozeMax = if (i == 11) -1 else i
                    },
                    valueRange = 1f..11f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = visAccent, activeTrackColor = visAccent),
                    modifier = Modifier.testTag("alarm_snooze_limit_slider")
                )
            }
        }

        // Sound
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AlarmScheduler.AVAILABLE_SOUNDS) { s ->
                FilterChip(
                    selected = soundName == s && soundUri.isBlank(),
                    onClick = {
                        soundName = s
                        soundUri = ""
                        AlarmScheduler.previewTone(context, s, "")
                    },
                    label = { Text(s) }
                )
            }
            item {
                FilterChip(
                    selected = soundUri.isNotBlank(),
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    leadingIcon = { Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (soundUri.isBlank()) "File" else "Custom") }
                )
            }
        }

        // Per-Alarm Ring Background (Full HSV Color Picker + Image + Animation)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ring Background", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom Color", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = useCustomBgColor,
                        onCheckedChange = { on ->
                            useCustomBgColor = on
                            if (on && bgColorArgb == 0L) {
                                bgColorArgb = accent.toArgb().toLong() and 0xFFFFFFFFL
                            }
                        },
                        colors = solsticeSwitchColors(),
                        modifier = Modifier.testTag("alarm_bg_custom_color_toggle")
                    )
                }
                if (useCustomBgColor) {
                    HsvColorPicker(
                        selectedColorArgb = bgColorArgb,
                        onColorSelected = { bgColorArgb = it },
                        modifier = Modifier.testTag("alarm_bg_color_picker")
                    )
                }
                val safeBgImageUri = remember(context, bgImageUri) {
                    AlarmScheduler.parseSafeLocalMediaUri(context, bgImageUri)
                }
                if (safeBgImageUri != null) {
                    Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(12.dp))) {
                        AsyncImage(model = safeBgImageUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        IconButton(
                            onClick = { bgImageUri = "" },
                            modifier = Modifier.align(Alignment.TopEnd).background(Color(0x99000000), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                OutlinedButton(
                    onClick = { bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (bgImageUri.isBlank()) "Pick Image" else "Change Image")
                }
                val normalizedAnim = normalizeAnimationKey(bgAnimation)
                val animEnabled = normalizedAnim != "none"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Animation", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = animEnabled,
                        onCheckedChange = { on ->
                            bgAnimation = if (on) {
                                if (normalizedAnim == "none") "aurora" else normalizedAnim
                            } else {
                                "none"
                            }
                        },
                        colors = solsticeSwitchColors(),
                        modifier = Modifier.testTag("alarm_bg_animation_toggle")
                    )
                }
                if (animEnabled) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BACKGROUND_ANIMATION_OPTIONS) { (k, lbl) ->
                            FilterChip(
                                selected = normalizedAnim == k,
                                onClick = { bgAnimation = k },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = visAccent.copy(alpha = 0.24f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }

        // Vibration
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Vibration, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(18.dp))
                Text("Vibration", style = MaterialTheme.typography.titleSmall)
            }
            Switch(
                checked = vibrate,
                onCheckedChange = { vibrate = it },
                colors = solsticeSwitchColors()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f).height(52.dp)) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { onSave(buildDraft()) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1.4f).height(52.dp).testTag("alarm_save_button")
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun WheelNumberPicker(
    values: List<Int>,
    selectedValue: Int,
    formatter: (Int) -> String,
    onValueSelected: (Int) -> Unit,
    onCenterTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)
    val itemHeight = 48.dp
    val initialIndex = values.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val centerIndex by remember { derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, values.lastIndex) } }

    LaunchedEffect(selectedValue, values) {
        val targetIndex = values.indexOf(selectedValue)
        if (targetIndex >= 0 && !listState.isScrollInProgress && listState.firstVisibleItemIndex != targetIndex) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            val target = listState.firstVisibleItemIndex + if (listState.firstVisibleItemScrollOffset > 28) 1 else 0
            val clamped = target.coerceIn(0, values.lastIndex)
            if (values[clamped] != selectedValue) onValueSelected(values[clamped])
        }
    }

    Box(modifier = modifier.height(itemHeight * 3), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(visAccent.copy(alpha = 0.14f))
                .border(1.dp, visAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
        )
        LazyColumn(
            state = listState,
            flingBehavior = snapBehavior,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            items(values.size) { index ->
                val value = values[index]
                val isCentered = index == centerIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable {
                            if (isCentered) {
                                onCenterTap()
                            } else {
                                onValueSelected(value)
                                scope.launch { listState.animateScrollToItem(index) }
                            }
                        }
                ) {
                    Text(
                        text = formatter(value),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = OutfitFamily,
                            fontWeight = if (isCentered) FontWeight.SemiBold else FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isCentered) visAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}
