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

/** Bakes one frozen frame of Lueur apollonienne for Auto/Ambient album art. */
internal object ApollonianGlowStill {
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
        val rnd = Random(generation xor 272L * 0x9E3779B9L)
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
        paint.strokeWidth = minDim * 0.01f
        fun circle(x: Float, y: Float, r: Float, depth: Int) {
            if (depth <= 0 || r < minDim * 0.02f) return
            val tint = palette.colorAt(depth)
            val alpha = ((0.2f + 0.15f * depth) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            canvas.drawCircle(x, y, r, paint)
            val nr = r * 0.48f
            circle(x - r * 0.55f, y, nr, depth - 1)
            circle(x + r * 0.55f, y, nr, depth - 1)
            circle(x, y - r * 0.55f, nr, depth - 1)
        }
        circle(cx, cy, minDim * 0.38f, 4)
        paint.style = Paint.Style.FILL

    }
}
