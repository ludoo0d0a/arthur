package fr.geoking.arthur.genart

import androidx.compose.ui.graphics.Color

/**
 * Mood hint for still bakers / ambient paths.
 * - [AmbientDark]: night / Wear ambient — deep, low-luma stops
 * - [SoftBright]: lifted but calm (day TV, soft pastels)
 * - [Vivid]: saturated neon / punchy accents (still ambient-safe motion)
 * - [Multicolor]: rainbow / iridescent spans across the stops
 */
enum class PaletteMood {
    AmbientDark,
    SoftBright,
    Vivid,
    Multicolor,
}

/**
 * Named ARGB palettes shared by Compose engines and android.graphics still bakers.
 *
 * Includes dark/ambient presets (Wear night, Ambient mode) and brighter vivid /
 * multicolor presets so Control Plane / catalog / Ambient Rotation stay visually varied.
 * Motion stays ambient-safe (no strobes); color span may be rainbow/iridescent.
 *
 * Indices 0–11 are stable legacy themes. New presets are appended before [Micro]
 * (always last) so [microPaletteIndex] stays “last entry”.
 */
data class AnimationPalette(
    val name: String,
    val colors: List<Int>,
    val mood: PaletteMood = PaletteMood.SoftBright,
) {
    /** Cached Compose Color list to avoid repeated mapping in engines. */
    val colorsAsComposeColor: List<Color> by lazy { colors.map { Color(it) } }

    val primary: Int get() = colorAt(0)
    val secondary: Int get() = colorAt(1)
    val tertiary: Int get() = colorAt(2)
    val quaternary: Int get() = colorAt(3)
    val quinary: Int get() = colorAt(4)

    val isAmbientDark: Boolean get() = mood == PaletteMood.AmbientDark
    val isVividOrMulti: Boolean get() = mood == PaletteMood.Vivid || mood == PaletteMood.Multicolor

    fun colorAt(index: Int): Int {
        if (colors.isEmpty()) return 0
        val safeIndex = ((index % colors.size) + colors.size) % colors.size
        return colors[safeIndex]
    }
}

object AnimationPalettes {
    private val palettes = listOf(
        // —— Legacy indices 0–11 (keep order stable for watch-face generation pins) ——
        AnimationPalette(
            name = "Ocean",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFF0EA5E9.toInt(),
                0xFF38BDF8.toInt(),
                0xFF06B6D4.toInt(),
                0xFF14B8A6.toInt(),
                0xFF7DD3FC.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Deep Blue",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF1E3A8A.toInt(),
                0xFF2563EB.toInt(),
                0xFF3B82F6.toInt(),
                0xFF60A5FA.toInt(),
                0xFF93C5FD.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Ice",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFF0C4A6E.toInt(),
                0xFF0284C7.toInt(),
                0xFF38BDF8.toInt(),
                0xFFBAE6FD.toInt(),
                0xFFE0F2FE.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Teal Mist",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFF115E59.toInt(),
                0xFF0D9488.toInt(),
                0xFF2DD4BF.toInt(),
                0xFF99F6E4.toInt(),
                0xFFCCFBF1.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Amber Ember",
            mood = PaletteMood.Vivid,
            colors = listOf(
                0xFF9A3412.toInt(),
                0xFFEA580C.toInt(),
                0xFFF59E0B.toInt(),
                0xFFFBBF24.toInt(),
                0xFFFEF3C7.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Golden Dusk",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFFB45309.toInt(),
                0xFFD97706.toInt(),
                0xFFFBBF24.toInt(),
                0xFFFDE68A.toInt(),
                0xFFFFFBEB.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Copper Glow",
            mood = PaletteMood.Vivid,
            colors = listOf(
                0xFF7C2D12.toInt(),
                0xFFC2410C.toInt(),
                0xFFFB923C.toInt(),
                0xFFFDBA74.toInt(),
                0xFFFFEDD5.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Forest",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF166534.toInt(),
                0xFF16A34A.toInt(),
                0xFF22C55E.toInt(),
                0xFF86EFAC.toInt(),
                0xFFDCFCE7.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Indigo Night",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF312E81.toInt(),
                0xFF4338CA.toInt(),
                0xFF6366F1.toInt(),
                0xFFA5B4FC.toInt(),
                0xFFE0E7FF.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Soft Violet",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFF5B21B6.toInt(),
                0xFF7C3AED.toInt(),
                0xFFA78BFA.toInt(),
                0xFFC4B5FD.toInt(),
                0xFFEDE9FE.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Rose Dusk",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFF9F1239.toInt(),
                0xFFBE123C.toInt(),
                0xFFFB7185.toInt(),
                0xFFFDA4AF.toInt(),
                0xFFFFE4E6.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Slate",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF334155.toInt(),
                0xFF475569.toInt(),
                0xFF64748B.toInt(),
                0xFF94A3B8.toInt(),
                0xFFE2E8F0.toInt(),
            ),
        ),
        // —— Vivid / multicolor presets (appended; Micro stays last) ——
        AnimationPalette(
            name = "Neon Spectrum",
            mood = PaletteMood.Multicolor,
            colors = listOf(
                0xFFFF2D95.toInt(), // hot pink
                0xFFFF8A00.toInt(), // neon orange
                0xFFFFE566.toInt(), // electric yellow
                0xFF39FF14.toInt(), // neon green
                0xFF00F5FF.toInt(), // cyan
            ),
        ),
        AnimationPalette(
            name = "Rainbow Soft",
            mood = PaletteMood.Multicolor,
            colors = listOf(
                0xFFFF6B6B.toInt(),
                0xFFFFB347.toInt(),
                0xFFFFE66D.toInt(),
                0xFF4ECDC4.toInt(),
                0xFFA78BFA.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Iridescent",
            mood = PaletteMood.Multicolor,
            colors = listOf(
                0xFF67E8F9.toInt(),
                0xFFC4B5FD.toInt(),
                0xFFF9A8D4.toInt(),
                0xFF86EFAC.toInt(),
                0xFFFDE68A.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Pastel Bright",
            mood = PaletteMood.SoftBright,
            colors = listOf(
                0xFFFFB4D9.toInt(),
                0xFFFFD6A5.toInt(),
                0xFFFDFFB6.toInt(),
                0xFFCAFFBF.toInt(),
                0xFFA0C4FF.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Hot Magenta",
            mood = PaletteMood.Vivid,
            colors = listOf(
                0xFFDB2777.toInt(),
                0xFFEC4899.toInt(),
                0xFFF472B6.toInt(),
                0xFF22D3EE.toInt(),
                0xFFFBBF24.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Citrus Pop",
            mood = PaletteMood.Vivid,
            colors = listOf(
                0xFFEF4444.toInt(),
                0xFFF97316.toInt(),
                0xFFEAB308.toInt(),
                0xFF84CC16.toInt(),
                0xFF2DD4BF.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Aurora Neon",
            mood = PaletteMood.Multicolor,
            colors = listOf(
                0xFF22D3EE.toInt(),
                0xFF34D399.toInt(),
                0xFFA3E635.toInt(),
                0xFFE879F9.toInt(),
                0xFF60A5FA.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Candy",
            mood = PaletteMood.Vivid,
            colors = listOf(
                0xFFFF5DA2.toInt(),
                0xFFFF8FB1.toInt(),
                0xFFFFC2E0.toInt(),
                0xFF7DD3FC.toInt(),
                0xFFC4B5FD.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Prism",
            mood = PaletteMood.Multicolor,
            colors = listOf(
                0xFFFF0080.toInt(),
                0xFFFF8C00.toInt(),
                0xFFFFFF00.toInt(),
                0xFF00FF88.toInt(),
                0xFF00BFFF.toInt(),
            ),
        ),
        AnimationPalette(
            name = "Night Ambient",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF0F172A.toInt(),
                0xFF1E293B.toInt(),
                0xFF334155.toInt(),
                0xFF64748B.toInt(),
                0xFF94A3B8.toInt(),
            ),
        ),
        // Legacy Micro index kept last for callers that pin microPaletteIndex.
        AnimationPalette(
            name = "Micro",
            mood = PaletteMood.AmbientDark,
            colors = listOf(
                0xFF4C1D95.toInt(),
                0xFF6D28D9.toInt(),
                0xFF8B5CF6.toInt(),
                0xFFC4B5FD.toInt(),
                0xFFEDE9FE.toInt(),
            ),
        ),
    )

    val size: Int
        get() = palettes.size

    /** Index of the Micro palette (last in list). */
    val microPaletteIndex: Int
        get() = (palettes.size - 1).coerceAtLeast(0)

    /** All palette names in index order (for catalog / Control Plane docs). */
    fun names(): List<String> = palettes.map { it.name }

    fun all(): List<AnimationPalette> = palettes

    fun byName(name: String): AnimationPalette? =
        palettes.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun paletteFor(index: Int): AnimationPalette {
        if (palettes.isEmpty()) return AnimationPalette("Default", emptyList())
        val safeIndex = ((index % palettes.size) + palettes.size) % palettes.size
        return palettes[safeIndex]
    }

    fun fromGeneration(generation: Long): AnimationPalette =
        paletteFor(generation.toInt())

    /**
     * Catalog / gallery generation that cycles vivid & multicolor presets often,
     * while still landing on ambient-dark some of the time for variety.
     */
    fun catalogGenerationFor(engineNumber: Int, base: Long = 0L): Long {
        val punchy = palettes.mapIndexedNotNull { i, p ->
            if (p.isVividOrMulti) i else null
        }
        val softBright = palettes.mapIndexedNotNull { i, p ->
            if (p.mood == PaletteMood.SoftBright) i else null
        }
        val dark = palettes.mapIndexedNotNull { i, p ->
            if (p.isAmbientDark) i else null
        }
        // Spread vivid/multicolor across the gallery; keep a minority ambient-dark.
        // slot 0 → dark, slot 1/5/9 → soft-bright, else punchy (~66% vivid/multi).
        val slot = engineNumber.floorMod(12)
        val pool = when {
            slot == 0 && dark.isNotEmpty() -> dark
            slot % 4 == 1 && softBright.isNotEmpty() -> softBright
            else -> punchy.ifEmpty { softBright.ifEmpty { dark } }
        }
        if (pool.isEmpty()) return base
        val idx = pool[((engineNumber * 7) + base.toInt() * 3).floorMod(pool.size)]
        return idx.toLong()
    }

    private fun Int.floorMod(m: Int): Int {
        val r = this % m
        return if (r >= 0) r else r + m
    }
}
