package fr.geoking.arthur.billing

import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.SellablePack

/**
 * Shared fake Play prices for screenshot / D-pad tests.
 *
 * Mirrors [doc/revenuecat.md] FR EUR catalogue. Test fixtures only —
 * does not change SKUs or production prices.
 */
object MarketplaceFixturePrices {
    const val PREMIUM = "4,99 €"
    const val DIAMOND = "29,99 €"
    const val PERSONAL = "2,99 €"
    const val GENART_STANDARD = "1,99 €"
    const val GENART_FRACTAL_OR_CUSTOM = "2,99 €"
    const val AUDIO_AMBIENCE = "0,99 €"
    const val AUDIO_INSTRUMENT = "1,99 €"
    const val AUDIO_TOOL = "2,99 €"

    /** Audio pack suffixes priced at 1,99 € in doc/revenuecat.md. */
    private val audioInstrumentSuffixes = setOf(
        "salon_classique",
        "grand_orchestra",
        "solo_violin",
        "rock_ballad",
        "midnight_ballad",
        "museums_classical",
    )

    /** Audio pack suffixes priced at 2,99 € (tools / neural / downloads). */
    private val audioToolSuffixes = setOf(
        "stem",
        "wavetable",
        "executorch",
        "downloaded_music",
    )

    fun priceFor(pack: SellablePack): String = when {
        pack.id == MarketplaceCatalog.DIAMOND_ID -> DIAMOND
        pack.id == MarketplaceCatalog.PERSONAL_PHOTOS_ID -> PERSONAL
        pack.genartTopicSuffix == GenartPackTopics.FRACTAL ||
            pack.genartTopicSuffix == GenartPackTopics.CUSTOM -> GENART_FRACTAL_OR_CUSTOM
        pack.genartTopicSuffix != null -> GENART_STANDARD
        pack.audioPackSuffix in audioToolSuffixes -> AUDIO_TOOL
        pack.audioPackSuffix in audioInstrumentSuffixes -> AUDIO_INSTRUMENT
        pack.audioPackSuffix != null -> AUDIO_AMBIENCE
        else -> GENART_STANDARD
    }

    fun applyTo(gateway: FakePurchasesGateway) {
        gateway.setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, PREMIUM)
        MarketplaceCatalog.all().forEach { pack ->
            gateway.setProductPrice(pack.productId, priceFor(pack))
        }
    }
}
