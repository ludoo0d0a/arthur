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

/** Bakes one frozen frame of Lavis bruit curl for Auto/Ambient album art. */
internal object CurlNoiseWashStill {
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
        val rnd = Random(generation xor 259L * 0x9E3779B9L)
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
        for (i in 0 until 36) {
            val tint = palette.colorAt(i)
            val alpha = ((0.28f + 0.14f * sin(time + i)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * (0.004f + (i % 5) * 0.0015f)
            val path = android.graphics.Path()
            var x = w * rnd.nextFloat()
            var y = h * rnd.nextFloat()
            path.moveTo(x, y)
            for (s in 0 until 14) {
                val a = time * 0.3f + i * 0.4f + s * 0.35f + sin(x * 0.01f + y * 0.01f)
                x += cos(a) * minDim * 0.035f
                y += sin(a) * minDim * 0.035f
                path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
