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

/** Bakes one frozen frame of Essaim de particules lumineuses for Auto/Ambient album art. */
internal object GlowParticleSwarmStill {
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
        val rnd = Random(generation)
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

        for (i in 0 until 18) {
            val ang = time * 0.4f + i * 0.35f + rnd.nextFloat()
            val rad = minDim * (0.08f + (i % 6) * 0.06f)
            val x = cx + cos(ang) * rad * (0.6f + 0.4f * sin(time + i))
            val y = cy + sin(ang * 0.9f) * rad * 0.55f
            val tint = palette.colorAt(i)
            val alpha = ((0.12f + 0.1f * (0.5f + 0.5f * sin(time + i))) * dim * 255f).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x, y, minDim * (0.08f + (i % 4) * 0.02f),
                intArrayOf(
                    Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT,
                ),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, minDim * (0.08f + (i % 4) * 0.02f), paint)
        }
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = minDim * 0.01f
        for (i in 0 until 6) {
            val tint = palette.colorAt(i)
            val alpha = ((0.18f + 0.1f * sin(time + i)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            val r = minDim * (0.12f + i * 0.06f)
            canvas.drawCircle(cx, cy, r, paint)
        }
        paint.style = Paint.Style.FILL
    }
}
