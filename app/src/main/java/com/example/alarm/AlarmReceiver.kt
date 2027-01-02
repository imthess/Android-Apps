package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.ui.components.RingAlertState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(context)
                        db.alarmDao().getEnabledAlarms().forEach { alarm ->
                            AlarmScheduler.scheduleAlarm(context, alarm)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            AlarmScheduler.ACTION_ALARM_DISMISS -> {
                val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                val notifId = intent.getIntExtra("extra_notif_id", id.toInt() + 500)
                AlarmScheduler.stopAllAudio()
                AlarmScheduler.clearLiveAlert()
                stopVibration(context)
                nm?.cancel(notifId)
            }

            AlarmScheduler.ACTION_ALARM_SNOOZE -> {
                val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                if (id < 0L) return
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
                val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5).coerceIn(1, 60)
                val remaining = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, -1).coerceIn(-1, 10)
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                val soundName = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_NAME).orEmpty().ifBlank { "Default" }
                val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI).orEmpty()
                AlarmScheduler.stopAllAudio()
                AlarmScheduler.clearLiveAlert()
                stopVibration(context)
                nm?.cancel(id.toInt() + 500)
                AlarmScheduler.scheduleSnooze(context, id, label, snoozeMin, remaining, vibrate, soundName, soundUri)
            }

            AlarmScheduler.ACTION_TIMER_FIRE -> {
                val id = intent.getLongExtra(AlarmScheduler.EXTRA_TIMER_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL)
                    .orEmpty()
                    .ifBlank { "Timer" }
                val soundName = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_NAME).orEmpty().ifBlank { "Default" }
                val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI).orEmpty()
                val extraDurationMs = intent.getLongExtra(AlarmScheduler.EXTRA_TIMER_DURATION_MS, 0L).coerceAtLeast(0L)
                val notifId = id.toInt() + 800
                AlarmScheduler.stopPreview()

                if (AlarmScheduler.isAppInForeground) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val db = AppDatabase.getInstance(context)
                            val timer = db.timerDao().getById(id)
                            val settings = db.appSettingsDao().get()
                            val effectiveDurationMs = timer?.durationMs?.takeIf { it > 0L } ?: extraDurationMs
                            val durationLabel = if (effectiveDurationMs > 0L) {
                                AlarmScheduler.formatDurationCompact(effectiveDurationMs)
                            } else ""
                            if (timer != null && timer.isRunning) {
                                db.timerDao().insert(timer.copy(isRunning = false, remainingMs = timer.durationMs, endAtEpochMs = 0L))
                            }
                            AlarmScheduler.emitLiveAlert(
                                RingAlertState(
                                    title = label,
                                    displayTime = "00:00",
                                    isTimer = true,
                                    bgColorArgb = timer?.bgColorArgb ?: 0xFF060A14,
                                    bgImageUri = timer?.bgImageUri.orEmpty(),
                                    bgAnimation = timer?.bgAnimation ?: "aurora",
                                    soundName = soundName,
                                    soundUri = soundUri,
                                    waveformEnabled = settings?.ringWaveformEnabled ?: true,
                                    notifId = notifId,
                                    vibrate = true,
                                    durationLabel = durationLabel
                                )
                            )
                            startVibration(context)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    val durationLabel = if (extraDurationMs > 0L) {
                        AlarmScheduler.formatDurationCompact(extraDurationMs)
                    } else ""
                    AlarmScheduler.startActiveRingtone(context, soundName, soundUri)
                    showNotification(
                        context = context,
                        nm = nm,
                        notifId = notifId,
                        title = "$label — Done",
                        body = if (durationLabel.isNotBlank()) "Active for $durationLabel · Tap to dismiss" else "Tap to dismiss",
                        alarmId = id,
                        snoozeMin = 0,
                        remainingCount = 0,
                        vibrate = true,
                        soundName = soundName,
                        soundUri = soundUri,
                        allowSnooze = false
                    )
                    startVibration(context)
                }
            }

            AlarmScheduler.ACTION_ALARM_FIRE -> {
                val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL)
                    .orEmpty()
                    .ifBlank { "Alarm" }
                val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5).coerceIn(1, 60)
                val remaining = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, 3).coerceIn(-1, 10)
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                val soundName = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_NAME).orEmpty().ifBlank { "Default" }
                val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI).orEmpty()
                val notifId = id.toInt() + 500
                AlarmScheduler.stopPreview()

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(context)
                        val dao = db.alarmDao()
                        val stored = dao.getById(id)
                        val settings = db.appSettingsDao().get()
                        if (stored != null) {
                            if (stored.repeatDaysMask != 0 && stored.enabled) {
                                AlarmScheduler.scheduleAlarm(context, stored)
                            } else if (stored.repeatDaysMask == 0 && stored.enabled) {
                                dao.update(stored.copy(enabled = false))
                            }
                        }

                        if (AlarmScheduler.isAppInForeground) {
                            val cal = Calendar.getInstance()
                            val (t, ap) = AlarmScheduler.formatTimeParts(
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                settings?.use24Hour ?: false
                            )
                            AlarmScheduler.emitLiveAlert(
                                RingAlertState(
                                    title = label,
                                    displayTime = if (ap.isBlank()) t else "$t $ap",
                                    isTimer = false,
                                    bgColorArgb = stored?.bgColorArgb ?: 0xFF060A14,
                                    bgImageUri = stored?.bgImageUri.orEmpty(),
                                    bgAnimation = stored?.bgAnimation ?: "waves",
                                    snoozeMinutes = snoozeMin,
                                    snoozeRemainingLabel = when {
                                        remaining < 0 -> "Snooze: Forever"
                                        remaining > 0 -> "Snooze left: $remaining"
                                        else -> "Final ring"
                                    },
                                    soundName = soundName,
                                    soundUri = soundUri,
                                    waveformEnabled = settings?.ringWaveformEnabled ?: true,
                                    alarmId = id,
                                    notifId = notifId,
                                    vibrate = vibrate,
                                    snoozeRemaining = remaining
                                )
                            )
                            if (vibrate) startVibration(context)
                        } else {
                            AlarmScheduler.startActiveRingtone(context, soundName, soundUri)
                            showNotification(
                                context = context,
                                nm = nm,
                                notifId = notifId,
                                title = label,
                                body = if (remaining < 0) "Snooze: Forever" else if (remaining > 0) "Snooze left: $remaining" else "Final ring",
                                alarmId = id,
                                snoozeMin = snoozeMin,
                                remainingCount = remaining,
                                vibrate = vibrate,
                                soundName = soundName,
                                soundUri = soundUri,
                                allowSnooze = remaining != 0
                            )
                            if (vibrate) startVibration(context)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        private val ALARM_VIBRATION_PATTERN = longArrayOf(0L, 650L, 450L)

        private fun getVibrator(context: Context): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        fun startVibration(context: Context) {
            runCatching {
                val vibrator = getVibrator(context.applicationContext) ?: return
                if (!vibrator.hasVibrator()) return
                vibrator.cancel()
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                        val attrs = VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_ALARM)
                            .build()
                        vibrator.vibrate(VibrationEffect.createWaveform(ALARM_VIBRATION_PATTERN, 0), attrs)
                    }
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                        val audioAttrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(VibrationEffect.createWaveform(ALARM_VIBRATION_PATTERN, 0), audioAttrs)
                    }
                    else -> {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(ALARM_VIBRATION_PATTERN, 0)
                    }
                }
            }
        }

        fun stopVibration(context: Context) {
            runCatching {
                getVibrator(context.applicationContext)?.cancel()
            }
        }
    }

    private fun showNotification(
        context: Context,
        nm: NotificationManager?,
        notifId: Int,
        title: String,
        body: String,
        alarmId: Long,
        snoozeMin: Int,
        remainingCount: Int,
        vibrate: Boolean,
        soundName: String,
        soundUri: String,
        allowSnooze: Boolean
    ) {
        if (nm == null) return
        val channelId = "solstice_alerts_channel_v3"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId,
                "Alarms & Timers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(false)
                setSound(null, attrs)
            }
            nm.createNotificationChannel(channel)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            notifId + 10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPending = PendingIntent.getBroadcast(
            context,
            notifId + 20,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_ALARM_DISMISS
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra("extra_notif_id", notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .setDeleteIntent(dismissPending)

        if (allowSnooze && snoozeMin > 0) {
            val snoozePending = PendingIntent.getBroadcast(
                context,
                notifId + 30,
                Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmScheduler.ACTION_ALARM_SNOOZE
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, title)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, remainingCount)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
                    putExtra(AlarmScheduler.EXTRA_SOUND_NAME, soundName)
                    putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUri)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Snooze ${snoozeMin}m", snoozePending)
        }
        builder.addAction(0, "Dismiss", dismissPending)
        nm.notify(notifId, builder.build())
    }
}
