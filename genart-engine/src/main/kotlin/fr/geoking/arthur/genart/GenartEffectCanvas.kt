package fr.geoking.arthur.genart

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity

/**
 * Dispatches to a procedural Canvas engine. Pauses visual intensity when [isActive] is false.
 *
 * Live path targets a near-4K look at High; Medium/Low render into a smaller buffer and
 * upscale with offscreen bilinear filtering so blur, particles, and AGSL stay fluid on
 * TV-sized panels without pixelation.
 *
 * When [adaptiveQuality] is true (TV ambient), a [GenartQualityGovernor] measures draw
 * time and may lower quality / scale with hysteresis. [targetFps] sets the governor's
 * frame budget (30 → ~33 ms, 60 → ~16 ms) so adaptive quality aims for that cadence.
 */
@Composable
fun GenartEffectCanvas(
    engine: GenartEngineId,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    paletteColors: List<Color> = TonalPalette.default(),
    quality: GenartQuality = GenartQuality.High,
    targetFps: Int? = null,
    adaptiveQuality: Boolean = false,
) {
    val palette = paletteColors.ifEmpty { TonalPalette.default() }
    val ceilingQuality = quality
    val fpsBudget = (targetFps ?: GenartQualityGovernor.DEFAULT_TV_TARGET_FPS)
        .coerceIn(GenartQualityGovernor.MIN_FPS, GenartQualityGovernor.MAX_FPS)
    val governor = remember(engine, ceilingQuality, adaptiveQuality, fpsBudget) {
        if (adaptiveQuality) {
            GenartQualityGovernor(
                targetFps = fpsBudget,
                initialQuality = ceilingQuality,
                // 30 fps starts slightly softer so the first seconds stay under budget.
                initialScaleMultiplier = if (fpsBudget <= 30) 0.94f else 1f,
            )
        } else {
            null
        }
    }
    var adaptive by remember(governor) {
        mutableStateOf(
            governor?.state()
                ?: GenartAdaptiveState(
                    quality = ceilingQuality,
                    renderScaleMultiplier = 1f,
                    emaFrameMs = 0.0,
                    targetFps = targetFps ?: 0,
                    sampleCount = 0,
                ),
        )
    }
    // Draw-thread → frame-thread sample handoff (avoid Compose state writes during draw).
    val drawSampleNs = remember { LongArray(1) }

    LaunchedEffect(governor, targetFps) {
        val g = governor ?: return@LaunchedEffect
        if (targetFps != null) g.targetFps = targetFps
    }

    LaunchedEffect(governor, isActive) {
        val g = governor ?: return@LaunchedEffect
        if (!isActive) return@LaunchedEffect
        var lastSample = 0L
        while (true) {
            withFrameNanos { /* pace with display */ }
            val sample = drawSampleNs[0]
            if (sample > 0L && sample != lastSample) {
                lastSample = sample
                adaptive = g.onFrameDurationNs(sample)
            }
        }
    }

    val effectiveQuality = if (adaptiveQuality) {
        minQuality(ceilingQuality, adaptive.quality)
    } else {
        ceilingQuality
    }
    val scaleMul = if (adaptiveQuality) adaptive.renderScaleMultiplier else 1f

    val brightness by animateFloatAsState(
        targetValue = if (isActive) 1.28f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "genart_brightness",
    )
    val speed by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.35f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "genart_speed",
    )
    val fillScale = GenartStillFx.FILL_SCALE
    val contrastWash = when {
        !isActive -> 0.04f
        effectiveQuality == GenartQuality.High -> 0.10f
        else -> 0.06f
    }
    val vignetteAlpha = when {
        !isActive -> 0.18f
        effectiveQuality == GenartQuality.High -> 0.28f
        else -> 0.20f
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val minSidePx = with(density) {
            minOf(boxMaxWidth.toPx(), boxMaxHeight.toPx())
        }
        val renderScale = GenartPerf.effectiveRenderScale(
            effectiveQuality,
            minSidePx,
            scaleMul,
        )
        val contentModifier = if (renderScale < 0.999f) {
            Modifier
                .requiredSize(
                    width = boxMaxWidth * renderScale,
                    height = boxMaxHeight * renderScale,
                )
                .graphicsLayer {
                    // Offscreen + scale → GPU bilinear upsample (smooth, not blocky).
                    compositingStrategy = CompositingStrategy.Offscreen
                    val up = fillScale / renderScale
                    scaleX = up
                    scaleY = up
                    transformOrigin = TransformOrigin.Center
                }
        } else {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = fillScale
                    scaleY = fillScale
                }
        }

        Box(
            modifier = contentModifier.drawWithContent {
                val t0 = System.nanoTime()
                drawContent()
                if (governor != null && isActive) {
                    drawSampleNs[0] = System.nanoTime() - t0
                }
                val minDim = size.minDimension
                if (minDim <= 0f) return@drawWithContent
                val cx = size.width * 0.5f
                val cy = size.height * 0.48f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = contrastWash),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = (minDim * 0.55f).positiveRadius(),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = vignetteAlpha),
                        ),
                        center = Offset(cx, cy),
                        radius = (minDim * 0.78f).positiveRadius(),
                    ),
                )
            },
        ) {
            GenartRegistry.descriptorFor(engine).render(
                isActive,
                palette,
                effectiveQuality,
                brightness,
                speed,
                Modifier.fillMaxSize(),
            )
        }
    }
}

private fun minQuality(a: GenartQuality, b: GenartQuality): GenartQuality =
    if (a.ordinal <= b.ordinal) a else b
