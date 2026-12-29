package fr.geoking.arthur.preview

import android.app.Application
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.billing.RevenueCatPremiumEntitlement
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.ArtworkKind
import fr.geoking.arthur.shared.domain.Source
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.ui.UpdateAvailableDialog
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.screens.AmbientScreenContent
import fr.geoking.arthur.ui.screens.ArtworkDetailScreen
import fr.geoking.arthur.ui.screens.ControlPlaneContent
import fr.geoking.arthur.ui.screens.MarketplaceScreen
import fr.geoking.arthur.ui.screens.PremiumPaywallScreen
import fr.geoking.arthur.ui.screens.SettingsScreen
import fr.geoking.arthur.ui.screens.SettingsScreenPage
import fr.geoking.arthur.ui.screens.TvLanPairingHostScreen
import fr.geoking.arthur.ui.screens.UniversePickerScreen
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders every Android TV surface to 1920×1080 PNGs (FR + EN).
 *
 * Method: Robolectric + Roborazzi Compose capture with `television` qualifiers
 * (no emulator on this VM — /dev/kvm unavailable). Real Compose UI trees, not mockups.
 *
 * Fake billing prices are injected **only in this test** via [FakePurchasesGateway]
 * so the boutique/paywall look representative; nothing is committed into production paths.
 *
 * Run: `./gradlew :androidApp:generateTvScreenshots -PscreenshotLocales=en,fr`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [34],
    application = Application::class,
    qualifiers = TvPreviewScreenshotCapture.BaseQualifiers,
)
class TvPreviewScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun still(fileCandidates: List<String>, title: String, id: String): Artwork {
        val still = fileCandidates
            .map { File(it) }
            .firstOrNull { it.isFile }
            ?.absoluteFile
        check(still != null) {
            "Missing still for $title — tried: ${fileCandidates.joinToString()}"
        }
        return Artwork(
            id = id,
            title = title,
            attribution = "Arthur Genart",
            sourceId = "bundled",
            kind = ArtworkKind.Painting,
            localPath = still.absolutePath,
            description = "Ambient still for TV screenshots.",
        )
    }

    /** Bright, colourful still — Cherry Blossom / Soft Rainbow preferred. */
    private val ambientArtwork: Artwork by lazy {
        still(
            listOf(
                "screenshots/#106-Interference Wash.png",
                "../screenshots/#106-Interference Wash.png",
                "screenshots/#139-Shaderlay Synthwave Neon Grid.png",
                "../screenshots/#139-Shaderlay Synthwave Neon Grid.png",
                "screenshots/#76-Flower Bloom.png",
                "../screenshots/#76-Flower Bloom.png",
            ),
            title = "Interference Wash",
            id = "bundled-tv-ambient",
        )
    }

    private val nebulaArtwork: Artwork by lazy {
        still(
            listOf(
                "screenshots/#139-Shaderlay Synthwave Neon Grid.png",
                "../screenshots/#139-Shaderlay Synthwave Neon Grid.png",
                "screenshots/#30-Nebula Drift.png",
                "../screenshots/#30-Nebula Drift.png",
            ),
            title = "Synthwave Neon Grid",
            id = "bundled-tv-nebula",
        )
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

    private fun pricedGateway(): FakePurchasesGateway =
        FakePurchasesGateway(premium = false).apply {
            setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, "9,99 €")
            MarketplaceCatalog.all().forEach { pack ->
                setProductPrice(pack.productId, "2,99 €")
            }
        }

    @Test
    fun tv_01_universe_picker() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "01_universe_picker.png",
            focusTestTag = "universe_pick_gallery",
        ) {
            ArthurTheme {
                UniversePickerScreen(onUniverseChosen = {})
            }
        }
    }

    @Test
    fun tv_02_control_plane_home() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "02_control_plane.png",
            focusTestTag = "pack_tile_museum",
        ) {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = null,
                    selection = PackSelection(PackFamily.Museum),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    onOpenSettings = {},
                    activeUniverse = ArtUniverse.Gallery,
                    onUniverseChange = {},
                )
            }
        }
    }

    @Test
    fun tv_03_control_plane_museum() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "03_control_plane_museum.png",
            focusTestTag = "pack_tile_museum_random",
        ) {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = PackFamily.Museum,
                    selection = PackSelection(PackFamily.Museum),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    onOpenSettings = {},
                    activeUniverse = ArtUniverse.Gallery,
                    onUniverseChange = {},
                )
            }
        }
    }

    @Test
    fun tv_04_control_plane_genart() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "04_control_plane_genart.png",
            focusTestTag = "pack_tile_genart_all",
        ) {
            ArthurTheme {
                ControlPlaneContent(
                    openedFamily = PackFamily.Genart,
                    selection = PackSelection(PackFamily.Genart),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    onOpenSettings = {},
                    activeUniverse = ArtUniverse.Generative,
                    onUniverseChange = {},
                )
            }
        }
    }

    @Test
    fun tv_05_ambient() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "05_ambient.png",
            focusTestTag = "ambient_details",
            settleMs = 1500,
        ) {
            ArthurTheme {
                AmbientScreenContent(
                    title = ambientArtwork.title,
                    artwork = ambientArtwork,
                    isActive = true,
                )
            }
        }
    }

    @Test
    fun tv_06_ambient_details() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "06_ambient_details.png",
            focusTestTag = "artwork_detail_back",
            settleMs = 1200,
        ) {
            ArthurTheme {
                ArtworkDetailScreen(
                    artwork = ambientArtwork,
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun tv_07_marketplace() {
        val purchases = pricedGateway()
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "07_marketplace.png",
            focusTestTag = "marketplace_buy_premium",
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
                    activeUniverse = ArtUniverse.Generative,
                    onUniverseChange = {},
                    canPurchaseOnDevice = true,
                )
            }
        }
    }

    @Test
    fun tv_08_marketplace_pack_preview() {
        val purchases = pricedGateway()
        val packId = MarketplaceCatalog.featuredContentPackIds().firstOrNull()
            ?: MarketplaceCatalog.all().first { it.id != MarketplaceCatalog.DIAMOND_ID }.id
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "08_marketplace_pack.png",
            focusTestTag = "marketplace_unlock_$packId",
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
                    onUniverseChange = {},
                    canPurchaseOnDevice = true,
                )
            }
        }
    }

    @Test
    fun tv_09_premium_paywall() {
        val purchases = pricedGateway()
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "09_premium_paywall.png",
            focusTestTag = "premium_paywall_buy",
        ) {
            ArthurTheme {
                PremiumPaywallScreen(
                    purchases = purchases,
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun tv_10_settings() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "10_settings.png",
            focusTestTag = "settings_open_paywall",
        ) {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    onOpenMarketplace = {},
                    onOpenPaywall = {},
                    onOpenUniversePicker = {},
                    onOpenPairing = {},
                    onCheckForUpdate = {},
                )
            }
        }
    }

    @Test
    fun tv_11_settings_rotation() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "11_settings_rotation.png",
            focusTestTag = "rotation_interval_10000",
        ) {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.RotationInterval,
                        SettingsScreenPage.TvRotationInterval,
                    ),
                )
            }
        }
    }

    @Test
    fun tv_12_settings_ambient_sound() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "12_settings_ambient_sound.png",
            focusTestTag = "settings_ambient_sound_enable_row",
        ) {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    ambientSoundEnabled = true,
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.AmbientSound,
                    ),
                )
            }
        }
    }

    @Test
    fun tv_13_pairing() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "13_pairing.png",
            focusTestTag = "tv_lan_pairing_back",
        ) {
            ArthurTheme {
                TvLanPairingHostScreen(
                    onDismiss = {},
                    onRotationReceived = {},
                    hostOverride = "192.168.1.42",
                )
            }
        }
    }

    @Test
    fun tv_14_update_dialog() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "14_update_dialog.png",
            focusTestTag = "update_available_confirm",
        ) {
            ArthurTheme {
                // Dialog over control plane so the listing shot looks real.
                ControlPlaneContent(
                    openedFamily = null,
                    selection = PackSelection(PackFamily.Museum),
                    onOpenFamily = {},
                    onSelectSubPack = {},
                    onBackToHome = {},
                    onStartAmbient = {},
                    onOpenSettings = {},
                    activeUniverse = ArtUniverse.Gallery,
                    onUniverseChange = {},
                )
                UpdateAvailableDialog(
                    onCancel = {},
                    onUpdate = {},
                    messageResId = fr.geoking.arthur.R.string.update_available_tv_message,
                    confirmLabelResId = fr.geoking.arthur.R.string.action_open_play_store,
                )
            }
        }
    }

    @Test
    fun tv_15_ambient_nebula() {
        // Extra bright canvas still for Play listing variety (no chrome required).
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "15_ambient_nebula.png",
            localized = false,
        ) {
            ArthurTheme {
                AmbientScreenContent(
                    title = nebulaArtwork.title,
                    artwork = nebulaArtwork,
                    isActive = true,
                )
            }
        }
    }
}
