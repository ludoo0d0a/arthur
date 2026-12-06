package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.loopedFbm
import kotlin.math.PI
import kotlin.math.sin

/** Bakes a soft summer wash with warm sky, sun bloom and sparse heat motes. */
internal object SeasonSummerWashStill {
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
        val w = size.toFloat()
        val h = size.toFloat()
        val minDim = minOf(w, h)
        val t01 = ((phase % (2f * PI.toFloat())) / (2f * PI.toFloat())).let { if (it < 0f) it + 1f else it }
        val wash = loopedFbm(t01, radius = 1.35f, octaves = 3, seedOffset = 11)
        val drift = loopedFbm(t01, radius = 1.15f, octaves = 2, seedOffset = 29)
        val dim = 0.85f + 0.15f * pulse

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF8EC8F0.toInt(), 0xFF5BAEE6.toInt(), mixArgb(0xFFF2C878.toInt(), palette.colorAt(0), 0.22f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val sunX = w * (0.72f + 0.06f * (drift - 0.5f))
        val sunY = h * (0.22f + 0.04f * (wash - 0.5f))
        val sunR = minDim * (0.55f + 0.06f * wash)
        val sunCore = mixArgb(0xFFFFF8E1.toInt(), palette.colorAt(1), 0.2f)
        paint.shader = RadialGradient(
            sunX, sunY, sunR,
            intArrayOf(
                withAlpha(sunCore, (0.78f * dim * 255).toInt()),
                withAlpha(0xFFFFE082.toInt(), (0.34f * dim * 255).toInt()),
                withAlpha(0xFFFFCC80.toInt(), (0.10f * dim * 255).toInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(sunX, sunY, sunR, paint)
        paint.shader = null

        paint.shader = RadialGradient(
            w * 0.45f, h * 0.92f, minDim * 0.62f,
            intArrayOf(
                withAlpha(0xFFF4B860.toInt(), (0.24f * dim * 255).toInt()),
                withAlpha(0xFFE8A040.toInt(), (0.08f * dim * 255).toInt()),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(w * 0.45f, h * 0.92f, minDim * 0.62f, paint)
        paint.shader = null

        for (i in 0 until 10) {
            val seed = i * 97 + 5
            val n = loopedFbm(t01, radius = 1.15f, octaves = 2, seedOffset = seed)
            val angle = t01 * 2f * PI.toFloat() + i * 1.4f
            val x0 = 0.08f + i * 0.09f
            val y0 = 0.18f + (i % 4) * 0.18f
            val x = ((x0 + 0.04f * sin(angle) + (n - 0.5f) * 0.03f + 1f) % 1f) * w
            val y = ((y0 + 0.06f * t01 + 0.02f * sin(angle * 0.8f) + 1f) % 1f) * h
            val r = minDim * (0.004f + 0.006f * n)
            val color = mixArgb(0xFFFFF3C4.toInt(), palette.colorAt(i), 0.2f)
            paint.shader = RadialGradient(
                x, y, r * 2.4f,
                intArrayOf(withAlpha(color, ((0.22f + 0.35f * n) * dim * 255).toInt()), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, r * 2.4f, paint)
            paint.shader = null
        }
    }

    private fun mixArgb(a: Int, b: Int, t: Float): Int {
        val u = t.coerceIn(0f, 1f)
        val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * u).toInt().coerceIn(0, 255)
        val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * u).toInt().coerceIn(0, 255)
        val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * u).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    private fun withAlpha(rgb: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(rgb), Color.green(rgb), Color.blue(rgb))
}
