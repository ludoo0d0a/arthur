package fr.geoking.arthur.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fr.geoking.arthur.R
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.SellablePack
import fr.geoking.arthur.shared.source.FractalSource
import fr.geoking.arthur.ui.components.AudioPackTopic
import fr.geoking.arthur.ui.components.GenartTopic
import fr.geoking.arthur.ui.components.PackCovers

/**
 * Store-facing pack facts derived from the real catalogue — never invents counts.
 *
 * Preview drawables are pre-baked stills of engines/presets that belong to the pack
 * (or the pack cover alone when no still set ships yet).
 */
data class PackMarketplaceInfo(
    @StringRes val titleRes: Int,
    @StringRes val blurbRes: Int,
    /** Real catalogue size when known; null when the pack has no fixed item list. */
    val itemCount: Int?,
    @StringRes val itemCountLabelRes: Int?,
    @DrawableRes val previewDrawables: List<Int>,
)

fun packMarketplaceInfo(pack: SellablePack): PackMarketplaceInfo = when {
    pack.id == MarketplaceCatalog.DIAMOND_ID -> PackMarketplaceInfo(
        titleRes = R.string.pack_diamond,
        blurbRes = R.string.marketplace_blurb_diamond,
        itemCount = MarketplaceCatalog.contentPacks().size,
        itemCountLabelRes = R.string.marketplace_count_packs,
        previewDrawables = listOf(
            R.drawable.pack_diamond,
            R.drawable.mkt_nature_flower,
            R.drawable.mkt_animals_panda_sit,
            R.drawable.mkt_fractal_mandelbrot,
        ),
    )
    pack.id == MarketplaceCatalog.PERSONAL_PHOTOS_ID -> PackMarketplaceInfo(
        titleRes = R.string.pack_personal,
        blurbRes = R.string.marketplace_blurb_personal,
        itemCount = null,
        itemCountLabelRes = null,
        previewDrawables = listOf(R.drawable.pack_photo),
    )
    pack.genartTopicSuffix == GenartPackTopics.NATURE -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_nature,
        blurbRes = R.string.marketplace_blurb_nature,
        itemCount = GenartPackTopics.engineIdsForTopic(GenartPackTopics.NATURE).size,
        itemCountLabelRes = R.string.marketplace_count_engines,
        previewDrawables = listOf(
            R.drawable.mkt_nature_flower,
            R.drawable.mkt_nature_grass,
            R.drawable.mkt_nature_tree,
            R.drawable.mkt_nature_silkbloom,
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.ANIMALS -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_animals,
        blurbRes = R.string.marketplace_blurb_animals,
        itemCount = GenartPackTopics.engineIdsForTopic(GenartPackTopics.ANIMALS).size,
        itemCountLabelRes = R.string.marketplace_count_engines,
        previewDrawables = listOf(
            R.drawable.mkt_animals_panda_sit,
            R.drawable.mkt_animals_panda_bamboo,
            R.drawable.mkt_animals_panda_roll,
            R.drawable.pack_genart_animals,
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.FRACTAL -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_fractal,
        blurbRes = R.string.marketplace_blurb_fractal,
        itemCount = FractalSource.defaultCatalog().size,
        itemCountLabelRes = R.string.marketplace_count_fractal_presets,
        previewDrawables = listOf(
            R.drawable.mkt_fractal_mandelbrot,
            R.drawable.mkt_fractal_julia,
            R.drawable.mkt_fractal_burningship,
            R.drawable.mkt_fractal_tricorn,
        ),
    )
    pack.genartTopicSuffix == GenartPackTopics.CUSTOM -> PackMarketplaceInfo(
        titleRes = R.string.genart_topic_custom,
        blurbRes = R.string.marketplace_blurb_custom,
        // Editor unlock — no fixed catalogue of artworks to count.
        itemCount = null,
        itemCountLabelRes = null,
        previewDrawables = listOf(R.drawable.pack_genart_custom),
    )
    pack.genartTopicSuffix != null -> {
        val topic = GenartTopic.entries.firstOrNull {
            it.testTagSuffix == pack.genartTopicSuffix
        }
        val engines = GenartPackTopics.engineIdsForTopic(pack.genartTopicSuffix!!)
        PackMarketplaceInfo(
            titleRes = topic?.labelRes ?: R.string.kind_genart,
            blurbRes = R.string.marketplace_blurb_genart_generic,
            itemCount = engines.size.takeIf { it > 0 },
            itemCountLabelRes = if (engines.isNotEmpty()) {
                R.string.marketplace_count_engines
            } else {
                null
            },
            previewDrawables = listOf(
                topic?.let { PackCovers.genart(it) } ?: R.drawable.pack_genart,
            ),
        )
    }
    pack.audioPackSuffix != null -> {
        val topic = AudioPackTopic.entries.firstOrNull {
            it.packSuffix == pack.audioPackSuffix
        }
        PackMarketplaceInfo(
            titleRes = topic?.labelRes ?: R.string.pack_sound,
            blurbRes = R.string.marketplace_blurb_audio,
            itemCount = null,
            itemCountLabelRes = null,
            previewDrawables = listOf(
                topic?.let { PackCovers.audio(it) } ?: R.drawable.pack_sound,
            ),
        )
    }
    else -> PackMarketplaceInfo(
        titleRes = R.string.marketplace_title,
        blurbRes = R.string.marketplace_blurb_genart_generic,
        itemCount = null,
        itemCountLabelRes = null,
        previewDrawables = listOf(R.drawable.pack_random),
    )
}
