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

        val lx = w * 0.5f
        val ly = h * 0.18f
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 14) {
            val a = -PI.toFloat() * 0.15f + i * (PI.toFloat() * 1.3f / 14f) + sin(time) * 0.05f
            val tint = palette.colorAt(i)
            val alpha = ((0.12f + 0.18f * (i % 3) / 3f) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * 0.02f
            canvas.drawLine(lx, ly, lx + cos(a) * minDim * 0.85f, ly + sin(a) * minDim * 0.95f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            lx, ly, minDim * 0.12f,
            intArrayOf(Color.argb((220 * dim).toInt().coerceIn(0, 255), 255, 250, 230), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(lx, ly, minDim * 0.12f, paint)
        paint.shader = null

    }
}
