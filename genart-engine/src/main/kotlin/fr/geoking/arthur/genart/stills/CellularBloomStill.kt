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

/** Bakes one frozen frame of Floraison cellulaire for Auto/Ambient album art. */
internal object CellularBloomStill {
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
        val rnd = Random(generation xor 278L * 0x9E3779B9L)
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

        val cols = 5
        val rows = 5
        val cell = minDim / cols
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val ox = (w - cell * cols) * 0.5f + (col + 0.5f) * cell + (rnd.nextFloat() - 0.5f) * cell * 0.2f
                val oy = (h - cell * rows) * 0.5f + (row + 0.5f) * cell + (rnd.nextFloat() - 0.5f) * cell * 0.2f
                val bloom = 0.5f + 0.5f * sin(time + row + col)
                val r = cell * (0.2f + 0.25f * bloom)
                val tint = palette.colorAt(row + col)
                val alpha = ((0.2f + 0.4f * bloom) * dim * em * 255f).toInt().coerceIn(0, 255)
                paint.shader = RadialGradient(
                    ox, oy, r,
                    intArrayOf(Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(ox, oy, r, paint)
            }
        }
        paint.shader = null

    }
}
