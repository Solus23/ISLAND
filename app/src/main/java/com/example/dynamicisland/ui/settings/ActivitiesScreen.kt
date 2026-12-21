package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.NotificationHistoryEntry
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicCard
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicSwitch
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.neuInset
import com.example.ui.theme.neu

@Composable
fun ActivitiesScreen(
    prefs: IslandPreferences,
    permissions: PermissionSnapshot,
    installedApps: List<InstalledAppInfo>,
    notificationHistory: List<NotificationHistoryEntry> = emptyList(),
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onOpenAppFilter: () -> Unit,
    onToggleAllowedApp: (String) -> Unit,
    onStartTimerSeconds: (Int) -> Unit,
    onStartStopwatch: () -> Unit,
    onSetSleepTimerSeconds: (Int) -> Unit = {},
    activeSleepTimerRemainingSec: Int = 0,
    onCopyHistoryOtp: (String) -> Unit = {},
    onRemoveHistoryEntry: (String) -> Unit = {},
    onClearNotificationHistory: () -> Unit = {},
    activityHistoryCount: Int = 0,
    onClearActivityHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    var showAppFilterDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("activities_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Activities",
                subtitle = "Choose which system events, Origin smart triggers, and tools appear"
            )
        }

        // Quick-launch utility bar at top
        item {
            NeumorphicCard(verticalSpacing = 10.dp) {
                Text(
                    text = "Quick Launch",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicPillButton(
                        text = "30s",
                        onClick = { onStartTimerSeconds(30) },
                        modifier = Modifier.weight(1f).testTag("quick_timer_30s")
                    )
                    NeumorphicPillButton(
                        text = "1m",
                        onClick = { onStartTimerSeconds(60) },
                        modifier = Modifier.weight(1f).testTag("quick_timer_1m")
                    )
                    NeumorphicPillButton(
                        text = "5m",
                        onClick = { onStartTimerSeconds(300) },
                        modifier = Modifier.weight(1f).testTag("quick_timer_5m")
                    )
                    NeumorphicPillButton(
                        text = "10m",
                        onClick = { onStartTimerSeconds(600) },
                        modifier = Modifier.weight(1f).testTag("quick_timer_10m")
                    )
                    NeumorphicPillButton(
                        text = "Watch",
                        onClick = onStartStopwatch,
                        emphasized = true,
                        modifier = Modifier.weight(1.25f).testTag("quick_stopwatch_btn")
                    )
                }
                Text(
                    text = "Launch multiple timers concurrently — swipe the pill to switch between them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        // Custom Media Sleep Timer (force pauses/stops all active music players)
        item {
            var sleepHourText by remember { mutableStateOf("0") }
            var sleepMinText by remember { mutableStateOf("15") }
            var sleepSecText by remember { mutableStateOf("0") }
            NeumorphicCard(verticalSpacing = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom Sleep Timer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    if (activeSleepTimerRemainingSec > 0) {
                        Text(
                            text = com.example.dynamicisland.utils.TimeFormatter.formatDurationMs(
                                activeSleepTimerRemainingSec * 1000L
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = primary,
                            modifier = Modifier.testTag("custom_sleep_remaining_label")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = sleepHourText,
                        onValueChange = { v -> sleepHourText = v.filter { it.isDigit() }.take(2) },
                        label = { Text("Hours") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_sleep_hours_input")
                    )
                    OutlinedTextField(
                        value = sleepMinText,
                        onValueChange = { v -> sleepMinText = v.filter { it.isDigit() }.take(2) },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_sleep_minutes_input")
                    )
                    OutlinedTextField(
                        value = sleepSecText,
                        onValueChange = { v -> sleepSecText = v.filter { it.isDigit() }.take(2) },
                        label = { Text("Seconds") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_sleep_seconds_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicPillButton(
                        text = "Start Sleep Timer",
                        emphasized = true,
                        onClick = {
                            val hrs = (sleepHourText.toIntOrNull() ?: 0).coerceIn(0, 24)
                            val mins = (sleepMinText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val secs = (sleepSecText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val total = (hrs * 3600 + mins * 60 + secs).coerceAtMost(24 * 3600)
                            if (total > 0) {
                                onSetSleepTimerSeconds(total)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_sleep_start_btn")
                    )
                    NeumorphicPillButton(
                        text = "Off",
                        onClick = { onSetSleepTimerSeconds(0) },
                        modifier = Modifier.testTag("custom_sleep_cancel_btn")
                    )
                }
                Text(
                    text = "Force-pauses active music across Spotify, YouTube, YT Music, and Samsung Music when time runs out (up to 24h).",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        // OriginOS Smart Engine
        item {
            GlassDashboardCard {
                Text(
                    text = "OriginOS Smart Engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_smart_drop),
                    subtitle = stringResource(R.string.activity_smart_drop_desc),
                    icon = Icons.Rounded.AutoAwesome,
                    checked = prefs.enableSmartDrop,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableSmartDrop = v) } },
                    accentColor = primary,
                    testTag = "toggle_smart_drop"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_live_progress),
                    subtitle = stringResource(R.string.activity_live_progress_desc),
                    icon = Icons.Rounded.LocalShipping,
                    checked = prefs.enableLiveProgress,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableLiveProgress = v) } },
                    accentColor = neu.success,
                    testTag = "toggle_live_progress"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_navigation_pill),
                    subtitle = stringResource(R.string.activity_navigation_pill_desc),
                    icon = Icons.Rounded.Navigation,
                    checked = prefs.enableNavigationPill,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableNavigationPill = v) } },
                    accentColor = primary,
                    testTag = "toggle_navigation_pill"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_download_progress),
                    subtitle = stringResource(R.string.activity_download_progress_desc),
                    icon = Icons.Rounded.Download,
                    checked = prefs.enableDownloadProgress,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableDownloadProgress = v) } },
                    accentColor = secondary,
                    testTag = "toggle_download_progress"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_otp_copy),
                    subtitle = stringResource(R.string.activity_otp_copy_desc),
                    icon = Icons.Rounded.Password,
                    checked = prefs.enableOtpQuickCopy,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableOtpQuickCopy = v) } },
                    accentColor = secondary,
                    testTag = "toggle_otp_copy"
                )
                NeumorphicInsetPanel(contentPadding = 12.dp) {
                    Text(
                        text = stringResource(R.string.origin_drop_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
            }
        }

        // Alerts & Media
        item {
            GlassDashboardCard {
                Text(
                    text = "Alerts & Media",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_notifications),
                    subtitle = stringResource(R.string.activity_notifications_desc),
                    icon = Icons.Rounded.Notifications,
                    checked = prefs.enableNotifications,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableNotifications = v) } },
                    testTag = "toggle_notifications"
                )
                val filterLabel = if (prefs.filterAllApps) {
                    "${stringResource(R.string.filter_apps_button)} • All"
                } else {
                    "${stringResource(R.string.filter_apps_button)} • ${prefs.allowedNotificationPackages.size}"
                }
                NeumorphicPillButton(
                    text = filterLabel,
                    icon = Icons.Rounded.FilterList,
                    onClick = {
                        onOpenAppFilter()
                        showAppFilterDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_app_filter_btn")
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_notification_history),
                    subtitle = stringResource(R.string.activity_notification_history_desc),
                    icon = Icons.Rounded.History,
                    checked = prefs.enableNotificationHistory,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableNotificationHistory = v) } },
                    testTag = "toggle_notification_history"
                )
                NeumorphicPillButton(
                    text = "${stringResource(R.string.view_history_btn)} (${notificationHistory.size})",
                    icon = Icons.Rounded.History,
                    onClick = { showHistoryDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_history_dialog_btn")
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_media),
                    subtitle = stringResource(R.string.activity_media_desc),
                    icon = Icons.Rounded.MusicNote,
                    checked = prefs.enableMedia,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableMedia = v) } },
                    accentColor = secondary,
                    testTag = "toggle_media"
                )
            }
        }

        // System Indicators
        item {
            GlassDashboardCard {
                Text(
                    text = "System Indicators",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_ringer),
                    subtitle = stringResource(R.string.activity_ringer_desc),
                    icon = Icons.Rounded.NotificationsOff,
                    checked = prefs.enableRingerMode,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableRingerMode = v) } },
                    accentColor = neu.danger,
                    testTag = "toggle_ringer_mode"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_flashlight),
                    subtitle = stringResource(R.string.activity_flashlight_desc),
                    icon = Icons.Rounded.FlashlightOn,
                    checked = prefs.enableFlashlight,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableFlashlight = v) } },
                    accentColor = neu.warning,
                    testTag = "toggle_flashlight"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_charging),
                    subtitle = stringResource(R.string.activity_charging_desc),
                    icon = Icons.Rounded.BatteryChargingFull,
                    checked = prefs.enableCharging,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableCharging = v) } },
                    accentColor = neu.success,
                    testTag = "toggle_charging"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_charging_telemetry),
                    subtitle = stringResource(R.string.activity_charging_telemetry_desc),
                    icon = Icons.Rounded.Speed,
                    checked = prefs.enableChargingTelemetry,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableChargingTelemetry = v) } },
                    accentColor = neu.success,
                    testTag = "toggle_charging_telemetry"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_privacy_dots),
                    subtitle = stringResource(R.string.activity_privacy_dots_desc),
                    icon = Icons.Rounded.PrivacyTip,
                    checked = prefs.enablePrivacyDots,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enablePrivacyDots = v) } },
                    accentColor = neu.success,
                    testTag = "toggle_privacy_dots"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_battery),
                    subtitle = stringResource(R.string.activity_battery_desc),
                    icon = Icons.Rounded.BatteryAlert,
                    checked = prefs.enableBatteryAlerts,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableBatteryAlerts = v) } },
                    accentColor = neu.warning,
                    testTag = "toggle_battery_alerts"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_bluetooth),
                    subtitle = stringResource(R.string.activity_bluetooth_desc),
                    icon = Icons.Rounded.Bluetooth,
                    checked = prefs.enableBluetooth,
                    onCheckedChange = { v ->
                        if (v && !permissions.bluetoothConnectGranted) {
                            onRequestBluetoothPermission()
                        }
                        onUpdatePrefs { it.copy(enableBluetooth = v) }
                    },
                    accentColor = primary,
                    testTag = "toggle_bluetooth"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_volume),
                    subtitle = stringResource(R.string.activity_volume_desc),
                    icon = Icons.Rounded.VolumeUp,
                    checked = prefs.enableVolume,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableVolume = v) } },
                    accentColor = primary,
                    testTag = "toggle_volume"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_timer),
                    subtitle = stringResource(R.string.activity_timer_desc),
                    icon = Icons.Rounded.Timer,
                    checked = prefs.enableTimer,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableTimer = v) } },
                    accentColor = neu.warning,
                    testTag = "toggle_timer"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_stopwatch),
                    subtitle = stringResource(R.string.activity_stopwatch_desc),
                    icon = Icons.Rounded.Timer,
                    checked = prefs.enableStopwatch,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableStopwatch = v) } },
                    accentColor = secondary,
                    testTag = "toggle_stopwatch"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_device_status),
                    subtitle = stringResource(R.string.activity_device_status_desc),
                    icon = Icons.Rounded.Devices,
                    checked = prefs.enableDeviceStatusIndicators,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableDeviceStatusIndicators = v) } },
                    accentColor = primary,
                    testTag = "toggle_device_status_indicators"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_calls),
                    subtitle = stringResource(R.string.activity_calls_desc),
                    icon = Icons.Rounded.Call,
                    checked = prefs.enableCalls,
                    onCheckedChange = { v ->
                        if (v && !permissions.readPhoneStateGranted) {
                            onRequestPhonePermission()
                        }
                        onUpdatePrefs { it.copy(enableCalls = v) }
                    },
                    accentColor = neu.success,
                    testTag = "toggle_calls"
                )
            }
        }
        item {
            ActivityIntelligenceAndGroupingCard(
                prefs = prefs,
                historyCount = activityHistoryCount,
                onUpdatePrefs = onUpdatePrefs,
                onClearActivityHistory = onClearActivityHistory
            )
        }
    }

    if (showAppFilterDialog) {
        AppFilterDialog(
            filterAllApps = prefs.filterAllApps,
            allowedPackages = prefs.allowedNotificationPackages,
            installedApps = installedApps,
            onToggleFilterAll = { allowAll ->
                onUpdatePrefs { it.copy(filterAllApps = allowAll) }
            },
            onTogglePackage = onToggleAllowedApp,
            onDismiss = { showAppFilterDialog = false }
        )
    }

    if (showHistoryDialog) {
        NotificationHistoryDialog(
            entries = notificationHistory,
            onCopyOtp = onCopyHistoryOtp,
            onRemoveEntry = onRemoveHistoryEntry,
            onClearAll = onClearNotificationHistory,
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@Composable
private fun AppFilterDialog(
    filterAllApps: Boolean,
    allowedPackages: Set<String>,
    installedApps: List<InstalledAppInfo>,
    onToggleFilterAll: (Boolean) -> Unit,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val neu = MaterialTheme.neu
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, query, allowedPackages) {
        installedApps
            .filter { app ->
                query.isBlank() ||
                    app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { allowedPackages.contains(it.packageName) }
                    .thenBy { it.appName.lowercase() }
            )
    }

    Dialog(onDismissRequest = onDismiss) {
        NeumorphicCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            cornerRadius = 28.dp,
            contentPadding = 18.dp,
            verticalSpacing = 12.dp
        ) {
            Text(
                text = "Allowed Notification Apps",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = neu.ink
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Allow all apps",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = neu.ink
                    )
                    Text(
                        text = "Turn off to pick individual apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                NeumorphicSwitch(
                    checked = filterAllApps,
                    onCheckedChange = onToggleFilterAll,
                    modifier = Modifier.testTag("filter_all_apps_switch")
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed apps") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search apps",
                        tint = neu.mutedInk
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .neuInset(cornerRadius = 18.dp, depth = 4.dp)
            )

            if (filteredApps.isEmpty()) {
                Text(
                    text = "No matching apps found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.mutedInk,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val checked = filterAllApps || allowedPackages.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTogglePackage(app.packageName) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onTogglePackage(app.packageName) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = neu.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            NeumorphicPillButton(
                text = "Done",
                onClick = onDismiss,
                emphasized = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
