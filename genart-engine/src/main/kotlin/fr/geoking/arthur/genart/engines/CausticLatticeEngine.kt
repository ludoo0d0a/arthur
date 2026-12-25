package fr.geoking.arthur.genart.engines

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import fr.geoking.arthur.genart.GenartQuality
import fr.geoking.arthur.genart.TonalPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Treillis de caustiques — Animated caustic lattice via summed sines (pool-floor look).
 *
 * Inspiration: Classic water caustic approximation (sum-of-sines); original AGSL.
 * License: Original
 * Theme: water_caustics
 */
@Composable
internal fun CausticLatticeEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "causticlattice")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "causticlattice_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFF67E8F9) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF38BDF8) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFA5F3FC) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val waves = when (quality) {
        GenartQuality.Low -> 3.0f
        GenartQuality.Medium -> 4.0f
        GenartQuality.High -> 5.0f
    }
    val scale = when (quality) {
        GenartQuality.Low -> 3.0f
        GenartQuality.Medium -> 4.0f
        GenartQuality.High -> 5.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(CAUSTIC_LATTICE_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iWaves", waves)
            shader.setFloatUniform("iScale", scale)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        CausticLatticeCpu(
            t = t,
            energy = energy,
            c0 = c0,
            c1 = c1,
            c2 = c2,
            quality = quality,
            modifier = modifier,
        )
    }
}

@Composable
private fun CausticLatticeCpu(
    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,
) {
    val cells = when (quality) {
        GenartQuality.Low -> 28
        GenartQuality.Medium -> 40
        GenartQuality.High -> 52
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(c0.copy(alpha = 0.35f * energy), Color(0xFF020617)),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = maxOf(w, h) * 0.9f,
            ),
        )
        val cellW = w / cells
        val cellH = h / cells
        val time = t * 0.15f
        for (iy in 0 until cells) {
            for (ix in 0 until cells) {
                val u = ix / cells.toFloat()
                val v = iy / cells.toFloat()
                val field = (
                    sin((u * 3.2f + v * 2.1f) * 2f * PI.toFloat() + time) +
                        cos((u * 2.4f - v * 3.1f) * 2f * PI.toFloat() - time * 0.7f)
                    ) * 0.25f + 0.5f
                val n = field.coerceIn(0f, 1f)
                val mid = if (n < 0.5f) {
                    lerpCausticLattice(c0, c1, n * 2f)
                } else {
                    lerpCausticLattice(c1, c2, (n - 0.5f) * 2f)
                }
                drawRect(
                    color = mid.copy(alpha = (0.2f + 0.55f * n) * energy),
                    topLeft = Offset(ix * cellW, iy * cellH),
                    size = androidx.compose.ui.geometry.Size(cellW + 1f, cellH + 1f),
                )
            }
        }
    }
}

private fun lerpCausticLattice(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val CAUSTIC_LATTICE_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iWaves;
    uniform float iScale;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * max(iScale, 2.0);
        float waves = clamp(iWaves, 2.0, 6.0);
        float v = 0.0;
        for (int i = 0; i < 6; i++) {
            if (float(i) >= waves) break;
            float fi = float(i);
            float2 dir = float2(cos(fi * 1.7), sin(fi * 1.3));
            v += sin(dot(p, dir) * (3.0 + fi) + iTime * (0.4 + fi * 0.05));
        }
        v = v / waves * 0.5 + 0.5;
        float edge = smoothstep(0.45, 0.55, v) * smoothstep(0.7, 0.55, v);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, v), edge + v * 0.35);
        float3 deep = float3(0.02, 0.05, 0.08);
        float vig = smoothstep(1.2, 0.25, length(uv - 0.5));
        return half4(half3(mix(deep, mid, (0.35 + 0.65 * v) * iEnergy * vig)), 1.0);
    }
"""
