package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * All shippable faces: drives screenshots and WFF asset baking (`bakeWffAssets`).
 * When adding `watchfaces/face-<slug>`, append an entry here (engine + generation seed).
 */
object WatchFaceScreenshotCatalog {

    data class Entry(
        val slug: String,
        val config: GenartWatchFaceConfig,
    )

    val entries: List<Entry> = listOf(
        Entry(
            slug = "aurora",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Aurora,
                generation = 13L, // Ocean
                interactiveFramePeriodMs = 66L,
                bakeSizePx = 320,
            ),
        ),
        Entry(
            slug = "nebula",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Nebula,
                generation = 8L, // Indigo Night
                interactiveFramePeriodMs = 66L,
                bakeSizePx = 320,
            ),
        ),
        Entry(
            slug = "fireflies",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Fireflies,
                generation = 4L, // Amber Ember
                interactiveFramePeriodMs = 66L,
                bakeSizePx = 320,
            ),
        ),
        Entry(
            slug = "silk",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SilkFolds,
                generation = 9L, // Soft Violet
                interactiveFramePeriodMs = 66L,
                bakeSizePx = 320,
            ),
        ),
    )
}
