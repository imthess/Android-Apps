package com.example.ui.components

import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmScheduler
import com.example.alarm.SoundEnvelopeExtractor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSolsticeAccent
import com.example.ui.theme.LocalSolsticeOnAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.contrastingOnColor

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
    val isPreview: Boolean = false,
    val durationLabel: String = ""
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
    val bgColor = if (state.bgColorArgb == 0L) accent else Color(state.bgColorArgb)
    val onBg = contrastingOnColor(bgColor)

    val resolvedAnim = remember(state.bgAnimation) { normalizeAnimationKey(state.bgAnimation) }
    val hasAnimation = resolvedAnim != "none"

    // Sound sync only drives the single chosen animation — never adds a second clashing overlay.
    var soundSyncEnabled by remember(state) { mutableStateOf(hasAnimation && state.waveformEnabled) }
    var audioLevel by remember { mutableFloatStateOf(0f) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }

    val envelope = remember(state.soundName) {
        SoundEnvelopeExtractor.loadEnvelope(context, state.soundName)
    }

    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    // Loop the exact selected alarm/timer tone while overlay is visible and stop any stray preview/receiver ring.
    DisposableEffect(state.soundName, state.soundUri, state.vibrate, state.isPreview) {
        AlarmScheduler.stopAllAudio()
        AlarmScheduler.setAlertRinging(true)
        if (!state.isPreview && state.vibrate) {
            AlarmReceiver.startVibration(context)
        }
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
            AlarmReceiver.stopVibration(context)
            AlarmScheduler.setAlertRinging(false)
        }
    }

    // Drive ~60fps smoothed amplitude synced to actual MediaPlayer position & PCM envelope only when active.
    LaunchedEffect(envelope, soundSyncEnabled, hasAnimation) {
        if (!hasAnimation || !soundSyncEnabled) {
            audioLevel = 0f
            return@LaunchedEffect
        }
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
                audioLevel = audioLevel * 0.72f + target * 0.28f
            }
        }
    }

    AnimatedBackdropBox(
        baseColor = bgColor,
        imageUri = state.bgImageUri,
        imageOpacity = 0.85f,
        animationKey = resolvedAnim,
        accentColor = accent,
        animationEnabled = hasAnimation,
        audioLevel = if (soundSyncEnabled) audioLevel else 0f,
        audioEnvelope = if (soundSyncEnabled) envelope else null,
        playbackProgress = playbackProgress,
        modifier = Modifier.fillMaxSize()
    ) {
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(onBg.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = if (state.isTimer) Icons.Rounded.Timer else Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = onBg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = state.title.ifBlank { if (state.isTimer) "Time's Up" else "Alarm" },
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                        color = onBg
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = state.soundName,
                        style = MaterialTheme.typography.labelMedium,
                        color = onBg.copy(alpha = 0.72f)
                    )
                }

                if (hasAnimation) {
                    IconButton(
                        onClick = { soundSyncEnabled = !soundSyncEnabled },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("ring_waveform_toggle")
                    ) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = if (soundSyncEnabled) "Disable audio sync" else "Enable audio sync",
                            tint = if (soundSyncEnabled) onBg else onBg.copy(alpha = 0.38f)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.displayTime,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 68.sp,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onBg
                )
                if (state.isTimer && state.durationLabel.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(onBg.copy(alpha = 0.14f))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Active for ${state.durationLabel}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = onBg.copy(alpha = 0.90f)
                        )
                    }
                }
                if (state.snoozeRemainingLabel.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.snoozeRemainingLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = onBg.copy(alpha = 0.78f)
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
                        border = BorderStroke(1.5.dp, onBg.copy(alpha = 0.55f)),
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
