package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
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
        val dim = 0.65f + 0.35f * pulse
        val cx = w * 0.5f
        val cy = h * 0.48f
        val time = phase + rotationDeg * 0.01f

        paint.shader = RadialGradient(
            cx, cy, minDim * 0.95f,
            intArrayOf(0xFF0B1220.toInt(), 0xFF060810.toInt(), 0xFF020408.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 14) {
            val tint = palette.colorAt(i)
            val alpha = ((0.2f + 0.15f * sin(time + i)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.01f
            val r = minDim * (0.08f + i * 0.045f)
            canvas.drawCircle(cx + cos(time + i) * minDim * 0.02f, cy, r, paint)
        }
        paint.style = Paint.Style.FILL
        for (i in 0 until 8) {
            val a = time * 0.5f + i * (PI.toFloat() / 4f)
            val tint = palette.colorAt(i)
            val alpha = ((0.25f) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.006f
            paint.style = Paint.Style.STROKE
            canvas.drawLine(cx, cy, cx + cos(a) * minDim * 0.42f, cy + sin(a) * minDim * 0.42f, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
