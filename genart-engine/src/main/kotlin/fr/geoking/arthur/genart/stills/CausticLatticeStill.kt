package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.GenartStillFx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Bakes one frozen frame of Treillis de caustiques for Auto/Ambient album art. */
internal object CausticLatticeStill {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    fun draw(
        canvas: Canvas,
        size: Int,
        generation: Long,
        phase: Float,
        rotationDeg: Float,
        pulse: Float,
        palette: AnimationPalette,
    ) {
        val rnd = Random(generation xor 282L * 0x9E3779B9L)
        val w = size.toFloat()
        val h = size.toFloat()
        val minDim = minOf(w, h)
        val dim = if (palette.isVividOrMulti) {
            0.82f + 0.18f * pulse
        } else if (palette.isAmbientDark) {
            0.58f + 0.32f * pulse
        } else {
            0.72f + 0.28f * pulse
        }
        val em = GenartStillFx.energyMul(palette)
        val cx = w * 0.5f
        val cy = h * 0.48f
        val time = phase + rotationDeg * 0.01f

        GenartStillFx.drawMoodBackdrop(canvas, size, palette, pulse)

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = minDim * 0.01f
        for (i in 0 until 8) {
            val tint = palette.colorAt(i)
            val alpha = ((0.2f + 0.15f * sin(time + i)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            val path = android.graphics.Path()
            val y0 = h * (0.2f + i * 0.08f)
            path.moveTo(0f, y0)
            var x = 0f
            while (x <= w) {
                val n = sin(x * 0.02f + time + i) + 0.5f * sin(x * 0.045f - time * 0.7f + i * 0.5f)
                path.lineTo(x, y0 + n * minDim * 0.04f)
                x += minDim * 0.02f
            }
            canvas.drawPath(path, paint)
        }
        // vertical interference
        for (i in 0 until 6) {
            val tint = palette.colorAt(i + 2)
            val alpha = ((0.12f + 0.1f * cos(time + i)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            val path = android.graphics.Path()
            val x0 = w * (0.15f + i * 0.12f)
            path.moveTo(x0, 0f)
            var y = 0f
            while (y <= h) {
                val n = sin(y * 0.02f - time + i)
                path.lineTo(x0 + n * minDim * 0.035f, y)
                y += minDim * 0.02f
            }
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
