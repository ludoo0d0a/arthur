package fr.geoking.arthur.genart.watchface

import org.junit.Assert.assertEquals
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
        }
    }

    @Test
    fun sharedAxesHaveExpectedOptionCounts() {
        assertEquals(3, WatchFaceCustomization.TimePosition.entries.size)
        assertEquals(2, WatchFaceCustomization.DisplayStyle.entries.size)
        assertEquals(3, WatchFaceCustomization.TypeScale.entries.size)
        assertEquals("1", WatchFaceCustomization.TimePosition.Center.optionId)
        assertEquals("0", WatchFaceCustomization.DisplayStyle.Classic.optionId)
        assertEquals(96, WatchFaceCustomization.TypeScale.Classic.fontSize)
    }

    @Test
    fun withGenerationOverridesPrimarySeed() {
        val base = WatchFaceScreenshotCatalog.entries.first().config
        val overridden = base.withGeneration(42L)
        assertEquals(42L, overridden.generation)
        assertEquals(listOf(42L, 42L, 42L), overridden.paletteGenerations)
    }
}
