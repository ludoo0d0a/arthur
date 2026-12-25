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

/** Bakes one frozen frame of Treillis diamant pulsé for Auto/Ambient album art. */
internal object DiamondPulseLatticeStill {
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
        val rnd = Random(generation xor 269L * 0x9E3779B9L)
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

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = minDim * 0.008f
        val step = minDim * 0.12f
        var row = 0
        var y = h * 0.1f
        while (y < h * 0.9f) {
            var x = w * 0.1f + (row % 2) * step * 0.5f
            while (x < w * 0.9f) {
                val tint = palette.colorAt(row)
                val pulseLocal = 0.5f + 0.5f * sin(time * 0.8f + (x + y) * 0.01f)
                val alpha = ((0.15f + 0.35f * pulseLocal) * dim * em * 255f).toInt().coerceIn(0, 255)
                paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
                val path = android.graphics.Path()
                path.moveTo(x, y - step * 0.4f)
                path.lineTo(x + step * 0.4f, y)
                path.lineTo(x, y + step * 0.4f)
                path.lineTo(x - step * 0.4f, y)
                path.close()
                canvas.drawPath(path, paint)
                x += step
            }
            y += step * 0.7f
            row++
        }
        paint.style = Paint.Style.FILL

    }
}
