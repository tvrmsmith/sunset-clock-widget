package dev.sunsetclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Draws the clock digits into a bitmap with the sunset gradient (amber, orange, pink) and a
 * soft pink glow. Widgets can't put a gradient on live text, so the widget shows this image
 * and MinuteTicker redraws it every minute.
 */
object ClockRenderer {
    private val COLORS = intArrayOf(0xFFFFC247.toInt(), 0xFFFF6A1A.toInt(), 0xFFFF2E7E.toInt())
    private val POSITIONS = floatArrayOf(0f, 0.52f, 1f)
    private val GLOW_COLOR = 0x99FF2E7E.toInt()

    /** One line like "11:14", or two lines (hour, minute) for the stacked style. */
    fun timeLines(context: Context, stacked: Boolean): List<String> {
        val now = Date()
        val is24 = DateFormat.is24HourFormat(context)
        val locale = Locale.getDefault()
        return if (stacked) {
            listOf(
                SimpleDateFormat(if (is24) "HH" else "h", locale).format(now),
                SimpleDateFormat("mm", locale).format(now),
            )
        } else {
            // No colon: a plain space separates hour and minute.
            listOf(SimpleDateFormat(if (is24) "HH mm" else "hh mm", locale).format(now))
        }
    }

    /**
     * @param sizeDp font size in dp
     * @param lineHeight distance between baselines of consecutive lines, as a multiple of sizeDp
     * @param letterSpacingEm extra letter spacing in em (can be negative)
     * @param glowDp blur radius of the pink glow behind the digits, 0 for none
     * @param gapEm when >= 0, a line like "06 11" is split at the space and drawn with this gap
     *        (in em) instead of the font's own space width. Useful for monospace fonts.
     */
    fun render(
        context: Context,
        lines: List<String>,
        typeface: Typeface,
        sizeDp: Float,
        lineHeight: Float,
        letterSpacingEm: Float,
        glowDp: Float,
        gapEm: Float = -1f,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val sizePx = sizeDp * density
        val glowPx = glowDp * density
        val pad = if (glowPx > 0f) (glowPx * 1.8f).toInt() + 2 else 2

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = typeface
        paint.textSize = sizePx
        paint.letterSpacing = letterSpacingEm
        paint.textAlign = Paint.Align.CENTER

        // Size the bitmap to the digits themselves (not the font's ascent and descent).
        val digits = Rect()
        paint.getTextBounds("0123456789", 0, 10, digits)
        val glyphHeight = digits.height().toFloat()
        val lineStep = sizePx * lineHeight

        var textWidth = 0f
        for (line in lines) textWidth = maxOf(textWidth, lineWidth(paint, line, gapEm, sizePx))

        val width = (textWidth + pad * 2).toInt().coerceAtLeast(1)
        val height = (glyphHeight + lineStep * (lines.size - 1) + pad * 2).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        paint.shader = LinearGradient(
            0f, pad.toFloat(), 0f, (height - pad).toFloat(), COLORS, POSITIONS, Shader.TileMode.CLAMP,
        )

        val glowPaint = Paint(paint)
        glowPaint.shader = null
        glowPaint.color = GLOW_COLOR
        if (glowPx > 0f) glowPaint.maskFilter = BlurMaskFilter(glowPx, BlurMaskFilter.Blur.NORMAL)

        val centerX = width / 2f
        val firstBaseline = pad - digits.top.toFloat()
        for ((index, line) in lines.withIndex()) {
            val y = firstBaseline + lineStep * index
            if (gapEm >= 0f && line.contains(' ')) {
                val (left, right) = line.split(' ', limit = 2)
                val gap = gapEm * sizePx
                val leftW = paint.measureText(left)
                val rightW = paint.measureText(right)
                val x0 = centerX - (leftW + gap + rightW) / 2f
                paint.textAlign = Paint.Align.LEFT
                glowPaint.textAlign = Paint.Align.LEFT
                for ((text, x) in listOf(left to x0, right to x0 + leftW + gap)) {
                    if (glowPx > 0f) canvas.drawText(text, x, y, glowPaint)
                    canvas.drawText(text, x, y, paint)
                }
                paint.textAlign = Paint.Align.CENTER
                glowPaint.textAlign = Paint.Align.CENTER
            } else {
                if (glowPx > 0f) canvas.drawText(line, centerX, y, glowPaint)
                canvas.drawText(line, centerX, y, paint)
            }
        }
        return bitmap
    }

    private fun lineWidth(paint: Paint, line: String, gapEm: Float, sizePx: Float): Float {
        if (gapEm >= 0f && line.contains(' ')) {
            val (left, right) = line.split(' ', limit = 2)
            return paint.measureText(left) + gapEm * sizePx + paint.measureText(right)
        }
        return paint.measureText(line)
    }
}
