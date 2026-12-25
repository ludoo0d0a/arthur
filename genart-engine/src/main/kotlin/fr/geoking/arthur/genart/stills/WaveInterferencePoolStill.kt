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

/** Bakes one frozen frame of Bassin d'interférences for Auto/Ambient album art. */
internal object WaveInterferencePoolStill {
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
        val rnd = Random(generation xor 283L * 0x9E3779B9L)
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
        val sources = listOf(
            w * 0.3f to h * 0.4f,
            w * 0.7f to h * 0.35f,
            w * 0.5f to h * 0.65f,
        )
        for ((si, src) in sources.withIndex()) {
            val tint = palette.colorAt(si)
            for (ring in 1..6) {
                val alpha = ((0.38f - ring * 0.03f) * dim * em * 255f).toInt().coerceIn(0, 255)
                paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
                val r = minDim * (0.06f * ring) + sin(time + si + ring) * minDim * 0.01f
                canvas.drawCircle(src.first, src.second, r, paint)
            }
        }
        paint.style = Paint.Style.FILL

    }
}
