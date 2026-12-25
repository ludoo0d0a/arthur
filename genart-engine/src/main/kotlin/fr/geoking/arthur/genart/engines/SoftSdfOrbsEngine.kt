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
 * Orbes SDF fusionnés — Soft-min SDF orb union with cheap raymarch lighting.
 *
 * Inspiration: IQ SDF primitives + smooth-min (public articles); original scene.
 * License: Original (algorithm inspiration IQ)
 * Theme: tunnels_raymarch
 */
@Composable
internal fun SoftSdfOrbsEngine(
    isActive: Boolean,
    paletteColors: List<Color>,
    quality: GenartQuality,
    brightness: Float,
    speed: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "softsdforbs")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween((80000 / speed.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "softsdforbs_t",
    )
    val c0 = TonalPalette.brightness(paletteColors.getOrElse(0) { Color(0xFF38BDF8) }, brightness)
    val c1 = TonalPalette.brightness(paletteColors.getOrElse(1) { Color(0xFFC084FC) }, brightness)
    val c2 = TonalPalette.brightness(paletteColors.getOrElse(2) { Color(0xFFFB7185) }, brightness)
    val energy = if (isActive) 1f else 0.55f
    val orbs = when (quality) {
        GenartQuality.Low -> 2.0f
        GenartQuality.Medium -> 3.0f
        GenartQuality.High -> 4.0f
    }
    val smoothK = when (quality) {
        GenartQuality.Low -> 0.2f
        GenartQuality.Medium -> 0.25f
        GenartQuality.High -> 0.3f
    }
    val maxSteps = when (quality) {
        GenartQuality.Low -> 20.0f
        GenartQuality.Medium -> 32.0f
        GenartQuality.High -> 44.0f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(SOFT_SDF_ORBS_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", t)
            shader.setFloatUniform("iEnergy", energy)
            shader.setFloatUniform("iOrbs", orbs)
            shader.setFloatUniform("iSmoothK", smoothK)
            shader.setFloatUniform("iMaxSteps", maxSteps)
            shader.setFloatUniform("iColor0", c0.red, c0.green, c0.blue)
            shader.setFloatUniform("iColor1", c1.red, c1.green, c1.blue)
            shader.setFloatUniform("iColor2", c2.red, c2.green, c2.blue)
            drawRect(brush = brush)
        }
    } else {
        SoftSdfOrbsCpu(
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
private fun SoftSdfOrbsCpu(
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
                    lerpSoftSdfOrbs(c0, c1, n * 2f)
                } else {
                    lerpSoftSdfOrbs(c1, c2, (n - 0.5f) * 2f)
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

private fun lerpSoftSdfOrbs(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

internal const val SOFT_SDF_ORBS_AGSL = """
uniform float2 iResolution;
    uniform float iTime;
    uniform float iEnergy;
    uniform float iOrbs;
    uniform float iSmoothK;
    uniform float iMaxSteps;
    uniform float3 iColor0;
    uniform float3 iColor1;
    uniform float3 iColor2;

    float smin(float a, float b, float k) {
        float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
        return mix(b, a, h) - k * h * (1.0 - h);
    }
    float mapScene(float3 p, float t) {
        float d = 1e5;
        float n = clamp(iOrbs, 2.0, 4.0);
        for (int i = 0; i < 4; i++) {
            if (float(i) >= n) break;
            float fi = float(i);
            float3 c = float3(
                cos(t * (0.3 + fi * 0.1) + fi) * 0.55,
                sin(t * (0.25 + fi * 0.08) + fi * 1.3) * 0.35,
                sin(t * 0.2 + fi) * 0.25
            );
            d = smin(d, length(p - c) - (0.28 - fi * 0.03), max(iSmoothK, 0.05));
        }
        return d;
    }
    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - 0.5 * iResolution) / iResolution.y;
        float3 ro = float3(0.0, 0.0, -2.2);
        float3 rd = normalize(float3(uv, 1.6));
        float t = 0.0;
        float hit = 0.0;
        float steps = clamp(iMaxSteps, 12.0, 48.0);
        for (int i = 0; i < 48; i++) {
            if (float(i) >= steps) break;
            float3 p = ro + rd * t;
            float d = mapScene(p, iTime * 0.4);
            if (d < 0.004) { hit = 1.0; break; }
            t += d;
            if (t > 6.0) break;
        }
        float3 deep = float3(0.02, 0.03, 0.06);
        float3 mid = mix(iColor0, mix(iColor1, iColor2, hit * 0.6), hit);
        float shade = hit * (0.55 + 0.45 * (1.0 - t / 6.0));
        return half4(half3(mix(deep, mid, shade * iEnergy)), 1.0);
    }
"""
