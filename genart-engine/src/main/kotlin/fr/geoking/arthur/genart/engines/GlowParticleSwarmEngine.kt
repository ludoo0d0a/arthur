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
 * Essaim de particules lumineuses — Gentle glowing particle swarm with shared wind scalar.
 *
 * Inspiration: Flocking / noise-driven particles; original.
 * License: Original
 * Theme: particles
 */
@Composable
internal fun GlowParticleSwarmEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "glowparticleswarm")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glowparticleswarm_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFF2D95) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF00F5FF) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFFE566) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val count = when (quality) {
        GenartQuality.Low -> 16.0f
        GenartQuality.Medium -> 28.0f
        GenartQuality.High -> 40.0f
    }
    val glow = when (quality) {
        GenartQuality.Low -> 0.7f
        GenartQuality.Medium -> 1.0f
        GenartQuality.High -> 1.2f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(GLOW_PARTICLE_SWARM_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iCount", count)
            shader.setFloatUniform("iGlow", glow)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        GlowParticleSwarmCpu(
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
private fun GlowParticleSwarmCpu(

    t: Float,
    energy: Float,
    c0: Color,
    c1: Color,
    c2: Color,
    quality: GenartQuality,
    modifier: Modifier,

) {
    val orbs = when (quality) {
        GenartQuality.Low -> 4
        GenartQuality.Medium -> 5
        GenartQuality.High -> 7
    }
    ShaderWaveSmoothOrbsCpu(
        t = t,
        energy = energy,
        c0 = c0,
        c1 = c1,
        c2 = c2,
        quality = quality,
        modifier = modifier,
        orbCount = orbs,
    )
}

private fun lerpGlowParticleSwarm(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val GLOW_PARTICLE_SWARM_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iCount;
    uniform float iGlow;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash11(float n) { return fract(sin(n * 127.1) * 43758.5453); }
    float n1(float x) {
        float i = floor(x); float f = fract(x);
        f = f * f * (3.0 - 2.0 * f);
        return mix(hash11(i), hash11(i + 1.0), f);
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float3 col = float3(0.0);
        float n = clamp(iCount, 10.0, 48.0);
        float wind = n1(iTime * 0.2) * 0.15;
        for (int i = 0; i < 48; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float px = fract(hash11(fi) + iTime * (0.02 + hash11(fi + 1.0) * 0.04) + wind);
            float py = fract(hash11(fi + 2.0) + sin(iTime * 0.3 + fi) * 0.02);
            float2 c = float2(px, py);
            float d = length((uv - c) * float2(iResolution.x / iResolution.y, 1.0));
            float g = exp(-d * d * (400.0 / max(iGlow, 0.4)));
            float3 tint = mix(iColor0, mix(iColor1, iColor2, hash11(fi + 5.0)), hash11(fi + 8.0));
            col += tint * g;
        }
        float3 deep = float3(0.02, 0.03, 0.06);
        return half4(half3(mix(deep, col, clamp(length(col), 0.0, 1.0) * iEnergy)), 1.0);
    }
"""
