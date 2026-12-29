package fr.geoking.arthur.ui.screens

import fr.geoking.arthur.R
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.source.FractalSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackMarketplaceInfoTest {
    @Test
    fun nature_usesLocalizedTitle_realEngineCount_andStillCollage() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.NATURE)
        val info = packMarketplaceInfo(pack)
        assertEquals(R.string.genart_topic_nature, info.titleRes)
        assertEquals(
            GenartPackTopics.engineIdsForTopic(GenartPackTopics.NATURE).size,
            info.itemCount,
        )
        assertEquals(R.string.marketplace_count_engines, info.itemCountLabelRes)
        assertEquals(PackPreviewKind.ArtworkStills, info.previewKind)
        assertEquals(4, info.previewDrawables.size)
        assertTrue(info.previewDrawables.all { it != 0 })
        assertTrue(info.previewSourceIds.all { it in GenartPackTopics.engineIdsForTopic(GenartPackTopics.NATURE) })
    }

    @Test
    fun water_usesBrightStillsNotDarkCaustics() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.WATER)
        val info = packMarketplaceInfo(pack)
        assertEquals(
            listOf(
                "genart.oceanswell",
                "genart.marblecaustics",
                "genart.waveinterferencepool",
            ),
            info.previewSourceIds,
        )
        assertEquals(3, info.previewDrawables.size)
        assertFalse(info.previewSourceIds.any { it.contains("caustics") && !it.contains("marble") })
        assertFalse(info.previewSourceIds.any { it.contains("softtideripples") })
    }

    @Test
    fun fire_usesBrightLavaAndEmbersOnly() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.FIRE)
        val info = packMarketplaceInfo(pack)
        assertEquals(
            listOf("genart.lavasun", "genart.fireembers"),
            info.previewSourceIds,
        )
        assertEquals(2, info.previewDrawables.size)
        assertFalse(info.previewSourceIds.any { it.contains("multiflames") || it.contains("hearth") })
    }

    @Test
    fun animals_usesDiverseSpeciesNotOnlyPandas() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.ANIMALS)
        val info = packMarketplaceInfo(pack)
        assertEquals(
            GenartPackTopics.engineIdsForTopic(GenartPackTopics.ANIMALS).size,
            info.itemCount,
        )
        assertEquals(R.string.genart_topic_animals, info.titleRes)
        assertEquals(PackPreviewKind.ArtworkStills, info.previewKind)
        assertEquals(
            listOf(
                "genart.catwindow",
                "genart.pandasit",
                "genart.pandabamboo",
            ),
            info.previewSourceIds,
        )
        assertEquals(3, info.previewDrawables.size)
        assertFalse(info.previewSourceIds.any { it.contains("sleepingpet") || it.contains("dognap") })
    }

    @Test
    fun fractal_usesFractalSourceDefaultCatalogSize() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.FRACTAL)
        val info = packMarketplaceInfo(pack)
        assertEquals(FractalSource.defaultCatalog().size, info.itemCount)
        assertEquals(R.string.marketplace_count_fractal_presets, info.itemCountLabelRes)
        assertEquals(4, info.previewDrawables.size)
        assertEquals(PackPreviewKind.ArtworkStills, info.previewKind)
    }

    @Test
    fun custom_hasNoInventedCount_unlockVisual() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.CUSTOM)
        val info = packMarketplaceInfo(pack)
        assertNull(info.itemCount)
        assertNull(info.itemCountLabelRes)
        assertEquals(PackPreviewKind.UnlockVisual, info.previewKind)
        assertEquals(1, info.previewDrawables.size)
        assertEquals(R.string.genart_topic_custom, info.titleRes)
    }

    @Test
    fun diamond_countsContentPacks_notPremium() {
        val info = packMarketplaceInfo(MarketplaceCatalog.diamond)
        assertEquals(MarketplaceCatalog.contentPacks().size, info.itemCount)
        assertEquals(R.string.marketplace_count_packs, info.itemCountLabelRes)
        assertEquals(PackPreviewKind.ArtworkStills, info.previewKind)
    }

    @Test
    fun everyPurchasablePack_hasPreviewOrExplicitUnlockPresentation() {
        MarketplaceCatalog.all().forEach { pack ->
            val info = packMarketplaceInfo(pack)
            assertTrue(
                "${pack.id}: expected non-empty preview drawables",
                info.previewDrawables.isNotEmpty(),
            )
            assertTrue(
                "${pack.id}: drawables must resolve",
                info.previewDrawables.all { it != 0 },
            )
            when (info.previewKind) {
                PackPreviewKind.ArtworkStills -> {
                    assertTrue(
                        "${pack.id}: artwork stills need ≥2 cells or diamond samples",
                        info.previewDrawables.size >= 2,
                    )
                    assertTrue(
                        "${pack.id}: artwork stills need source ids",
                        info.previewSourceIds.isNotEmpty(),
                    )
                }
                PackPreviewKind.UnlockVisual -> {
                    assertEquals(
                        "${pack.id}: unlock visual is a single honest image",
                        1,
                        info.previewDrawables.size,
                    )
                    assertTrue(
                        "${pack.id}: unlock packs have no invented artwork count",
                        info.itemCount == null,
                    )
                }
            }
        }
    }
}
