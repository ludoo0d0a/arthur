package fr.geoking.arthur.genart.watchface

import fr.geoking.arthur.genart.GenartEngineId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchFaceCustomizationTest {

    @Test
    fun catalogExposesPalettesPerFace() {
        assertTrue(WatchFaceScreenshotCatalog.entries.isNotEmpty())
        for (entry in WatchFaceScreenshotCatalog.entries) {
            val expected = when (entry.slug) {
                "seasons" -> 4
                "futurist" -> 3
                else -> WatchFaceCustomization.PALETTE_COUNT
            }
            assertEquals(expected, entry.config.paletteCount)
            assertEquals(
                entry.config.paletteGenerations.size,
                entry.paletteLabels.size,
            )
            assertEquals(entry.config.paletteGenerations[0], entry.config.generation)
            entry.config.paletteEngineIds?.let { engines ->
                assertEquals(entry.config.paletteGenerations.size, engines.size)
            }
        }
    }

    @Test
    fun seasonsPalettesMatchFourSeasons() {
        val seasons = WatchFaceScreenshotCatalog.entries.first { it.slug == "seasons" }
        assertEquals(
            listOf("Spring", "Summer", "Autumn", "Winter"),
            seasons.paletteLabels,
        )
        assertEquals(
            listOf(
                GenartEngineId.SeasonSpringWash,
                GenartEngineId.SeasonSummerWash,
                GenartEngineId.SeasonAutumnWash,
                GenartEngineId.SeasonWinterWash,
            ),
            seasons.config.paletteEngineIds,
        )
    }

    @Test
    fun faceFacingPaletteLabelsAvoidInternalMoodNames() {
        for (entry in WatchFaceScreenshotCatalog.entries) {
            for (label in entry.paletteLabels) {
                assertTrue(
                    "${entry.slug}: avoid internal mood label '$label'",
                    label !in listOf("Night Ambient", "Pastel Bright", "AmbientDark"),
                )
            }
        }
        assertEquals(
            listOf("Ocean", "Ice", "Teal Mist", "Aurora Glow", "Deep Sea"),
            WatchFaceScreenshotCatalog.entries.first { it.slug == "aurora" }.paletteLabels,
        )
        assertEquals(
            listOf("Soft Violet", "Rose Dusk", "Slate", "Midnight Silk", "Champagne"),
            WatchFaceScreenshotCatalog.entries.first { it.slug == "silk" }.paletteLabels,
        )
        assertEquals(
            listOf("Neon Spectrum", "Ocean", "Aurora Neon", "Prism", "Soft Night"),
            WatchFaceScreenshotCatalog.entries.first { it.slug == "plasma" }.paletteLabels,
        )
    }

    @Test
    fun catalogExposesThemeClockColors() {
        for (entry in WatchFaceScreenshotCatalog.entries) {
            assertEquals(
                WatchFaceCustomization.CLOCK_COLOR_COUNT,
                entry.clockColors.size,
            )
            entry.clockColors.forEach { opt ->
                assertTrue(opt.label.isNotBlank())
                assertTrue(opt.colorsAttribute().split(" ").size == 3)
            }
            val lights = entry.clockColors.map { hslLightness(it.interactive) }
            assertTrue(
                "${entry.slug} clock colors should span light and dimmer tones",
                lights.max() - lights.min() >= 0.25f,
            )
        }
        assertEquals("#ffffffff", WatchFaceScreenshotCatalog.entries.first().clockColors[0].interactive)
        assertEquals("#ffcccccc", WatchFaceScreenshotCatalog.entries.first().clockColors[0].ambient)
        assertEquals(
            WatchFaceCustomization.clockSwatch("Pearl", "#fff8fafc").ambient,
            WatchFaceCustomization.dimClockHex("#fff8fafc"),
        )
    }

    private fun hslLightness(hex: String): Float {
        val rgb = hex.removePrefix("#").takeLast(6)
        val r = rgb.substring(0, 2).toInt(16) / 255f
        val g = rgb.substring(2, 4).toInt(16) / 255f
        val b = rgb.substring(4, 6).toInt(16) / 255f
        return (maxOf(r, g, b) + minOf(r, g, b)) / 2f
    }

    @Test
    fun sharedAxesHaveExpectedOptionCounts() {
        assertEquals(5, WatchFaceCustomization.TimePosition.entries.size)
        assertEquals(3, WatchFaceCustomization.TimeFormat.entries.size)
        assertEquals("12", WatchFaceCustomization.TimeFormat.Hour12.hourFormat)
        assertEquals("24", WatchFaceCustomization.TimeFormat.Hour24.hourFormat)
        assertEquals(2, WatchFaceCustomization.DisplayStyle.entries.size)
        assertEquals(3, WatchFaceCustomization.TypeScale.entries.size)
        assertEquals(5, WatchFaceCustomization.ClockFont.entries.size)
        assertEquals(
            listOf("inter", "space", "playfair", "jetbrains", "bebas"),
            WatchFaceCustomization.ClockFont.entries.map { it.bitmapSlug },
        )
        assertEquals(
            WatchFaceCustomization.ClockFont.PlayfairDisplay,
            WatchFaceCustomization.ClockFont.fromOptionId("2"),
        )
        assertEquals("1", WatchFaceCustomization.TimePosition.Center.optionId)
        assertEquals(55, WatchFaceCustomization.TimePosition.fromOptionId("0").timeTextY)
        assertEquals(275, WatchFaceCustomization.TimePosition.fromOptionId("2").timeTextY)
        assertEquals(35, WatchFaceCustomization.TimePosition.fromOptionId("3").timeTextY)
        assertEquals(295, WatchFaceCustomization.TimePosition.fromOptionId("4").timeTextY)
        assertEquals("0", WatchFaceCustomization.DisplayStyle.Digital.optionId)
        assertEquals(96, WatchFaceCustomization.TypeScale.Classic.fontSize)
        assertEquals("bebas", WatchFaceCustomization.ClockFont.BebasNeue.bitmapSlug)
    }

    @Test
    fun sharedFlavorsMatchTemplateDefaults() {
        assertEquals(3, WatchFaceCustomization.SHARED_FLAVOR_IDS.size)
        assertEquals(
            WatchFaceCustomization.FLAVOR_DIGITAL,
            WatchFaceCustomization.SHARED_FLAVOR_IDS.first(),
        )
        assertTrue(
            WatchFaceCustomization.SHARED_FLAVOR_IDS.contains(
                WatchFaceCustomization.FLAVOR_ANALOG,
            ),
        )
    }

    @Test
    fun seasonsFlavorsAreDistinctPresets() {
        assertEquals(3, WatchFaceCustomization.SEASONS_FLAVOR_IDS.size)
        assertEquals(
            WatchFaceCustomization.FLAVOR_SPRING_DIGITAL,
            WatchFaceCustomization.SEASONS_FLAVOR_IDS.first(),
        )
    }

    @Test
    fun withGenerationOverridesPrimarySeed() {
        val base = WatchFaceScreenshotCatalog.entries.first().config
        val overridden = base.withGeneration(42L)
        assertEquals(42L, overridden.generation)
        assertEquals(List(WatchFaceCustomization.PALETTE_COUNT) { 42L }, overridden.paletteGenerations)
    }

    @Test
    fun forPaletteSelectsEngineAndSeed() {
        val seasons = WatchFaceScreenshotCatalog.entries.firstOrNull { it.slug == "seasons" }
        if (seasons == null) return
        val p1 = seasons.config.forPalette(1)
        assertEquals(seasons.config.generationAt(1), p1.generation)
        assertEquals(seasons.config.engineIdAt(1), p1.engineId)
        assertNull(p1.paletteEngineIds)
    }
}
