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
 * Poussière en orbite — Soft dust particles on elliptical orbits with trail glow.
 *
 * Inspiration: Orbital particle systems; original Canvas/AGSL hybrid-friendly still.
 * License: Original
 * Theme: particles
 */
@Composable
internal fun SoftOrbitDustEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "softorbitdust")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "softorbitdust_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFFFDE68A) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFF7DD3FC) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFDA4AF) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val count = when (quality) {
        GenartQuality.Low -> 12.0f
        GenartQuality.Medium -> 24.0f
        GenartQuality.High -> 36.0f
    }
    val ecc = when (quality) {
        GenartQuality.Low -> 0.4f
        GenartQuality.Medium -> 0.5f
        GenartQuality.High -> 0.6f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(SOFT_ORBIT_DUST_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iCount", count)
            shader.setFloatUniform("iEcc", ecc)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        SoftOrbitDustCpu(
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
private fun SoftOrbitDustCpu(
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
                    lerpSoftOrbitDust(c0, c1, n * 2f)
                } else {
                    lerpSoftOrbitDust(c1, c2, (n - 0.5f) * 2f)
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

private fun lerpSoftOrbitDust(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val SOFT_ORBIT_DUST_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iCount;
    uniform float iEcc;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float hash11(float n) { return fract(sin(n) * 43758.5453); }
    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float acc = 0.0;
        float3 col = float3(0.0);
        float n = clamp(iCount, 8.0, 40.0);
        for (int i = 0; i < 40; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float a = iTime * (0.15 + hash11(fi) * 0.25) + fi;
            float rx = 0.15 + hash11(fi + 3.0) * 0.55;
            float ry = rx * (0.55 + iEcc * 0.35);
            float2 c = float2(cos(a) * rx, sin(a) * ry);
            float d = length(uv - c);
            float g = exp(-d * d * 900.0);
            float3 tint = mix(iColor0, mix(iColor1, iColor2, hash11(fi + 7.0)), hash11(fi + 9.0));
            col += tint * g;
            acc += g;
        }
        float3 deep = float3(0.015, 0.02, 0.045);
        return half4(half3(mix(deep, col, clamp(acc, 0.0, 1.0) * iEnergy)), 1.0);
    }
"""
