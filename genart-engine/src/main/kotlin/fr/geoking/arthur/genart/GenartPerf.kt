package fr.geoking.arthur.genart

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp

/**
 * Live-render cost controls shared by [GenartEffectCanvas] and soft-glow engines.
 *
 * TV ambient starts from a per-engine ceiling ([ShaderWaveTvPresets]) and may further
 * adapt via [GenartQualityGovernor]. Output is always upscaled with GPU bilinear /
 * offscreen compositing (never nearest-neighbour) so reduced internal resolution stays
 * smooth — never pixelated or blocky.
 */
object GenartPerf {
    /**
     * Fraction of the display size used for the live Canvas/AGSL buffer.
     * Output is upscaled with [GenartStillFx.FILL_SCALE] so the frame still fills.
     *
     * Scales tuned for TV 1080p/4K panels: High keeps most pixels; Medium/Low trade
     * internal resolution for frame time while relying on smooth filtering.
     */
    fun liveRenderScale(quality: GenartQuality, minSidePx: Float): Float {
        val large = minSidePx >= 1080f
        val uhd = minSidePx >= 2000f
        return when (quality) {
            GenartQuality.Low -> when {
                uhd -> 0.42f
                large -> 0.50f
                else -> 0.62f
            }
            GenartQuality.Medium -> when {
                uhd -> 0.55f
                large -> 0.62f
                else -> 0.78f
            }
            GenartQuality.High -> when {
                uhd -> 0.72f
                large -> 0.85f
                else -> 1f
            }
        }
    }

    /**
     * Effective internal buffer scale after the adaptive governor multiplier.
     * Floored so upscales never become visibly blocky on 4K.
     */
    fun effectiveRenderScale(
        quality: GenartQuality,
        minSidePx: Float,
        scaleMultiplier: Float = 1f,
    ): Float {
        val base = liveRenderScale(quality, minSidePx)
        val mul = scaleMultiplier.coerceIn(
            GenartQualityGovernor.MIN_SCALE_MUL,
            GenartQualityGovernor.MAX_SCALE_MUL,
        )
        return (base * mul).coerceIn(MIN_EFFECTIVE_SCALE, 1f)
    }

    /** Pixel size of the internal square bake used by TV perf harnesses. */
    fun internalSizePx(displayMinSidePx: Int, quality: GenartQuality): Int {
        val scale = liveRenderScale(quality, displayMinSidePx.toFloat())
        return (displayMinSidePx * scale).toInt().coerceAtLeast(64)
    }

    const val MIN_EFFECTIVE_SCALE = 0.36f
}

/**
 * Soft glow layers are expensive on TV GPUs. Keep full blur only at High;
 * Medium uses a lighter radius; Low skips the offscreen blur pass.
 */
internal fun Modifier.genartSoftBlur(quality: GenartQuality, radius: Dp): Modifier =
    when (quality) {
        GenartQuality.High -> blur(radius)
        GenartQuality.Medium -> blur(radius * 0.45f)
        GenartQuality.Low -> this
    }
