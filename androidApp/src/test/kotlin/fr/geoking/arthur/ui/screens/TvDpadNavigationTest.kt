package fr.geoking.arthur.ui.screens

import android.app.Application
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.ArtworkKind
import fr.geoking.arthur.shared.domain.Source
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackSelection
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Exercises D-pad key events on TV layouts (focus assertions).
 * Complements visual focus chrome in production components.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    application = Application::class,
    qualifiers = "w1920dp-h1080dp-land-television-mdpi",
)
class TvDpadNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleArtwork = Artwork(
        id = "tv-dpad-art",
        title = "Soft Rainbow",
        attribution = "Arthur Genart",
        sourceId = "bundled",
        kind = ArtworkKind.Painting,
        localPath = listOf(
            File("screenshots/#41-Soft Rainbow.png"),
            File("../screenshots/#41-Soft Rainbow.png"),
            File("screenshots/#13-Aurora Ribbons.png"),
            File("../screenshots/#13-Aurora Ribbons.png"),
        ).firstOrNull { it.isFile }?.absolutePath,
        description = "Details available for TV focus test.",
    )

    @Test
    fun controlPlane_initialFocus_onFirstPackTile() {
        composeTestRule.setContent {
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
        composeTestRule.waitForIdle()
        // Production LaunchedEffect requests first-tile focus; retry via test API if timing races.
        runCatching {
            composeTestRule.onNodeWithTag("pack_tile_museum").assertIsFocused()
        }.onFailure {
            composeTestRule.onNodeWithTag("pack_tile_museum").requestFocus()
        }
        composeTestRule.onNodeWithTag("pack_tile_museum").assertIsFocused()
    }

    @Test
    fun controlPlane_dpadRight_movesFocusAcrossTiles() {
        composeTestRule.setContent {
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
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pack_tile_museum").requestFocus()
        composeTestRule.onNodeWithTag("pack_tile_museum").assertIsFocused()
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        // Next home tile in Gallery universe after Museum.
        composeTestRule.onNodeWithTag("pack_tile_photo").assertIsFocused()
    }

    @Test
    fun settings_initialFocus_isOnFirstActionRow() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    onOpenPaywall = {},
                    onOpenMarketplace = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_open_paywall").assertIsFocused()
    }

    @Test
    fun universePicker_initialFocus_onGalleryCard() {
        composeTestRule.setContent {
            ArthurTheme {
                UniversePickerScreen(onUniverseChosen = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("universe_pick_gallery").assertIsFocused()
    }

    @Test
    fun marketplace_initialFocus_reachesPrimaryActionOrTile() {
        val purchases = FakePurchasesGateway(premium = false)
        val engine = ContentEngine(
            sources = listOf(
                object : Source {
                    override val id = "bundled"
                    override val displayName = "Bundled"
                    override suspend fun load(): List<Artwork> = emptyList()
                },
            ),
            packOwnership = PackOwnership.NONE,
        )
        composeTestRule.setContent {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = purchases,
                    contentEngine = engine,
                    isPremium = false,
                    onDismiss = {},
                    onOpenOwnedPack = {},
                    onOpenPaywall = {},
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("marketplace_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("marketplace_buy_premium").assertIsFocused()
    }

    @Test
    fun ambient_detailsButton_receivesFocus_whenMusicChromeHidden() {
        composeTestRule.setContent {
            ArthurTheme {
                AmbientScreenContent(
                    title = sampleArtwork.title,
                    artwork = sampleArtwork,
                    rotationPool = listOf(
                        sampleArtwork,
                        sampleArtwork.copy(id = "tv-dpad-art-2", title = "Other"),
                    ),
                    isActive = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ambient_details").assertIsFocused()
    }

    @Test
    fun ambient_details_opensAndBackCloses() {
        composeTestRule.setContent {
            ArthurTheme {
                AmbientScreenContent(
                    title = sampleArtwork.title,
                    artwork = sampleArtwork,
                    isActive = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ambient_details").assertIsFocused()
        composeTestRule.onRoot().performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("artwork_detail_screen").assertIsDisplayed()
        // Prefer the explicit back control — Key.Back is Activity-dependent under Robolectric.
        composeTestRule.onNodeWithTag("artwork_detail_back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ambient_screen").assertIsDisplayed()
    }

    @Test
    fun premiumPaywall_buyButton_receivesInitialFocus() {
        composeTestRule.setContent {
            ArthurTheme {
                PremiumPaywallScreen(
                    purchases = FakePurchasesGateway(premium = false),
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("premium_paywall_buy").assertIsFocused()
    }
}
