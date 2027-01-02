package com.example.widgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.data.WidgetPresetEntity
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal object AnalogWidgetRenderer {

    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        cal: Calendar,
        preset: WidgetPresetEntity,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.42f
        val sec = cal.get(Calendar.SECOND)
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f
        val scale = preset.textScale.coerceIn(0.7f, 1.35f)
        val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()

        drawMonoAtelier(canvas, cx, cy, r, hr, min, sec, dayNum, preset, typeface, textColor, accentColor, scale)
    }

    // Monochrome Atelier — minimal dial with raised inner plinth and single accent tip
    private fun drawMonoAtelier(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        hr: Float,
        min: Float,
        sec: Int,
        dayNum: String,
        preset: WidgetPresetEntity,
        tf: Typeface,
        text: Int,
        accent: Int,
        scale: Float
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Raised inner circular plinth
        p.color = withAlpha(text, 14)
        canvas.drawCircle(cx, cy, r * 0.64f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f
        p.color = withAlpha(text, 38)
        canvas.drawCircle(cx, cy, r * 0.64f, p)
        p.style = Paint.Style.FILL

        // Fine architectural batons
        for (i in 0 until 12) {
            val a = (i * 30.0 - 90.0) * PI / 180.0
            val inner = if (i % 3 == 0) r * 0.72f else r * 0.84f
            p.color = withAlpha(text, if (i % 3 == 0) 240 else 100)
            p.strokeWidth = if (i % 3 == 0) 5.5f else 2.2f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(
                cx + (cos(a) * inner).toFloat(),
                cy + (sin(a) * inner).toFloat(),
                cx + (cos(a) * r * 0.92f).toFloat(),
                cy + (sin(a) * r * 0.92f).toFloat(),
                p
            )
        }

        if (preset.showDate) {
            p.color = withAlpha(text, 195)
            p.textAlign = Paint.Align.CENTER
            p.typeface = tf
            p.textSize = r * 0.13f * scale
            canvas.drawText(dayNum, cx, cy + r * 0.44f, p)
        }

        drawSolidRoundedHand(canvas, cx, cy, hr * 30.0, r * 0.48f, r * 0.068f, text)
        drawSolidRoundedHand(canvas, cx, cy, min * 6.0, r * 0.78f, r * 0.044f, text)
        if (preset.showSeconds) {
            val sa = (sec * 6.0 - 90.0) * PI / 180.0
            p.color = withAlpha(text, 190)
            p.strokeWidth = 2.5f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(
                cx - (cos(sa) * r * 0.18f).toFloat(),
                cy - (sin(sa) * r * 0.18f).toFloat(),
                cx + (cos(sa) * r * 0.84f).toFloat(),
                cy + (sin(sa) * r * 0.84f).toFloat(),
                p
            )
            p.color = accent
            canvas.drawCircle(
                cx + (cos(sa) * r * 0.84f).toFloat(),
                cy + (sin(sa) * r * 0.84f).toFloat(),
                7.5f,
                p
            )
        }
        p.color = text
        canvas.drawCircle(cx, cy, r * 0.055f, p)
        p.color = accent
        canvas.drawCircle(cx, cy, r * 0.022f, p)
    }

    private fun drawSolidRoundedHand(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        deg: Double,
        length: Float,
        width: Float,
        color: Int
    ) {
        val a = (deg - 90.0) * PI / 180.0
        val ex = cx + (cos(a) * length).toFloat()
        val ey = cy + (sin(a) * length).toFloat()
        val bx = cx - (cos(a) * length * 0.14f).toFloat()
        val by = cy - (sin(a) * length * 0.14f).toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(bx, by, ex, ey, p)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        val scaled = ((Color.alpha(color) / 255f) * alpha.coerceIn(0, 255)).toInt().coerceIn(0, 255)
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color))
    }
}
