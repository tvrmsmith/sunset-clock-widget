package dev.sunsetclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader

/**
 * Hand-drawn neon digits: a thick rounded stroke drawn as a glowing gradient outline around a
 * translucent gradient fill, like the icon pack. Digits sit in equal-width cells, so the clock is
 * symmetric and has a plain zero.
 */
object OutlineClock {
    private val COLORS = intArrayOf(0xFFFFC247.toInt(), 0xFFFF6A1A.toInt(), 0xFFFF2E7E.toInt())
    private val POSITIONS = floatArrayOf(0f, 0.52f, 1f)
    private const val GLOW_COLOR = 0x80FF2E7E.toInt()

    /**
     * @param text like "06 11"; digits are drawn in cells, a space is a gap
     * @param sizeDp digit height in dp
     * @param strokeEm thickness of the digit stroke, as a fraction of the digit height
     * @param outlineEm thickness of the glowing edge, as a fraction of the digit height
     * @param fillAlpha opacity (0..1) of the gradient fill inside the outline
     */
    fun render(
        context: Context,
        text: String,
        sizeDp: Float = 88f,
        strokeEm: Float = 0.17f,
        outlineEm: Float = 0.022f,
        fillAlpha: Float = 0.40f,
        trackingEm: Float = 0.22f,
        gapEm: Float = 0.40f,
        glowDp: Float = 12f,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = sizeDp * density
        val strokeW = strokeEm * size
        val edgeW = outlineEm * size
        val glowPx = glowDp * density
        val pad = glowPx * 1.8f + 2f

        val step = size * (DigitShapes.CELL_WIDTH + trackingEm)
        val advances = text.map { if (it == ' ') gapEm * size else step }
        val total = advances.sum() - trackingEm * size

        val width = (total + strokeW + pad * 2).toInt().coerceAtLeast(1)
        val height = (size + strokeW + pad * 2).toInt().coerceAtLeast(1)
        val x0 = pad + strokeW / 2f
        val y0 = pad + strokeW / 2f

        val path = Path()
        var x = x0
        for ((i, ch) in text.withIndex()) {
            val strokes = DigitShapes.STROKES[ch]
            if (strokes != null) {
                for (pts in strokes) {
                    path.moveTo(x + pts[0] * size, y0 + pts[1] * size)
                    var k = 2
                    while (k < pts.size) {
                        path.lineTo(x + pts[k] * size, y0 + pts[k + 1] * size)
                        k += 2
                    }
                }
            }
            x += advances[i]
        }
        val gradient = LinearGradient(
            0f, y0 - strokeW / 2f, 0f, y0 + size + strokeW / 2f, COLORS, POSITIONS, Shader.TileMode.CLAMP,
        )
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Glow behind everything
        if (glowPx > 0f) {
            val glow = Paint(base).apply {
                strokeWidth = strokeW
                color = GLOW_COLOR
                maskFilter = BlurMaskFilter(glowPx, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawPath(path, glow)
        }

        // Shape layer: solid gradient stroke, hollow out the inside, then add the translucent fill.
        val shape = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val sc = Canvas(shape)
        val outer = Paint(base).apply { strokeWidth = strokeW; shader = gradient }
        sc.drawPath(path, outer)
        val innerWidth = (strokeW - 2f * edgeW).coerceAtLeast(1f)
        val clear = Paint(base).apply {
            strokeWidth = innerWidth
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        sc.drawPath(path, clear)
        val fill = Paint(base).apply {
            strokeWidth = innerWidth
            shader = gradient
            alpha = (fillAlpha * 255f).toInt()
        }
        sc.drawPath(path, fill)

        canvas.drawBitmap(shape, 0f, 0f, null)
        shape.recycle()
        return result
    }
}
