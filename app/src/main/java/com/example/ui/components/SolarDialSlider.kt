package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.SolarAmber
import com.example.world.SolarCalculator
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * An endless 360-degree cylindrical dial viewed straight-on in a 2D plane.
 *
 * One full 360° revolution equals 24 hours; the visible front hemisphere spans ±6 hours (180°)
 * with perspective-compressed ticks (`sin`/`cos` projection), edge shading, and momentum decay.
 *
 * Dragging RIGHT rotates the wheel right and advances time forward (+h), moving the map's
 * day/night shadow LEFT. Dragging LEFT rotates the wheel left and moves time backward (-h),
 * moving the map's day/night shadow RIGHT.
 */
@Composable
fun SolarDialSlider(
    offsetHours: Double,
    nowMillis: Long,
    referenceLatitude: Double,
    referenceLongitude: Double,
    accentColor: Color,
    resetTrigger: Int,
    onOffsetChange: (Double) -> Unit,
    onResetToLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnOffsetChange by rememberUpdatedState(onOffsetChange)
    val currentOffsetHours by rememberUpdatedState(offsetHours)
    val animOffset = remember { Animatable(offsetHours.toFloat()) }
    var lastHapticHour by remember { mutableIntStateOf(offsetHours.roundToInt()) }

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    // Keep animOffset synced if parent updates offset externally
    LaunchedEffect(resetTrigger) {
        if (resetTrigger > 0) {
            animOffset.stop()
            animOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) {
                currentOnOffsetChange(value.toDouble())
            }
            lastHapticHour = 0
            currentOnOffsetChange(0.0)
        }
    }

    val subsolarNow = remember(nowMillis / 60_000L) {
        SolarCalculator.getSubsolarPoint(nowMillis)
    }

    // Track whether user dragged; snap visual state back cleanly when idle
    val displayedOffset = offsetHours

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.55f),
                        surfaceColor.copy(alpha = 0.92f),
                        surfaceColor.copy(alpha = 0.55f)
                    )
                )
            )
            .border(1.dp, outlineColor.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
            .semantics {
                contentDescription = "Endless 360-degree solar preview dial"
                stateDescription = formatSolarOffsetShort(displayedOffset)
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        onResetToLive()
                    }
                )
            }
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch {
                            animOffset.stop()
                            animOffset.snapTo(currentOffsetHours.toFloat())
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val radius = (w * 0.44f).coerceAtLeast(60f)
                        // Arc-length mapping: dragPx maps to angle on front of cylinder (12h == π rad)
                        val deltaHours = (dragAmount / radius) * (12.0 / PI)
                        val next = currentOffsetHours + deltaHours
                        currentOnOffsetChange(next)
                        scope.launch { animOffset.snapTo(next.toFloat()) }

                        val wholeHour = next.roundToInt()
                        if (wholeHour != lastHapticHour) {
                            lastHapticHour = wholeHour
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val radius = (w * 0.44f).coerceAtLeast(60f)
                        val vx = velocityTracker.calculateVelocity().x
                        val hoursPerSec = ((vx / radius) * (12.0 / PI)).toFloat()
                        if (abs(hoursPerSec) > 0.35f) {
                            scope.launch {
                                animOffset.snapTo(currentOffsetHours.toFloat())
                                animOffset.animateDecay(
                                    initialVelocity = hoursPerSec.coerceIn(-48f, 48f),
                                    animationSpec = exponentialDecay(frictionMultiplier = 1.65f)
                                ) {
                                    val v = value.toDouble()
                                    currentOnOffsetChange(v)
                                    val wholeHour = v.roundToInt()
                                    if (wholeHour != lastHapticHour) {
                                        lastHapticHour = wholeHour
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { animOffset.stop() }
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val cx = w / 2f
            val cy = h / 2f
            val radius = w * 0.44f

            // Subtle upper & lower elliptical rim arcs reinforcing the 3D cylinder / 2D wheel illusion
            val rimInsetY = h * 0.14f
            val rimTopPath = Path().apply {
                moveTo(cx - radius, cy - h * 0.24f)
                quadraticTo(cx, rimInsetY - 4f, cx + radius, cy - h * 0.24f)
            }
            val rimBottomPath = Path().apply {
                moveTo(cx - radius, cy + h * 0.24f)
                quadraticTo(cx, h - rimInsetY + 4f, cx + radius, cy + h * 0.24f)
            }
            drawPath(
                path = rimTopPath,
                color = onSurfaceColor.copy(alpha = 0.08f),
                style = Stroke(width = 1.1f)
            )
            drawPath(
                path = rimBottomPath,
                color = onSurfaceColor.copy(alpha = 0.08f),
                style = Stroke(width = 1.1f)
            )

            // Rotating solar day/night glow band across the curved front face
            val bandSegments = 40
            val bandHeight = 4.dp.toPx()
            val bandY = h - 10.dp.toPx()
            for (s in 0 until bandSegments) {
                val fracA = -1f + 2f * (s.toFloat() / bandSegments)
                val fracB = -1f + 2f * ((s + 1).toFloat() / bandSegments)
                val angleA = fracA * (PI / 2.0)
                val angleB = fracB * (PI / 2.0)
                val midAngle = (angleA + angleB) * 0.5
                val depth = cos(midAngle).toFloat().coerceIn(0f, 1f)
                // Positive delta = future (+h) sits on LEFT, rotating right as offset increases
                val deltaHours = (midAngle / PI) * 12.0
                val sampleHours = displayedOffset - deltaHours
                val sampleSubsolar = SolarCalculator.SubsolarHelper.shiftLongitude(subsolarNow, sampleHours)
                val alt = SolarCalculator.getSolarAltitudeDeg(
                    referenceLatitude, referenceLongitude, sampleSubsolar
                )
                val bandColor = when {
                    alt >= 6.0 -> SolarAmber
                    alt >= -6.0 -> SolarAmber.copy(alpha = 0.7f)
                    else -> CelestialCyan
                }
                val xA = cx + sin(angleA).toFloat() * radius
                val xB = cx + sin(angleB).toFloat() * radius
                drawLine(
                    color = bandColor.copy(alpha = (0.14f + 0.56f * depth.pow(1.2f))),
                    start = Offset(xA, bandY + bandHeight * 0.5f),
                    end = Offset(xB, bandY + bandHeight * 0.5f),
                    strokeWidth = bandHeight * (0.55f + 0.45f * depth),
                    cap = StrokeCap.Round
                )
            }

            // Draw perspective-projected ticks around the endless 360-degree cylinder (4 ticks per hour = 96 per revolution)
            val tickStep = 0.25 // 15 minutes
            val visibleHalfHours = 6.0
            val startIdx = floor((displayedOffset - visibleHalfHours) / tickStep).toInt()
            val endIdx = floor((displayedOffset + visibleHalfHours) / tickStep).toInt() + 1

            for (idx in startIdx..endIdx) {
                val tickHour = idx * tickStep
                // IMPORTANT: (displayedOffset - tickHour) ensures ticks move RIGHT when user drags RIGHT (+h),
                // matching 1:1 physical wheel rotation while advancing time so the map shadow moves LEFT.
                val delta = displayedOffset - tickHour
                if (abs(delta) > visibleHalfHours) continue

                val angleRad = (delta / 12.0) * PI
                val cosA = cos(angleRad).toFloat()
                if (cosA <= 0.02f) continue

                val x = cx + sin(angleRad).toFloat() * radius
                val isOrigin = idx == 0
                val isSixHour = idx % 24 == 0
                val isThreeHour = idx % 12 == 0
                val isHour = idx % 4 == 0
                val isHalfHour = idx % 2 == 0

                val tickSampleSubsolar = SolarCalculator.SubsolarHelper.shiftLongitude(subsolarNow, tickHour)
                val isDayTick = SolarCalculator.getSolarAltitudeDeg(
                    referenceLatitude, referenceLongitude, tickSampleSubsolar
                ) >= -1.0

                val baseHeight = when {
                    isOrigin -> h * 0.50f
                    isSixHour -> h * 0.44f
                    isThreeHour -> h * 0.36f
                    isHour -> h * 0.26f
                    isHalfHour -> h * 0.17f
                    else -> h * 0.11f
                }
                val perspectiveHeight = baseHeight * (0.58f + 0.42f * cosA)
                val topY = cy - perspectiveHeight * 0.56f - 2.dp.toPx()
                val bottomY = cy + perspectiveHeight * 0.44f - 2.dp.toPx()

                val alpha = cosA.pow(1.25f)
                val strokeW = when {
                    isOrigin -> 3.0.dp.toPx()
                    isSixHour -> 2.4.dp.toPx()
                    isThreeHour -> 2.0.dp.toPx()
                    isHour -> 1.6.dp.toPx()
                    else -> 1.1.dp.toPx()
                } * (0.7f + 0.3f * cosA)

                val tickColor = when {
                    isOrigin -> accentColor
                    isSixHour -> if (isDayTick) SolarAmber else CelestialCyan
                    isThreeHour -> if (isDayTick) SolarAmber.copy(alpha = 0.9f) else CelestialCyan.copy(alpha = 0.9f)
                    isHour -> onSurfaceColor.copy(alpha = 0.72f)
                    else -> onSurfaceColor.copy(alpha = 0.34f)
                }

                drawLine(
                    color = tickColor.copy(alpha = tickColor.alpha * alpha),
                    start = Offset(x, topY),
                    end = Offset(x, bottomY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Small anchor bead on the true LIVE (0h) mark so you can see where Live rotated to
                if (isOrigin) {
                    drawCircle(
                        color = accentColor.copy(alpha = alpha),
                        radius = 3.2.dp.toPx() * (0.7f + 0.3f * cosA),
                        center = Offset(x, topY - 4.dp.toPx())
                    )
                }
            }

            // Curved vignette on the left & right edges to deepen the 360° cylindrical drop-off
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to outlineColor.copy(alpha = 0.42f),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1f to outlineColor.copy(alpha = 0.42f)
                ),
                size = Size(w, h)
            )

            // Fixed central indicator needle + top caret
            val needleColor = accentColor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(needleColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy - 2.dp.toPx()),
                    radius = 22.dp.toPx()
                ),
                radius = 22.dp.toPx(),
                center = Offset(cx, cy - 2.dp.toPx())
            )
            drawRoundRect(
                color = needleColor,
                topLeft = Offset(cx - 1.7.dp.toPx(), 6.dp.toPx()),
                size = Size(3.4.dp.toPx(), h - 18.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Small downward pointer triangle at the top of the needle
            val caretPath = Path().apply {
                moveTo(cx - 5.dp.toPx(), 2.dp.toPx())
                lineTo(cx + 5.dp.toPx(), 2.dp.toPx())
                lineTo(cx, 8.dp.toPx())
                close()
            }
            drawPath(caretPath, color = needleColor)
        }
    }
}

fun formatSolarOffsetLabel(offsetHours: Double): String {
    val totalMinutes = (offsetHours * 60.0).roundToInt()
    if (abs(totalMinutes) < 15) return "Solar Preview: Live Now"
    val sign = if (totalMinutes > 0) "+" else "-"
    val absMin = abs(totalMinutes)
    val days = absMin / 1440
    val remHours = (absMin % 1440) / 60
    val remMins = ((absMin % 60) / 15) * 15
    val body = buildString {
        if (days > 0) append("${days}d")
        if (remHours > 0) {
            if (isNotEmpty()) append(' ')
            append("${remHours}h")
        }
        if (remMins > 0 && days == 0) {
            if (isNotEmpty()) append(' ')
            append("${remMins}m")
        }
        if (isEmpty()) append("0h")
    }
    return "Solar Preview: $sign$body"
}

private fun formatSolarOffsetShort(offsetHours: Double): String {
    val label = formatSolarOffsetLabel(offsetHours)
    return label.removePrefix("Solar Preview: ")
}
