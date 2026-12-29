package fr.geoking.arthur.ui.screens

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.geoking.arthur.FeatureFlag
import fr.geoking.arthur.R
import fr.geoking.arthur.billing.PurchaseResult
import fr.geoking.arthur.billing.PurchasesGateway
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.shared.marketplace.SellablePack
import fr.geoking.arthur.ui.components.AudioPackTopic
import fr.geoking.arthur.ui.components.GenartTopic
import fr.geoking.arthur.ui.components.PackCovers
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackGrid
import fr.geoking.arthur.ui.components.PackGridVisibleRowsTvBrowseAll
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.components.PackTile
import fr.geoking.arthur.ui.components.isFocused
import fr.geoking.arthur.ui.components.observeTvFocus
import fr.geoking.arthur.ui.components.rememberTvFocusState
import fr.geoking.arthur.ui.components.tvFocusHighlight
import kotlinx.coroutines.launch

/**
 * Boutique: packs first, Premium distinct, restore discreet. Phone + TV only.
 *
 * Pack page always explains what you buy (name, blurb, real count, still collage).
 * Owned packs show status + Open — never a Buy button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    ownership: PackOwnership,
    purchases: PurchasesGateway,
    contentEngine: ContentEngine,
    isPremium: Boolean,
    onDismiss: () -> Unit,
    onOpenOwnedPack: (PackSelection) -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
    highlightPackId: String? = null,
    canPurchaseOnDevice: Boolean = true,
    activeUniverse: ArtUniverse = ArtUniverse.Gallery,
    onUniverseChange: ((ArtUniverse) -> Unit)? = null,
    /** When true, home opens on the full pack list (screenshot / deep-link helper). */
    initialShowAllPacks: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    val isTelevision = LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_TELEVISION
    val entitlements by purchases.activeEntitlementIds.collectAsState()
    val prices by purchases.productPrices.collectAsState()
    var browsingPackId by remember(highlightPackId) {
        mutableStateOf(highlightPackId)
    }
    var busy by remember { mutableStateOf(false) }
    var restoreBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    // Deep-link / highlight opens full catalog so the pack is reachable after Back.
    var showAllPacks by remember(highlightPackId, initialShowAllPacks) {
        mutableStateOf(initialShowAllPacks || !highlightPackId.isNullOrBlank())
    }
    val pendingMessage = stringResource(R.string.purchase_payment_pending)
    val restoreOk = stringResource(R.string.account_restore_success)
    val ownedLabel = stringResource(R.string.marketplace_owned)
    val billingUnavailable = stringResource(R.string.marketplace_billing_unavailable)
    val purchaseFailed = stringResource(R.string.marketplace_purchase_failed)
    val allTiles = remember(activeUniverse) { marketplacePackTiles(activeUniverse) }
    val featuredTiles = remember(allTiles) { marketplaceFeaturedTiles(allTiles) }
    val tiles = if (showAllPacks) allTiles else featuredTiles
    val browsingTile = allTiles.firstOrNull { it.sellablePackId == browsingPackId }
        ?: marketplacePackTiles(null).firstOrNull { it.sellablePackId == browsingPackId }
    val browsingPack = browsingPackId?.let { MarketplaceCatalog.byId(it) }
    val otherUniverse = when (activeUniverse) {
        ArtUniverse.Gallery -> ArtUniverse.Generative
        ArtUniverse.Generative -> ArtUniverse.Gallery
    }
    val seeOtherLabelRes = when (otherUniverse) {
        ArtUniverse.Gallery -> R.string.universe_marketplace_see_other_gallery
        ArtUniverse.Generative -> R.string.universe_marketplace_see_other_generative
    }
    val firstTileFocus = remember { FocusRequester() }
    val returnPackFocus = remember { FocusRequester() }
    val buyFocus = remember { FocusRequester() }
    val primaryFocus = remember { FocusRequester() }
    val hPad = if (isTelevision) 48.dp else 16.dp

    @Suppress("UNUSED_VARIABLE")
    val entitlementRevision = entitlements
    // Silence unused ContentEngine until Ambient open needs it (API kept for callers).
    @Suppress("UNUSED_VARIABLE")
    val engineRef = contentEngine

    var returnedFromPackBrowse by remember { mutableStateOf(false) }
    var returnFocusPackId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        purchases.refresh()
    }

    LaunchedEffect(browsingPackId, isTelevision, returnFocusPackId) {
        if (!isTelevision) return@LaunchedEffect
        when {
            browsingPack != null -> {
                returnedFromPackBrowse = true
                returnFocusPackId = browsingPack.id
                repeat(12) {
                    if (runCatching { buyFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                    kotlinx.coroutines.delay(40)
                }
            }
            returnedFromPackBrowse -> {
                kotlinx.coroutines.delay(48)
                repeat(12) {
                    val ok = runCatching { returnPackFocus.requestFocus() }.getOrDefault(false)
                    if (ok) return@LaunchedEffect
                    kotlinx.coroutines.delay(40)
                }
                runCatching { firstTileFocus.requestFocus() }
            }
            else -> {
                // Packs first: retry until the grid tile exists (TopAppBar can win the race).
                repeat(16) {
                    if (runCatching { firstTileFocus.requestFocus() }.getOrDefault(false)) {
                        return@LaunchedEffect
                    }
                    kotlinx.coroutines.delay(40)
                }
            }
        }
    }

    fun navigateBack() {
        if (browsingPackId != null) {
            browsingPackId = null
            error = null
        } else {
            onDismiss()
        }
    }

    BackHandler(onBack = ::navigateBack)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("marketplace_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (browsingPack != null) {
                            marketplacePackTitle(browsingPack)
                        } else {
                            stringResource(R.string.marketplace_title)
                        },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = ::navigateBack,
                        modifier = Modifier.testTag("marketplace_back"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (browsingPack != null && browsingTile != null) {
            MarketplacePackPreview(
                pack = browsingPack,
                ownership = ownership,
                price = prices[browsingPack.productId],
                busy = busy,
                error = error,
                canPurchaseOnDevice = canPurchaseOnDevice,
                isTelevision = isTelevision,
                hPad = hPad,
                actionFocus = buyFocus,
                onBuy = {
                    val host = activity
                    if (host == null) {
                        error = billingUnavailable
                        return@MarketplacePackPreview
                    }
                    busy = true
                    error = null
                    scope.launch {
                        when (
                            val result = purchases.purchaseProduct(
                                host,
                                browsingPack.productId,
                            )
                        ) {
                            PurchaseResult.Success -> {
                                busy = false
                                if (browsingPack.id != MarketplaceCatalog.DIAMOND_ID) {
                                    onOpenOwnedPack(browsingTile.selection)
                                } else {
                                    browsingPackId = null
                                }
                            }
                            PurchaseResult.Cancelled -> busy = false
                            PurchaseResult.Pending -> {
                                error = pendingMessage
                                busy = false
                            }
                            is PurchaseResult.Error -> {
                                error = result.message.ifBlank { purchaseFailed }
                                busy = false
                            }
                        }
                    }
                },
                onOpenOwned = {
                    if (browsingPack.id != MarketplaceCatalog.DIAMOND_ID) {
                        onOpenOwnedPack(browsingTile.selection)
                    } else {
                        browsingPackId = null
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Text(
                    text = stringResource(
                        if (showAllPacks) {
                            R.string.marketplace_browse_all
                        } else {
                            R.string.marketplace_featured
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = hPad, vertical = 4.dp)
                        .testTag("marketplace_featured_label"),
                )
                // All-packs: footer ABOVE the grid so D-pad Down walks every row instead of
                // jumping to Premium/Restore after the first row. Featured keeps grid→footer.
                @Composable
                fun StoreFooter() {
                    MarketplaceCompactFooter(
                        isPremium = isPremium,
                        restoreBusy = restoreBusy,
                        message = message,
                        canPurchaseOnDevice = canPurchaseOnDevice,
                        showBrowseToggle = allTiles.size > featuredTiles.size,
                        showAllPacks = showAllPacks,
                        seeOtherLabelRes = if (onUniverseChange != null) seeOtherLabelRes else null,
                        isTelevision = isTelevision,
                        hPad = hPad,
                        premiumFocus = primaryFocus,
                        onOpenPaywall = onOpenPaywall,
                        onToggleBrowse = { showAllPacks = !showAllPacks },
                        onSeeOther = onUniverseChange?.let { change -> { change(otherUniverse) } },
                        onRestore = {
                            restoreBusy = true
                            message = null
                            scope.launch {
                                when (val result = purchases.restorePurchases()) {
                                    PurchaseResult.Success -> {
                                        message = restoreOk
                                        restoreBusy = false
                                    }
                                    PurchaseResult.Cancelled -> restoreBusy = false
                                    PurchaseResult.Pending -> {
                                        message = pendingMessage
                                        restoreBusy = false
                                    }
                                    is PurchaseResult.Error -> {
                                        message = result.message
                                        restoreBusy = false
                                    }
                                }
                            }
                        },
                    )
                }
                if (showAllPacks) {
                    StoreFooter()
                }
                PackGrid(
                    tiles = tiles,
                    selected = null,
                    onTileClick = { tile ->
                        val packId = tile.sellablePackId ?: return@PackGrid
                        error = null
                        browsingPackId = packId
                    },
                    isLocked = { it.isLocked(ownership) },
                    tileStatusSubtitle = { tile ->
                        val id = tile.sellablePackId
                        when {
                            id == null -> null
                            ownership.owns(id) -> ownedLabel
                            else -> prices[MarketplaceCatalog.byId(id)?.productId]
                        }
                    },
                    modifier = Modifier
                        .then(
                            if (isTelevision && !showAllPacks) {
                                // Featured: compact single row so Premium + actions fit 960×540.
                                Modifier.heightIn(min = 180.dp, max = 250.dp)
                            } else {
                                // All packs (TV + phone): fill remaining height so several rows
                                // scroll with D-pad / touch.
                                Modifier.weight(1f)
                            },
                        )
                        .testTag("marketplace_pack_grid"),
                    contentPadding = PaddingValues(
                        horizontal = hPad,
                        vertical = if (isTelevision) {
                            if (showAllPacks) 2.dp else 8.dp
                        } else {
                            8.dp
                        },
                    ),
                    firstTileFocusRequester = firstTileFocus,
                    focusSellablePackId = returnFocusPackId,
                    focusSellablePackRequester = returnPackFocus,
                    selectOnFocus = isTelevision,
                    visibleRowsOverride = if (isTelevision && showAllPacks) {
                        PackGridVisibleRowsTvBrowseAll
                    } else {
                        null
                    },
                    wrapTitlesAtSpaces = !isTelevision,
                )
                if (!showAllPacks) {
                    StoreFooter()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketplaceCompactFooter(
    isPremium: Boolean,
    restoreBusy: Boolean,
    message: String?,
    canPurchaseOnDevice: Boolean,
    showBrowseToggle: Boolean,
    showAllPacks: Boolean,
    @androidx.annotation.StringRes seeOtherLabelRes: Int?,
    isTelevision: Boolean,
    hPad: Dp,
    premiumFocus: FocusRequester,
    onOpenPaywall: () -> Unit,
    onToggleBrowse: () -> Unit,
    onSeeOther: (() -> Unit)?,
    onRestore: () -> Unit,
) {
    val premiumFocusState = rememberTvFocusState()
    val premiumFocused = premiumFocusState.isFocused()
    val restoreFocusState = rememberTvFocusState()
    val restoreFocused = restoreFocusState.isFocused()
    val browseFocusState = rememberTvFocusState()
    val browseFocused = browseFocusState.isFocused()
    val otherFocusState = rememberTvFocusState()
    val otherFocused = otherFocusState.isFocused()
    // Phone all-packs: tighter footer so the grid keeps most of the height.
    val footerVPad = when {
        isTelevision -> 4.dp
        showAllPacks -> 4.dp
        else -> 8.dp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = footerVPad),
        verticalArrangement = Arrangement.spacedBy(if (isTelevision || showAllPacks) 2.dp else 8.dp),
    ) {
        if (!canPurchaseOnDevice) {
            Text(
                text = stringResource(R.string.marketplace_buy_on_phone),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (isPremium) {
                stringResource(R.string.premium_active)
            } else {
                stringResource(R.string.marketplace_premium_line)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("marketplace_premium_card"),
            maxLines = if (isTelevision) 1 else 2,
        )
        // TV: one action row (fits 960×540). Phone: wrap so long FR restore is never clipped.
        val footerModifier = Modifier
            .fillMaxWidth()
            .testTag("marketplace_footer_actions")
        @Composable
        fun FooterActions() {
            if (!isPremium) {
                OutlinedButton(
                    onClick = onOpenPaywall,
                    interactionSource = premiumFocusState.interactionSource,
                    modifier = Modifier
                        .widthIn(max = 140.dp)
                        .focusRequester(premiumFocus)
                        .observeTvFocus(premiumFocusState)
                        .tvFocusHighlight(
                            focused = premiumFocused,
                            shape = RoundedCornerShape(24.dp),
                            enableScale = false,
                        )
                        .testTag("marketplace_buy_premium"),
                ) {
                    Text(
                        stringResource(R.string.marketplace_see_premium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (showBrowseToggle) {
                TextButton(
                    onClick = onToggleBrowse,
                    interactionSource = browseFocusState.interactionSource,
                    modifier = Modifier
                        .observeTvFocus(browseFocusState)
                        .tvFocusHighlight(
                            focused = browseFocused,
                            shape = RoundedCornerShape(8.dp),
                            enableScale = false,
                        )
                        .testTag("marketplace_browse_all"),
                ) {
                    Text(
                        stringResource(
                            if (showAllPacks) {
                                R.string.marketplace_show_featured
                            } else {
                                R.string.marketplace_browse_all
                            },
                        ),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (onSeeOther != null && seeOtherLabelRes != null) {
                TextButton(
                    onClick = onSeeOther,
                    interactionSource = otherFocusState.interactionSource,
                    modifier = Modifier
                        .observeTvFocus(otherFocusState)
                        .tvFocusHighlight(
                            focused = otherFocused,
                            shape = RoundedCornerShape(8.dp),
                            enableScale = false,
                        )
                        .testTag("marketplace_see_other_universe"),
                ) {
                    Text(stringResource(seeOtherLabelRes), maxLines = 1, softWrap = false)
                }
            }
            TextButton(
                onClick = onRestore,
                enabled = !restoreBusy,
                interactionSource = restoreFocusState.interactionSource,
                modifier = Modifier
                    .observeTvFocus(restoreFocusState)
                    .tvFocusHighlight(
                        focused = restoreFocused,
                        shape = RoundedCornerShape(8.dp),
                        enableScale = false,
                    )
                    .testTag("marketplace_restore"),
            ) {
                if (restoreBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        stringResource(R.string.action_restore_purchases),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (isTelevision) {
            Row(
                modifier = footerModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) { FooterActions() }
        } else {
            // Wrap actions horizontally so the pack grid keeps more room (esp. all-packs).
            FlowRow(
                modifier = footerModifier,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) { FooterActions() }
        }
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("marketplace_message"),
            )
        }
    }
}

@Composable
private fun MarketplacePackPreview(
    pack: SellablePack,
    ownership: PackOwnership,
    price: String?,
    busy: Boolean,
    error: String?,
    canPurchaseOnDevice: Boolean,
    isTelevision: Boolean,
    hPad: Dp,
    actionFocus: FocusRequester,
    onBuy: () -> Unit,
    onOpenOwned: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owned = ownership.owns(pack.id)
    val info = remember(pack.id) { packMarketplaceInfo(pack) }
    val actionFocusState = rememberTvFocusState()
    val actionFocused = actionFocusState.isFocused()
    val countLabel = info.itemCount?.let { count ->
        info.itemCountLabelRes?.let { res -> stringResource(res, count) }
    }

    @Composable
    fun PackCopyAndAction() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(info.titleRes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("marketplace_pack_${pack.id}"),
            )
            Text(
                text = stringResource(info.blurbRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (info.previewKind == PackPreviewKind.UnlockVisual) {
                Text(
                    text = stringResource(R.string.marketplace_unlock_visual_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("marketplace_unlock_hint"),
                )
            }
            if (countLabel != null) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("marketplace_pack_count"),
                )
            }
            Text(
                text = if (owned) {
                    stringResource(R.string.marketplace_owned)
                } else {
                    stringResource(R.string.marketplace_one_time)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!canPurchaseOnDevice && !owned) {
                Text(
                    text = stringResource(R.string.marketplace_buy_on_phone),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("marketplace_error"),
                )
            }
            when {
                owned -> {
                    Button(
                        onClick = onOpenOwned,
                        interactionSource = actionFocusState.interactionSource,
                        modifier = Modifier
                            .widthIn(max = if (isTelevision) 280.dp else Dp.Unspecified)
                            .then(if (isTelevision) Modifier.focusRequester(actionFocus) else Modifier)
                            .observeTvFocus(actionFocusState)
                            .tvFocusHighlight(
                                focused = actionFocused,
                                shape = RoundedCornerShape(24.dp),
                                enableScale = false,
                            )
                            .testTag("marketplace_open_${pack.id}"),
                    ) {
                        Text(stringResource(R.string.marketplace_open_pack))
                    }
                }
                canPurchaseOnDevice -> {
                    Button(
                        onClick = onBuy,
                        enabled = !busy,
                        interactionSource = actionFocusState.interactionSource,
                        modifier = Modifier
                            .widthIn(max = if (isTelevision) 280.dp else Dp.Unspecified)
                            .then(if (isTelevision) Modifier.focusRequester(actionFocus) else Modifier)
                            .observeTvFocus(actionFocusState)
                            .tvFocusHighlight(
                                focused = actionFocused,
                                shape = RoundedCornerShape(24.dp),
                                enableScale = false,
                            )
                            .testTag("marketplace_unlock_${pack.id}"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(
                                if (price != null) {
                                    stringResource(R.string.marketplace_buy_priced, price)
                                } else {
                                    stringResource(R.string.marketplace_price_unavailable)
                                },
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = stringResource(R.string.marketplace_billing_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (isTelevision) {
        // Side-by-side so the collage stays on-screen when Buy/Open is focused (no scroll jump).
        Row(
            modifier = modifier.padding(horizontal = hPad, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PackPreviewCollage(
                drawables = info.previewDrawables,
                kind = info.previewKind,
                contentDescription = stringResource(info.titleRes),
                modifier = Modifier
                    .weight(1.1f)
                    .widthIn(max = 480.dp)
                    .testTag("marketplace_preview_grid"),
            )
            Column(modifier = Modifier.weight(1f)) {
                PackCopyAndAction()
            }
        }
    } else {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPad, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PackPreviewCollage(
                drawables = info.previewDrawables,
                kind = info.previewKind,
                contentDescription = stringResource(info.titleRes),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marketplace_preview_grid"),
            )
            PackCopyAndAction()
        }
    }
}

@Composable
private fun PackPreviewCollage(
    drawables: List<Int>,
    kind: PackPreviewKind,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    when {
        drawables.isEmpty() -> Unit
        kind == PackPreviewKind.UnlockVisual || drawables.size == 1 -> {
            Image(
                painter = painterResource(drawables[0]),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .aspectRatio(16f / 9f)
                    .clip(shape)
                    .testTag("marketplace_preview_unlock"),
            )
        }
        drawables.size == 2 -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                drawables.forEach { res ->
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(shape),
                    )
                }
            }
        }
        drawables.size == 3 -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    drawables.take(2).forEach { res ->
                        Image(
                            painter = painterResource(res),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(shape),
                        )
                    }
                }
                Image(
                    painter = painterResource(drawables[2]),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .aspectRatio(1f)
                        .clip(shape)
                        .align(Alignment.CenterHorizontally),
                )
            }
        }
        else -> {
            val cells = drawables.take(4)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                cells.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { res ->
                            Image(
                                painter = painterResource(res),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(shape),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Home vitrine: Diamond first, then curated featured packs present in [allTiles].
 */
internal fun marketplaceFeaturedTiles(allTiles: List<PackTile>): List<PackTile> {
    val byId = allTiles.associateBy { it.sellablePackId }
    val orderedIds = listOf(MarketplaceCatalog.DIAMOND_ID) +
        MarketplaceCatalog.featuredContentPackIds()
    val featured = orderedIds.mapNotNull { byId[it] }
    return featured.ifEmpty {
        allTiles.filter { it.sellablePackId == MarketplaceCatalog.DIAMOND_ID }
            .ifEmpty { allTiles.take(1) }
    }
}

/**
 * Marketplace tiles for [universe]. Diamond is always included.
 * Personal photos only in Gallery (when enabled). Genart packs only in Generative.
 * Audio packs omitted while [FeatureFlag.musicEnabled] is false.
 * Pass null to list every visible pack (preview deep-link lookup).
 *
 * Personal Photos stays gated by [FeatureFlag.personalPhotosEnabled] (deferred SKU).
 * Subscriptions are not offered — all products remain one-time IAPs.
 */
internal fun marketplacePackTiles(universe: ArtUniverse? = null): List<PackTile> =
    MarketplaceCatalog.all()
        .filter { pack ->
            when {
                pack.id == MarketplaceCatalog.DIAMOND_ID -> true
                pack.id == MarketplaceCatalog.PERSONAL_PHOTOS_ID ->
                    FeatureFlag.personalPhotosEnabled &&
                        (universe == null || universe == ArtUniverse.Gallery)
                pack.genartTopicSuffix != null ->
                    universe == null || universe == ArtUniverse.Generative
                pack.audioPackSuffix != null ->
                    FeatureFlag.musicEnabled && universe == null
                else -> universe == null
            }
        }
        .map { pack ->
            when {
                pack.id == MarketplaceCatalog.DIAMOND_ID -> PackTile(
                    id = "market_${pack.id}",
                    titleRes = R.string.pack_diamond,
                    coverRes = R.drawable.pack_diamond,
                    selection = PackSelection(PackFamily.Museum),
                    testTagSuffix = "market_${pack.id}",
                    sellablePackId = pack.id,
                )
                pack.id == MarketplaceCatalog.PERSONAL_PHOTOS_ID -> PackTile(
                    id = "market_${pack.id}",
                    titleRes = R.string.pack_personal,
                    coverRes = R.drawable.pack_photo,
                    selection = PackSelection(PackFamily.Personal),
                    testTagSuffix = "market_${pack.id}",
                    sellablePackId = pack.id,
                )
                pack.genartTopicSuffix != null -> {
                    val topic = GenartTopic.entries.firstOrNull {
                        it.testTagSuffix == pack.genartTopicSuffix
                    } ?: GenartTopic.Nature
                    PackTile(
                        id = "market_${pack.id}",
                        titleRes = topic.labelRes,
                        coverRes = PackCovers.genart(topic),
                        selection = PackSelection(PackFamily.Genart, topic.testTagSuffix),
                        testTagSuffix = "market_${pack.id}",
                        sellablePackId = pack.id,
                    )
                }
                pack.audioPackSuffix != null -> {
                    val topic = AudioPackTopic.entries.firstOrNull {
                        it.packSuffix == pack.audioPackSuffix
                    } ?: AudioPackTopic.HearthWeather
                    val family = when {
                        topic == AudioPackTopic.DownloadedMusic -> PackFamily.DownloadedMusic
                        topic.isNeuralDedicated -> PackFamily.Neural
                        else -> PackFamily.Sound
                    }
                    PackTile(
                        id = "market_${pack.id}",
                        titleRes = topic.labelRes,
                        coverRes = PackCovers.audio(topic),
                        selection = PackSelection(family, topic.testTagSuffix),
                        testTagSuffix = "market_${pack.id}",
                        sellablePackId = pack.id,
                    )
                }
                else -> PackTile(
                    id = "market_${pack.id}",
                    titleRes = R.string.marketplace_title,
                    coverRes = R.drawable.pack_random,
                    selection = PackSelection(PackFamily.Museum),
                    testTagSuffix = "market_${pack.id}",
                    sellablePackId = pack.id,
                )
            }
        }

@Composable
internal fun marketplacePackTitle(pack: SellablePack): String =
    stringResource(packMarketplaceInfo(pack).titleRes)
