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

/** Bakes one frozen frame of Plasma palette cosinus for Auto/Ambient album art. */
internal object CosinePalettePlasmaStill {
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
        val rnd = Random(generation xor 262L * 0x9E3779B9L)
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

        val cols = 28
        val rows = 28
        val cw = w / cols
        val ch = h / rows
        for (iy in 0 until rows) {
            for (ix in 0 until cols) {
                val u = ix / cols.toFloat()
                val v = iy / rows.toFloat()
                val field = (
                    sin((u * 3.5f + time) * 2f * PI.toFloat()) +
                        sin((v * 2.8f - time * 0.7f) * 2f * PI.toFloat()) +
                        sin(((u + v) * 2.2f + time * 0.4f) * 2f * PI.toFloat())
                    ) / 6f + 0.5f
                val tint = palette.colorAt(((field * 5).toInt()).coerceIn(0, 4))
                val alpha = ((0.25f + 0.55f * field) * dim * 255f).toInt().coerceIn(0, 255)
                paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
                canvas.drawRect(ix * cw, iy * ch, ix * cw + cw + 1f, iy * ch + ch + 1f, paint)
            }
        }

    }
}
