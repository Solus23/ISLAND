package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.PermissionRowCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.preview.IslandPreviewStage
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.OriginViolet

@Composable
fun HomeScreen(
    prefs: IslandPreferences,
    uiState: IslandUiState,
    permissions: PermissionSnapshot,
    overlayRunning: Boolean,
    notifConnected: Boolean,
    callbacks: IslandInteractionCallbacks,
    onToggleIslandEnabled: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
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
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_headline),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val statusText = when {
                    !permissions.overlayGranted -> stringResource(R.string.service_status_permission_needed)
                    overlayRunning -> stringResource(R.string.service_status_active)
                    else -> stringResource(R.string.service_status_standby)
                }
                StatusBadgePill(
                    label = statusText,
                    isActive = overlayRunning && permissions.overlayGranted,
                    activeColor = EmeraldCharge,
                    inactiveColor = if (!permissions.overlayGranted) AmberAlert else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("service_status_pill")
                )
            }
        }

        item {
            IslandPreviewStage(
                uiState = uiState,
                prefs = prefs,
                callbacks = callbacks,
                onTapToggleExpand = onTapToggleExpand,
                onLongPressContextMenu = onLongPressContextMenu,
                onSwipeSwitchActivity = onSwipeSwitchActivity,
                onSwipeDismiss = onSwipeDismiss,
                onCollapseOutside = onCollapseOutside
            )
        }

        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (prefs.islandEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.island_enabled_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.island_enabled_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = prefs.islandEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !permissions.overlayGranted) {
                                onRequestOverlayPermission()
                            } else {
                                onToggleIslandEnabled(wantEnable)
                            }
                        },
                        modifier = Modifier.testTag("master_island_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusBadgePill(
                        label = if (permissions.overlayGranted) "Overlay Ready" else "Overlay Needed",
                        isActive = permissions.overlayGranted,
                        modifier = Modifier.weight(1f)
                    )
                    StatusBadgePill(
                        label = if (notifConnected) "Bridge Connected" else "Bridge Off",
                        isActive = notifConnected && permissions.notificationListenerGranted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (!permissions.overlayGranted || !permissions.notificationListenerGranted) {
            item {
                GlassDashboardCard {
                    SectionHeader(
                        title = "Quick Setup",
                        subtitle = "Grant system bridges so Dynamic Island can render above apps and display alerts"
                    )
                    if (!permissions.overlayGranted) {
                        PermissionRowCard(
                            title = stringResource(R.string.perm_overlay_title),
                            description = stringResource(R.string.perm_overlay_desc),
                            icon = Icons.Rounded.Layers,
                            isGranted = false,
                            onGrantClick = onRequestOverlayPermission,
                            testTag = "home_grant_overlay_btn"
                        )
                    }
                    if (!permissions.notificationListenerGranted) {
                        PermissionRowCard(
                            title = stringResource(R.string.perm_notif_listener_title),
                            description = stringResource(R.string.perm_notif_listener_desc),
                            icon = Icons.Rounded.NotificationsNone,
                            isGranted = false,
                            onGrantClick = onRequestNotificationAccess,
                            testTag = "home_grant_listener_btn"
                        )
                    }
                }
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(
                    title = "Interactive Sandbox",
                    subtitle = "Test iOS 27 Liquid Glass morphing, twin-pill stacking, live journeys, and Origin Smart Drop"
                )

                Button(
                    onClick = onSendTestNotification,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_test_notification_btn")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.test_notification_btn))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onStartDemoTimer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_demo_timer_btn")
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("45s Timer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FilledTonalButton(
                        onClick = onTogglePreviewMedia,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_media_btn")
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = OriginViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Media Card", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onTogglePreviewDelivery,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_delivery_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeliveryDining,
                            contentDescription = null,
                            tint = AmberAlert,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.test_delivery_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onTriggerPreviewSmartDrop,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_smart_drop_btn")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.test_origin_drop_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onPasteClipboard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("paste_clipboard_btn")
                    ) {
                        Icon(
                            Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = EmeraldCharge,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.test_paste_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
