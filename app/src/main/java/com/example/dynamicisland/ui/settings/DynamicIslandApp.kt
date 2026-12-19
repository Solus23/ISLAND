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
import androidx.compose.runtime.remember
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
        accentOverride = accentOverride
    ) {
        val neu = MaterialTheme.neu
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: DashboardDestination.HOME.route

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

        CompositionLocalProvider(
            LocalAnimationFxMode provides prefs.fxMode,
            LocalReducedMotion provides prefs.reducedMotion,
            LocalAnimationSpeed provides prefs.animationSpeed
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
                    if (!useRail) {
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
                    if (useRail) {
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
                                    onUpdatePrefs = viewModel::updatePreferences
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
                                    onCollapseOutside = viewModel::collapseIsland
                                )
                            }

                            composable(DashboardDestination.ACTIVITIES.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentInstalledApps by viewModel.installedApps.collectAsStateWithLifecycle()
                                val currentHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()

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
                                    onCopyHistoryOtp = { code -> viewModel.copyCommandToClipboard("OTP", code) },
                                    onRemoveHistoryEntry = viewModel::removeHistoryEntry,
                                    onClearNotificationHistory = viewModel::clearNotificationHistory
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
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
