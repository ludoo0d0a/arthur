package fr.geoking.arthur.genart.watchface

/**
 * Shared WFF user-style axes for all genart faces.
 *
 * Face AABs stay resource-only; these IDs / layout tokens drive the shared
 * [watchfaces/wff/watchface.template.xml] and per-face catalog defaults.
 *
 * Axes: genart palette · time position · time format · digital/analog · text size ·
 * clock color (theme ColorConfiguration) · clock font style · Flavors (presets).
 */
object WatchFaceCustomization {

    const val PALETTE_COUNT: Int = 5

    /** Suggested time-color swatches per face (ColorConfiguration options). */
    const val CLOCK_COLOR_COUNT: Int = 20

    /** WFF [ListConfiguration] id — swaps baked genart art (five options on shared faces). */
    const val CFG_PALETTE: String = "palette"

    /** WFF [ListConfiguration] id — digital time vertical placement. */
    const val CFG_TIME_POSITION: String = "timePosition"

    /** WFF [ListConfiguration] id — device-default, 12-hour, or 24-hour notation. */
    const val CFG_TIME_FORMAT: String = "timeFormat"

    /** WFF [ListConfiguration] id — digital (numeric) vs analog hands. */
    const val CFG_DISPLAY_STYLE: String = "displayStyle"

    /** WFF [ListConfiguration] id — digital text size. */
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

    /**
     * Build a ColorConfiguration swatch from the interactive clock color.
     * Ambient is a dimmer sibling so AOD stays readable; hands match interactive.
     */
    fun clockSwatch(label: String, interactive: String): ClockColorOption {
        val hex = normalizeClockHex(interactive)
        return ClockColorOption(
            label = label,
            interactive = hex,
            ambient = dimClockHex(hex),
            hand = hex,
        )
    }

    internal fun normalizeClockHex(color: String): String {
        val raw = color.trim().removePrefix("#").lowercase()
        val rgb = when (raw.length) {
            6 -> raw
            8 -> raw.substring(2)
            else -> error("clock color must be #RRGGBB / #AARRGGBB, got $color")
        }
        return "#ff$rgb"
    }

    /** Dim [interactive] for ambient while keeping hue; clamp so it stays visible. */
    internal fun dimClockHex(interactive: String): String {
        val rgb = normalizeClockHex(interactive).removePrefix("#").substring(2)
        val r = rgb.substring(0, 2).toInt(16) / 255f
        val g = rgb.substring(2, 4).toInt(16) / 255f
        val b = rgb.substring(4, 6).toInt(16) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        val d = max - min
        val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
        val h = when {
            d == 0f -> 0f
            max == r -> 60f * (((g - b) / d) % 6f)
            max == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val dimL = (l * 0.82f).coerceIn(0.55f, 0.88f)
        return hslToHex(h, s, dimL)
    }

    private fun hslToHex(h: Float, s: Float, l: Float): String {
        val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (rp, gp, bp) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun ch(v: Float) = ((v + m) * 255f).toInt().coerceIn(0, 255)
        return "#ff%02x%02x%02x".format(ch(rp), ch(gp), ch(bp))
    }


    enum class TimePosition(val optionId: String, val timeTextY: Int) {
        Upper("0", 55),
        Center("1", 175),
        Lower("2", 275),
        Top("3", 35),
        Bottom("4", 295),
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
     * Five distinct bundled OFL families. WFF cannot load a TTF at runtime, so
     * `watchfaces/scripts/bitmap_fonts.py` bakes each family into BitmapFont glyphs.
     * [TypeScale] still sets the rendered size.
     */
    enum class ClockFont(
        val optionId: String,
        /** `<BitmapFont name="bf_<slug>">` in WFF. */
        val bitmapSlug: String,
    ) {
        Inter("0", "inter"),
        SpaceGrotesk("1", "space"),
        PlayfairDisplay("2", "playfair"),
        JetBrainsMono("3", "jetbrains"),
        BebasNeue("4", "bebas"),
        ;

        companion object {
            fun fromOptionId(id: String): ClockFont =
                entries.firstOrNull { it.optionId == id } ?: Inter
        }
    }

    fun interactiveWebp(paletteIndex: Int): String =
        "genart_interactive_$paletteIndex"

    fun ambientPng(paletteIndex: Int): String =
        "genart_ambient_$paletteIndex"

    fun thumbPng(paletteIndex: Int): String =
        "genart_thumb_$paletteIndex"
}
