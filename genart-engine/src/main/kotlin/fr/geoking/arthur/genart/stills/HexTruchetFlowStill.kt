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

/** Bakes one frozen frame of Truchet hexagonal animé for Auto/Ambient album art. */
internal object HexTruchetFlowStill {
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
        val rnd = Random(generation xor 260L * 0x9E3779B9L)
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
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = minDim * 0.012f
        val cols = 7
        val rows = 7
        val cell = minDim / cols
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val ox = (w - cell * cols) * 0.5f + col * cell
                val oy = (h - cell * rows) * 0.5f + row * cell
                val flip = ((row * 3 + col * 5 + generation.toInt()) and 1) == 0
                val tint = palette.colorAt(row + col)
                val alpha = ((0.35f + 0.15f * sin(time + row + col)) * dim * 255f).toInt().coerceIn(0, 255)
                paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
                val r = cell * 0.45f
                if (flip) {
                    canvas.drawArc(ox, oy, ox + cell, oy + cell, 180f, 90f, false, paint)
                    canvas.drawArc(ox, oy, ox + cell, oy + cell, 0f, 90f, false, paint)
                } else {
                    canvas.drawArc(ox, oy, ox + cell, oy + cell, 90f, 90f, false, paint)
                    canvas.drawArc(ox, oy, ox + cell, oy + cell, 270f, 90f, false, paint)
                }
            }
        }
        paint.style = Paint.Style.FILL

    }
}
