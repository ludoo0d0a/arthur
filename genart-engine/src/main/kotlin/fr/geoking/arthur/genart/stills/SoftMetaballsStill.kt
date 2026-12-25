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
            val alpha = ((0.55f + 0.3f * pulse) * dim * em * 255f).toInt().coerceIn(0, 255)
            val tr = Color.red(tint)
            val tg = Color.green(tint)
            val tb = Color.blue(tint)
            // Extra color stops + dither flag → smoother falloff (less banding in Robolectric).
            paint.shader = RadialGradient(
                bx - r * 0.2f, by - r * 0.25f, r * 1.2f,
                intArrayOf(
                    Color.argb((alpha * 0.95f).toInt().coerceIn(0, 255), 255, 255, 255),
                    Color.argb(alpha, tr, tg, tb),
                    Color.argb((alpha * 0.55f).toInt(), tr, tg, tb),
                    Color.argb((alpha * 0.18f).toInt(), tr, tg, tb),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.28f, 0.55f, 0.82f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(bx, by, r * 1.2f, paint)
        }
        paint.shader = null

    }
}
