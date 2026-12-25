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
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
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
    ShaderWaveSmoothFieldCpu(
        t = t,
        energy = energy,
        c0 = c0,
        c1 = c1,
        c2 = c2,
        quality = quality,
        modifier = modifier,
        seed = 8.88f,
    )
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
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        float3 _colOut = (mix(deep, mid, (0.35 + 0.65 * v) * iEnergy * vig)) + dither;
        return half4(half3(_colOut), 1.0);
    }
"""
