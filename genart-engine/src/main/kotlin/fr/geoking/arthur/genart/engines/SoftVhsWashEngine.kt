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
 * Lavis VHS doux — Gentle VHS chroma drift + soft scan — no strobe/flash (Auto/TV safe).
 *
 * Inspiration: VHS aesthetic (public domain look); original soft implementation.
 * License: Original
 * Theme: retro_crt
 */
@Composable
internal fun SoftVhsWashEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "softvhswash")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "softvhswash_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val chroma = when (quality) {
        GenartQuality.Low -> 0.6f
        GenartQuality.Medium -> 0.9f
        GenartQuality.High -> 1.1f
    }
    val scan = when (quality) {
        GenartQuality.Low -> 0.5f
        GenartQuality.Medium -> 0.7f
        GenartQuality.High -> 0.9f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(SOFT_VHS_WASH_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iChroma", chroma)
            shader.setFloatUniform("iScan", scan)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        SoftVhsWashCpu(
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
private fun SoftVhsWashCpu(

    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,

) {
    ShaderWaveSmoothBandsCpu(
        t = t,
        energy = energy,
        c0 = c0,
        c1 = c1,
        c2 = c2,
        quality = quality,
        modifier = modifier,
    )
}

private fun lerpSoftVhsWash(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val SOFT_VHS_WASH_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iChroma;
    uniform float iScan;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(17.13, 41.97));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        // Continuous chroma drift (no floored scanline cells).
        float drift = (sin(uv.y * 28.0 + iTime * 1.4) * 0.5 + sin(uv.y * 9.0 - iTime * 0.7) * 0.5)
            * iChroma * 0.012;
        float2 uvr = uv + float2(drift, 0.0);
        float2 uvb = uv - float2(drift, 0.0);
        // Soft scan modulation — low amplitude sine, not hard strips.
        float band = 0.5 + 0.5 * sin((uv.y + iTime * 0.05) * 18.0);
        float3 base = mix(iColor0, mix(iColor1, iColor2, smoothstep(0.0, 1.0, uv.x)), smoothstep(0.0, 1.0, uv.y));
        float3 col = float3(base.r * (0.9 + 0.1 * uvr.x), base.g, base.b * (0.9 + 0.1 * uvb.x));
        float scan = 1.0 - iScan * 0.10 * band;
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        float vig = smoothstep(1.2, 0.25, length(uv - 0.5));
        col = col * scan * iEnergy * vig + dither;
        return half4(half3(col), 1.0);
    }
"""
