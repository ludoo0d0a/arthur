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

        // Soft domain-warped cloud blobs
        for (i in 0 until 22) {
            val u = rnd.nextFloat()
            val v = rnd.nextFloat()
            val wx = cx + (u - 0.5f) * minDim * 0.95f + sin(time + i) * minDim * 0.04f
            val wy = cy + (v - 0.5f) * minDim * 0.75f + cos(time * 0.7f + i) * minDim * 0.03f
            val tint = palette.colorAt(i)
            val alpha = ((0.38f + 0.28f * u) * dim * em * 255f).toInt().coerceIn(0, 255)
            val r = minDim * (0.14f + 0.16f * v)
            val tr = Color.red(tint)
            val tg = Color.green(tint)
            val tb = Color.blue(tint)
            paint.shader = RadialGradient(
                wx, wy, r,
                intArrayOf(
                    Color.argb(alpha, tr, tg, tb),
                    Color.argb((alpha * 0.45f).toInt(), tr, tg, tb),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(wx, wy, r, paint)
        }
        paint.shader = null

    }
}
