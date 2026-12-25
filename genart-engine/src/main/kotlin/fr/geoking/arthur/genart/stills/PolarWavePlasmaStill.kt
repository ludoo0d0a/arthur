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

/** Bakes one frozen frame of Plasma ondes polaires for Auto/Ambient album art. */
internal object PolarWavePlasmaStill {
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
        val rnd = Random(generation xor 264L * 0x9E3779B9L)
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
        for (i in 0 until 14) {
            val tint = palette.colorAt(i)
            val alpha = ((0.2f + 0.15f * sin(time + i)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.01f
            val r = minDim * (0.08f + i * 0.045f)
            canvas.drawCircle(cx + cos(time + i) * minDim * 0.02f, cy, r, paint)
        }
        paint.style = Paint.Style.FILL
        for (i in 0 until 8) {
            val a = time * 0.5f + i * (PI.toFloat() / 4f)
            val tint = palette.colorAt(i)
            val alpha = ((0.25f) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.006f
            paint.style = Paint.Style.STROKE
            canvas.drawLine(cx, cy, cx + cos(a) * minDim * 0.42f, cy + sin(a) * minDim * 0.42f, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
