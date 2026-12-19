package com.example.dynamicisland.ui.island

import android.app.PendingIntent
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.NotificationActionItem
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.ui.glass.ActivityGlassCard
import com.example.dynamicisland.utils.TimeFormatter

interface IslandInteractionCallbacks {
    fun onCollapse()
    fun onDismiss(activity: IslandActivity)
    fun onSelectActivity(activityId: String)
    fun onSwitchNext()
    fun onOpenSource(activity: IslandActivity)
    fun onTriggerNotificationAction(intent: PendingIntent?)
    fun onSendNotificationReply(
        alert: IslandActivity.NotificationAlert,
        action: NotificationActionItem,
        replyText: String
    ) {}
    fun onReplyFocusChanged(focused: Boolean) {}
    fun onMediaTogglePlayPause()
    fun onMediaNext()
    fun onMediaPrevious()
    fun onMediaSeekTo(positionMs: Long) {}
    fun onMediaCustomAction(actionId: String) {}
    fun onTimerToggle()
    fun onTimerReset()
    fun onTimerToggleById(id: String) {}
    fun onTimerResetById(id: String) {}
    fun onCycleNotificationGroup(packageName: String, direction: Int) {}
    fun onStopwatchToggle()
    fun onStopwatchLap()
    fun onStopwatchReset()
    fun onTurnOffFlashlight() {}
    fun onPerformSystemAction(action: String) {}
    fun onCloseContextMenu()
    fun onCopyText(label: String, text: String) {}
    fun onSmartDropAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {}
    fun onReopenPinnedDrop(item: PinnedDropItem) {}
    fun onRemovePinnedDrop(id: String) {}
}

@Composable
fun ExpandedIslandContent(
    primaryActivity: IslandActivity,
    allActivities: List<IslandActivity>,
    pinnedDrops: List<PinnedDropItem>,
    showContextMenu: Boolean,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks,
    redactSensitiveContent: Boolean = false,
    accessibilityActionsAvailable: Boolean = false,
    modifier: Modifier = Modifier
) {
    val horizontalPad = prefs.expandedPaddingDp.coerceIn(10f, 24f).dp
    val verticalPad = (prefs.expandedPaddingDp.coerceIn(10f, 24f) - 2f).coerceAtLeast(10f).dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad, vertical = verticalPad)
            .testTag("expanded_island_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (allActivities.size > 1) {
            MultiActivitySwitcherRow(
                activities = allActivities,
                selectedId = primaryActivity.id,
                tokens = tokens,
                onSelect = callbacks::onSelectActivity
            )
        }

        if (showContextMenu) {
            IslandContextMenu(
                primaryActivity = primaryActivity,
                hasMultiple = allActivities.size > 1,
                accessibilityActionsAvailable = accessibilityActionsAvailable,
                prefs = prefs,
                tokens = tokens,
                callbacks = callbacks
            )
        } else {
            when (primaryActivity) {
                is IslandActivity.SmartDropActivity -> ExpandedSmartDropCard(
                    drop = primaryActivity,
                    pinnedDrops = pinnedDrops,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.LiveProgressActivity -> ExpandedLiveProgressCard(
                    live = primaryActivity,
                    prefs = prefs,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.MediaPlayback -> ExpandedMediaCard(
                    media = primaryActivity,
                    prefs = prefs,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.NotificationAlert -> {
                    val samePkg = allActivities
                        .filterIsInstance<IslandActivity.NotificationAlert>()
                        .filter { it.packageName == primaryActivity.packageName }
                    val groupIdx = samePkg.indexOfFirst { it.id == primaryActivity.id }.coerceAtLeast(0)
                    ExpandedNotificationCard(
                        alert = primaryActivity,
                        groupCount = samePkg.size,
                        groupIndex = groupIdx,
                        tokens = tokens,
                        redactSensitiveContent = redactSensitiveContent,
                        showPreview = prefs.showNotificationPreview,
                        callbacks = callbacks
                    )
                }
                is IslandActivity.TimerActivity -> ExpandedTimerCard(
                    timer = primaryActivity,
                    prefs = prefs,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.StopwatchActivity -> ExpandedStopwatchCard(
                    stopwatch = primaryActivity,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.CallStatus -> ExpandedCallCard(
                    call = primaryActivity,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.BatteryStatus -> ExpandedBatteryCard(
                    battery = primaryActivity,
                    prefs = prefs,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.BluetoothDeviceActivity -> ExpandedBluetoothCard(
                    device = primaryActivity,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.VolumeStatus -> ExpandedVolumeCard(
                    volume = primaryActivity,
                    prefs = prefs,
                    tokens = tokens
                )
                is IslandActivity.RingerStatus -> ExpandedRingerCard(
                    ringer = primaryActivity,
                    tokens = tokens
                )
                is IslandActivity.FlashlightStatus -> ExpandedFlashlightCard(
                    flashlight = primaryActivity,
                    tokens = tokens,
                    callbacks = callbacks
                )
                is IslandActivity.DeviceStatusActivity -> ExpandedDeviceStatusCard(
                    status = primaryActivity,
                    tokens = tokens,
                    callbacks = callbacks
                )
            }
        }
    }
}

@Composable
private fun MultiActivitySwitcherRow(
    activities: List<IslandActivity>,
    selectedId: String,
    tokens: LiquidGlassTokens,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("multi_activity_switcher"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        activities.take(5).forEach { item ->
            val selected = item.id == selectedId
            val tint = LiquidGlassEngine.activityTint(item.type)
            val label = item.type.name.replace('_', ' ').lowercase()
                .replaceFirstChar { it.uppercase() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) tint.copy(alpha = 0.28f)
                        else tokens.chipContainerColor
                    )
                    .clickable { onSelect(item.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = iconForActivity(item),
                        contentDescription = label,
                        tint = if (selected) tint else tokens.secondaryTextColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = label,
                        color = if (selected) tokens.primaryTextColor else tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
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
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (prefs.showExpandedArtwork) {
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
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForActivity(media),
                                contentDescription = media.appName,
                                tint = accentColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (media.artist.isNotBlank()) {
                    Text(
                        text = media.artist,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = media.appName,
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (prefs.showAudioOutputChip && !media.audioOutputLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.insetColor)
                                .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("media_output_chip")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Audio output",
                                tint = tokens.secondaryTextColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = media.audioOutputLabel,
                                color = tokens.secondaryTextColor,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { callbacks.onOpenSource(media) },
                modifier = Modifier.testTag("media_open_app_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open media app",
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (prefs.showMediaLyrics && !media.lyricsLine.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("media_lyrics_line")
            ) {
                Text(
                    text = media.lyricsLine,
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (prefs.showMediaScrubber && media.durationMs > 0L) {
            var isScrubbing by remember(media.id) { mutableStateOf(false) }
            var scrubFraction by remember(media.id) { mutableFloatStateOf(0f) }
            val liveFraction = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
            val displayedPosMs = (displayedFraction * media.durationMs).toLong()

            Column {
                Slider(
                    value = displayedFraction,
                    onValueChange = {
                        isScrubbing = true
                        scrubFraction = it
                    },
                    onValueChangeFinished = {
                        callbacks.onMediaSeekTo((scrubFraction * media.durationMs).toLong())
                        isScrubbing = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = tokens.insetColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_scrubber_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = TimeFormatter.formatDurationMs(displayedPosMs),
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "-${TimeFormatter.formatDurationMs((media.durationMs - displayedPosMs).coerceAtLeast(0L))}",
                        color = tokens.secondaryTextColor,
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
            val customActionId = media.customActionId
            if (!customActionId.isNullOrBlank()) {
                IconButton(
                    onClick = { callbacks.onMediaCustomAction(customActionId) },
                    modifier = Modifier.testTag("media_custom_action_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = media.customActionLabel ?: "Favorite",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(
                onClick = callbacks::onMediaPrevious,
                modifier = Modifier.testTag("media_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = tokens.primaryTextColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.28f))
                    .clickable(onClick = callbacks::onMediaTogglePlayPause)
                    .testTag("media_play_pause_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (media.isPlaying) "Pause" else "Play",
                    tint = tokens.primaryTextColor,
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
                    tint = tokens.primaryTextColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpandedNotificationCard(
    alert: IslandActivity.NotificationAlert,
    groupCount: Int = 1,
    groupIndex: Int = 0,
    tokens: LiquidGlassTokens,
    redactSensitiveContent: Boolean,
    showPreview: Boolean = true,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
    var activeReplyAction by remember(alert.id) { mutableStateOf<NotificationActionItem?>(null) }
    var replyText by remember(alert.id) { mutableStateOf("") }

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
                sizeDp = 42,
                roundedSquare = true
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = alert.appName,
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (groupCount > 1) {
                        Text(
                            text = "${groupIndex + 1}/$groupCount",
                            color = tokens.secondaryTextColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.insetColor)
                                .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                .testTag("notif_group_badge")
                        )
                    }
                }
                Text(
                    text = if (redactSensitiveContent) "New notification" else alert.title,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (redactSensitiveContent) {
                    Text(
                        text = "Unlock device to view content",
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                } else if (showPreview && alert.text.isNotBlank()) {
                    Text(
                        text = alert.text,
                        color = tokens.secondaryTextColor,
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
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (!redactSensitiveContent) {
            val replyAction = activeReplyAction
            if (replyAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = {
                            Text(
                                text = replyAction.remoteInput?.label?.toString() ?: "Reply...",
                                color = tokens.secondaryTextColor,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = tokens.primaryTextColor,
                            unfocusedTextColor = tokens.primaryTextColor,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = tokens.secondaryTextColor.copy(alpha = 0.4f),
                            cursorColor = accentColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notif_inline_reply_input")
                    )
                    IconButton(
                        onClick = {
                            val trimmed = replyText.trim()
                            if (trimmed.isNotEmpty()) {
                                callbacks.onSendNotificationReply(alert, replyAction, trimmed)
                                replyText = ""
                                activeReplyAction = null
                            }
                        },
                        modifier = Modifier.testTag("notif_inline_reply_send_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send reply",
                            tint = accentColor
                        )
                    }
                    IconButton(
                        onClick = {
                            activeReplyAction = null
                            replyText = ""
                            callbacks.onReplyFocusChanged(false)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel reply",
                            tint = tokens.secondaryTextColor
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    alert.otpCode?.let { code ->
                        FilledTonalButton(
                            onClick = { callbacks.onCopyText("OTP Code", code) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = accentColor.copy(alpha = 0.28f),
                                contentColor = if (tokens.isLightGlass) tokens.primaryTextColor else Color.White
                            ),
                            modifier = Modifier.testTag("notif_copy_otp_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy $code", maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = { callbacks.onOpenSource(alert) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (alert.otpCode == null) accentColor.copy(alpha = 0.24f) else tokens.chipContainerColor,
                            contentColor = tokens.primaryTextColor
                        ),
                        modifier = Modifier.testTag("notif_open_btn")
                    ) {
                        Text("Open", maxLines = 1)
                    }

                    alert.actions.take(3).forEach { action ->
                        val isMarkRead = action.isMarkAsRead
                        FilledTonalButton(
                            onClick = {
                                if (action.remoteInput != null) {
                                    activeReplyAction = action
                                    callbacks.onReplyFocusChanged(true)
                                } else {
                                    callbacks.onTriggerNotificationAction(action.pendingIntent)
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isMarkRead) tokens.insetColor else tokens.chipContainerColor,
                                contentColor = if (isMarkRead) accentColor else tokens.primaryTextColor
                            ),
                            modifier = Modifier.testTag(
                                if (isMarkRead) "notif_mark_read_btn" else "notif_action_btn"
                            )
                        ) {
                            if (action.remoteInput != null) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            } else if (isMarkRead) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(action.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (groupCount > 1) {
                        IconButton(
                            onClick = { callbacks.onCycleNotificationGroup(alert.packageName, -1) },
                            modifier = Modifier.testTag("notif_group_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous notification in app group",
                                tint = tokens.secondaryTextColor
                            )
                        }
                        IconButton(
                            onClick = { callbacks.onCycleNotificationGroup(alert.packageName, 1) },
                            modifier = Modifier.testTag("notif_group_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next notification in app group",
                                tint = tokens.secondaryTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedTimerCard(
    timer: IslandActivity.TimerActivity,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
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
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = TimeFormatter.formatDurationMs(timer.remainingMs),
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = { callbacks.onTimerToggleById(timer.id) },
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
                    onClick = { callbacks.onTimerResetById(timer.id) },
                    modifier = Modifier.testTag("timer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset timer",
                        tint = tokens.secondaryTextColor,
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
            trackColor = tokens.insetColor
        )
    }
}

@Composable
private fun ExpandedStopwatchCard(
    stopwatch: IslandActivity.StopwatchActivity,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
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
                color = tokens.secondaryTextColor,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = TimeFormatter.formatStopwatchMs(stopwatch.elapsedMs),
                color = tokens.primaryTextColor,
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
                    tint = tokens.primaryTextColor,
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
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpandedCallCard(
    call: IslandActivity.CallStatus,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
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
                    color = tokens.primaryTextColor,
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
                tint = tokens.secondaryTextColor
            )
        }
    }
}

@Composable
private fun ExpandedBatteryCard(
    battery: IslandActivity.BatteryStatus,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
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
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (battery.isFull) "Battery full" else if (battery.isCharging) "Power connected" else "Below 20% threshold",
                        color = tokens.secondaryTextColor,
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
                        tint = tokens.secondaryTextColor,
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
            trackColor = tokens.insetColor
        )

        val telemetryChips = if (prefs.enableChargingTelemetry) {
            buildList {
                battery.chargingWatts?.let { add(String.format("%.1f W", it)) }
                battery.currentMa?.let { add("$it mA") }
                battery.voltageVolts?.let { add(String.format("%.2f V", it)) }
                battery.temperatureC?.let { add(String.format("%.1f °C", it)) }
            }
        } else {
            emptyList()
        }
        val showSaverChip = battery.isBatterySaver
        if (showSaverChip || telemetryChips.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("battery_telemetry_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSaverChip) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.insetColor)
                            .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("battery_saver_chip")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatterySaver,
                            contentDescription = "Battery Saver active",
                            tint = accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Battery Saver",
                            color = accentColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                telemetryChips.forEach { label ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.insetColor)
                            .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = tokens.secondaryTextColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedBluetoothCard(
    device: IslandActivity.BluetoothDeviceActivity,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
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
                    color = tokens.primaryTextColor,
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
                tint = tokens.secondaryTextColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExpandedVolumeCard(
    volume: IslandActivity.VolumeStatus,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens
) {
    val accentColor = tokens.accentColor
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
                    color = tokens.primaryTextColor,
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
            trackColor = tokens.insetColor
        )
    }
}

@Composable
fun IdleQuickHubContent(
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    onCopyResult: (String) -> Unit,
    onOpenApp: () -> Unit,
    onClose: () -> Unit
) {
    var showCalc by remember { mutableStateOf(false) }
    val horizontalPad = prefs.expandedPaddingDp.coerceIn(10f, 24f).dp
    val verticalPad = (prefs.expandedPaddingDp.coerceIn(10f, 24f) - 2f).coerceAtLeast(10f).dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad, vertical = verticalPad)
            .testTag("idle_quick_hub_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Quick Island Hub",
            color = tokens.primaryTextColor,
            style = MaterialTheme.typography.titleSmall
        )
        if (prefs.showHubFlipClock) {
            FlipClockGlanceChip(accentColor = tokens.accentColor)
        }
        if (prefs.showHubQuickCalc && showCalc) {
            QuickCalcBar(
                accentColor = tokens.accentColor,
                onCopyResult = onCopyResult
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (prefs.showHubQuickCalc) {
                FilledTonalButton(
                    onClick = { showCalc = !showCalc },
                    modifier = Modifier.testTag("idle_hub_calc_toggle_btn")
                ) {
                    Text(if (showCalc) "Hide Calc" else "Calc", maxLines = 1)
                }
            }
            FilledTonalButton(onClick = onOpenApp) {
                Text("Open App", maxLines = 1)
            }
            FilledTonalButton(onClick = onClose) {
                Text("Done", maxLines = 1)
            }
        }
    }
}

@Composable
private fun IslandContextMenu(
    primaryActivity: IslandActivity,
    hasMultiple: Boolean,
    accessibilityActionsAvailable: Boolean,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    var showCalc by remember { mutableStateOf(false) }

    ActivityGlassCard(accentColor = tokens.accentColor, isLightGlass = tokens.isLightGlass) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Quick Island Hub",
                color = tokens.primaryTextColor,
                style = MaterialTheme.typography.titleSmall
            )
            if (prefs.showHubFlipClock) {
                FlipClockGlanceChip(accentColor = tokens.accentColor)
            }
            if (prefs.showHubQuickCalc && showCalc) {
                QuickCalcBar(
                    accentColor = tokens.accentColor,
                    onCopyResult = { ans -> callbacks.onCopyText("Calc", ans) }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMultiple) {
                    FilledTonalButton(onClick = callbacks::onSwitchNext) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Switch", maxLines = 1)
                    }
                }
                if (prefs.showHubQuickCalc) {
                    FilledTonalButton(
                        onClick = { showCalc = !showCalc },
                        modifier = Modifier.testTag("hub_calc_toggle_btn")
                    ) {
                        Text(if (showCalc) "Hide Calc" else "Calc", maxLines = 1)
                    }
                }
                FilledTonalButton(onClick = { callbacks.onOpenSource(primaryActivity) }) {
                    Text("Open", maxLines = 1)
                }
                if (accessibilityActionsAvailable) {
                    FilledTonalButton(onClick = { callbacks.onPerformSystemAction("screenshot") }) {
                        Icon(Icons.Rounded.Screenshot, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Shot", maxLines = 1)
                    }
                    FilledTonalButton(onClick = { callbacks.onPerformSystemAction("lock") }) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lock", maxLines = 1)
                    }
                }
                FilledTonalButton(onClick = { callbacks.onDismiss(primaryActivity) }) {
                    Text("Dismiss", maxLines = 1)
                }
                FilledTonalButton(onClick = callbacks::onCollapse) {
                    Text("Done", maxLines = 1)
                }
            }
        }
    }
}
