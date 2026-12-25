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
 * Truchet hexagonal animé — Animated hexagonal Truchet arcs with slow palette cycling.
 *
 * Inspiration: Truchet tiling (classic public-domain pattern); hexagonal variant original.
 * License: Original / public-domain pattern
 * Theme: noise_flow
 */
@Composable
internal fun HexTruchetFlowEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "hextruchetflow")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hextruchetflow_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFF67E8F9) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFFA78BFA) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFF472B6) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val scale = when (quality) {
        GenartQuality.Low -> 5.0f
        GenartQuality.Medium -> 7.0f
        GenartQuality.High -> 9.0f
    }
    val stroke = when (quality) {
        GenartQuality.Low -> 0.08f
        GenartQuality.Medium -> 0.06f
        GenartQuality.High -> 0.045f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(HEX_TRUCHET_FLOW_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iScale", scale)
            shader.setFloatUniform("iStroke", stroke)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        HexTruchetFlowCpu(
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
private fun HexTruchetFlowCpu(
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
                    lerpHexTruchetFlow(c0, c1, n * 2f)
                } else {
                    lerpHexTruchetFlow(c1, c2, (n - 0.5f) * 2f)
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

private fun lerpHexTruchetFlow(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val HEX_TRUCHET_FLOW_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iStroke;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(269.5, 183.3));
        p += dot(p, p + 33.33);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution.y;
        float scale = max(iScale, 2.0);
        float2 g = uv * scale;
        float2 cell = floor(g);
        float2 f = fract(g);
        float flip = step(0.5, hash21(cell));
        if (flip > 0.5) f.x = 1.0 - f.x;
        float d1 = abs(length(f) - 0.5);
        float d2 = abs(length(f - 1.0) - 0.5);
        float d = min(d1, d2);
        float stroke = max(iStroke, 0.02);
        float line = smoothstep(stroke, stroke * 0.35, d);
        float pulse = 0.5 + 0.5 * sin(iTime * 0.4 + hash21(cell) * 6.28318);
        float3 tint = mix(iColor0, mix(iColor1, iColor2, pulse), line);
        float3 deep = float3(0.04, 0.05, 0.08);
        float3 col = mix(deep, tint, line * iEnergy);
        return half4(half3(col), 1.0);
    }
"""
