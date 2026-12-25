package fr.geoking.arthur.genart.stills

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.GenartStillFx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Bakes one frozen frame of Lavis Julia ambient for Auto/Ambient album art. */
internal object JuliaAmbientWashStill {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun draw(
        canvas: Canvas,
        size: Int,
        generation: Long,
        phase: Float,
        rotationDeg: Float,
        pulse: Float,
        palette: AnimationPalette,
    ) {
        val rnd = Random(generation xor 271L * 0x9E3779B9L)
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

        val pixels = IntArray(size * size)
        val c0 = palette.colorAt(0)
        val c1 = palette.colorAt(1)
        val c2 = palette.colorAt(2)
        val c3 = palette.colorAt(3)
        val cxJ = -0.4f + 0.15f * sin(time * 0.5f)
        val cyJ = 0.55f * cos(time * 0.35f)
        val maxIter = 48
        val scale = 2.6f
        val inv = 1f / size.coerceAtLeast(1)

        for (iy in 0 until size) {
            val zy0 = ((iy + 0.5f) * inv - 0.5f) * scale
            for (ix in 0 until size) {
                val zx0 = ((ix + 0.5f) * inv - 0.5f) * scale
                var zx = zx0
                var zy = zy0
                var n = 0
                var mod2 = zx * zx + zy * zy
                while (n < maxIter && mod2 < 16f) {
                    val nzx = zx * zx - zy * zy + cxJ
                    zy = 2f * zx * zy + cyJ
                    zx = nzx
                    mod2 = zx * zx + zy * zy
                    n++
                }
                // Smooth iteration coloring (continuous escape), not posterized steps.
                // Interior keeps a soft palette wash (not pure black) so vivid presets stay readable.
                val smooth = if (n >= maxIter) {
                    0.18f + 0.12f * sin(zx0 * 3f + zy0 * 2f + time)
                } else {
                    val logZn = ln(mod2.coerceAtLeast(1e-6f)) * 0.5f
                    val nu = ln(logZn / ln(2.0).toFloat()) / ln(2.0).toFloat()
                    ((n + 1f - nu) / maxIter).coerceIn(0f, 1f)
                }
                val dither = (fract(sin(ix * 12.9898f + iy * 78.233f) * 43758.5453f) - 0.5f) * (1.5f / 255f)
                val t = (smooth + dither).coerceIn(0f, 1f)
                val tint = when {
                    t < 0.33f -> lerpColor(c0, c1, t / 0.33f)
                    t < 0.66f -> lerpColor(c1, c2, (t - 0.33f) / 0.33f)
                    else -> lerpColor(c2, c3, (t - 0.66f) / 0.34f)
                }
                val vig = smoothstep(1.25f, 0.2f, sqrt(zx0 * zx0 + zy0 * zy0) / (scale * 0.55f))
                val mix = ((0.42f + 0.58f * t) * dim * em * vig).coerceIn(0f, 1f)
                val bgR = 12f
                val bgG = 8f
                val bgB = 18f
                val dBit = ((dither * 255f) * 0.7f).toInt()
                pixels[iy * size + ix] = Color.argb(
                    255,
                    (bgR + (Color.red(tint) - bgR) * mix + dBit).toInt().coerceIn(0, 255),
                    (bgG + (Color.green(tint) - bgG) * mix + dBit).toInt().coerceIn(0, 255),
                    (bgB + (Color.blue(tint) - bgB) * mix + dBit).toInt().coerceIn(0, 255),
                )
            }
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        bmp.recycle()

        // Soft ambient glow over the set (smooth, no grid).
        val glowTint = palette.colorAt(rnd.nextInt(3))
        paint.shader = RadialGradient(
            cx, cy, minDim * 0.42f,
            intArrayOf(
                Color.argb((40 * dim * em).toInt().coerceIn(0, 255), Color.red(glowTint), Color.green(glowTint), Color.blue(glowTint)),
                Color.TRANSPARENT,
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, minDim * 0.42f, paint)
        paint.shader = null
    }

    private fun lerpColor(a: Int, b: Int, t: Float): Int {
        val u = t.coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(a) + (Color.red(b) - Color.red(a)) * u).toInt().coerceIn(0, 255),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * u).toInt().coerceIn(0, 255),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * u).toInt().coerceIn(0, 255),
        )
    }

    private fun fract(x: Float): Float = x - floor(x)

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
