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
 * Voile de poussière nébuleuse — Layered nebula dust veil with slow parallax noise.
 *
 * Inspiration: FBM nebula washes; original AGSL.
 * License: Original
 * Theme: light_aurora
 */
@Composable
internal fun NebulaDustVeilEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "nebuladustveil")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "nebuladustveil_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFF34D399) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF60A5FA) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFC4B5FD) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val layers = when (quality) {
        GenartQuality.Low -> 2.0f
        GenartQuality.Medium -> 3.0f
        GenartQuality.High -> 4.0f
    }
    val parallax = when (quality) {
        GenartQuality.Low -> 0.8f
        GenartQuality.Medium -> 1.0f
        GenartQuality.High -> 1.2f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(NEBULA_DUST_VEIL_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iLayers", layers)
            shader.setFloatUniform("iParallax", parallax)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        NebulaDustVeilCpu(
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
private fun NebulaDustVeilCpu(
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
                    lerpNebulaDustVeil(c0, c1, n * 2f)
                } else {
                    lerpNebulaDustVeil(c1, c2, (n - 0.5f) * 2f)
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

private fun lerpNebulaDustVeil(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val NEBULA_DUST_VEIL_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iLayers;
    uniform float iParallax;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash21(float2 p) {
        p = fract(p * float2(113.17, 271.9));
        p += dot(p, p + 19.19);
        return fract(p.x * p.y);
    }
    float vn(float2 p) {
        float2 i = floor(p); float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        return mix(mix(hash21(i), hash21(i+float2(1,0)), f.x),
                   mix(hash21(i+float2(0,1)), hash21(i+float2(1,1)), f.x), f.y);
    }
    float fbm(float2 p) {
        float v = 0.0; float a = 0.5;
        for (int i = 0; i < 5; i++) { v += a * vn(p); p *= 2.05; a *= 0.5; }
        return v;
    }
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / iResolution;
        float layers = clamp(iLayers, 2.0, 5.0);
        float3 col = float3(0.0);
        for (int i = 0; i < 5; i++) {
            if (float(i) >= layers) break;
            float fi = float(i);
            float2 p = uv * (1.5 + fi * 0.4) + float2(iTime * (0.02 + fi * 0.01) * iParallax, fi * 3.1);
            float f = fbm(p);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, fi / layers), f);
            col += tint * f * (0.35 / (fi + 1.0));
        }
        float3 deep = float3(0.02, 0.025, 0.06);
        float vig = smoothstep(1.2, 0.2, length(uv - 0.5));
        return half4(half3(mix(deep, col, iEnergy * vig)), 1.0);
    }
"""
