package fr.geoking.arthur.genart.stills

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import fr.geoking.arthur.genart.AnimationPalette
import fr.geoking.arthur.genart.phase01
import fr.geoking.arthur.genart.positiveRadius
import fr.geoking.arthur.genart.seededCycles
import fr.geoking.arthur.genart.seededRange
import fr.geoking.arthur.genart.seededUnit
import fr.geoking.arthur.genart.slowFadeVisibility
import fr.geoking.arthur.genart.twinkleVisibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Bakes a high-density 4K space nebula with deep blues, vibrant pinks, and rich starfields. */
internal object NebulaStill {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

    // Cosmic Blue and Pink/Magenta palette references
    private val cosmicBluePinkTones = intArrayOf(
        0xFF0F172A.toInt(), // Dark slate blue
        0xFF1E3A8A.toInt(), // Deep royal blue
        0xFF2563EB.toInt(), // Vivid blue
        0xFF0284C7.toInt(), // Bright cyan-blue
        0xFF3B82F6.toInt(), // Electric blue
        0xFF701A75.toInt(), // Deep magenta
        0xFFBE185D.toInt(), // Rich pink
        0xFFDB2777.toInt(), // Hot pink
        0xFFEC4899.toInt(), // Vibrant pink
        0xFFF472B6.toInt(), // Soft glowing pink
        0xFFE0F2FE.toInt(), // Ice blue highlight
        0xFFFCE7F3.toInt(), // Ice pink highlight
    )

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
        val maxDim = maxOf(w, h)

        // 1. Deep Space Base Background
        paint.color = 0xFF03020A.toInt()
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, w, h, paint)

        // Subtle background cosmic gradient
        val bgGrad = RadialGradient(
            w * 0.5f, h * 0.5f, maxDim * 0.85f,
            intArrayOf(0xFF0D0A22.toInt(), 0xFF04020A.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        paint.shader = bgGrad
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val time = ((phase / (2f * PI.toFloat())) + rotationDeg / 360f)
        val loop = ((time % 1f) + 1f) % 1f
        val dim = 0.70f + 0.30f * pulse

        // 2. Multi-layered Gas Clouds (Dense coverage filling 80%+ screen space)
        // Integer wraps only — fractional travel leaves f(0)≠f(1) under Restart.
        // Layer A: Ambient Large Background Dust (8 clouds)
        for (i in 0 until 8) {
            val x0 = rnd.nextFloat()
            val y0 = rnd.nextFloat()
            val wrapsX = if (i % 2 == 0) 1f else -1f
            val wrapsY = if (i % 3 == 0) 1f else if (i % 3 == 1) -1f else 0f
            val x = phase01(x0 + loop * wrapsX) * w
            val y = phase01(y0 + loop * wrapsY) * h
            val radius = (0.45f + rnd.nextFloat() * 0.35f) * minDim
            val colorHex = resolveColor(i, palette, isHighlight = false)
            val alpha = (0.12f * dim * 255).toInt().coerceIn(0, 255)

            paint.shader = RadialGradient(
                x, y, radius.coerceAtLeast(1f),
                intArrayOf(
                    Color.argb(alpha, Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.argb((alpha * 0.4f).toInt(), Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, radius, paint)
            paint.shader = null
        }

        // Layer B: Main Body Clouds - Deep Blues & Magenta/Pinks (14 clouds)
        for (i in 0 until 14) {
            val x0 = rnd.nextFloat()
            val y0 = rnd.nextFloat()
            val wrapsX = if (i % 2 == 0) 1f else -1f
            val wrapsY = if (i % 4 == 0) 1f else if (i % 4 == 2) -1f else 0f
            val radiusFrac = 0.25f + rnd.nextFloat() * 0.30f
            val pulseCycles = 1
            val pulsePhase = rnd.nextFloat() * 2f * PI.toFloat()
            val alphaBase = 0.18f + rnd.nextFloat() * 0.22f
            val x = phase01(x0 + loop * wrapsX) * w
            val y = phase01(y0 + loop * wrapsY) * h
            val pulseMul = 0.85f + 0.15f * sin(loop * 2f * PI.toFloat() * pulseCycles + pulsePhase) * pulse
            val radius = radiusFrac * minDim * pulseMul
            val colorHex = resolveColor(i + 2, palette, isHighlight = false)
            val alpha = (alphaBase * dim * 255).toInt().coerceIn(0, 255)

            paint.shader = RadialGradient(
                x, y, radius.coerceAtLeast(1f),
                intArrayOf(
                    Color.argb(alpha, Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.argb((alpha * 0.45f).toInt(), Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.4f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, radius, paint)
            paint.shader = null
        }

        // Layer C: Intense Core Highlights (6 clouds)
        for (i in 0 until 6) {
            val x0 = 0.2f + rnd.nextFloat() * 0.6f
            val y0 = 0.2f + rnd.nextFloat() * 0.6f
            val wrapsX = if (i % 2 == 0) 1f else -1f
            val wrapsY = if (i % 2 == 0) 0f else 1f
            val x = phase01(x0 + loop * wrapsX) * w
            val y = phase01(y0 + loop * wrapsY) * h
            val radius = (0.12f + rnd.nextFloat() * 0.18f) * minDim
            val colorHex = resolveColor(i, palette, isHighlight = true)
            val alpha = (0.35f * dim * 255).toInt().coerceIn(0, 255)

            paint.shader = RadialGradient(
                x, y, radius.coerceAtLeast(1f),
                intArrayOf(
                    Color.argb(alpha, Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.argb((alpha * 0.3f).toInt(), Color.red(colorHex), Color.green(colorHex), Color.blue(colorHex)),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y, radius, paint)
            paint.shader = null
        }

        // 3. Multi-Tier Starfield (fractions of minDim — crisp at near-4K, no pixel blocks)
        val genSeed = generation.toInt() * 100_003
        val loopAngle = loop * 2f * PI.toFloat()

        for (j in 0 until 220) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h
            val a = 0.2f + rnd.nextFloat() * 0.55f
            val starSize = (0.0007f + rnd.nextFloat() * 0.0018f) * minDim
            val vis = starVisibility(loopAngle, genSeed + j * 97, allowSlowFade = true, minTwinkleFloor = 0.10f)
            if (vis <= 0.005f) continue
            val tint = if (j % 4 == 0) 0xFFDB2777.toInt() else if (j % 3 == 0) 0xFF60A5FA.toInt() else 0xFFFFFFFF.toInt()
            paint.color = Color.argb((a * vis * 255).toInt().coerceIn(0, 255), Color.red(tint), Color.green(tint), Color.blue(tint))
            canvas.drawCircle(sx, sy, (starSize * (0.80f + 0.25f * vis)).coerceAtLeast(0.8f), paint)
        }

        for (j in 0 until 48) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h
            val a = 0.45f + rnd.nextFloat() * 0.5f
            val coreSize = (0.0016f + rnd.nextFloat() * 0.0024f) * minDim
            val glowSize = coreSize * (2.8f + rnd.nextFloat() * 2.2f)
            val vis = starVisibility(loopAngle, genSeed + 50_000 + j * 113, allowSlowFade = true, minTwinkleFloor = 0.16f)
            if (vis <= 0.005f) continue
            val scaledGlow = (glowSize * (0.78f + 0.28f * vis)).positiveRadius()
            paint.shader = RadialGradient(
                sx, sy, scaledGlow,
                intArrayOf(Color.argb((a * vis * 130).toInt().coerceIn(0, 255), 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(sx, sy, scaledGlow, paint)
            paint.shader = null
            paint.color = Color.argb((a * vis * 255).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(sx, sy, (coreSize * (0.80f + 0.25f * vis)).coerceAtLeast(1f), paint)
        }

        for (j in 0 until 12) {
            val sx = rnd.nextFloat() * w
            val sy = rnd.nextFloat() * h
            val flareLen = (0.012f + rnd.nextFloat() * 0.02f) * minDim
            val vis = starVisibility(loopAngle, genSeed + 90_000 + j * 131, allowSlowFade = false, minTwinkleFloor = 0.42f)
            val scaledFlare = flareLen * (0.78f + 0.30f * vis)
            paint.color = Color.argb((200 * vis).toInt().coerceIn(0, 255), 255, 255, 255)
            paint.strokeWidth = (0.0012f * minDim).coerceAtLeast(1.1f)
            canvas.drawLine(sx - scaledFlare, sy, sx + scaledFlare, sy, paint)
            canvas.drawLine(sx, sy - scaledFlare, sx, sy + scaledFlare, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(sx, sy, (0.0028f * minDim * (0.85f + 0.20f * vis)).coerceAtLeast(1.6f), paint)
        }

        paint.alpha = 255
        paint.strokeWidth = 1f
    }

    private fun starVisibility(
        loopAngle: Float,
        seed: Int,
        allowSlowFade: Boolean,
        minTwinkleFloor: Float,
    ): Float {
        val phaseOffset = seededRange(seed + 61, 0f, 2f * PI.toFloat())
        return if (allowSlowFade && seededUnit(seed + 47) < 0.34f) {
            slowFadeVisibility(
                angleRad = loopAngle,
                cycles = seededCycles(seed + 19, 1, 2),
                phaseOffset = phaseOffset,
                threshold = seededRange(seed + 71, 0.22f, 0.38f),
            )
        } else {
            twinkleVisibility(
                angleRad = loopAngle,
                cycles = seededCycles(seed + 19, 3, 6),
                phaseOffset = phaseOffset,
                floor = seededRange(seed + 73, minTwinkleFloor, minTwinkleFloor + 0.20f),
            )
        }
    }

    private fun resolveColor(index: Int, palette: AnimationPalette, isHighlight: Boolean): Int {
        if (isHighlight) {
            return if (index % 2 == 0) 0xFFE0F2FE.toInt() else 0xFFFCE7F3.toInt()
        }
        val cosmicColor = cosmicBluePinkTones[index % cosmicBluePinkTones.size]
        val paletteColor = palette.colorAt(index)
        // Blend palette color with signature blue/pink cosmic tones
        return if (index % 3 == 0) paletteColor else cosmicColor
    }
}
