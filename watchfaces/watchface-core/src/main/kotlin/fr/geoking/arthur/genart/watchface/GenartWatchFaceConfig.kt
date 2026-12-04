package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * Per-face binding for WFF baking / screenshots: which genart engine and seed.
 *
 * Interactive motion on device is a pre-baked WebP ([WffBakeConfig]); these fields
 * configure the offline baker, not a live Canvas renderer.
 */
data class GenartWatchFaceConfig(
    val engineId: GenartEngineId,
    /** Stable seed for palette / still variety. */
    val generation: Long = 1L,
    /**
     * Legacy interactive period hint (ms). WFF playback uses [WffBakeConfig.FPS].
     */
    val interactiveFramePeriodMs: Long = 66L,
    /** Preferred still bake side for screenshots (WFF uses [WffBakeConfig.SIZE_PX]). */
    val bakeSizePx: Int = 320,
)
