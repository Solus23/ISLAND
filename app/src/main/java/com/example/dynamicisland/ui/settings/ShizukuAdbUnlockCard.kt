package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.utils.AdbCommandHelper
import com.example.dynamicisland.utils.ShizukuSnapshot
import com.example.dynamicisland.utils.ShizukuStatus
import com.example.ui.theme.SpaceMonoFamily
import com.example.ui.theme.neu

@Composable
fun ShizukuAdbUnlockCard(
    prefs: IslandPreferences,
    permissions: PermissionSnapshot,
    shizuku: ShizukuSnapshot,
    packageName: String,
    onRequestShizukuPermission: () -> Unit,
    onRunShizukuUnlock: () -> Unit,
    onRefreshShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleSuppressHeadsUp: (Boolean) -> Unit,
    onRestoreSystemHeadsUp: () -> Unit,
    onRunSelfHealBridges: () -> Unit,
    onCopyCommand: (String, String) -> Unit
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val adbCommands = remember(packageName) { AdbCommandHelper.buildCommands(packageName) }
    val combinedAdbCommand = remember(packageName) { AdbCommandHelper.buildCombinedShellCommand(packageName) }
    val combinedRawShell = remember(packageName) { AdbCommandHelper.buildCombinedRawShellCommand(packageName) }

    var showIndividualAdb by remember { mutableStateOf(false) }
    var useRawShellMode by remember(shizuku.isInstalled, shizuku.isBinderAlive) {
        mutableStateOf(shizuku.isInstalled || shizuku.isBinderAlive)
    }

    val badgeLabel = when {
        permissions.writeSecureSettingsGranted -> "Unlocked"
        shizuku.status == ShizukuStatus.READY -> "Shizuku Ready"
        shizuku.status == ShizukuStatus.PERMISSION_REQUIRED -> "Authorize"
        shizuku.status == ShizukuStatus.STOPPED -> "Stopped"
        else -> "Locked"
    }
    val badgeActive = permissions.writeSecureSettingsGranted || shizuku.status == ShizukuStatus.READY
    val badgeColor = when {
        permissions.writeSecureSettingsGranted -> neu.success
        shizuku.status == ShizukuStatus.READY -> primary
        shizuku.status == ShizukuStatus.PERMISSION_REQUIRED -> neu.warning
        else -> neu.mutedInk
    }

    val guidanceTitle = when {
        permissions.writeSecureSettingsGranted -> "Secure Settings Unlocked"
        shizuku.status == ShizukuStatus.READY -> "Ready — 1 Tap to Unlock"
        shizuku.status == ShizukuStatus.PERMISSION_REQUIRED -> "Shizuku Connected — Permission Needed"
        shizuku.status == ShizukuStatus.STOPPED -> "Shizuku Installed, Not Started"
        else -> "Unlock via Shizuku or PC ADB"
    }
    val guidanceBody = when {
        permissions.writeSecureSettingsGranted ->
            "You're unlocked! Duplicate popup muting and bridge auto-repair are active until you uninstall the app. " +
                if (shizuku.isBinderAlive) "Shizuku is live (${shizuku.modeLabel})." else "You can stop Shizuku anytime if you want."
        shizuku.status == ShizukuStatus.READY ->
            "Shizuku (${shizuku.modeLabel}) is running and authorized. Tap \"Unlock Now with Shizuku\" below to grant Secure Settings and all background stability rules automatically."
        shizuku.status == ShizukuStatus.PERMISSION_REQUIRED ->
            "Great — Shizuku (${shizuku.modeLabel}) is detected! Tap \"Authorize Shizuku\" below, then press \"Allow all the time\" in the Shizuku popup."
        shizuku.status == ShizukuStatus.STOPPED ->
            "Shizuku is installed on your phone, but its background service isn't running yet. Tap \"Open Shizuku\", start it using Wireless Debugging, then come back and tap \"Refresh\"."
        else ->
            "Install Shizuku and start it via Wireless Debugging for a 1-tap phone unlock — or copy the PC ADB command below."
    }

    GlassDashboardCard(modifier = Modifier.testTag("shizuku_adb_unlock_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Shizuku & ADB Unlock",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
            }
            StatusBadgePill(
                label = badgeLabel,
                isActive = badgeActive,
                activeColor = badgeColor,
                inactiveColor = badgeColor
            )
        }

        // Clear live guidance box explaining exact current status and next action
        NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 8.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Text(
                    text = guidanceTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
            }
            Text(
                text = guidanceBody,
                style = MaterialTheme.typography.bodySmall,
                color = neu.mutedInk,
                lineHeight = 18.sp
            )

            // 3-step live Shizuku checklist
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ShizukuStepRow(
                    step = "1",
                    text = "Start Shizuku via Wireless Debugging",
                    done = shizuku.isBinderAlive || permissions.writeSecureSettingsGranted,
                    doneColor = neu.success,
                    pendingColor = neu.mutedInk
                )
                ShizukuStepRow(
                    step = "2",
                    text = "Authorize Dynamic Island in Shizuku",
                    done = shizuku.isAuthorized || permissions.writeSecureSettingsGranted,
                    doneColor = neu.success,
                    pendingColor = neu.mutedInk
                )
                ShizukuStepRow(
                    step = "3",
                    text = "Grant WRITE_SECURE_SETTINGS & stability rules",
                    done = permissions.writeSecureSettingsGranted,
                    doneColor = neu.success,
                    pendingColor = neu.mutedInk
                )
            }
        }

        // Primary live Shizuku action row tailored to exact state
        when {
            shizuku.isRunningUnlock -> {
                NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 6.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = primary
                        )
                        Text(
                            text = shizuku.lastResultSummary ?: "Applying unlock commands via Shizuku…",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.ink
                        )
                    }
                }
            }
            shizuku.status == ShizukuStatus.PERMISSION_REQUIRED -> {
                NeumorphicPillButton(
                    text = "Authorize Shizuku",
                    icon = Icons.Rounded.LockOpen,
                    onClick = onRequestShizukuPermission,
                    emphasized = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shizuku_authorize_btn")
                )
            }
            shizuku.status == ShizukuStatus.READY -> {
                NeumorphicPillButton(
                    text = if (permissions.writeSecureSettingsGranted) {
                        "Re-Apply Stability Tweaks with Shizuku"
                    } else {
                        "Unlock Now with Shizuku"
                    },
                    icon = Icons.Rounded.Bolt,
                    onClick = onRunShizukuUnlock,
                    emphasized = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shizuku_unlock_btn")
                )
            }
        }

        // Utility row: Open Shizuku + Refresh Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (shizuku.isInstalled) {
                NeumorphicPillButton(
                    text = "Open Shizuku",
                    icon = Icons.Rounded.Launch,
                    onClick = onOpenShizuku,
                    emphasized = shizuku.status == ShizukuStatus.STOPPED,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shizuku_open_btn")
                )
            }
            NeumorphicPillButton(
                text = "Refresh Status",
                icon = Icons.Rounded.Refresh,
                onClick = onRefreshShizuku,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shizuku_refresh_btn")
            )
        }

        // Live per-command Shizuku execution output
        if (!shizuku.lastResultSummary.isNullOrBlank() || shizuku.lastLogLines.isNotEmpty()) {
            NeumorphicInsetPanel(contentPadding = 12.dp, verticalSpacing = 4.dp) {
                shizuku.lastResultSummary?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (permissions.writeSecureSettingsGranted) neu.success else neu.ink,
                        modifier = Modifier.testTag("shizuku_result_summary")
                    )
                }
                shizuku.lastLogLines.forEach { line ->
                    val lineColor = when {
                        line.startsWith("OK:") -> neu.success
                        line.startsWith("Error:") -> neu.danger
                        else -> neu.mutedInk
                    }
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = SpaceMonoFamily,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = lineColor
                    )
                }
            }
        }

        // Privileged toggles unlocked by WRITE_SECURE_SETTINGS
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
                modifier = Modifier
                    .weight(1f)
                    .testTag("restore_heads_up_btn")
            )
            NeumorphicPillButton(
                text = stringResource(R.string.self_heal_bridges_btn),
                icon = Icons.Rounded.Build,
                onClick = onRunSelfHealBridges,
                enabled = permissions.writeSecureSettingsGranted,
                modifier = Modifier
                    .weight(1f)
                    .testTag("self_heal_bridges_btn")
            )
        }

        // Android 13-15 restricted settings hint for sideloaded APKs
        Text(
            text = "Tip (Android 13–15 / Samsung): If Notification or Accessibility toggle is greyed out, open App Info → ⋮ (top right) → Allow restricted settings.",
            style = MaterialTheme.typography.bodySmall,
            color = neu.mutedInk,
            lineHeight = 17.sp
        )

        // Manual command syntax toggle: rish/Termux vs PC ADB
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = useRawShellMode,
                onClick = { useRawShellMode = true },
                label = { Text("Shizuku / rish Shell", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.18f),
                    selectedLabelColor = primary
                ),
                modifier = Modifier.testTag("adb_mode_shell_chip")
            )
            FilterChip(
                selected = !useRawShellMode,
                onClick = { useRawShellMode = false },
                label = { Text("PC ADB", maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = primary.copy(alpha = 0.18f),
                    selectedLabelColor = primary
                ),
                modifier = Modifier.testTag("adb_mode_pc_chip")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeumorphicPillButton(
                text = if (useRawShellMode) "Copy rish Command" else stringResource(R.string.copy_all_adb_btn),
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val cmd = if (useRawShellMode) combinedRawShell else combinedAdbCommand
                    val label = if (useRawShellMode) "Shizuku / rish Commands" else "All ADB Commands"
                    onCopyCommand(label, cmd)
                },
                emphasized = !permissions.writeSecureSettingsGranted && shizuku.status != ShizukuStatus.READY,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("copy_all_adb_btn")
            )
            NeumorphicPillButton(
                text = stringResource(R.string.developer_options_btn),
                icon = Icons.Rounded.DeveloperMode,
                onClick = onOpenDeveloperOptions,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_dev_options_btn")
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
                val displayedCmd = if (useRawShellMode) item.shellCommand else item.command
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
                            onClick = { onCopyCommand(item.title, displayedCmd) },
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
                        text = displayedCmd,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = SpaceMonoFamily,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .padding(vertical = 2.dp)
                    )
                }
            }
            NeumorphicPillButton(
                text = "Open App Info (Restricted Settings)",
                onClick = onOpenAppInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_app_info_restricted_btn")
            )
        }
    }
}

@Composable
private fun ShizukuStepRow(
    step: String,
    text: String,
    done: Boolean,
    doneColor: Color,
    pendingColor: Color
) {
    val neu = MaterialTheme.neu
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (done) "Step $step done" else "Step $step pending",
            tint = if (done) doneColor else pendingColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$step. $text",
            style = MaterialTheme.typography.bodySmall,
            color = if (done) neu.ink else neu.mutedInk,
            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
