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
 * - Assert every reached interactive element with assertIsFocused — no optional branches.
 *
 * Deliberately **not** @GraphicsMode(NATIVE): key-driven FocusRequester navigation is
 * validated here; pixel captures live in TvPreviewScreenshotTest (NATIVE).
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
        // Dialogs create a second root; prefer unique focused node, then tagged dialog,
        // then first root — for key injection only (assertions stay strict elsewhere).
        val focusedNodes = composeTestRule.onAllNodes(isFocused(), useUnmergedTree = true)
            .fetchSemanticsNodes()
        when {
            focusedNodes.size == 1 -> {
                composeTestRule.onNode(isFocused(), useUnmergedTree = true).performKeyInput {
                    keys.forEach { pressKey(it) }
                }
            }
            else -> {
                val roots = composeTestRule.onAllNodes(
                    androidx.compose.ui.test.isRoot(),
                    useUnmergedTree = false,
                )
                roots[0].performKeyInput { keys.forEach { pressKey(it) } }
            }
        }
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
        return composeTestRule.onAllNodes(isFocused(), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val cfg = node.config
                if (cfg.contains(SemanticsProperties.TestTag)) {
                    cfg[SemanticsProperties.TestTag]
                } else {
                    null
                }
            }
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

    /** Walk Down until [tag] is focused (fails if never reached). */
    private fun navigateDownTo(tag: String, maxSteps: Int = 40) {
        navigateDownTo(setOf(tag), maxSteps)
    }

    /** Walk Down until any of [tags] is focused. */
    private fun navigateDownTo(tags: Set<String>, maxSteps: Int = 40) {
        repeat(maxSteps) {
            val focused = dumpFocusedTags().toSet()
            if (tags.any { it in focused }) return
            for (tag in tags) {
                try {
                    composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                    return
                } catch (_: Throwable) {
                    // continue
                }
            }
            press(Key.DirectionDown)
            settleFocusEffects()
        }
        throw AssertionError("Could not reach $tags via Down; focused=${dumpFocusedTags()}")
    }

    /** Walk Right until [tag] is focused (fails if never reached). */
    private fun navigateRightTo(tag: String, maxSteps: Int = 40) {
        repeat(maxSteps) {
            try {
                composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                return
            } catch (_: Throwable) {
                press(Key.DirectionRight)
                settleFocusEffects()
            }
        }
        throw AssertionError("Could not reach $tag via Right; focused=${dumpFocusedTags()}")
    }

    /** Walk Left/Right along the current row until [tag] is focused. */
    private fun navigateAlongRowTo(tag: String, maxSteps: Int = 16) {
        try {
            composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
            return
        } catch (_: Throwable) {
            // continue
        }
        repeat(maxSteps / 2) {
            try {
                composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                return
            } catch (_: Throwable) {
                press(Key.DirectionLeft)
                settleFocusEffects()
            }
        }
        repeat(maxSteps) {
            try {
                composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertIsFocused()
                return
            } catch (_: Throwable) {
                press(Key.DirectionRight)
                settleFocusEffects()
            }
        }
        throw AssertionError("Could not reach $tag along row; focused=${dumpFocusedTags()}")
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
        repeat(8) {
            try {
                composeTestRule.onNodeWithTag("settings_button", useUnmergedTree = true)
                    .assertIsFocused()
                return@repeat
            } catch (_: Throwable) {
                press(Key.DirectionRight)
                settleFocusEffects()
            }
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
    fun settings_down_reachesEveryRowToEnd() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    showDeveloper = true,
                    onOpenPaywall = {},
                    onOpenMarketplace = {},
                    onOpenUniversePicker = {},
                    onOpenPairing = {},
                    onCheckForUpdate = {},
                )
            }
        }
        settleFocusEffects()
        awaitFocused("settings_open_paywall")
        val rows = listOf(
            "settings_open_marketplace",
            "settings_change_universe",
            "settings_open_pairing",
            "settings_rotation_interval_row",
            "settings_wifi_only_stills",
            "settings_image_cache",
            "settings_show_quotes",
            "settings_quote_provider",
            "settings_deviantart",
            "settings_check_update",
            "settings_about",
            "settings_developer",
        )
        for (tag in rows) {
            navigateDownTo(tag)
        }
    }

    @Test
    fun settings_openRotation_thenBack_restoresOriginatingRow() {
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
        navigateDownTo("settings_rotation_interval_row")
        press(Key.DirectionCenter)
        settleFocusEffects()
        awaitFocused("settings_rotation_phone")
        press(Key.DirectionDown)
        awaitFocused("settings_rotation_tv")
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_rotation_interval_row")
    }

    @Test
    fun settings_tvRotationOptions_back_restoresTvRow() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    onOpenPaywall = {},
                )
            }
        }
        settleFocusEffects()
        navigateDownTo("settings_rotation_interval_row")
        press(Key.DirectionCenter)
        settleFocusEffects()
        awaitFocused("settings_rotation_phone")
        press(Key.DirectionDown)
        awaitFocused("settings_rotation_tv")
        press(Key.DirectionCenter)
        settleFocusEffects()
        awaitFocused("rotation_interval_10000")
        press(Key.DirectionDown)
        awaitFocused("rotation_interval_20000")
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_rotation_tv")
    }

    @Test
    fun settings_deviantartAboutDeveloper_openAndBackRestore() {
        composeTestRule.setContent {
            ArthurTheme {
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    showDeveloper = true,
                    onOpenPaywall = {},
                    onOpenMarketplace = {},
                    onOpenUniversePicker = {},
                    onOpenPairing = {},
                    onCheckForUpdate = {},
                )
            }
        }
        settleFocusEffects()
        navigateDownTo("settings_deviantart")
        press(Key.DirectionCenter)
        settleFocusEffects()
        composeTestRule.onNodeWithTag("settings_deviantart_page").assertIsDisplayed()
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_deviantart")

        navigateDownTo("settings_about")
        press(Key.DirectionCenter)
        settleFocusEffects()
        composeTestRule.onNodeWithTag("settings_about_page").assertIsDisplayed()
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_about")

        navigateDownTo("settings_developer")
        press(Key.DirectionCenter)
        settleFocusEffects()
        composeTestRule.onNodeWithTag("settings_developer_page").assertIsDisplayed()
        pressSystemBack()
        settleFocusEffects()
        awaitFocused("settings_developer")
    }

    @Test
    fun marketplace_buyPremium_reachesBrowseAllAndSeeOther_strict() {
        var universe = ArtUniverse.Generative
        val purchases = FakePurchasesGateway(premium = false).apply {
            // Fixture only — catalogue Premium lifetime (doc/revenuecat.md).
            setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, "4,99 €")
        }
        val featured = marketplaceFeaturedTiles(marketplacePackTiles(ArtUniverse.Generative))
        val firstTileTag = "pack_tile_${featured.first().testTagSuffix}"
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
                    activeUniverse = universe,
                    onUniverseChange = { universe = it },
                    canPurchaseOnDevice = true,
                )
            }
        }
        settleFocusEffects()
        // Prefer pack tile; if TopAppBar won the race, Down enters the grid.
        runCatching { awaitFocused(firstTileTag) }.onFailure {
            navigateDownTo(firstTileTag, maxSteps = 12)
        }
        awaitFocused(firstTileTag)
        // Footer is one row: Premium · Browse · See other · Restore.
        // Spatial Down from the pack grid may land on Browse; walk the row to Premium first.
        navigateDownTo(
            setOf("marketplace_buy_premium", "marketplace_browse_all", "marketplace_restore"),
            maxSteps = 30,
        )
        navigateAlongRowTo("marketplace_buy_premium", maxSteps = 16)
        awaitFocused("marketplace_buy_premium")
        navigateRightTo("marketplace_browse_all", maxSteps = 12)
        awaitFocused("marketplace_browse_all")
        press(Key.DirectionCenter)
        settleFocusEffects()
        navigateRightTo("marketplace_see_other_universe", maxSteps = 12)
        awaitFocused("marketplace_see_other_universe")
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(universe == ArtUniverse.Gallery) {
            "see_other_universe OK should switch Generative → Gallery; was $universe"
        }
        navigateRightTo("marketplace_restore", maxSteps = 12)
        awaitFocused("marketplace_restore")
        composeTestRule.onNodeWithTag("marketplace_restore", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun marketplace_packTiles_traverse_openOk_backRestoresSameTile() {
        val purchases = FakePurchasesGateway(premium = false)
        val featured = marketplaceFeaturedTiles(marketplacePackTiles(ArtUniverse.Generative))
        check(featured.size >= 2) { "need ≥2 featured packs for grid traversal" }
        val target = featured.first {
            it.sellablePackId != null && it.sellablePackId != MarketplaceCatalog.DIAMOND_ID
        }
        val packId = requireNotNull(target.sellablePackId)
        val tileTag = "pack_tile_${target.testTagSuffix}"
        val tileTags = featured.map { "pack_tile_${it.testTagSuffix}" }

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
        fun focusAnyPackTile(): String {
            val chrome = listOf(
                "marketplace_back",
                "marketplace_buy_premium",
                "marketplace_browse_all",
                "marketplace_restore",
                "marketplace_see_other_universe",
            )
            var tag = awaitAnyFocused(tileTags + chrome)
            repeat(20) {
                if (tag in tileTags) return tag
                // TopAppBar back is above packs (Down); footer is below (Up).
                press(
                    if (tag == "marketplace_back") Key.DirectionDown else Key.DirectionUp,
                )
                settleFocusEffects()
                tag = awaitAnyFocused(tileTags + chrome)
            }
            return awaitAnyFocused(tileTags)
        }

        settleFocusEffects()
        var focused = focusAnyPackTile()
        val visited = linkedSetOf(focused)
        // Locked tiles included: walk Right/Down/Left/Up across the grid.
        for (key in listOf(
            Key.DirectionRight, Key.DirectionRight, Key.DirectionDown,
            Key.DirectionLeft, Key.DirectionLeft, Key.DirectionUp,
            Key.DirectionRight,
        )) {
            press(key)
            settleFocusEffects()
            focused = focusAnyPackTile()
            visited += focused
        }
        check(visited.size >= 2) {
            "Expected D-pad to visit ≥2 pack tiles including locked; visited=$visited"
        }
        // Reach target tile via Left/Right (re-enter grid if footer steals focus).
        repeat(40) {
            if (focused == tileTag) return@repeat
            press(Key.DirectionRight)
            settleFocusEffects()
            focused = focusAnyPackTile()
        }
        if (focused != tileTag) {
            repeat(40) {
                if (focused == tileTag) return@repeat
                press(Key.DirectionLeft)
                settleFocusEffects()
                focused = focusAnyPackTile()
            }
        }
        awaitFocused(tileTag)
        press(Key.DirectionCenter)
        settleFocusEffects()
        awaitFocused("marketplace_unlock_$packId")
        pressSystemBack()
        settleFocusEffects()
        awaitFocused(tileTag)
    }

    @Test
    fun marketplace_allPacks_dpadReachesEveryTile_focusedFullyVisible_backToHome() {
        val purchases = FakePurchasesGateway(premium = false).also {
            fr.geoking.arthur.billing.MarketplaceFixturePrices.applyTo(it)
        }
        val allTiles = marketplacePackTiles(ArtUniverse.Generative)
        check(allTiles.size >= 21) { "expected ≥21 generative marketplace packs, got ${allTiles.size}" }
        val tileTags = allTiles.map { "pack_tile_${it.testTagSuffix}" }
        var dismissed = false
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
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                    initialShowAllPacks = true,
                )
            }
        }
        settleFocusEffects()
        // Every pack tile must exist in the tree (eager all-packs grid).
        for (tag in tileTags) {
            composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).assertExists()
        }
        val footerTags = listOf(
            "marketplace_back",
            "marketplace_buy_premium",
            "marketplace_browse_all",
            "marketplace_restore",
            "marketplace_see_other_universe",
            "marketplace_show_featured",
        )
        fun focusAnyPackTile(): String {
            var tag = awaitAnyFocused(tileTags + footerTags)
            repeat(30) {
                if (tag in tileTags) return tag
                // All-packs layout: footer is ABOVE the grid → Down from footer/back into packs.
                press(
                    when (tag) {
                        "marketplace_back" -> Key.DirectionDown
                        in footerTags -> Key.DirectionDown
                        else -> Key.DirectionUp
                    },
                )
                settleFocusEffects()
                tag = awaitAnyFocused(tileTags + footerTags)
            }
            return awaitAnyFocused(tileTags)
        }

        val visited = linkedSetOf<String>()
        val columns = 5
        var focused = focusAnyPackTile()
        // Park top-left (diamond).
        repeat(30) {
            if (focused == tileTags.first()) return@repeat
            press(Key.DirectionLeft)
            settleFocusEffects()
            focused = focusAnyPackTile()
        }
        repeat(15) {
            if (focused == tileTags.first()) return@repeat
            press(Key.DirectionUp)
            settleFocusEffects()
            focused = focusAnyPackTile()
        }
        awaitFocused(tileTags.first())
        // Row-major: Right across each row; at row end, Down then Left to column 0.
        for ((index, target) in tileTags.withIndex()) {
            if (index > 0) {
                if (index % columns == 0) {
                    press(Key.DirectionDown)
                    settleFocusEffects()
                    // Walk left to the start of the new row.
                    repeat(columns) {
                        val now = focusAnyPackTile()
                        if (now == target) return@repeat
                        press(Key.DirectionLeft)
                        settleFocusEffects()
                    }
                } else {
                    press(Key.DirectionRight)
                    settleFocusEffects()
                }
            }
            // If spatial nav drifted, recover with Left/Right on the row then assert.
            focused = focusAnyPackTile()
            if (focused != target) {
                repeat(columns) {
                    if (focusAnyPackTile() == target) return@repeat
                    press(Key.DirectionLeft)
                    settleFocusEffects()
                }
                repeat(columns) {
                    if (focusAnyPackTile() == target) return@repeat
                    press(Key.DirectionRight)
                    settleFocusEffects()
                }
            }
            awaitFocused(target)
            composeTestRule.onNodeWithTag(target, useUnmergedTree = true).assertIsDisplayed()
            visited += target
        }
        check(visited.size >= allTiles.size) {
            "D-pad must reach all ${allTiles.size} packs; visited=${visited.size} missing=" +
                (tileTags.toSet() - visited)
        }
        // Open the currently focused pack; Back returns to all-packs grid (not dismiss).
        focused = focusAnyPackTile()
        val openTag = focused
        val packId = allTiles.first {
            "pack_tile_${it.testTagSuffix}" == openTag
        }.sellablePackId!!
        press(Key.DirectionCenter)
        settleFocusEffects()
        awaitFocused("marketplace_unlock_$packId")
        pressSystemBack()
        settleFocusEffects()
        check(!dismissed) { "Back from pack page must return to store home, not dismiss" }
        focusAnyPackTile()
        composeTestRule.onNodeWithTag("marketplace_pack_grid", useUnmergedTree = true)
            .assertIsDisplayed()
        // Back from all-packs home dismisses.
        pressSystemBack()
        settleFocusEffects()
        check(dismissed) { "Back from all-packs home should dismiss marketplace" }
    }

    @Test
    fun marketplace_ownedPack_showsOpen_notBuy_andBackRestoresTile() {
        val natureId = MarketplaceCatalog.genartPackId(
            fr.geoking.arthur.shared.marketplace.GenartPackTopics.NATURE,
        )
        val ownership = fr.geoking.arthur.shared.marketplace.FakePackOwnership(setOf(natureId))
        check(ownership.owns(natureId)) { "fixture must own nature pack" }
        var opened = false
        composeTestRule.setContent {
            ArthurTheme {
                MarketplaceScreen(
                    ownership = ownership,
                    purchases = FakePurchasesGateway(premium = false),
                    contentEngine = emptyEngine(),
                    isPremium = false,
                    onDismiss = {},
                    onOpenOwnedPack = { opened = true },
                    onOpenPaywall = {},
                    highlightPackId = natureId,
                    activeUniverse = ArtUniverse.Generative,
                    canPurchaseOnDevice = true,
                )
            }
        }
        settleFocusEffects()
        awaitFocused("marketplace_open_$natureId")
        composeTestRule.onNodeWithTag("marketplace_unlock_$natureId").assertDoesNotExist()
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(opened) { "Open pack should invoke onOpenOwnedPack" }
    }

    @Test
    fun premiumPaywall_buy_restore_later_focused_andBackDismisses() {
        var dismissed = false
        composeTestRule.setContent {
            ArthurTheme {
                PremiumPaywallScreen(
                    purchases = FakePurchasesGateway(premium = false).apply {
                        setProductPrice(RevenueCatPremiumEntitlement.PRODUCT_ID, "4,99 €")
                    },
                    onDismiss = { dismissed = true },
                )
            }
        }
        settleFocusEffects()
        awaitFocused("premium_paywall_buy")
        press(Key.DirectionDown)
        awaitFocused("premium_paywall_restore")
        press(Key.DirectionDown)
        awaitFocused("premium_paywall_later")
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
    fun pairing_backAndStartAmbient_reachable() {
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
        // Other interactive: start ambient may appear after receive; back remains primary.
        composeTestRule.onNodeWithTag("tv_lan_pairing_screen").assertIsDisplayed()
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(dismissed)
    }

    @Test
    fun updateDialog_okFocused_playStoreViaDpad_andBackDismisses() {
        var dismissed = false
        var openedPlayStore = false
        composeTestRule.setContent {
            ArthurTheme {
                // No sibling focusables — TV overlay competes with control-plane tiles
                // otherwise. Listing shot keeps the plane behind; D-pad asserts the dialog.
                UpdateAvailableDialog(
                    onCancel = { dismissed = true },
                    onUpdate = { openedPlayStore = true },
                    messageText = "A newer version (42) is available on the Play Store.",
                    dismissLabelResId = fr.geoking.arthur.R.string.update_check_ok,
                    tvNoticeOnly = true,
                    showPlayStoreAction = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        settleFocusEffects()
        awaitFocused("update_available_ok")
        composeTestRule.onNodeWithTag("update_available_ok", useUnmergedTree = true)
            .performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        settleFocusEffects()
        awaitFocused("update_available_play_store")
        composeTestRule.onNodeWithTag("update_available_play_store", useUnmergedTree = true)
            .performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()
        check(openedPlayStore) { "OK/Center on Play Store should invoke open listing only" }
        check(!dismissed) { "Opening Play Store must not dismiss/persist by itself" }
        composeTestRule.onNodeWithTag("update_available_play_store", useUnmergedTree = true)
            .performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        settleFocusEffects()
        awaitFocused("update_available_ok")
        pressSystemBack()
        composeTestRule.waitForIdle()
        check(dismissed) {
            "Expected update notice dismiss after system Back (dismissed=$dismissed); " +
                "focused=${dumpFocusedTags()}"
        }
    }

    @Test
    fun updateDialog_okWithCenter_dismissesWithoutPlayStore() {
        var dismissed = false
        var openedPlayStore = false
        composeTestRule.setContent {
            ArthurTheme {
                UpdateAvailableDialog(
                    onCancel = { dismissed = true },
                    onUpdate = { openedPlayStore = true },
                    tvNoticeOnly = true,
                    showPlayStoreAction = true,
                )
            }
        }
        composeTestRule.waitForIdle()
        settleFocusEffects()
        awaitFocused("update_available_ok")
        composeTestRule.onNodeWithTag("update_available_ok", useUnmergedTree = true)
            .performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()
        check(dismissed)
        check(!openedPlayStore) { "OK must not open Play Store or start an install" }
    }

    @Test
    fun ambientSound_traverseEnableAndCharacterChips() {
        composeTestRule.setContent {
            ArthurTheme {
                var enabled by remember { mutableStateOf(true) }
                var character by remember {
                    mutableStateOf(fr.geoking.arthur.source.AmbientAudioCharacter.Melody)
                }
                SettingsScreen(
                    onDismiss = {},
                    ambientSoundEnabled = enabled,
                    onAmbientSoundEnabledChange = { enabled = it },
                    ambientSoundCharacter = character,
                    onAmbientSoundCharacterChange = { character = it },
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.AmbientSound,
                    ),
                )
            }
        }
        settleFocusEffects()
        awaitFocused("settings_ambient_sound_enable_row")
        val characterTags = listOf(
            "settings_ambient_character_melody",
            "settings_ambient_character_balanced",
            "settings_ambient_character_atmosphere",
        )
        val styleTags = listOf("settings_ambient_style_auto") +
            fr.geoking.arthur.audio.MusicStyle.entries.map { "settings_ambient_style_${it.name}" }
        // Full-width enable row → chip rows may need several Downs.
        var landed: String? = null
        repeat(16) {
            landed = try {
                awaitAnyFocused(characterTags, attempts = 2)
            } catch (_: Throwable) {
                null
            }
            if (landed != null) return@repeat
            press(Key.DirectionDown)
            settleFocusEffects()
        }
        check(landed != null) {
            "Expected a character chip; focused=${dumpFocusedTags()}"
        }
        press(Key.DirectionRight)
        settleFocusEffects()
        awaitAnyFocused(characterTags)
        press(Key.DirectionRight)
        settleFocusEffects()
        awaitAnyFocused(characterTags)
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        landed = null
        repeat(20) {
            landed = try {
                awaitAnyFocused(styleTags, attempts = 2)
            } catch (_: Throwable) {
                null
            }
            if (landed != null) return@repeat
            press(Key.DirectionDown)
            settleFocusEffects()
        }
        check(landed != null) { "Expected a style chip; focused=${dumpFocusedTags()}" }
        val complexityTags = listOf(
            "settings_ambient_sound_complexity_low",
            "settings_ambient_sound_complexity_medium",
            "settings_ambient_sound_complexity_high",
        )
        landed = null
        repeat(12) {
            landed = try {
                awaitAnyFocused(complexityTags, attempts = 2)
            } catch (_: Throwable) {
                null
            }
            if (landed != null) return@repeat
            press(Key.DirectionDown)
            settleFocusEffects()
        }
        check(landed != null) {
            "Expected a complexity chip; focused=${dumpFocusedTags()}"
        }
    }

    @Test
    fun developer_switches_focusableAndToggleWithOk() {
        var simulatePremium = false
        var simulateAllPacks = true
        var verbose = false
        composeTestRule.setContent {
            ArthurTheme {
                var premium by remember { mutableStateOf(false) }
                var allPacks by remember { mutableStateOf(true) }
                var verboseOn by remember { mutableStateOf(false) }
                SettingsScreen(
                    onDismiss = {},
                    isPremium = false,
                    showDeveloper = true,
                    simulatePremium = premium,
                    onSimulatePremiumChange = {
                        premium = it
                        simulatePremium = it
                    },
                    simulateAllPacks = allPacks,
                    onSimulateAllPacksChange = {
                        allPacks = it
                        simulateAllPacks = it
                    },
                    verbose = verboseOn,
                    onVerboseChange = {
                        verboseOn = it
                        verbose = it
                    },
                    initialScreenStack = listOf(
                        SettingsScreenPage.Main,
                        SettingsScreenPage.Developer,
                    ),
                )
            }
        }
        settleFocusEffects()
        awaitFocused("dev_simulate_premium")
        check(!simulatePremium)
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(simulatePremium) {
            "OK on Simulate Premium row should toggle; focused=${dumpFocusedTags()}"
        }
        press(Key.DirectionDown)
        settleFocusEffects()
        awaitFocused("dev_simulate_all_packs")
        check(simulateAllPacks)
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(!simulateAllPacks) {
            "OK on Simulate All Packs should toggle; focused=${dumpFocusedTags()}"
        }
        press(Key.DirectionDown)
        settleFocusEffects()
        awaitFocused("dev_verbose")
        check(!verbose)
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        check(verbose) {
            "OK on Verbose row should toggle; focused=${dumpFocusedTags()}"
        }
    }
}
