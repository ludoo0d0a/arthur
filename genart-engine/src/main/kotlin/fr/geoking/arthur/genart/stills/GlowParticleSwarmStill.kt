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
        val rnd = Random(generation xor 274L * 0x9E3779B9L)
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

        for (i in 0 until 50) {
            val px = (rnd.nextFloat() + time * 0.02f * ((i % 5) + 1)) % 1f
            val py = (0.1f + rnd.nextFloat() * 0.8f + sin(time + i) * 0.02f).coerceIn(0.05f, 0.95f)
            val x = px * w
            val y = py * h
            val tint = palette.colorAt(i)
            val alpha = ((0.2f + 0.4f * rnd.nextFloat()) * dim * 255f).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x, y, minDim * (0.02f + rnd.nextFloat() * 0.025f),
                intArrayOf(Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, minDim * 0.04f, paint)
        }
        paint.shader = null

    }
}
