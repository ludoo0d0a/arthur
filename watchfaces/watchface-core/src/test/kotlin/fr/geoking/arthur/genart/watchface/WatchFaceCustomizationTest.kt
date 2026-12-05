package fr.geoking.arthur.genart.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchFaceCustomizationTest {

    @Test
    fun catalogExposesThreePalettesPerFace() {
        assertTrue(WatchFaceScreenshotCatalog.entries.isNotEmpty())
        for (entry in WatchFaceScreenshotCatalog.entries) {
            assertEquals(
                WatchFaceCustomization.PALETTE_COUNT,
                entry.config.paletteGenerations.size,
            )
            assertEquals(
                WatchFaceCustomization.PALETTE_COUNT,
                entry.paletteLabels.size,
            )
            assertEquals(entry.config.paletteGenerations[0], entry.config.generation)
            entry.config.paletteEngineIds?.let { engines ->
                assertEquals(WatchFaceCustomization.PALETTE_COUNT, engines.size)
            }
        }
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
        }
    }

    @Test
    fun sharedAxesHaveExpectedOptionCounts() {
        assertEquals(3, WatchFaceCustomization.TimePosition.entries.size)
        assertEquals(2, WatchFaceCustomization.DisplayStyle.entries.size)
        assertEquals(3, WatchFaceCustomization.TypeScale.entries.size)
        assertEquals(9, WatchFaceCustomization.ClockFont.entries.size)
        assertEquals(
            listOf("inter", "space", "playfair", "jetbrains"),
            WatchFaceCustomization.ClockFont.entries.mapNotNull { it.bitmapSlug },
        )
        assertEquals(
            WatchFaceCustomization.ClockFont.Inter,
            WatchFaceCustomization.ClockFont.fromOptionId("5"),
        )
        assertEquals("1", WatchFaceCustomization.TimePosition.Center.optionId)
        assertEquals("0", WatchFaceCustomization.DisplayStyle.Digital.optionId)
        assertEquals(96, WatchFaceCustomization.TypeScale.Classic.fontSize)
        assertEquals("CONDENSED", WatchFaceCustomization.ClockFont.Condensed.width)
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
        assertEquals(listOf(42L, 42L, 42L), overridden.paletteGenerations)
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
