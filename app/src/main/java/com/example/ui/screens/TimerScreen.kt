package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import coil.compose.AsyncImage
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.data.TimerEntity
import com.example.ui.components.BACKGROUND_ANIMATION_OPTIONS
import com.example.ui.components.HsvColorPicker
import com.example.ui.components.InlineTimeSegment
import com.example.ui.components.InlineTimerDurationEditor
import com.example.ui.components.RingAlertState
import com.example.ui.components.normalizeAnimationKey
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.solsticeSwitchColors
import com.example.ui.theme.visibleAccentOutline
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    timers: List<TimerEntity>,
    nowMillis: Long,
    isDarkMode: Boolean,
    defaultSoundName: String,
    defaultSoundUri: String,
    ringWaveformEnabled: Boolean = true,
    isAlertActive: Boolean = false,
    onSaveTimer: (TimerEntity) -> Unit,
    onStartPauseTimer: (TimerEntity) -> Unit,
    onResetTimer: (TimerEntity) -> Unit,
    onAddMinute: (TimerEntity) -> Unit,
    onDeleteTimer: (Long) -> Unit,
    onStartTimers: (List<TimerEntity>) -> Unit,
    onPauseTimers: (List<TimerEntity>) -> Unit,
    onDeleteTimers: (List<TimerEntity>) -> Unit,
    onPreviewAlert: (RingAlertState) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    var showEditor by remember { mutableStateOf(false) }
    var editingTimer by remember { mutableStateOf<TimerEntity?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val exitSelectionMode = {
        isSelectionMode = false
        selectedIds = emptySet()
        showBulkDeleteConfirm = false
    }

    LaunchedEffect(timers) {
        val validIds = timers.map { it.id }.toSet()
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

    val selectedTimers = remember(timers, selectedIds) {
        timers.filter { it.id in selectedIds }
    }
    val allSelected = timers.isNotEmpty() && selectedIds.size == timers.size

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "timer_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Timer", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Row {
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
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (timers.isNotEmpty()) {
                item(key = "timers_toolbar") {
                    if (isSelectionMode) {
                        TimerSelectionToolbar(
                            selectedCount = selectedIds.size,
                            allSelected = allSelected,
                            onClose = exitSelectionMode,
                            onToggleSelectAll = {
                                selectedIds = if (allSelected) {
                                    emptySet()
                                } else {
                                    timers.map { it.id }.toSet()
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
                                text = stringResource(R.string.timers_section_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    isSelectionMode = true
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.testTag("timer_select_mode_button")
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

            if (timers.isEmpty()) {
                item(key = "timer_empty") {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Timer, contentDescription = null, tint = visAccent, modifier = Modifier.size(44.dp))
                            Text("No Timers", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            } else {
                items(items = timers, key = { it.id }) { timer ->
                    val isSelected = timer.id in selectedIds
                    TimerCard(
                        timer = timer,
                        nowMillis = nowMillis,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onStartPause = { onStartPauseTimer(timer) },
                        onReset = { onResetTimer(timer) },
                        onAddMinute = { onAddMinute(timer) },
                        onEdit = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) {
                                    selectedIds - timer.id
                                } else {
                                    selectedIds + timer.id
                                }
                            } else {
                                editingTimer = timer
                                showEditor = true
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedIds = setOf(timer.id)
                            } else {
                                selectedIds = if (isSelected) {
                                    selectedIds - timer.id
                                } else {
                                    selectedIds + timer.id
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
                    editingTimer = TimerEntity(
                        label = "",
                        durationMs = 5 * 60_000L,
                        remainingMs = 5 * 60_000L,
                        soundName = defaultSoundName,
                        soundUri = defaultSoundUri,
                        isSavedPreset = true
                    )
                    showEditor = true
                },
                containerColor = accent,
                contentColor = onAccent,
                shape = CircleShape,
                modifier = Modifier
                    .size(60.dp)
                    .testTag("add_timer_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add timer", modifier = Modifier.size(28.dp))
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
            TimerBulkActionBar(
                enabled = selectedTimers.isNotEmpty(),
                onStart = {
                    onStartTimers(selectedTimers)
                    exitSelectionMode()
                },
                onPause = {
                    onPauseTimers(selectedTimers)
                    exitSelectionMode()
                },
                onDelete = {
                    showBulkDeleteConfirm = true
                }
            )
        }
    }

    if (showBulkDeleteConfirm && selectedTimers.isNotEmpty()) {
        val count = selectedTimers.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = if (count == 1) {
                        stringResource(R.string.timers_delete_confirm_title_single)
                    } else {
                        stringResource(R.string.timers_delete_confirm_title, count)
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.timers_delete_confirm_body),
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
                        onDeleteTimers(selectedTimers)
                        exitSelectionMode()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralPulse,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("timer_delete_confirm_button")
                ) {
                    Text(stringResource(R.string.alarms_delete))
                }
            }
        )
    }

    if (showEditor && editingTimer != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                AlarmScheduler.stopPreview()
                showEditor = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TimerEditorContent(
                initial = editingTimer!!,
                onCancel = {
                    AlarmScheduler.stopPreview()
                    showEditor = false
                },
                onSave = { updated ->
                    AlarmScheduler.stopPreview()
                    onSaveTimer(updated)
                    showEditor = false
                },
                onDelete = { id ->
                    AlarmScheduler.stopPreview()
                    onDeleteTimer(id)
                    showEditor = false
                },
                onPreview = { draft ->
                    AlarmScheduler.stopPreview()
                    onPreviewAlert(
                        RingAlertState(
                            title = draft.label.ifBlank { "Time's Up" },
                            displayTime = "00:00",
                            isTimer = true,
                            bgColorArgb = draft.bgColorArgb,
                            bgImageUri = draft.bgImageUri,
                            bgAnimation = draft.bgAnimation,
                            soundName = draft.soundName,
                            soundUri = draft.soundUri,
                            waveformEnabled = ringWaveformEnabled,
                            durationLabel = AlarmScheduler.formatDurationCompact(draft.durationMs)
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun TimerSelectionToolbar(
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
                    modifier = Modifier.testTag("timer_selection_close_button")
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
                modifier = Modifier.testTag("timer_select_all_button")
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
private fun TimerBulkActionBar(
    enabled: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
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
                TimerBulkActionButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = stringResource(R.string.timers_start),
                    tint = AuroraEmerald,
                    enabled = enabled,
                    onClick = onStart,
                    modifier = Modifier.weight(1f).testTag("timer_bulk_start_button")
                )
                TimerBulkActionButton(
                    icon = Icons.Rounded.Pause,
                    label = stringResource(R.string.timers_pause),
                    tint = MaterialTheme.colorScheme.onSurface,
                    enabled = enabled,
                    onClick = onPause,
                    modifier = Modifier.weight(1f).testTag("timer_bulk_pause_button")
                )
                TimerBulkActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.alarms_delete),
                    tint = CoralPulse,
                    enabled = enabled,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).testTag("timer_bulk_delete_button")
                )
            }
        }
    }
}

@Composable
private fun TimerBulkActionButton(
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
private fun TimerCard(
    timer: TimerEntity,
    nowMillis: Long,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onAddMinute: () -> Unit,
    onEdit: () -> Unit,
    onLongClick: () -> Unit
) {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    val liveRemaining = if (timer.isRunning && timer.endAtEpochMs > 0L) {
        (timer.endAtEpochMs - nowMillis).coerceAtLeast(0L)
    } else {
        timer.remainingMs.coerceAtLeast(0L)
    }
    val progress = if (timer.durationMs > 0L) {
        (liveRemaining.toFloat() / timer.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> visAccent
            timer.isRunning -> visAccent.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "timer_border"
    )
    val cardColor by animateColorAsState(
        targetValue = when {
            isSelected -> visAccent.copy(alpha = 0.16f)
            timer.isRunning -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
            else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
        },
        label = "timer_bg"
    )

    val outlineCol = MaterialTheme.colorScheme.outline
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onEdit,
                onLongClick = onLongClick
            )
            .testTag("timer_card_${timer.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = isSelectionMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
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

            // Circular progress dial
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(66.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    drawCircle(color = outlineCol, style = Stroke(width = stroke))
                    drawArc(
                        color = if (timer.isRunning) visAccent else AuroraEmerald,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                val swatchColor = if (timer.bgColorArgb == 0L) LocalSolsticeAccent.current else Color(timer.bgColorArgb)
                val badgeTint = if (swatchColor == Color.Black || swatchColor == Color.White) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    swatchColor
                }
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formatTimerMs(liveRemaining),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (timer.label.isNotBlank()) {
                        Text(timer.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                    }
                    Text(timer.soundName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!isSelectionMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (timer.isRunning) {
                        IconButton(onClick = onAddMinute) {
                            Text("+1m", style = MaterialTheme.typography.labelSmall, color = visAccent)
                        }
                    } else if (liveRemaining < timer.durationMs) {
                        IconButton(onClick = onReset) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        onClick = onStartPause,
                        shape = CircleShape,
                        color = if (timer.isRunning) CoralPulse else accent,
                        modifier = Modifier.size(48.dp).testTag("timer_play_${timer.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (timer.isRunning) "Pause" else "Start",
                                tint = if (timer.isRunning) Color(0xFF060A14) else onAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerEditorContent(
    initial: TimerEntity,
    onCancel: () -> Unit,
    onSave: (TimerEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onPreview: (TimerEntity) -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        onDispose { AlarmScheduler.stopPreview() }
    }
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)

    val initSec = (initial.durationMs / 1000L).toInt().coerceAtLeast(1)
    var hours by remember(initial) { mutableIntStateOf(initSec / 3600) }
    var minutes by remember(initial) { mutableIntStateOf((initSec % 3600) / 60) }
    var seconds by remember(initial) { mutableIntStateOf(initSec % 60) }
    var label by remember(initial) { mutableStateOf(initial.label) }
    var inlineEditFocus by remember { mutableStateOf<InlineTimeSegment?>(null) }
    var soundName by remember(initial) { mutableStateOf(initial.soundName) }
    var soundUri by remember(initial) { mutableStateOf(initial.soundUri) }
    var useCustomBgColor by remember(initial) { mutableStateOf(initial.bgColorArgb != 0L) }
    var bgColorArgb by remember(initial) {
        mutableLongStateOf(
            if (initial.bgColorArgb != 0L) initial.bgColorArgb
            else accent.toArgb().toLong() and 0xFFFFFFFFL
        )
    }
    var bgImageUri by remember(initial) { mutableStateOf(initial.bgImageUri) }
    var bgAnimation by remember(initial) { mutableStateOf(initial.bgAnimation) }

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

    fun buildDraft(): TimerEntity {
        val durMs = ((hours * 3600L) + (minutes * 60L) + seconds).coerceAtLeast(1L) * 1000L
        return initial.copy(
            label = label.trim(),
            durationMs = durMs,
            remainingMs = durMs,
            isRunning = false,
            endAtEpochMs = 0L,
            soundName = soundName,
            soundUri = soundUri,
            bgColorArgb = if (useCustomBgColor) bgColorArgb else 0L,
            bgImageUri = bgImageUri,
            bgAnimation = bgAnimation,
            isSavedPreset = true
        )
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
            Text(if (initial.id == 0L) "New Timer" else "Edit Timer", style = MaterialTheme.typography.titleLarge)
            Row {
                IconButton(onClick = { onPreview(buildDraft()) }) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Preview", tint = visAccent)
                }
                if (initial.id != 0L) {
                    IconButton(onClick = { onDelete(initial.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = CoralPulse)
                    }
                }
            }
        }

        // H / M / S Steppers <-> Inline Auto-Advancing Number Keypad Editor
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
                InlineTimerDurationEditor(
                    hours = hours,
                    minutes = minutes,
                    seconds = seconds,
                    initialFocus = inlineEditFocus!!,
                    onHoursChanged = { hours = it.coerceIn(0, 23) },
                    onMinutesChanged = { minutes = it.coerceIn(0, 59) },
                    onSecondsChanged = { seconds = it.coerceIn(0, 59) },
                    onDone = { inlineEditFocus = null }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DurationUnitStepper(
                        unit = "HR",
                        value = hours,
                        range = 0..23,
                        onTapValue = { inlineEditFocus = InlineTimeSegment.HOUR },
                        onChange = { hours = it }
                    )
                    DurationUnitStepper(
                        unit = "MIN",
                        value = minutes,
                        range = 0..59,
                        onTapValue = { inlineEditFocus = InlineTimeSegment.MINUTE },
                        onChange = { minutes = it }
                    )
                    DurationUnitStepper(
                        unit = "SEC",
                        value = seconds,
                        range = 0..59,
                        onTapValue = { inlineEditFocus = InlineTimeSegment.SECOND },
                        onChange = { seconds = it }
                    )
                }
            }
        }

        // Quick Preset Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val presets = listOf("1m" to 60, "3m" to 180, "5m" to 300, "10m" to 600, "25m" to 1500, "1h" to 3600)
            items(presets) { (txt, totalSec) ->
                FilterChip(
                    selected = hours * 3600 + minutes * 60 + seconds == totalSec,
                    onClick = {
                        hours = totalSec / 3600
                        minutes = (totalSec % 3600) / 60
                        seconds = totalSec % 60
                    },
                    label = { Text(txt) }
                )
            }
        }

        OutlinedTextField(
            value = label,
            onValueChange = { label = it.take(30) },
            label = { Text("Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = visAccent, unfocusedBorderColor = MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        )

        // Custom Sound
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

        // Time-Up Background (Full HSV Color Picker + Image + Animation)
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Finish Background", style = MaterialTheme.typography.titleSmall)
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
                        modifier = Modifier.testTag("timer_bg_custom_color_toggle")
                    )
                }
                if (useCustomBgColor) {
                    HsvColorPicker(
                        selectedColorArgb = bgColorArgb,
                        onColorSelected = { bgColorArgb = it },
                        modifier = Modifier.testTag("timer_bg_color_picker")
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
                        modifier = Modifier.testTag("timer_bg_animation_toggle")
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

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f).height(52.dp)) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Button(
                onClick = { onSave(buildDraft()) },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1.4f).height(52.dp).testTag("timer_save_button")
            ) {
                Text("Save Timer", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DurationUnitStepper(
    unit: String,
    value: Int,
    range: IntRange,
    onTapValue: () -> Unit,
    onChange: (Int) -> Unit
) {
    val visAccent = visibleAccentOutline(LocalSolsticeAccent.current)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(onClick = { onChange(if (value >= range.last) range.first else value + 1) }) {
            Icon(Icons.Rounded.Add, contentDescription = "Add $unit", tint = MaterialTheme.colorScheme.onSurface)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(visAccent.copy(alpha = 0.12f))
                .border(1.dp, visAccent.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                .clickable { onTapValue() }
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("timer_${unit.lowercase()}_input")
        ) {
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMonoFamily, fontFeatureSettings = "tnum"),
                color = visAccent
            )
        }
        Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = { onChange(if (value <= range.first) range.last else value - 1) }) {
            Icon(Icons.Rounded.Remove, contentDescription = "Subtract $unit", tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}

fun formatTimerMs(ms: Long): String {
    val totalSec = (ms + 999L) / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
