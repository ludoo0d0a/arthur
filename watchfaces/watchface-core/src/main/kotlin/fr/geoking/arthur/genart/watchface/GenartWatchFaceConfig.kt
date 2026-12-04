package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * Per-face binding: which genart engine to render and how to animate it on Wear.
 */
data class GenartWatchFaceConfig(
    val engineId: GenartEngineId,
    /** Stable seed for palette / still variety. */
    val generation: Long = 1L,
    /**
     * Interactive redraw period in ms.
     * Default ~15 fps — smooth enough for ambient genart, kinder on battery than 60 fps.
     */
    val interactiveFramePeriodMs: Long = 66L,
    /** Max side length for the offscreen genart bake (battery). */
    val bakeSizePx: Int = 320,
)
