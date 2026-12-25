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

/** Bakes one frozen frame of Bandes de crêtes fbm for Auto/Ambient album art. */
internal object FbmRidgeBandsStill {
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
        val rnd = Random(generation xor 261L * 0x9E3779B9L)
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
        for (band in 0 until 10) {
            val tint = palette.colorAt(band)
            val y0 = h * (0.15f + band * 0.07f)
            val alpha = ((0.22f + 0.1f * sin(time + band)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * (0.008f + (band % 3) * 0.004f)
            val path = android.graphics.Path()
            path.moveTo(0f, y0)
            var x = 0f
            while (x <= w) {
                val n = sin(x * 0.018f + time + band) * 0.5f + sin(x * 0.041f - time * 0.6f + band) * 0.25f
                path.lineTo(x, y0 + n * minDim * 0.06f)
                x += minDim * 0.02f
            }
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
