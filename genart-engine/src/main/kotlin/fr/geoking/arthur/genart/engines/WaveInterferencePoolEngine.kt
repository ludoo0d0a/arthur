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
 * Bassin d'interférences — Multi-source circular wave interference on a pool surface.
 *
 * Inspiration: Wave interference physics (public domain); original AGSL.
 * License: Original
 * Theme: water_caustics
 */
@Composable
internal fun WaveInterferencePoolEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "waveinterferencepool")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "waveinterferencepool_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val sources = when (quality) {
        GenartQuality.Low -> 2.0f
        GenartQuality.Medium -> 3.0f
        GenartQuality.High -> 4.0f
    }
    val wave = when (quality) {
        GenartQuality.Low -> 8.0f
        GenartQuality.Medium -> 10.0f
        GenartQuality.High -> 12.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(WAVE_INTERFERENCE_POOL_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iSources", sources)
            shader.setFloatUniform("iWave", wave)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        WaveInterferencePoolCpu(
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
private fun WaveInterferencePoolCpu(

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
        seed = 9.25f,
    )
}

private fun lerpWaveInterferencePool(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val WAVE_INTERFERENCE_POOL_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iSources;
    uniform float iWave;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float2 p = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float sources = clamp(iSources, 2.0, 5.0);
        float field = 0.0;
        for (int i = 0; i < 5; i++) {
            if (float(i) >= sources) break;
            float fi = float(i);
            float2 c = float2(cos(fi * 2.2) * 0.35, sin(fi * 1.7) * 0.25);
            float d = length(p - c);
            field += sin(d * max(iWave, 4.0) - iTime * 0.8 + fi);
        }
        field = field / sources * 0.5 + 0.5;
        float3 mid = mix(iColor0, mix(iColor1, iColor2, field), field);
        float3 deep = float3(0.02, 0.045, 0.07);
        float vig = smoothstep(1.15, 0.2, length(uv - 0.5));
        float dither = (fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
        float3 _colOut = (mix(deep, mid, field * iEnergy * vig)) + dither;
        return half4(half3(_colOut), 1.0);
    }
"""
