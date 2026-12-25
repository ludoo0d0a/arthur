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

/** Bakes one frozen frame of Poussière en orbite for Auto/Ambient album art. */
internal object SoftOrbitDustStill {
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
        val rnd = Random(generation xor 273L * 0x9E3779B9L)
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

        for (i in 0 until 40) {
            val a = time * (0.2f + (i % 7) * 0.03f) + i * 0.4f
            val rx = minDim * (0.12f + (i % 9) * 0.04f)
            val ry = rx * (0.55f + (i % 5) * 0.06f)
            val x = cx + cos(a) * rx
            val y = cy + sin(a) * ry
            val tint = palette.colorAt(i)
            val alpha = ((0.25f + 0.35f * pulse) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x, y, minDim * 0.03f,
                intArrayOf(Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, minDim * 0.03f, paint)
        }
        paint.shader = null

    }
}
