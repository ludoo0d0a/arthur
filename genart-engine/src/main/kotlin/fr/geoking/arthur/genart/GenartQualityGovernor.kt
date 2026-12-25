package fr.geoking.arthur.genart

/**
 * Runtime adaptive quality for live genart (TV ambient).
 *
 * Tracks an EMA of draw/frame durations and lowers [GenartQuality] and/or an extra
 * render-scale multiplier when the budget for [targetFps] is missed, then recovers
 * when headroom returns. Hysteresis (asymmetric thresholds + min dwell) prevents
 * oscillation between tiers.
 *
 * Degrade order: scale multiplier first, then quality tier.
 * Recover order: quality tier first, then scale multiplier.
 *
 * Scale stays continuous and bounded so upscales remain smooth (never nearest-neighbour
 * pixelation). Callers apply [GenartAdaptiveState.renderScaleMultiplier] on top of
 * [GenartPerf.liveRenderScale].
 */
class GenartQualityGovernor(
    targetFps: Int = DEFAULT_TV_TARGET_FPS,
    initialQuality: GenartQuality = GenartQuality.Medium,
    initialScaleMultiplier: Float = 1f,
    private val emaAlpha: Float = 0.18f,
    private val degradeRatio: Float = 1.18f,
    private val recoverRatio: Float = 0.68f,
    private val minFramesBeforeDegrade: Int = 24,
    private val minFramesBeforeRecover: Int = 90,
    private val recoverStreakNeeded: Int = 45,
) {
    var targetFps: Int = targetFps.coerceIn(MIN_FPS, MAX_FPS)
        set(value) {
            field = value.coerceIn(MIN_FPS, MAX_FPS)
            budgetNs = nanosPerFrame(field)
        }

    private var budgetNs: Long = nanosPerFrame(this.targetFps)
    private var emaFrameNs: Double = budgetNs.toDouble()
    private var quality: GenartQuality = initialQuality
    private var scaleMul: Float =
        initialScaleMultiplier.coerceIn(MIN_SCALE_MUL, MAX_SCALE_MUL)
    private var framesSinceChange: Int = minFramesBeforeDegrade
    private var recoverStreak: Int = 0
    private var sampleCount: Int = 0

    fun state(): GenartAdaptiveState =
        GenartAdaptiveState(
            quality = quality,
            renderScaleMultiplier = scaleMul,
            emaFrameMs = emaFrameNs / 1_000_000.0,
            targetFps = targetFps,
            sampleCount = sampleCount,
        )

    /**
     * Feed one measured draw or frame duration (nanoseconds).
     * Returns the updated adaptive state to apply on the next frame.
     */
    fun onFrameDurationNs(frameDurationNs: Long): GenartAdaptiveState {
        val clamped = frameDurationNs.coerceIn(1L, MAX_SAMPLE_NS)
        emaFrameNs = if (sampleCount == 0) {
            clamped.toDouble()
        } else {
            emaAlpha * clamped + (1.0 - emaAlpha) * emaFrameNs
        }
        sampleCount++
        framesSinceChange++

        val degradeThreshold = budgetNs * degradeRatio
        val recoverThreshold = budgetNs * recoverRatio

        when {
            emaFrameNs > degradeThreshold &&
                framesSinceChange >= minFramesBeforeDegrade -> {
                if (tryDegrade()) {
                    framesSinceChange = 0
                    recoverStreak = 0
                }
            }
            emaFrameNs < recoverThreshold -> {
                recoverStreak++
                if (recoverStreak >= recoverStreakNeeded &&
                    framesSinceChange >= minFramesBeforeRecover
                ) {
                    if (tryRecover()) {
                        framesSinceChange = 0
                        recoverStreak = 0
                    }
                }
            }
            else -> recoverStreak = 0
        }

        return state()
    }

    /** Test / diagnostics helper: force EMA without applying hysteresis. */
    internal fun seedEmaMs(ms: Double) {
        emaFrameNs = ms * 1_000_000.0
        if (sampleCount == 0) sampleCount = 1
    }

    private fun tryDegrade(): Boolean {
        if (scaleMul > MIN_SCALE_MUL + 1e-3f) {
            scaleMul = (scaleMul - SCALE_STEP).coerceAtLeast(MIN_SCALE_MUL)
            return true
        }
        val lower = quality.lowerOrNull() ?: return false
        quality = lower
        scaleMul = 1f
        return true
    }

    private fun tryRecover(): Boolean {
        val higher = quality.higherOrNull()
        if (higher != null) {
            quality = higher
            scaleMul = (scaleMul - SCALE_STEP * 0.5f).coerceIn(MIN_SCALE_MUL, MAX_SCALE_MUL)
            return true
        }
        if (scaleMul < MAX_SCALE_MUL - 1e-3f) {
            scaleMul = (scaleMul + SCALE_STEP).coerceAtMost(MAX_SCALE_MUL)
            return true
        }
        return false
    }

    companion object {
        const val DEFAULT_TV_TARGET_FPS = 30
        const val MIN_FPS = 24
        const val MAX_FPS = 60
        const val MIN_SCALE_MUL = 0.72f
        const val MAX_SCALE_MUL = 1f
        const val SCALE_STEP = 0.06f
        private const val MAX_SAMPLE_NS = 250_000_000L // 250 ms cap against stalls

        fun nanosPerFrame(fps: Int): Long =
            1_000_000_000L / fps.coerceIn(MIN_FPS, MAX_FPS)
    }
}

data class GenartAdaptiveState(
    val quality: GenartQuality,
    val renderScaleMultiplier: Float,
    val emaFrameMs: Double,
    val targetFps: Int,
    val sampleCount: Int,
)

private fun GenartQuality.lowerOrNull(): GenartQuality? = when (this) {
    GenartQuality.High -> GenartQuality.Medium
    GenartQuality.Medium -> GenartQuality.Low
    GenartQuality.Low -> null
}

private fun GenartQuality.higherOrNull(): GenartQuality? = when (this) {
    GenartQuality.Low -> GenartQuality.Medium
    GenartQuality.Medium -> GenartQuality.High
    GenartQuality.High -> null
}
