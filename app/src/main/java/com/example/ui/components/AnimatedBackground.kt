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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.alarm.AlarmScheduler
import com.example.alarm.SoundEnvelopeExtractor
import com.example.ui.theme.LocalSolsticeAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

val BACKGROUND_ANIMATION_OPTIONS = listOf(
    "aurora" to "Aurora",
    "waves" to "Silk Wave",
    "glow" to "Ambient Orb",
    "pulse" to "Halo Breath",
    "ripple" to "Water Ripple",
    "equalizer" to "Sound Bars",
    "stars" to "Night Sky",
    "rain" to "Soft Rain"
)

fun normalizeAnimationKey(raw: String): String = when (raw.trim().lowercase()) {
    "", "none" -> "none"
    "aurora", "hexagons" -> "aurora"
    "waves" -> "waves"
    "glow", "prism" -> "glow"
    "pulse" -> "pulse"
    "ripple", "rings" -> "ripple"
    "equalizer" -> "equalizer"
    "stars" -> "stars"
    "rain" -> "rain"
    else -> "none"
}

private data class BackdropPalette(
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
    val isLightBg: Boolean
)

private fun computeBackdropPalette(baseColor: Color, accentColor: Color): BackdropPalette {
    val bgLum = baseColor.luminance()
    val isLightBg = bgLum > 0.55f

    val bgHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(baseColor.toArgb(), bgHsv)
    val bgSat = bgHsv[1]
    val bgHue = bgHsv[0]

    val accHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(accentColor.toArgb(), accHsv)

    return if (bgSat > 0.35f) {
        // On vivid/saturated custom colors (e.g., bright purple, coral, blue), avoid harsh clashing accents.
        // Derive silky luminous analogous hues anchored cleanly to the chosen background.
        val prim = Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf((bgHue + 28f) % 360f, (bgSat * 0.42f).coerceIn(0.15f, 0.45f), 0.99f)
            )
        )
        val sec = Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf((bgHue + 324f) % 360f, (bgSat * 0.58f).coerceIn(0.22f, 0.62f), 0.88f)
            )
        )
        val hi = if (isLightBg) {
            Color(android.graphics.Color.HSVToColor(floatArrayOf(bgHue, 0.35f, 0.28f)))
        } else {
            Color(0xFFF8FAFC)
        }
        BackdropPalette(primary = prim, secondary = sec, highlight = hi, isLightBg = isLightBg)
    } else {
        // Neutral dark/light surfaces: refine accent with a graceful analogous sibling for depth.
        val safePrimary = when {
            isLightBg && accentColor.luminance() > 0.72f -> Color(0xFF475569)
            !isLightBg && accentColor.luminance() < 0.08f -> Color(0xFF94A3B8)
            else -> accentColor
        }
        val safeHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(safePrimary.toArgb(), safeHsv)
        val sec = Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf(
                    (safeHsv[0] + 42f) % 360f,
                    (safeHsv[1] * 0.85f).coerceIn(0.25f, 0.82f),
                    if (isLightBg) safeHsv[2].coerceIn(0.45f, 0.78f) else safeHsv[2].coerceIn(0.68f, 0.98f)
                )
            )
        )
        val hi = if (isLightBg) safePrimary else Color.White
        BackdropPalette(primary = safePrimary, secondary = sec, highlight = hi, isLightBg = isLightBg)
    }
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
fun AnimatedBackdropBox(
    baseColor: Color,
    imageUri: String,
    imageOpacity: Float,
    animationKey: String,
    accentColor: Color = LocalSolsticeAccent.current,
    animationEnabled: Boolean = true,
    audioLevel: Float = 0f,
    audioEnvelope: FloatArray? = null,
    playbackProgress: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val resolvedKey = remember(animationKey) { normalizeAnimationKey(animationKey) }
    val active = animationEnabled && resolvedKey != "none"

    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "bg_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (resolvedKey) {
                        "aurora" -> 14_000
                        "stars" -> 12_000
                        "glow" -> 10_000
                        "waves" -> 7_500
                        "ripple" -> 5_400
                        "pulse" -> 4_600
                        "equalizer" -> 3_600
                        "rain" -> 3_200
                        else -> 8_000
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
    val palette = remember(baseColor, accentColor) {
        computeBackdropPalette(baseColor, accentColor)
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
            val boost = audioLevel.coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (resolvedKey) {
                    "aurora" -> drawAurora(phase, palette, boost)
                    "waves" -> drawSilkWaves(phase, palette, boost)
                    "glow" -> drawAmbientOrb(phase, palette, boost)
                    "pulse" -> drawHaloBreath(phase, palette, boost)
                    "ripple" -> drawWaterRipples(phase, palette, boost)
                    "equalizer" -> drawSoundBars(phase, palette, boost, audioEnvelope, playbackProgress)
                    "stars" -> drawNightSky(phase, palette)
                    "rain" -> drawSoftRain(phase, palette)
                }
            }
        }

        content()
    }
}

private const val TAU = (2.0 * PI).toFloat()

/**
 * Slow, layered atmospheric mesh gradients drifting gently across the screen.
 */
private fun DrawScope.drawAurora(phase: Float, palette: BackdropPalette, boost: Float) {
    val w = size.width
    val h = size.height
    val alphaScale = (if (palette.isLightBg) 0.24f else 0.34f) + boost * 0.14f
    val a = phase * TAU

    val c1 = Offset(w * (0.28f + 0.26f * cos(a)), h * (0.22f + 0.08f * sin(a * 2f)))
    val r1 = w * (0.95f + boost * 0.12f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = alphaScale), Color.Transparent),
            center = c1,
            radius = r1
        ),
        radius = r1,
        center = c1
    )

    val c2 = Offset(w * (0.76f - 0.28f * sin(a)), h * (0.58f + 0.12f * cos(a)))
    val r2 = w * (1.02f + boost * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.secondary.copy(alpha = alphaScale * 0.88f), Color.Transparent),
            center = c2,
            radius = r2
        ),
        radius = r2,
        center = c2
    )

    val c3 = Offset(w * (0.50f + 0.22f * sin(a + 1.8f)), h * (0.86f - 0.10f * sin(a)))
    val r3 = w * 0.82f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight.copy(alpha = alphaScale * 0.34f), Color.Transparent),
            center = c3,
            radius = r3
        ),
        radius = r3,
        center = c3
    )
}

/**
 * Silky filled liquid ribbon waves anchored softly along the lower half of the screen.
 */
private fun DrawScope.drawSilkWaves(phase: Float, palette: BackdropPalette, boost: Float) {
    val w = size.width
    val h = size.height
    val steps = 48
    val a = phase * TAU

    val layers = listOf(
        Triple(0.66f, 0.032f + boost * 0.024f, palette.secondary.copy(alpha = if (palette.isLightBg) 0.16f else 0.22f)),
        Triple(0.73f, 0.028f + boost * 0.022f, palette.primary.copy(alpha = if (palette.isLightBg) 0.22f else 0.28f)),
        Triple(0.81f, 0.022f + boost * 0.018f, palette.highlight.copy(alpha = if (palette.isLightBg) 0.14f else 0.20f))
    )

    layers.forEachIndexed { idx, (baseYRatio, ampRatio, crestColor) ->
        val baseY = h * baseYRatio - boost * h * 0.025f
        val amp = h * ampRatio
        val freq = 1.0f + idx * 0.28f
        val speedDir = if (idx % 2 == 0) 1f else -1f
        val phaseOffset = idx * 1.35f

        val fillPath = Path()
        val crestPath = Path()
        for (s in 0..steps) {
            val norm = s.toFloat() / steps
            val x = w * norm
            val y = baseY +
                sin(norm * TAU * freq + a * speedDir + phaseOffset) * amp +
                cos(norm * TAU * (freq * 0.65f) - a * speedDir + idx * 0.7f) * (amp * 0.42f)
            if (s == 0) {
                fillPath.moveTo(x, y)
                crestPath.moveTo(x, y)
            } else {
                fillPath.lineTo(x, y)
                crestPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.lineTo(0f, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(crestColor, crestColor.copy(alpha = 0.02f), Color.Transparent),
                startY = baseY - amp * 1.5f,
                endY = h
            )
        )
        drawPath(
            path = crestPath,
            color = palette.highlight.copy(alpha = (0.14f + boost * 0.14f) * (1f - idx * 0.18f)),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Minimal luminous dual-layer orb drifting slowly behind the focal time display.
 */
private fun DrawScope.drawAmbientOrb(phase: Float, palette: BackdropPalette, boost: Float) {
    val w = size.width
    val h = size.height
    val a = phase * TAU
    val cx = w * (0.50f + 0.09f * sin(a))
    val cy = h * (0.42f + 0.04f * cos(a * 2f))
    val breath = 0.5f + 0.5f * sin(a)
    val mainR = min(w, h) * (0.58f + breath * 0.08f + boost * 0.14f)

    // Wide atmospheric aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.28f + boost * 0.14f),
                palette.secondary.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = mainR
        ),
        radius = mainR,
        center = Offset(cx, cy)
    )

    // Soft off-center luminous sheen
    val sheenCenter = Offset(cx - mainR * 0.18f, cy - mainR * 0.18f)
    val sheenR = mainR * 0.52f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.highlight.copy(alpha = 0.16f + breath * 0.06f + boost * 0.10f),
                Color.Transparent
            ),
            center = sheenCenter,
            radius = sheenR
        ),
        radius = sheenR,
        center = sheenCenter
    )
}

/**
 * Serene concentric breathing halos using soft eased expansion and fade.
 */
private fun DrawScope.drawHaloBreath(phase: Float, palette: BackdropPalette, boost: Float) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.46f)
    val minDim = min(w, h)
    val eased = 0.5f - 0.5f * cos(phase * TAU)
    val activeFactor = (eased * 0.72f + boost * 0.28f).coerceIn(0f, 1f)

    // Outer ambient bloom
    val rOuter = minDim * (0.50f + activeFactor * 0.20f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.secondary.copy(alpha = 0.12f + activeFactor * 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = rOuter
        ),
        radius = rOuter,
        center = center
    )

    // Mid halo
    val rMid = minDim * (0.34f + activeFactor * 0.12f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.18f + activeFactor * 0.18f),
                Color.Transparent
            ),
            center = center,
            radius = rMid
        ),
        radius = rMid,
        center = center
    )

    // Crisp hairline specular ring
    drawCircle(
        color = palette.highlight.copy(alpha = 0.16f + activeFactor * 0.16f),
        radius = minDim * (0.24f + activeFactor * 0.07f),
        center = center,
        style = Stroke(width = 1.6f)
    )
}

/**
 * Delicate ease-out water ripples gliding outward from center and dissolving cleanly.
 */
private fun DrawScope.drawWaterRipples(phase: Float, palette: BackdropPalette, boost: Float) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.46f)
    val maxR = min(w, h) * (0.64f + boost * 0.10f)
    val ringCount = 4

    for (i in 0 until ringCount) {
        val t = (phase + i.toFloat() / ringCount) % 1f
        val easedT = 1f - (1f - t) * (1f - t)
        val r = min(w, h) * 0.10f + easedT * maxR
        val fadeIn = smoothstep(0f, 0.18f, t)
        val fadeOut = 1f - smoothstep(0.25f, 1f, t)
        val alpha = fadeIn * fadeOut * (0.34f + boost * 0.18f)

        if (alpha > 0.005f) {
            drawCircle(
                color = palette.highlight.copy(alpha = alpha),
                radius = r,
                center = center,
                style = Stroke(width = (2.6f * (1f - t * 0.55f)).coerceAtLeast(0.8f))
            )
            // Soft trailing inner sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.primary.copy(alpha = alpha * 0.30f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r + 14f
                ),
                radius = r + 14f,
                center = center
            )
        }
    }
}

/**
 * Refined lower-docked rounded pill visualizer reacting smoothly to tone envelope or calm sway.
 */
private fun DrawScope.drawSoundBars(
    phase: Float,
    palette: BackdropPalette,
    boost: Float,
    audioEnvelope: FloatArray?,
    playbackProgress: Float
) {
    val w = size.width
    val h = size.height
    val barCount = 24
    val spanW = w * 0.72f
    val startX = (w - spanW) / 2f
    val slotW = spanW / barCount
    val barW = slotW * 0.54f
    val centerY = h * 0.74f
    val maxBarH = h * 0.105f
    val a = phase * TAU

    for (i in 0 until barCount) {
        val norm = i.toFloat() / (barCount - 1)
        val taper = sin(norm * PI).toFloat().pow(1.25f)
        val level = if (audioEnvelope != null && audioEnvelope.isNotEmpty()) {
            val env = SoundEnvelopeExtractor.sampleLevel(audioEnvelope, playbackProgress + norm * 0.42f)
            (env * 0.75f + boost * 0.25f).coerceIn(0f, 1f)
        } else {
            val s1 = 0.5f + 0.5f * sin(a * 1.0f + norm * TAU * 1.5f)
            val s2 = 0.5f + 0.5f * cos(a * 2.0f - norm * TAU * 2.2f)
            (s1 * 0.55f + s2 * 0.45f)
        }
        val barH = (barW * 1.1f).coerceAtLeast(maxBarH * taper * (0.16f + 0.84f * level))
        val x = startX + i * slotW + (slotW - barW) / 2f
        val top = centerY - barH / 2f

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.highlight.copy(alpha = 0.34f + level * 0.38f),
                    palette.primary.copy(alpha = 0.20f + level * 0.24f)
                ),
                startY = top,
                endY = top + barH
            ),
            topLeft = Offset(x, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

/**
 * Multi-depth twinkling starfield with soft hero halos and an occasional graceful meteor streak.
 */
private fun DrawScope.drawNightSky(phase: Float, palette: BackdropPalette) {
    val w = size.width
    val h = size.height
    val a = phase * TAU
    val starColor = if (palette.isLightBg) palette.highlight else Color.White

    val starCount = 48
    for (i in 0 until starCount) {
        val layer = i % 3 // 0 = far, 1 = mid, 2 = near/hero
        val seedX = ((i * 73 + 17) % 101) / 101f
        val seedY = ((i * 41 + 29) % 97) / 97f
        val driftY = if (layer == 0) 0.015f else if (layer == 1) 0.03f else 0.045f
        val sx = seedX * w
        val sy = ((seedY - phase * driftY + 1f) % 1f) * h

        val twinkleRaw = 0.5f + 0.5f * sin(a * (1 + (i % 2)) + i * 1.37f)
        val twinkle = twinkleRaw.pow(2.2f)
        val isHero = i % 9 == 0

        if (isHero) {
            val glowR = 14f + twinkle * 12f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(starColor.copy(alpha = 0.20f + twinkle * 0.22f), Color.Transparent),
                    center = Offset(sx, sy),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(sx, sy)
            )
            // Delicate 4-point star flare
            val arm = 5f + twinkle * 6f
            val flareAlpha = 0.22f + twinkle * 0.42f
            drawLine(
                color = starColor.copy(alpha = flareAlpha),
                start = Offset(sx - arm, sy),
                end = Offset(sx + arm, sy),
                strokeWidth = 1.1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = starColor.copy(alpha = flareAlpha),
                start = Offset(sx, sy - arm),
                end = Offset(sx, sy + arm),
                strokeWidth = 1.1f,
                cap = StrokeCap.Round
            )
        } else {
            val radius = if (layer == 0) 1.3f else if (layer == 1) 2.0f else 2.6f
            val alpha = (0.14f + twinkle * (if (layer == 0) 0.28f else 0.46f))
            drawCircle(
                color = starColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(sx, sy)
            )
        }
    }

    // Occasional gentle shooting star across the upper sky
    val meteorWindow = smoothstep(0.62f, 0.65f, phase) * (1f - smoothstep(0.75f, 0.80f, phase))
    if (meteorWindow > 0.01f) {
        val mT = ((phase - 0.62f) / 0.18f).coerceIn(0f, 1f)
        val headX = w * (0.82f - mT * 0.56f)
        val headY = h * (0.12f + mT * 0.20f)
        val tailX = headX + w * 0.14f
        val tailY = headY - h * 0.05f
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(starColor.copy(alpha = 0.58f * meteorWindow), Color.Transparent),
                start = Offset(headX, headY),
                end = Offset(tailX, tailY)
            ),
            start = Offset(headX, headY),
            end = Offset(tailX, tailY),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Multi-depth gradient rain streaks fading from transparent tail to luminous tip with subtle bottom ripples.
 */
private fun DrawScope.drawSoftRain(phase: Float, palette: BackdropPalette) {
    val w = size.width
    val h = size.height
    val dropColor = if (palette.isLightBg) palette.highlight else palette.primary

    val dropCount = 34
    for (i in 0 until dropCount) {
        val isNear = i % 3 == 0
        val speed = if (isNear) 2f else 1f
        val t = (phase * speed + ((i * 37) % 100) / 100f) % 1f
        val baseX = ((i * 59 + 13) % 103) / 103f * (w + 60f) - 20f
        val len = if (isNear) 64f else 36f
        val dx = if (isNear) -10f else -5f
        val headY = t * (h + len * 2f) - len
        val tailY = headY - len
        val headX = baseX + t * dx * 2f
        val tailX = headX - dx
        val alpha = if (isNear) 0.26f else 0.12f

        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, dropColor.copy(alpha = alpha)),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY)
            ),
            start = Offset(tailX, tailY),
            end = Offset(headX, headY),
            strokeWidth = if (isNear) 2.2f else 1.2f,
            cap = StrokeCap.Round
        )
    }

    // Subtle soft bottom splash rings
    for (s in 0..3) {
        val st = (phase * 1.5f + s * 0.25f) % 1f
        val sx = w * (0.18f + s * 0.22f)
        val sy = h * (0.87f + (s % 2) * 0.05f)
        val rw = 8f + st * 44f
        val rh = rw * 0.24f
        val alpha = (1f - st) * 0.18f
        drawOval(
            color = dropColor.copy(alpha = alpha),
            topLeft = Offset(sx - rw / 2f, sy - rh / 2f),
            size = Size(rw, rh),
            style = Stroke(width = 1.4f)
        )
    }
}
