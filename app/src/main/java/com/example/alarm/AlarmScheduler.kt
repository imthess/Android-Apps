package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.net.toUri
import com.example.R
import com.example.data.AlarmEntity
import com.example.ui.components.RingAlertState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object AlarmScheduler {
    const val ACTION_ALARM_FIRE = "com.aistudio.solsticeclock.ALARM_FIRE"
    const val ACTION_ALARM_DISMISS = "com.aistudio.solsticeclock.ALARM_DISMISS"
    const val ACTION_ALARM_SNOOZE = "com.aistudio.solsticeclock.ALARM_SNOOZE"
    const val ACTION_TIMER_FIRE = "com.aistudio.solsticeclock.TIMER_FIRE"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    const val EXTRA_SNOOZE_REMAINING = "extra_snooze_remaining"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_SOUND_NAME = "extra_sound_name"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    const val EXTRA_TIMER_ID = "extra_timer_id"
    const val EXTRA_TIMER_DURATION_MS = "extra_timer_duration_ms"

    val AVAILABLE_SOUNDS = listOf(
        "Default",
        "Aurora",
        "Morning Dew",
        "Horizon",
        "Solar Chime",
        "Classic Bell",
        "Gentle Tide"
    )

    private val audioLock = Any()
    private var previewGeneration = 0L
    private var activePreviewPlayer: MediaPlayer? = null
    private var activePreviewRingtone: Ringtone? = null
    private var activeRingPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null

    @Volatile
    var isAlertRinging: Boolean = false
        private set

    @Volatile
    var isAppInForeground: Boolean = false

    private val _liveAlertFlow = MutableStateFlow<RingAlertState?>(null)
    val liveAlertFlow: StateFlow<RingAlertState?> = _liveAlertFlow.asStateFlow()

    fun setAlertRinging(ringing: Boolean) {
        isAlertRinging = ringing
        if (ringing) {
            stopPreview()
        }
    }

    private fun isLiveAlertBlockingPreview(): Boolean = synchronized(audioLock) {
        activeRingPlayer != null || activeRingtone != null || _liveAlertFlow.value != null
    }

    fun emitLiveAlert(state: RingAlertState) {
        stopPreview()
        isAlertRinging = true
        _liveAlertFlow.value = state
    }

    fun clearLiveAlert() {
        _liveAlertFlow.value = null
    }

    fun soundRawRes(soundName: String): Int? = when (soundName) {
        "Aurora" -> R.raw.sound_aurora
        "Morning Dew" -> R.raw.sound_morning_dew
        "Horizon" -> R.raw.sound_horizon
        "Solar Chime" -> R.raw.sound_solar_chime
        "Classic Bell" -> R.raw.sound_classic_bell
        "Gentle Tide" -> R.raw.sound_gentle_tide
        else -> null
    }

    /**
     * Allows only device-local content:// URIs or android.resource:// URIs scoped to this package.
     * Blocks file://, http://, https://, and other unexpected schemes.
     */
    fun parseSafeLocalMediaUri(context: Context, rawUri: String): Uri? {
        if (rawUri.isBlank()) return null
        val parsed = runCatching { rawUri.trim().toUri() }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.US) ?: return null
        return when (scheme) {
            ContentResolver.SCHEME_CONTENT -> parsed
            ContentResolver.SCHEME_ANDROID_RESOURCE -> {
                if (parsed.authority == context.packageName) parsed else null
            }
            else -> null
        }
    }

    fun resolveSoundUri(context: Context, soundName: String, customUri: String): Uri? {
        val safeCustom = parseSafeLocalMediaUri(context, customUri)
        if (safeCustom != null) return safeCustom
        val rawRes = soundRawRes(soundName)
        if (rawRes != null) {
            return Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$rawRes")
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    private fun buildAudioAttributes(context: Context, allowMediaFallback: Boolean): AudioAttributes {
        val useMedia = allowMediaFallback && runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am != null && am.getStreamVolume(AudioManager.STREAM_ALARM) == 0
        }.getOrDefault(false)
        return AudioAttributes.Builder()
            .setUsage(if (useMedia) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM)
            .setContentType(if (useMedia) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    internal fun createPreparedMediaPlayer(
        context: Context,
        soundName: String,
        customUri: String,
        looping: Boolean,
        allowMediaFallback: Boolean,
        onCompleted: ((MediaPlayer) -> Unit)? = null,
        onError: ((MediaPlayer) -> Unit)? = null
    ): MediaPlayer? {
        val appCtx = context.applicationContext
        val rawRes = if (customUri.isBlank()) soundRawRes(soundName) else null
        val player = MediaPlayer()
        return try {
            player.setAudioAttributes(buildAudioAttributes(appCtx, allowMediaFallback))
            if (rawRes != null) {
                appCtx.resources.openRawResourceFd(rawRes).use { afd ->
                    player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            } else {
                val uri = resolveSoundUri(appCtx, soundName, customUri)
                    ?: throw IllegalStateException("No sound URI resolved for $soundName")
                player.setDataSource(appCtx, uri)
            }
            player.isLooping = looping
            if (onCompleted != null) {
                player.setOnCompletionListener { mp -> onCompleted(mp) }
            }
            player.setOnErrorListener { mp, what, extra ->
                Log.w("AlarmScheduler", "MediaPlayer error for $soundName ($what, $extra)")
                onError?.invoke(mp)
                runCatching { mp.release() }
                true
            }
            player.prepare()
            player
        } catch (t: Throwable) {
            Log.w("AlarmScheduler", "Failed to prepare MediaPlayer (${t.javaClass.simpleName})")
            runCatching { player.release() }
            null
        }
    }

    fun previewTone(context: Context, soundName: String, customUri: String) {
        if (isLiveAlertBlockingPreview()) return
        val gen = synchronized(audioLock) {
            previewGeneration += 1L
            previewGeneration
        }
        stopPreviewInternal(bumpGeneration = false)

        val appCtx = context.applicationContext
        val player = createPreparedMediaPlayer(
            context = appCtx,
            soundName = soundName,
            customUri = customUri,
            looping = false,
            allowMediaFallback = true,
            onCompleted = { mp ->
                synchronized(audioLock) {
                    if (activePreviewPlayer === mp) activePreviewPlayer = null
                }
                runCatching { mp.release() }
            },
            onError = { mp ->
                synchronized(audioLock) {
                    if (activePreviewPlayer === mp) activePreviewPlayer = null
                }
            }
        )

        if (player != null) {
            val started = synchronized(audioLock) {
                if (gen != previewGeneration || isLiveAlertBlockingPreview()) {
                    false
                } else {
                    activePreviewPlayer?.let { prev ->
                        runCatching { prev.stop() }
                        runCatching { prev.release() }
                    }
                    activePreviewRingtone?.let { prev -> runCatching { prev.stop() } }
                    activePreviewRingtone = null
                    activePreviewPlayer = player
                    runCatching { player.start() }.isSuccess
                }
            }
            if (!started) {
                synchronized(audioLock) {
                    if (activePreviewPlayer === player) activePreviewPlayer = null
                }
                runCatching { player.release() }
            }
            return
        }

        // Fallback via RingtoneManager (handles Default or device-specific content URIs).
        runCatching {
            val uri = resolveSoundUri(appCtx, soundName, customUri) ?: return
            val rt = RingtoneManager.getRingtone(appCtx, uri) ?: return
            rt.audioAttributes = buildAudioAttributes(appCtx, allowMediaFallback = true)
            synchronized(audioLock) {
                if (gen != previewGeneration || isLiveAlertBlockingPreview()) return
                activePreviewRingtone?.let { prev -> runCatching { prev.stop() } }
                activePreviewRingtone = rt
                rt.play()
            }
        }.onFailure {
            Log.w("AlarmScheduler", "Fallback preview failed (${it.javaClass.simpleName})")
        }
    }

    fun stopPreview() {
        stopPreviewInternal(bumpGeneration = true)
    }

    private fun stopPreviewInternal(bumpGeneration: Boolean) {
        val (toStopPlayer, toStopRingtone) = synchronized(audioLock) {
            if (bumpGeneration) previewGeneration += 1L
            val p = activePreviewPlayer
            val r = activePreviewRingtone
            activePreviewPlayer = null
            activePreviewRingtone = null
            p to r
        }
        if (toStopPlayer != null) {
            runCatching { toStopPlayer.stop() }
            runCatching { toStopPlayer.release() }
        }
        if (toStopRingtone != null) {
            runCatching { toStopRingtone.stop() }
        }
    }

    fun startActiveRingtone(context: Context, soundName: String, customUri: String) {
        stopPreview()
        stopActiveRing()
        isAlertRinging = true
        val appCtx = context.applicationContext
        val player = createPreparedMediaPlayer(
            context = appCtx,
            soundName = soundName,
            customUri = customUri,
            looping = true,
            allowMediaFallback = false,
            onError = { mp ->
                synchronized(audioLock) {
                    if (activeRingPlayer === mp) activeRingPlayer = null
                }
            }
        )

        if (player != null) {
            synchronized(audioLock) {
                activeRingPlayer?.let { prev ->
                    runCatching { prev.stop() }
                    runCatching { prev.release() }
                }
                activeRingPlayer = player
                runCatching { player.start() }
            }
            return
        }

        runCatching {
            val uri = resolveSoundUri(appCtx, soundName, customUri) ?: return
            val rt = RingtoneManager.getRingtone(appCtx, uri) ?: return
            rt.audioAttributes = buildAudioAttributes(appCtx, allowMediaFallback = false)
            synchronized(audioLock) {
                activeRingtone?.let { prev -> runCatching { prev.stop() } }
                activeRingtone = rt
                rt.play()
            }
        }.onFailure {
            Log.w("AlarmScheduler", "Fallback ring failed (${it.javaClass.simpleName})")
        }
    }

    fun stopActiveRing() {
        val (player, rt) = synchronized(audioLock) {
            isAlertRinging = false
            val p = activeRingPlayer
            val r = activeRingtone
            activeRingPlayer = null
            activeRingtone = null
            p to r
        }
        if (player != null) {
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        if (rt != null) {
            runCatching { rt.stop() }
        }
    }

    fun stopAllAudio() {
        stopPreview()
        stopActiveRing()
    }

    val QUICK_SNOOZE_MINUTES = listOf(1, 2, 3, 5, 10, 15)

    fun formatSnoozeCount(count: Int): String =
        if (count < 0) "Forever" else "${count}×"

    fun ymdFromCalendar(cal: Calendar): Int =
        cal.get(Calendar.YEAR) * 10_000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)

    fun calendarFromYmd(ymd: Int, hour: Int, minute: Int): Calendar {
        val year = ymd / 10_000
        val month = ((ymd / 100) % 100) - 1
        val day = ymd % 100
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun utcMillisToYmd(utcMillis: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return ymdFromCalendar(cal)
    }

    fun ymdToUtcMillis(ymd: Int): Long {
        val year = ymd / 10_000
        val month = ((ymd / 100) % 100) - 1
        val day = ymd % 100
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
        }.timeInMillis
    }

    fun todayUtcStartMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return ymdToUtcMillis(ymdFromCalendar(local))
    }

    fun formatYmdShort(ymd: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = calendarFromYmd(ymd, 12, 0)
        val sameYear = targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
        val pattern = if (sameYear) "EEE, d MMM" else "EEE, d MMM yyyy"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(targetCal.time)
    }

    fun formatAlarmDateSummary(
        hour24: Int,
        minute: Int,
        repeatDaysMask: Int,
        targetDateYmd: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (repeatDaysMask != 0) {
            return formatRepeatSummary(repeatDaysMask)
        }
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val targetMillis = if (targetDateYmd > 0) {
            calendarFromYmd(targetDateYmd, hour24, minute).timeInMillis
        } else {
            val c = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (c.timeInMillis <= nowMillis + 1000L) c.add(Calendar.DAY_OF_YEAR, 1)
            c.timeInMillis
        }
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
        val targetYmd = ymdFromCalendar(targetCal)
        val formatted = formatYmdShort(targetYmd, nowMillis)
        return when (targetYmd) {
            ymdFromCalendar(todayCal) -> "Today – $formatted"
            ymdFromCalendar(tomorrowCal) -> "Tomorrow – $formatted"
            else -> formatted
        }
    }

    fun normalizeTargetDateForSave(
        hour24: Int,
        minute: Int,
        repeatDaysMask: Int,
        targetDateYmd: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (repeatDaysMask != 0 || targetDateYmd <= 0) return 0
        val candidate = calendarFromYmd(targetDateYmd, hour24, minute)
        if (candidate.timeInMillis <= nowMillis + 1000L) {
            return 0
        }
        return targetDateYmd
    }

    fun computeNextTriggerMillis(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }

        if (alarm.repeatDaysMask == 0 && alarm.targetDateYmd > 0) {
            val dated = calendarFromYmd(alarm.targetDateYmd, alarm.hour, alarm.minute)
            if (dated.timeInMillis > now.timeInMillis + 1000L) {
                return dated.timeInMillis
            }
        }

        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (candidate.timeInMillis <= now.timeInMillis + 1000L) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayBitIndex = check.get(Calendar.DAY_OF_WEEK) - 1
            if (alarm.isDayEnabled(dayBitIndex) && check.timeInMillis > now.timeInMillis + 1000L) {
                return check.timeInMillis
            }
        }
        return candidate.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
    }

    fun formatDurationCompact(durationMs: Long): String {
        val totalSec = durationMs.coerceAtLeast(0L) / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((targetMillis - nowMillis).coerceAtLeast(0L) + 30_000L) / 60_000L
        if (diffMin <= 0L) return "< 1m"
        val days = diffMin / (60 * 24)
        val hours = (diffMin % (60 * 24)) / 60
        val mins = diffMin % 60
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (mins > 0 || (days == 0L && hours == 0L)) append("${mins}m")
        }.trim()
    }

    /**
     * Same date: shows how much time is left ("Alarm in 3h 25m").
     * Different date: shows time and date ("Alarm set for 7:00 AM, Sat, 3 Jan").
     */
    fun formatAlarmSavedMessage(
        alarm: AlarmEntity,
        use24Hour: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val normalizedDate = normalizeTargetDateForSave(
            hour24 = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask,
            targetDateYmd = alarm.targetDateYmd,
            nowMillis = nowMillis
        )
        val normalizedAlarm = alarm.copy(enabled = true, targetDateYmd = normalizedDate)
        val nextTrigger = computeNextTriggerMillis(normalizedAlarm, nowMillis)
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        val sameDate = ymdFromCalendar(nowCal) == ymdFromCalendar(targetCal)
        return if (sameDate) {
            "Alarm in ${formatCountdown(nextTrigger, nowMillis)}"
        } else {
            val (t, ap) = formatTimeParts(alarm.hour, alarm.minute, use24Hour)
            val timeText = if (ap.isBlank()) t else "$t $ap"
            val dateText = formatYmdShort(ymdFromCalendar(targetCal), nowMillis)
            "Alarm set for $timeText, $dateText"
        }
    }

    fun formatAlarmEditorCountdown(
        hour24: Int,
        minute: Int,
        repeatDaysMask: Int,
        targetDateYmd: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        val draft = AlarmEntity(
            hour = hour24.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            enabled = true,
            repeatDaysMask = repeatDaysMask,
            targetDateYmd = normalizeTargetDateForSave(hour24, minute, repeatDaysMask, targetDateYmd, nowMillis)
        )
        val nextTrigger = computeNextTriggerMillis(draft, nowMillis)
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance().apply { timeInMillis = nextTrigger }
        return if (ymdFromCalendar(nowCal) == ymdFromCalendar(targetCal)) {
            "Rings in ${formatCountdown(nextTrigger, nowMillis)}"
        } else {
            null
        }
    }

    fun formatRepeatSummary(mask: Int): String {
        if (mask == 0) return "Once"
        if (mask == 0b1111111) return "Daily"
        if (mask == 0b0111110) return "Weekdays"
        if (mask == 0b1000001) return "Weekends"
        val labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        return labels.mapIndexedNotNull { idx, name ->
            if ((mask and (1 shl idx)) != 0) name else null
        }.joinToString(" ")
    }

    fun formatTimeParts(hour24: Int, minute: Int, use24Hour: Boolean = false): Pair<String, String> {
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour24, minute) to ""
        }
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d", h12, minute) to amPm
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity) {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = computeNextTriggerMillis(alarm)
        val pending = createAlarmPendingIntent(context, alarm)
        scheduleExactSafe(alarmManager, triggerAt, pending, useAlarmClock = true)
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        label: String,
        snoozeMinutes: Int,
        remainingCount: Int, // -1 = Forever, >0 = remaining
        vibrate: Boolean,
        soundName: String = "Default",
        soundUri: String = ""
    ) {
        if (remainingCount == 0) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeSnooze = snoozeMinutes.coerceIn(1, 60)
        val triggerAt = System.currentTimeMillis() + safeSnooze * 60_000L
        val nextRemaining = if (remainingCount < 0) -1 else (remainingCount - 1).coerceIn(0, 10)
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_FIRE
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label.ifBlank { "Alarm" })
            putExtra(EXTRA_SNOOZE_MIN, safeSnooze)
            putExtra(EXTRA_SNOOZE_REMAINING, nextRemaining)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_SOUND_NAME, soundName)
            putExtra(EXTRA_SOUND_URI, soundUri)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + 10_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactSafe(alarmManager, triggerAt, pending, useAlarmClock = false)
    }

    fun scheduleTimer(
        context: Context,
        timerId: Long,
        label: String,
        endAtEpochMs: Long,
        soundName: String = "Default",
        soundUri: String = "",
        durationMs: Long = 0L
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TIMER_FIRE
            putExtra(EXTRA_TIMER_ID, timerId)
            putExtra(EXTRA_ALARM_LABEL, label.ifBlank { "Timer" })
            putExtra(EXTRA_SOUND_NAME, soundName)
            putExtra(EXTRA_SOUND_URI, soundUri)
            putExtra(EXTRA_TIMER_DURATION_MS, durationMs.coerceAtLeast(0L))
        }
        val pending = PendingIntent.getBroadcast(
            context,
            timerId.toInt() + 30_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactSafe(alarmManager, endAtEpochMs, pending, useAlarmClock = false)
    }

    fun cancelTimer(context: Context, timerId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply { action = ACTION_TIMER_FIRE }
        val pending = PendingIntent.getBroadcast(
            context,
            timerId.toInt() + 30_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val mainIntent = Intent(context, AlarmReceiver::class.java).apply { action = ACTION_ALARM_FIRE }
        val mainPending = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(mainPending)
        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply { action = ACTION_ALARM_FIRE }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + 10_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(snoozePending)
    }

    private fun scheduleExactSafe(
        alarmManager: AlarmManager,
        triggerAt: Long,
        pending: PendingIntent,
        useAlarmClock: Boolean
    ) {
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                if (useAlarmClock) {
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, pending), pending)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun createAlarmPendingIntent(context: Context, alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_FIRE
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_SNOOZE_MIN, alarm.snoozeMinutes.coerceIn(1, 60))
            putExtra(EXTRA_SNOOZE_REMAINING, alarm.snoozeMaxCount.coerceIn(-1, 10))
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_SOUND_NAME, alarm.soundName)
            putExtra(EXTRA_SOUND_URI, alarm.soundUri)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
