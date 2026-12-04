package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * Per-face binding for WFF baking / screenshots: which genart engine and seeds.
 *
 * Interactive motion on device is a pre-baked WebP ([WffBakeConfig]); these fields
 * configure the offline baker, not a live Canvas renderer.
 *
 * Customization: each face bakes [WatchFaceCustomization.PALETTE_COUNT] palette
 * variants from [paletteGenerations]. Defaults for the other three WFF axes are
 * shared option ids from [WatchFaceCustomization].
 */
data class GenartWatchFaceConfig(
    val engineId: GenartEngineId,
    /**
     * Exactly [WatchFaceCustomization.PALETTE_COUNT] generation seeds.
     * Index 0 is the default / screenshot / preview palette.
     */
    val paletteGenerations: List<Long>,
    val defaultTimePosition: WatchFaceCustomization.TimePosition =
        WatchFaceCustomization.TimePosition.Center,
    val defaultDisplayStyle: WatchFaceCustomization.DisplayStyle =
        WatchFaceCustomization.DisplayStyle.Classic,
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
        require(paletteGenerations.size == WatchFaceCustomization.PALETTE_COUNT) {
            "paletteGenerations must have exactly ${WatchFaceCustomization.PALETTE_COUNT} seeds, " +
                "got ${paletteGenerations.size}"
        }
    }

    /** Default / primary generation (palette index 0). */
    val generation: Long get() = paletteGenerations[0]

    fun generationAt(paletteIndex: Int): Long =
        paletteGenerations[paletteIndex.coerceIn(0, paletteGenerations.lastIndex)]

    /** Copy with a single active generation (for bakers that take one seed). */
    fun withGeneration(generation: Long): GenartWatchFaceConfig =
        copy(paletteGenerations = listOf(generation, generation, generation))
}
