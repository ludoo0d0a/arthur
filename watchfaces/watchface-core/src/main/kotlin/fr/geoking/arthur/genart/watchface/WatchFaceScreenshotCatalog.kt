package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId
import fr.geoking.arthur.genart.watchface.WatchFaceCustomization.ClockColorOption
import fr.geoking.arthur.genart.watchface.WatchFaceCustomization.clockSwatch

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
         * Option 0 is the default companion selection. IDs 0–4 keep the original
         * five suggestions so saved customizations and Seasons flavors stay valid.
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
            require(clockColors.map { it.interactive.lowercase() }.toSet().size == clockColors.size) {
                "clockColors interactive values must be unique"
            }
            require(clockColors.map { it.label }.toSet().size == clockColors.size) {
                "clockColors labels must be unique"
            }
        }
    }

    private fun softWhite() = ClockColorOption("Soft White", "#ffffffff", "#ffcccccc", "#ffffffff")
    private fun swatch(label: String, hex: String) = clockSwatch(label, hex)

    val entries: List<Entry> = listOf(
        Entry(
            slug = "aurora",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.Aurora,
                // Indices must match AnimationPalettes (0 Ocean, 2 Ice, 3 Teal Mist, …).
                paletteGenerations = listOf(0L, 2L, 3L, 18L, 1L),
            ),
            // Face-facing names (plain wording); index 18/1 map to AnimationPalettes Aurora Neon / Deep Blue.
            paletteLabels = listOf("Ocean", "Ice", "Teal Mist", "Aurora Glow", "Deep Sea"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Ice", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Ocean", "#ff67e8f9", "#ff22d3ee", "#ff67e8f9"),
                ClockColorOption("Teal Mist", "#ffa5f3fc", "#ff67e8f9", "#ffa5f3fc"),
                ClockColorOption("Soft Gold", "#fffde68a", "#fffbbf24", "#fffde68a"),
                swatch("Pearl", "#fff8fafc"),
                swatch("Silver", "#ffe2e8f0"),
                swatch("Slate", "#ffcbd5e1"),
                swatch("Ice Bright", "#ff7dd3fc"),
                swatch("Cyan Deep", "#ff22d3ee"),
                swatch("Pale Teal", "#ffccfbf1"),
                swatch("Teal", "#ff5eead4"),
                swatch("Teal Deep", "#ff2dd4bf"),
                swatch("Mint", "#ffd1fae5"),
                swatch("Aurora", "#ff6ee7b7"),
                swatch("Pale Blue", "#ffdbeafe"),
                swatch("Sky", "#ff93c5fd"),
                swatch("Blue", "#ff60a5fa"),
                swatch("Cream", "#fffef3c7"),
                swatch("Amber", "#fffbbf24")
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
                    GenartEngineId.PlasmaNova,
                    GenartEngineId.Superdrive,
                ),
                paletteGenerations = listOf(0L, 3L, 12L),
            ),
            paletteLabels = listOf(
                "Lit Lattice", "Plasma Nova", "Superdrive",
            ),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Ice", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Ocean", "#ff67e8f9", "#ff22d3ee", "#ff67e8f9"),
                ClockColorOption("Teal Mist", "#ffa5f3fc", "#ff67e8f9", "#ffa5f3fc"),
                ClockColorOption("Soft Gold", "#fffde68a", "#fffbbf24", "#fffde68a"),
                swatch("Pearl", "#fff8fafc"),
                swatch("Silver", "#ffe2e8f0"),
                swatch("Sky", "#ff7dd3fc"),
                swatch("Cyan", "#ff22d3ee"),
                swatch("Pale Teal", "#ffccfbf1"),
                swatch("Teal", "#ff2dd4bf"),
                swatch("Mint", "#ffd1fae5"),
                swatch("Aurora", "#ff6ee7b7"),
                swatch("Pale Blue", "#ffdbeafe"),
                swatch("Blue", "#ff93c5fd"),
                swatch("Bright Blue", "#ff60a5fa"),
                swatch("Indigo", "#ffa5b4fc"),
                swatch("Cream", "#fffef3c7"),
                swatch("Amber", "#fffbbf24"),
                swatch("Slate", "#ffcbd5e1")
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
                swatch("Pearl", "#fff8fafc"),
                swatch("Silver", "#ffe2e8f0"),
                swatch("Lavender", "#ffe0e7ff"),
                swatch("Indigo Bright", "#ffa5b4fc"),
                swatch("Indigo Deep", "#ff818cf8"),
                swatch("Pale Violet", "#fff3e8ff"),
                swatch("Violet Bright", "#ffd8b4fe"),
                swatch("Violet Deep", "#ffc084fc"),
                swatch("Pale Blue", "#ffdbeafe"),
                swatch("Blue", "#ff60a5fa"),
                swatch("Pale Pink", "#fffce7f3"),
                swatch("Pink", "#fff9a8d4"),
                swatch("Rose", "#fffb7185"),
                swatch("Champagne", "#fffef3c7"),
                swatch("Soft Gold", "#fffde68a")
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
                swatch("Pearl", "#fff8fafc"),
                swatch("Cream", "#fffffbeb"),
                swatch("Pale Gold", "#fffef9c3"),
                swatch("Gold", "#fffcd34d"),
                swatch("Amber Deep", "#fffbbf24"),
                swatch("Honey", "#fff59e0b"),
                swatch("Pale Copper", "#ffffedd5"),
                swatch("Copper Bright", "#fffdba74"),
                swatch("Copper Deep", "#fffb923c"),
                swatch("Pale Ember", "#ffffe4e6"),
                swatch("Ember", "#fffda4af"),
                swatch("Ember Deep", "#fffb7185"),
                swatch("Sand", "#fff5f5f4"),
                swatch("Warm Gray", "#ffe7e5e4"),
                swatch("Glow", "#fff97316")
            ),
        ),
        Entry(
            slug = "silk",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SilkFolds,
                paletteGenerations = listOf(9L, 10L, 11L, 21L, 15L),
            ),
            // Index 21/15 = AnimationPalettes Night Ambient / Pastel Bright — show plain face names.
            paletteLabels = listOf("Soft Violet", "Rose Dusk", "Slate", "Midnight Silk", "Champagne"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Violet", "#ffede9fe", "#ffc4b5fd", "#ffede9fe"),
                ClockColorOption("Rose", "#ffffe4e6", "#fffda4af", "#ffffe4e6"),
                ClockColorOption("Slate", "#ffe2e8f0", "#ff94a3b8", "#ffe2e8f0"),
                ClockColorOption("Champagne", "#fffef3c7", "#fffde68a", "#fffef3c7"),
                swatch("Pearl", "#fff8fafc"),
                swatch("Lavender", "#fff5f3ff"),
                swatch("Violet Bright", "#ffc4b5fd"),
                swatch("Violet Deep", "#ffa78bfa"),
                swatch("Pale Rose", "#fffff1f2"),
                swatch("Rose Bright", "#fffda4af"),
                swatch("Rose Deep", "#fffb7185"),
                swatch("Silver", "#fff1f5f9"),
                swatch("Slate Mid", "#ff94a3b8"),
                swatch("Pale Gold", "#fffffbeb"),
                swatch("Champagne Mid", "#fffde68a"),
                swatch("Mauve", "#fff5d0fe"),
                swatch("Fuchsia", "#ffe879f9"),
                swatch("Blush", "#fffbcfe8"),
                swatch("Warm Gray", "#ffe7e5e4")
            ),
        ),
        // Demo face for shader-wave Wear/WFF bake (CosinePalettePlasma, FrameSequence).
        Entry(
            slug = "plasma",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.CosinePalettePlasma,
                // Vivid interactive palettes + Soft Night (AnimationPalettes Night Ambient) for AOD.
                paletteGenerations = listOf(12L, 0L, 18L, 20L, 21L),
            ),
            paletteLabels = listOf(
                "Neon Spectrum", "Ocean", "Aurora Neon", "Prism", "Soft Night",
            ),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Ice", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                ClockColorOption("Ocean", "#ff67e8f9", "#ff22d3ee", "#ff67e8f9"),
                ClockColorOption("Neon Pink", "#fff472b6", "#ffec4899", "#fff472b6"),
                ClockColorOption("Soft Gold", "#fffde68a", "#fffbbf24", "#fffde68a"),
                swatch("Pearl", "#fff8fafc"),
                swatch("Silver", "#ffe2e8f0"),
                swatch("Slate", "#ffcbd5e1"),
                swatch("Cyan", "#ff22d3ee"),
                swatch("Magenta", "#ffe879f9"),
                swatch("Violet", "#ffc4b5fd"),
                swatch("Lime", "#ffbef264"),
                swatch("Orange", "#fffdba74"),
                swatch("Rose", "#fffda4af"),
                swatch("Sky", "#ff93c5fd"),
                swatch("Teal", "#ff5eead4"),
                swatch("Cream", "#fffef3c7"),
                swatch("Amber", "#fffbbf24"),
                swatch("Indigo", "#ffa5b4fc"),
                swatch("Mint", "#ffd1fae5")
            ),
        ),
        Entry(
            slug = "seasons",
            config = GenartWatchFaceConfig(
                engineId = GenartEngineId.SeasonSpringWash,
                paletteEngineIds = listOf(
                    GenartEngineId.SeasonSpringWash,
                    GenartEngineId.SeasonSummerWash,
                    GenartEngineId.SeasonAutumnWash,
                    GenartEngineId.SeasonWinterWash,
                ),
                paletteGenerations = listOf(7L, 5L, 4L, 3L),
            ),
            paletteLabels = listOf("Spring", "Summer", "Autumn", "Winter"),
            clockColors = listOf(
                softWhite(),
                ClockColorOption("Spring", "#ffdcfce7", "#ff86efac", "#ffdcfce7"),
                ClockColorOption("Summer", "#fffef9c3", "#fffde047", "#fffef9c3"),
                ClockColorOption("Autumn", "#fffed7aa", "#fffdba74", "#fffed7aa"),
                ClockColorOption("Winter", "#ffe0f2fe", "#ffbae6fd", "#ffe0f2fe"),
                swatch("Pearl", "#fff8fafc"),
                swatch("Spring Bright", "#ffbbf7d0"),
                swatch("Spring Deep", "#ff86efac"),
                swatch("Summer Bright", "#fffde047"),
                swatch("Summer Deep", "#fffacc15"),
                swatch("Autumn Bright", "#fffdba74"),
                swatch("Autumn Deep", "#fffb923c"),
                swatch("Winter Bright", "#ffbae6fd"),
                swatch("Winter Deep", "#ff7dd3fc"),
                swatch("Leaf", "#ffd1fae5"),
                swatch("Forest", "#ff4ade80"),
                swatch("Harvest", "#ffffedd5"),
                swatch("Berry", "#fffecdd3"),
                swatch("Sky", "#ffdbeafe"),
                swatch("Sand", "#fff5f5f4")
            ),
        ),
    )
}
