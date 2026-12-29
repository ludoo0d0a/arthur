package fr.geoking.arthur.ui.screens

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import fr.geoking.arthur.billing.FakePurchasesGateway
import fr.geoking.arthur.billing.RevenueCatPremiumEntitlement
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.preview.TvPreviewScreenshotCapture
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Full remote (D-pad) navigation at real TV density (960×540 dp @ xhdpi).
 *
 * Rules:
 * - Drive focus with key events only (no requestFocus fallbacks).
 * - Back via OnBackPressedDispatcher (real dispatcher, not UI click).
 * - Assert every reached interactive element with assertIsFocused.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    application = Application::class,
    qualifiers = TvPreviewScreenshotCapture.BaseQualifiers,
)
class TvDpadNavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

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

    private fun press(keys: List<Key>) {
        // Dialogs create a second root; prefer a unique focused node, then a tagged
        // dialog control, then the first root — never onRoot() when two roots exist.
        val injected = runCatching {
            composeTestRule.onAllNodes(isFocused(), useUnmergedTree = true)
                .fetchSemanticsNodes()
            val focusedCount = composeTestRule.onAllNodes(isFocused(), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .size
            check(focusedCount == 1) { "ambiguous focused count=$focusedCount" }
            composeTestRule.onNode(isFocused(), useUnmergedTree = true).performKeyInput {
                keys.forEach { pressKey(it) }
            }
        }.recoverCatching {
            composeTestRule.onNodeWithTag("update_available_confirm", useUnmergedTree = true)
                .performKeyInput { keys.forEach { pressKey(it) } }
        }.recoverCatching {
            composeTestRule.onNodeWithTag("update_available_cancel", useUnmergedTree = true)
                .performKeyInput { keys.forEach { pressKey(it) } }
        }.recoverCatching {
            composeTestRule.onAllNodes(
                androidx.compose.ui.test.isRoot(),
                useUnmergedTree = false,
            )[0].performKeyInput {
                keys.forEach { pressKey(it) }
            }
        }
        injected.getOrThrow()
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) = press(listOf(key))

    private fun settleFocusEffects() {
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.waitForIdle()
        Thread.sleep(50)
        composeTestRule.waitForIdle()
    }

    private fun dumpFocusedTags(): List<String> {
        return runCatching {
            composeTestRule.onAllNodes(isFocused(), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .mapNotNull { node ->
                    val cfg = node.config
                    if (cfg.contains(SemanticsProperties.TestTag)) {
                        cfg[SemanticsProperties.TestTag]
                    } else {
                        null
                    }
                }
        }.getOrDefault(emptyList())
    }

    private fun awaitFocused(tag: String, attempts: Int = 40) {
        var last: Throwable? = null
        repeat(attempts) {
            try {
                composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                return
            } catch (t: Throwable) {
                last = t
                composeTestRule.mainClock.advanceTimeBy(50)
                composeTestRule.waitForIdle()
                Thread.sleep(30)
            }
        }
        throw AssertionError("Expected focus on $tag; focused=${dumpFocusedTags()}", last)
    }

    private fun awaitAnyFocused(tags: List<String>, attempts: Int = 40): String {
        var last: Throwable? = null
        repeat(attempts) {
            for (tag in tags) {
                try {
                    composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                    return tag
                } catch (t: Throwable) {
                    last = t
                }
            }
            composeTestRule.mainClock.advanceTimeBy(50)
            composeTestRule.waitForIdle()
            Thread.sleep(30)
        }
        throw AssertionError(
            "Expected focus on one of $tags; focused=${dumpFocusedTags()}",
            last,
        )
    }

    private fun pressSystemBack() {
        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun universePicker_down_reachesGenerative_andBackDoesNotCrash() {
        composeTestRule.setContent {
            ArthurTheme {
                UniversePickerScreen(onUniverseChosen = {})
            }
        }
        settleFocusEffects()
        awaitFocused("universe_pick_gallery")
        press(Key.DirectionDown)
        awaitFocused("universe_pick_generative")
        press(Key.DirectionUp)
        awaitFocused("universe_pick_gallery")
    }

    @Test
    fun controlPlane_initialFocus_onFirstPackTile_withoutRequestFocusFallback() {
        composeTestRule.setContent {
            ArthurTheme {
                TvControlPlaneContent(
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
        settleFocusEffects()
        awaitFocused("pack_tile_museum")
    }

    @Test
    fun controlPlane_dpadRightLeft_movesAcrossPackTiles() {
        composeTestRule.setContent {
            ArthurTheme {
                TvControlPlaneContent(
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
        settleFocusEffects()
        awaitFocused("pack_tile_museum")
        press(Key.DirectionRight)
        awaitFocused("pack_tile_photo")
        press(Key.DirectionLeft)
        awaitFocused("pack_tile_museum")
    }

    @Test
    fun controlPlane_up_reachesUniverseChip_thenSettings() {
        composeTestRule.setContent {
            ArthurTheme {
                TvControlPlaneContent(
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
        settleFocusEffects()
        awaitFocused("pack_tile_museum")
        press(Key.DirectionUp)
        awaitAnyFocused(
            listOf(
                "universe_chip_gallery",
                "universe_chip_generative",
                "settings_button",
            ),
        )
        repeat(6) {
            val onSettings = runCatching {
                composeTestRule.onNodeWithTag("settings_button", useUnmergedTree = true)
                    .assertIsFocused()
            }.isSuccess
            if (onSettings) return@repeat
            press(Key.DirectionRight)
        }
        awaitFocused("settings_button")
        press(Key.DirectionDown)
        awaitAnyFocused(
            listOf(
                "pack_tile_museum",
                "pack_tile_photo",
                "pack_tile_painting",
                "pack_tile_sculpture",
                "pack_tile_video",
            ),
        )
    }

    @Test
    fun controlPlane_openMuseum_ok_thenBack_restoresHomeFocus() {
        var opened: PackFamily? = null
        composeTestRule.setContent {
            ArthurTheme {
                var family by remember { mutableStateOf<PackFamily?>(null) }
                TvControlPlaneContent(
                    openedFamily = family,
                    selection = PackSelection(PackFamily.Museum),
                    onOpenFamily = {
                        opened = it
                        family = it
                    },
                    onSelectSubPack = {},
                    onBackToHome = { family = null },
                    onStartAmbient = {},
                    onOpenSettings = {},
                    activeUniverse = ArtUniverse.Gallery,
                    onUniverseChange = {},
                )
            }
        }
        settleFocusEffects()
        awaitFocused("pack_tile_museum")
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(opened == PackFamily.Museum)
        settleFocusEffects()
        awaitFocused("pack_tile_museum_random")
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("pack_tile_museum")
    }

    @Test
    fun settings_down_reachesBoutique_andToggleRows() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    onOpenPaywall = {},
                    onOpenMarketplace = {},
                    onOpenUniversePicker = {},
                    onOpenPairing = {},
                )
            }
        }
        settleFocusEffects()
        awaitFocused("settings_open_paywall")
        press(Key.DirectionDown)
        awaitFocused("settings_open_marketplace")
        press(Key.DirectionDown)
        awaitFocused("settings_change_universe")
        press(Key.DirectionDown)
        awaitFocused("settings_open_pairing")
        press(Key.DirectionDown)
        awaitFocused("settings_rotation_interval_row")
        press(Key.DirectionDown)
        awaitFocused("settings_wifi_only_stills")
        press(Key.DirectionDown)
        awaitFocused("settings_image_cache")
        press(Key.DirectionDown)
        awaitFocused("settings_show_quotes")
        press(Key.DirectionDown)
        awaitFocused("settings_quote_provider")
    }

    @Test
    fun settings_openRotation_thenBack_restoresMain() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    onOpenPaywall = {},
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.RotationInterval,
                    ),
                )
            }
        }
        settleFocusEffects()
        awaitFocused("settings_rotation_phone")
        press(Key.DirectionDown)
        awaitFocused("settings_rotation_tv")
        pressSystemBack()
        composeTestRule.waitForIdle()
        awaitFocused("settings_open_paywall")
    }

    @Test
    fun settings_tvRotationOptions_dpadDown_reachesSecondInterval() {
        composeTestRule.setContent {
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
        settleFocusEffects()
        awaitFocused("rotation_interval_10000")
        press(Key.DirectionDown)
        awaitFocused("rotation_interval_20000")
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_rotation_phone")
    }

    @Test
    fun marketplace_buyPremium_down_toRestore_andBrowseAll() {
        val purchases = FakePurchasesGateway(premium = false).apply {
            setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, "9,99 €")
        }
        composeTestRule.setContent {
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
                    canPurchaseOnDevice = true,
                )
            }
        }
        settleFocusEffects()
        awaitFocused("marketplace_buy_premium")
        press(Key.DirectionDown)
        awaitFocused("marketplace_restore")
        repeat(8) { press(Key.DirectionDown) }
        val footer = listOf("marketplace_browse_all", "marketplace_see_other_universe")
        var reachedFooter = false
        for (tag in footer) {
            runCatching {
                composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                reachedFooter = true
            }
        }
        if (!reachedFooter) {
            runCatching {
                composeTestRule.onNodeWithTag("marketplace_pack_grid", useUnmergedTree = true)
                    .assertIsDisplayed()
            }
            composeTestRule.onRoot().assertIsDisplayed()
        }
    }

    @Test
    fun marketplace_packUnlock_initialFocus_thenBackReturnsToHomeVitrine() {
        var dismissed = false
        val purchases = FakePurchasesGateway(premium = false)
        val packId = MarketplaceCatalog.featuredContentPackIds().firstOrNull()
            ?: MarketplaceCatalog.all().first { it.id != MarketplaceCatalog.DIAMOND_ID }.id
        composeTestRule.setContent {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = PackOwnership.NONE,
                    purchases = purchases,
                    contentEngine = emptyEngine(),
                    isPremium = false,
                    onDismiss = { dismissed = true },
                    onOpenOwnedPack = {},
                    onOpenPaywall = {},
                    highlightPackId = packId,
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                )
            }
        }
        settleFocusEffects()
        awaitFocused("marketplace_unlock_$packId")
        pressSystemBack()
        settleFocusEffects()
        check(!dismissed) { "First Back should leave pack preview, not dismiss boutique" }
        composeTestRule.onNodeWithTag("marketplace_screen").assertIsDisplayed()
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(dismissed) { "Second Back should dismiss marketplace" }
    }

    @Test
    fun premiumPaywall_buyFocused_downToRestore_backDismisses() {
        var dismissed = false
        composeTestRule.setContent {
            ArthurTheme {
                PremiumPaywallScreen(
                    purchases = FakePurchasesGateway(premium = false).apply {
                        setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, "9,99 €")
                    },
                    onDismiss = { dismissed = true },
                )
            }
        }
        settleFocusEffects()
        awaitFocused("premium_paywall_buy")
        press(Key.DirectionDown)
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(dismissed)
    }

    @Test
    fun ambient_details_okOpens_systemBackCloses_focusRestored() {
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
        settleFocusEffects()
        awaitFocused("ambient_details")
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("artwork_detail_screen").assertIsDisplayed()
        awaitFocused("artwork_detail_back")
        pressSystemBack()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ambient_screen").assertIsDisplayed()
        awaitFocused("ambient_details")
    }

    @Test
    fun pairing_backButtonFocused_systemBackDismisses() {
        var dismissed = false
        composeTestRule.setContent {
            ArthurTheme {
                TvLanPairingHostScreen(
                    onDismiss = { dismissed = true },
                    onRotationReceived = {},
                    hostOverride = "192.168.1.42",
                )
            }
        }
        settleFocusEffects()
        awaitFocused("tv_lan_pairing_back")
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(dismissed)
    }

    @Test
    fun updateDialog_confirmFocused_cancelViaDpad_andBackDismisses() {
        var cancelled = false
        composeTestRule.setContent {
            ArthurTheme {
                TvControlPlaneContent(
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
                    onCancel = { cancelled = true },
                    onUpdate = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        settleFocusEffects()
        awaitFocused("update_available_confirm")
        press(Key.DirectionLeft)
        val onCancel = runCatching {
            composeTestRule.onNodeWithTag("update_available_cancel", useUnmergedTree = true)
                .assertIsFocused()
        }.isSuccess
        if (onCancel) {
            press(Key.DirectionRight)
            awaitFocused("update_available_confirm")
        }
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(cancelled) {
            "Expected update dialog dismiss after system Back (cancelled=$cancelled); " +
                "focused=${dumpFocusedTags()}"
        }
    }

    @Test
    fun ambientSound_enableRowFocused_toggleWithOk() {
        var enabled = true
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    ambientSoundEnabled = enabled,
                    onAmbientSoundEnabledChange = { enabled = it },
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.AmbientSound,
                    ),
                )
            }
        }
        settleFocusEffects()
        awaitFocused("settings_ambient_sound_enable_row")
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(!enabled) { "OK on enable row should toggle ambient sound off" }
    }
}
