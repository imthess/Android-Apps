package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.alarm.AlarmScheduler
import com.example.ui.theme.LocalSolsticeAccent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val BACKGROUND_ANIMATION_OPTIONS = listOf(
    "waves" to "Sound Wave",
    "equalizer" to "Music Pulse",
    "hexagons" to "Geo Shapes",
    "prism" to "Prism Orbit",
    "rings" to "Sonic Rings",
    "glow" to "Glow",
    "pulse" to "Pulse",
    "aurora" to "Aurora",
    "ripple" to "Ripple",
    "stars" to "Stars",
    "rain" to "Rain"
)

@Composable
fun AnimatedBackdropBox(
    baseColor: Color,
    imageUri: String,
    imageOpacity: Float,
    animationKey: String,
    accentColor: Color = LocalSolsticeAccent.current,
    animationEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val active = animationEnabled && animationKey != "none" && animationKey.isNotBlank()
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "bg_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (animationKey) {
                        "rain" -> 1100
                        "equalizer" -> 1800
                        "pulse", "ripple", "rings" -> 2400
                        "waves" -> 3400
                        "prism", "hexagons" -> 8000
                        else -> 5200
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "bg_phase"
        )
        p
    } else 0f

    val context = LocalContext.current
    val safeImageUri = remember(context, imageUri) {
        AlarmScheduler.parseSafeLocalMediaUri(context, imageUri)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        if (safeImageUri != null) {
            AsyncImage(
                model = safeImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = imageOpacity.coerceIn(0.05f, 1f),
                modifier = Modifier.fillMaxSize()
            )
            // Soft scrim so foreground typography stays crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                baseColor.copy(alpha = (1f - imageOpacity * 0.65f).coerceIn(0.2f, 0.85f)),
                                baseColor.copy(alpha = (1f - imageOpacity * 0.45f).coerceIn(0.3f, 0.9f))
                            )
                        )
                    )
            )
        }

        if (active) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val isLightBg = baseColor.luminance() > 0.5f
                val tint = when {
                    isLightBg && accentColor.luminance() > 0.72f -> Color(0xFF334155)
                    !isLightBg && accentColor.luminance() < 0.08f -> Color(0xFF64748B)
                    else -> accentColor
                }
                val tau = (2.0 * PI).toFloat()

                when (animationKey) {
                    "glow" -> {
                        val cy = h * (0.28f + 0.08f * sin(phase * tau))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tint.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(w * 0.5f, cy),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.5f, cy)
                        )
                    }
                    "pulse" -> {
                        val wave = (sin(phase * tau) + 1f) / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tint.copy(alpha = 0.20f + wave * 0.22f), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.42f),
                                radius = w * (0.45f + wave * 0.35f)
                            ),
                            radius = w * (0.45f + wave * 0.35f),
                            center = Offset(w * 0.5f, h * 0.42f)
                        )
                    }
                    "aurora" -> {
                        val x1 = w * (0.3f + 0.4f * cos(phase * tau))
                        val x2 = w * (0.7f - 0.35f * sin(phase * tau))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tint.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(x1, h * 0.2f),
                                radius = w * 0.75f
                            ),
                            radius = w * 0.75f,
                            center = Offset(x1, h * 0.2f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(x2, h * 0.65f),
                                radius = w * 0.8f
                            ),
                            radius = w * 0.8f,
                            center = Offset(x2, h * 0.65f)
                        )
                    }
                    "ripple" -> {
                        val center = Offset(w * 0.5f, h * 0.44f)
                        for (i in 0..2) {
                            val t = (phase + i * 0.33f) % 1f
                            drawCircle(
                                color = tint.copy(alpha = (1f - t) * 0.45f),
                                radius = t * w * 0.72f,
                                center = center,
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                    "waves" -> {
                        val waveBands = 5
                        val steps = 56
                        for (band in 0 until waveBands) {
                            val path = Path()
                            val baseY = h * (0.28f + band * 0.13f)
                            val amp = h * (0.025f + (band % 2) * 0.018f)
                            val freq = 1.6f + band * 0.38f
                            val dir = if (band % 2 == 0) 1f else -1f
                            for (s in 0..steps) {
                                val x = w * (s.toFloat() / steps)
                                val norm = s.toFloat() / steps
                                val y = baseY + sin(norm * tau * freq + phase * tau * dir + band * 0.9f) * amp +
                                    sin(norm * tau * (freq * 2.1f) - phase * tau * dir) * (amp * 0.32f)
                                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = tint.copy(alpha = (0.34f - band * 0.045f).coerceAtLeast(0.10f)),
                                style = Stroke(width = (3.4f - band * 0.35f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    "equalizer" -> {
                        val barCount = 22
                        val spacing = w / (barCount + 1f)
                        val barW = spacing * 0.52f
                        val centerY = h * 0.54f
                        val maxBarH = h * 0.34f
                        for (i in 0 until barCount) {
                            val x = spacing * (i + 1f) - barW / 2f
                            val edgeFade = 1f - abs((i - (barCount - 1) / 2f) / (barCount / 2f)) * 0.55f
                            val beat1 = abs(sin(phase * tau + i * 0.55f))
                            val beat2 = abs(sin(phase * tau * 2f - i * 0.32f))
                            val barH = maxBarH * edgeFade * (0.14f + 0.52f * beat1 + 0.34f * beat2)
                            drawRoundRect(
                                color = tint.copy(alpha = 0.16f + 0.18f * beat1),
                                topLeft = Offset(x, centerY - barH / 2f),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }
                    "hexagons" -> {
                        val shapes = 9
                        for (i in 0 until shapes) {
                            val seedX = ((i * 73 + 19) % 100) / 100f * w
                            val driftY = (((i * 41) % 100) / 100f + phase * (if (i % 2 == 0) 1f else -1f) * 0.35f + 1f) % 1f
                            val cy = driftY * (h + 120f) - 60f
                            val radius = 38f + (i % 4) * 28f
                            val sides = if (i % 3 == 0) 3 else if (i % 3 == 1) 6 else 4
                            val rot = phase * tau * (if (i % 2 == 0) 1f else -1f) + i * 0.7f
                            val poly = Path()
                            for (v in 0 until sides) {
                                val ang = rot + v * (tau / sides)
                                val px = seedX + cos(ang) * radius
                                val py = cy + sin(ang) * radius
                                if (v == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
                            }
                            poly.close()
                            drawPath(
                                path = poly,
                                color = tint.copy(alpha = 0.14f + (i % 3) * 0.06f),
                                style = Stroke(width = 2.4f, join = StrokeJoin.Round)
                            )
                        }
                    }
                    "prism" -> {
                        val center = Offset(w * 0.5f, h * 0.48f)
                        val maxR = min(w, h) * 0.56f
                        for (ring in 0..3) {
                            val sides = 3 + ring * 2
                            val r = maxR * (0.34f + ring * 0.21f)
                            val rot = phase * tau * (if (ring % 2 == 0) 1f else -1f) + ring * 0.5f
                            val path = Path()
                            for (v in 0 until sides) {
                                val a = rot + v * (tau / sides)
                                val px = center.x + cos(a) * r
                                val py = center.y + sin(a) * r
                                if (v == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                            drawPath(
                                path = path,
                                color = tint.copy(alpha = 0.24f - ring * 0.04f),
                                style = Stroke(width = 2.2f, join = StrokeJoin.Round)
                            )
                            val orbAngle = rot * 2f
                            drawCircle(
                                color = tint.copy(alpha = 0.42f),
                                radius = 5.5f,
                                center = Offset(center.x + cos(orbAngle) * r, center.y + sin(orbAngle) * r)
                            )
                        }
                    }
                    "rings" -> {
                        val center = Offset(w * 0.5f, h * 0.46f)
                        val baseR = min(w, h) * 0.28f
                        val pulse = (sin(phase * tau) + 1f) / 2f
                        for (ring in 0..2) {
                            val r = baseR + ring * (min(w, h) * 0.14f) + pulse * 26f
                            drawCircle(
                                color = tint.copy(alpha = 0.28f - ring * 0.07f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 2.5f)
                            )
                        }
                        val ticks = 36
                        for (t in 0 until ticks) {
                            val ang = t * (tau / ticks) + phase * tau * 0.25f
                            val amp = 14f + 34f * abs(sin(phase * tau * 2f + t * 0.7f))
                            val inner = baseR * 0.92f
                            drawLine(
                                color = tint.copy(alpha = 0.28f),
                                start = Offset(center.x + cos(ang) * inner, center.y + sin(ang) * inner),
                                end = Offset(center.x + cos(ang) * (inner + amp), center.y + sin(ang) * (inner + amp)),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    "stars" -> {
                        val starColor = if (isLightBg) {
                            if (accentColor.luminance() > 0.72f) Color(0xFF475569) else accentColor
                        } else {
                            Color.White
                        }
                        for (i in 0 until 40) {
                            val sx = ((i * 73) % 97) / 97f * w
                            val sy = ((i * 41) % 89) / 89f * h
                            val tw = 0.25f + 0.75f * ((sin(phase * tau + i * 1.1f) + 1f) / 2f)
                            drawCircle(
                                color = starColor.copy(alpha = tw * 0.62f),
                                radius = if (i % 6 == 0) 3.2f else 1.6f,
                                center = Offset(sx, sy)
                            )
                        }
                    }
                    "rain" -> {
                        for (i in 0 until 42) {
                            val rx = ((i * 61) % 100) / 100f * w
                            val t = (phase * (1f + (i % 3) * 0.3f) + i * 0.08f) % 1f
                            val ry = t * (h + 60f) - 30f
                            drawLine(
                                color = tint.copy(alpha = 0.22f + (i % 4) * 0.05f),
                                start = Offset(rx, ry),
                                end = Offset(rx - 10f, ry + 32f),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        content()
    }
}
