package fr.geoking.arthur.genart

/**
 * Per-shader TV quality ceilings and cost tiers for the shader wave (#258–#283).
 *
 * [recommendedCeiling] is the starting [GenartQuality] on Android TV before the
 * [GenartQualityGovernor] adapts. Values are derived from measured Canvas still-bake
 * costs at 1080p/4K internal resolutions (see `docs/shaders/tv-perf.md`, Robolectric
 * NATIVE / SDK 34, 2026-12-25) — heavier bakers start lower so live AGSL + SoftBlur
 * stay within a 30 fps budget on typical TV SoCs. Re-measure after engine changes.
 *
 * Vivid / multicolor palettes are unrelated and stay intact.
 */
object ShaderWaveTvPresets {
    enum class CostTier {
        /** Light still bake; safe to start at High on TV (capped to Medium at 30 fps). */
        Light,

        /** Mid cost; start at Medium. */
        Moderate,

        /** Heavy CPU/GPU; start at Low (governor may stay there). */
        Heavy,
    }

    /**
     * Stable slug → cost tier from measured 1080p Medium / 4K Medium Canvas bake ms.
     * Heavy: juliaambientwash (203.8 / 487.1), cosineplasma (186.2 / 594.2).
     * Moderate: softvhswash, nebuladustveil, domainwarpfbm, spiralcorridor (≥15 ms @1080 Med
     * or ≥40 ms @4K Med).
     */
    val costTier: Map<String, CostTier> = mapOf(
        "domainwarpfbm" to CostTier.Moderate,
        "curlnoisewash" to CostTier.Light,
        "hextruchetflow" to CostTier.Light,
        "fbmridgebands" to CostTier.Light,
        "cosineplasma" to CostTier.Heavy,
        "softmetaballs" to CostTier.Light,
        "polarwaveplasma" to CostTier.Light,
        "hexraytunnel" to CostTier.Light,
        "softsdforbs" to CostTier.Light,
        "spiralcorridor" to CostTier.Moderate,
        "polarstartessera" to CostTier.Light,
        "diamondpulselattice" to CostTier.Light,
        "circlepackripple" to CostTier.Light,
        "juliaambientwash" to CostTier.Heavy,
        "apollonianglow" to CostTier.Light,
        "softorbitdust" to CostTier.Light,
        "glowparticleswarm" to CostTier.Light,
        "ribbonaurorabands" to CostTier.Light,
        "softgodrays" to CostTier.Light,
        "nebuladustveil" to CostTier.Moderate,
        "cellularbloom" to CostTier.Light,
        "branchingveinwash" to CostTier.Light,
        "softvhswash" to CostTier.Moderate,
        "phosphortrail" to CostTier.Light,
        "causticlattice" to CostTier.Light,
        "waveinterferencepool" to CostTier.Light,
    )

    fun tierFor(stableIdOrSlug: String): CostTier {
        val slug = stableIdOrSlug.removePrefix("genart.")
        return costTier[slug] ?: CostTier.Moderate
    }

    fun recommendedCeiling(stableIdOrSlug: String): GenartQuality =
        when (tierFor(stableIdOrSlug)) {
            CostTier.Light -> GenartQuality.High
            CostTier.Moderate -> GenartQuality.Medium
            CostTier.Heavy -> GenartQuality.Low
        }

    fun recommendedCeiling(engine: GenartEngineId): GenartQuality {
        val slug = GenartRegistry.descriptorFor(engine).stableId.removePrefix("genart.")
        return recommendedCeiling(slug)
    }

    /**
     * Heuristic used by the TV perf harness when rewriting suggested tiers from a
     * fresh 1080p Medium bake. Prefer the hand-tuned [costTier] map for shipping.
     */
    fun classifyFromBakeMs(bakeMs1080Medium: Double): CostTier = when {
        bakeMs1080Medium.isNaN() -> CostTier.Moderate
        bakeMs1080Medium >= 80.0 -> CostTier.Heavy
        bakeMs1080Medium >= 15.0 -> CostTier.Moderate
        else -> CostTier.Light
    }
}
