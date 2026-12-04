package fr.geoking.arthur.genart.watchface

/**
 * Shared WFF user-style axes for all genart faces.
 *
 * Face AABs stay resource-only; these IDs / layout tokens drive the shared
 * [watchfaces/wff/watchface.template.xml] and per-face catalog defaults.
 * Each face exposes the same four settings with a small discrete option set.
 */
object WatchFaceCustomization {

    const val PALETTE_COUNT: Int = 3

    /** WFF [ListConfiguration] id — swaps baked genart + clock/hand colors. */
    const val CFG_PALETTE: String = "palette"

    /** WFF [ListConfiguration] id — digital time vertical placement. */
    const val CFG_TIME_POSITION: String = "timePosition"

    /** WFF [ListConfiguration] id — classic digital vs analog hands. */
    const val CFG_DISPLAY_STYLE: String = "displayStyle"

    /** WFF [ListConfiguration] id — digital type size / weight. */
    const val CFG_TYPE_SCALE: String = "typeScale"

    enum class TimePosition(val optionId: String, val timeTextY: Int) {
        Upper("0", 70),
        Center("1", 175),
        Lower("2", 290),
        ;

        companion object {
            fun fromOptionId(id: String): TimePosition =
                entries.firstOrNull { it.optionId == id } ?: Center
        }
    }

    enum class DisplayStyle(val optionId: String) {
        Classic("0"),
        Analog("1"),
        ;

        companion object {
            fun fromOptionId(id: String): DisplayStyle =
                entries.firstOrNull { it.optionId == id } ?: Classic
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

    fun interactiveWebp(paletteIndex: Int): String =
        "genart_interactive_$paletteIndex"

    fun ambientPng(paletteIndex: Int): String =
        "genart_ambient_$paletteIndex"

    fun thumbPng(paletteIndex: Int): String =
        "genart_thumb_$paletteIndex"
}
