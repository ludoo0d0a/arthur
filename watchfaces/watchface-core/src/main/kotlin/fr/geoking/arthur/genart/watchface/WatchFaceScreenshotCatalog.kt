package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId
import fr.geoking.arthur.genart.watchface.WatchFaceCustomization.ClockColorOption

/**
 * All shippable faces: drives screenshots and WFF asset baking (`bakeWffAssets`).
 * When adding `watchfaces/face-<slug>`, append an entry here (engine + five or more palette seeds
 * + theme-tied clock color suggestions).
 */
object WatchFaceScreenshotCatalog {

    data class Entry(
        val slug: String,
        val config: GenartWatchFaceConfig,
        /** Editor labels for each selectable background palette (must match face strings). */
        val paletteLabels: List<String>,
        /**
         * Theme-related time color swatches ([WatchFaceCustomization.CLOCK_COLOR_COUNT]).
         * Option 0 is the default companion selection.
         */
        val clockColors: List<ClockColorOption>,
    ) {
        init {
            require(paletteLabels.size == config.paletteCount) {
                "paletteLabels must have ${config.paletteCount} entries"
            }
            require(clockColors.size == WatchFaceCustomization.CLOCK_COLOR_COUNT) {
                "clockColors must have ${WatchFaceCustomization.CLOCK_COLOR_COUNT} entries"
            }
        }
    }

    private fun softWhite() = ClockColorOption("Soft White", "#ffffffff", "#ffcccccc", "#ffffffff")

    val entries: List<Entry> = listOf(
        Entry(
            slug = "aurora",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Aurora,
                paletteGenerations = listOf(13L, 2L, 3L, 5L, 8L),
            ),
            paletteLabels = listOf("Ocean", "Ice", "Teal Mist", "Aurora Glow", "Deep Sea"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Ice", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Ocean", "#ff67e8f9", "#ff22d3ee", "#ff67e8f9"),
                ClockColorOption("Teal Mist", "#ffa5f3fc", "#ff67e8f9", "#ffa5f3fc"),
                ClockColorOption("Soft Gold", "#fffde68a", "#fffbbf24", "#fffde68a"),
            ),
        ),
        // Hand-authored WFF (see face-futurist/.hand-authored): the palette engines are its
        // selectable backgrounds; its UI colors/palettes live in its own watchface.xml.
        Entry(
            slug = "futurist",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.LitLattice,
                // Sci-fi backgrounds offered as the "Background" option.
                paletteEngineIds = listOf(
                    GenartEngineId.LitLattice,
                    GenartEngineId.VortexGlow,
                    GenartEngineId.PlasmaNova,
                    GenartEngineId.EnergyTendrils,
                    GenartEngineId.Superdrive,
                    GenartEngineId.IonTrail,
                ),
                paletteGenerations = listOf(13L, 2L, 3L, 4L, 5L, 6L),
            ),
            paletteLabels = listOf(
                "Lit Lattice", "Vortex Glow", "Plasma Nova",
                "Energy Tendrils", "Superdrive", "Ion Trail",
            ),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Ice", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Ocean", "#ff67e8f9", "#ff22d3ee", "#ff67e8f9"),
                ClockColorOption("Teal Mist", "#ffa5f3fc", "#ff67e8f9", "#ffa5f3fc"),
                ClockColorOption("Soft Gold", "#fffde68a", "#fffbbf24", "#fffde68a"),
            ),
        ),
        Entry(
            slug = "nebula",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Nebula,
                paletteGenerations = listOf(8L, 9L, 1L, 4L, 6L),
            ),
            paletteLabels = listOf("Indigo Night", "Soft Violet", "Deep Blue", "Cosmic Dust", "Blue Haze"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Indigo", "#ffc7d2fe", "#ffa5b4fc", "#ffc7d2fe"),
                ClockColorOption("Violet", "#ffe9d5ff", "#ffd8b4fe", "#ffe9d5ff"),
                ClockColorOption("Deep Blue", "#ff93c5fd", "#ff60a5fa", "#ff93c5fd"),
                ClockColorOption("Soft Pink", "#fffbcfe8", "#fff9a8d4", "#fffbcfe8"),
            ),
        ),
        Entry(
            slug = "fireflies",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Fireflies,
                paletteGenerations = listOf(4L, 5L, 6L, 7L, 8L),
            ),
            paletteLabels = listOf("Amber Ember", "Golden Dusk", "Copper Glow", "Solar Flare", "Candlelight"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Amber", "#fffde68a", "#fffbbf24", "#fffde68a"),
                ClockColorOption("Golden", "#fffef3c7", "#fffcd34d", "#fffef3c7"),
                ClockColorOption("Copper", "#fffed7aa", "#fffdba74", "#fffed7aa"),
                ClockColorOption("Warm Ember", "#fffecaca", "#fff87171", "#fffecaca"),
            ),
        ),
        Entry(
            slug = "silk",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SilkFolds,
                paletteGenerations = listOf(9L, 10L, 11L, 12L, 13L),
            ),
            paletteLabels = listOf("Soft Violet", "Rose Dusk", "Slate", "Midnight Silk", "Champagne"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Violet", "#ffede9fe", "#ffc4b5fd", "#ffede9fe"),
                ClockColorOption("Rose", "#ffffe4e6", "#fffda4af", "#ffffe4e6"),
                ClockColorOption("Slate", "#ffe2e8f0", "#ff94a3b8", "#ffe2e8f0"),
                ClockColorOption("Champagne", "#fffef3c7", "#fffde68a", "#fffef3c7"),
            ),
        ),
        Entry(
            slug = "seasons",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SeasonSpringWash,
                paletteEngineIds = listOf(
                    GenartEngineId.SeasonSpringWash,
                    GenartEngineId.SeasonAutumnWash,
                    GenartEngineId.SeasonWinterWash,
                    GenartEngineId.SeasonSpringWash,
                    GenartEngineId.SeasonAutumnWash,
                ),
                paletteGenerations = listOf(7L, 12L, 3L, 8L, 13L),
            ),
            paletteLabels = listOf("Spring", "Autumn", "Winter", "Summer", "Frost"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Spring", "#ffdcfce7", "#ff86efac", "#ffdcfce7"),
                ClockColorOption("Autumn", "#fffed7aa", "#fffdba74", "#fffed7aa"),
                ClockColorOption("Winter", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Leaf Gold", "#fffef08a", "#fffde047", "#fffef08a"),
            ),
        ),
    )
}
