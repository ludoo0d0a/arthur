package fr.geoking.arthur.phone

import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.play.core.install.model.InstallStatus
import fr.geoking.arthur.BuildConfig
import fr.geoking.arthur.FeatureFlag
import fr.geoking.arthur.R
import fr.geoking.arthur.billing.PurchasesGateway
import fr.geoking.arthur.fractal.CustomFractalStore
import fr.geoking.arthur.pairing.LanPairingPrefs
import fr.geoking.arthur.pairing.LanPairingServer
import fr.geoking.arthur.pairing.PairingDeepLink
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.debug.DebugLogger
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.PremiumEntitlement
import fr.geoking.arthur.shared.engine.ContentEngine
import fr.geoking.arthur.shared.marketplace.GenartPackTopics
import fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
import fr.geoking.arthur.shared.marketplace.PackOwnership
import fr.geoking.arthur.source.AmbientAudioSettings
import fr.geoking.arthur.source.DeveloperSettings
import fr.geoking.arthur.source.HttpCacheController
import fr.geoking.arthur.source.MuseumSearchSettings
import fr.geoking.arthur.source.QuoteSettings
import fr.geoking.arthur.source.RotationSettings
import fr.geoking.arthur.analytics.UniverseAnalytics
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.source.ScreensaverSettings
import fr.geoking.arthur.source.StockPhotoSettings
import fr.geoking.arthur.source.UniverseSettings
import fr.geoking.arthur.tv.AmbientActivity
import fr.geoking.arthur.tv.AmbientRotationLaunch
import fr.geoking.arthur.ui.UpdateAvailableDialog
import fr.geoking.arthur.ui.UpdateCheckFeedbackDialog
import fr.geoking.arthur.ui.UpdateInProgressBanner
import fr.geoking.arthur.ui.components.debug.ArthurDebugLogOverlay
import fr.geoking.arthur.ui.components.PackSelection
import fr.geoking.arthur.ui.screens.ControlPlaneScreen
import fr.geoking.arthur.ui.screens.CustomFractalEditorScreen
import fr.geoking.arthur.ui.screens.MarketplaceScreen
import fr.geoking.arthur.ui.screens.PhoneLanPairingScreen
import fr.geoking.arthur.ui.screens.PremiumPaywallScreen
import fr.geoking.arthur.ui.screens.SettingsScreen
import fr.geoking.arthur.ui.screens.SoundPlayerScreen
import fr.geoking.arthur.ui.screens.TvLanPairingHostScreen
import fr.geoking.arthur.ui.screens.UniversePickerScreen
import fr.geoking.arthur.ui.screens.neural.NeuralMusicHost
import fr.geoking.arthur.ui.screens.neural.neuralPackIdOrNull
import fr.geoking.arthur.shared.neural.NeuralMusicRoute
import fr.geoking.arthur.update.InAppUpdateHelper
import fr.geoking.arthur.update.PlayStoreUpdates
import fr.geoking.arthur.update.TvManualCheckFeedback
import fr.geoking.arthur.update.TvUpdateChecker
import fr.geoking.tools.inappupdate.CheckFeedback
import fr.geoking.tools.inappupdate.UpdateNotificationSpec
import android.widget.Toast
import com.google.firebase.analytics.FirebaseAnalytics
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val contentEngine: ContentEngine by inject()
    private val premium: PremiumEntitlement by inject()
    private val packOwnership: PackOwnership by inject()
    private val debugLogger: DebugLogger by inject()
    private val httpCacheController: HttpCacheController by inject()
    private val purchases: PurchasesGateway by inject()
    private val customFractalStore: CustomFractalStore by inject()
    private val stockPhotoSettings: StockPhotoSettings by inject()
    private val museumSearchSettings: MuseumSearchSettings by inject()
    private val developerSettings: DeveloperSettings by inject()
    private val rotationSettings: RotationSettings by inject()
    private val screensaverSettings: ScreensaverSettings by inject()
    private val universeSettings: UniverseSettings by inject()
    private val quoteSettings: QuoteSettings by inject()
    private val ambientAudioSettings: AmbientAudioSettings by inject()
    private val lanPairingPrefs: LanPairingPrefs by inject()
    private val firebaseAnalytics by lazy {
        runCatching { FirebaseAnalytics.getInstance(applicationContext) }.getOrNull()
    }

    private val isTelevision: Boolean
        get() = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
            Configuration.UI_MODE_TYPE_TELEVISION

    /** Phone-only flexible Play Core flow. Null on TV (API unsupported). */
    private val inAppUpdateHelper by lazy {
        if (isTelevision) {
            null
        } else {
            InAppUpdateHelper(
                context = applicationContext,
                notificationSpec = UpdateNotificationSpec(
                    channelId = "arthur_updates",
                    channelName = getString(R.string.update_available_title),
                    smallIcon = R.drawable.ic_sparkle,
                    title = getString(R.string.update_available_title),
                    message = getString(R.string.update_available_message),
                    launchActivityClass = MainActivity::class.java,
                ),
            )
        }
    }

    private val tvUpdateChecker by lazy { TvUpdateChecker(applicationContext) }

    private val updateResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { /* cancel / failure: no-op */ }

    private val pairingRequested = mutableStateOf(false)
    private val pairingHostHint = mutableStateOf<String?>(null)
    private val pairingPortHint = mutableStateOf(LanPairingServer.DEFAULT_PORT)
    private val pairingAutoPush = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        val isTelevision = this.isTelevision

        if (BuildConfig.IS_PLAYSTORE_DISTRIBUTION) {
            if (isTelevision) {
                // Notice-only: never download/install; skip Ambient overlays.
                tvUpdateChecker.checkAtStartup()
            } else {
                inAppUpdateHelper?.consumeLaunchIntent(intent)
                inAppUpdateHelper?.checkForUpdate()
            }
        }
        handleDeepLinkIntent(intent)
        maybeOpenPairingFromIntent(intent)

        setContent {
            ArthurTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val phoneHelper = inAppUpdateHelper
                    val tvShowNotice by tvUpdateChecker.showNotice.collectAsState()
                    val tvAvailability by tvUpdateChecker.availability.collectAsState()
                    val tvManualFeedback by tvUpdateChecker.manualFeedback.collectAsState()
                    val phoneInstallFlow = remember(phoneHelper) {
                        phoneHelper?.installStatus
                            ?: kotlinx.coroutines.flow.MutableStateFlow(InstallStatus.UNKNOWN)
                    }
                    val phoneInstallStatus by phoneInstallFlow.collectAsState()
                    val isPhoneUpdateInProgress =
                        phoneHelper != null && (
                            phoneInstallStatus == InstallStatus.PENDING ||
                                phoneInstallStatus == InstallStatus.DOWNLOADING ||
                                phoneInstallStatus == InstallStatus.INSTALLING
                            )
                    val tvUpdateSubtitle = remember(tvAvailability) {
                        val info = tvAvailability
                        when {
                            info == null || !info.available -> null
                            info.availableVersionCode > 0 ->
                                getString(
                                    R.string.settings_check_update_available_version,
                                    info.availableVersionCode.toString(),
                                )
                            else -> getString(R.string.settings_check_update_available)
                        }
                    }
                    val tvNoticeMessage = remember(tvAvailability) {
                        val code = tvAvailability?.availableVersionCode ?: 0
                        if (code > 0) {
                            getString(
                                R.string.update_available_tv_message_version,
                                code.toString(),
                            )
                        } else {
                            getString(R.string.update_available_tv_message)
                        }
                    }

                    if (phoneHelper != null) {
                        PhoneInAppUpdateEffects(
                            helper = phoneHelper,
                            updateResultLauncher = updateResultLauncher,
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        var showEditor by remember { mutableStateOf(false) }
                        var showSettings by remember { mutableStateOf(false) }
                        var showMarketplace by remember { mutableStateOf(false) }
                        var showPaywall by remember { mutableStateOf(false) }
                        var showUniversePicker by remember { mutableStateOf(false) }
                        var showPairing by pairingRequested
                        var marketplaceHighlight by remember { mutableStateOf<String?>(null) }
                        var pendingOpenPack by remember { mutableStateOf<PackSelection?>(null) }
                        val activeUniverse by universeSettings.activeUniverse.collectAsState()
                        var soundPlayerSelection by remember {
                            mutableStateOf<PackSelection?>(null)
                        }
                        var neuralRoute by remember {
                            mutableStateOf<NeuralMusicRoute?>(null)
                        }
                        var catalogEpoch by remember { mutableStateOf(0) }
                        val simulatePremium by developerSettings.simulatePremium.collectAsState()
                        val simulateAllPacks by developerSettings.simulateAllPacks.collectAsState()
                        val verbose by developerSettings.verbose.collectAsState()
                        val phoneIntervalMs by rotationSettings.phoneIntervalMs.collectAsState()
                        val tvIntervalMs by rotationSettings.tvIntervalMs.collectAsState()
                        val autoIntervalMs by rotationSettings.autoIntervalMs.collectAsState()
                        val tvTargetFps by rotationSettings.tvTargetFps.collectAsState()
                        val wifiOnlyRemoteStills by rotationSettings.wifiOnlyRemoteStills.collectAsState()
                        val showQuotes by quoteSettings.showQuotes.collectAsState()
                        val quoteProvider by quoteSettings.provider.collectAsState()
                        val ambientSoundEnabled by ambientAudioSettings.enabled.collectAsState()
                        val ambientSoundVolume by ambientAudioSettings.volume.collectAsState()
                        val ambientSoundCharacter by ambientAudioSettings.character.collectAsState()
                        val ambientSoundStylePreference by ambientAudioSettings.stylePreference.collectAsState()
                        val ambientSoundComplexity by ambientAudioSettings.complexity.collectAsState()
                        val activeEntitlements by purchases.activeEntitlementIds.collectAsState()
                        val isPremium = premium.isPremium
                        fun openMarketplace(packId: String?) {
                            if (packId != null && MarketplaceCatalog.byId(packId)?.genartTopicSuffix != null) {
                                universeSettings.setActiveUniverse(ArtUniverse.Generative)
                            }
                            marketplaceHighlight = packId
                            showMarketplace = true
                        }

                        // Overlay priority = stack order (top first). Parent flags stay set so
                        // dismiss / system back returns to the previous overlay, not the Control Plane.
                        when {
                            activeUniverse == null || showUniversePicker -> {
                                UniversePickerScreen(
                                    onUniverseChosen = { universe ->
                                        val isFirst = activeUniverse == null
                                        universeSettings.setActiveUniverse(
                                            universe,
                                            isFirstSelection = isFirst,
                                        )
                                        if (isFirst) {
                                            UniverseAnalytics.selected(firebaseAnalytics, universe)
                                        } else {
                                            UniverseAnalytics.switched(firebaseAnalytics, universe)
                                        }
                                        showUniversePicker = false
                                    },
                                )
                            }
                            showPaywall -> {
                                PremiumPaywallScreen(
                                    purchases = purchases,
                                    onDismiss = { showPaywall = false },
                                    onPurchaseSuccess = {
                                        showPaywall = false
                                        catalogEpoch++
                                    },
                                )
                            }
                            showPairing -> {
                                if (isTelevision) {
                                    TvLanPairingHostScreen(
                                        onDismiss = { pairingRequested.value = false },
                                        onRotationReceived = { pool ->
                                            startPairedAmbient(pool)
                                            pairingRequested.value = false
                                        },
                                    )
                                } else {
                                    PhoneLanPairingScreen(
                                        contentEngine = contentEngine,
                                        pairingPrefs = lanPairingPrefs,
                                        initialHost = pairingHostHint.value,
                                        initialPort = pairingPortHint.value,
                                        autoPush = pairingAutoPush.value,
                                        onDismiss = {
                                            pairingRequested.value = false
                                            pairingHostHint.value = null
                                            pairingPortHint.value = LanPairingServer.DEFAULT_PORT
                                            pairingAutoPush.value = false
                                        },
                                    )
                                }
                            }
                            neuralRoute != null && !isTelevision && FeatureFlag.musicEnabled -> {
                                NeuralMusicHost(
                                    route = neuralRoute!!,
                                    onRouteChange = { neuralRoute = it },
                                    audioSettings = ambientAudioSettings,
                                )
                            }
                            soundPlayerSelection != null && FeatureFlag.musicEnabled -> {
                                SoundPlayerScreen(
                                    selection = soundPlayerSelection!!,
                                    onDismiss = { soundPlayerSelection = null },
                                    audioSettings = ambientAudioSettings,
                                )
                            }
                            showMarketplace -> {
                                MarketplaceScreen(
                                    ownership = packOwnership,
                                    purchases = purchases,
                                    contentEngine = contentEngine,
                                    isPremium = isPremium,
                                    activeUniverse = activeUniverse ?: ArtUniverse.Gallery,
                                    onUniverseChange = { universe ->
                                        universeSettings.setActiveUniverse(universe)
                                        UniverseAnalytics.switched(firebaseAnalytics, universe)
                                    },
                                    onDismiss = {
                                        showMarketplace = false
                                        marketplaceHighlight = null
                                        catalogEpoch++
                                    },
                                    onOpenOwnedPack = { selection ->
                                        pendingOpenPack = selection
                                        showMarketplace = false
                                        showSettings = false
                                        marketplaceHighlight = null
                                        catalogEpoch++
                                    },
                                    onOpenPaywall = { showPaywall = true },
                                    highlightPackId = marketplaceHighlight,
                                    canPurchaseOnDevice = true,
                                )
                            }
                            showSettings -> {
                                SettingsScreen(
                                    onDismiss = { showSettings = false },
                                    isPremium = isPremium,
                                    showDeveloper = BuildConfig.DEBUG_DEV,
                                    simulatePremium = simulatePremium,
                                    onSimulatePremiumChange = developerSettings::setSimulatePremium,
                                    simulateAllPacks = simulateAllPacks,
                                    onSimulateAllPacksChange = developerSettings::setSimulateAllPacks,
                                    verbose = verbose,
                                    onVerboseChange = developerSettings::setVerbose,
                                    phoneIntervalMs = phoneIntervalMs,
                                    onPhoneIntervalChange = rotationSettings::setPhoneIntervalMs,
                                    tvIntervalMs = tvIntervalMs,
                                    onTvIntervalChange = rotationSettings::setTvIntervalMs,
                                    autoIntervalMs = autoIntervalMs,
                                    onAutoIntervalChange = rotationSettings::setAutoIntervalMs,
                                    tvTargetFps = tvTargetFps,
                                    onTvTargetFpsChange = rotationSettings::setTvTargetFps,
                                    wifiOnlyRemoteStills = wifiOnlyRemoteStills,
                                    onWifiOnlyRemoteStillsChange = rotationSettings::setWifiOnlyRemoteStills,
                                    showQuotes = showQuotes,
                                    onShowQuotesChange = quoteSettings::setShowQuotes,
                                    quoteProvider = quoteProvider,
                                    onQuoteProviderChange = quoteSettings::setProvider,
                                    ambientSoundEnabled = ambientSoundEnabled,
                                    onAmbientSoundEnabledChange = ambientAudioSettings::setEnabled,
                                    ambientSoundVolume = ambientSoundVolume,
                                    onAmbientSoundVolumeChange = ambientAudioSettings::setVolume,
                                    ambientSoundCharacter = ambientSoundCharacter,
                                    onAmbientSoundCharacterChange = ambientAudioSettings::setCharacter,
                                    ambientSoundStylePreference = ambientSoundStylePreference,
                                    onAmbientSoundStylePreferenceChange = ambientAudioSettings::setStylePreference,
                                    ambientSoundComplexity = ambientSoundComplexity,
                                    onAmbientSoundComplexityChange = ambientAudioSettings::setComplexity,
                                    deviantArtUsername = stockPhotoSettings.deviantArtUsername,
                                    onDeviantArtUsernameChange = { stockPhotoSettings.deviantArtUsername = it },
                                    deviantArtPassword = stockPhotoSettings.deviantArtPassword,
                                    onDeviantArtPasswordChange = { stockPhotoSettings.deviantArtPassword = it },
                                    onCheckForUpdate = {
                                        if (isTelevision) {
                                            tvUpdateChecker.checkManual()
                                        } else {
                                            inAppUpdateHelper?.checkForUpdate(manual = true)
                                        }
                                    },
                                    checkForUpdateSubtitle = if (isTelevision) {
                                        tvUpdateSubtitle
                                    } else {
                                        null
                                    },
                                    onOpenMarketplace = { openMarketplace(it) },
                                    onOpenUniversePicker = {
                                        showSettings = false
                                        showUniversePicker = true
                                    },
                                    onOpenPaywall = { showPaywall = true },
                                    onOpenPairing = { pairingRequested.value = true },
                                )
                            }
                            showEditor && !isTelevision -> {
                                CustomFractalEditorScreen(
                                    isPremium = packOwnership.ownsCustomFractal(),
                                    onSave = { params ->
                                        val art = customFractalStore.save(params)
                                        catalogEpoch++
                                        art
                                    },
                                    onClose = { showEditor = false },
                                    onRequestPremium = {
                                        marketplaceHighlight = MarketplaceCatalog.genartPackId(
                                            GenartPackTopics.CUSTOM,
                                        )
                                        showMarketplace = true
                                    },
                                )
                            }
                            else -> {
                                key(
                                    catalogEpoch,
                                    isPremium,
                                    packOwnership.ownsPersonalPhotos(),
                                    simulateAllPacks,
                                    activeEntitlements,
                                ) {
                                    ControlPlaneScreen(
                                        contentEngine = contentEngine,
                                        stockPhotoSettings = stockPhotoSettings,
                                        museumSearchSettings = museumSearchSettings,
                                        screensaverSettings = screensaverSettings,
                                        universeSettings = universeSettings,
                                        packOwnership = packOwnership,
                                        initialOpenPack = pendingOpenPack,
                                        onInitialOpenPackConsumed = { pendingOpenPack = null },
                                        onOpenMarketplace = { openMarketplace(it) },
                                        onOpenSoundPlayer = if (FeatureFlag.musicEnabled) {
                                            { selection -> soundPlayerSelection = selection }
                                        } else {
                                            null
                                        },
                                        onOpenNeuralMusic = if (isTelevision || !FeatureFlag.musicEnabled) {
                                            null
                                        } else {
                                            { selection ->
                                                selection.neuralPackIdOrNull()?.let { packId ->
                                                    neuralRoute = NeuralMusicRoute.Hub(packId)
                                                }
                                            }
                                        },
                                        onStartAmbient = { artwork, pool, renewSourceIds ->
                                            AmbientRotationLaunch.prepare(pool, renewSourceIds)
                                            startActivity(
                                                AmbientActivity.intent(
                                                    this@MainActivity,
                                                    artwork,
                                                    rotate = pool.size >= 2,
                                                ),
                                            )
                                        },
                                        onCreateCustomFractal = if (isTelevision) {
                                            null
                                        } else {
                                            { showEditor = true }
                                        },
                                        onOpenSettings = { showSettings = true },
                                    )
                                }
                            }
                        }

                        if (isPhoneUpdateInProgress) {
                            UpdateInProgressBanner(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(),
                            )
                        }

                        if (verbose) {
                            ArthurDebugLogOverlay(
                                debugLogger = debugLogger,
                                cacheController = httpCacheController,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 80.dp),
                            )
                        }
                    }

                    if (isTelevision && tvShowNotice) {
                        UpdateAvailableDialog(
                            onCancel = { tvUpdateChecker.dismissNotice() },
                            onUpdate = {
                                val opened = PlayStoreUpdates.openAppListing(this@MainActivity)
                                if (!opened) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        R.string.update_play_store_unavailable,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                // Keep notice until OK / Back so dismiss persists only then.
                            },
                            messageText = tvNoticeMessage,
                            dismissLabelResId = R.string.update_check_ok,
                            tvNoticeOnly = true,
                            showPlayStoreAction = true,
                        )
                    }

                    if (isTelevision) {
                        when (val feedback = tvManualFeedback) {
                            is TvManualCheckFeedback.UpToDate -> {
                                UpdateCheckFeedbackDialog(
                                    isError = false,
                                    onDismiss = { tvUpdateChecker.clearManualFeedback() },
                                )
                            }
                            is TvManualCheckFeedback.Failed -> {
                                UpdateCheckFeedbackDialog(
                                    isError = true,
                                    errorMessage = feedback.message.ifBlank {
                                        getString(R.string.update_check_error_message)
                                    },
                                    onDismiss = { tvUpdateChecker.clearManualFeedback() },
                                )
                            }
                            is TvManualCheckFeedback.Available,
                            TvManualCheckFeedback.None,
                            -> Unit
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        inAppUpdateHelper?.consumeLaunchIntent(intent)
        handleDeepLinkIntent(intent)
        maybeOpenPairingFromIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        if (intent.action == android.content.Intent.ACTION_VIEW) {
            if (uriWantsPairing(uri)) return
            val isAmbient = uri.host == "ambient" ||
                uri.path?.contains("/ambient") == true ||
                uri.getQueryParameter("mode") == "ambient" ||
                uri.getQueryParameter("artwork_id") != null ||
                uri.getQueryParameter("id") != null
            if (isAmbient) {
                val ambientIntent = android.content.Intent(this, AmbientActivity::class.java).apply {
                    data = uri
                }
                startActivity(ambientIntent)
            }
        }
    }

    private fun maybeOpenPairingFromIntent(intent: android.content.Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != android.content.Intent.ACTION_VIEW) return
        if (!uriWantsPairing(uri)) return
        val target = PairingDeepLink.parse(uri)
        pairingHostHint.value = target?.host
        pairingPortHint.value = target?.port ?: LanPairingServer.DEFAULT_PORT
        pairingAutoPush.value = target != null
        pairingRequested.value = true
    }

    private fun startPairedAmbient(pool: List<Artwork>) {
        if (pool.isEmpty()) return
        AmbientRotationLaunch.prepare(pool, renewSourceIds = null)
        startActivity(
            AmbientActivity.intent(
                this,
                pool.first(),
                rotate = pool.size >= 2,
            ),
        )
    }

    override fun onResume() {
        super.onResume()
        val helper = inAppUpdateHelper ?: return
        if (helper.installStatus.value == InstallStatus.DOWNLOADED) {
            helper.completeUpdate()
        }
    }

    override fun onDestroy() {
        inAppUpdateHelper?.unregister()
        super.onDestroy()
    }
}

/**
 * Phone-only flexible in-app update dialogs + auto-start. Banner lives in [MainActivity]'s
 * main [Box] so this composable never covers the control plane.
 */
@androidx.compose.runtime.Composable
private fun PhoneInAppUpdateEffects(
    helper: InAppUpdateHelper,
    updateResultLauncher: androidx.activity.result.ActivityResultLauncher<androidx.activity.result.IntentSenderRequest>,
) {
    val updateAvailable by helper.updateAvailable.collectAsState()
    val autoStartUpdate by helper.autoStartUpdate.collectAsState()
    val checkFeedback by helper.checkFeedback.collectAsState()

    LaunchedEffect(updateAvailable, autoStartUpdate) {
        if (autoStartUpdate && updateAvailable != null) {
            helper.maybeAutoStartUpdate(updateResultLauncher)
        }
    }

    // Notification tap auto-starts; skip the confirm dialog in that path.
    val dialogUpdate = updateAvailable?.takeUnless { autoStartUpdate }
    dialogUpdate?.let { info ->
        UpdateAvailableDialog(
            onCancel = { helper.dismissUpdate() },
            onUpdate = { helper.startUpdate(info, updateResultLauncher) },
        )
    }

    when (val feedback = checkFeedback) {
        is CheckFeedback.UpToDate -> {
            UpdateCheckFeedbackDialog(
                isError = false,
                onDismiss = { helper.resetCheckFeedback() },
            )
        }
        is CheckFeedback.Error -> {
            UpdateCheckFeedbackDialog(
                isError = true,
                errorMessage = feedback.message,
                onDismiss = { helper.resetCheckFeedback() },
            )
        }
        CheckFeedback.None -> Unit
    }
}

internal fun uriWantsPairing(uri: android.net.Uri): Boolean =
    PairingDeepLink.wantsPairing(uri)
