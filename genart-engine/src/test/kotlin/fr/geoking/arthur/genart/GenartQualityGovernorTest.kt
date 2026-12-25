package fr.geoking.arthur.genart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GenartQualityGovernorTest {

    @Test
    fun startsAtInitialQualityAndFullScale() {
        val g = GenartQualityGovernor(
            targetFps = 30,
            initialQuality = GenartQuality.Medium,
        )
        val s = g.state()
        assertEquals(GenartQuality.Medium, s.quality)
        assertEquals(1f, s.renderScaleMultiplier, 1e-4f)
        assertEquals(30, s.targetFps)
    }

    @Test
    fun degradesScaleBeforeQualityWhenFramesAreSlow() {
        val g = GenartQualityGovernor(
            targetFps = 30,
            initialQuality = GenartQuality.High,
            minFramesBeforeDegrade = 3,
            minFramesBeforeRecover = 1000,
            recoverStreakNeeded = 1000,
            emaAlpha = 1f, // instant EMA for deterministic tests
        )
        // 50 ms frames >> 33.3 ms budget at 30 fps
        repeat(20) { g.onFrameDurationNs(50_000_000L) }
        val s = g.state()
        assertTrue(
            s.renderScaleMultiplier < 1f || s.quality.ordinal < GenartQuality.High.ordinal,
            "expected degrade, got quality=${s.quality} scale=${s.renderScaleMultiplier}",
        )
        // First steps should prefer scale over dropping High → Medium
        assertTrue(
            s.quality == GenartQuality.High && s.renderScaleMultiplier < 1f ||
                s.quality.ordinal <= GenartQuality.Medium.ordinal,
            "scale-first degrade violated: $s",
        )
    }

    @Test
    fun eventuallyDropsQualityWhenScaleFloorIsHit() {
        val g = GenartQualityGovernor(
            targetFps = 30,
            initialQuality = GenartQuality.High,
            initialScaleMultiplier = GenartQualityGovernor.MIN_SCALE_MUL,
            minFramesBeforeDegrade = 2,
            minFramesBeforeRecover = 10_000,
            recoverStreakNeeded = 10_000,
            emaAlpha = 1f,
        )
        repeat(3) { g.onFrameDurationNs(60_000_000L) }
        assertEquals(GenartQuality.Medium, g.state().quality)
        // After quality drop, scale resets to full then may degrade again under load;
        // only assert the tier change here.
        assertTrue(g.state().renderScaleMultiplier <= 1f)
    }

    @Test
    fun recoversQualityWhenHeadroomReturns_withHysteresis() {
        val g = GenartQualityGovernor(
            targetFps = 30,
            initialQuality = GenartQuality.Low,
            minFramesBeforeDegrade = 2,
            minFramesBeforeRecover = 5,
            recoverStreakNeeded = 5,
            emaAlpha = 1f,
            recoverRatio = 0.9f,
        )
        // Comfortable frames (~10 ms << 33 ms budget)
        repeat(20) { g.onFrameDurationNs(10_000_000L) }
        val s = g.state()
        assertTrue(
            s.quality.ordinal > GenartQuality.Low.ordinal ||
                s.renderScaleMultiplier > GenartQualityGovernor.MIN_SCALE_MUL,
            "expected recover from Low, got $s",
        )
    }

    @Test
    fun doesNotOscillateAcrossSingleBorderlineFrame() {
        val g = GenartQualityGovernor(
            targetFps = 30,
            initialQuality = GenartQuality.Medium,
            minFramesBeforeDegrade = 10,
            minFramesBeforeRecover = 40,
            recoverStreakNeeded = 30,
            emaAlpha = 0.5f,
        )
        // Warm up at budget edge
        repeat(15) { g.onFrameDurationNs(34_000_000L) }
        val mid = g.state()
        // Alternate slow/fast — hysteresis should damp thrashing
        repeat(60) { i ->
            val ns = if (i % 2 == 0) 40_000_000L else 20_000_000L
            g.onFrameDurationNs(ns)
        }
        val end = g.state()
        // Quality should not flip every few frames; at most one tier away from mid
        assertTrue(
            kotlin.math.abs(end.quality.ordinal - mid.quality.ordinal) <= 1,
            "oscillation: mid=$mid end=$end",
        )
    }

    @Test
    fun budgetFollowsTargetFps() {
        assertEquals(33_333_333L, GenartQualityGovernor.nanosPerFrame(30), 1_000L)
        assertEquals(16_666_666L, GenartQualityGovernor.nanosPerFrame(60), 1_000L)
    }

    @Test
    fun tvPresets_heavyEnginesStartLow() {
        assertEquals(GenartQuality.Low, ShaderWaveTvPresets.recommendedCeiling("cosineplasma"))
        assertEquals(GenartQuality.Low, ShaderWaveTvPresets.recommendedCeiling("juliaambientwash"))
        assertEquals(GenartQuality.High, ShaderWaveTvPresets.recommendedCeiling("softmetaballs"))
        assertEquals(GenartQuality.Medium, ShaderWaveTvPresets.recommendedCeiling("domainwarpfbm"))
    }

    @Test
    fun classifyFromBakeMs_thresholds() {
        assertEquals(ShaderWaveTvPresets.CostTier.Light, ShaderWaveTvPresets.classifyFromBakeMs(12.0))
        assertEquals(ShaderWaveTvPresets.CostTier.Moderate, ShaderWaveTvPresets.classifyFromBakeMs(25.0))
        assertEquals(ShaderWaveTvPresets.CostTier.Heavy, ShaderWaveTvPresets.classifyFromBakeMs(120.0))
    }

    @Test
    fun tvPresets_matchMeasuredModerateBand() {
        assertEquals(
            ShaderWaveTvPresets.CostTier.Moderate,
            ShaderWaveTvPresets.tierFor("domainwarpfbm"),
        )
        assertEquals(
            ShaderWaveTvPresets.CostTier.Moderate,
            ShaderWaveTvPresets.tierFor("nebuladustveil"),
        )
        assertEquals(
            ShaderWaveTvPresets.CostTier.Moderate,
            ShaderWaveTvPresets.tierFor("softvhswash"),
        )
        assertEquals(
            ShaderWaveTvPresets.CostTier.Moderate,
            ShaderWaveTvPresets.tierFor("spiralcorridor"),
        )
    }
}

private fun assertEquals(expected: Long, actual: Long, delta: Long) {
    assertTrue(
        kotlin.math.abs(expected - actual) <= delta,
        "expected $expected ±$delta but was $actual",
    )
}
