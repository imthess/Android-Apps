package com.example.widgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.WidgetPresetEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

internal object DayDateWidgetRenderer {

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        cal: Calendar,
        preset: WidgetPresetEntity,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int,
        secondaryColor: Int
    ) {
        val scale = preset.textScale.coerceIn(0.7f, 1.35f)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val hDisp = if (preset.is24Hour) {
            String.format(Locale.US, "%02d", h24)
        } else {
            String.format(Locale.US, "%02d", if (h24 % 12 == 0) 12 else h24 % 12)
        }
        val mDisp = String.format(Locale.US, "%02d", min)
        val timeStr = "$hDisp:$mDisp"

        val monthFull = SimpleDateFormat("MMMM", Locale.getDefault())
            .apply { timeZone = cal.timeZone }
            .format(cal.time)
            .uppercase(Locale.US)
        val dayNum = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))

        drawWeekStrip(
            canvas,
            w,
            h,
            cal,
            timeStr,
            monthFull,
            dayNum,
            typeface,
            textColor,
            accentColor,
            scale,
            secondaryColor
        )
    }

    // Minimal Week Strip — clean clock with 7-day strip highlighting today
    private fun drawWeekStrip(
        canvas: Canvas,
        w: Float,
        h: Float,
        cal: Calendar,
        timeStr: String,
        monthFull: String,
        dayNum: String,
        tf: Typeface,
        text: Int,
        accent: Int,
        scale: Float,
        detail: Int
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val safeW = w * 0.82f
        val hdr = "$monthFull $dayNum"
        p.color = withAlpha(accent, 225)
        p.fitTextSize(hdr, safeW, min(w, h) * 0.085f * scale)
        canvas.drawText(hdr, w / 2f, h * 0.22f, p)

        p.color = text
        p.fitTextSize(timeStr, safeW, min(w, h) * 0.30f * scale)
        canvas.drawText(timeStr, w / 2f, p.verticalCenterY(h * 0.46f), p)

        // 7-day pill strip
        val stripDays = listOf("S", "M", "T", "W", "T", "F", "S")
        val today = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
        val startX = w * 0.09f
        val pillW = (w - 2 * startX) / 7f
        val barTop = h * 0.67f
        val barBot = h * 0.87f
        p.color = withAlpha(text, 18)
        canvas.drawRoundRect(RectF(startX, barTop, w - startX, barBot), 24f, 24f, p)

        val dotR = min(pillW * 0.42f, (barBot - barTop) * 0.44f)
        p.fitTextSize("W", pillW * 0.70f, min(min(w, h) * 0.095f, (barBot - barTop) * 0.56f))
        stripDays.forEachIndexed { idx, letter ->
            val cx = startX + pillW * idx + pillW / 2f
            val cy = (barTop + barBot) / 2f
            if (idx == today) {
                p.color = accent
                canvas.drawCircle(cx, cy, dotR, p)
                p.color = contrastingInk(accent)
            } else {
                p.color = detail
            }
            canvas.drawText(letter, cx, p.verticalCenterY(cy), p)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        val scaled = ((Color.alpha(color) / 255f) * alpha.coerceIn(0, 255)).toInt().coerceIn(0, 255)
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color))
    }
}
