package fr.geoking.arthur.ui.screens

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextField
import fr.geoking.arthur.FeatureFlag
import fr.geoking.arthur.audio.MusicStyle
import fr.geoking.arthur.audio.engines.ModelDownloadState
import fr.geoking.arthur.audio.engines.NeuralModelDownloader
import fr.geoking.arthur.shared.audio.NeuralEngineType
import kotlinx.coroutines.flow.MutableStateFlow
import fr.geoking.arthur.source.AmbientAudioCharacter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.widget.Toast
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import fr.geoking.arthur.BuildConfig
import fr.geoking.arthur.R
import fr.geoking.arthur.UsedApisList
import fr.geoking.arthur.auto.AmbientAlbumArt
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.shared.error.ErrorCategory
import fr.geoking.arthur.ui.screens.sandbox.MusicLlmSandboxScreen
import fr.geoking.arthur.shared.error.ErrorItem
import fr.geoking.arthur.shared.error.ErrorLogger
import fr.geoking.arthur.source.ArtworkImageCache
import fr.geoking.arthur.source.HttpCacheController
import fr.geoking.arthur.source.QuoteProvider
import fr.geoking.arthur.source.RotationSettings
import fr.geoking.arthur.ui.components.isFocused
import fr.geoking.arthur.ui.components.isTelevisionUi
import fr.geoking.arthur.ui.components.observeTvFocus
import fr.geoking.arthur.ui.components.rememberTvFocusState
import fr.geoking.arthur.ui.components.tvFocusHighlight
import fr.geoking.arthur.ui.components.tvFocusedContainerColor
import fr.geoking.arthur.ui.components.tvFocusedContentColor
import android.text.format.Formatter
import org.koin.core.context.GlobalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WebsiteUrl = "https://arthur.geoking.fr"
private const val PrivacyUrl = "https://arthur.geoking.fr/privacy.html"
private const val TermsUrl = "https://arthur.geoking.fr/terms.html"

fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    color: Color = Color.Gray,
): Modifier = drawWithContent {
    drawContent()
    val firstVisibleElementIndex = state.layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: return@drawWithContent
    val totalItemsCount = state.layoutInfo.totalItemsCount
    if (totalItemsCount == 0) return@drawWithContent

    val visibleItemsCount = state.layoutInfo.visibleItemsInfo.size
    if (visibleItemsCount >= totalItemsCount) return@drawWithContent

    val elementHeight = size.height / totalItemsCount
    val scrollbarOffsetY = firstVisibleElementIndex * elementHeight
    val scrollbarHeight = visibleItemsCount * elementHeight

    drawRoundRect(
        color = color,
        topLeft = Offset(size.width - width.toPx(), scrollbarOffsetY),
        size = Size(width.toPx(), scrollbarHeight),
        cornerRadius = CornerRadius(width.toPx() / 2, width.toPx() / 2),
    )
}

enum class SettingsScreenPage {
    Main,
    RotationInterval,
    PhoneRotationInterval,
    TvRotationInterval,
    AutoRotationInterval,
    TvTargetFps,
    QuoteProvider,
    AmbientSound,
    NeuralModels,
    DeviantArtCredentials,
    About,
    Licenses,
    Developer,
    DeveloperErrorLog,
    MusicSandbox,
    RoyaltyFreeMusic,
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsScreen(
    onDismiss: () -> Unit,
    isPremium: Boolean = false,
    showDeveloper: Boolean = BuildConfig.DEBUG_DEV,
    simulatePremium: Boolean = true,
    onSimulatePremiumChange: (Boolean) -> Unit = {},
    simulateAllPacks: Boolean = true,
    onSimulateAllPacksChange: (Boolean) -> Unit = {},
    verbose: Boolean = false,
    onVerboseChange: (Boolean) -> Unit = {},
    phoneIntervalMs: Long = AmbientAlbumArt.ROTATION_INTERVAL_MS,
    onPhoneIntervalChange: (Long) -> Unit = {},
    tvIntervalMs: Long = AmbientAlbumArt.ROTATION_INTERVAL_MS,
    onTvIntervalChange: (Long) -> Unit = {},
    autoIntervalMs: Long = AmbientAlbumArt.ROTATION_INTERVAL_MS,
    onAutoIntervalChange: (Long) -> Unit = {},
    tvTargetFps: Int = RotationSettings.DEFAULT_TV_TARGET_FPS,
    onTvTargetFpsChange: (Int) -> Unit = {},
    wifiOnlyRemoteStills: Boolean = false,
    onWifiOnlyRemoteStillsChange: (Boolean) -> Unit = {},
    showQuotes: Boolean = true,
    onShowQuotesChange: (Boolean) -> Unit = {},
    quoteProvider: QuoteProvider = QuoteProvider.ZenQuotes,
    onQuoteProviderChange: (QuoteProvider) -> Unit = {},
    ambientSoundEnabled: Boolean = false,
    onAmbientSoundEnabledChange: (Boolean) -> Unit = {},
    ambientSoundVolume: Float = 0.5f,
    onAmbientSoundVolumeChange: (Float) -> Unit = {},
    ambientSoundCharacter: AmbientAudioCharacter = AmbientAudioCharacter.Melody,
    onAmbientSoundCharacterChange: (AmbientAudioCharacter) -> Unit = {},
    ambientSoundStylePreference: MusicStyle? = null,
    onAmbientSoundStylePreferenceChange: (MusicStyle?) -> Unit = {},
    ambientSoundComplexity: Float = 0.55f,
    onAmbientSoundComplexityChange: (Float) -> Unit = {},
    deviantArtUsername: String = "",
    onDeviantArtUsernameChange: (String) -> Unit = {},
    deviantArtPassword: String = "",
    onDeviantArtPasswordChange: (String) -> Unit = {},
    onCheckForUpdate: (() -> Unit)? = null,
    /** TV: optional subtitle when a newer version is known (notice-only). */
    checkForUpdateSubtitle: String? = null,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)? = null,
    onOpenUniversePicker: (() -> Unit)? = null,
    onOpenPaywall: (() -> Unit)? = null,
    onOpenPairing: (() -> Unit)? = null,
    initialScreenStack: List<SettingsScreenPage>? = null,
    onInitialRouteConsumed: () -> Unit = {},
    errorLogger: ErrorLogger? = null,
) {
    val activeErrorLogger = remember(errorLogger) {
        errorLogger ?: runCatching { GlobalContext.get().get<ErrorLogger>() }.getOrNull()
            ?: ErrorLogger()
    }
    var screenStack by remember { mutableStateOf(listOf(SettingsScreenPage.Main)) }
    val currentScreen = screenStack.last()
    /** TV: restore focus to this main-menu row after Back from a sub-screen. */
    var mainMenuRestoreFocusTag by remember { mutableStateOf<String?>(null) }
    /** TV: restore focus inside RotationInterval menu after Back from phone/tv/auto. */
    var rotationMenuRestoreFocusTag by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialScreenStack) {
        val stack = initialScreenStack
        if (stack != null && stack.isNotEmpty()) {
            screenStack = stack
            onInitialRouteConsumed()
        }
    }

    BackHandler {
        if (screenStack.size > 1) {
            screenStack = screenStack.dropLast(1)
        } else {
            onDismiss()
        }
    }

    Scaffold(
        modifier = Modifier.testTag("settings_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentScreen) {
                            SettingsScreenPage.Main -> stringResource(R.string.screen_settings)
                            SettingsScreenPage.RotationInterval,
                            SettingsScreenPage.PhoneRotationInterval,
                            SettingsScreenPage.TvRotationInterval,
                            SettingsScreenPage.AutoRotationInterval ->
                                stringResource(R.string.screen_rotation_interval)
                            SettingsScreenPage.TvTargetFps ->
                                stringResource(R.string.settings_tv_target_fps)
                            SettingsScreenPage.QuoteProvider ->
                                stringResource(R.string.settings_quote_provider)
                            SettingsScreenPage.AmbientSound ->
                                stringResource(R.string.settings_ambient_sound)
                            SettingsScreenPage.NeuralModels ->
                                stringResource(R.string.settings_neural_models)
                            SettingsScreenPage.DeviantArtCredentials -> "DeviantArt Credentials"
                            SettingsScreenPage.About -> stringResource(R.string.screen_about)
                            SettingsScreenPage.Licenses -> stringResource(R.string.screen_licenses)
                            SettingsScreenPage.Developer -> stringResource(R.string.screen_developer)
                            SettingsScreenPage.DeveloperErrorLog -> stringResource(R.string.dev_errors_list)
                            SettingsScreenPage.MusicSandbox -> "AI Music Sandbox (POC)"
                            SettingsScreenPage.RoyaltyFreeMusic -> stringResource(R.string.screen_dev_royalty_free_music)
                        },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (screenStack.size > 1) {
                                screenStack = screenStack.dropLast(1)
                            } else {
                                onDismiss()
                            }
                        },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (currentScreen) {
                SettingsScreenPage.Main -> MainMenu(
                    isPremium = isPremium,
                    showDeveloper = showDeveloper,
                    phoneIntervalMs = phoneIntervalMs,
                    tvIntervalMs = tvIntervalMs,
                    autoIntervalMs = autoIntervalMs,
                    wifiOnlyRemoteStills = wifiOnlyRemoteStills,
                    onWifiOnlyRemoteStillsChange = onWifiOnlyRemoteStillsChange,
                    showQuotes = showQuotes,
                    onShowQuotesChange = onShowQuotesChange,
                    quoteProvider = quoteProvider,
                    ambientSoundEnabled = ambientSoundEnabled,
                    onCheckForUpdate = onCheckForUpdate,
                    checkForUpdateSubtitle = checkForUpdateSubtitle,
                    onOpenMarketplace = onOpenMarketplace,
                    onOpenUniversePicker = onOpenUniversePicker,
                    onOpenPaywall = onOpenPaywall,
                    onOpenPairing = onOpenPairing,
                    restoreFocusTag = mainMenuRestoreFocusTag,
                    onRestoreFocusConsumed = { mainMenuRestoreFocusTag = null },
                    onNavigate = { page, originTag ->
                        mainMenuRestoreFocusTag = originTag
                        screenStack = screenStack + page
                    },
                )
                SettingsScreenPage.RotationInterval -> RotationIntervalSelectionMenu(
                    phoneIntervalMs = phoneIntervalMs,
                    tvIntervalMs = tvIntervalMs,
                    autoIntervalMs = autoIntervalMs,
                    tvTargetFps = tvTargetFps,
                    restoreFocusTag = rotationMenuRestoreFocusTag,
                    onRestoreFocusConsumed = { rotationMenuRestoreFocusTag = null },
                    onNavigate = { page, originTag ->
                        rotationMenuRestoreFocusTag = originTag
                        screenStack = screenStack + page
                    },
                )
                SettingsScreenPage.PhoneRotationInterval -> RotationIntervalContent(
                    selectedMs = phoneIntervalMs,
                    onSelect = onPhoneIntervalChange,
                )
                SettingsScreenPage.TvRotationInterval -> RotationIntervalContent(
                    selectedMs = tvIntervalMs,
                    onSelect = onTvIntervalChange,
                )
                SettingsScreenPage.AutoRotationInterval -> RotationIntervalContent(
                    selectedMs = autoIntervalMs,
                    onSelect = onAutoIntervalChange,
                )
                SettingsScreenPage.TvTargetFps -> TvTargetFpsContent(
                    selectedFps = tvTargetFps,
                    onSelect = onTvTargetFpsChange,
                )
                SettingsScreenPage.QuoteProvider -> QuoteProviderContent(
                    selected = quoteProvider,
                    onSelect = onQuoteProviderChange,
                )
                SettingsScreenPage.AmbientSound -> {
                    val isTelevision =
                        LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK ==
                            Configuration.UI_MODE_TYPE_TELEVISION
                    AmbientSoundContent(
                        enabled = ambientSoundEnabled,
                        onEnabledChange = onAmbientSoundEnabledChange,
                        volume = ambientSoundVolume,
                        onVolumeChange = onAmbientSoundVolumeChange,
                        // TV: system volume + no sliders (D-pad). Phone keeps continuous sliders.
                        showVolume = !isTelevision,
                        useDiscreteComplexity = isTelevision,
                        character = ambientSoundCharacter,
                        onCharacterChange = onAmbientSoundCharacterChange,
                        stylePreference = ambientSoundStylePreference,
                        onStylePreferenceChange = onAmbientSoundStylePreferenceChange,
                        complexity = ambientSoundComplexity,
                        onComplexityChange = onAmbientSoundComplexityChange,
                        onOpenMarketplace = onOpenMarketplace,
                    )
                }
                SettingsScreenPage.NeuralModels -> NeuralModelsDownloadManagerContent()
                SettingsScreenPage.DeviantArtCredentials -> DeviantArtCredentialsContent(
                    username = deviantArtUsername,
                    password = deviantArtPassword,
                    onUsernameChange = onDeviantArtUsernameChange,
                    onPasswordChange = onDeviantArtPasswordChange,
                )
                SettingsScreenPage.About -> AboutContent(
                    onOpenLicenses = { screenStack = screenStack + SettingsScreenPage.Licenses },
                )
                SettingsScreenPage.Licenses -> LicensesContent()
                SettingsScreenPage.Developer -> DeveloperContent(
                    simulatePremium = simulatePremium,
                    onSimulatePremiumChange = onSimulatePremiumChange,
                    simulateAllPacks = simulateAllPacks,
                    onSimulateAllPacksChange = onSimulateAllPacksChange,
                    verbose = verbose,
                    onVerboseChange = onVerboseChange,
                    onOpenErrorLog = { screenStack = screenStack + SettingsScreenPage.DeveloperErrorLog },
                    onOpenSandbox = { screenStack = screenStack + SettingsScreenPage.MusicSandbox },
                    onOpenRoyaltyFreeMusic = { screenStack = screenStack + SettingsScreenPage.RoyaltyFreeMusic },
                )
                SettingsScreenPage.MusicSandbox -> MusicLlmSandboxScreen(
                    onBack = {
                        if (screenStack.size > 1) {
                            screenStack = screenStack.dropLast(1)
                        } else {
                            onDismiss()
                        }
                    },
                )
                SettingsScreenPage.RoyaltyFreeMusic -> fr.geoking.arthur.ui.screens.sandbox.RoyaltyFreeMusicScreen()
                SettingsScreenPage.DeveloperErrorLog -> DeveloperErrorLogScreen(
                    errorLogger = activeErrorLogger,
                )
            }
        }
    }
}

@Composable
private fun MainMenu(
    isPremium: Boolean,
    showDeveloper: Boolean,
    phoneIntervalMs: Long,
    tvIntervalMs: Long,
    autoIntervalMs: Long,
    wifiOnlyRemoteStills: Boolean,
    onWifiOnlyRemoteStillsChange: (Boolean) -> Unit,
    showQuotes: Boolean,
    onShowQuotesChange: (Boolean) -> Unit,
    quoteProvider: QuoteProvider,
    ambientSoundEnabled: Boolean,
    onCheckForUpdate: (() -> Unit)?,
    checkForUpdateSubtitle: String? = null,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)?,
    onOpenUniversePicker: (() -> Unit)?,
    onOpenPaywall: (() -> Unit)?,
    onOpenPairing: (() -> Unit)?,
    restoreFocusTag: String? = null,
    onRestoreFocusConsumed: () -> Unit = {},
    onNavigate: (SettingsScreenPage, originTag: String) -> Unit,
) {
    val isTelevision = isTelevisionUi()
    val firstItemFocus = remember { FocusRequester() }
    val restoreFocus = remember { FocusRequester() }
    fun rowFocus(tag: String): FocusRequester? = when {
        restoreFocusTag == tag -> restoreFocus
        else -> null
    }
    val inputModeManager = androidx.compose.ui.platform.LocalInputModeManager.current
    // Runs once per MainMenu composition. Do NOT key on restoreFocusTag: clearing it
    // after a successful restore must not re-focus the first row.
    LaunchedEffect(Unit) {
        if (!isTelevision) return@LaunchedEffect
        inputModeManager.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
        kotlinx.coroutines.delay(48)
        val restoreTag = restoreFocusTag
        if (restoreTag != null) {
            var restored = false
            repeat(8) {
                if (restored) return@repeat
                restored = runCatching { restoreFocus.requestFocus() }.getOrDefault(false)
                if (!restored) kotlinx.coroutines.delay(40)
            }
            onRestoreFocusConsumed()
            if (!restored) runCatching { firstItemFocus.requestFocus() }
        } else {
            runCatching { firstItemFocus.requestFocus() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // TV: slightly larger gutters for overscan + focus rings.
            .padding(if (isTelevision) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isPremium) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D4ED8)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color(0xFFFACC15),
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            stringResource(R.string.premium_active),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.premium_ux_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        } else if (onOpenPaywall != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                SettingsItem(
                    label = stringResource(R.string.premium_paywall_buy),
                    value = stringResource(R.string.premium_ux_subtitle),
                    onClick = onOpenPaywall,
                    modifier = Modifier.testTag("settings_open_paywall"),
                    focusRequester = firstItemFocus,
                )
            }
        }

        if (onOpenMarketplace != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                SettingsItem(
                    label = stringResource(R.string.marketplace_open),
                    value = stringResource(R.string.marketplace_subtitle),
                    onClick = { onOpenMarketplace(null) },
                    modifier = Modifier.testTag("settings_open_marketplace"),
                    focusRequester = if (isPremium || onOpenPaywall == null) firstItemFocus else null,
                )
            }
        }

        if (onOpenUniversePicker != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                SettingsItem(
                    label = stringResource(R.string.settings_change_universe),
                    value = stringResource(R.string.settings_change_universe_subtitle),
                    onClick = onOpenUniversePicker,
                    modifier = Modifier.testTag("settings_change_universe"),
                )
            }
        }

        if (onOpenPairing != null) {
            val isTelevision = LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK ==
                Configuration.UI_MODE_TYPE_TELEVISION
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                SettingsItem(
                    label = if (isTelevision) {
                        stringResource(R.string.pairing_tv_title)
                    } else {
                        stringResource(R.string.pairing_open)
                    },
                    value = if (isTelevision) {
                        stringResource(R.string.pairing_tv_subtitle)
                    } else {
                        stringResource(R.string.pairing_open_subtitle)
                    },
                    onClick = onOpenPairing,
                    modifier = Modifier.testTag("settings_open_pairing"),
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            SettingsItem(
                label = stringResource(R.string.screen_rotation_interval),
                value = "${stringResource(R.string.rotation_interval_phone)}: ${rotationIntervalLabel(phoneIntervalMs)}",
                onClick = {
                    onNavigate(SettingsScreenPage.RotationInterval, "settings_rotation_interval_row")
                },
                modifier = Modifier.testTag("settings_rotation_interval_row"),
                focusRequester = rowFocus("settings_rotation_interval_row")
                    ?: if (
                        isPremium && onOpenMarketplace == null && onOpenPaywall == null
                    ) {
                        firstItemFocus
                    } else if (!isPremium && onOpenPaywall == null && onOpenMarketplace == null) {
                        firstItemFocus
                    } else {
                        null
                    },
            )
            // TV: whole row is D-pad focusable (not only the tiny switch).
            val wifiFocus = rememberTvFocusState()
            val wifiFocused = wifiFocus.isFocused()
            Surface(
                onClick = { onWifiOnlyRemoteStillsChange(!wifiOnlyRemoteStills) },
                interactionSource = wifiFocus.interactionSource,
                shape = RoundedCornerShape(12.dp),
                color = if (wifiFocused) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .observeTvFocus(wifiFocus)
                    .tvFocusHighlight(
                        focused = wifiFocused,
                        shape = RoundedCornerShape(12.dp),
                        enableScale = false,
                    )
                    .testTag("settings_wifi_only_stills"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_wifi_only_stills),
                            style = MaterialTheme.typography.titleSmall,
                            color = tvFocusedContentColor(wifiFocused),
                        )
                        Text(
                            text = stringResource(R.string.settings_wifi_only_stills_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (wifiFocused) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Switch(
                        checked = wifiOnlyRemoteStills,
                        onCheckedChange = onWifiOnlyRemoteStillsChange,
                        // TV: row Surface owns focus; nested Switch must not trap D-pad.
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("settings_wifi_only_stills_switch"),
                    )
                }
            }
            ImageCacheSettingsRow()
            val quotesFocus = rememberTvFocusState()
            val quotesFocused = quotesFocus.isFocused()
            Surface(
                onClick = { onShowQuotesChange(!showQuotes) },
                interactionSource = quotesFocus.interactionSource,
                shape = RoundedCornerShape(12.dp),
                color = if (quotesFocused) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .observeTvFocus(quotesFocus)
                    .tvFocusHighlight(
                        focused = quotesFocused,
                        shape = RoundedCornerShape(12.dp),
                        enableScale = false,
                    )
                    .testTag("settings_show_quotes"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_show_quotes),
                            style = MaterialTheme.typography.titleSmall,
                            color = tvFocusedContentColor(quotesFocused),
                        )
                        Text(
                            text = stringResource(R.string.settings_show_quotes_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (quotesFocused) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Switch(
                        checked = showQuotes,
                        onCheckedChange = onShowQuotesChange,
                        modifier = Modifier
                            .focusProperties { canFocus = false }
                            .testTag("settings_show_quotes_switch"),
                    )
                }
            }
            SettingsItem(
                label = stringResource(R.string.settings_quote_provider),
                value = quoteProviderLabel(quoteProvider),
                onClick = {
                    onNavigate(SettingsScreenPage.QuoteProvider, "settings_quote_provider")
                },
                modifier = Modifier.testTag("settings_quote_provider"),
                focusRequester = rowFocus("settings_quote_provider"),
            )
            if (FeatureFlag.musicEnabled) {
                SettingsItem(
                    label = stringResource(R.string.settings_ambient_sound),
                    value = if (ambientSoundEnabled) {
                        stringResource(R.string.settings_ambient_sound_character_melody)
                    } else {
                        stringResource(R.string.settings_ambient_sound_subtitle)
                    },
                    onClick = {
                        onNavigate(SettingsScreenPage.AmbientSound, "settings_ambient_sound")
                    },
                    modifier = Modifier.testTag("settings_ambient_sound"),
                    focusRequester = rowFocus("settings_ambient_sound"),
                )
                SettingsItem(
                    label = stringResource(R.string.settings_neural_models),
                    value = stringResource(R.string.settings_neural_models_subtitle),
                    onClick = {
                        onNavigate(SettingsScreenPage.NeuralModels, "settings_neural_models")
                    },
                    modifier = Modifier.testTag("settings_neural_models"),
                    focusRequester = rowFocus("settings_neural_models"),
                )
            }
            SettingsItem(
                label = "DeviantArt Credentials",
                onClick = {
                    onNavigate(
                        SettingsScreenPage.DeviantArtCredentials,
                        "settings_deviantart",
                    )
                },
                modifier = Modifier.testTag("settings_deviantart"),
                focusRequester = rowFocus("settings_deviantart"),
            )
            if (onCheckForUpdate != null) {
                SettingsItem(
                    label = stringResource(R.string.settings_check_update),
                    value = checkForUpdateSubtitle,
                    onClick = onCheckForUpdate,
                    modifier = Modifier.testTag("settings_check_update"),
                    focusRequester = rowFocus("settings_check_update"),
                )
            }
            SettingsItem(
                label = stringResource(R.string.screen_about),
                value = stringResource(R.string.settings_about_subtitle),
                onClick = { onNavigate(SettingsScreenPage.About, "settings_about") },
                modifier = Modifier.testTag("settings_about"),
                focusRequester = rowFocus("settings_about"),
            )
            if (showDeveloper) {
                SettingsItem(
                    label = stringResource(R.string.screen_developer),
                    value = stringResource(R.string.settings_developer_subtitle),
                    onClick = {
                        onNavigate(SettingsScreenPage.Developer, "settings_developer")
                    },
                    modifier = Modifier.testTag("settings_developer"),
                    focusRequester = rowFocus("settings_developer"),
                )
            }
        }
    }
}

@Composable
private fun ImageCacheSettingsRow() {
    val context = LocalContext.current
    val imageCache = remember {
        runCatching { GlobalContext.get().get<ArtworkImageCache>() }.getOrNull()
    }
    val httpCache = remember {
        runCatching { GlobalContext.get().get<HttpCacheController>() }.getOrNull()
    }
    var revision by remember { mutableStateOf(0) }
    val entryCount = remember(revision) { imageCache?.entryCount() ?: 0 }
    val totalBytes = remember(revision) {
        (imageCache?.totalBytes() ?: 0L) + (httpCache?.stats()?.sizeBytes ?: 0L)
    }
    val sizeLabel = remember(totalBytes) {
        Formatter.formatShortFileSize(context, totalBytes)
    }
    val isTelevision = isTelevisionUi()
    val cacheFocus = rememberTvFocusState()
    val cacheFocused = cacheFocus.isFocused()
    val clearAction = {
        imageCache?.clearAll()
        httpCache?.clear()
        revision++
        Toast.makeText(
            context,
            context.getString(R.string.settings_image_cache_cleared),
            Toast.LENGTH_SHORT,
        ).show()
    }
    // TV: whole row is one focus target (Clear via OK); phone keeps a separate button.
    if (isTelevision) {
        Surface(
            // Keep focusable even when cache is unavailable (unit tests / cold start)
            // so D-pad Down never skips this row.
            onClick = { if (imageCache != null || httpCache != null) clearAction() },
            interactionSource = cacheFocus.interactionSource,
            shape = RoundedCornerShape(12.dp),
            color = if (cacheFocused) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                Color.Transparent
            },
            modifier = Modifier
                .fillMaxWidth()
                .observeTvFocus(cacheFocus)
                .tvFocusHighlight(
                    focused = cacheFocused,
                    shape = RoundedCornerShape(12.dp),
                    enableScale = false,
                )
                .testTag("settings_image_cache"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_image_cache),
                        style = MaterialTheme.typography.titleSmall,
                        color = tvFocusedContentColor(cacheFocused),
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_image_cache_subtitle,
                            sizeLabel,
                            entryCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cacheFocused) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("settings_image_cache_stats"),
                    )
                }
                Text(
                    text = stringResource(R.string.settings_image_cache_clear),
                    style = MaterialTheme.typography.labelLarge,
                    color = tvFocusedContentColor(cacheFocused),
                    modifier = Modifier.testTag("settings_image_cache_clear"),
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_image_cache"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = stringResource(R.string.settings_image_cache),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(
                        R.string.settings_image_cache_subtitle,
                        sizeLabel,
                        entryCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("settings_image_cache_stats"),
                )
            }
            TextButton(
                onClick = clearAction,
                enabled = imageCache != null,
                modifier = Modifier.testTag("settings_image_cache_clear"),
            ) {
                Text(stringResource(R.string.settings_image_cache_clear))
            }
        }
    }
}

@Composable
private fun RotationIntervalSelectionMenu(
    phoneIntervalMs: Long,
    tvIntervalMs: Long,
    autoIntervalMs: Long,
    tvTargetFps: Int,
    restoreFocusTag: String? = null,
    onRestoreFocusConsumed: () -> Unit = {},
    onNavigate: (SettingsScreenPage, originTag: String) -> Unit,
) {
    val isTelevision = isTelevisionUi()
    val firstItemFocus = remember { FocusRequester() }
    val restoreFocus = remember { FocusRequester() }
    fun rowFocus(tag: String): FocusRequester? =
        if (restoreFocusTag == tag) restoreFocus else null
    // Once per composition — see MainMenu note about not keying on restoreFocusTag.
    LaunchedEffect(Unit) {
        if (!isTelevision) return@LaunchedEffect
        kotlinx.coroutines.delay(48)
        val restoreTag = restoreFocusTag
        if (restoreTag != null) {
            var restored = false
            repeat(8) {
                if (restored) return@repeat
                restored = runCatching { restoreFocus.requestFocus() }.getOrDefault(false)
                if (!restored) kotlinx.coroutines.delay(40)
            }
            onRestoreFocusConsumed()
            if (!restored) runCatching { firstItemFocus.requestFocus() }
        } else {
            runCatching { firstItemFocus.requestFocus() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isTelevision) 24.dp else 16.dp)
            .testTag("settings_rotation_interval_menu"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_rotation_interval_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            SettingsItem(
                label = stringResource(R.string.rotation_interval_phone),
                value = rotationIntervalLabel(phoneIntervalMs),
                onClick = {
                    onNavigate(
                        SettingsScreenPage.PhoneRotationInterval,
                        "settings_rotation_phone",
                    )
                },
                modifier = Modifier.testTag("settings_rotation_phone"),
                focusRequester = rowFocus("settings_rotation_phone")
                    ?: if (isTelevision) firstItemFocus else null,
            )
            SettingsItem(
                label = stringResource(R.string.rotation_interval_tv),
                value = rotationIntervalLabel(tvIntervalMs),
                onClick = {
                    onNavigate(SettingsScreenPage.TvRotationInterval, "settings_rotation_tv")
                },
                modifier = Modifier.testTag("settings_rotation_tv"),
                focusRequester = rowFocus("settings_rotation_tv"),
            )
            SettingsItem(
                label = stringResource(R.string.settings_tv_target_fps),
                value = stringResource(R.string.settings_tv_target_fps_value, tvTargetFps),
                onClick = {
                    onNavigate(SettingsScreenPage.TvTargetFps, "settings_tv_target_fps")
                },
                modifier = Modifier.testTag("settings_tv_target_fps"),
                focusRequester = rowFocus("settings_tv_target_fps"),
            )
            if (FeatureFlag.androidAutoEnabled) {
                SettingsItem(
                    label = stringResource(R.string.rotation_interval_auto),
                    value = rotationIntervalLabel(autoIntervalMs),
                    onClick = {
                        onNavigate(
                            SettingsScreenPage.AutoRotationInterval,
                            "settings_rotation_auto",
                        )
                    },
                    modifier = Modifier.testTag("settings_rotation_auto"),
                    focusRequester = rowFocus("settings_rotation_auto"),
                )
            }
        }
    }
}

@Composable
private fun TvTargetFpsContent(
    selectedFps: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_tv_target_fps_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_tv_target_fps_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            RotationSettings.TV_TARGET_FPS_OPTIONS.forEach { fps ->
                val selected = fps == selectedFps
                ListItem(
                    modifier = Modifier
                        .clickable { onSelect(fps) }
                        .testTag("tv_target_fps_$fps"),
                    headlineContent = {
                        Text(
                            stringResource(R.string.settings_tv_target_fps_value, fps),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                    supportingContent = {
                        Text(
                            if (fps == 30) {
                                stringResource(R.string.settings_tv_target_fps_30_hint)
                            } else {
                                stringResource(R.string.settings_tv_target_fps_60_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RotationIntervalContent(
    selectedMs: Long,
    onSelect: (Long) -> Unit,
) {
    val isTelevision = isTelevisionUi()
    val firstOptionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (isTelevision) {
            runCatching { firstOptionFocus.requestFocus() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_rotation_interval"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_rotation_interval_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            RotationSettings.OPTIONS_MS.forEachIndexed { index, ms ->
                key(ms) {
                    val selected = ms == selectedMs
                    val intervalTag = "rotation_interval_$ms"
                    val focusState = rememberTvFocusState()
                    val focused = focusState.isFocused()
                    Surface(
                        onClick = { onSelect(ms) },
                        interactionSource = focusState.interactionSource,
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            focused -> MaterialTheme.colorScheme.primaryContainer
                            selected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTelevision && index == 0) {
                                    Modifier.focusRequester(firstOptionFocus)
                                } else {
                                    Modifier
                                },
                            )
                            .observeTvFocus(focusState)
                            .tvFocusHighlight(
                                focused = focused,
                                selected = selected && !focused,
                                shape = RoundedCornerShape(12.dp),
                                enableScale = false,
                            )
                            .testTag(intervalTag),
                    ) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    rotationIntervalLabel(ms),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tvFocusedContentColor(focused),
                                )
                            },
                            trailingContent = {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (focused) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rotationIntervalLabel(ms: Long): String {
    return if (ms < 60_000L) {
        stringResource(R.string.rotation_interval_seconds, (ms / 1_000L).toInt())
    } else {
        stringResource(R.string.rotation_interval_minutes, (ms / 60_000L).toInt())
    }
}

@Composable
private fun DeveloperContent(
    simulatePremium: Boolean,
    onSimulatePremiumChange: (Boolean) -> Unit,
    simulateAllPacks: Boolean = true,
    onSimulateAllPacksChange: (Boolean) -> Unit = {},
    verbose: Boolean = false,
    onVerboseChange: (Boolean) -> Unit = {},
    onOpenErrorLog: () -> Unit = {},
    onOpenSandbox: () -> Unit = {},
    onOpenRoyaltyFreeMusic: () -> Unit = {},
) {
    val isTelevision = isTelevisionUi()
    val firstSwitchFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (isTelevision) {
            runCatching { firstSwitchFocus.requestFocus() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_developer_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            // TV: whole row is D-pad focusable (nested Switch must not trap focus).
            DeveloperSwitchRow(
                checked = simulatePremium,
                onCheckedChange = onSimulatePremiumChange,
                title = stringResource(R.string.dev_simulate_premium),
                subtitle = stringResource(R.string.dev_simulate_premium_subtitle),
                rowTestTag = "dev_simulate_premium",
                switchTestTag = "dev_simulate_premium_switch",
                focusRequester = if (isTelevision) firstSwitchFocus else null,
            )
            DeveloperSwitchRow(
                checked = simulateAllPacks,
                onCheckedChange = onSimulateAllPacksChange,
                title = stringResource(R.string.dev_simulate_all_packs),
                subtitle = stringResource(R.string.dev_simulate_all_packs_subtitle),
                rowTestTag = "dev_simulate_all_packs",
                switchTestTag = "dev_simulate_all_packs_switch",
            )
            DeveloperSwitchRow(
                checked = verbose,
                onCheckedChange = onVerboseChange,
                title = stringResource(R.string.dev_verbose),
                subtitle = stringResource(R.string.dev_verbose_subtitle),
                rowTestTag = "dev_verbose",
                switchTestTag = "dev_verbose_switch",
            )

            SettingsItem(
                label = stringResource(R.string.dev_errors_list),
                value = stringResource(R.string.dev_errors_list_subtitle),
                onClick = onOpenErrorLog,
            )

            if (FeatureFlag.musicEnabled) {
                SettingsItem(
                    label = "AI Music Generation Sandbox (POC)",
                    value = "Test downloading models, custom prompts, stems & mini player",
                    onClick = onOpenSandbox,
                    modifier = Modifier.testTag("dev_open_music_sandbox"),
                )

                SettingsItem(
                    label = stringResource(R.string.screen_dev_royalty_free_music),
                    value = stringResource(R.string.dev_royalty_free_music_desc),
                    onClick = onOpenRoyaltyFreeMusic,
                    modifier = Modifier.testTag("dev_open_royalty_free_music"),
                )
            }
        }
    }
}

/** TV-row-wrapped switch: Surface owns focus; Switch is not a D-pad target. */
@Composable
private fun DeveloperSwitchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    rowTestTag: String,
    switchTestTag: String,
    focusRequester: FocusRequester? = null,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    Surface(
        onClick = { onCheckedChange(!checked) },
        interactionSource = focusState.interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = if (focused) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
            )
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                shape = RoundedCornerShape(12.dp),
                enableScale = false,
            )
            .testTag(rowTestTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tvFocusedContentColor(focused),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (focused) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .testTag(switchTestTag),
            )
        }
    }
}

@Composable
fun DeveloperErrorLogScreen(
    errorLogger: ErrorLogger,
) {
    val errors by errorLogger.errors.collectAsState()
    var selectedCategory by remember { mutableStateOf<ErrorCategory?>(null) }
    var selectedSource by remember { mutableStateOf<String?>(null) }

    val filteredErrors = remember(errors, selectedCategory, selectedSource) {
        errors.filter { err ->
            (selectedCategory == null || err.category == selectedCategory) &&
                (selectedSource == null || err.sourceId.equals(selectedSource, ignoreCase = true))
        }
    }

    val sources = remember(errors) {
        errors.map { it.sourceId }.distinct().sorted()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("developer_error_log_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${filteredErrors.size} / ${errors.size} errors",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { errorLogger.clearAll() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                enabled = errors.isNotEmpty(),
                modifier = Modifier.testTag("btn_clear_all_errors"),
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.dev_clear_errors))
            }
        }

        // Category Filter Chips (Single Row)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                modifier = Modifier.testTag("chip_category_all"),
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All Categories") },
            )
            ErrorCategory.entries.forEach { cat ->
                FilterChip(
                    modifier = Modifier.testTag("chip_category_${cat.name}"),
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = if (selectedCategory == cat) null else cat
                    },
                    label = { Text(cat.name) },
                )
            }
        }

        // Source Filter Chips (Single Row)
        if (sources.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedSource == null,
                    onClick = { selectedSource = null },
                    label = { Text("All Sources") },
                )
                sources.forEach { src ->
                    FilterChip(
                        modifier = Modifier.testTag("chip_source_$src"),
                        selected = selectedSource.equals(src, ignoreCase = true),
                        onClick = {
                            selectedSource = if (selectedSource.equals(src, ignoreCase = true)) null else src
                        },
                        label = { Text(src) },
                    )
                }
            }
        }

        if (filteredErrors.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.dev_no_errors),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScrollbar(listState, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredErrors, key = { it.id }) { item ->
                    ErrorItemCard(item)
                }
            }
        }
    }
}

@Composable
private fun ErrorItemCard(item: ErrorItem) {
    var expanded by remember { mutableStateOf(false) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.dev_error_copied)

    val formattedTime = remember(item.timestamp) {
        if (item.timestamp > 0) {
            SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(item.timestamp))
        } else ""
    }

    val fullCopyText = remember(item, formattedTime) {
        buildString {
            append("[${item.category.name}] Source: ${item.sourceId}")
            if (item.statusCode != null) append(" (HTTP ${item.statusCode})")
            if (formattedTime.isNotBlank()) append(" @ $formattedTime")
            append("\nMessage: ${item.message}")
            if (!item.url.isNullOrBlank()) append("\nURL: ${item.url}")
            if (!item.details.isNullOrBlank()) append("\nDetails:\n${item.details}")
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("error_card_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = when (item.category) {
                            ErrorCategory.Authentication -> Color(0xFFDC2626)
                            ErrorCategory.RateLimit -> Color(0xFFD97706)
                            ErrorCategory.Network -> Color(0xFF2563EB)
                            ErrorCategory.Payload -> Color(0xFF7C3AED)
                            ErrorCategory.Unknown -> Color(0xFF4B5563)
                        },
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = item.category.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = item.sourceId,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    if (item.statusCode != null) {
                        Text(
                            text = "HTTP ${item.statusCode}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (formattedTime.isNotBlank()) {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                clipboard.setClipEntry(
                                    ClipData.newPlainText("error", fullCopyText).toClipEntry(),
                                )
                                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("btn_copy_error_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.dev_copy_error),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val itemUrl = item.url
            if (!itemUrl.isNullOrBlank()) {
                Text(
                    text = itemUrl,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            val itemDetails = item.details
            if (expanded && !itemDetails.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = itemDetails,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutContent(
    onOpenLicenses: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("settings_about_page"),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(24.dp))
        AboutRow(stringResource(R.string.about_version_name), BuildConfig.VERSION_NAME)
        AboutRow(stringResource(R.string.about_version_code), BuildConfig.VERSION_CODE.toString())
        AboutRow(stringResource(R.string.about_build_date), BuildConfig.BUILD_DATE)

        Spacer(modifier = Modifier.height(16.dp))
        AboutRowClickable(
            stringResource(R.string.about_privacy),
            testTag = "settings_about_privacy",
        ) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PrivacyUrl)))
        }
        AboutRowClickable(
            stringResource(R.string.about_terms),
            testTag = "settings_about_terms",
        ) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TermsUrl)))
        }
        AboutRowClickable(
            stringResource(R.string.about_licenses),
            testTag = "settings_about_licenses",
            onClick = onOpenLicenses,
        )
        AboutRowClickable(
            stringResource(R.string.about_website),
            testTag = "settings_about_website",
        ) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WebsiteUrl)))
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.about_used_apis),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        UsedApisList.forEach { api ->
            AboutApiRow(
                name = api.name,
                url = api.url,
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(api.url)))
                },
            )
        }
    }
}

@Composable
private fun LicensesContent() {
    val context = LocalContext.current
    val libraries by produceLibraries {
        context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() }
    }
    LibrariesContainer(
        libraries = libraries,
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_licenses"),
    )
}

@Composable
private fun AboutApiRow(
    name: String,
    url: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AboutRowClickable(
    label: String,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsItem(
    label: String,
    value: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    Surface(
        onClick = onClick,
        interactionSource = focusState.interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = if (focused) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                shape = RoundedCornerShape(12.dp),
                enableScale = false,
            ),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = tvFocusedContentColor(focused),
                )
            },
            supportingContent = {
                if (value != null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (focused) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
            trailingContent = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (focused) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun NeuralModelsDownloadManagerContent(
    downloader: NeuralModelDownloader? = remember {
        runCatching { GlobalContext.get().get<NeuralModelDownloader>() }.getOrNull()
    },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloadStates by (downloader?.downloadStates ?: remember { MutableStateFlow(emptyMap()) })
        .collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_neural_models_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_neural_models_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        NeuralEngineType.entries.forEach { engineType ->
            val state = downloadStates[engineType] ?: ModelDownloadState.Idle
            val (title, packName) = when (engineType) {
                NeuralEngineType.SOUNDGEN ->
                    "${stringResource(R.string.audio_pack_atmospheres_nature)} (3.4 GB)" to
                        stringResource(R.string.pack_neural)
                NeuralEngineType.MUSICGEN_SMALL ->
                    "${stringResource(R.string.audio_pack_museums_classical)} (2.2 GB)" to
                        stringResource(R.string.pack_neural)
                NeuralEngineType.STABLE_AUDIO_3_SMALL ->
                    "${stringResource(R.string.audio_pack_genart_digital)} (4.5 GB)" to
                        stringResource(R.string.pack_neural)
                NeuralEngineType.EXECUTORCH_MIDI ->
                    "${stringResource(R.string.audio_pack_executorch)} (FluidR3 ~141 MB)" to
                        stringResource(R.string.pack_neural)
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("neural_model_card_${engineType.name.lowercase()}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = packName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Surface(
                            color = when (state) {
                                is ModelDownloadState.Ready -> Color(0xFF22C55E)
                                is ModelDownloadState.Downloading -> MaterialTheme.colorScheme.primary
                                is ModelDownloadState.Error -> MaterialTheme.colorScheme.error
                                is ModelDownloadState.Idle -> MaterialTheme.colorScheme.outline
                            },
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = when (state) {
                                    is ModelDownloadState.Ready -> stringResource(R.string.neural_model_ready)
                                    is ModelDownloadState.Downloading -> "${state.progressPercent}%"
                                    is ModelDownloadState.Error -> "Error"
                                    is ModelDownloadState.Idle -> stringResource(R.string.neural_model_not_downloaded)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when (state) {
                        is ModelDownloadState.Ready -> {
                            val sizeBytes = downloader?.getModelSizeBytes(engineType) ?: state.modelFile.length()
                            val formattedSize = remember(sizeBytes) {
                                Formatter.formatShortFileSize(context, sizeBytes)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = formattedSize,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { downloader?.deleteModel(engineType) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    ),
                                    modifier = Modifier.testTag("btn_delete_model_${engineType.name.lowercase()}"),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.neural_model_delete))
                                }
                            }
                        }
                        is ModelDownloadState.Downloading -> {
                            val downloadedStr = Formatter.formatShortFileSize(context, state.bytesDownloaded)
                            val totalStr = if (state.totalBytes > 0) Formatter.formatShortFileSize(context, state.totalBytes) else "?"
                            Column(modifier = Modifier.fillMaxWidth()) {
                                LinearProgressIndicator(
                                    progress = { if (state.totalBytes > 0) state.progressPercent / 100f else 0f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.neural_model_downloading_progress,
                                        state.progressPercent,
                                        downloadedStr,
                                        totalStr,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        is ModelDownloadState.Error -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        downloader?.let { d ->
                                            scope.launch { d.downloadModel(engineType) }
                                        }
                                    },
                                    modifier = Modifier.testTag("btn_retry_download_${engineType.name.lowercase()}"),
                                ) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                        is ModelDownloadState.Idle -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Button(
                                    onClick = {
                                        downloader?.let { d ->
                                            scope.launch { d.downloadModel(engineType) }
                                        }
                                    },
                                    modifier = Modifier.testTag("btn_download_model_${engineType.name.lowercase()}"),
                                ) {
                                    Text(stringResource(R.string.neural_model_download))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteProviderContent(
    selected: QuoteProvider,
    onSelect: (QuoteProvider) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_quote_provider_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_quote_provider_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            QuoteProvider.entries.forEach { provider ->
                val isSelected = provider == selected
                ListItem(
                    modifier = Modifier
                        .clickable { onSelect(provider) }
                        .testTag("quote_provider_${provider.id}"),
                    headlineContent = {
                        Text(
                            quoteProviderLabel(provider),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    },
                    trailingContent = {
                        if (isSelected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun AmbientSoundContent(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    showVolume: Boolean = true,
    useDiscreteComplexity: Boolean = false,
    character: AmbientAudioCharacter,
    onCharacterChange: (AmbientAudioCharacter) -> Unit,
    stylePreference: MusicStyle?,
    onStylePreferenceChange: (MusicStyle?) -> Unit,
    complexity: Float,
    onComplexityChange: (Float) -> Unit,
    onOpenMarketplace: ((highlightPackId: String?) -> Unit)? = null,
) {
    val packOwnership = remember {
        runCatching { GlobalContext.get().get<fr.geoking.arthur.shared.marketplace.PackOwnership>() }
            .getOrDefault(fr.geoking.arthur.shared.marketplace.PackOwnership.NONE)
    }
    val styleOptions = listOf(
        null to R.string.settings_ambient_sound_style_auto,
        MusicStyle.JazzPiano to R.string.settings_ambient_sound_style_jazz,
        MusicStyle.Zen to R.string.settings_ambient_sound_style_zen,
        MusicStyle.SoftGuitar to R.string.settings_ambient_sound_style_guitar,
        MusicStyle.BarAmbience to R.string.settings_ambient_sound_style_bar,
        MusicStyle.NightLounge to R.string.settings_ambient_sound_style_lounge,
        MusicStyle.AfricanPulse to R.string.settings_ambient_sound_style_african,
        MusicStyle.WindChimes to R.string.settings_ambient_sound_style_chimes,
        MusicStyle.TibetanBowl to R.string.settings_ambient_sound_style_tibetan,
        MusicStyle.OceanWaves to R.string.settings_ambient_sound_style_ocean,
        MusicStyle.SoftRain to R.string.settings_ambient_sound_style_rain,
        MusicStyle.WindAmbience to R.string.settings_ambient_sound_style_wind,
        MusicStyle.Fireplace to R.string.settings_ambient_sound_style_fireplace,
        MusicStyle.Songbirds to R.string.settings_ambient_sound_style_songbirds,
        MusicStyle.CosmicDrone to R.string.settings_ambient_sound_style_cosmic,
        MusicStyle.ClassicalPiano to R.string.settings_ambient_sound_style_classical,
        MusicStyle.OrchestraPads to R.string.settings_ambient_sound_style_orchestra,
        MusicStyle.OrchestraSwell to R.string.settings_ambient_sound_style_orchestra_swell,
        MusicStyle.ViolinLead to R.string.settings_ambient_sound_style_violin,
        MusicStyle.RockBallad to R.string.settings_ambient_sound_style_rock_ballad,
        MusicStyle.BassOnly to R.string.settings_ambient_sound_style_bass_only,
        MusicStyle.PianoBallad to R.string.settings_ambient_sound_style_piano_ballad,
        MusicStyle.HawaiianUkulele to R.string.settings_ambient_sound_style_hawaiian_ukulele,
        MusicStyle.Chiptune to R.string.settings_ambient_sound_style_chiptune,
        MusicStyle.ChipArp to R.string.settings_ambient_sound_style_chip_arp,
        MusicStyle.ArcadeGlow to R.string.settings_ambient_sound_style_arcade_glow,
    )
    val isTelevision = isTelevisionUi()
    val enableFocus = remember { FocusRequester() }
    val enableFocusState = rememberTvFocusState()
    val enableFocused = enableFocusState.isFocused()
    LaunchedEffect(Unit) {
        if (isTelevision) {
            runCatching { enableFocus.requestFocus() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_ambient_sound_page"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_ambient_sound_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            onClick = { onEnabledChange(!enabled) },
            interactionSource = enableFocusState.interactionSource,
            shape = RoundedCornerShape(12.dp),
            color = if (enableFocused) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                Color.Transparent
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTelevision) Modifier.focusRequester(enableFocus) else Modifier)
                .observeTvFocus(enableFocusState)
                .tvFocusHighlight(
                    focused = enableFocused,
                    shape = RoundedCornerShape(12.dp),
                    enableScale = false,
                )
                .testTag("settings_ambient_sound_enable_row"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.settings_ambient_sound_enable),
                    style = MaterialTheme.typography.titleSmall,
                    color = tvFocusedContentColor(enableFocused),
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .testTag("settings_ambient_sound_switch"),
                )
            }
        }

        if (showVolume) {
            Text(
                text = stringResource(R.string.settings_ambient_sound_volume),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ambient_sound_volume"),
            )
        }

        Text(
            text = stringResource(R.string.settings_ambient_sound_character),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TvSettingsFilterChip(
                selected = character == AmbientAudioCharacter.Melody,
                onClick = { onCharacterChange(AmbientAudioCharacter.Melody) },
                enabled = enabled,
                label = stringResource(R.string.settings_ambient_sound_character_melody),
                testTag = "settings_ambient_character_melody",
            )
            TvSettingsFilterChip(
                selected = character == AmbientAudioCharacter.Balanced,
                onClick = { onCharacterChange(AmbientAudioCharacter.Balanced) },
                enabled = enabled,
                label = stringResource(R.string.settings_ambient_sound_character_balanced),
                testTag = "settings_ambient_character_balanced",
            )
            TvSettingsFilterChip(
                selected = character == AmbientAudioCharacter.Atmosphere,
                onClick = { onCharacterChange(AmbientAudioCharacter.Atmosphere) },
                enabled = enabled,
                label = stringResource(R.string.settings_ambient_sound_character_atmosphere),
                testTag = "settings_ambient_character_atmosphere",
            )
        }

        Text(
            text = stringResource(R.string.settings_ambient_sound_style),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            styleOptions.forEach { (style, labelRes) ->
                val locked = style != null &&
                    !packOwnership.allowsMusicStyle(
                        fr.geoking.arthur.audio.MusicStyleIds.toSuffix(style),
                    )
                TvSettingsFilterChip(
                    selected = stylePreference == style,
                    onClick = {
                        // [locked] already implies style != null (Auto chip is never locked).
                        if (locked) {
                            val suffix = fr.geoking.arthur.audio.MusicStyleIds.toSuffix(requireNotNull(style))
                            val packId = fr.geoking.arthur.shared.marketplace.AudioPackCatalog
                                .packsCoveringStyle(suffix)
                                .firstOrNull()
                                ?.let { packSuffix ->
                                    fr.geoking.arthur.shared.marketplace.MarketplaceCatalog
                                        .audioPackId(packSuffix)
                                }
                            onOpenMarketplace?.invoke(packId)
                        } else {
                            onStylePreferenceChange(style)
                        }
                    },
                    enabled = enabled,
                    label = if (locked) {
                        "${stringResource(labelRes)} · ${stringResource(R.string.pack_locked)}"
                    } else {
                        stringResource(labelRes)
                    },
                    testTag = "settings_ambient_style_${style?.name ?: "auto"}",
                )
            }
        }

        Text(
            text = stringResource(R.string.settings_ambient_sound_complexity),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(R.string.settings_ambient_sound_complexity_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (useDiscreteComplexity) {
            val selectedLevel = nearestAmbientComplexityLevel(complexity)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ambient_sound_complexity_levels"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AmbientComplexityLevels.forEach { level ->
                    TvSettingsFilterChip(
                        selected = selectedLevel == level.value,
                        onClick = { onComplexityChange(level.value) },
                        enabled = enabled,
                        label = stringResource(level.labelRes),
                        testTag = level.testTag,
                    )
                }
            }
        } else {
            Slider(
                value = complexity,
                onValueChange = onComplexityChange,
                valueRange = 0f..1f,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ambient_sound_complexity"),
            )
        }
    }
}


@Composable
private fun TvSettingsFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    testTag: String,
    enabled: Boolean = true,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        interactionSource = focusState.interactionSource,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            selectedBorderColor = Color.Transparent,
            selectedBorderWidth = 0.dp,
        ),
        modifier = Modifier
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                // Selection = filled chip; TV never outlines unfocused selection.
                selected = selected && !focused,
                shape = RoundedCornerShape(8.dp),
                enableScale = false,
            )
            .testTag(testTag),
    )
}

private data class AmbientComplexityLevel(
    val value: Float,
    val labelRes: Int,
    val testTag: String,
)

/** Discrete complexity steps for TV (no Slider / D-pad). */
private val AmbientComplexityLevels = listOf(
    AmbientComplexityLevel(
        value = 0.25f,
        labelRes = R.string.settings_ambient_sound_complexity_low,
        testTag = "settings_ambient_sound_complexity_low",
    ),
    AmbientComplexityLevel(
        value = 0.55f,
        labelRes = R.string.settings_ambient_sound_complexity_medium,
        testTag = "settings_ambient_sound_complexity_medium",
    ),
    AmbientComplexityLevel(
        value = 0.9f,
        labelRes = R.string.settings_ambient_sound_complexity_high,
        testTag = "settings_ambient_sound_complexity_high",
    ),
)

internal fun nearestAmbientComplexityLevel(value: Float): Float =
    AmbientComplexityLevels.minBy { kotlin.math.abs(it.value - value) }.value

@Composable
private fun quoteProviderLabel(provider: QuoteProvider): String = when (provider) {
    QuoteProvider.ZenQuotes -> stringResource(R.string.settings_quote_provider_zenquotes)
    QuoteProvider.CitationLecog -> stringResource(R.string.settings_quote_provider_lecog)
}

@Composable
private fun DeviantArtCredentialsContent(
    username: String,
    password: String,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_deviantart_page"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "DeviantArt API Credentials",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Enter your DeviantArt account details to use the password grant type. If left blank, the app will use the default client credentials.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text("Username") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_deviantart_username"),
            singleLine = true,
        )
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_deviantart_password"),
            singleLine = true,
        )
    }
}

@Preview(showBackground = true, name = "Settings")
@Composable
private fun SettingsScreenPreview() {
    ArthurTheme {
        SettingsScreen(onDismiss = {}, isPremium = true)
    }
}
