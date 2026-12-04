package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId

/**
 * All shippable faces: drives screenshots and WFF asset baking (`bakeWffAssets`).
 * When adding `watchfaces/face-<slug>`, append an entry here (engine + 3 palette seeds).
 */
object WatchFaceScreenshotCatalog {

    data class Entry(
        val slug: String,
        val config: GenartWatchFaceConfig,
        /** Editor labels for the three palette options (must match face strings). */
        val paletteLabels: List<String>,
    ) {
        init {
            require(paletteLabels.size == WatchFaceCustomization.PALETTE_COUNT) {
                "paletteLabels must have ${WatchFaceCustomization.PALETTE_COUNT} entries"
            }
        }
    }

    val entries: List<Entry> = listOf(
        Entry(
            slug = "aurora",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Aurora,
                // Ocean, Ice, Teal Mist
                paletteGenerations = listOf(13L, 2L, 3L),
            ),
            paletteLabels = listOf("Ocean", "Ice", "Teal Mist"),
        ),
        Entry(
            slug = "nebula",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Nebula,
                // Indigo Night, Soft Violet, Deep Blue
                paletteGenerations = listOf(8L, 9L, 1L),
            ),
            paletteLabels = listOf("Indigo Night", "Soft Violet", "Deep Blue"),
        ),
        Entry(
            slug = "fireflies",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Fireflies,
                // Amber Ember, Golden Dusk, Copper Glow
                paletteGenerations = listOf(4L, 5L, 6L),
            ),
            paletteLabels = listOf("Amber Ember", "Golden Dusk", "Copper Glow"),
        ),
        Entry(
            slug = "silk",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SilkFolds,
                // Soft Violet, Rose Dusk, Slate
                paletteGenerations = listOf(9L, 10L, 11L),
            ),
            paletteLabels = listOf("Soft Violet", "Rose Dusk", "Slate"),
        ),
    )
}
