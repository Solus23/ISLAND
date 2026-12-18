package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CoralCall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.OriginViolet

@Composable
fun ActivitiesScreen(
    prefs: IslandPreferences,
    permissions: PermissionSnapshot,
    installedApps: List<InstalledAppInfo>,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onOpenAppFilter: () -> Unit,
    onToggleAllowedApp: (String) -> Unit,
    onStartTimerSeconds: (Int) -> Unit,
    onStartStopwatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppFilterDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("activities_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Activities",
                subtitle = "Choose which system events and tools appear in your Dynamic Island"
            )
        }

        item {
            GlassDashboardCard {
                ToggleSettingRow(
                    title = stringResource(R.string.activity_notifications),
                    subtitle = stringResource(R.string.activity_notifications_desc),
                    icon = Icons.Rounded.NotificationsActive,
                    checked = prefs.enableNotifications,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableNotifications = checked) } },
                    testTag = "switch_activity_notifications",
                    accentColor = ElectricCyan
                )
                FilledTonalButton(
                    onClick = {
                        onOpenAppFilter()
                        showAppFilterDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_filter_apps")
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    val countLabel = if (prefs.filterAllApps) {
                        "All Apps Allowed"
                    } else {
                        "${prefs.allowedNotificationPackages.size} Selected Apps"
                    }
                    Text("${stringResource(R.string.filter_apps_button)} ($countLabel)")
                }

                ToggleSettingRow(
                    title = stringResource(R.string.activity_media),
                    subtitle = stringResource(R.string.activity_media_desc),
                    icon = Icons.Rounded.MusicNote,
                    checked = prefs.enableMedia,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableMedia = checked) } },
                    testTag = "switch_activity_media",
                    accentColor = OriginViolet
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(
                    title = "OriginOS Smart Features",
                    subtitle = "On-device intent detection, journey tracking, and instant verification code copy"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_smart_drop),
                    subtitle = stringResource(R.string.activity_smart_drop_desc),
                    icon = Icons.Rounded.MoveToInbox,
                    checked = prefs.enableSmartDrop,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableSmartDrop = checked) } },
                    testTag = "switch_activity_smart_drop",
                    accentColor = OriginViolet
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_live_progress),
                    subtitle = stringResource(R.string.activity_live_progress_desc),
                    icon = Icons.Rounded.Route,
                    checked = prefs.enableLiveProgress,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableLiveProgress = checked) } },
                    testTag = "switch_activity_live_progress",
                    accentColor = AmberAlert
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_otp_copy),
                    subtitle = stringResource(R.string.activity_otp_copy_desc),
                    icon = Icons.Rounded.Pin,
                    checked = prefs.enableOtpQuickCopy,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableOtpQuickCopy = checked) } },
                    testTag = "switch_activity_otp_copy",
                    accentColor = EmeraldCharge
                )
                Text(
                    text = stringResource(R.string.origin_drop_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Power & Hardware")
                ToggleSettingRow(
                    title = stringResource(R.string.activity_charging),
                    subtitle = stringResource(R.string.activity_charging_desc),
                    icon = Icons.Rounded.BatteryChargingFull,
                    checked = prefs.enableCharging,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableCharging = checked) } },
                    testTag = "switch_activity_charging",
                    accentColor = EmeraldCharge
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_battery),
                    subtitle = stringResource(R.string.activity_battery_desc),
                    icon = Icons.Rounded.BatteryAlert,
                    checked = prefs.enableBatteryAlerts,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableBatteryAlerts = checked) } },
                    testTag = "switch_activity_battery",
                    accentColor = CoralCall
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_bluetooth),
                    subtitle = stringResource(R.string.activity_bluetooth_desc),
                    icon = Icons.Rounded.BluetoothAudio,
                    checked = prefs.enableBluetooth,
                    onCheckedChange = { checked ->
                        if (checked && !permissions.bluetoothConnectGranted) {
                            onRequestBluetoothPermission()
                        }
                        onUpdatePrefs { it.copy(enableBluetooth = checked) }
                    },
                    testTag = "switch_activity_bluetooth",
                    accentColor = ElectricCyan
                )
                ToggleSettingRow(
                    title = stringResource(R.string.activity_volume),
                    subtitle = stringResource(R.string.activity_volume_desc),
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    checked = prefs.enableVolume,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableVolume = checked) } },
                    testTag = "switch_activity_volume",
                    accentColor = ElectricCyan
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Productivity & Calls")
                ToggleSettingRow(
                    title = stringResource(R.string.activity_timer),
                    subtitle = stringResource(R.string.activity_timer_desc),
                    icon = Icons.Rounded.Timer,
                    checked = prefs.enableTimer,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableTimer = checked) } },
                    testTag = "switch_activity_timer",
                    accentColor = AmberAlert
                )
                if (prefs.enableTimer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                            FilledTonalButton(
                                onClick = { onStartTimerSeconds(sec) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_timer_${sec}s")
                            ) {
                                Text("Start $label", maxLines = 1)
                            }
                        }
                    }
                }

                ToggleSettingRow(
                    title = stringResource(R.string.activity_stopwatch),
                    subtitle = stringResource(R.string.activity_stopwatch_desc),
                    icon = Icons.Rounded.AvTimer,
                    checked = prefs.enableStopwatch,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableStopwatch = checked) } },
                    testTag = "switch_activity_stopwatch",
                    accentColor = ElectricCyan
                )
                if (prefs.enableStopwatch) {
                    FilledTonalButton(
                        onClick = onStartStopwatch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_start_stopwatch")
                    ) {
                        Text("Launch Stopwatch in Island")
                    }
                }

                ToggleSettingRow(
                    title = stringResource(R.string.activity_calls),
                    subtitle = stringResource(R.string.activity_calls_desc),
                    icon = Icons.Rounded.Call,
                    checked = prefs.enableCalls,
                    onCheckedChange = { checked ->
                        if (checked && !permissions.readPhoneStateGranted) {
                            onRequestPhonePermission()
                        }
                        onUpdatePrefs { it.copy(enableCalls = checked) }
                    },
                    testTag = "switch_activity_calls",
                    accentColor = EmeraldCharge
                )
            }
        }
    }

    if (showAppFilterDialog) {
        AppFilterDialog(
            filterAllApps = prefs.filterAllApps,
            allowedPackages = prefs.allowedNotificationPackages,
            installedApps = installedApps,
            onToggleFilterAll = { all -> onUpdatePrefs { it.copy(filterAllApps = all) } },
            onTogglePackage = onToggleAllowedApp,
            onDismiss = { showAppFilterDialog = false }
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
    var search by remember { mutableStateOf("") }
    val filtered = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.filter_apps_button)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow all installed apps", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = filterAllApps,
                        onCheckedChange = onToggleFilterAll
                    )
                }

                if (!filterAllApps) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search apps") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = allowedPackages.contains(app.packageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTogglePackage(app.packageName) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onTogglePackage(app.packageName) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
