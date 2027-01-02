package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavedStopwatchEntity
import com.example.data.StopwatchLapEntity
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.visibleAccentOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopwatchScreen(
    elapsedMs: Long,
    currentLapMs: Long,
    isRunning: Boolean,
    laps: List<StopwatchLapEntity>,
    savedSessions: List<SavedStopwatchEntity>,
    isDarkMode: Boolean,
    onStartPause: () -> Unit,
    onLapOrReset: () -> Unit,
    onSaveSession: (title: String) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val visAccent = visibleAccentOutline(accent)
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceMed = MaterialTheme.colorScheme.surfaceContainer
    val outlineCol = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("") }
    var showSavedSheet by remember { mutableStateOf(false) }

    val fastestLapMs = remember(laps) { if (laps.size >= 2) laps.minOfOrNull { it.lapDurationMs } else null }
    val slowestLapMs = remember(laps) { if (laps.size >= 2) laps.maxOfOrNull { it.lapDurationMs } else null }
    val lapListState = rememberLazyListState()
    val latestLapNumber = laps.firstOrNull()?.lapNumber ?: 0
    var lastSeenLapNumber by remember { mutableIntStateOf(latestLapNumber) }

    LaunchedEffect(latestLapNumber) {
        if (latestLapNumber > lastSeenLapNumber) {
            lapListState.animateScrollToItem(0)
        }
        lastSeenLapNumber = latestLapNumber
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Stopwatch", style = MaterialTheme.typography.headlineMedium, color = onSurface)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (elapsedMs > 0L) {
                    IconButton(
                        onClick = {
                            saveTitle = ""
                            showSaveDialog = true
                        },
                        modifier = Modifier.testTag("stopwatch_save_button")
                    ) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Save run", tint = visAccent)
                    }
                }
                IconButton(
                    onClick = { showSavedSheet = true },
                    modifier = Modifier.testTag("stopwatch_history_button")
                ) {
                    Icon(Icons.Outlined.History, contentDescription = "Saved runs", tint = onSurfaceVar)
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode",
                        tint = onSurfaceVar
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = onSurfaceVar)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Chronograph Dial
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val ringRadius = radius - 14.dp.toPx()

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf((if (isRunning) visAccent else CelestialCyan).copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(color = surfaceHigh, radius = ringRadius, center = center, style = Stroke(width = 6.dp.toPx()))

                for (i in 0 until 60) {
                    val angle = ((i * 6f) - 90f) * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val inner = ringRadius - (if (isMajor) 18.dp.toPx() else 11.dp.toPx())
                    val outer = ringRadius - 6.dp.toPx()
                    drawLine(
                        color = if (isMajor) onSurfaceVar.copy(alpha = 0.7f) else outlineCol,
                        start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                        end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                        strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                val sweep = ((elapsedMs % 60_000L) / 60_000f) * 360f
                drawArc(
                    brush = Brush.sweepGradient(listOf(visAccent.copy(alpha = 0.35f), visAccent, visAccent.copy(alpha = 0.55f), visAccent.copy(alpha = 0.35f))),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )

                if (laps.isNotEmpty()) {
                    val lapSweep = ((currentLapMs % 60_000L) / 60_000f) * 360f
                    val innerR = ringRadius - 24.dp.toPx()
                    drawArc(
                        color = AuroraEmerald.copy(alpha = 0.65f),
                        startAngle = -90f,
                        sweepAngle = lapSweep,
                        useCenter = false,
                        topLeft = Offset(center.x - innerR, center.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                val headAngle = (sweep - 90f) * (PI / 180.0)
                val headPos = Offset(center.x + (cos(headAngle) * ringRadius).toFloat(), center.y + (sin(headAngle) * ringRadius).toFloat())
                drawCircle(color = visAccent, radius = 7.dp.toPx(), center = headPos)
                drawCircle(color = if (isDarkMode) Color.White else surfaceMed, radius = 3.dp.toPx(), center = headPos)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val (mainText, centiText) = splitStopwatchText(elapsedMs)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            fontSize = 38.sp
                        ),
                        color = onSurface
                    )
                    Text(
                        text = ".$centiText",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontFeatureSettings = "tnum"),
                        color = visAccent,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                if (laps.isNotEmpty() || currentLapMs != elapsedMs) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "LAP ${laps.size + 1}  ${formatStopwatchMs(currentLapMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = AuroraEmerald
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Lap list
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = surfaceMed.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            if (laps.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = onSurfaceVar.copy(alpha = 0.35f), modifier = Modifier.size(34.dp))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("LAP", style = MaterialTheme.typography.labelSmall, color = onSurfaceVar)
                        Text("SPLIT", style = MaterialTheme.typography.labelSmall, color = onSurfaceVar)
                        Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = onSurfaceVar)
                    }
                    HorizontalDivider(color = outlineCol.copy(alpha = 0.6f))
                    LazyColumn(
                        state = lapListState,
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxSize().testTag("stopwatch_lap_list")
                    ) {
                        items(laps, key = { it.id }) { lap ->
                            val isFastest = fastestLapMs != null && lap.lapDurationMs == fastestLapMs
                            val isSlowest = slowestLapMs != null && lap.lapDurationMs == slowestLapMs && !isFastest
                            val rowColor = when {
                                isFastest -> AuroraEmerald
                                isSlowest -> CoralPulse
                                else -> onSurface
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    lap.lapNumber.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = rowColor
                                )
                                Text(
                                    formatStopwatchMs(lap.lapDurationMs),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontFeatureSettings = "tnum"),
                                    color = rowColor
                                )
                                Text(
                                    formatStopwatchMs(lap.totalElapsedMs),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, fontFeatureSettings = "tnum"),
                                    color = onSurfaceVar
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onLapOrReset,
                enabled = elapsedMs > 0L || isRunning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = surfaceHigh,
                    contentColor = onSurface,
                    disabledContainerColor = surfaceMed,
                    disabledContentColor = onSurfaceVar.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(58.dp).testTag("stopwatch_lap_reset_button")
            ) {
                Icon(if (isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isRunning) "Lap" else "Reset")
            }

            Button(
                onClick = onStartPause,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) CoralPulse else accent,
                    contentColor = if (isRunning) Color(0xFF060A14) else onAccent
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1.3f).height(58.dp).testTag("stopwatch_start_pause_button")
            ) {
                Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text(when { isRunning -> "Pause"; elapsedMs > 0L -> "Resume"; else -> "Start" })
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save Run") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${formatStopwatchMs(elapsedMs)}  •  ${laps.size} laps",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = visAccent
                    )
                    OutlinedTextField(
                        value = saveTitle,
                        onValueChange = { saveTitle = it.take(36) },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("stopwatch_save_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSession(saveTitle.trim().ifBlank { "Run ${savedSessions.size + 1}" })
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = onSurfaceVar) }
            }
        )
    }

    if (showSavedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSavedSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth().height(420.dp).padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved (${savedSessions.size})", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { showSavedSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (savedSessions.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text("No saved runs", color = onSurfaceVar)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedSessions, key = { it.id }) { session ->
                            val dateStr = remember(session.savedAt) {
                                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(session.savedAt))
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = surfaceMed,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(session.title, style = MaterialTheme.typography.titleMedium, color = onSurface)
                                            Text(dateStr, style = MaterialTheme.typography.bodySmall, color = onSurfaceVar)
                                        }
                                        Text(
                                            formatStopwatchMs(session.totalElapsedMs),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = visAccent
                                        )
                                        IconButton(onClick = { onDeleteSession(session.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = CoralPulse, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    val parsed = session.parsedLaps()
                                    if (parsed.isNotEmpty()) {
                                        Text(
                                            text = parsed.joinToString("  •  ") { "#${it.first} ${formatStopwatchMs(it.second)}" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = AuroraEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun splitStopwatchText(ms: Long): Pair<String, String> {
    val totalCenti = ms / 10L
    val centi = (totalCenti % 100L).toInt()
    val totalSec = totalCenti / 100L
    val sec = (totalSec % 60L).toInt()
    val min = ((totalSec / 60L) % 60L).toInt()
    val hrs = (totalSec / 3600L).toInt()
    val main = if (hrs > 0) String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    else String.format(Locale.US, "%02d:%02d", min, sec)
    return main to String.format(Locale.US, "%02d", centi)
}

fun formatStopwatchMs(ms: Long): String {
    val (main, centi) = splitStopwatchText(ms)
    return "$main.$centi"
}
