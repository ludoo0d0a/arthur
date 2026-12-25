package fr.geoking.arthur.genart.engines

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import fr.geoking.arthur.genart.GenartQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth Canvas fallback for shader-wave engines (API &lt; 33).
 *
 * Uses soft radial layers only — never coarse cell grids, posterized palettes,
 * or upscaled low-res buffers. AGSL remains the primary path on API 33+.
 */
@Composable
internal fun ShaderWaveSmoothFieldCpu(
    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,
    seed: Float = 0f,
) {
    val layers = when (quality) {
        GenartQuality.Low -> 10
        GenartQuality.Medium -> 14
        GenartQuality.High -> 18
    }
    val colors = listOf(c0, c1, c2)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        val time = t * 0.12f + seed

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    c0.copy(alpha = 0.42f * energy),
                    Color(0xFF061018).copy(alpha = energy),
                    Color(0xFF020617),
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = maxOf(w, h) * 0.95f,
            ),
        )

        for (i in 0 until layers) {
            val tint = colors[i % colors.size]
            val phase = time * (0.55f + (i % 5) * 0.08f) + i * 1.37f + seed
            val u = 0.5f + 0.38f * sin(phase * 0.9f + i * 0.7f)
            val v = 0.48f + 0.32f * cos(phase * 0.75f - i * 0.55f)
            val cx = w * u
            val cy = h * v
            val radius = minDim * (0.18f + (i % 6) * 0.035f + 0.04f * sin(phase + i))
            val alpha = (0.10f + 0.12f * ((i % 4) / 3f)) * energy
            drawCircle(
                brush = Brush.radialGradient(
                    0f to tint.copy(alpha = alpha * 1.15f),
                    0.45f to tint.copy(alpha = alpha * 0.55f),
                    1f to Color.Transparent,
                    center = Offset(cx - radius * 0.12f, cy - radius * 0.18f),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }

        // Soft ribbon washes for motion without banding / cells.
        for (i in 0 until 4) {
            val tint = colors[i % colors.size]
            val y = h * (0.22f + i * 0.18f)
            val wobble = sin(time * 0.8f + i * 1.1f) * minDim * 0.04f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to tint.copy(alpha = 0.14f * energy),
                    1f to Color.Transparent,
                    center = Offset(w * 0.5f + wobble, y),
                    radius = minDim * (0.55f + i * 0.05f),
                ),
                radius = minDim * (0.55f + i * 0.05f),
                center = Offset(w * 0.5f + wobble, y),
            )
        }

        // Gentle vignette (smooth radial, not a hard edge).
        drawRect(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                0.65f to Color.Transparent,
                1f to Color(0xFF020617).copy(alpha = 0.55f * energy),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = maxOf(w, h) * 0.72f,
            ),
        )
    }
}

/** Soft orbiting orbs — for SDF / metaball / particle-like fallbacks. */
@Composable
internal fun ShaderWaveSmoothOrbsCpu(
    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,
    orbCount: Int = 5,
) {
    val count = when (quality) {
        GenartQuality.Low -> (orbCount - 1).coerceAtLeast(3)
        GenartQuality.Medium -> orbCount.coerceAtLeast(4)
        GenartQuality.High -> (orbCount + 1).coerceAtLeast(5)
    }
    val colors = listOf(c0, c1, c2)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        drawRect(color = Color(0xFF050814))
        val angle = t * 2f * PI.toFloat() * 0.08f
        for (i in 0 until count) {
            val a = angle * (0.35f + i * 0.12f) + i * 2.1f
            val orbit = minDim * (0.12f + i * 0.04f)
            val cx = w * 0.5f + cos(a) * orbit
            val cy = h * 0.48f + sin(a * 0.9f) * orbit * 0.55f
            val r = minDim * (0.16f - i * 0.012f).coerceAtLeast(0.06f)
            val tint = colors[i % colors.size]
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.White.copy(alpha = 0.55f * energy),
                    0.35f to tint.copy(alpha = 0.5f * energy),
                    0.75f to tint.copy(alpha = 0.14f * energy),
                    1f to Color.Transparent,
                    center = Offset(cx - r * 0.25f, cy - r * 0.3f),
                    radius = r * 1.25f,
                ),
                radius = r * 1.25f,
                center = Offset(cx, cy),
            )
        }
    }
}

/** Soft horizontal washes — for VHS / ridge / aurora band fallbacks without hard strips. */
@Composable
internal fun ShaderWaveSmoothBandsCpu(
    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,
) {
    val bands = when (quality) {
        GenartQuality.Low -> 5
        GenartQuality.Medium -> 7
        GenartQuality.High -> 9
    }
    val colors = listOf(c0, c1, c2)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0B1220), Color(0xFF060810), Color(0xFF020408)),
            ),
        )
        for (i in 0 until bands) {
            val tint = colors[i % colors.size]
            val y = h * (0.12f + i * (0.76f / bands.coerceAtLeast(1)))
            val drift = sin(t * 0.2f + i * 1.3f) * minDim * 0.03f
            val r = minDim * (0.28f + (i % 3) * 0.06f)
            drawCircle(
                brush = Brush.radialGradient(
                    0f to tint.copy(alpha = 0.28f * energy),
                    0.5f to tint.copy(alpha = 0.12f * energy),
                    1f to Color.Transparent,
                    center = Offset(w * 0.5f + drift, y),
                    radius = r,
                ),
                radius = r,
                center = Offset(w * 0.5f + drift, y),
            )
        }
    }
}
