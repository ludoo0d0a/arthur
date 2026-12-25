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
        paint.strokeWidth = minDim * 0.008f
        val step = minDim * 0.12f
        var row = 0
        var y = h * 0.1f
        while (y < h * 0.9f) {
            var x = w * 0.1f + (row % 2) * step * 0.5f
            while (x < w * 0.9f) {
                val tint = palette.colorAt(row)
                val pulseLocal = 0.5f + 0.5f * sin(time * 0.8f + (x + y) * 0.01f)
                val alpha = ((0.15f + 0.35f * pulseLocal) * dim * 255f).toInt().coerceIn(0, 255)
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
