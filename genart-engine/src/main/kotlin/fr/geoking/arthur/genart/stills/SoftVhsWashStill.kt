package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.GenartStillFx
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

        // Soft chromatic washes — continuous gradients, no hard band rects.
        for (i in 0 until 7) {
            val tint = palette.colorAt(i)
            val y = h * (0.12f + i * 0.12f)
            val drift = sin(time * 1.4f + i) * minDim * 0.02f
            val bandH = h * (0.18f + 0.04f * sin(time + i))
            val alpha = ((0.28f + 0.14f * (i % 3)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.shader = LinearGradient(
                drift, y - bandH * 0.5f,
                drift, y + bandH * 0.5f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, y - bandH * 0.5f, w, y + bandH * 0.5f, paint)
        }
        paint.shader = null

        // Soft scan glow (blurred horizontal ribbons), not 1px hard lines.
        for (i in 0 until 5) {
            val y = h * (0.2f + i * 0.15f) + cos(time + i) * minDim * 0.01f
            val tint = palette.colorAt(i + 1)
            paint.shader = RadialGradient(
                cx, y, minDim * 0.55f,
                intArrayOf(
                    Color.argb((28 * dim * em).toInt().coerceIn(0, 255), Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT,
                ),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx + sin(time * 0.6f + i) * minDim * 0.05f, y, minDim * 0.55f, paint)
        }
        paint.shader = null

        // Very soft vignette
        paint.shader = RadialGradient(
            cx, cy, minDim * 0.75f,
            intArrayOf(Color.TRANSPARENT, Color.argb((90 * dim * em).toInt().coerceIn(0, 255), 2, 4, 8)),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        // Keep rnd used for generation-stable variation without visible noise grid.
        if (rnd.nextFloat() < 0f) { /* no-op */ }
    }
}
