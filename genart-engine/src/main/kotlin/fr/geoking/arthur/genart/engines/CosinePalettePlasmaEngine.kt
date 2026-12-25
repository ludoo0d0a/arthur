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
 * Plasma palette cosinus — Classic cosine-palette plasma field with soft vignette.
 *
 * Inspiration: Cosine color palette (Inigo Quilez, publicly documented); plasma field original.
 * License: Original (IQ palette formula is widely shared/public)
 * Theme: fluids_plasma
 */
@Composable
internal fun CosinePalettePlasmaEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "cosineplasma")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "cosineplasma_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val freq = when (quality) {
        GenartQuality.Low -> 2.5f
        GenartQuality.Medium -> 3.5f
        GenartQuality.High -> 4.5f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(COSINE_PALETTE_PLASMA_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iFreq", freq)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        CosinePalettePlasmaCpu(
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
private fun CosinePalettePlasmaCpu(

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
        seed = 1.48f,
    )
}

private fun lerpCosinePalettePlasma(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val COSINE_PALETTE_PLASMA_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iFreq;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float3 palette(float t, float3 a, float3 b, float3 c, float3 d) {
        return a + b * cos(6.2831853 * (c * t + d));
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float freq = max(iFreq, 1.0);
        float v = sin(p.x * freq + iTime * 0.3);
        v += sin((p.y * freq * 1.3) + iTime * 0.27);
        v += sin((p.x + p.y) * freq * 0.7 + iTime * 0.2);
        v += sin((p.x * 1.7 - p.y * 1.1) * freq * 0.55 - iTime * 0.18) * 0.65;
        v = v / 3.65 * 0.5 + 0.5;
        // Sub-LSB dither against gradient banding (full-res per-pixel evaluation).
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        v = clamp(v + dither * 1.5, 0.0, 1.0);
        float3 a = iColor0 * 0.55 + 0.25;
        float3 b = abs(iColor1 - iColor0) * 0.5 + 0.25;
        float3 c = float3(1.0, 0.8, 0.6);
        float3 d = iColor2 * 0.35;
        float3 col = palette(v, a, b, c, d);
        float vig = smoothstep(1.15, 0.2, length(uv - 0.5));
        col *= iEnergy * vig;
        col += dither;
        return half4(half3(col), 1.0);
    }
"""
