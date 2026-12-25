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

/** Bakes one frozen frame of Métaballes douces for Auto/Ambient album art. */
internal object SoftMetaballsStill {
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
        val rnd = Random(generation xor 263L * 0x9E3779B9L)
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

        val balls = listOf(
            Triple(0.35f, 0.42f, 0.22f),
            Triple(0.62f, 0.48f, 0.18f),
            Triple(0.48f, 0.62f, 0.16f),
            Triple(0.55f, 0.32f, 0.14f),
        )
        for ((i, b) in balls.withIndex()) {
            val bx = w * b.first + cos(time + i) * minDim * 0.03f
            val by = h * b.second + sin(time * 0.8f + i) * minDim * 0.025f
            val r = minDim * b.third
            val tint = palette.colorAt(i)
            val alpha = ((0.35f + 0.2f * pulse) * dim * 255f).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                bx - r * 0.2f, by - r * 0.25f, r * 1.15f,
                intArrayOf(
                    Color.argb((alpha * 0.9f).toInt(), 255, 255, 255),
                    Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(bx, by, r * 1.15f, paint)
        }
        paint.shader = null

    }
}
