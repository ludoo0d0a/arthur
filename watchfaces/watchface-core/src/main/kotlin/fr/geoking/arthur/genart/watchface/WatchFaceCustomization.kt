package fr.geoking.arthur.genart.watchface

/**
 * Shared WFF user-style axes for all genart faces.
 *
 * Face AABs stay resource-only; these IDs / layout tokens drive the shared
 * [watchfaces/wff/watchface.template.xml] and per-face catalog defaults.
 *
 * Axes: genart palette · time position · time format · digital/analog · type size ·
 * clock color (theme ColorConfiguration) · clock font style · Flavors.
 */
object WatchFaceCustomization {

    const val PALETTE_COUNT: Int = 5

    /** Suggested time-color swatches per face (ColorConfiguration options). */
    const val CLOCK_COLOR_COUNT: Int = 5

    /** WFF [ListConfiguration] id — swaps baked genart art (five options on shared faces). */
    const val CFG_PALETTE: String = "palette"

    /** WFF [ListConfiguration] id — digital time vertical placement. */
    const val CFG_TIME_POSITION: String = "timePosition"

    /** WFF [ListConfiguration] id — device-default, 12-hour, or 24-hour notation. */
    const val CFG_TIME_FORMAT: String = "timeFormat"

    /** WFF [ListConfiguration] id — digital (numeric) vs analog hands. */
    const val CFG_DISPLAY_STYLE: String = "displayStyle"

    /** WFF [ListConfiguration] id — digital type size. */
    const val CFG_TYPE_SCALE: String = "typeScale"

    /** WFF [ColorConfiguration] id — time / hand colors (theme suggestions). */
    const val CFG_CLOCK_COLOR: String = "clockColor"

    /** WFF [ListConfiguration] id — digital font style. */
    const val CFG_CLOCK_FONT: String = "clockFont"

    /** Default companion Flavor (Digital classic). */
    const val FLAVOR_DIGITAL: String = "flavor_digital"

    const val FLAVOR_DIGITAL_BOLD: String = "flavor_digital_bold"

    const val FLAVOR_ANALOG: String = "flavor_analog"

    /** Seasons-only Flavors (see watchface.seasons.template.xml). */
    const val FLAVOR_SPRING_DIGITAL: String = "flavor_spring_digital"

    const val FLAVOR_AUTUMN_DIGITAL: String = "flavor_autumn_digital"

    const val FLAVOR_WINTER_ANALOG: String = "flavor_winter_analog"

    val SHARED_FLAVOR_IDS: List<String> = listOf(
        FLAVOR_DIGITAL,
        FLAVOR_DIGITAL_BOLD,
        FLAVOR_ANALOG,
    )

    val SEASONS_FLAVOR_IDS: List<String> = listOf(
        FLAVOR_SPRING_DIGITAL,
        FLAVOR_AUTUMN_DIGITAL,
        FLAVOR_WINTER_ANALOG,
    )

    /**
     * One ColorConfiguration option: interactive text, ambient text, hand tint.
     * Serialized into WFF as `colors="#ii #aa #hh"`.
     */
    data class ClockColorOption(
        val label: String,
        val interactive: String,
        val ambient: String,
        val hand: String,
    ) {
        init {
            require(interactive.startsWith("#") && ambient.startsWith("#") && hand.startsWith("#")) {
                "clock colors must be #RRGGBB / #AARRGGBB"
            }
        }

        /** WFF ColorOption `colors` attribute (space-separated). */
        fun colorsAttribute(): String = "$interactive $ambient $hand"
    }

    enum class TimePosition(val optionId: String, val timeTextY: Int) {
        Upper("0", 70),
        Center("1", 175),
        Lower("2", 290),
        Top("3", 45),
        Bottom("4", 305),
        ;

        companion object {
            fun fromOptionId(id: String): TimePosition =
                entries.firstOrNull { it.optionId == id } ?: Center
        }
    }

    enum class TimeFormat(val optionId: String, val hourFormat: String) {
        Device("0", "SYNC_TO_DEVICE"),
        Hour12("1", "12"),
        Hour24("2", "24"),
        ;

        companion object {
            fun fromOptionId(id: String): TimeFormat =
                entries.firstOrNull { it.optionId == id } ?: Device
        }
    }

    enum class DisplayStyle(val optionId: String) {
        /** Numeric digital clock (hh:mm). */
        Digital("0"),
        Analog("1"),
        ;

        companion object {
            fun fromOptionId(id: String): DisplayStyle =
                entries.firstOrNull { it.optionId == id } ?: Digital
        }
    }

    enum class TypeScale(
        val optionId: String,
        val fontSize: Int,
        val weightInteractive: String,
        val weightAmbient: String,
    ) {
        Compact("0", 72, "NORMAL", "THIN"),
        Classic("1", 96, "BOLD", "THIN"),
        Bold("2", 112, "BOLD", "NORMAL"),
        ;

        companion object {
            fun fromOptionId(id: String): TypeScale =
                entries.firstOrNull { it.optionId == id } ?: Classic
        }
    }

    /**
     * Digital font style presets. Device options use WFF Font weight / width / slant
     * on SYNC_TO_DEVICE. Bundled OFL fonts ([bitmapSlug] set) are baked into WFF
     * BitmapFont glyphs by `watchfaces/scripts/bitmap_fonts.py`; their
     * weight/width fields are nominal only. Size still comes from [TypeScale] for
     * device fonts; bitmap fonts render at the classic size.
     */
    enum class ClockFont(
        val optionId: String,
        val weightInteractive: String,
        val weightAmbient: String,
        val width: String,
        val slant: String,
        /** `<BitmapFont name="bf_<slug>">` in WFF; null for device fonts. */
        val bitmapSlug: String? = null,
    ) {
        Device("0", "NORMAL", "THIN", "NORMAL", "NORMAL"),
        Light("1", "LIGHT", "THIN", "NORMAL", "NORMAL"),
        Medium("2", "MEDIUM", "LIGHT", "NORMAL", "NORMAL"),
        Bold("3", "BOLD", "NORMAL", "NORMAL", "NORMAL"),
        Condensed("4", "SEMI_BOLD", "NORMAL", "CONDENSED", "NORMAL"),
        Inter("5", "SEMI_BOLD", "NORMAL", "NORMAL", "NORMAL", bitmapSlug = "inter"),
        SpaceGrotesk("6", "MEDIUM", "NORMAL", "NORMAL", "NORMAL", bitmapSlug = "space"),
        PlayfairDisplay("7", "SEMI_BOLD", "NORMAL", "NORMAL", "NORMAL", bitmapSlug = "playfair"),
        JetBrainsMono("8", "MEDIUM", "NORMAL", "NORMAL", "NORMAL", bitmapSlug = "jetbrains"),
        ;

        companion object {
            fun fromOptionId(id: String): ClockFont =
                entries.firstOrNull { it.optionId == id } ?: Device
        }
    }

    fun interactiveWebp(paletteIndex: Int): String =
        "genart_interactive_$paletteIndex"

    fun ambientPng(paletteIndex: Int): String =
        "genart_ambient_$paletteIndex"

    fun thumbPng(paletteIndex: Int): String =
        "genart_thumb_$paletteIndex"
}
