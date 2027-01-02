package com.example.ui.components

import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmScheduler
import com.example.alarm.SoundEnvelopeExtractor
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.contrastingOnColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class RingAlertState(
    val title: String,
    val displayTime: String,
    val isTimer: Boolean,
    val bgColorArgb: Long,
    val bgImageUri: String,
    val bgAnimation: String,
    val snoozeMinutes: Int = 5,
    val snoozeRemainingLabel: String = "",
    val soundName: String = "Default",
    val soundUri: String = "",
    val waveformEnabled: Boolean = true,
    val alarmId: Long = -1L,
    val notifId: Int = -1,
    val vibrate: Boolean = false,
    val snoozeRemaining: Int = -1,
    val isPreview: Boolean = false
)

@Composable
fun RingAlertOverlay(
    state: RingAlertState,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalSolsticeAccent.current
    val onAccent = LocalSolsticeOnAccent.current
    val bgColor = Color(state.bgColorArgb)
    val onBg = contrastingOnColor(bgColor)

    var showWaveform by remember(state) { mutableStateOf(state.waveformEnabled) }
    var audioLevel by remember { mutableFloatStateOf(0.2f) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }

    val envelope = remember(state.soundName) {
        SoundEnvelopeExtractor.loadEnvelope(context, state.soundName)
    }

    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    // Loop the exact selected alarm/timer tone while overlay is visible and stop any stray preview/receiver ring.
    DisposableEffect(state.soundName, state.soundUri) {
        AlarmScheduler.stopAllAudio()
        AlarmScheduler.setAlertRinging(true)
        val player = AlarmScheduler.createPreparedMediaPlayer(
            context = context,
            soundName = state.soundName,
            customUri = state.soundUri,
            looping = true,
            allowMediaFallback = false,
            onError = { mp ->
                if (mediaPlayerRef === mp) mediaPlayerRef = null
            }
        )
        if (player != null) {
            runCatching { player.start() }
            mediaPlayerRef = player
        } else {
            AlarmScheduler.startActiveRingtone(context, state.soundName, state.soundUri)
        }
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            if (mediaPlayerRef === player) mediaPlayerRef = null
            AlarmScheduler.stopActiveRing()
            AlarmScheduler.setAlertRinging(false)
        }
    }

    // Drive ~60fps smoothed amplitude synced to actual MediaPlayer position & PCM envelope
    LaunchedEffect(envelope, showWaveform) {
        val startNanos = System.nanoTime()
        while (true) {
            withFrameNanos { frameNanos ->
                val mp = mediaPlayerRef
                val prog = if (mp != null) {
                    val dur = runCatching { mp.duration }.getOrDefault(0)
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    if (dur > 0) (pos.toFloat() / dur.toFloat()) % 1f
                    else ((frameNanos - startNanos) / 2_400_000_000f) % 1f
                } else {
                    ((frameNanos - startNanos) / 2_400_000_000f) % 1f
                }
                playbackProgress = prog
                val target = SoundEnvelopeExtractor.sampleLevel(envelope, prog)
                audioLevel = audioLevel * 0.65f + target * 0.35f
            }
        }
    }

    val waveColor = if (abs(accent.red - bgColor.red) + abs(accent.green - bgColor.green) + abs(accent.blue - bgColor.blue) < 0.25f) {
        onBg
    } else accent

    AnimatedBackdropBox(
        baseColor = bgColor,
        imageUri = state.bgImageUri,
        imageOpacity = 0.85f,
        animationKey = state.bgAnimation,
        accentColor = accent,
        animationEnabled = state.bgAnimation != "none",
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Audio-synced radial pulse & flowing waveform visualizer
            if (showWaveform) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w / 2f, h * 0.47f)
                    val baseR = min(w, h) * 0.26f
                    val lvl = audioLevel.coerceIn(0f, 1f)
                    val tau = (2.0 * PI).toFloat()

                    // Soft reactive glow halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(waveColor.copy(alpha = 0.16f + lvl * 0.28f), Color.Transparent),
                            center = center,
                            radius = baseR * (1.25f + lvl * 0.7f)
                        ),
                        radius = baseR * (1.25f + lvl * 0.7f),
                        center = center
                    )

                    // Concentric sonic rings pulsing with tone amplitude
                    for (rIdx in 0..2) {
                        val ringR = baseR * (0.94f + rIdx * 0.17f + lvl * (0.14f + rIdx * 0.08f))
                        drawCircle(
                            color = waveColor.copy(alpha = (0.48f - rIdx * 0.12f) * (0.45f + lvl * 0.55f)),
                            radius = ringR,
                            center = center,
                            style = Stroke(width = (3.4f - rIdx * 0.7f))
                        )
                    }

                    // 48-bar radial equalizer hugging the central ring
                    val spokeCount = 48
                    for (i in 0 until spokeCount) {
                        val ang = i * (tau / spokeCount) - (PI / 2.0).toFloat()
                        val envBucket = SoundEnvelopeExtractor.sampleLevel(
                            envelope,
                            playbackProgress + (i.toFloat() / spokeCount) * 0.55f
                        )
                        val spokeLen = 10f + (lvl * 0.5f + envBucket * 0.5f) * (baseR * 0.42f)
                        val r0 = baseR * 1.02f
                        drawLine(
                            color = waveColor.copy(alpha = 0.35f + envBucket * 0.55f),
                            start = Offset(center.x + cos(ang) * r0, center.y + sin(ang) * r0),
                            end = Offset(center.x + cos(ang) * (r0 + spokeLen), center.y + sin(ang) * (r0 + spokeLen)),
                            strokeWidth = 4.2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Lower horizontal symmetric soundwave bars
                    val barCount = 28
                    val barSpacing = (w * 0.80f) / barCount
                    val barW = barSpacing * 0.58f
                    val waveY = h * 0.74f
                    val maxBarH = h * 0.095f
                    val startX = w * 0.10f
                    for (i in 0 until barCount) {
                        val norm = i.toFloat() / (barCount - 1)
                        val taper = sin(norm * PI).toFloat()
                        val sample = SoundEnvelopeExtractor.sampleLevel(envelope, playbackProgress + norm * 0.45f)
                        val barH = maxBarH * taper * (0.14f + 0.86f * (sample * 0.7f + lvl * 0.3f))
                        val x = startX + i * barSpacing + (barSpacing - barW) / 2f
                        drawRoundRect(
                            color = onBg.copy(alpha = 0.25f + sample * 0.5f),
                            topLeft = Offset(x, waveY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }

                    // Crisp oscilloscope line cutting through lower waveform
                    val oscPath = Path()
                    val steps = 60
                    for (s in 0..steps) {
                        val norm = s.toFloat() / steps
                        val x = w * 0.06f + norm * w * 0.88f
                        val env = SoundEnvelopeExtractor.sampleLevel(envelope, playbackProgress + norm * 0.35f)
                        val taper = sin(norm * PI).toFloat()
                        val y = waveY + sin(norm * tau * 6f + playbackProgress * tau * 4f) * (maxBarH * 0.48f * env * taper)
                        if (s == 0) oscPath.moveTo(x, y) else oscPath.lineTo(x, y)
                    }
                    drawPath(
                        path = oscPath,
                        color = waveColor.copy(alpha = 0.85f),
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = if (state.isTimer) Icons.Rounded.Timer else Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = onBg,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = state.title.ifBlank { if (state.isTimer) "Time's Up" else "Alarm" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = onBg
                        )
                        Text(
                            text = state.soundName,
                            style = MaterialTheme.typography.labelSmall,
                            color = onBg.copy(alpha = 0.7f)
                        )
                    }
                    IconButton(
                        onClick = { showWaveform = !showWaveform },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("ring_waveform_toggle")
                    ) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = if (showWaveform) "Hide waveform" else "Show waveform",
                            tint = if (showWaveform) waveColor else onBg.copy(alpha = 0.45f)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.displayTime,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 62.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onBg
                    )
                    if (state.snoozeRemainingLabel.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.snoozeRemainingLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = onBg.copy(alpha = 0.8f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!state.isTimer) {
                        OutlinedButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.5.dp, onBg.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                        ) {
                            Icon(Icons.Rounded.Snooze, contentDescription = null, tint = onBg)
                            Spacer(Modifier.width(8.dp))
                            Text("${state.snoozeMinutes}m", color = onBg)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(60.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Dismiss", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
