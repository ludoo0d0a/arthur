package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.loopSin01
import fr.geoking.arthur.genart.phase01
import fr.geoking.arthur.genart.seededCycles
import kotlin.math.PI
import kotlin.random.Random

/** Bakes one frozen frame of Fireflies for Auto/Ambient album art. */
internal object FirefliesStill {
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
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF05080E.toInt(), 0xFF02040A.toInt()),
            null,
            Shader.TileMode.CLAMP,
        )
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val t01 = phase01(phase / (2f * PI.toFloat()))
        for (i in 0 until 24) {
            val x0 = rnd.nextFloat()
            val y0 = rnd.nextFloat()
            // Integer wraps only — fractional Y travel left a visible seam.
            val wrapsX = seededCycles(i * 11 + 3, 1, 1).toFloat() * if (i % 2 == 0) 1f else -1f
            val wrapsY = when (i % 3) {
                0 -> 1f
                1 -> -1f
                else -> 0f
            }
            val wobbleAmp = 0.02f + rnd.nextFloat() * 0.04f
            val pulseCycles = seededCycles(i * 17 + 3, 1, 2)
            val pulsePhase = rnd.nextFloat() * 2f * PI.toFloat()
            val radius = 2.5f + rnd.nextFloat() * 4f
            val x = phase01(x0 + t01 * wrapsX) * w
            val y = phase01(
                y0 + t01 * wrapsY +
                    wobbleAmp * (loopSin01(t01, 1, pulsePhase) * 2f - 1f),
            ) * h
            val glowPulse = 0.35f + 0.55f * pulse * (
                0.5f + 0.5f * loopSin01(t01, pulseCycles, pulsePhase)
            )
            val tint = palette.colorAt(i)
            val r = ((Color.red(tint) + 245) / 2)
            val g = ((Color.green(tint) + 230) / 2)
            val b = ((Color.blue(tint) + 160) / 2)
            val glowR = radius * 3.5f
            val alpha = (0.55f * glowPulse * 255).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                x, y, glowR.coerceAtLeast(1f),
                Color.argb(alpha, r, g, b),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, glowR, paint)
            paint.shader = null
            paint.color = Color.argb((0.85f * glowPulse * 255).toInt().coerceIn(0, 255), r, g, b)
            canvas.drawCircle(x, y, radius * glowPulse, paint)
        }
        paint.alpha = 255
    }
}
