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

/** Bakes one frozen frame of Lavis de veines branchues for Auto/Ambient album art. */
internal object BranchingVeinWashStill {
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
        val rnd = Random(generation xor 279L * 0x9E3779B9L)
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
        fun branch(x0: Float, y0: Float, angle: Float, len: Float, depth: Int) {
            if (depth <= 0 || len < minDim * 0.02f) return
            val x1 = x0 + cos(angle) * len
            val y1 = y0 + sin(angle) * len
            val tint = palette.colorAt(depth)
            val alpha = ((0.2f + 0.1f * depth) * dim * 255f).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
            paint.strokeWidth = minDim * (0.004f + depth * 0.002f)
            canvas.drawLine(x0, y0, x1, y1, paint)
            branch(x1, y1, angle - 0.45f + sin(time + depth) * 0.1f, len * 0.7f, depth - 1)
            branch(x1, y1, angle + 0.5f + cos(time + depth) * 0.1f, len * 0.68f, depth - 1)
        }
        branch(cx, h * 0.85f, -PI.toFloat() / 2f, minDim * 0.22f, 5)
        paint.style = Paint.Style.FILL

    }
}
