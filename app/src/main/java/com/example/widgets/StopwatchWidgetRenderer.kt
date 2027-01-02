package com.example.widgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.WidgetPresetEntity
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal object StopwatchWidgetRenderer {

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        preset: WidgetPresetEntity,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int,
        secondaryColor: Int,
        elapsedMs: Long,
        lapMs: Long,
        lapCount: Int
    ) {
        val scale = preset.textScale.coerceIn(0.7f, 1.35f)
        val totalSec = elapsedMs / 1000L
        val mm = (totalSec / 60L) % 60L
        val ss = totalSec % 60L
        val cs = (elapsedMs % 1000L) / 10L
        val mainTime = String.format(Locale.US, "%02d:%02d", mm, ss)
        val csText = String.format(Locale.US, ".%02d", cs)
        val lapSec = lapMs / 1000L
        val lapStr = String.format(Locale.US, "%02d:%02d.%02d", (lapSec / 60L) % 60L, lapSec % 60L, (lapMs % 1000L) / 10L)
        val label = preset.customLabel.ifBlank { "LAP $lapCount" }
        val secSweep = ((elapsedMs % 60_000L) / 60_000f) * 360f

        drawChronoDial(canvas, w, h, mainTime, csText, lapStr, label, secSweep, typeface, textColor, accentColor, secondaryColor, scale)
    }

    private fun drawChronoDial(
        canvas: Canvas,
        w: Float,
        h: Float,
        main: String,
        cs: String,
        lapStr: String,
        label: String,
        sweep: Float,
        tf: Typeface,
        text: Int,
        accent: Int,
        secondary: Int,
        scale: Float
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.42f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textAlign = Paint.Align.CENTER
        }

        // 60 fine stopwatch ticks
        for (i in 0 until 60) {
            val a = (i * 6.0 - 90.0) * PI / 180.0
            val major = i % 5 == 0
            p.color = if (i * 6f <= sweep) accent else scaleAlpha(secondary, if (major) 0.55f else 0.25f)
            p.strokeWidth = if (major) 5f else 2f
            p.strokeCap = Paint.Cap.ROUND
            val inner = if (major) r * 0.80f else r * 0.88f
            canvas.drawLine(
                cx + (cos(a) * inner).toFloat(),
                cy + (sin(a) * inner).toFloat(),
                cx + (cos(a) * r * 0.96f).toFloat(),
                cy + (sin(a) * r * 0.96f).toFloat(),
                p
            )
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f
        p.strokeCap = Paint.Cap.ROUND
        p.color = accent
        canvas.drawArc(RectF(cx - r * 0.72f, cy - r * 0.72f, cx + r * 0.72f, cy + r * 0.72f), -90f, sweep, false, p)
        p.style = Paint.Style.FILL

        val innerDiam = r * 1.24f
        val upperLabel = label.uppercase(Locale.US)
        p.color = secondary
        p.fitTextSize(upperLabel, innerDiam * 0.72f, min(w, h) * 0.08f)
        canvas.drawText(upperLabel, cx, cy - r * 0.30f, p)
        p.color = text
        p.fitTextSize(main, innerDiam, min(w, h) * 0.22f * scale)
        canvas.drawText(main, cx, p.verticalCenterY(cy), p)
        p.color = accent
        p.fitTextSize(cs, innerDiam * 0.65f, min(w, h) * 0.11f * scale)
        canvas.drawText(cs, cx, cy + r * 0.30f, p)
        val lapTxt = "LAP $lapStr"
        p.color = secondary
        p.fitTextSize(lapTxt, innerDiam * 0.78f, min(w, h) * 0.07f)
        canvas.drawText(lapTxt, cx, cy + r * 0.50f, p)
    }

    private fun scaleAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
