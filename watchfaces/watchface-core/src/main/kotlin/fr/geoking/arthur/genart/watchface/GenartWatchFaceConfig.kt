package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * Per-face binding for WFF baking / screenshots: which genart engine and seeds.
 *
 * Interactive motion on device is a pre-baked WebP ([WffBakeConfig]); these fields
 * configure the offline baker, not a live Canvas renderer.
 *
 * Customization: each face bakes [WatchFaceCustomization.PALETTE_COUNT] palette
 * variants from [paletteGenerations]. Optional [paletteEngineIds] lets a face use
 * a different engine per palette (e.g. Seasons: Spring / Autumn / Winter).
 * Defaults for the other WFF axes are shared option ids from
 * [WatchFaceCustomization].
 */
data class GenartWatchFaceConfig(
    val engineId: GenartEngineId,
    /**
     * At least [WatchFaceCustomization.PALETTE_COUNT] generation seeds; hand-authored faces may offer more.
     * Index 0 is the default / screenshot / preview palette.
     */
    val paletteGenerations: List<Long>,
    /**
     * When set, must have [WatchFaceCustomization.PALETTE_COUNT] engines —
     * one per palette index. When null, every palette uses [engineId].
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
        require(paletteGenerations.size >= WatchFaceCustomization.PALETTE_COUNT) {
            "paletteGenerations must have at least ${WatchFaceCustomization.PALETTE_COUNT} seeds, " +
                "got ${paletteGenerations.size}"
        }
        paletteEngineIds?.let { engines ->
            require(engines.size == paletteGenerations.size) {
                "paletteEngineIds must have exactly ${paletteGenerations.size} engines, " +
                    "got ${engines.size}"
            }
        }
    }

    /** Number of baked variants (5 on shared faces; hand-authored faces may offer more). */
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
            paletteGenerations = List(WatchFaceCustomization.PALETTE_COUNT) { gen },
            paletteEngineIds = null,
        )
    }

    /** Copy with a single active generation (for bakers that take one seed). */
    fun withGeneration(generation: Long): GenartWatchFaceConfig =
        copy(
            paletteGenerations = List(WatchFaceCustomization.PALETTE_COUNT) { generation },
            paletteEngineIds = paletteEngineIds?.take(WatchFaceCustomization.PALETTE_COUNT),
        )
}
