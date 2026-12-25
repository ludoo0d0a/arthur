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
 * Cercles empilés ondulants — Animated circle-pack cells with ripple phase offsets.
 *
 * Inspiration: Circle packing aesthetic; original AGSL.
 * License: Original
 * Theme: geometric_tilings
 */
@Composable
internal fun CirclePackRippleEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "circlepackripple")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "circlepackripple_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFF5EEAD4) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF93C5FD) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFF0ABFC) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val density = when (quality) {
        GenartQuality.Low -> 4.0f
        GenartQuality.Medium -> 6.0f
        GenartQuality.High -> 8.0f
    }
    val ripple = when (quality) {
        GenartQuality.Low -> 0.6f
        GenartQuality.Medium -> 0.9f
        GenartQuality.High -> 1.2f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(CIRCLE_PACK_RIPPLE_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iDensity", density)
            shader.setFloatUniform("iRipple", ripple)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        CirclePackRippleCpu(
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
private fun CirclePackRippleCpu(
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
                    lerpCirclePackRipple(c0, c1, n * 2f)
                } else {
                    lerpCirclePackRipple(c1, c2, (n - 0.5f) * 2f)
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

private fun lerpCirclePackRipple(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val CIRCLE_PACK_RIPPLE_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iDensity;
    uniform float iRipple;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(43.17, 97.31));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution.y;
        float dens = max(iDensity, 3.0);
        float2 g = uv * dens;
        float2 cell = floor(g);
        float2 f = fract(g) - 0.5;
        float rad = 0.28 + 0.12 * hash21(cell);
        float phase = hash21(cell + 17.0) * 6.28318;
        float ripple = sin(iTime * max(iRipple, 0.2) + phase) * 0.04;
        float d = length(f) - (rad + ripple);
        float edge = smoothstep(0.04, 0.0, abs(d));
        float fill = smoothstep(0.02, -0.02, d);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, fill), edge + fill * 0.5);
        float3 deep = float3(0.03, 0.04, 0.07);
        return half4(half3(mix(deep, mid, (edge + fill * 0.35) * iEnergy)), 1.0);
    }
"""
