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

/** Bakes one frozen frame of Traînées phosphore CRT for Auto/Ambient album art. */
internal object PhosphorTrailStill {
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
        val rnd = Random(generation xor 281L * 0x9E3779B9L)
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
        for (trail in 0 until 8) {
            val tint = palette.colorAt(trail)
            val path = android.graphics.Path()
            for (s in 0 until 20) {
                val t = time * 0.5f - trail * 0.12f - s * 0.05f
                val x = cx + cos(t * 1.3f + trail) * minDim * 0.32f
                val y = cy + sin(t * 0.9f + trail * 0.7f) * minDim * 0.24f
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val alpha = ((0.15f + 0.35f * (1f - trail / 8f)) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * (0.02f - trail * 0.0015f)
            canvas.drawPath(path, paint)
        }
        paint.style = Paint.Style.FILL

    }
}
