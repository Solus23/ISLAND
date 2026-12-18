package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.DiagnosticsReport
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.PermissionRowCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.CoralCall
import com.example.ui.theme.EmeraldCharge

@Composable
fun SettingsScreen(
    prefs: IslandPreferences,
    permissions: PermissionSnapshot,
    diagnostics: DiagnosticsReport,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "System & Permissions",
                subtitle = "Manage system access, OEM battery guidance, diagnostics, and privacy"
            )
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Permission Manager")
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
                PermissionRowCard(
                    title = stringResource(R.string.perm_post_notif_title),
                    description = stringResource(R.string.perm_post_notif_desc),
                    icon = Icons.Rounded.Notifications,
                    isGranted = permissions.postNotificationsGranted,
                    onGrantClick = onRequestPostNotifications,
                    testTag = "perm_post_notif_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_bluetooth_title),
                    description = stringResource(R.string.perm_bluetooth_desc),
                    icon = Icons.Rounded.Bluetooth,
                    isGranted = permissions.bluetoothConnectGranted,
                    onGrantClick = onRequestBluetooth,
                    testTag = "perm_bluetooth_btn"
                )
                PermissionRowCard(
                    title = stringResource(R.string.perm_phone_title),
                    description = stringResource(R.string.perm_phone_desc),
                    icon = Icons.Rounded.Call,
                    isGranted = permissions.readPhoneStateGranted,
                    isOptional = true,
                    onGrantClick = onRequestPhoneState,
                    testTag = "perm_phone_btn"
                )
            }
        }

        item {
            GlassDashboardCard {
                ToggleSettingRow(
                    title = "Restore Overlay After Reboot",
                    subtitle = "Automatically resume the floating island when device restarts",
                    icon = Icons.Rounded.PowerSettingsNew,
                    checked = prefs.autoStartOnBoot,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(autoStartOnBoot = checked) } },
                    testTag = "switch_auto_boot"
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(
                    title = stringResource(R.string.battery_guidance_title),
                    subtitle = stringResource(R.string.battery_guidance_body)
                )
                Text(
                    text = diagnostics.oemGuidance,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_battery_settings_btn")
                    ) {
                        Text(stringResource(R.string.open_battery_settings), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_app_info_btn")
                    ) {
                        Text(stringResource(R.string.open_app_info), maxLines = 1)
                    }
                }
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = stringResource(R.string.diagnostics_title))
                DiagnosticLine("Device", "${diagnostics.manufacturer} ${diagnostics.model}")
                DiagnosticLine("Android OS", "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
                DiagnosticLine(
                    "RenderEffect Blur",
                    if (diagnostics.supportsRenderEffectBlur) "Native Hardware Blur (API 31+)" else "Layered Glass Fallback"
                )
                DiagnosticLine("Overlay Service", if (diagnostics.overlayServiceRunning) "Running" else "Stopped")
                DiagnosticLine(
                    "Notification Bridge",
                    if (diagnostics.notificationListenerConnected) "Connected" else "Disconnected"
                )
                DiagnosticLine(
                    "Engine State",
                    "${diagnostics.displayState} • ${diagnostics.activeActivityCount} active (${diagnostics.activePrimaryType})"
                )
                diagnostics.lastError?.let { err ->
                    DiagnosticLine("Last Error", err)
                }
            }
        }

        item {
            GlassDashboardCard {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = EmeraldCharge
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.privacy_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.privacy_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.app_version_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            FilledTonalButton(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CoralCall.copy(alpha = 0.18f),
                    contentColor = CoralCall
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_preferences_btn")
            ) {
                Text(stringResource(R.string.reset_preferences))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_preferences)) },
            text = { Text("Restore all appearance, activity, and gesture preferences back to default?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPreferences()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_btn")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
