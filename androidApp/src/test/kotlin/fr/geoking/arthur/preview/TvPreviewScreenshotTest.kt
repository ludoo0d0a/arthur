package fr.geoking.arthur.preview

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.billing.MarketplaceFixturePrices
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders every Android TV surface to 1920×1080 PNGs (FR + EN).
 *
 * Method: Robolectric + Roborazzi at real TV density **960×540 dp @ xhdpi**
 * (1920×1080 px). No emulator (`/dev/kvm` unavailable). Real Compose UI, not mockups.
 *
 * Focus: Keyboard InputMode + production FocusRequester / D-pad; test-only requestFocus
 * as last resort (see TvPreviewScreenshotCapture.lastFocusSource). NATIVE required
 * so captures are real pixels, not semantics dumps.
 * Fake billing prices: [FakePurchasesGateway] in this test only.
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
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun applyTvQualifiersBeforeActivity() {
        // Must run before the Activity is created. Mid-test setQualifiers breaks focus.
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

    private fun screenshotLocale(): String =
        (System.getProperty("screenshot.locales") ?: "en")
            .split(",")
            .map { it.trim().lowercase() }
            .firstOrNull { it.isNotEmpty() }
            ?: "en"

    private fun still(fileCandidates: List<String>, title: String, id: String): Artwork {
        val still = fileCandidates
            .map { File(it) }
            .firstOrNull { it.isFile }
            ?.absoluteFile
        check(still != null) {
            "Missing still for $title — tried: ${fileCandidates.joinToString()}"
        }
        // Realistic localized description (not the old placeholder).
        val description = if (screenshotLocale() == "fr") {
            "Art génératif d'ambiance aux teintes douces et palettes dynamiques."
        } else {
            "Ambient generative art with soft tones and dynamic colour palettes."
        }
        return Artwork(
            id = id,
            title = title,
            attribution = "Arthur Genart",
            sourceId = "bundled",
            kind = ArtworkKind.Painting,
            localPath = still.absolutePath,
            description = description,
        )
    }

    /**
     * Smooth bright multicolour still for ambient shots (05/06).
     * Prefer Flower Bloom / Soft Rainbow / Cherry Blossom — avoid gridded Interference Wash.
     */
    private val ambientArtwork: Artwork by lazy {
        still(
            listOf(
                "screenshots/#76-Flower Bloom.png",
                "../screenshots/#76-Flower Bloom.png",
                "screenshots/#41-Soft Rainbow.png",
                "../screenshots/#41-Soft Rainbow.png",
                "screenshots/#28-Cherry Blossom Petals.png",
                "../screenshots/#28-Cherry Blossom Petals.png",
            ),
            title = "Flower Bloom",
            id = "bundled-tv-ambient",
        )
    }

    private val nebulaArtwork: Artwork by lazy {
        // Bright smooth still for listing variety (Soft Rainbow is dark/banded — avoid).
        still(
            listOf(
                "screenshots/#45-Soft Sunshine.png",
                "../screenshots/#45-Soft Sunshine.png",
                "screenshots/#45-Soleil doux.png",
                "../screenshots/#45-Soleil doux.png",
                "screenshots/#74-Rivers.png",
                "../screenshots/#74-Rivers.png",
            ),
            title = "Soft Sunshine",
            id = "bundled-tv-nebula",
        )
    }

    private fun emptyEngine(): ContentEngine = ContentEngine(
        sources = listOf(
            object : Source {
                override val id = "bundled"
                // AmbientScreen uses Artwork.sourceLabel() → R.string.source_bundled
                // ("Pack" FR / "Bundled" EN). displayName is unused for that chrome.
                override val displayName = "Bundled"
                override suspend fun load(): List<Artwork> = emptyList()
            },
        ),
        packOwnership = PackOwnership.NONE,
    )

    /** Shared fake prices from [MarketplaceFixturePrices] / doc/revenuecat.md. */
    private fun pricedGateway(): FakePurchasesGateway =
        FakePurchasesGateway(premium = false).also { MarketplaceFixturePrices.applyTo(it) }

    @Test
    fun tv_01_universe_picker() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "01_universe_picker.png",
            expectFocusedTag = "universe_pick_gallery",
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
            expectFocusedTag = "pack_tile_museum",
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
            expectFocusedTag = "pack_tile_museum_random",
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
            expectFocusedTag = "pack_tile_genart_all",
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
            expectFocusedTag = "ambient_details",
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
            expectFocusedTag = "artwork_detail_back",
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
        val firstTile = fr.geoking.arthur.ui.screens.marketplaceFeaturedTiles(
            fr.geoking.arthur.ui.screens.marketplacePackTiles(ArtUniverse.Generative),
        ).first()
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "07_marketplace.png",
            expectFocusedTag = "pack_tile_${firstTile.testTagSuffix}",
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
        val packId = MarketplaceCatalog.genartPackId(
            fr.geoking.arthur.shared.marketplace.GenartPackTopics.NATURE,
        )
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "08_marketplace_pack.png",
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
            expectFocusedTag = "premium_paywall_buy",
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
    fun tv_18_marketplace_pack_animals() {
        val purchases = pricedGateway()
        val packId = MarketplaceCatalog.genartPackId(
            fr.geoking.arthur.shared.marketplace.GenartPackTopics.ANIMALS,
        )
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "18_marketplace_pack_animals.png",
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

    @Test
    fun tv_19_marketplace_pack_owned() {
        val packId = MarketplaceCatalog.genartPackId(
            fr.geoking.arthur.shared.marketplace.GenartPackTopics.NATURE,
        )
        val ownership = fr.geoking.arthur.shared.marketplace.FakePackOwnership(setOf(packId))
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "19_marketplace_pack_owned.png",
            expectFocusedTag = "marketplace_open_$packId",
        ) {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = ownership,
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
    fun tv_20_marketplace_all_packs() {
        val purchases = pricedGateway()
        val firstTile = fr.geoking.arthur.ui.screens.marketplacePackTiles(ArtUniverse.Generative).first()
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "20_marketplace_all_packs.png",
            expectFocusedTag = "pack_tile_${firstTile.testTagSuffix}",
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
                    initialShowAllPacks = true,
                )
            }
        }
    }


    @Test
    fun tv_10_settings() {
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "10_settings.png",
            expectFocusedTag = "settings_open_paywall",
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
            expectFocusedTag = "rotation_interval_10000",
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
            expectFocusedTag = "settings_ambient_sound_enable_row",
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
            expectFocusedTag = "tv_lan_pairing_back",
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
            expectFocusedTag = "update_available_ok",
            settleMs = 1_200,
        ) {
            ArthurTheme {
                // Static plate behind the in-composition TV overlay (no competing focusables).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF121826)),
                )
                UpdateAvailableDialog(
                    onCancel = {},
                    onUpdate = {},
                    messageText = stringResource(
                        fr.geoking.arthur.R.string.update_available_tv_message_version,
                        "42",
                    ),
                    dismissLabelResId = fr.geoking.arthur.R.string.update_check_ok,
                    tvNoticeOnly = true,
                    showPlayStoreAction = true,
                )
            }
        }
    }

    @Test
    fun tv_15_ambient_nebula() {
        // Extra bright canvas still for Play listing variety.
        // Must stay localized so FR shows "Pack" (R.string.source_bundled), not EN "Bundled".
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "15_ambient_nebula.png",
            expectFocusedTag = "ambient_details",
            settleMs = 1500,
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

    @Test
    fun tv_16_settings_scrolled() {
        // Scroll to Check for updates so the TV notice-only availability subtitle is visible.
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "16_settings_scrolled.png",
            expectFocusedTag = "settings_check_update",
            // paywall→marketplace→universe→pairing→rotation→wifi→cache→quotes→provider
            // →ambient(optional)→deviantart→check_update  (music rows hidden when flag off)
            dpadKeys = List(10) { androidx.compose.ui.input.key.Key.DirectionDown },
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
                    checkForUpdateSubtitle = stringResource(
                        fr.geoking.arthur.R.string.settings_check_update_available_version,
                        "42",
                    ),
                )
            }
        }
    }

    @Test
    fun tv_17_control_plane_header_focus() {
        // Prove header controls (settings) are reachable from the pack grid via D-pad.
        TvPreviewScreenshotCapture.capture(
            rule = composeTestRule,
            fileName = "17_control_plane_settings_focus.png",
            expectFocusedTag = "settings_button",
            dpadKeys = listOf(
                androidx.compose.ui.input.key.Key.DirectionUp,
                androidx.compose.ui.input.key.Key.DirectionRight,
                androidx.compose.ui.input.key.Key.DirectionRight,
                androidx.compose.ui.input.key.Key.DirectionRight,
            ),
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
}
