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
 * Lavis bruit curl — Soft curl-noise derived flow field visualized as flowing ribbons.
 *
 * Inspiration: Curl noise (Bridson / Stam-style); original ambient visualization.
 * License: Original
 * Theme: noise_flow
 */
@Composable
internal fun CurlNoiseWashEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "curlnoisewash")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "curlnoisewash_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val scale = when (quality) {
        GenartQuality.Low -> 2.5f
        GenartQuality.Medium -> 3.5f
        GenartQuality.High -> 4.5f
    }
    val density = when (quality) {
        GenartQuality.Low -> 3.0f
        GenartQuality.Medium -> 5.0f
        GenartQuality.High -> 7.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(CURL_NOISE_WASH_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iScale", scale)
            shader.setFloatUniform("iDensity", density)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        CurlNoiseWashCpu(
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
private fun CurlNoiseWashCpu(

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
        seed = 0.37f,
    )
}

private fun lerpCurlNoiseWash(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val CURL_NOISE_WASH_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iScale;
    uniform float iDensity;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(127.1, 311.7));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    float n2(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i + float2(1,0)), f.x),
                   mix(hash21(i + float2(0,1)), hash21(i + float2(1,1)), f.x), f.y);
    }
    float2 curl(float2 p) {
        float e = 0.01;
        float n1 = n2(p + float2(0.0, e));
        float n2v = n2(p - float2(0.0, e));
        float n3 = n2(p + float2(e, 0.0));
        float n4 = n2(p - float2(e, 0.0));
        return normalize(float2(n1 - n2v, n4 - n3) + 1e-5);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = uv * iScale;
        float t = iTime * 0.2;
        float2 c = curl(p + t);
        float field = 0.0;
        float2 q = p;
        float dens = clamp(iDensity, 2.0, 8.0);
        for (int i = 0; i < 8; i++) {
            if (float(i) >= dens) break;
            q += c * 0.08;
            c = curl(q + t * 0.5);
            field += 0.12 * n2(q * 1.7);
        }
        float n = clamp(field, 0.0, 1.0);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, n), n);
        float vig = smoothstep(1.15, 0.25, length(uv - 0.5));
        float3 deep = float3(0.015, 0.02, 0.05);
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        float3 _colOut = (mix(deep, mid, (0.3 + 0.7 * n) * iEnergy * vig)) + dither;
        return half4(half3(_colOut), 1.0);
    }
"""
