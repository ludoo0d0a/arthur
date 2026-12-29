package fr.geoking.arthur.preview

import android.app.Application
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.billing.MarketplaceFixturePrices
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.FakePackOwnership
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.shared.domain.Source
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.screens.AmbientScreenContent
import fr.geoking.arthur.ui.screens.ControlPlaneContent
import fr.geoking.arthur.ui.screens.MarketplaceScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders key Arthur phone screens to PNGs via Robolectric + Roborazzi.
 *
 * Run: `./gradlew :androidApp:generatePhoneScreenshots -PscreenshotLocales=en,fr`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [34],
    application = Application::class,
    qualifiers = "w411dp-h891dp-xxhdpi",
)
class PhonePreviewScreenshotTest {
    /** Diamond unlocks every content pack so Genart covers render without lock badges. */
    private val ownedPacks = FakePackOwnership().also { it.unlockAll() }

    @Test
    fun control_plane() {
        // Home Gallery only shows five family tiles → mostly empty. Open Genart under
        // the Generative universe so the real topic grid + cover art fills the phone.
        PhonePreviewScreenshotCapture.capture("control_plane.png") {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = PackFamily.Genart,
                    selection = PackSelection(PackFamily.Genart),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    packOwnership = ownedPacks,
                    activeUniverse = ArtUniverse.Generative,
                )
            }
        }
    }

    @Test
    fun control_plane_sources() {
        PhonePreviewScreenshotCapture.capture("control_plane_sources.png") {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = PackFamily.Museum,
                    selection = PackSelection(PackFamily.Museum),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                )
            }
        }
    }

    @Test
    fun ambient() {
        PhonePreviewScreenshotCapture.capture("ambient.png") {
            val ambientArtwork = PhoneAmbientScreenshotArtwork.artwork()
            ArthurTheme {
                AmbientScreenContent(
                    title = ambientArtwork.title,
                    artwork = ambientArtwork,
                )
            }
        }
    }

    /** Shared fake prices from [MarketplaceFixturePrices] / doc/revenuecat.md. */
    private fun pricedGateway(): FakePurchasesGateway =
        FakePurchasesGateway(premium = false).also { MarketplaceFixturePrices.applyTo(it) }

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

    @Test
    fun marketplace() {
        PhonePreviewScreenshotCapture.capture("marketplace.png") {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = pricedGateway(),
                    contentEngine = emptyEngine(),
                    isPremium = false,
                    onDismiss = {},
                    onOpenOwnedPack = {},
                    onOpenPaywall = {},
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                )
            }
        }
    }

    @Test
    fun marketplace_pack() {
        val packId = MarketplaceCatalog.genartPackId(GenartPackTopics.NATURE)
        PhonePreviewScreenshotCapture.capture("marketplace_pack.png") {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = pricedGateway(),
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

    @Test
    fun marketplace_all_packs() {
        PhonePreviewScreenshotCapture.capture("marketplace_all_packs.png") {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = pricedGateway(),
                    contentEngine = emptyEngine(),
                    isPremium = false,
                    onDismiss = {},
                    onOpenOwnedPack = {},
                    onOpenPaywall = {},
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                    initialShowAllPacks = true,
                )
            }
        }
    }
}
