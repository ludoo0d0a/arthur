package fr.geoking.arthur.preview

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.billing.MarketplaceFixturePrices
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.Source
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.ui.screens.MarketplaceScreen
import fr.geoking.arthur.ui.screens.marketplacePackTiles
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One TV pack-page capture per sellable generative pack (contact-sheet source).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = TvPreviewScreenshotCapture.BaseQualifiers)
class TvMarketplacePackPagesScreenshotTest(
    private val packId: String,
) {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun applyLocaleQualifiersBeforeActivity() {
        // Must run before the Activity is created (same as TvPreviewScreenshotTest).
        val lang = (System.getProperty("screenshot.locales") ?: "en")
            .split(",")
            .map { it.trim().lowercase() }
            .firstOrNull { it.isNotEmpty() }
            ?: "en"
        val base = System.getProperty("screenshot.baseQualifiers")
            ?: TvPreviewScreenshotCapture.BaseQualifiers
        val qualifiers = if (lang == "en") base else "$lang-$base"
        RuntimeEnvironment.setQualifiers(qualifiers)
    }

    @Test
    fun pack_page() {
        val purchases = FakePurchasesGateway(premium = false).also {
            MarketplaceFixturePrices.applyTo(it)
        }
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "packs/$packId.png",
            expectFocusedTag = "marketplace_unlock_$packId",
        ) {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = purchases,
                    contentEngine = emptyEngine(),
                    isPremium = false,
                    onDismiss = {},
                    onOpenOwnedPack = {},
                    onOpenPaywall = {},
                    highlightPackId = packId,
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                )
            }
        }
    }

    private fun emptyEngine(): ContentEngine = ContentEngine(
        sources = listOf(
            object : Source {
                override val id = "bundled"
                override val displayName = "Bundled"
                override suspend fun load(): List<Artwork> = emptyList()
            },
        ),
        packOwnership = PackOwnership.NONE,
    )

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun packIds(): List<Array<String>> =
            marketplacePackTiles(ArtUniverse.Generative)
                .mapNotNull { it.sellablePackId }
                .distinct()
                .map { arrayOf(it) }
    }
}
