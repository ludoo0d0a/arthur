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

/** Bakes one frozen frame of Rayons volumétriques doux for Auto/Ambient album art. */
internal object SoftGodRaysStill {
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
        val rnd = Random(generation xor 276L * 0x9E3779B9L)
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

        val lx = w * 0.5f
        val ly = h * 0.18f
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 14) {
            val a = -PI.toFloat() * 0.15f + i * (PI.toFloat() * 1.3f / 14f) + sin(time) * 0.05f
            val tint = palette.colorAt(i)
            val alpha = ((0.12f + 0.18f * (i % 3) / 3f) * dim * em * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.02f
            canvas.drawLine(lx, ly, lx + cos(a) * minDim * 0.85f, ly + sin(a) * minDim * 0.95f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            lx, ly, minDim * 0.12f,
            intArrayOf(Color.argb((220 * dim * em).toInt().coerceIn(0, 255), 255, 250, 230), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(lx, ly, minDim * 0.12f, paint)
        paint.shader = null

    }
}
