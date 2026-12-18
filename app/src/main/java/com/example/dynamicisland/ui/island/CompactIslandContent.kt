package com.example.dynamicisland.ui.island

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.BluetoothCategory
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.utils.TimeFormatter
import com.example.ui.theme.CrystalWhite

@Composable
fun CompactIslandContent(
    primaryActivity: IslandActivity?,
    secondaryActivity: IslandActivity?,
    prefs: IslandPreferences,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (primaryActivity == null) {
        Box(
            modifier = modifier
                .width(prefs.compactWidthDp.dp)
                .height(prefs.compactHeightDp.dp)
                .testTag("compact_idle_pill"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )
        }
        return
    }

    Row(
        modifier = modifier
            .height(prefs.compactHeightDp.coerceAtLeast(32f).dp)
            .padding(horizontal = 12.dp)
            .testTag("compact_active_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactLeadingVisual(
            activity = primaryActivity,
            accentColor = accentColor
        )

        CompactCenterSummary(
            activity = primaryActivity,
            modifier = Modifier.weight(1f, fill = false)
        )

        CompactTrailingIndicator(
            activity = primaryActivity,
            secondaryActivity = secondaryActivity,
            accentColor = accentColor,
            prefs = prefs
        )
    }
}

@Composable
private fun CompactLeadingVisual(
    activity: IslandActivity,
    accentColor: Color
) {
    when (activity) {
        is IslandActivity.MediaPlayback -> {
            BitmapOrIconBadge(
                bitmap = activity.artwork,
                fallbackIcon = Icons.Rounded.MusicNote,
                tint = accentColor,
                contentDescription = activity.title
            )
        }
        is IslandActivity.NotificationAlert -> {
            BitmapOrIconBadge(
                bitmap = activity.appIcon,
                fallbackIcon = Icons.Rounded.NotificationsActive,
                tint = accentColor,
                contentDescription = activity.appName
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(activity),
                    contentDescription = activity.type.name,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactCenterSummary(
    activity: IslandActivity,
    modifier: Modifier = Modifier
) {
    val labelText = when (activity) {
        is IslandActivity.CallStatus -> activity.callerName
        is IslandActivity.TimerActivity -> activity.label
        is IslandActivity.StopwatchActivity -> activity.label
        is IslandActivity.MediaPlayback -> activity.title
        is IslandActivity.NotificationAlert -> activity.title
        is IslandActivity.BluetoothDeviceActivity -> activity.deviceName
        is IslandActivity.BatteryStatus -> activity.sourceLabel
        is IslandActivity.VolumeStatus -> activity.streamLabel
    }

    Text(
        text = labelText,
        color = CrystalWhite,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun CompactTrailingIndicator(
    activity: IslandActivity,
    secondaryActivity: IslandActivity?,
    accentColor: Color,
    prefs: IslandPreferences
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (activity) {
            is IslandActivity.TimerActivity -> {
                Text(
                    text = TimeFormatter.formatDurationMs(activity.remainingMs),
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Text(
                    text = TimeFormatter.formatStopwatchMs(activity.elapsedMs),
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.CallStatus -> {
                val elapsed = (android.os.SystemClock.elapsedRealtime() - activity.startedAtElapsedMs)
                    .coerceAtLeast(0L)
                Text(
                    text = if (activity.isOngoing) TimeFormatter.formatDurationMs(elapsed) else "Ring",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            is IslandActivity.BatteryStatus -> {
                Text(
                    text = "${activity.percentage}%",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                val bat = activity.batteryPercent
                Text(
                    text = if (bat != null) "$bat%" else "BT",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            is IslandActivity.VolumeStatus -> {
                val ratio = activity.currentVolume.toFloat() / activity.maxVolume.coerceAtLeast(1)
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio.coerceIn(0f, 1f),
                    animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
                    label = "compact_volume_bar"
                )
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedRatio)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                    )
                }
            }
            is IslandActivity.MediaPlayback -> {
                CompactAudioBars(isPlaying = activity.isPlaying, accentColor = accentColor)
            }
            is IslandActivity.NotificationAlert -> {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }

        if (secondaryActivity != null) {
            val secondaryTint = LiquidGlassEngine.activityTint(secondaryActivity.type)
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(secondaryTint.copy(alpha = 0.24f))
                    .testTag("compact_secondary_indicator"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(secondaryActivity),
                    contentDescription = "Secondary activity ${secondaryActivity.type.name}",
                    tint = secondaryTint,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactAudioBars(
    isPlaying: Boolean,
    accentColor: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = if (isPlaying) listOf(8.dp, 13.dp, 6.dp) else listOf(4.dp, 4.dp, 4.dp)
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun BitmapOrIconBadge(
    bitmap: Bitmap?,
    fallbackIcon: ImageVector,
    tint: Color,
    contentDescription: String,
    sizeDp: Int = 22
) {
    AnimatedContent(
        targetState = bitmap,
        transitionSpec = { AnimationEngine.artworkTransition(reducedMotion = false) },
        label = "compact_artwork"
    ) { currentBitmap ->
        if (currentBitmap != null) {
            val imageBitmap = remember(currentBitmap) { currentBitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((sizeDp * 0.62f).dp)
                )
            }
        }
    }
}

fun iconForActivity(activity: IslandActivity): ImageVector {
    return when (activity) {
        is IslandActivity.CallStatus -> Icons.Rounded.Call
        is IslandActivity.TimerActivity -> Icons.Rounded.Timer
        is IslandActivity.StopwatchActivity -> Icons.Rounded.AvTimer
        is IslandActivity.MediaPlayback -> Icons.Rounded.MusicNote
        is IslandActivity.NotificationAlert -> Icons.Rounded.NotificationsActive
        is IslandActivity.BluetoothDeviceActivity -> when (activity.category) {
            BluetoothCategory.HEADPHONES -> Icons.Rounded.Headphones
            BluetoothCategory.SPEAKER -> Icons.Rounded.Speaker
            BluetoothCategory.WATCH -> Icons.Rounded.Watch
            BluetoothCategory.CAR -> Icons.Rounded.DirectionsCar
            BluetoothCategory.GENERIC -> Icons.Rounded.BluetoothAudio
        }
        is IslandActivity.BatteryStatus -> when {
            activity.isLow -> Icons.Rounded.BatteryAlert
            activity.isFull -> Icons.Rounded.BatteryFull
            activity.isCharging -> Icons.Rounded.BatteryChargingFull
            else -> Icons.Rounded.BatteryFull
        }
        is IslandActivity.VolumeStatus -> if (activity.isMuted) {
            Icons.AutoMirrored.Rounded.VolumeOff
        } else {
            Icons.AutoMirrored.Rounded.VolumeUp
        }
    }
}
