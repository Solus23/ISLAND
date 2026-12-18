package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.NeumorphicActionTile
import com.example.dynamicisland.ui.components.NeumorphicCard
import com.example.dynamicisland.ui.components.NeumorphicIconWell
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicPowerButton
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.preview.IslandPreviewStage
import com.example.ui.theme.neu

@Composable
fun HomeScreen(
    prefs: IslandPreferences,
    uiState: IslandUiState,
    permissions: PermissionSnapshot,
    overlayRunning: Boolean,
    overlayLayerLabel: String,
    notifConnected: Boolean,
    accessibilityRunning: Boolean,
    callbacks: IslandInteractionCallbacks,
    onToggleIslandEnabled: (Boolean) -> Unit,
    onOpenSystemTab: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onSendTestNotification: () -> Unit,
    onStartDemoTimer: () -> Unit,
    onTogglePreviewMedia: () -> Unit,
    onTogglePreviewDelivery: () -> Unit,
    onTriggerPreviewSmartDrop: () -> Unit,
    onPasteClipboard: () -> Unit,
    onTapToggleExpand: () -> Unit,
    onLongPressContextMenu: () -> Unit,
    onSwipeSwitchActivity: (Int) -> Unit,
    onSwipeDismiss: () -> Unit,
    onCollapseOutside: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val badgeLabel = when {
        !permissions.coreOverlayReady -> stringResource(R.string.service_status_permission_needed)
        prefs.islandEnabled && overlayRunning -> if (overlayLayerLabel.contains("Elevated", ignoreCase = true)) {
            "Elevated Live"
        } else {
            stringResource(R.string.service_status_active)
        }
        else -> stringResource(R.string.service_status_standby)
    }

    val powerTitle = when {
        prefs.islandEnabled && overlayRunning -> "Active"
        prefs.islandEnabled -> "Starting"
        else -> "Standby"
    }

    val powerSubtitle = when {
        !permissions.coreOverlayReady -> "Tap after setup"
        prefs.islandEnabled && overlayRunning -> overlayLayerLabel
        prefs.islandEnabled -> "Waiting for layer"
        else -> "Tap to enable"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimal porcelain header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_headline),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadgePill(
                    label = badgeLabel,
                    isActive = prefs.islandEnabled && overlayRunning,
                    activeColor = neu.success,
                    inactiveColor = if (!permissions.coreOverlayReady) neu.danger else neu.mutedInk
                )
            }
        }

        // Hero recessed phone-bezel preview stage
        item {
            IslandPreviewStage(
                uiState = uiState,
                prefs = prefs,
                callbacks = callbacks,
                onTapToggleExpand = onTapToggleExpand,
                onLongPressContextMenu = onLongPressContextMenu,
                onSwipeSwitchActivity = onSwipeSwitchActivity,
                onSwipeDismiss = onSwipeDismiss,
                onCollapseOutside = onCollapseOutside,
                accessibilityActionsAvailable = accessibilityRunning
            )
        }

        // 2-Column Tactile Control Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeumorphicPowerButton(
                    isEnabled = prefs.islandEnabled,
                    isActiveRunning = overlayRunning,
                    statusLabel = powerTitle,
                    subtitle = powerSubtitle,
                    onToggle = { onToggleIslandEnabled(!prefs.islandEnabled) },
                    modifier = Modifier.weight(1f)
                )

                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CompactStatTile(
                        title = "Power Score",
                        value = "${permissions.powerScorePercent}%",
                        caption = if (permissions.writeSecureSettingsGranted) "ADB Unlocked" else "Tap to boost",
                        icon = Icons.Rounded.Shield,
                        tint = when {
                            permissions.powerScorePercent >= 80 -> neu.success
                            permissions.powerScorePercent >= 45 -> primary
                            else -> neu.warning
                        },
                        onClick = onOpenSystemTab,
                        testTag = "home_power_score_tile"
                    )
                    CompactStatTile(
                        title = "Notif Bridge",
                        value = if (notifConnected) "Connected" else if (permissions.notificationListenerGranted) "Ready" else "Off",
                        caption = if (permissions.accessibilityServiceEnabled) "Elevated ready" else "Standard layer",
                        icon = Icons.Rounded.Layers,
                        tint = if (notifConnected) neu.success else secondary,
                        onClick = {
                            if (!permissions.notificationListenerGranted) {
                                onRequestNotificationAccess()
                            } else {
                                onOpenSystemTab()
                            }
                        },
                        testTag = "home_bridge_tile"
                    )
                }
            }
        }

        // Compact inline setup card (hidden once core overlay + notification access are ready)
        if (!permissions.coreOverlayReady || !permissions.notificationListenerGranted) {
            item {
                NeumorphicCard(verticalSpacing = 12.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeumorphicIconWell(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Quick Setup",
                            tint = neu.warning,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = neu.ink
                            )
                            Text(
                                text = "Grant overlay and notification access to activate the live pill.",
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.mutedInk
                            )
                        }
                    }

                    NeumorphicInsetPanel(contentPadding = 10.dp, verticalSpacing = 8.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!permissions.coreOverlayReady) {
                                NeumorphicPillButton(
                                    text = "Elevated Layer",
                                    onClick = onRequestAccessibility,
                                    emphasized = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_setup_accessibility_btn")
                                )
                                NeumorphicPillButton(
                                    text = "Overlay",
                                    onClick = onRequestOverlayPermission,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_setup_overlay_btn")
                                )
                            } else {
                                NeumorphicPillButton(
                                    text = "Notification Access",
                                    onClick = onRequestNotificationAccess,
                                    emphasized = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_setup_notif_btn")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x3 Tactile Live Sandbox Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Interactive Sandbox",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "${uiState.activities.size} active",
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.mutedInk
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_notification_btn),
                        icon = Icons.Rounded.NotificationsActive,
                        tint = primary,
                        onClick = onSendTestNotification,
                        testTag = "send_test_notification_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_timer_btn),
                        icon = Icons.Rounded.Timer,
                        tint = neu.warning,
                        onClick = onStartDemoTimer,
                        testTag = "start_demo_timer_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_music_btn),
                        icon = Icons.Rounded.MusicNote,
                        tint = secondary,
                        onClick = onTogglePreviewMedia,
                        testTag = "preview_media_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_delivery_btn),
                        icon = Icons.Rounded.LocalShipping,
                        tint = neu.success,
                        onClick = onTogglePreviewDelivery,
                        testTag = "preview_delivery_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_origin_drop_btn),
                        icon = Icons.Rounded.AutoAwesome,
                        tint = primary,
                        onClick = onTriggerPreviewSmartDrop,
                        testTag = "preview_smart_drop_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeumorphicActionTile(
                        label = stringResource(R.string.test_paste_btn),
                        icon = Icons.Rounded.ContentPaste,
                        tint = secondary,
                        onClick = onPasteClipboard,
                        testTag = "paste_clipboard_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun CompactStatTile(
    title: String,
    value: String,
    caption: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val neu = MaterialTheme.neu
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp)
            .neuRaised(cornerRadius = 22.dp, elevation = 9.dp, offset = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeumorphicIconWell(
            icon = icon,
            contentDescription = title,
            tint = tint,
            size = 38.dp,
            iconSize = 19.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = neu.mutedInk,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = neu.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = neu.mutedInk,
            modifier = Modifier.size(18.dp)
        )
    }
}
