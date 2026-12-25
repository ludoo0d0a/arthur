package fr.geoking.arthur.genart

/**
 * How an engine can ship on Wear OS **Watch Face Format** faces.
 *
 * WFF is declarative XML (`hasCode=false`) and cannot run custom AGSL /
 * `RuntimeShader` at runtime. Genart motion on the wrist is always a
 * **build-time bake** (still PNG and/or animated WebP via `PartAnimatedImage`).
 *
 * Live AGSL remains for phone / TV / Auto only.
 */
enum class WatchFaceCapability {
    /**
     * Bake an interactive still + ambient still only.
     * Motion is too subtle (or distracting) for a short WebP loop at wrist size.
     */
    StillOnly,

    /**
     * Still + short animated WebP (typically 8–12 frames, slow cycle).
     * Calm drift that reads without a long travel loop.
     */
    StillPlusLightAnimation,

    /**
     * Worth a longer WFF loop (product faces use [WffBakeConfig]-class budgets:
     * ~360 px, ~8 fps, multi-second travel). Short 8–12 frame samples still work
     * for catalog measurement.
     */
    FrameSequence,

    /**
     * Excluded from the Wear product line (strobes, busy sims, poor AOD, etc.).
     * Still bakers may exist for Auto/TV album art.
     */
    NotSuitable,
    ;

    /** Eligible for a sellable WFF face (any bake-usable capability). */
    val isWatchProductEligible: Boolean
        get() = this != NotSuitable

    /** Whether a short/long WebP sequence is the intended interactive art. */
    val bakesAnimationSequence: Boolean
        get() = this == StillPlusLightAnimation || this == FrameSequence

    val catalogLabel: String
        get() = when (this) {
            StillOnly -> "still only"
            StillPlusLightAnimation -> "still + light WFF animation"
            FrameSequence -> "frame sequence"
            NotSuitable -> "not suitable"
        }
}

/**
 * Shader-wave engines (#258–#283) and their Wear/WFF bake classification.
 *
 * Source of truth for catalog docs and [GenartRegistry] descriptors.
 */
object ShaderWaveWatchFaces {
    /** Stable slug (no `genart.` prefix) → capability. */
    val capabilities: Map<String, WatchFaceCapability> = mapOf(
        "domainwarpfbm" to WatchFaceCapability.StillPlusLightAnimation,
        "curlnoisewash" to WatchFaceCapability.StillPlusLightAnimation,
        "hextruchetflow" to WatchFaceCapability.StillPlusLightAnimation,
        "fbmridgebands" to WatchFaceCapability.StillPlusLightAnimation,
        "cosineplasma" to WatchFaceCapability.FrameSequence,
        "softmetaballs" to WatchFaceCapability.StillPlusLightAnimation,
        "polarwaveplasma" to WatchFaceCapability.StillPlusLightAnimation,
        "hexraytunnel" to WatchFaceCapability.FrameSequence,
        "softsdforbs" to WatchFaceCapability.StillPlusLightAnimation,
        "spiralcorridor" to WatchFaceCapability.FrameSequence,
        "polarstartessera" to WatchFaceCapability.StillPlusLightAnimation,
        "diamondpulselattice" to WatchFaceCapability.StillPlusLightAnimation,
        "circlepackripple" to WatchFaceCapability.StillPlusLightAnimation,
        "juliaambientwash" to WatchFaceCapability.StillOnly,
        "apollonianglow" to WatchFaceCapability.StillOnly,
        "softorbitdust" to WatchFaceCapability.StillPlusLightAnimation,
        "glowparticleswarm" to WatchFaceCapability.StillPlusLightAnimation,
        "ribbonaurorabands" to WatchFaceCapability.FrameSequence,
        "softgodrays" to WatchFaceCapability.StillPlusLightAnimation,
        "nebuladustveil" to WatchFaceCapability.StillPlusLightAnimation,
        "cellularbloom" to WatchFaceCapability.StillPlusLightAnimation,
        "branchingveinwash" to WatchFaceCapability.StillOnly,
        "softvhswash" to WatchFaceCapability.StillOnly,
        "phosphortrail" to WatchFaceCapability.StillPlusLightAnimation,
        "causticlattice" to WatchFaceCapability.StillPlusLightAnimation,
        "waveinterferencepool" to WatchFaceCapability.StillPlusLightAnimation,
    )

    val engineIds: List<GenartEngineId> = listOf(
        GenartEngineId.DomainWarpFbm,
        GenartEngineId.CurlNoiseWash,
        GenartEngineId.HexTruchetFlow,
        GenartEngineId.FbmRidgeBands,
        GenartEngineId.CosinePalettePlasma,
        GenartEngineId.SoftMetaballs,
        GenartEngineId.PolarWavePlasma,
        GenartEngineId.HexRayTunnel,
        GenartEngineId.SoftSdfOrbs,
        GenartEngineId.SpiralCorridor,
        GenartEngineId.PolarStarTessera,
        GenartEngineId.DiamondPulseLattice,
        GenartEngineId.CirclePackRipple,
        GenartEngineId.JuliaAmbientWash,
        GenartEngineId.ApollonianGlow,
        GenartEngineId.SoftOrbitDust,
        GenartEngineId.GlowParticleSwarm,
        GenartEngineId.RibbonAuroraBands,
        GenartEngineId.SoftGodRays,
        GenartEngineId.NebulaDustVeil,
        GenartEngineId.CellularBloom,
        GenartEngineId.BranchingVeinWash,
        GenartEngineId.SoftVhsWash,
        GenartEngineId.PhosphorTrail,
        GenartEngineId.CausticLattice,
        GenartEngineId.WaveInterferencePool,
    )

    fun capabilityFor(stableIdOrSlug: String): WatchFaceCapability? {
        val slug = stableIdOrSlug.removePrefix("genart.")
        return capabilities[slug]
    }

    fun counts(): Map<WatchFaceCapability, Int> =
        WatchFaceCapability.entries.associateWith { cap ->
            capabilities.values.count { it == cap }
        }
}
