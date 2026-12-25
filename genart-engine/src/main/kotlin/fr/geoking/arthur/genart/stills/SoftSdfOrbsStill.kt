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

/** Bakes one frozen frame of Orbes SDF fusionnés for Auto/Ambient album art. */
internal object SoftSdfOrbsStill {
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
        val rnd = Random(generation xor 266L * 0x9E3779B9L)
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

        for (i in 0 until 4) {
            val a = time * (0.35f + i * 0.1f) + i * 2.1f
            val ox = cx + cos(a) * minDim * (0.18f + i * 0.04f)
            val oy = cy + sin(a * 0.9f) * minDim * (0.12f + i * 0.03f)
            val r = minDim * (0.16f - i * 0.02f)
            val tint = palette.colorAt(i)
            paint.shader = RadialGradient(
                ox - r * 0.3f, oy - r * 0.35f, r,
                intArrayOf(
                    Color.argb((200 * dim * em).toInt().coerceIn(0, 255), 255, 255, 255),
                    Color.argb((180 * dim * em).toInt().coerceIn(0, 255), Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.argb((40 * dim * em).toInt().coerceIn(0, 255), 10, 16, 32),
                ),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(ox, oy, r, paint)
        }
        paint.shader = null

    }
}
