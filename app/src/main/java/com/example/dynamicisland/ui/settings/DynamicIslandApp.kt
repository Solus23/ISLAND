package com.example.dynamicisland.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import androidx.compose.runtime.CompositionLocalProvider
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.ui.components.DockNavItem
import com.example.dynamicisland.ui.components.LocalAnimationFxMode
import com.example.dynamicisland.ui.components.LocalAnimationSpeed
import com.example.dynamicisland.ui.components.LocalReducedMotion
import com.example.dynamicisland.ui.components.NeumorphicDock
import com.example.dynamicisland.ui.components.NeumorphicRail
import com.example.dynamicisland.ui.island.ActivityHistoryActions
import com.example.dynamicisland.ui.island.HapticCallbackHolder
import com.example.dynamicisland.ui.island.LocalActivityHistoryActions
import com.example.dynamicisland.ui.island.LocalActivityHistoryEntries
import com.example.dynamicisland.ui.island.LocalCustomIconResolver
import com.example.dynamicisland.ui.island.LocalHapticSync
import com.example.dynamicisland.ui.island.buildCustomIconResolver
import com.example.ui.theme.DynamicIslandTheme
import com.example.ui.theme.neu

enum class DashboardDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    APPEARANCE("appearance", R.string.nav_appearance, Icons.Rounded.Palette, Icons.Outlined.Palette),
    ACTIVITIES("activities", R.string.nav_activities, Icons.Rounded.Widgets, Icons.Outlined.Widgets),
    GESTURES("gestures", R.string.nav_gestures, Icons.Rounded.TouchApp, Icons.Outlined.TouchApp),
    SETTINGS("settings", R.string.nav_system, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun DynamicIslandApp(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val postNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.refreshPermissions() }
    )
    val bluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.refreshPermissions() }
    )
    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { viewModel.refreshPermissions() }
    )
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri -> if (uri != null) viewModel.exportBackupToUri(uri) }
    )
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> if (uri != null) viewModel.importBackupFromUri(uri) }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerMessage()
    }

    val accentOverride = if (prefs.accentPreset != AccentPreset.ADAPTIVE) {
        Color(prefs.accentPreset.colorHex)
    } else null

    fun launchSettingsSafely(intent: Intent) {
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(viewModel.getAppDetailsIntent()) }
        }
    }

    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (prefs.appThemeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    DynamicIslandTheme(
        darkTheme = useDarkTheme,
        useNeumorphism = prefs.useNeumorphism,
        accentOverride = accentOverride,
        appFontPack = prefs.appFontPack,
        pillFontPack = prefs.pillFontPack
    ) {
        val neu = MaterialTheme.neu
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: DashboardDestination.HOME.route
        val hideChrome = currentRoute == "gemini_live"
        val aiLaunchRequest by viewModel.aiLaunchRequest.collectAsStateWithLifecycle()
        var launchStage by rememberSaveable { mutableStateOf("INTRO") }
        var introReplayActive by remember { mutableStateOf(false) }
        var introReplayKey by remember { mutableIntStateOf(0) }
        // Advance past INTRO immediately if disabled in persisted preferences, while still running the 3s skeleton loader.
        LaunchedEffect(prefs.appIntroAnimationEnabled, launchStage) {
            if (launchStage == "INTRO" && !prefs.appIntroAnimationEnabled) {
                launchStage = "SKELETON"
            }
        }
        val shouldShowIntro = introReplayActive || (launchStage == "INTRO" && prefs.appIntroAnimationEnabled)
        // Mount the gaming loading screen underneath during INTRO too so the handoff is 0ms with zero flash of the main UI.
        val shouldMountLoadingScreen = !introReplayActive && (launchStage == "INTRO" || launchStage == "SKELETON")
        val isLoadingTimerActive = !introReplayActive && launchStage == "SKELETON"

        LaunchedEffect(aiLaunchRequest?.id) {
            val req = aiLaunchRequest ?: return@LaunchedEffect
            when {
                req.startVision -> {
                    viewModel.startLiveSession(enableVision = true)
                    navController.navigate("gemini_live") { launchSingleTop = true }
                }
                req.startLive -> {
                    viewModel.startLiveSession(enableVision = false)
                    navController.navigate("gemini_live") { launchSingleTop = true }
                }
                else -> {
                    navController.navigate("gemini_ai") { launchSingleTop = true }
                    if (req.autoListen) {
                        viewModel.startAiVoicePrompt()
                    }
                }
            }
            viewModel.consumeAiLaunchRequest()
        }

        val dockItems = DashboardDestination.entries.map { dest ->
            DockNavItem(
                routeKey = dest.route,
                label = stringResource(dest.labelRes),
                icon = dest.unselectedIcon,
                selectedIcon = dest.selectedIcon
            )
        }

        fun navigateTo(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val requestPostNotif: () -> Unit = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val requestBluetooth: () -> Unit = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }
        val requestPhone: () -> Unit = {
            phoneStateLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.ANSWER_PHONE_CALLS
                )
            )
        }

        val activityHistoryEntries by viewModel.activityHistoryEntries.collectAsStateWithLifecycle()
        val customIconResolver = remember(prefs.customIconAssignmentsJson) {
            buildCustomIconResolver(viewModel.customIconRepository, prefs.customIconAssignmentsJson)
        }
        val historyActions = remember(viewModel) {
            ActivityHistoryActions(
                onRemoveEntry = viewModel::removeActivityHistoryEntry,
                onClearAll = viewModel::clearActivityHistory
            )
        }
        val hapticHolder = remember(viewModel) {
            HapticCallbackHolder(onEvent = viewModel::triggerHapticEvent)
        }

        CompositionLocalProvider(
            LocalAnimationFxMode provides prefs.fxMode,
            LocalReducedMotion provides prefs.reducedMotion,
            LocalAnimationSpeed provides prefs.animationSpeed,
            LocalCustomIconResolver provides customIconResolver,
            LocalActivityHistoryEntries provides activityHistoryEntries,
            LocalActivityHistoryActions provides historyActions,
            LocalHapticSync provides hapticHolder
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(neu.base)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = neu.base,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = neu.card,
                            contentColor = neu.ink,
                            actionColor = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !hideChrome) {
                        NeumorphicDock(
                            items = dockItems,
                            selectedRouteKey = currentRoute,
                            onSelect = { navigateTo(it.routeKey) }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !hideChrome) {
                        NeumorphicRail(
                            items = dockItems,
                            selectedRouteKey = currentRoute,
                            onSelect = { navigateTo(it.routeKey) }
                        )
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = DashboardDestination.HOME.route,
                            enterTransition = {
                                AnimationEngine.bubblyNavEnter(
                                    reducedMotion = prefs.reducedMotion,
                                    speedMultiplier = prefs.animationSpeed
                                )
                            },
                            exitTransition = {
                                AnimationEngine.bubblyNavExit(
                                    reducedMotion = prefs.reducedMotion,
                                    speedMultiplier = prefs.animationSpeed
                                )
                            },
                            popEnterTransition = {
                                AnimationEngine.bubblyNavEnter(
                                    reducedMotion = prefs.reducedMotion,
                                    speedMultiplier = prefs.animationSpeed
                                )
                            },
                            popExitTransition = {
                                AnimationEngine.bubblyNavExit(
                                    reducedMotion = prefs.reducedMotion,
                                    speedMultiplier = prefs.animationSpeed
                                )
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        ) {
                            composable(DashboardDestination.HOME.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentUiState by viewModel.islandUiState.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentOverlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
                                val currentLayerLabel by viewModel.overlayLayerLabel.collectAsStateWithLifecycle()
                                val currentNotifConnected by viewModel.notificationListenerConnected.collectAsStateWithLifecycle()
                                val currentAccessibilityRunning by viewModel.accessibilityRunning.collectAsStateWithLifecycle()

                                HomeScreen(
                                    prefs = currentPrefs,
                                    uiState = currentUiState,
                                    permissions = currentPerms,
                                    overlayRunning = currentOverlayRunning,
                                    overlayLayerLabel = currentLayerLabel,
                                    notifConnected = currentNotifConnected,
                                    accessibilityRunning = currentAccessibilityRunning,
                                    callbacks = viewModel.islandCallbacks,
                                    onToggleIslandEnabled = viewModel::setIslandEnabled,
                                    onOpenSystemTab = { navigateTo(DashboardDestination.SETTINGS.route) },
                                    onRequestOverlayPermission = {
                                        launchSettingsSafely(viewModel.getOverlayPermissionIntent())
                                    },
                                    onRequestAccessibility = {
                                        launchSettingsSafely(viewModel.getAccessibilitySettingsIntent())
                                    },
                                    onRequestNotificationAccess = {
                                        launchSettingsSafely(viewModel.getNotificationListenerIntent())
                                    },
                                    onSendTestNotification = {
                                        if (!currentPerms.postNotificationsGranted &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                        ) {
                                            requestPostNotif()
                                        } else {
                                            viewModel.sendTestNotification()
                                        }
                                    },
                                    onStartDemoTimer = { viewModel.startDemoTimer(45) },
                                    onTogglePreviewMedia = viewModel::togglePreviewMediaCard,
                                    onTogglePreviewDelivery = viewModel::togglePreviewLiveDelivery,
                                    onTriggerPreviewSmartDrop = viewModel::triggerPreviewSmartDrop,
                                    onPasteClipboard = viewModel::pasteClipboardToIsland,
                                    onTapToggleExpand = viewModel::toggleIslandExpanded,
                                    onLongPressContextMenu = viewModel::toggleContextMenu,
                                    onSwipeSwitchActivity = viewModel::switchActivity,
                                    onSwipeDismiss = viewModel::dismissPrimaryActivity,
                                    onCollapseOutside = viewModel::collapseIsland,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onOpenAiAgent = { navController.navigate("gemini_ai") { launchSingleTop = true } },
                                    onToggleIdleHub = viewModel::setIdleHubOpen,
                                    onAutoCollapseInteraction = viewModel::onAutoCollapseInteraction
                                )
                            }

                            composable(DashboardDestination.APPEARANCE.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentUiState by viewModel.islandUiState.collectAsStateWithLifecycle()
                                val currentCutout by viewModel.cutoutSummary.collectAsStateWithLifecycle()
                                val currentInstalledApps by viewModel.installedApps.collectAsStateWithLifecycle()

                                AppearanceScreen(
                                    prefs = currentPrefs,
                                    uiState = currentUiState,
                                    cutoutSummary = currentCutout,
                                    callbacks = viewModel.islandCallbacks,
                                    installedApps = currentInstalledApps,
                                    onApplyStyleProfile = viewModel::applyStyleProfile,
                                    onApplyCutoutProfile = viewModel::applyCutoutProfile,
                                    onOpenAutoHideApps = viewModel::loadInstalledApps,
                                    onToggleHiddenPackage = viewModel::toggleHiddenPackage,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onAutoAlignCutout = {
                                        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                            rootView.rootWindowInsets?.displayCutout
                                        } else null
                                        viewModel.autoAlignToCutout(cutout)
                                    },
                                    onTapToggleExpand = viewModel::toggleIslandExpanded,
                                    onLongPressContextMenu = viewModel::toggleContextMenu,
                                    onSwipeSwitchActivity = viewModel::switchActivity,
                                    onSwipeDismiss = viewModel::dismissPrimaryActivity,
                                    onCollapseOutside = viewModel::collapseIsland,
                                    onReplayIntro = {
                                        introReplayKey += 1
                                        introReplayActive = true
                                    },
                                    onImportCustomIconUri = viewModel::importCustomIconUri,
                                    onClearCustomIcon = viewModel::clearCustomIcon,
                                    onOpenAuroraCustomizer = {
                                        navController.navigate("aurora_customizer") { launchSingleTop = true }
                                    }
                                )
                            }

                            composable(DashboardDestination.ACTIVITIES.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentInstalledApps by viewModel.installedApps.collectAsStateWithLifecycle()
                                val currentHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
                                val currentUiState by viewModel.islandUiState.collectAsStateWithLifecycle()
                                val sleepRemainingSec = currentUiState.activities
                                    .filterIsInstance<com.example.dynamicisland.domain.model.IslandActivity.MediaPlayback>()
                                    .firstOrNull()?.sleepTimerRemainingSec ?: 0

                                ActivitiesScreen(
                                    prefs = currentPrefs,
                                    permissions = currentPerms,
                                    installedApps = currentInstalledApps,
                                    notificationHistory = currentHistory,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onRequestBluetoothPermission = requestBluetooth,
                                    onRequestPhonePermission = requestPhone,
                                    onOpenAppFilter = viewModel::loadInstalledApps,
                                    onToggleAllowedApp = viewModel::toggleAllowedPackage,
                                    onStartTimerSeconds = { sec -> viewModel.startDemoTimer(sec) },
                                    onStartStopwatch = viewModel::startDemoStopwatch,
                                    onSetSleepTimerSeconds = { sec -> viewModel.islandCallbacks.onMediaSetCustomSleepTimer(sec) },
                                    activeSleepTimerRemainingSec = sleepRemainingSec,
                                    onCopyHistoryOtp = { code -> viewModel.copyCommandToClipboard("OTP", code) },
                                    onRemoveHistoryEntry = viewModel::removeHistoryEntry,
                                    onClearNotificationHistory = viewModel::clearNotificationHistory,
                                    activityHistoryCount = activityHistoryEntries.size,
                                    onClearActivityHistory = viewModel::clearActivityHistory
                                )
                            }

                            composable(DashboardDestination.GESTURES.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()

                                GesturesScreen(
                                    prefs = currentPrefs,
                                    onUpdatePrefs = viewModel::updatePreferences
                                )
                            }

                            composable(DashboardDestination.SETTINGS.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentLayer by viewModel.overlayLayerLabel.collectAsStateWithLifecycle()
                                val currentCutout by viewModel.cutoutSummary.collectAsStateWithLifecycle()
                                val currentNotifConnected by viewModel.notificationListenerConnected.collectAsStateWithLifecycle()
                                val currentInstalledApps by viewModel.installedApps.collectAsStateWithLifecycle()
                                val currentShizuku by viewModel.shizukuState.collectAsStateWithLifecycle()
                                val diagnostics = remember(
                                    currentPerms,
                                    currentLayer,
                                    currentCutout,
                                    currentNotifConnected
                                ) {
                                    viewModel.buildDiagnosticsReport()
                                }

                                SettingsScreen(
                                    prefs = currentPrefs,
                                    permissions = currentPerms,
                                    diagnostics = diagnostics,
                                    packageName = viewModel.packageName,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onRequestAccessibility = {
                                        launchSettingsSafely(viewModel.getAccessibilitySettingsIntent())
                                    },
                                    onRequestOverlayPermission = {
                                        launchSettingsSafely(viewModel.getOverlayPermissionIntent())
                                    },
                                    onRequestNotificationListener = {
                                        launchSettingsSafely(viewModel.getNotificationListenerIntent())
                                    },
                                    onReconnectNotificationBridge = viewModel::reconnectNotificationBridge,
                                    onRequestIgnoreBatteryOpt = {
                                        launchSettingsSafely(viewModel.getDirectIgnoreBatteryIntent())
                                    },
                                    onRequestPostNotifications = requestPostNotif,
                                    onRequestBluetooth = requestBluetooth,
                                    onRequestPhoneState = requestPhone,
                                    onOpenOemAutoStart = {
                                        launchSettingsSafely(viewModel.getOemAutoStartIntent())
                                    },
                                    onOpenBatterySettings = {
                                        launchSettingsSafely(viewModel.getBatterySettingsIntent())
                                    },
                                    onOpenAppInfo = {
                                        launchSettingsSafely(viewModel.getAppDetailsIntent())
                                    },
                                    onOpenDeveloperOptions = {
                                        launchSettingsSafely(viewModel.getDeveloperOptionsIntent())
                                    },
                                    onToggleSuppressHeadsUp = viewModel::toggleSuppressHeadsUp,
                                    onRestoreSystemHeadsUp = viewModel::restoreSystemHeadsUp,
                                    onRunSelfHealBridges = viewModel::runSelfHealBridges,
                                    onCopyCommand = viewModel::copyCommandToClipboard,
                                    onResetPreferences = viewModel::resetPreferences,
                                    installedApps = currentInstalledApps,
                                    onOpenAutoHideApps = viewModel::loadInstalledApps,
                                    onToggleHiddenPackage = viewModel::toggleHiddenPackage,
                                    onExportBackup = {
                                        exportBackupLauncher.launch("dynamic-island-backup.json")
                                    },
                                    onImportBackup = {
                                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onOpenAiAgent = { navController.navigate("gemini_ai") { launchSingleTop = true } },
                                    onOpenAnimationStudio = { navController.navigate("animation_studio") { launchSingleTop = true } },
                                    onOpenAiHub = { navController.navigate("ai_hub") { launchSingleTop = true } },
                                    onOpenCursorStudio = { navController.navigate("cursor_studio") { launchSingleTop = true } },
                                    shizukuState = currentShizuku,
                                    onRequestShizukuPermission = viewModel::requestShizukuPermission,
                                    onRunShizukuUnlock = viewModel::runShizukuUnlock,
                                    onRefreshShizuku = viewModel::refreshShizukuStatus,
                                    onOpenShizuku = {
                                        viewModel.getOpenShizukuIntent()?.let { launchSettingsSafely(it) }
                                    }
                                )
                            }

                            composable("gemini_ai") {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentProvider by viewModel.activeAiProvider.collectAsStateWithLifecycle()
                                val configured by viewModel.configuredProviders.collectAsStateWithLifecycle()
                                val hasGemini by viewModel.hasGeminiApiKey.collectAsStateWithLifecycle()
                                val currentAgent by viewModel.agentState.collectAsStateWithLifecycle()
                                val hasKey by viewModel.hasSavedApiKey.collectAsStateWithLifecycle()
                                val maskedSuffix by viewModel.maskedKeySuffix.collectAsStateWithLifecycle()
                                val validating by viewModel.isValidatingKey.collectAsStateWithLifecycle()
                                val validationMsg by viewModel.keyValidationMessage.collectAsStateWithLifecycle()
                                val discoveredModels by viewModel.discoveredModels.collectAsStateWithLifecycle()
                                val loadingModels by viewModel.isLoadingModels.collectAsStateWithLifecycle()
                                val modelsErr by viewModel.modelsError.collectAsStateWithLifecycle()
                                val testResults by viewModel.modelTestResults.collectAsStateWithLifecycle()
                                val testingId by viewModel.testingModelId.collectAsStateWithLifecycle()
                                val wakeRunning by viewModel.wakeWordRunning.collectAsStateWithLifecycle()

                                LaunchedEffect(currentPrefs.aiProviderId) {
                                    viewModel.syncAiProviderFromPrefs(currentPrefs)
                                }

                                GeminiAiScreen(
                                    prefs = currentPrefs,
                                    activeProvider = currentProvider,
                                    configuredProviders = configured,
                                    hasGeminiKey = hasGemini,
                                    agentState = currentAgent,
                                    hasSavedKey = hasKey,
                                    maskedKeySuffix = maskedSuffix,
                                    isValidatingKey = validating,
                                    keyValidationMessage = validationMsg,
                                    discoveredModels = discoveredModels,
                                    isLoadingModels = loadingModels,
                                    modelsError = modelsErr,
                                    modelTestResults = testResults,
                                    testingModelId = testingId,
                                    wakeWordRunning = wakeRunning,
                                    onBack = { navController.popBackStack() },
                                    onSelectProvider = viewModel::selectAiProvider,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onSaveApiKey = viewModel::saveApiKey,
                                    onRefreshModels = viewModel::refreshAvailableModels,
                                    onSelectModel = viewModel::selectAgentModel,
                                    onTestModel = viewModel::testModel,
                                    onTestBatch = viewModel::testModelsBatch,
                                    onClearApiKey = viewModel::clearApiKey,
                                    onStartVoicePrompt = viewModel::startAiVoicePrompt,
                                    onSubmitTextPrompt = viewModel::submitAiTextPrompt,
                                    onOpenLiveVoice = {
                                        viewModel.startLiveSession(enableVision = false)
                                        navController.navigate("gemini_live") { launchSingleTop = true }
                                    },
                                    onOpenLiveVision = {
                                        viewModel.startLiveSession(enableVision = true)
                                        navController.navigate("gemini_live") { launchSingleTop = true }
                                    },
                                    onToggleWakeWord = viewModel::toggleWakeWord
                                )
                            }

                            composable("gemini_live") {
                                val currentLive by viewModel.liveState.collectAsStateWithLifecycle()

                                GeminiLiveScreen(
                                    liveState = currentLive,
                                    onToggleMute = viewModel::toggleLiveMute,
                                    onToggleVision = viewModel::toggleLiveVision,
                                    onToggleVisionPaused = viewModel::toggleLiveVisionPaused,
                                    onVisionFrame = viewModel::sendLiveVisionFrame,
                                    onEndSession = {
                                        viewModel.stopLiveSession()
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable("animation_studio") {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val rules by viewModel.studioRules.collectAsStateWithLifecycle()
                                val profiles by viewModel.studioProfiles.collectAsStateWithLifecycle()
                                val queue by viewModel.studioActiveQueue.collectAsStateWithLifecycle()
                                val log by viewModel.studioEventLog.collectAsStateWithLifecycle()

                                com.example.dynamicisland.studio.AnimationStudioScreen(
                                    prefs = currentPrefs,
                                    rules = rules,
                                    profiles = profiles,
                                    activeQueue = queue,
                                    eventLog = log,
                                    onBack = { navController.popBackStack() },
                                    onSelectProfile = viewModel::selectStudioProfile,
                                    onAddProfile = viewModel::addStudioProfile,
                                    onSelectPerformanceMode = { mode ->
                                        viewModel.updatePreferences { it.copy(performanceMode = mode) }
                                    },
                                    onToggleEffectForEvent = viewModel::toggleStudioEffect,
                                    onUpdateRule = viewModel::updateStudioRule,
                                    onMoveRuleOrder = viewModel::moveStudioRuleOrder,
                                    onDuplicateRule = viewModel::duplicateStudioRule,
                                    onRemoveRule = viewModel::removeStudioRule,
                                    onPreviewEvent = viewModel::previewStudioEvent,
                                    onResetDefaults = viewModel::resetStudioDefaults,
                                    onExportRules = viewModel::exportStudioRulesJson
                                )
                            }

                            composable("ai_hub") {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val memories by viewModel.aiMemories.collectAsStateWithLifecycle()
                                val conversations by viewModel.aiConversations.collectAsStateWithLifecycle()
                                val selectedRole by viewModel.selectedAgentRole.collectAsStateWithLifecycle()
                                val activeRole by viewModel.activeAgentRole.collectAsStateWithLifecycle()
                                val pairingCode by viewModel.crossDevicePairingCode.collectAsStateWithLifecycle()
                                val crossStatus by viewModel.crossDeviceStatus.collectAsStateWithLifecycle()
                                val audioDevices by viewModel.audioDevices.collectAsStateWithLifecycle()
                                val audioDeviceStatus by viewModel.audioDeviceStatus.collectAsStateWithLifecycle()

                                com.example.dynamicisland.ai.expansion.AiBrainHubScreen(
                                    prefs = currentPrefs,
                                    memories = memories,
                                    conversations = conversations,
                                    selectedAgentRole = selectedRole,
                                    activeAgentRole = activeRole,
                                    spatialHardwareAvailable = viewModel.spatialHardwareAvailable,
                                    pairingCode = pairingCode,
                                    crossDeviceStatus = crossStatus,
                                    onBack = { navController.popBackStack() },
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onAddMemory = viewModel::addAiMemory,
                                    onDeleteMemory = viewModel::deleteAiMemory,
                                    onClearMemories = viewModel::clearAiMemories,
                                    onSelectAgentRole = viewModel::selectAgentRole,
                                    onPinConversation = viewModel::pinConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onResumeConversation = viewModel::resumeConversation,
                                    onTranslateText = viewModel::submitAiTextPrompt,
                                    onOpenLiveVision = {
                                        viewModel.startLiveSession(enableVision = true)
                                        navController.navigate("gemini_live") { launchSingleTop = true }
                                    },
                                    onTestSpatialCue = viewModel::testSpatialCue,
                                    onRegeneratePairingCode = viewModel::regeneratePairingCode,
                                    audioDevices = audioDevices,
                                    audioDeviceStatus = audioDeviceStatus,
                                    onRefreshAudioDevices = viewModel::refreshAudioDevices,
                                    onSelectAudioDevice = viewModel::selectAudioDevice,
                                    onOpenBluetoothSettings = viewModel::openBluetoothSettings
                                )
                            }

                            composable("cursor_studio") {
                                val themes by viewModel.cursorThemes.collectAsStateWithLifecycle()
                                val activeTheme by viewModel.activeCursorTheme.collectAsStateWithLifecycle()
                                val a11yReady by viewModel.accessibilityRunning.collectAsStateWithLifecycle()

                                com.example.dynamicisland.cursor.CursorDesignStudioScreen(
                                    themes = themes,
                                    activeTheme = activeTheme,
                                    accessibilityReady = a11yReady,
                                    onBack = { navController.popBackStack() },
                                    onSelectTheme = viewModel::selectCursorTheme,
                                    onUpdateTheme = viewModel::updateCursorTheme,
                                    onToggleEffect = viewModel::toggleCursorEffect,
                                    onSaveNewTheme = viewModel::saveNewCursorTheme,
                                    onDuplicateTheme = viewModel::duplicateCursorTheme,
                                    onDeleteTheme = viewModel::deleteCursorTheme,
                                    onResetDefaults = viewModel::resetCursorDefaults,
                                    onExportThemeJson = viewModel::exportCursorThemeJson,
                                    onProposeFromPrompt = viewModel::proposeCursorFromPrompt
                                )
                            }

                            composable("aurora_customizer") {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()

                                AuroraCustomizerScreen(
                                    prefs = currentPrefs,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }

            if (shouldMountLoadingScreen) {
                com.example.dynamicisland.ui.intro.AppSkeletonLoader(
                    fontPack = prefs.pillFontPack,
                    durationMs = 3000,
                    isActive = isLoadingTimerActive,
                    onFinished = { launchStage = "DONE" }
                )
            }

            if (shouldShowIntro) {
                com.example.dynamicisland.ui.intro.AppIntroOverlay(
                    style = prefs.appIntroStyle,
                    fontPack = prefs.pillFontPack,
                    reducedMotion = prefs.reducedMotion,
                    replayKey = introReplayKey,
                    holdOnLastFrame = !introReplayActive,
                    onFinished = {
                        if (introReplayActive) {
                            introReplayActive = false
                        } else {
                            launchStage = "SKELETON"
                        }
                    }
                )
            }
        }
        }
    }
}
