package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.WidgetPresetEntity
import com.example.ui.theme.resolveAndroidTypeface
import com.example.world.OfflineWeatherEngine
import com.example.world.SolarCalculator
import com.example.world.WorldCitiesData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.min

object WidgetBitmapRenderer {

    fun render(
        context: Context,
        styleId: String,
        preset: WidgetPresetEntity,
        epochMillis: Long,
        widthPx: Int = 520,
        heightPx: Int = 520,
        timerRemainingMs: Long = 15 * 60_000L,
        timerTotalMs: Long = 25 * 60_000L,
        timerLabel: String = "",
        stopwatchElapsedMs: Long = 154_560L,
        stopwatchLapMs: Long = 48_210L,
        stopwatchLapCount: Int = 3
    ): Bitmap {
        val safeW = widthPx.coerceIn(180, 1024)
        val safeH = heightPx.coerceIn(180, 1024)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val spec = WidgetCatalog.getSpec(styleId)
        val typeface = resolveAndroidTypeface(context, preset.fontKey)

        val zoneCity = WorldCitiesData.cities.firstOrNull { it.zoneId == preset.zoneId }
        val tz = if (preset.zoneId.isNotBlank()) {
            SolarCalculator.resolveTimeZone(preset.zoneId, zoneCity?.longitude ?: 0.0)
        } else {
            java.util.TimeZone.getDefault()
        }
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }

        val textColor = applyOpacity(preset.textColorArgb.toInt(), preset.textOpacity)
        val accentColor = applyOpacity(preset.accentColorArgb.toInt(), preset.accentOpacity)
        val secondaryColor = applyOpacity(preset.secondaryColorArgb.toInt(), preset.secondaryOpacity)
        val bgColor = applyOpacity(preset.backgroundColorArgb.toInt(), preset.backgroundOpacity)
        val borderColor = applyOpacity(preset.borderColorArgb.toInt(), preset.borderOpacity)
        val borderPx = preset.borderWidthDp.coerceIn(0f, 8f) * 2.2f
        val cornerPx = (preset.cornerRadiusDp / 160f) * min(safeW, safeH)
        val inset = 6f + borderPx * 0.5f

        val rect = RectF(inset, inset, safeW - inset, safeH - inset)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        if (borderPx > 0.2f) {
            canvas.drawRoundRect(
                rect,
                cornerPx,
                cornerPx,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = borderPx
                    color = borderColor
                }
            )
        }

        when (spec.type) {
            WidgetType.ANALOG -> AnalogWidgetRenderer.draw(
                canvas, safeW.toFloat(), safeH.toFloat(),
                cal, preset, typeface, textColor, accentColor
            )
            WidgetType.DAY_DATE -> DayDateWidgetRenderer.draw(
                canvas, safeW.toFloat(), safeH.toFloat(),
                cal, preset, typeface, textColor, accentColor, secondaryColor
            )
            WidgetType.DIGITAL -> {
                val weatherCity = zoneCity ?: WorldCitiesData.cities.first { it.id == "dhaka" }
                val solar = SolarCalculator.getSolarInfo(weatherCity.latitude, weatherCity.longitude, tz.id, epochMillis)
                val weather = OfflineWeatherEngine.estimateWeather(weatherCity.latitude, weatherCity.longitude, tz.id, epochMillis, solar)
                val dateStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { timeZone = tz }.format(Date(epochMillis))
                drawDigitalStyle(
                    canvas, safeW.toFloat(), safeH.toFloat(),
                    cal, preset, typeface, textColor, accentColor, secondaryColor,
                    dateStr, "${weather.displayShortTemp(true)} ${weather.condition.shortLabel}"
                )
            }
            WidgetType.TIMER -> drawTimerStyle(
                canvas, safeW.toFloat(), safeH.toFloat(),
                preset, typeface, textColor, accentColor,
                timerRemainingMs, timerTotalMs.coerceAtLeast(1L),
                preset.customLabel.ifBlank { timerLabel.ifBlank { "TIMER" } }
            )
            WidgetType.STOPWATCH -> StopwatchWidgetRenderer.draw(
                canvas, safeW.toFloat(), safeH.toFloat(),
                preset, typeface, textColor, accentColor, secondaryColor,
                stopwatchElapsedMs, stopwatchLapMs, stopwatchLapCount
            )
        }
        return bitmap
    }

    private fun drawTimerStyle(
        canvas: Canvas,
        w: Float,
        h: Float,
        preset: WidgetPresetEntity,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int,
        remainingMs: Long,
        totalMs: Long,
        label: String
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.40f
        val innerR = r * 0.78f
        val innerDiam = innerR * 1.66f
        val progress = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        val totalSec = (remainingMs + 999L) / 1000L
        val mm = (totalSec / 60L) % 60L
        val hh = totalSec / 3600L
        val ss = totalSec % 60L
        val timeText = if (hh > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hh, mm, ss)
        } else {
            String.format(Locale.US, "%02d:%02d", mm, ss)
        }
        val upperLabel = label.uppercase(Locale.US)
        val scale = preset.textScale.coerceIn(0.7f, 1.4f)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }

        // Minimal glowing ring countdown
        p.style = Paint.Style.STROKE
        p.strokeWidth = 18f
        p.strokeCap = Paint.Cap.ROUND
        p.color = withAlpha(textColor, 40)
        canvas.drawCircle(cx, cy, r, p)
        p.color = withAlpha(accentColor, 70)
        p.strokeWidth = 28f
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, progress * 360f, false, p)
        p.color = accentColor
        p.strokeWidth = 14f
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, progress * 360f, false, p)
        p.style = Paint.Style.FILL
        p.color = textColor
        p.fitTextSize(timeText, innerDiam, min(w, h) * 0.22f * scale)
        canvas.drawText(timeText, cx, p.verticalCenterY(cy + r * 0.04f), p)
        p.color = withAlpha(accentColor, 220)
        p.fitTextSize(upperLabel, innerDiam * 0.78f, min(w, h) * 0.08f)
        canvas.drawText(upperLabel, cx, cy - r * 0.36f, p)
    }

    private fun drawDigitalStyle(
        canvas: Canvas,
        w: Float,
        h: Float,
        cal: Calendar,
        preset: WidgetPresetEntity,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int,
        secondaryColor: Int,
        dateStr: String,
        weatherStr: String
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val safeW = w * 0.82f
        val scale = preset.textScale.coerceIn(0.7f, 1.4f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }

        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val hDisp = if (preset.is24Hour) {
            String.format(Locale.US, "%02d", h24)
        } else {
            String.format(Locale.US, "%02d", if (h24 % 12 == 0) 12 else h24 % 12)
        }
        val mDisp = String.format(Locale.US, "%02d", min)
        val sDisp = String.format(Locale.US, "%02d", sec)
        val timeHM = "$hDisp:$mDisp"
        val timeHMS = "$hDisp:$mDisp:$sDisp"
        val amPm = if (h24 >= 12) "PM" else "AM"
        val label = preset.customLabel.ifBlank { preset.cityName }
        val baseSize = min(w, h) * 0.25f * scale

        if (label.isNotBlank()) {
            val upLbl = label.uppercase(Locale.US)
            p.color = accentColor
            p.fitTextSize(upLbl, safeW, baseSize * 0.26f)
            canvas.drawText(upLbl, cx, cy - h * 0.22f, p)
        }
        val tStr = if (preset.showSeconds) timeHMS else timeHM
        p.color = textColor
        p.fitTextSize(tStr, safeW, baseSize * 1.12f)
        canvas.drawText(tStr, cx, p.verticalCenterY(cy), p)
        if (!preset.is24Hour) {
            p.color = accentColor
            p.fitTextSize(amPm, safeW, baseSize * 0.28f)
            canvas.drawText(amPm, cx, cy + h * 0.22f, p)
        }
        drawFooterMeta(canvas, cx, h * 0.86f, safeW, dateStr, weatherStr, preset, secondaryColor, baseSize * 0.24f, p)
    }

    private fun drawFooterMeta(
        canvas: Canvas,
        cx: Float,
        y: Float,
        maxWidth: Float,
        dateStr: String,
        weatherStr: String,
        preset: WidgetPresetEntity,
        detailColor: Int,
        textSize: Float,
        paint: Paint
    ) {
        val parts = buildList {
            if (preset.showDate) add(dateStr)
            if (preset.showWeather) add(weatherStr)
        }
        if (parts.isEmpty()) return
        val joined = parts.joinToString(" • ")
        paint.textAlign = Paint.Align.CENTER
        paint.fitTextSize(joined, maxWidth, textSize)
        paint.color = detailColor
        canvas.drawText(joined, cx, y, paint)
    }

    private fun applyOpacity(color: Int, opacity: Float): Int =
        Color.argb((opacity.coerceIn(0f, 1f) * 255).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private fun withAlpha(color: Int, alpha: Int): Int {
        val scaled = ((Color.alpha(color) / 255f) * alpha.coerceIn(0, 255)).toInt().coerceIn(0, 255)
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color))
    }
}

internal fun Paint.fitTextSize(
    text: String,
    maxWidth: Float,
    desiredSize: Float,
    minSize: Float = 8f
): Float {
    if (text.isEmpty() || maxWidth <= 0f) {
        textSize = desiredSize
        return desiredSize
    }
    textSize = desiredSize
    val measured = measureText(text)
    if (measured > maxWidth) {
        textSize = (desiredSize * (maxWidth / measured) * 0.96f).coerceAtLeast(minSize)
    }
    return textSize
}

internal fun Paint.verticalCenterY(centerY: Float): Float {
    val fm = fontMetrics
    return centerY - (fm.ascent + fm.descent) / 2f
}

internal fun contrastingInk(bgColor: Int): Int {
    val r = Color.red(bgColor) / 255f
    val g = Color.green(bgColor) / 255f
    val b = Color.blue(bgColor) / 255f
    val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
    return if (lum > 0.56f) Color.BLACK else Color.WHITE
}
