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
 * Lavis Julia ambient — Soft ambient Julia-set orbit wash (low iteration, palette-mapped).
 *
 * Inspiration: Julia set mathematics (public domain); original soft ambient mapping — not a Shadertoy port.
 * License: Original / public-domain math
 * Theme: fractals
 */
@Composable
internal fun JuliaAmbientWashEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "juliaambientwash")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "juliaambientwash_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val iters = when (quality) {
        GenartQuality.Low -> 16.0f
        GenartQuality.Medium -> 28.0f
        GenartQuality.High -> 40.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(JULIA_AMBIENT_WASH_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iIters", iters)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        JuliaAmbientWashCpu(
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
private fun JuliaAmbientWashCpu(

    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,

) {
    ShaderWaveSmoothFieldCpu(
        t = t,
        energy = energy,
        c0 = c0,
        c1 = c1,
        c2 = c2,
        quality = quality,
        modifier = modifier,
        seed = 4.81f,
    )
}

private fun lerpJuliaAmbientWash(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val JULIA_AMBIENT_WASH_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iIters;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float2 z = uv * 1.6;
        float2 c = float2(-0.4 + 0.2 * sin(iTime * 0.07), 0.55 * cos(iTime * 0.05));
        float n = 0.0;
        float maxI = clamp(iIters, 8.0, 48.0);
        float mod2 = 0.0;
        for (int i = 0; i < 48; i++) {
            if (float(i) >= maxI) break;
            z = float2(z.x * z.x - z.y * z.y, 2.0 * z.x * z.y) + c;
            mod2 = dot(z, z);
            if (mod2 > 16.0) break;
            n += 1.0;
        }
        // Continuous escape-time coloring (no posterized iteration bands).
        float t;
        if (n >= maxI) {
            t = 0.0;
        } else {
            float logZn = log(max(mod2, 1e-6)) * 0.5;
            float nu = log(logZn / log(2.0)) / log(2.0);
            t = clamp((n + 1.0 - nu) / maxI, 0.0, 1.0);
        }
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        t = clamp(t + dither * 1.2, 0.0, 1.0);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, smoothstep(0.0, 1.0, t)), smoothstep(0.0, 1.0, t));
        float3 deep = float3(0.02, 0.025, 0.05);
        float vig = smoothstep(1.2, 0.2, length(uv));
        float3 col = mix(deep, mid, t * iEnergy * vig);
        col += dither;
        return half4(half3(col), 1.0);
    }
"""
