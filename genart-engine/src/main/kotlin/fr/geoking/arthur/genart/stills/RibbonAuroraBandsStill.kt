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

/** Bakes one frozen frame of Rubans d'aurore shader for Auto/Ambient album art. */
internal object RibbonAuroraBandsStill {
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
        val rnd = Random(generation xor 275L * 0x9E3779B9L)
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
        paint.strokeCap = Paint.Cap.ROUND
        for (band in 0 until 5) {
            val tint = palette.colorAt(band)
            val alpha = ((0.25f + 0.15f * sin(time + band)) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * (0.03f + band * 0.008f)
            val path = android.graphics.Path()
            val yBase = h * (0.3f + band * 0.08f)
            path.moveTo(0f, yBase)
            var x = 0f
            while (x <= w) {
                val n = sin(x * 0.012f + time + band) * 0.5f + sin(x * 0.03f - time + band) * 0.25f
                path.lineTo(x, yBase + n * minDim * 0.08f)
                x += minDim * 0.02f
            }
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
