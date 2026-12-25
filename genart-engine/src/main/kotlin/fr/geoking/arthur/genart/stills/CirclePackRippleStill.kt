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

/** Bakes one frozen frame of Cercles empilés ondulants for Auto/Ambient album art. */
internal object CirclePackRippleStill {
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
        val rnd = Random(generation xor 270L * 0x9E3779B9L)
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

        val cols = 6
        val rows = 6
        val cell = minDim / cols
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val ox = (w - cell * cols) * 0.5f + (col + 0.5f) * cell
                val oy = (h - cell * rows) * 0.5f + (row + 0.5f) * cell
                val phase = (row * 7 + col * 3).toFloat()
                val r = cell * (0.28f + 0.1f * sin(time + phase))
                val tint = palette.colorAt(row + col)
                val alpha = ((0.35f + 0.2f * sin(time + phase)) * dim * em * 255f).toInt().coerceIn(0, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = minDim * 0.008f
                paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
                canvas.drawCircle(ox, oy, r, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.argb((alpha * 0.35f).toInt().coerceIn(0, 255), Color.red(tint), Color.green(tint), Color.blue(tint))
                canvas.drawCircle(ox, oy, r * 0.45f, paint)
            }
        }

    }
}
