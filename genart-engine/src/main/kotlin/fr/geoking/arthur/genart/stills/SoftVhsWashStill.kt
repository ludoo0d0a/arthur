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

/** Bakes one frozen frame of Lavis VHS doux for Auto/Ambient album art. */
internal object SoftVhsWashStill {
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
        val rnd = Random(generation xor 280L * 0x9E3779B9L)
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

        for (i in 0 until 24) {
            val y = h * (i / 24f)
            val drift = sin(time * 2f + i) * minDim * 0.01f
            val tint = palette.colorAt(i)
            val alpha = ((0.12f + 0.08f * (i % 3)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            canvas.drawRect(drift, y, w + drift, y + h / 24f + 1f, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        for (i in 0 until 40) {
            val y = h * (i / 40f)
            paint.color = Color.argb((30 * dim).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawLine(0f, y, w, y, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
