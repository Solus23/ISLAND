package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.dynamicisland.domain.model.DiagnosticsReport
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicScoreRing
import com.example.dynamicisland.ui.components.PermissionRowCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.roundToIntStep
import com.example.dynamicisland.utils.AdbCommandHelper
import com.example.ui.theme.neu

@Composable
fun SettingsScreen(
    prefs: IslandPreferences,
    permissions: PermissionSnapshot,
    diagnostics: DiagnosticsReport,
    packageName: String,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onReconnectNotificationBridge: () -> Unit,
    onRequestIgnoreBatteryOpt: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onOpenOemAutoStart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onToggleSuppressHeadsUp: (Boolean) -> Unit,
    onRestoreSystemHeadsUp: () -> Unit,
    onRunSelfHealBridges: () -> Unit,
    onCopyCommand: (String, String) -> Unit,
    onResetPreferences: () -> Unit,
    installedApps: List<InstalledAppInfo> = emptyList(),
    onOpenAutoHideApps: () -> Unit = {},
    onToggleHiddenPackage: (String) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenAiAgent: () -> Unit = {},
    onOpenAnimationStudio: () -> Unit = {},
    onOpenAiHub: () -> Unit = {},
    onOpenCursorStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val adbCommands = remember(packageName) { AdbCommandHelper.buildCommands(packageName) }
    val combinedAdbCommand = remember(packageName) { AdbCommandHelper.buildCombinedShellCommand(packageName) }
    var showIndividualAdb by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showAutoHideDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "System & Power",
                subtitle = "Elevated sideload access, OEM stability, and one-time ADB unlocks"
            )
        }

        // Power Readiness Hero Card
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    NeumorphicScoreRing(
                        percent = permissions.powerScorePercent,
                        size = 112.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadgePill(
                            label = "Third-Party Power Mode",
                            isActive = permissions.powerScorePercent >= 60,
                            activeColor = primary,
                            inactiveColor = neu.warning
                        )
                        HeroStatusLine(
                            label = "Layer",
                            value = diagnostics.overlayLayerLabel
                        )
                        HeroStatusLine(
                            label = "Battery",
                            value = if (permissions.ignoringBatteryOptimizations) "Unrestricted" else "Optimized"
                        )
                        HeroStatusLine(
                            label = "ADB Unlock",
                            value = if (permissions.writeSecureSettingsGranted) "Unlocked" else "Locked"
                        )
                    }
                }
            }
        }

        // Android 13+ Sideload Tip
        item {
            NeumorphicInsetPanel(contentPadding = 14.dp, verticalSpacing = 10.dp) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.sideload_tip_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = neu.ink
                        )
                        Text(
                            text = stringResource(R.string.sideload_tip_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.mutedInk
                        )
                    }
                }
                NeumorphicPillButton(
                    text = stringResource(R.string.open_app_info),
                    icon = Icons.Rounded.SettingsApplications,
                    onClick = onOpenAppInfo,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Gemini AI Agent, Studio & Expansion Hub Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Studios & AI Island Brain",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.ai_agent_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                NeumorphicPillButton(
                    text = "Open AI Providers & Agent",
                    icon = Icons.Rounded.RocketLaunch,
                    emphasized = true,
                    onClick = onOpenAiAgent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_ai_btn")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.animation_studio_title),
                        onClick = onOpenAnimationStudio,
                        modifier = Modifier.weight(1f).testTag("settings_open_studio_btn")
                    )
                    NeumorphicPillButton(
                        text = stringResource(R.string.ai_hub_title),
                        onClick = onOpenAiHub,
                        modifier = Modifier.weight(1f).testTag("settings_open_ai_hub_btn")
                    )
                }
                NeumorphicPillButton(
                    text = stringResource(R.string.cursor_studio_title),
                    onClick = onOpenCursorStudio,
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_cursor_studio_btn")
                )
                ToggleSettingRow(
                    title = stringResource(R.string.screen_recording_hide_label),
                    subtitle = stringResource(R.string.screen_recording_hide_desc),
                    icon = Icons.Rounded.VisibilityOff,
                    checked = prefs.hideDuringScreenRecording,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideDuringScreenRecording = v) } },
                    testTag = "settings_toggle_hide_recording"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.manual_hide_island_label),
                    subtitle = stringResource(R.string.manual_hide_island_desc),
                    icon = Icons.Rounded.VisibilityOff,
                    checked = prefs.manualHideIsland,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(manualHideIsland = v) } },
                    testTag = "settings_toggle_manual_hide"
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.dynamicisland.domain.model.CutoutProtectionMode.entries.forEach { mode ->
                        NeumorphicPillButton(
                            text = "Cutout: ${mode.label}",
                            emphasized = prefs.cutoutProtectionMode == mode,
                            onClick = { onUpdatePrefs { it.copy(cutoutProtectionMode = mode) } },
                            modifier = Modifier.testTag("settings_cutout_mode_${mode.name.lowercase()}")
                        )
                    }
                }
                SliderSettingRow(
                    label = "Cutout Safety Padding",
                    value = prefs.cutoutManualPaddingDp,
                    valueRange = 0f..16f,
                    steps = 15,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(cutoutManualPaddingDp = v.roundToIntStep().toFloat()) } },
                    testTag = "settings_slider_cutout_padding"
                )
            }
        }

        // Default Auto-Timer Out Pill Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.auto_timer_out_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.auto_timer_out_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                SliderSettingRow(
                    label = stringResource(R.string.compact_auto_hide_label),
                    value = prefs.autoHideDurationSec.toFloat(),
                    valueRange = 3f..15f,
                    steps = 11,
                    valueFormatter = { "${it.roundToIntStep()} sec" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(autoHideDurationSec = v.roundToIntStep().coerceIn(3, 15)) } },
                    testTag = "settings_slider_auto_hide"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 8, 12, 15).forEach { sec ->
                        NeumorphicPillButton(
                            text = "${sec}s",
                            emphasized = prefs.autoHideDurationSec == sec,
                            onClick = { onUpdatePrefs { it.copy(autoHideDurationSec = sec) } },
                            modifier = Modifier.testTag("settings_compact_timeout_chip_${sec}s")
                        )
                    }
                }
                SliderSettingRow(
                    label = stringResource(R.string.expanded_timeout_label),
                    value = prefs.expandedAutoCollapseSec.toFloat(),
                    valueRange = 0f..20f,
                    steps = 19,
                    valueFormatter = {
                        val s = it.roundToIntStep()
                        if (s == 0) "Off" else "$s sec"
                    },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedAutoCollapseSec = v.roundToIntStep().coerceIn(0, 20)) } },
                    testTag = "settings_slider_expanded_timeout"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 3, 5, 8, 12, 15, 20).forEach { sec ->
                        NeumorphicPillButton(
                            text = if (sec == 0) "Off" else "${sec}s",
                            emphasized = prefs.expandedAutoCollapseSec == sec,
                            onClick = { onUpdatePrefs { it.copy(expandedAutoCollapseSec = sec) } },
                            modifier = Modifier.testTag("settings_expanded_timeout_chip_${sec}s")
                        )
                    }
                }
                ToggleSettingRow(
                    title = stringResource(R.string.show_timeout_bar_label),
                    subtitle = stringResource(R.string.show_timeout_bar_desc),
                    icon = Icons.Rounded.LinearScale,
                    checked = prefs.showAutoTimeoutBar,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showAutoTimeoutBar = v) } },
                    testTag = "settings_toggle_timeout_bar"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.auto_expand_alert_label),
                    subtitle = stringResource(R.string.auto_expand_alert_desc),
                    icon = Icons.Rounded.OpenInFull,
                    checked = prefs.autoExpandOnAlert,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoExpandOnAlert = v) } },
                    testTag = "settings_toggle_auto_expand_alert"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.hide_when_idle_label),
                    subtitle = stringResource(R.string.hide_when_idle_desc),
                    icon = Icons.Rounded.VisibilityOff,
                    checked = prefs.hideWhenIdle,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideWhenIdle = v) } },
                    testTag = "settings_toggle_hide_when_idle"
                )
                NeumorphicPillButton(
                    text = stringResource(R.string.reset_timeout_defaults_btn),
                    icon = Icons.Rounded.Schedule,
                    onClick = {
                        onUpdatePrefs {
                            it.copy(
                                autoHideDurationSec = 5,
                                expandedAutoCollapseSec = 5,
                                showAutoTimeoutBar = true,
                                autoExpandOnAlert = false
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_timeout_defaults_btn")
                )
            }
        }

        // Core & Elevated Access Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Core & Elevated Access",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                PermissionRowCard(
                    title = stringResource(R.string.perm_accessibility_title),
                    description = stringResource(R.string.perm_accessibility_desc),
                    icon = Icons.Rounded.AccessibilityNew,
                    isGranted = permissions.accessibilityServiceEnabled,
                    onGrantClick = onRequestAccessibility,
                    actionLabel = "Open",
                    testTag = "perm_accessibility_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_overlay_title),
                    description = stringResource(R.string.perm_overlay_desc),
                    icon = Icons.Rounded.Layers,
                    isGranted = permissions.overlayGranted,
                    onGrantClick = onRequestOverlayPermission,
                    testTag = "perm_overlay_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_notif_listener_title),
                    description = stringResource(R.string.perm_notif_listener_desc),
                    icon = Icons.Rounded.NotificationsActive,
                    isGranted = permissions.notificationListenerGranted,
                    onGrantClick = onRequestNotificationListener,
                    testTag = "perm_listener_btn"
                )
                if (permissions.notificationListenerGranted) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.reconnect_bridge_btn),
                        icon = Icons.Rounded.Refresh,
                        onClick = onReconnectNotificationBridge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reconnect_bridge_btn")
                    )
                }
                PermissionRowCard(
                    title = stringResource(R.string.perm_battery_opt_title),
                    description = stringResource(R.string.perm_battery_opt_desc),
                    icon = Icons.Rounded.BatterySaver,
                    isGranted = permissions.ignoringBatteryOptimizations,
                    onGrantClick = onRequestIgnoreBatteryOpt,
                    actionLabel = "Allow",
                    testTag = "perm_battery_opt_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_post_notif_title),
                    description = stringResource(R.string.perm_post_notif_desc),
                    icon = Icons.Rounded.Notifications,
                    isGranted = permissions.postNotificationsGranted,
                    isOptional = true,
                    onGrantClick = onRequestPostNotifications,
                    testTag = "perm_post_notif_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_bluetooth_title),
                    description = stringResource(R.string.perm_bluetooth_desc),
                    icon = Icons.Rounded.Bluetooth,
                    isGranted = permissions.bluetoothConnectGranted,
                    isOptional = true,
                    onGrantClick = onRequestBluetooth,
                    testTag = "perm_bluetooth_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_phone_title),
                    description = stringResource(R.string.perm_phone_desc),
                    icon = Icons.Rounded.Call,
                    isGranted = permissions.readPhoneStateGranted && permissions.answerPhoneCallsGranted,
                    isOptional = true,
                    onGrantClick = onRequestPhoneState,
                    testTag = "perm_phone_btn"
                )
            }
        }

        // Stability & OEM Controls Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.battery_guidance_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                ToggleSettingRow(
                    title = stringResource(R.string.prefer_accessibility_label),
                    subtitle = stringResource(R.string.prefer_accessibility_desc),
                    icon = Icons.Rounded.Layers,
                    checked = prefs.preferAccessibilityOverlay,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(preferAccessibilityOverlay = v) } },
                    testTag = "toggle_prefer_accessibility"
                )
                ToggleSettingRow(
                    title = "Restore After Reboot",
                    subtitle = "Automatically restart the pill and rebind listeners after device boot or update",
                    icon = Icons.Rounded.PowerSettingsNew,
                    checked = prefs.autoStartOnBoot,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoStartOnBoot = v) } },
                    testTag = "toggle_auto_start_boot"
                )
                NeumorphicPillButton(
                    text = if (prefs.hiddenInPackages.isEmpty()) {
                        stringResource(R.string.auto_hide_apps_btn)
                    } else {
                        "${stringResource(R.string.auto_hide_apps_btn)} • ${prefs.hiddenInPackages.size}"
                    },
                    icon = Icons.Rounded.Apps,
                    onClick = {
                        onOpenAutoHideApps()
                        showAutoHideDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_auto_hide_apps_btn")
                )

                NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 4.dp) {
                    Text(
                        text = "${diagnostics.manufacturer} • ${diagnostics.model}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = diagnostics.oemGuidance.ifBlank { stringResource(R.string.battery_guidance_body) },
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }

                NeumorphicPillButton(
                    text = stringResource(R.string.oem_autostart_btn),
                    icon = Icons.Rounded.RocketLaunch,
                    onClick = onOpenOemAutoStart,
                    emphasized = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("oem_autostart_btn")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.open_battery_settings),
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicPillButton(
                        text = stringResource(R.string.open_app_info),
                        onClick = onOpenAppInfo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // One-Time ADB Power Unlock Card
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "One-Time ADB Unlock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = neu.ink
                        )
                    }
                    StatusBadgePill(
                        label = if (permissions.writeSecureSettingsGranted) "Unlocked" else "Locked",
                        isActive = permissions.writeSecureSettingsGranted,
                        activeColor = neu.success,
                        inactiveColor = neu.mutedInk
                    )
                }

                Text(
                    text = "Run once from a PC over USB or Wireless Debugging (no root, no extra app). Persists across reboots until you uninstall.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                ToggleSettingRow(
                    title = stringResource(R.string.suppress_heads_up_label),
                    subtitle = stringResource(R.string.suppress_heads_up_desc),
                    icon = Icons.Rounded.NotificationsPaused,
                    checked = prefs.suppressSystemHeadsUp,
                    enabled = permissions.writeSecureSettingsGranted,
                    onCheckedChange = onToggleSuppressHeadsUp,
                    testTag = "toggle_suppress_heads_up"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.restore_heads_up_btn),
                        onClick = onRestoreSystemHeadsUp,
                        enabled = permissions.writeSecureSettingsGranted,
                        modifier = Modifier.weight(1f).testTag("restore_heads_up_btn")
                    )
                    NeumorphicPillButton(
                        text = stringResource(R.string.self_heal_bridges_btn),
                        icon = Icons.Rounded.Build,
                        onClick = onRunSelfHealBridges,
                        enabled = permissions.writeSecureSettingsGranted,
                        modifier = Modifier.weight(1f).testTag("self_heal_bridges_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.copy_all_adb_btn),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { onCopyCommand("All ADB Commands", combinedAdbCommand) },
                        emphasized = true,
                        modifier = Modifier.weight(1.15f).testTag("copy_all_adb_btn")
                    )
                    NeumorphicPillButton(
                        text = stringResource(R.string.developer_options_btn),
                        icon = Icons.Rounded.DeveloperMode,
                        onClick = onOpenDeveloperOptions,
                        modifier = Modifier.weight(1f).testTag("open_dev_options_btn")
                    )
                }

                NeumorphicPillButton(
                    text = if (showIndividualAdb) "Hide Individual Commands" else "Show Individual Commands (${adbCommands.size})",
                    icon = if (showIndividualAdb) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    onClick = { showIndividualAdb = !showIndividualAdb },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_individual_adb_btn")
                )

                if (showIndividualAdb) {
                    adbCommands.forEach { item ->
                        NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 6.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = neu.ink
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = neu.mutedInk
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyCommand(item.title, item.command) },
                                    modifier = Modifier.testTag("copy_adb_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy ${item.title}",
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.command,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = primary
                            )
                        }
                    }
                }
            }
        }

        // Backup & Restore Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.backup_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.backup_section_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicPillButton(
                        text = stringResource(R.string.export_backup_btn),
                        icon = Icons.Rounded.Upload,
                        onClick = onExportBackup,
                        emphasized = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_backup_btn")
                    )
                    NeumorphicPillButton(
                        text = stringResource(R.string.import_backup_btn),
                        icon = Icons.Rounded.Download,
                        onClick = onImportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_backup_btn")
                    )
                }
            }
        }

        // Diagnostics & Privacy Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.diagnostics_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 5.dp) {
                    DiagnosticRow("Android", "${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
                    DiagnosticRow("Overlay Layer", diagnostics.overlayLayerLabel)
                    DiagnosticRow("Camera Cutout", diagnostics.cutoutSummary)
                    DiagnosticRow("Notif Bridge", if (diagnostics.notificationListenerConnected) "Connected" else "Disconnected")
                    DiagnosticRow("Accessibility", if (diagnostics.accessibilityEnabled) "Enabled" else "Off")
                    DiagnosticRow("Battery", if (diagnostics.ignoringBatteryOptimizations) "Unrestricted" else "Optimized")
                    DiagnosticRow("Secure Settings", if (diagnostics.writeSecureSettingsGranted) "Granted" else "Locked")
                    DiagnosticRow("Surface Mode", "Opaque AMOLED (0 blur)")
                    DiagnosticRow("Active Pills", "${diagnostics.activeActivityCount} (${diagnostics.activePrimaryType})")
                    if (!diagnostics.lastError.isNullOrBlank()) {
                        DiagnosticRow("Last Error", diagnostics.lastError)
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.api_limits_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 4.dp) {
                    Text(
                        text = stringResource(R.string.api_limits_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.privacy_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.privacy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                Text(
                    text = stringResource(R.string.app_version_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.mutedInk
                )

                NeumorphicPillButton(
                    text = stringResource(R.string.reset_preferences),
                    icon = Icons.Rounded.RestartAlt,
                    tint = neu.danger,
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_preferences_btn")
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all preferences?") },
            text = { Text("This restores style, geometry, gesture, and activity toggles to defaults. Permissions stay unchanged.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetPreferences()
                    }
                ) {
                    Text("Reset", color = neu.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAutoHideDialog) {
        AutoHideAppsDialog(
            enabled = prefs.autoHideInAppsEnabled,
            hiddenPackages = prefs.hiddenInPackages,
            installedApps = installedApps,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(autoHideInAppsEnabled = v) } },
            onTogglePackage = onToggleHiddenPackage,
            onDismiss = { showAutoHideDialog = false }
        )
    }
}

@Composable
private fun HeroStatusLine(label: String, value: String) {
    val neu = MaterialTheme.neu
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = neu.mutedInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = neu.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    val neu = MaterialTheme.neu
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = neu.mutedInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = neu.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
