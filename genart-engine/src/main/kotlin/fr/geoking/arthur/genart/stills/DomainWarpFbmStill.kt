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

/** Bakes one frozen frame of Bruit fbm déformé for Auto/Ambient album art. */
internal object DomainWarpFbmStill {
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
        val rnd = Random(generation xor 258L * 0x9E3779B9L)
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

        // Soft domain-warped cloud blobs
        for (i in 0 until 22) {
            val u = rnd.nextFloat()
            val v = rnd.nextFloat()
            val wx = cx + (u - 0.5f) * minDim * 0.95f + sin(time + i) * minDim * 0.04f
            val wy = cy + (v - 0.5f) * minDim * 0.75f + cos(time * 0.7f + i) * minDim * 0.03f
            val tint = palette.colorAt(i)
            val alpha = ((0.10f + 0.12f * u) * dim * 255f).toInt().coerceIn(0, 255)
            val r = minDim * (0.12f + 0.14f * v)
            paint.shader = RadialGradient(
                wx, wy, r,
                intArrayOf(Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(wx, wy, r, paint)
        }
        paint.shader = null

    }
}
