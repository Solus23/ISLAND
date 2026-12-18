package com.example.dynamicisland.ui.island

import android.app.PendingIntent
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.glass.ActivityGlassCard
import com.example.dynamicisland.utils.TimeFormatter
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.FrostMuted

interface IslandInteractionCallbacks {
    fun onCollapse()
    fun onDismiss(activity: IslandActivity)
    fun onSelectActivity(activityId: String)
    fun onSwitchNext()
    fun onOpenSource(activity: IslandActivity)
    fun onTriggerNotificationAction(intent: PendingIntent?)
    fun onMediaTogglePlayPause()
    fun onMediaNext()
    fun onMediaPrevious()
    fun onTimerToggle()
    fun onTimerReset()
    fun onStopwatchToggle()
    fun onStopwatchLap()
    fun onStopwatchReset()
    fun onCloseContextMenu()
}

@Composable
fun ExpandedIslandContent(
    primaryActivity: IslandActivity,
    allActivities: List<IslandActivity>,
    showContextMenu: Boolean,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("expanded_island_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (allActivities.size > 1) {
            MultiActivitySwitcherRow(
                activities = allActivities,
                selectedId = primaryActivity.id,
                onSelect = callbacks::onSelectActivity
            )
        }

        if (showContextMenu) {
            IslandContextMenu(
                primaryActivity = primaryActivity,
                hasMultiple = allActivities.size > 1,
                accentColor = accentColor,
                callbacks = callbacks
            )
        } else {
            when (primaryActivity) {
                is IslandActivity.MediaPlayback -> ExpandedMediaCard(
                    media = primaryActivity,
                    prefs = prefs,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.NotificationAlert -> ExpandedNotificationCard(
                    alert = primaryActivity,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.TimerActivity -> ExpandedTimerCard(
                    timer = primaryActivity,
                    prefs = prefs,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.StopwatchActivity -> ExpandedStopwatchCard(
                    stopwatch = primaryActivity,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.CallStatus -> ExpandedCallCard(
                    call = primaryActivity,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.BatteryStatus -> ExpandedBatteryCard(
                    battery = primaryActivity,
                    prefs = prefs,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.BluetoothDeviceActivity -> ExpandedBluetoothCard(
                    device = primaryActivity,
                    accentColor = accentColor,
                    callbacks = callbacks
                )
                is IslandActivity.VolumeStatus -> ExpandedVolumeCard(
                    volume = primaryActivity,
                    prefs = prefs,
                    accentColor = accentColor
                )
            }
        }
    }
}

@Composable
private fun MultiActivitySwitcherRow(
    activities: List<IslandActivity>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("multi_activity_switcher"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        activities.take(4).forEach { item ->
            val selected = item.id == selectedId
            val tint = LiquidGlassEngine.activityTint(item.type)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) tint.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .clickable { onSelect(item.id) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = iconForActivity(item),
                        contentDescription = item.type.name,
                        tint = if (selected) tint else FrostMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.type.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = if (selected) CrystalWhite else FrostMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedMediaCard(
    media: IslandActivity.MediaPlayback,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedContent(
                targetState = media.artwork,
                transitionSpec = { AnimationEngine.artworkTransition(prefs.reducedMotion, prefs.animationSpeed) },
                label = "expanded_media_art"
            ) { bmp ->
                if (bmp != null) {
                    val img = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconForActivity(media),
                            contentDescription = media.appName,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = CrystalWhite,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (media.artist.isNotBlank()) {
                    Text(
                        text = media.artist,
                        color = FrostMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = media.appName,
                    color = accentColor.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            IconButton(
                onClick = { callbacks.onOpenSource(media) },
                modifier = Modifier.testTag("media_open_app_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open media app",
                    tint = FrostMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (media.durationMs > 0L) {
            val targetProgress = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
                label = "media_progress"
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentColor,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = TimeFormatter.formatDurationMs(media.positionMs),
                        color = FrostMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = TimeFormatter.formatDurationMs(media.durationMs),
                        color = FrostMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = callbacks::onMediaPrevious,
                modifier = Modifier.testTag("media_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = CrystalWhite,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.26f))
                    .clickable(onClick = callbacks::onMediaTogglePlayPause)
                    .testTag("media_play_pause_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                    tint = CrystalWhite,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(
                onClick = callbacks::onMediaNext,
                modifier = Modifier.testTag("media_next_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = CrystalWhite,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpandedNotificationCard(
    alert: IslandActivity.NotificationAlert,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BitmapOrIconBadge(
                bitmap = alert.appIcon,
                fallbackIcon = iconForActivity(alert),
                tint = accentColor,
                contentDescription = alert.appName,
                sizeDp = 42
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.appName,
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = alert.title,
                    color = CrystalWhite,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (alert.text.isNotBlank()) {
                    Text(
                        text = alert.text,
                        color = FrostMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (alert.isClearable) {
                IconButton(
                    onClick = { callbacks.onDismiss(alert) },
                    modifier = Modifier.testTag("notif_dismiss_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = FrostMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { callbacks.onOpenSource(alert) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = accentColor.copy(alpha = 0.22f),
                    contentColor = CrystalWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("notif_open_btn")
            ) {
                Text("Open", maxLines = 1)
            }

            alert.actions.take(2).forEach { action ->
                FilledTonalButton(
                    onClick = { callbacks.onTriggerNotificationAction(action.pendingIntent) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = CrystalWhite
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(action.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ExpandedTimerCard(
    timer: IslandActivity.TimerActivity,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    val progress = if (timer.totalDurationMs > 0L) {
        (timer.remainingMs.toFloat() / timer.totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
        label = "timer_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForActivity(timer),
                        contentDescription = timer.label,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = timer.label,
                        color = FrostMuted,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = TimeFormatter.formatDurationMs(timer.remainingMs),
                        color = CrystalWhite,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = callbacks::onTimerToggle,
                    modifier = Modifier.testTag("timer_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timer.isRunning) "Pause timer" else "Resume timer",
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(
                    onClick = callbacks::onTimerReset,
                    modifier = Modifier.testTag("timer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset timer",
                        tint = FrostMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50)),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.14f)
        )
    }
}

@Composable
private fun ExpandedStopwatchCard(
    stopwatch: IslandActivity.StopwatchActivity,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = if (stopwatch.lapCount > 0) {
                    "Stopwatch • Lap ${stopwatch.lapCount} (${TimeFormatter.formatStopwatchMs(stopwatch.lastLapMs)})"
                } else {
                    "Stopwatch"
                },
                color = FrostMuted,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = TimeFormatter.formatStopwatchMs(stopwatch.elapsedMs),
                color = CrystalWhite,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = callbacks::onStopwatchLap,
                modifier = Modifier.testTag("stopwatch_lap_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = "Lap",
                    tint = CrystalWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = callbacks::onStopwatchToggle,
                modifier = Modifier.testTag("stopwatch_toggle_btn")
            ) {
                Icon(
                    imageVector = if (stopwatch.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (stopwatch.isRunning) "Pause stopwatch" else "Resume stopwatch",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(
                onClick = callbacks::onStopwatchReset,
                modifier = Modifier.testTag("stopwatch_reset_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset stopwatch",
                    tint = FrostMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpandedCallCard(
    call: IslandActivity.CallStatus,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    val elapsed = (SystemClock.elapsedRealtime() - call.startedAtElapsedMs).coerceAtLeast(0L)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(call),
                    contentDescription = call.callStateLabel,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = call.callerName,
                    color = CrystalWhite,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (call.isOngoing) {
                        "${call.callStateLabel} • ${TimeFormatter.formatDurationMs(elapsed)}"
                    } else {
                        call.callStateLabel
                    },
                    color = accentColor,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        IconButton(onClick = { callbacks.onOpenSource(call) }) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open call app",
                tint = FrostMuted
            )
        }
    }
}

@Composable
private fun ExpandedBatteryCard(
    battery: IslandActivity.BatteryStatus,
    prefs: IslandPreferences,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    val progress by animateFloatAsState(
        targetValue = (battery.percentage / 100f).coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
        label = "battery_progress"
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForActivity(battery),
                        contentDescription = battery.sourceLabel,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = battery.sourceLabel,
                        color = CrystalWhite,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (battery.isFull) "Battery full" else if (battery.isCharging) "Power connected" else "Below 20% threshold",
                        color = FrostMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${battery.percentage}%",
                    color = accentColor,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { callbacks.onDismiss(battery) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss battery alert",
                        tint = FrostMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.14f)
        )
    }
}

@Composable
private fun ExpandedBluetoothCard(
    device: IslandActivity.BluetoothDeviceActivity,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(device),
                    contentDescription = device.deviceName,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = device.deviceName,
                    color = CrystalWhite,
                    style = MaterialTheme.typography.titleMedium
                )
                val statusText = buildString {
                    append(if (device.isConnected) "Connected" else "Disconnected")
                    if (device.batteryPercent != null) {
                        append(" • ${device.batteryPercent}% Battery")
                    }
                }
                Text(
                    text = statusText,
                    color = accentColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        IconButton(onClick = { callbacks.onDismiss(device) }) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss Bluetooth card",
                tint = FrostMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExpandedVolumeCard(
    volume: IslandActivity.VolumeStatus,
    prefs: IslandPreferences,
    accentColor: Color
) {
    val progress by animateFloatAsState(
        targetValue = (volume.currentVolume.toFloat() / volume.maxVolume.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
        label = "expanded_volume_progress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = iconForActivity(volume),
                    contentDescription = volume.streamLabel,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "${volume.streamLabel} Volume",
                    color = CrystalWhite,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = if (volume.isMuted) "Muted" else "${volume.currentVolume}/${volume.maxVolume}",
                color = accentColor,
                style = MaterialTheme.typography.labelLarge
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.16f)
        )
    }
}

@Composable
private fun IslandContextMenu(
    primaryActivity: IslandActivity,
    hasMultiple: Boolean,
    accentColor: Color,
    callbacks: IslandInteractionCallbacks
) {
    ActivityGlassCard(accentColor = accentColor) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Quick Island Actions",
                color = CrystalWhite,
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMultiple) {
                    FilledTonalButton(
                        onClick = callbacks::onSwitchNext,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Switch", maxLines = 1)
                    }
                }
                FilledTonalButton(
                    onClick = { callbacks.onOpenSource(primaryActivity) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Open", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { callbacks.onDismiss(primaryActivity) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Dismiss", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = callbacks::onCollapse,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done", maxLines = 1)
                }
            }
        }
    }
}
