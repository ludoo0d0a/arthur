package fr.geoking.arthur.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.geoking.arthur.BuildConfig
import fr.geoking.arthur.R
import fr.geoking.arthur.auto.AmbientAlbumArt
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.ArtworkKind
import fr.geoking.arthur.shared.domain.PreparedRotation
import fr.geoking.arthur.shared.domain.isGenerative
import fr.geoking.arthur.shared.domain.resolveAmbientArtwork
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.shared.source.CustomFractalSource
import fr.geoking.arthur.shared.source.FractalSource
import fr.geoking.arthur.shared.source.GenartSource
import fr.geoking.arthur.shared.source.MuseumSearchKind
import fr.geoking.arthur.shared.source.StockPhotoCategory
import fr.geoking.arthur.shared.debug.DebugLogger
import fr.geoking.arthur.source.AmbientAudioSettings
import fr.geoking.arthur.tv.AmbientRotationLaunch
import fr.geoking.arthur.source.MuseumSearchSettings
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.source.ScreensaverSettings
import fr.geoking.arthur.source.StillImagePrefetcher
import fr.geoking.arthur.source.StockPhotoSettings
import fr.geoking.arthur.source.UniverseSettings
import fr.geoking.arthur.source.rememberArtworkImageCache
import fr.geoking.arthur.ui.components.AdMobBanner
import fr.geoking.arthur.ui.components.GenartPackItemsSection
import fr.geoking.arthur.ui.components.ControlPlaneHeader
import org.koin.core.context.GlobalContext
import fr.geoking.arthur.ui.components.GenartTopic
import fr.geoking.arthur.ui.components.PackFamily
import fr.geoking.arthur.ui.components.PackGrid
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.components.PackTile
import fr.geoking.arthur.ui.components.allowsArtwork
import fr.geoking.arthur.ui.components.allowsGenerativeAmbientFallback
import fr.geoking.arthur.ui.components.appliesArcadeChipsOnAmbientStart
import fr.geoking.arthur.ui.components.applySoundPack
import fr.geoking.arthur.ui.components.artUniverse
import fr.geoking.arthur.ui.components.defaultPackSelection
import fr.geoking.arthur.ui.components.defaultSubId
import fr.geoking.arthur.ui.components.genartTopicOrNull
import fr.geoking.arthur.ui.components.homeTile
import fr.geoking.arthur.ui.components.isGenartCustom
import fr.geoking.arthur.ui.components.isPackLocked
import fr.geoking.arthur.ui.components.museumTopicOrNull
import fr.geoking.arthur.ui.components.opensNeuralMusic
import fr.geoking.arthur.ui.components.opensSoundPlayer
import fr.geoking.arthur.ui.components.photoSourceOrNull
import fr.geoking.arthur.ui.components.resolvePackPool
import fr.geoking.arthur.ui.components.sellablePackIdOrNull
import fr.geoking.arthur.ui.components.sourceIdsForAmbientLoad
import fr.geoking.arthur.ui.components.stockCategoryOrNull
import fr.geoking.arthur.ui.components.subPackTiles
import fr.geoking.arthur.ui.components.videoSourceOrNull
import fr.geoking.arthur.ui.components.visibleHomePackFamilies
import fr.geoking.arthur.analytics.UniverseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ControlPlaneScreen(
    contentEngine: ContentEngine,
    onStartAmbient: (artwork: Artwork?, pool: List<Artwork>, renewSourceIds: List<String>?) -> Unit,
    modifier: Modifier = Modifier,
    initialCatalog: List<Artwork>? = null,
    onCreateCustomFractal: (() -> Unit)? = null,
    stockPhotoSettings: StockPhotoSettings? = null,
    museumSearchSettings: MuseumSearchSettings? = null,
    screensaverSettings: ScreensaverSettings? = null,
    universeSettings: UniverseSettings? = null,
    onOpenSettings: (() -> Unit)? = null,
    packOwnership: PackOwnership = PackOwnership.NONE,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)? = null,
    onOpenSoundPlayer: ((PackSelection) -> Unit)? = null,
    onOpenNeuralMusic: ((PackSelection) -> Unit)? = null,
    /** Pack to open once after returning from Boutique (owned pack tap). */
    initialOpenPack: PackSelection? = null,
    onInitialOpenPackConsumed: (() -> Unit)? = null,
) {
    var catalog by remember { mutableStateOf(initialCatalog.orEmpty()) }
    var openedFamily by remember { mutableStateOf<PackFamily?>(null) }
    var selection by remember { mutableStateOf(PackSelection(PackFamily.Museum)) }
    var startingSelection by remember { mutableStateOf<PackSelection?>(null) }
    /** Last pack launched via Ambient / Sound player — FAB reopens this from home. */
    var lastMediaPackByUniverse by remember {
        mutableStateOf<Map<ArtUniverse, PackSelection>>(emptyMap())
    }
    var showUniverseSwitchHint by remember { mutableStateOf(false) }
    val packCatalogCache = remember { mutableMapOf<String, List<Artwork>>() }
    val imageCache = rememberArtworkImageCache()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val debugLogger = remember {
        runCatching { GlobalContext.get().get<DebugLogger>() }.getOrNull()
    }
    val resolvedUniverseSettings = remember(universeSettings) {
        universeSettings
            ?: runCatching { GlobalContext.get().get<UniverseSettings>() }.getOrNull()
    }
    val activeUniverse by resolvedUniverseSettings?.activeUniverse?.collectAsState()
        ?: remember { mutableStateOf<ArtUniverse?>(ArtUniverse.Gallery) }
    val currentUniverse = activeUniverse ?: ArtUniverse.Gallery
    val hasSwitchedOnce by resolvedUniverseSettings?.hasSwitchedOnce?.collectAsState()
        ?: remember { mutableStateOf(true) }
    val firebaseAnalytics = remember(context) {
        runCatching { FirebaseAnalytics.getInstance(context.applicationContext) }.getOrNull()
    }

    val defaultScreensaver by screensaverSettings?.defaultPack?.collectAsState()
        ?: remember { mutableStateOf(null) }

    val ambientAudioSettings = remember {
        runCatching { GlobalContext.get().get<AmbientAudioSettings>() }.getOrNull()
    }

    fun rememberLastPack(forSelection: PackSelection) {
        val universe = forSelection.family.artUniverse() ?: currentUniverse
        lastMediaPackByUniverse = lastMediaPackByUniverse + (universe to forSelection)
    }

    fun onUniverseSelected(universe: ArtUniverse) {
        if (universe == currentUniverse) return
        val isFirstSwitch = !hasSwitchedOnce
        resolvedUniverseSettings?.setActiveUniverse(universe, isFirstSelection = false)
        UniverseAnalytics.switched(firebaseAnalytics, universe)
        openedFamily = null
        selection = universe.defaultPackSelection()
        if (isFirstSwitch) {
            showUniverseSwitchHint = true
        }
    }

    val stockCategory = selection.stockCategoryOrNull()
        ?: if (selection.videoSourceOrNull() != null || selection.museumTopicOrNull() != null) {
            StockPhotoCategory.Random
        } else {
            stockPhotoSettings?.category ?: StockPhotoCategory.Random
        }

    val museumKind = when (selection.family) {
        PackFamily.Painting -> MuseumSearchKind.Painting
        PackFamily.Sculpture -> MuseumSearchKind.Sculpture
        PackFamily.Museum -> MuseumSearchKind.All
        PackFamily.Photo -> MuseumSearchKind.Photo
        PackFamily.Personal -> MuseumSearchKind.Photo
        else -> MuseumSearchKind.All
    }

    fun syncSourceSettings(forSelection: PackSelection = selection) {
        val cat = forSelection.stockCategoryOrNull()
            ?: if (forSelection.videoSourceOrNull() != null || forSelection.museumTopicOrNull() != null) {
                StockPhotoCategory.Random
            } else {
                stockPhotoSettings?.category ?: StockPhotoCategory.Random
            }
        val kind = when (forSelection.family) {
            PackFamily.Painting -> MuseumSearchKind.Painting
            PackFamily.Sculpture -> MuseumSearchKind.Sculpture
            PackFamily.Museum -> MuseumSearchKind.All
            PackFamily.Photo -> MuseumSearchKind.Photo
            PackFamily.Personal -> MuseumSearchKind.Photo
            else -> MuseumSearchKind.All
        }
        when {
            forSelection.stockCategoryOrNull() != null -> {
                if (stockPhotoSettings != null) {
                    stockPhotoSettings.category = cat
                }
            }
            // Photo / video provider tiles have no stock subcategory — force Random so
            // each Source load remaps to a varied remote query (Pinterest/Pexels/…).
            forSelection.photoSourceOrNull() != null ||
                forSelection.videoSourceOrNull() != null -> {
                if (stockPhotoSettings != null) {
                    stockPhotoSettings.category = StockPhotoCategory.Random
                }
            }
        }
        if (stockPhotoSettings != null) {
            stockPhotoSettings.contentKind =
                if (forSelection.family == PackFamily.Video) ArtworkKind.Video else ArtworkKind.Photo
        }
        if (museumSearchSettings != null) {
            museumSearchSettings.kind = kind
        }
    }

    fun launchAmbient(forSelection: PackSelection, resumeIfPossible: Boolean = true) {
        if (startingSelection != null) return
        startingSelection = forSelection
        syncSourceSettings(forSelection)
        val packKey = forSelection.sessionKey()
        AmbientRotationLaunch.bindPack(packKey)
        if (resumeIfPossible) {
            val resume = AmbientRotationLaunch.matchingSession(packKey)
            if (resume != null) {
                startingSelection = null
                onStartAmbient(resume.artwork, resume.pool, resume.renewSourceIds)
                return
            }
        }
        val renewIds = forSelection.sourceIdsForAmbientLoad()
        val cat = forSelection.stockCategoryOrNull()
            ?: if (forSelection.videoSourceOrNull() != null || forSelection.museumTopicOrNull() != null) {
                StockPhotoCategory.Random
            } else {
                stockPhotoSettings?.category ?: StockPhotoCategory.Random
            }
        val kind = when (forSelection.family) {
            PackFamily.Painting -> MuseumSearchKind.Painting
            PackFamily.Sculpture -> MuseumSearchKind.Sculpture
            PackFamily.Museum -> MuseumSearchKind.All
            PackFamily.Photo -> MuseumSearchKind.Photo
            PackFamily.Personal -> MuseumSearchKind.Photo
            else -> MuseumSearchKind.All
        }
        val prefetchKey = forSelection.prefetchKey(kind, cat)
        scope.launch {
            try {
                val preferred: (Artwork) -> Boolean = { art ->
                    art.isGenerative ||
                        !art.localPath.isNullOrBlank() ||
                        imageCache.hasImage(art.id)
                }
                val livePool = packCatalogCache[prefetchKey] ?: withContext(Dispatchers.IO) {
                    runCatching {
                        contentEngine.catalog(
                            PreparedRotation(
                                sourceIds = renewIds.orEmpty(),
                                artworkIds = emptyList(),
                            ),
                        )
                    }.getOrDefault(emptyList())
                }.also { loaded ->
                    if (loaded.isNotEmpty()) packCatalogCache[prefetchKey] = loaded
                }
                val cachedPool = livePool.ifEmpty {
                    withContext(Dispatchers.IO) {
                        imageCache.loadCachedArtworks(renewIds)
                    }.ifEmpty {
                        if (forSelection.allowsGenerativeAmbientFallback()) catalog else emptyList()
                    }
                }
                val pool = resolvePackPool(cachedPool, forSelection)
                val rotationPool = AmbientAlbumArt.sampleRotationPool(
                    pool = pool,
                    isPreferred = preferred,
                )
                val chosen = rotationPool.firstOrNull()
                    ?: if (forSelection.allowsGenerativeAmbientFallback()) {
                        resolveAmbientArtwork(catalog, artworkId = null)
                    } else {
                        null
                    }
                if (chosen != null &&
                    !chosen.isGenerative &&
                    chosen.kind != ArtworkKind.Video
                ) {
                    StillImagePrefetcher.ensureCached(imageCache, chosen, allowNetwork = true)
                }
                AmbientRotationLaunch.prepare(
                    pool = rotationPool,
                    renewSourceIds = renewIds,
                    currentArtworkId = chosen?.id,
                )
                onStartAmbient(chosen, rotationPool, renewIds)
            } finally {
                startingSelection = null
            }
        }
    }

    fun openMediaPack(forSelection: PackSelection, resumeIfPossible: Boolean = true) {
        rememberLastPack(forSelection)
        when {
            forSelection.opensNeuralMusic() -> onOpenNeuralMusic?.invoke(forSelection)
            forSelection.opensSoundPlayer() -> onOpenSoundPlayer?.invoke(forSelection)
            else -> {
                if (forSelection.appliesArcadeChipsOnAmbientStart()) {
                    ambientAudioSettings?.let { forSelection.applySoundPack(it) }
                }
                launchAmbient(forSelection, resumeIfPossible = resumeIfPossible)
            }
        }
    }

    LaunchedEffect(initialOpenPack) {
        val pack = initialOpenPack ?: return@LaunchedEffect
        onInitialOpenPackConsumed?.invoke()
        when {
            pack.opensNeuralMusic() || pack.opensSoundPlayer() -> openMediaPack(pack)
            pack.family == PackFamily.Personal -> {
                selection = PackSelection(PackFamily.Personal)
                openedFamily = PackFamily.Personal
            }
            pack.family == PackFamily.Genart -> {
                openedFamily = PackFamily.Genart
                selection = pack
            }
            else -> {
                openedFamily = pack.family
                selection = pack
            }
        }
    }

    // Genart/Fractal/CustomFractal are procedural (no network) — safe to load eagerly so
    // the Genart pack and the generative Ambient fallback have something to read from
    // catalog without ever waiting on an HTTP call at screen entry.
    LaunchedEffect(contentEngine, initialCatalog) {
        syncSourceSettings()
        if (initialCatalog != null) return@LaunchedEffect

        val startTime = System.currentTimeMillis()
        // Ungated browse catalog so locked premium packs still show static previews.
        catalog = contentEngine.browseCatalog(
            PreparedRotation(
                sourceIds = listOf(GenartSource.ID, FractalSource.ID, CustomFractalSource.ID),
                artworkIds = emptyList(),
            ),
        )
        val duration = System.currentTimeMillis() - startTime
        debugLogger?.recordLoadDuration(duration)
    }

    // Prefetch the selected pack's rotation catalog so Start Ambient can skip the network wait.
    LaunchedEffect(selection, museumKind, stockCategory, contentEngine) {
        syncSourceSettings()
        val renewIds = selection.sourceIdsForAmbientLoad() ?: return@LaunchedEffect
        val key = selection.prefetchKey(museumKind, stockCategory)
        val startTime = System.currentTimeMillis()
        val loaded = withContext(Dispatchers.IO) {
            contentEngine.catalog(
                PreparedRotation(
                    sourceIds = renewIds,
                    artworkIds = emptyList(),
                ),
            )
        }
        val duration = System.currentTimeMillis() - startTime
        debugLogger?.recordLoadDuration(duration)
        packCatalogCache[key] = loaded
    }

    ControlPlaneContent(
        openedFamily = openedFamily,
        selection = selection,
        catalog = catalog,
        onOpenFamily = { family ->
            val home = family.homeTile()
            // Genart: open browse with static previews even when locked (incl. Vintage Games topic).
            val browseWhenLocked = family == PackFamily.Genart
            if (home.isLocked(packOwnership) && !browseWhenLocked) {
                onOpenMarketplace?.invoke(home.sellablePackId)
            } else if (family == PackFamily.Personal) {
                selection = PackSelection(PackFamily.Personal)
                openedFamily = family
            } else if (family == PackFamily.Genart) {
                // Pack cover grid first (subId null); detail opens on sub-pack tap.
                openedFamily = family
                selection = PackSelection(PackFamily.Genart)
            } else if (family == PackFamily.DownloadedMusic) {
                val sel = PackSelection(family, family.defaultSubId())
                selection = sel
                openMediaPack(sel)
            } else {
                openedFamily = family
                selection = PackSelection(family, family.defaultSubId())
            }
        },
        onSelectSubPack = { sel ->
            selection = sel
            if (sel.opensNeuralMusic() || sel.opensSoundPlayer()) {
                openMediaPack(sel)
            }
        },
        onBackToHome = {
            if (openedFamily == PackFamily.Genart && selection.subId != null) {
                selection = PackSelection(PackFamily.Genart)
            } else {
                openedFamily = null
            }
        },
        onStartAmbient = { openMediaPack(selection, resumeIfPossible = false) },
        onStartAmbientArtwork = { artwork ->
            if (!packOwnership.allowsArtwork(artwork)) {
                onOpenMarketplace?.invoke(selection.sellablePackIdOrNull())
            } else {
                rememberLastPack(selection)
                if (selection.appliesArcadeChipsOnAmbientStart()) {
                    ambientAudioSettings?.let { selection.applySoundPack(it) }
                }
                AmbientRotationLaunch.bindPack(selection.sessionKey())
                AmbientRotationLaunch.resetPack()
                AmbientRotationLaunch.bindPack(selection.sessionKey())
                syncSourceSettings()
                val renewIds = selection.sourceIdsForAmbientLoad()
                val pool = resolvePackPool(catalog, selection)
                    .filter { packOwnership.allowsArtwork(it) }
                val rotationPool = AmbientAlbumArt.sampleRotationPool(
                    pool = pool,
                    seed = artwork,
                    isPreferred = { art ->
                        art.isGenerative ||
                            !art.localPath.isNullOrBlank() ||
                            imageCache.hasImage(art.id)
                    },
                )
                AmbientRotationLaunch.prepare(
                    pool = rotationPool,
                    renewSourceIds = renewIds,
                    currentArtworkId = artwork.id,
                )
                onStartAmbient(artwork, rotationPool, renewIds)
            }
        },
        onStartMediaPlayer = {
            // Resume last playlist in place; do not force-unmute (mute is persisted per device).
            val mediaSelection = resolveMediaPlayerPack(
                openedFamily = openedFamily,
                selection = selection,
                lastMediaPack = lastMediaPackByUniverse[currentUniverse],
                defaultScreensaver = defaultScreensaver,
                universe = currentUniverse,
            )
            val home = mediaSelection.family.homeTile()
            if (home.isLocked(packOwnership)) {
                onOpenMarketplace?.invoke(home.sellablePackId)
            } else {
                openMediaPack(mediaSelection, resumeIfPossible = true)
            }
        },
        modifier = modifier,
        onCreateCustomFractal = onCreateCustomFractal,
        onOpenSettings = onOpenSettings,
        defaultScreensaverSelection = defaultScreensaver,
        onSetDefaultScreensaver = screensaverSettings?.let { settings -> { settings.setDefaultPack(it) } },
        packOwnership = packOwnership,
        onOpenMarketplace = onOpenMarketplace,
        startingSelection = startingSelection,
        onOpenMediaPlayer = { openMediaPack(selection) },
        activeUniverse = currentUniverse,
        onUniverseChange = ::onUniverseSelected,
        showUniverseSwitchHint = showUniverseSwitchHint,
    )
}

/**
 * Pack opened by the media-player FAB: current pack when browsing a family,
 * otherwise the last launched pack for [universe], then screensaver default (if same
 * universe), then the universe default pack.
 */
internal fun resolveMediaPlayerPack(
    openedFamily: PackFamily?,
    selection: PackSelection,
    lastMediaPack: PackSelection?,
    defaultScreensaver: PackSelection?,
    universe: ArtUniverse = ArtUniverse.Generative,
): PackSelection = when {
    openedFamily != null -> selection
    lastMediaPack != null -> lastMediaPack
    defaultScreensaver != null &&
        (defaultScreensaver.family.artUniverse() == null ||
            defaultScreensaver.family.artUniverse() == universe) -> defaultScreensaver
    else -> universe.defaultPackSelection()
}

private fun PackSelection.prefetchKey(
    museumKind: MuseumSearchKind,
    stockCategory: StockPhotoCategory,
): String = "${family.name}|${subId.orEmpty()}|${museumKind.name}|${stockCategory.name}"

@Composable
fun ControlPlaneContent(
    openedFamily: PackFamily?,
    selection: PackSelection,
    onOpenFamily: (PackFamily) -> Unit,
    onSelectSubPack: (PackSelection) -> Unit,
    onBackToHome: () -> Unit,
    onStartAmbient: () -> Unit,
    onStartAmbientArtwork: (Artwork) -> Unit = {},
    onStartMediaPlayer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    catalog: List<Artwork> = emptyList(),
    startingSelection: PackSelection? = null,
    onCreateCustomFractal: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    defaultScreensaverSelection: PackSelection? = null,
    onSetDefaultScreensaver: ((PackSelection) -> Unit)? = null,
    packOwnership: PackOwnership = PackOwnership.NONE,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)? = null,
    onOpenMediaPlayer: (() -> Unit)? = null,
    activeUniverse: ArtUniverse = ArtUniverse.Gallery,
    onUniverseChange: ((ArtUniverse) -> Unit)? = null,
    showUniverseSwitchHint: Boolean = false,
) {
    val configuration = LocalConfiguration.current
    val isTelevision = remember(configuration) {
        configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
            Configuration.UI_MODE_TYPE_TELEVISION
    }
    Box(modifier = modifier.fillMaxSize()) {
        if (isTelevision) {
            TvControlPlaneContent(
                openedFamily = openedFamily,
                selection = selection,
                onOpenFamily = onOpenFamily,
                onSelectSubPack = onSelectSubPack,
                onBackToHome = onBackToHome,
                onStartAmbient = onStartAmbient,
                onStartAmbientArtwork = onStartAmbientArtwork,
                modifier = Modifier.fillMaxSize(),
                catalog = catalog,
                onOpenSettings = onOpenSettings,
                onOpenMediaPlayer = onOpenMediaPlayer,
                defaultScreensaverSelection = defaultScreensaverSelection,
                onSetDefaultScreensaver = onSetDefaultScreensaver,
                packOwnership = packOwnership,
                onOpenMarketplace = onOpenMarketplace,
                startingSelection = startingSelection,
                activeUniverse = activeUniverse,
                onUniverseChange = onUniverseChange,
                showUniverseSwitchHint = showUniverseSwitchHint,
            )
        } else {
            PhoneControlPlaneContent(
                openedFamily = openedFamily,
                selection = selection,
                onOpenFamily = onOpenFamily,
                onSelectSubPack = onSelectSubPack,
                onBackToHome = onBackToHome,
                onStartAmbient = onStartAmbient,
                onStartAmbientArtwork = onStartAmbientArtwork,
                onStartMediaPlayer = onStartMediaPlayer,
                modifier = Modifier.fillMaxSize(),
                catalog = catalog,
                onCreateCustomFractal = onCreateCustomFractal,
                onOpenSettings = onOpenSettings,
                onOpenMediaPlayer = onOpenMediaPlayer,
                packOwnership = packOwnership,
                onOpenMarketplace = onOpenMarketplace,
                startingSelection = startingSelection,
                activeUniverse = activeUniverse,
                onUniverseChange = onUniverseChange,
                showUniverseSwitchHint = showUniverseSwitchHint,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhoneControlPlaneContent(
    openedFamily: PackFamily?,
    selection: PackSelection,
    onOpenFamily: (PackFamily) -> Unit,
    onSelectSubPack: (PackSelection) -> Unit,
    onBackToHome: () -> Unit,
    onStartAmbient: () -> Unit,
    onStartAmbientArtwork: (Artwork) -> Unit,
    onStartMediaPlayer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    catalog: List<Artwork> = emptyList(),
    onCreateCustomFractal: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenMediaPlayer: (() -> Unit)? = null,
    packOwnership: PackOwnership = PackOwnership.NONE,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)? = null,
    startingSelection: PackSelection? = null,
    activeUniverse: ArtUniverse = ArtUniverse.Gallery,
    onUniverseChange: ((ArtUniverse) -> Unit)? = null,
    showUniverseSwitchHint: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    var searchQuery by remember(openedFamily, selection) { mutableStateOf("") }
    BackHandler(enabled = openedFamily != null) {
        onBackToHome()
    }

    val ambientAudioSettings = remember {
        runCatching { GlobalContext.get().get<AmbientAudioSettings>() }.getOrNull()
    }
    val audioEnabled = ambientAudioSettings?.enabled?.collectAsState()?.value == true

    val mediaPlayerAction = onStartMediaPlayer ?: onOpenMediaPlayer
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("control_plane"),
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            if (mediaPlayerAction != null) {
                FloatingActionButton(
                    onClick = mediaPlayerAction,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("media_player_fab"),
                ) {
                    AnimatedEqualizerIcon(isActive = audioEnabled)
                }
            }
        },
        bottomBar = {
            if (BuildConfig.IS_PLAYSTORE_DISTRIBUTION) {
                AdMobBanner(
                    adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admob_banner"),
                )
            }
        },
        topBar = {
            if (openedFamily != null) {
                val genartTopic = selection.genartTopicOrNull()
                val titleRes = if (openedFamily == PackFamily.Genart && genartTopic != null) {
                    genartTopic.labelRes
                } else {
                    openedFamily.titleRes
                }
                TopAppBar(
                    title = {
                        Text(stringResource(titleRes))
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackToHome,
                            modifier = Modifier.testTag("pack_back"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.surface,
                        titleContentColor = scheme.onSurface,
                        navigationIconContentColor = scheme.onSurface,
                        actionIconContentColor = scheme.onSurface,
                    ),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (openedFamily == null) {
                ControlPlaneHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    onOpenSettings = onOpenSettings,
                    activeUniverse = activeUniverse,
                    onUniverseChange = onUniverseChange,
                    showUniverseSwitchHint = showUniverseSwitchHint,
                )
                Text(
                    text = stringResource(R.string.packs_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                PackGrid(
                    tiles = visibleHomePackFamilies(activeUniverse).map { it.homeTile(catalog) },
                    selected = null,
                    onTileClick = { onOpenFamily(it.selection.family) },
                    isLocked = { it.isLocked(packOwnership) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                )
            } else {
                val isGenartFamily = openedFamily == PackFamily.Genart
                val genartDetailTopic = selection.genartTopicOrNull()

                if (onCreateCustomFractal != null && selection.isGenartCustom()) {
                    TextButton(
                        onClick = onCreateCustomFractal,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("create_custom_fractal"),
                    ) {
                        Text(stringResource(R.string.custom_fractal_create))
                    }
                }

                if (isGenartFamily && genartDetailTopic == null) {
                    PackGrid(
                        tiles = openedFamily.subPackTiles(catalog),
                        selected = null,
                        onTileClick = { tile: PackTile ->
                            onSelectSubPack(tile.selection)
                        },
                        isLocked = { it.isLocked(packOwnership) },
                        startingSelection = startingSelection,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom = 24.dp,
                        ),
                    )
                } else if (isGenartFamily) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("genart_search_input"),
                        placeholder = { Text(stringResource(R.string.search_genart_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("genart_search_clear"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.custom_fractal_clear),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                    )

                    val allGenarts = remember(catalog, selection) { resolvePackPool(catalog, selection) }
                    val filteredGenarts = remember(allGenarts, searchQuery) {
                        if (searchQuery.isBlank()) {
                            allGenarts
                        } else {
                            allGenarts.filter { it.title.contains(searchQuery, ignoreCase = true) }
                        }
                    }
                    val packLocked = selection.isPackLocked(packOwnership)

                    GenartPackItemsSection(
                        artworks = filteredGenarts,
                        packOwnership = packOwnership,
                        packLocked = packLocked,
                        sellablePackId = selection.sellablePackIdOrNull(),
                        onBuyPack = onOpenMarketplace,
                        onPlayArtwork = onStartAmbientArtwork,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("genart_all_list"),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 24.dp,
                        ),
                    )
                } else {
                    PackGrid(
                        tiles = openedFamily.subPackTiles(catalog),
                        selected = selection,
                        onTileClick = { tile: PackTile ->
                            // Phone: one tap opens (select + start). TV keeps focus-then-OK.
                            if (tile.isLocked(packOwnership)) {
                                onOpenMarketplace?.invoke(tile.sellablePackId)
                            } else if (
                                tile.selection.opensNeuralMusic() ||
                                tile.selection.opensSoundPlayer()
                            ) {
                                onSelectSubPack(tile.selection)
                            } else {
                                onSelectSubPack(tile.selection)
                                onStartAmbient()
                            }
                        },
                        isLocked = { it.isLocked(packOwnership) },
                        startingSelection = startingSelection,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 8.dp,
                            bottom = 24.dp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PackSubPackHeader(
    family: PackFamily,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .testTag("pack_back"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = stringResource(family.titleRes),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun AnimatedEqualizerIcon(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    if (isActive) {
        val transition = rememberInfiniteTransition(label = "equalizer")
        val bar1Scale by transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar1",
        )
        val bar2Scale by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar2",
        )
        val bar3Scale by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(360, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar3",
        )
        EqualizerBars(
            bar1 = bar1Scale,
            bar2 = bar2Scale,
            bar3 = bar3Scale,
            color = color,
            modifier = modifier,
        )
    } else {
        EqualizerBars(
            bar1 = 0.4f,
            bar2 = 0.85f,
            bar3 = 0.5f,
            color = color,
            modifier = modifier,
        )
    }
}

@Composable
private fun EqualizerBars(
    bar1: Float,
    bar2: Float,
    bar3: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .size(24.dp)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val barWidth = 4.dp
        val maxHeight = 20.dp
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * bar1)
                .background(color, RoundedCornerShape(2.dp)),
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * bar2)
                .background(color, RoundedCornerShape(2.dp)),
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(maxHeight * bar3)
                .background(color, RoundedCornerShape(2.dp)),
        )
    }
}

@Preview(showBackground = true, name = "Control plane packs")
@Composable
private fun ControlPlanePreview() {
    ArthurTheme {
        ControlPlaneContent(
            openedFamily = null,
            selection = PackSelection(PackFamily.Museum),
            onOpenFamily = {},
            onSelectSubPack = {},
            onBackToHome = {},
            onStartAmbient = {},
        )
    }
}

@Preview(
    showBackground = true,
    name = "Phone landscape packs",
    device = "spec:width=800dp,height=360dp,dpi=420",
)
@Composable
private fun ControlPlaneLandscapePreview() {
    ArthurTheme {
        ControlPlaneContent(
            openedFamily = null,
            selection = PackSelection(PackFamily.Museum),
            onOpenFamily = {},
            onSelectSubPack = {},
            onBackToHome = {},
            onStartAmbient = {},
        )
    }
}

@Preview(
    showBackground = true,
    name = "TV control plane packs",
    device = "id:tv_1080p",
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
)
@Composable
private fun TvControlPlanePreview() {
    ArthurTheme {
        TvControlPlaneContent(
            openedFamily = null,
            selection = PackSelection(PackFamily.Museum),
            onOpenFamily = {},
            onSelectSubPack = {},
            onBackToHome = {},
            onStartAmbient = {},
        )
    }
}
