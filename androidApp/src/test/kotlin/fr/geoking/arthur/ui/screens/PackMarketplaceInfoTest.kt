package fr.geoking.arthur.ui.screens

import fr.geoking.arthur.R
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.source.FractalSource
import org.junit.Assert.assertEquals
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
        assertEquals(4, info.previewDrawables.size)
        assertTrue(info.previewDrawables.all { it != 0 })
    }

    @Test
    fun animals_countMatchesCatalogue() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.ANIMALS)
        val info = packMarketplaceInfo(pack)
        assertEquals(
            GenartPackTopics.engineIdsForTopic(GenartPackTopics.ANIMALS).size,
            info.itemCount,
        )
        assertEquals(R.string.genart_topic_animals, info.titleRes)
    }

    @Test
    fun fractal_usesFractalSourceDefaultCatalogSize() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.FRACTAL)
        val info = packMarketplaceInfo(pack)
        assertEquals(FractalSource.defaultCatalog().size, info.itemCount)
        assertEquals(R.string.marketplace_count_fractal_presets, info.itemCountLabelRes)
        assertEquals(4, info.previewDrawables.size)
    }

    @Test
    fun custom_hasNoInventedCount_singleCover() {
        val pack = MarketplaceCatalog.genartPack(GenartPackTopics.CUSTOM)
        val info = packMarketplaceInfo(pack)
        assertNull(info.itemCount)
        assertNull(info.itemCountLabelRes)
        assertEquals(1, info.previewDrawables.size)
        assertEquals(R.string.genart_topic_custom, info.titleRes)
    }

    @Test
    fun diamond_countsContentPacks_notPremium() {
        val info = packMarketplaceInfo(MarketplaceCatalog.diamond)
        assertEquals(MarketplaceCatalog.contentPacks().size, info.itemCount)
        assertEquals(R.string.marketplace_count_packs, info.itemCountLabelRes)
    }
}
