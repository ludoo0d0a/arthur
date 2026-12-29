package fr.geoking.arthur.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import fr.geoking.arthur.R
import kotlin.math.max

private val PackCoverShape = RoundedCornerShape(8.dp)
private val PackGridHSpacing = 12.dp
private val PackGridVSpacing = 16.dp
/** Space reserved under each cover for the 1–2 line title. */
private val PackTileLabelReserve = 56.dp
private val PackCoverMinSize = 72.dp
/** TV covers stay compact so title under the art stays in the first viewport. */
private val PackCoverMaxSizeTv = 120.dp
/** Target first viewport: at least two rows of tiles are visible (phone). */
private const val PackGridVisibleRows = 2
/** TV featured / home: one full row with labels must fit. */
private const val PackGridVisibleRowsTv = 1
/**
 * TV “all packs”: size for two rows, then shrink covers slightly so a third row peeks
 * and scroll is obvious at 960×540.
 */
internal const val PackGridVisibleRowsTvBrowseAll = 2
/** Cover shrink so browse-all shows ~2.4 rows (peek of the next). */
private const val PackGridBrowseAllPeekScale = 0.82f
private const val PackGridMinColumns = 3

/**
 * Column count and cover cap so phone landscape / TV keep roughly a 2×3 (or denser)
 * pack grid on screen, using [WindowSizeClass] breakpoints + available container size.
 */
internal data class PackGridLayout(
    val columns: Int,
    val maxCoverSize: Dp,
)

internal fun packGridLayout(
    maxWidth: Dp,
    maxHeight: Dp,
    windowSizeClass: WindowSizeClass,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    columnsOverride: Int? = null,
    visibleRows: Int = PackGridVisibleRows,
): PackGridLayout {
    val availableWidth = (maxWidth - horizontalPadding).coerceAtLeast(PackCoverMinSize)
    val availableHeight = (maxHeight - verticalPadding).coerceAtLeast(PackCoverMinSize)
    val rows = visibleRows.coerceAtLeast(1)

    // Prefer width breakpoints (Material adaptive guidance) over device type checks.
    val widthClassColumns = when {
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> 4
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> 3
        else -> PackGridMinColumns
    }

    // Cap cover height so [visibleRows] fit in the first viewport (labels included).
    val heightBudgetCover = (
        availableHeight -
            PackGridVSpacing * (rows - 1) -
            PackTileLabelReserve * rows
        ) / rows
    val maxCoverFromHeight = heightBudgetCover.coerceAtLeast(PackCoverMinSize)

    val columnsForHeight = max(
        1,
        ((availableWidth + PackGridHSpacing) / (maxCoverFromHeight + PackGridHSpacing)).toInt(),
    )
    val columns = (columnsOverride ?: max(widthClassColumns, columnsForHeight))
        .coerceAtLeast(PackGridMinColumns)

    val cellWidth = (availableWidth - PackGridHSpacing * (columns - 1)) / columns
    var maxCoverSize = minOf(cellWidth, maxCoverFromHeight).coerceAtLeast(PackCoverMinSize)
    if (visibleRows == PackGridVisibleRowsTv) {
        maxCoverSize = minOf(maxCoverSize, PackCoverMaxSizeTv)
    }

    return PackGridLayout(
        columns = columns,
        maxCoverSize = maxCoverSize,
    )
}

@Composable
private fun PackSelectedPlayOverlay(
    visible: Boolean,
    testTagSuffix: String,
    loading: Boolean = false,
) {
    // File-level caller so AnimatedVisibility is not ColumnScope-bound.
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("pack_tile_loading_$testTagSuffix"),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_play_circle),
                    contentDescription = stringResource(R.string.start_ambient),
                    tint = Color.White,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("pack_tile_play_$testTagSuffix"),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PackCoverTile(
    tile: PackTile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    selectOnFocus: Boolean = false,
    onFocusSelect: (() -> Unit)? = null,
    maxCoverSize: Dp = Dp.Unspecified,
    locked: Boolean = false,
    loading: Boolean = false,
    /** Marketplace: price or "Owned" under the title. */
    statusSubtitle: String? = null,
    /** Phone marketplace: wrap at spaces (never mid-word); TV stays single-line. */
    wrapTitleAtSpaces: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val isTelevision = isTelevisionUi()
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    val currentOnFocusSelect by rememberUpdatedState(onFocusSelect)
    val tileLocked = locked
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(focused, tile.id) {
        if (selectOnFocus && focused) {
            currentOnFocusSelect?.invoke()
            bringIntoViewRequester.bringIntoView()
        }
    }

    // Phone: chrome follows tap selection. TV: dual-ring focus ≠ selected accent.
    val showPlay = if (selectOnFocus) focused else selected

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(TvFocusStyle.ClipSafePadding)
            .semantics { this.selected = selected || (selectOnFocus && focused) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            shape = PackCoverShape,
            // Border drawn via tvFocusHighlight so focus/selected stay distinct.
            border = null,
            tonalElevation = when {
                focused -> 6.dp
                selected -> 2.dp
                else -> 0.dp
            },
            interactionSource = focusState.interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    // Phone long-press (default screensaver). Skip on TV: combinedClickable
                    // stacks a second focusable on Surface(onClick) and breaks FocusRequester
                    // after navigating into a sub-pack grid (D-pad has no long-press anyway).
                    if (onLongClick != null && !isTelevision) {
                        Modifier.combinedClickable(
                            interactionSource = focusState.interactionSource,
                            indication = null,
                            onClick = onClick,
                            onLongClick = onLongClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (maxCoverSize != Dp.Unspecified) {
                        Modifier.widthIn(max = maxCoverSize)
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
                )
                .observeTvFocus(focusState)
                .tvFocusHighlight(
                    focused = focused,
                    selected = selected && !focused,
                    shape = PackCoverShape,
                    // Scale would grow the cover over the title label below.
                    enableScale = false,
                )
                .testTag("pack_tile_${tile.testTagSuffix}"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(PackCoverShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(tile.coverRes),
                    contentDescription = stringResource(tile.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (tile.sellablePackId != null && tileLocked) {
                    PackLockBadge(
                        testTag = "pack_tile_locked_${tile.testTagSuffix}",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
                PackSelectedPlayOverlay(
                    visible = (showPlay || loading) && !tileLocked,
                    testTagSuffix = tile.testTagSuffix,
                    loading = loading,
                )
            }
        }
        val baseTitle = stringResource(tile.titleRes)
        val displayTitle = if (tile.itemCount != null) {
            "$baseTitle (${tile.itemCount})"
        } else {
            baseTitle
        }
        Text(
            text = displayTitle,
            style = if (wrapTitleAtSpaces) {
                // Slightly smaller so common phone widths fit two-line titles at spaces.
                MaterialTheme.typography.labelLarge
            } else {
                MaterialTheme.typography.titleSmall
            },
            color = when {
                focused -> scheme.secondary
                selected -> scheme.primary
                else -> scheme.onBackground
            },
            // Phone marketplace: wrap at spaces (max 2). TV / home: one line + ellipsis.
            // Never hyphenate mid-word — long single tokens ellipsize as a whole.
            maxLines = if (wrapTitleAtSpaces) 2 else 1,
            softWrap = wrapTitleAtSpaces,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 2.dp, end = 2.dp)
                .testTag("pack_tile_title_${tile.testTagSuffix}"),
        )
        if (!statusSubtitle.isNullOrBlank()) {
            Text(
                text = statusSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, start = 2.dp, end = 2.dp)
                    .testTag("pack_tile_status_${tile.testTagSuffix}"),
            )
        }
    }
}

/** Small corner lock badge for sellable packs that are not yet owned. */
@Composable
internal fun PackLockBadge(
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = stringResource(R.string.pack_locked),
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
fun PackGrid(
    tiles: List<PackTile>,
    selected: PackSelection?,
    onTileClick: (PackTile) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int? = null,
    onTileLongClick: ((PackTile) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    firstTileFocusRequester: FocusRequester? = null,
    selectedTileFocusRequester: FocusRequester? = null,
    /** When set, [focusSellablePackRequester] is attached to that sellable pack's tile. */
    focusSellablePackId: String? = null,
    focusSellablePackRequester: FocusRequester? = null,
    selectOnFocus: Boolean = false,
    onTileFocused: ((PackTile) -> Unit)? = null,
    isLocked: (PackTile) -> Boolean = { false },
    startingSelection: PackSelection? = null,
    tileStatusSubtitle: (PackTile) -> String? = { null },
    /**
     * How many tile rows the cover-size budget targets in the first viewport.
     * Null → TV featured (1) / phone (2). Pass [PackGridVisibleRowsTvBrowseAll] for all-packs.
     */
    visibleRowsOverride: Int? = null,
    /** Prefer wrapping titles at spaces (phone marketplace) instead of mid-word ellipsis. */
    wrapTitlesAtSpaces: Boolean = false,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val layoutDirection = LocalLayoutDirection.current

    val isTelevision = isTelevisionUi()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // TV: keep width-class columns (readable labels). Height-driven denser columns
        // made marketplace tiles too narrow ("Dia / mo..." mid-word wraps).
        val visibleRows = visibleRowsOverride
            ?: if (isTelevision) PackGridVisibleRowsTv else PackGridVisibleRows
        val layout = packGridLayout(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            windowSizeClass = windowSizeClass,
            horizontalPadding = contentPadding.calculateStartPadding(layoutDirection) +
                contentPadding.calculateEndPadding(layoutDirection),
            verticalPadding = contentPadding.calculateTopPadding() +
                contentPadding.calculateBottomPadding(),
            columnsOverride = columns ?: if (isTelevision) {
                when {
                    windowSizeClass.isWidthAtLeastBreakpoint(
                        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
                    ) -> 5
                    windowSizeClass.isWidthAtLeastBreakpoint(
                        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
                    ) -> 4
                    else -> 3
                }
            } else {
                null
            },
            visibleRows = visibleRows,
        )
        val browseAll = visibleRowsOverride == PackGridVisibleRowsTvBrowseAll
        // Browse-all: fill each cell edge-to-edge so D-pad neighbours are adjacent.
        // Featured / phone: keep the cover cap from packGridLayout.
        val maxCoverSize = if (browseAll) {
            Dp.Unspecified
        } else {
            layout.maxCoverSize
        }

        @Composable
        fun TileCell(tile: PackTile, modifier: Modifier = Modifier) {
            PackCoverTile(
                tile = tile,
                selected = selected == tile.selection,
                onClick = { onTileClick(tile) },
                onLongClick = onTileLongClick?.let { longClick -> { longClick(tile) } },
                focusRequester = when {
                    focusSellablePackId != null &&
                        tile.sellablePackId == focusSellablePackId &&
                        focusSellablePackRequester != null -> focusSellablePackRequester
                    tile == tiles.firstOrNull() -> firstTileFocusRequester
                    selected != null && tile.selection == selected -> selectedTileFocusRequester
                    else -> null
                },
                selectOnFocus = selectOnFocus,
                onFocusSelect = onTileFocused?.let { focused -> { focused(tile) } },
                maxCoverSize = maxCoverSize,
                locked = isLocked(tile),
                loading = startingSelection == tile.selection,
                statusSubtitle = tileStatusSubtitle(tile),
                wrapTitleAtSpaces = wrapTitlesAtSpaces,
                modifier = modifier,
            )
        }

        // TV all-packs: eager (non-lazy) scrollable rows so every tile stays in the
        // composition and is reachable by D-pad (LazyVerticalGrid was skipping a row).
        if (visibleRowsOverride == PackGridVisibleRowsTvBrowseAll) {
            val cols = layout.columns
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .testTag("pack_grid"),
                verticalArrangement = Arrangement.spacedBy(PackGridVSpacing),
            ) {
                tiles.chunked(cols).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PackGridHSpacing),
                    ) {
                        rowTiles.forEach { tile ->
                            TileCell(tile = tile, modifier = Modifier.weight(1f))
                        }
                        // Pad incomplete last row so cell widths stay even.
                        repeat(cols - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(layout.columns),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("pack_grid"),
                contentPadding = contentPadding,
                horizontalArrangement = Arrangement.spacedBy(PackGridHSpacing),
                verticalArrangement = Arrangement.spacedBy(PackGridVSpacing),
            ) {
                items(tiles, key = { it.id }) { tile ->
                    TileCell(tile = tile)
                }
            }
        }
    }
}
