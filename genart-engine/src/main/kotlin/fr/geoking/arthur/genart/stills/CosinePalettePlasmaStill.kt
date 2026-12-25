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
import kotlin.math.sin
import kotlin.random.Random

/** Bakes one frozen frame of Plasma palette cosinus for Auto/Ambient album art. */
internal object CosinePalettePlasmaStill {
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
        val rnd = Random(generation xor 262L * 0x9E3779B9L)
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

        // Full-resolution per-pixel plasma (no coarse cell grid). Composite opaque RGB
        // onto the backdrop so gradients stay rich (alpha layering was muddying the field).
        val pixels = IntArray(size * size)
        val c0 = palette.colorAt(0)
        val c1 = palette.colorAt(1)
        val c2 = palette.colorAt(2)
        val c3 = palette.colorAt(3)
        val bgR = 11f
        val bgG = 18f
        val bgB = 32f
        val invY = 1f / size.coerceAtLeast(1)
        val freq = 4.2f
        for (iy in 0 until size) {
            val py = (iy + 0.5f) * invY - 0.5f
            val vNorm = iy * invY
            for (ix in 0 until size) {
                val px = (ix + 0.5f) * invY - 0.5f
                val uNorm = ix * invY
                var field = sin(px * freq + time * 0.85f)
                field += sin(py * freq * 1.35f + time * 0.72f)
                field += sin((px + py) * freq * 0.72f + time * 0.55f)
                field += sin((px * 1.7f - py * 1.1f) * freq * 0.55f - time * 0.4f) * 0.7f
                field += sin((px * px + py * py) * freq * 2.2f + time * 0.3f) * 0.45f
                var n = field / 4.2f * 0.5f + 0.5f
                // Sub-LSB dither against banding.
                val dither = (fract(sin(ix * 12.9898f + iy * 78.233f) * 43758.5453f) - 0.5f) * (1.8f / 255f)
                n = (n + dither).coerceIn(0f, 1f)
                val tint = cosinePalette(n, c0, c1, c2, c3)
                val vig = smoothstep(1.2f, 0.18f, dist(uNorm - 0.5f, vNorm - 0.48f) * 1.4f)
                val mix = ((0.35f + 0.65f * n) * dim * em * vig).coerceIn(0f, 1f)
                val r = (bgR + (Color.red(tint) - bgR) * mix).toInt().coerceIn(0, 255)
                val g = (bgG + (Color.green(tint) - bgG) * mix).toInt().coerceIn(0, 255)
                val b = (bgB + (Color.blue(tint) - bgB) * mix).toInt().coerceIn(0, 255)
                // Add tiny luminance dither on the final RGB (breaks residual banding).
                val dBit = ((dither * 255f) * 0.65f).toInt()
                pixels[iy * size + ix] = Color.argb(
                    255,
                    (r + dBit).coerceIn(0, 255),
                    (g + dBit).coerceIn(0, 255),
                    (b + dBit).coerceIn(0, 255),
                )
            }
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        canvas.drawBitmap(bmp, 0f, 0f, paint)
        bmp.recycle()

        // Soft highlight bloom (smooth radial, not cells).
        val bloomX = cx + sin(time) * minDim * 0.08f
        val bloomY = cy + cos(time * 0.7f) * minDim * 0.05f
        val bloomTint = palette.colorAt(rnd.nextInt(5))
        paint.shader = RadialGradient(
            bloomX, bloomY, minDim * 0.35f,
            intArrayOf(
                Color.argb((55 * dim * em).toInt().coerceIn(0, 255), Color.red(bloomTint), Color.green(bloomTint), Color.blue(bloomTint)),
                Color.TRANSPARENT,
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(bloomX, bloomY, minDim * 0.35f, paint)
        paint.shader = null
    }

    private fun cosinePalette(t: Float, a: Int, b: Int, c: Int, d: Int): Int {
        // Smooth multi-stop wash (no posterized steps) — spans the full palette for vivid variety.
        val u = t.coerceIn(0f, 1f)
        val stops = listOf(a, b, c, d, a)
        val x = u * (stops.size - 1)
        val i = x.toInt().coerceIn(0, stops.size - 2)
        val f = x - i
        val mid = lerpColor(stops[i], stops[i + 1], f)
        // Soft IQ-style channel modulation for plasma iridescence without banding.
        val modR = 0.55f + 0.45f * cos(6.2831853f * (u + 0.00f))
        val modG = 0.55f + 0.45f * cos(6.2831853f * (u * 0.85f + 0.33f))
        val modB = 0.55f + 0.45f * cos(6.2831853f * (u * 0.70f + 0.67f))
        return Color.argb(
            255,
            (Color.red(mid) * (0.65f + 0.35f * modR)).toInt().coerceIn(0, 255),
            (Color.green(mid) * (0.65f + 0.35f * modG)).toInt().coerceIn(0, 255),
            (Color.blue(mid) * (0.65f + 0.35f * modB)).toInt().coerceIn(0, 255),
        )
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

    private fun dist(x: Float, y: Float): Float = kotlin.math.sqrt(x * x + y * y)

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
