package com.example.dynamicisland.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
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
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.ui.theme.DynamicIslandTheme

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
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun DynamicIslandApp(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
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
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.refreshPermissions() }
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

    DynamicIslandTheme(accentOverride = accentOverride) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: DashboardDestination.HOME.route

        fun navigateTo(dest: DashboardDestination) {
            navController.navigate(dest.route) {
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
            phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            DashboardDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            DashboardDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = DashboardDestination.HOME.route,
                            modifier = Modifier.widthIn(max = 680.dp)
                        ) {
                            composable(DashboardDestination.HOME.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentUiState by viewModel.islandUiState.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentOverlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
                                val currentNotifConnected by viewModel.notificationListenerConnected.collectAsStateWithLifecycle()

                                HomeScreen(
                                    prefs = currentPrefs,
                                    uiState = currentUiState,
                                    permissions = currentPerms,
                                    overlayRunning = currentOverlayRunning,
                                    notifConnected = currentNotifConnected,
                                    callbacks = viewModel.islandCallbacks,
                                    onToggleIslandEnabled = viewModel::setIslandEnabled,
                                    onRequestOverlayPermission = {
                                        context.startActivity(viewModel.getOverlayPermissionIntent())
                                    },
                                    onRequestNotificationAccess = {
                                        context.startActivity(viewModel.getNotificationListenerIntent())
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
                                    onCollapseOutside = viewModel::collapseIsland
                                )
                            }

                            composable(DashboardDestination.APPEARANCE.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                AppearanceScreen(
                                    prefs = currentPrefs,
                                    onUpdatePrefs = viewModel::updatePreferences
                                )
                            }

                            composable(DashboardDestination.ACTIVITIES.route) {
                                val currentPrefs by viewModel.preferences.collectAsStateWithLifecycle()
                                val currentPerms by viewModel.permissions.collectAsStateWithLifecycle()
                                val currentInstalledApps by viewModel.installedApps.collectAsStateWithLifecycle()
                                ActivitiesScreen(
                                    prefs = currentPrefs,
                                    permissions = currentPerms,
                                    installedApps = currentInstalledApps,
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onRequestBluetoothPermission = requestBluetooth,
                                    onRequestPhonePermission = requestPhone,
                                    onOpenAppFilter = viewModel::loadInstalledApps,
                                    onToggleAllowedApp = viewModel::toggleAllowedPackage,
                                    onStartTimerSeconds = { sec -> viewModel.startDemoTimer(sec) },
                                    onStartStopwatch = viewModel::startDemoStopwatch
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
                                SettingsScreen(
                                    prefs = currentPrefs,
                                    permissions = currentPerms,
                                    diagnostics = viewModel.buildDiagnosticsReport(),
                                    onUpdatePrefs = viewModel::updatePreferences,
                                    onRequestOverlayPermission = {
                                        context.startActivity(viewModel.getOverlayPermissionIntent())
                                    },
                                    onRequestNotificationListener = {
                                        context.startActivity(viewModel.getNotificationListenerIntent())
                                    },
                                    onRequestPostNotifications = requestPostNotif,
                                    onRequestBluetooth = requestBluetooth,
                                    onRequestPhoneState = requestPhone,
                                    onOpenBatterySettings = {
                                        runCatching {
                                            context.startActivity(viewModel.getBatterySettingsIntent())
                                        }.onFailure {
                                            context.startActivity(viewModel.getAppDetailsIntent())
                                        }
                                    },
                                    onOpenAppInfo = {
                                        context.startActivity(viewModel.getAppDetailsIntent())
                                    },
                                    onResetPreferences = viewModel::resetPreferences
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
