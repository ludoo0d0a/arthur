package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * Per-face binding for WFF baking / screenshots: which genart engine and seeds.
 *
 * Interactive motion on device is a pre-baked WebP ([WffBakeConfig]); these fields
 * configure the offline baker, not a live Canvas renderer.
 *
 * Customization: each face bakes palette variants from [paletteGenerations]
 * (typically [WatchFaceCustomization.PALETTE_COUNT]; Seasons uses 4).
 * Optional [paletteEngineIds] lets a face use a different engine per palette
 * (e.g. Seasons: Spring / Summer / Autumn / Winter).
 * Defaults for the other WFF axes are shared option ids from
 * [WatchFaceCustomization].
 */
data class GenartWatchFaceConfig(
    val engineId: GenartEngineId,
    /**
     * Generation seeds for baked palette variants (3–5 typical).
     * Index 0 is the default / screenshot / preview palette.
     */
    val paletteGenerations: List<Long>,
    /**
     * When set, must match [paletteGenerations] size — one engine per palette.
     * When null, every palette uses [engineId].
     */
    val paletteEngineIds: List<GenartEngineId>? = null,
    val defaultTimePosition: WatchFaceCustomization.TimePosition =
        WatchFaceCustomization.TimePosition.Center,
    val defaultDisplayStyle: WatchFaceCustomization.DisplayStyle =
        WatchFaceCustomization.DisplayStyle.Digital,
    val defaultTypeScale: WatchFaceCustomization.TypeScale =
        WatchFaceCustomization.TypeScale.Classic,
    /**
     * Legacy interactive period hint (ms). WFF playback uses [WffBakeConfig.FPS].
     */
    val interactiveFramePeriodMs: Long = 66L,
    /** Preferred still bake side for screenshots (WFF uses [WffBakeConfig.SIZE_PX]). */
    val bakeSizePx: Int = 320,
) {
    init {
        require(paletteGenerations.size >= 3) {
            "paletteGenerations must have at least 3 seeds, got ${paletteGenerations.size}"
        }
        paletteEngineIds?.let { engines ->
            require(engines.size == paletteGenerations.size) {
                "paletteEngineIds must have exactly ${paletteGenerations.size} engines, " +
                    "got ${engines.size}"
            }
        }
    }

    /** Number of baked variants (5 on shared faces; 4 on Seasons). */
    val paletteCount: Int get() = paletteGenerations.size

    /** Default / primary generation (palette index 0). */
    val generation: Long get() = paletteGenerations[0]

    fun generationAt(paletteIndex: Int): Long =
        paletteGenerations[paletteIndex.coerceIn(0, paletteGenerations.lastIndex)]

    fun engineIdAt(paletteIndex: Int): GenartEngineId {
        val engines = paletteEngineIds ?: return engineId
        return engines[paletteIndex.coerceIn(0, engines.lastIndex)]
    }

    /**
     * Config for baking a single palette index (correct engine + seed).
     * Used by WFF frame bake and screenshots that iterate palettes.
     */
    fun forPalette(paletteIndex: Int): GenartWatchFaceConfig {
        val gen = generationAt(paletteIndex)
        val engine = engineIdAt(paletteIndex)
        return copy(
            engineId = engine,
            paletteGenerations = List(paletteCount) { gen },
            paletteEngineIds = null,
        )
    }

    /** Copy with a single active generation (for bakers that take one seed). */
    fun withGeneration(generation: Long): GenartWatchFaceConfig =
        copy(
            paletteGenerations = List(paletteCount) { generation },
            paletteEngineIds = paletteEngineIds?.take(paletteCount),
        )
}
