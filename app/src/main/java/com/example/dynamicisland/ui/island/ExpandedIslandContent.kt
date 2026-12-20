package com.example.dynamicisland.ui.island

import android.app.PendingIntent
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    fun onCallAnswer(call: IslandActivity.CallStatus) {}
    fun onCallEndOrDecline(call: IslandActivity.CallStatus) {}
    fun onCallToggleSpeaker() {}
    fun onCallToggleMute() {}
    fun onMuteApp(packageName: String) {}
    fun onVolumeStep(delta: Int) {}
    fun onVolumeToggleMute() {}
    fun onSmartDropAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {}
    fun onReopenPinnedDrop(item: PinnedDropItem) {}
    fun onRemovePinnedDrop(id: String) {}
    fun onAiLaunchVoice() {}
    fun onAiLaunchLive() {}
    fun onAiToggleMute() {}
    fun onAiStop() {}
    fun onTogglePinActivity(activityId: String) {}
}

val FIXED_EXPANDED_HEIGHT_DP = 192.dp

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
    onSwitchDirection: (Int) -> Unit = {},
    pinnedActivityIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val horizontalPad = prefs.expandedPaddingDp.coerceIn(10f, 20f).dp
    val verticalPad = (prefs.expandedPaddingDp.coerceIn(10f, 16f) - 4f).coerceIn(4f, 8f).dp
    val currentIndex = allActivities.indexOfFirst { it.id == primaryActivity.id }.coerceAtLeast(0)
    val mediaBackdropBitmap = (primaryActivity as? IslandActivity.MediaPlayback)
        ?.takeIf { !showContextMenu && prefs.showExpandedArtwork && prefs.showExpandedMediaBackdrop }
        ?.artwork
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FIXED_EXPANDED_HEIGHT_DP)
            .testTag("expanded_island_panel")
    ) {
        if (mediaBackdropBitmap != null) {
            val backdropImage = remember(mediaBackdropBitmap) { mediaBackdropBitmap.asImageBitmap() }
            Image(
                bitmap = backdropImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.42f }
                    .testTag("expanded_media_cover_backdrop")
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.58f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.70f)
                            )
                        )
                    )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad, vertical = verticalPad),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
        StackedActivityHeaderBar(
            primaryActivity = primaryActivity,
            activities = allActivities,
            currentIndex = currentIndex,
            isPinned = pinnedActivityIds.contains(primaryActivity.id),
            reducedMotion = prefs.reducedMotion,
            tokens = tokens,
            onTogglePin = { callbacks.onTogglePinActivity(primaryActivity.id) },
            onSelectDirection = { direction ->
                if (allActivities.size > 1) {
                    val nextIndex = ((currentIndex + direction) % allActivities.size + allActivities.size) % allActivities.size
                    onSwitchDirection(direction)
                    callbacks.onSelectActivity(allActivities[nextIndex].id)
                }
            },
            onDismissCurrent = { callbacks.onDismiss(primaryActivity) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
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
                        prefs = prefs,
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
                        tokens = tokens,
                        callbacks = callbacks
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
                    is IslandActivity.AiAssistantActivity -> ExpandedAiAssistantCard(
                        ai = primaryActivity,
                        tokens = tokens,
                        callbacks = callbacks
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun StackedActivityHeaderBar(
    primaryActivity: IslandActivity,
    activities: List<IslandActivity>,
    currentIndex: Int,
    isPinned: Boolean,
    reducedMotion: Boolean,
    tokens: LiquidGlassTokens,
    onTogglePin: () -> Unit,
    onSelectDirection: (Int) -> Unit,
    onDismissCurrent: () -> Unit
) {
    val label = primaryActivity.type.name.replace('_', ' ').lowercase()
        .replaceFirstChar { it.uppercase() }
    val hasMultiple = activities.size > 1
    val accent = tokens.accentColor
    val isLiveNow = when (primaryActivity) {
        is IslandActivity.MediaPlayback -> primaryActivity.isPlaying
        is IslandActivity.CallStatus -> true
        is IslandActivity.TimerActivity -> primaryActivity.isRunning
        is IslandActivity.StopwatchActivity -> primaryActivity.isRunning
        is IslandActivity.BatteryStatus -> primaryActivity.isCharging
        is IslandActivity.LiveProgressActivity -> true
        is IslandActivity.AiAssistantActivity -> primaryActivity.isListening || primaryActivity.isLiveSession || primaryActivity.isThinking
        else -> false
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag("multi_activity_switcher"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (hasMultiple) {
            IconButton(
                onClick = { onSelectDirection(-1) },
                modifier = Modifier.testTag("activity_prev_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous active activity",
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = if (hasMultiple) 2.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (hasMultiple) Arrangement.Center else Arrangement.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, accent.copy(alpha = if (isLiveNow) 0.42f else 0.22f)), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                if (isLiveNow) {
                    LivePulseStatusDot(
                        color = accent,
                        isActive = true,
                        reducedMotion = reducedMotion,
                        dotSize = 5.dp
                    )
                } else {
                    Icon(
                        imageVector = iconForActivity(primaryActivity),
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = if (hasMultiple) "$label • ${currentIndex + 1}/${activities.size}" else label,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (hasMultiple) {
                Spacer(Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val maxDots = activities.size.coerceAtMost(6)
                    val dotOffset = if (activities.size > 6 && currentIndex >= 5) {
                        (currentIndex - 5).coerceAtMost(activities.size - 6)
                    } else 0
                    for (i in 0 until maxDots) {
                        val realIndex = dotOffset + i
                        val selected = realIndex == currentIndex
                        val dotTint = if (selected) {
                            LiquidGlassEngine.activityTint(activities[realIndex].type)
                        } else {
                            tokens.secondaryTextColor.copy(alpha = 0.35f)
                        }
                        Box(
                            modifier = Modifier
                                .width(if (selected) 12.dp else 5.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(dotTint)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasMultiple) {
                IconButton(
                    onClick = { onSelectDirection(1) },
                    modifier = Modifier.testTag("activity_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next active activity",
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("activity_pin_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = if (isPinned) "Unpin activity" else "Pin activity",
                    tint = if (isPinned) accent else tokens.secondaryTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDismissCurrent,
                modifier = Modifier.testTag("activity_remove_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove activity from pill",
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(18.dp)
                )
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            contentDescription = "${media.title} cover art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                    RoundedCornerShape(12.dp)
                                )
                                .testTag("expanded_media_cover_art")
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForActivity(media),
                                contentDescription = media.appName,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val subtitle = if (media.artist.isNotBlank()) "${media.artist} • ${media.appName}" else media.appName
                    Text(
                        text = subtitle,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (prefs.showAudioOutputChip && !media.audioOutputLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.insetColor)
                                .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(50))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("media_output_chip")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Audio output",
                                tint = tokens.secondaryTextColor,
                                modifier = Modifier.size(10.dp)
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
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (prefs.showMediaLyrics && !media.lyricsLine.isNullOrBlank()) {
            val words = remember(media.lyricsLine) {
                media.lyricsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
            }
            val activeIdx = media.lyricsWordIndex
            val lyricAnnotated = remember(words, activeIdx, accentColor, tokens.primaryTextColor, tokens.secondaryTextColor) {
                buildAnnotatedString {
                    words.forEachIndexed { i, word ->
                        if (i > 0) append(' ')
                        val style = when {
                            activeIdx < 0 -> SpanStyle(color = tokens.primaryTextColor.copy(alpha = 0.90f))
                            i < activeIdx -> SpanStyle(color = tokens.primaryTextColor, fontWeight = FontWeight.SemiBold)
                            i == activeIdx -> SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)
                            else -> SpanStyle(color = tokens.secondaryTextColor.copy(alpha = 0.52f))
                        }
                        withStyle(style) { append(word) }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, accentColor.copy(alpha = if (media.lyricsIsSynced) 0.36f else 0.16f)), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
                    .testTag("media_lyrics_line"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (media.lyricsIsSynced) {
                    LivePulseStatusDot(
                        color = accentColor,
                        isActive = media.isPlaying,
                        reducedMotion = prefs.reducedMotion,
                        dotSize = 4.dp
                    )
                }
                Text(
                    text = lyricAnnotated,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (prefs.showMediaScrubber && media.durationMs > 0L) {
            var isScrubbing by remember(media.id) { mutableStateOf(false) }
            var scrubFraction by remember(media.id) { mutableFloatStateOf(0f) }
            val liveFraction = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
            val displayedPosMs = (displayedFraction * media.durationMs).toLong()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = TimeFormatter.formatDurationMs(displayedPosMs),
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlowingProgressBar(
                        progress = displayedFraction,
                        accentColor = accentColor,
                        trackColor = tokens.insetColor,
                        height = 7.dp,
                        isActive = media.isPlaying,
                        reducedMotion = prefs.reducedMotion,
                        speedMultiplier = prefs.animationSpeed
                    )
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
                            thumbColor = Color.Transparent,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_scrubber_slider")
                    )
                }
                Text(
                    text = "-${TimeFormatter.formatDurationMs((media.durationMs - displayedPosMs).coerceAtLeast(0L))}",
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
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
                        modifier = Modifier.size(20.dp)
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
                    modifier = Modifier.size(26.dp)
                )
            }

            val playInteraction = remember { MutableInteractionSource() }
            val playPressed by playInteraction.collectIsPressedAsState()
            val playScale by animateFloatAsState(
                targetValue = if (playPressed && !prefs.reducedMotion) 0.90f else 1f,
                animationSpec = AnimationEngine.iosPressScaleSpec(prefs.reducedMotion),
                label = "media_play_press_scale"
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = playScale
                        scaleY = playScale
                    }
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = callbacks::onMediaTogglePlayPause
                    )
                    .testTag("media_play_pause_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = media.isPlaying,
                        transitionSpec = { AnimationEngine.iosIconSwapTransform(prefs.reducedMotion) },
                        label = "media_play_pause_morph"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = tokens.primaryTextColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = callbacks::onMediaNext,
                modifier = Modifier.testTag("media_next_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = tokens.primaryTextColor,
                    modifier = Modifier.size(26.dp)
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

                    alert.actions.take(4).forEach { action ->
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

                    FilledTonalButton(
                        onClick = { callbacks.onMuteApp(alert.packageName) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = tokens.insetColor,
                            contentColor = tokens.secondaryTextColor
                        ),
                        modifier = Modifier.testTag("notif_mute_app_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = "Mute this app",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Mute", maxLines = 1)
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedProgressRing(
                    progress = progress,
                    accentColor = accentColor,
                    trackColor = tokens.insetColor,
                    size = 48.dp,
                    strokeWidth = 3.5.dp,
                    isActive = timer.isRunning,
                    reducedMotion = prefs.reducedMotion
                ) {
                    Icon(
                        imageVector = iconForActivity(timer),
                        contentDescription = timer.label,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = timer.label,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = TimeFormatter.formatDurationMs(timer.remainingMs),
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = { callbacks.onTimerToggleById(timer.id) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f))
                        .testTag("timer_toggle_btn")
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
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.insetColor)
                        .testTag("timer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset timer",
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        GlowingProgressBar(
            progress = animatedProgress,
            accentColor = accentColor,
            trackColor = tokens.insetColor,
            height = 6.dp,
            isActive = timer.isRunning,
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed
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
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accentColor = tokens.accentColor
    val elapsed = (SystemClock.elapsedRealtime() - call.startedAtElapsedMs).coerceAtLeast(0L)
    val pulseScale = if (!prefs.reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "call_pulse")
        val p by infinite.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(if (call.isOngoing) 1400 else 650, easing = LinearEasing), RepeatMode.Reverse),
            label = "call_ring_pulse"
        )
        p
    } else 1f

    val answerGreen = Color(0xFF22C55E)
    val declineRed = Color(0xFFEF4444)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_call_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer {
                            if (!call.isOngoing) {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                        }
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    BitmapOrIconBadge(
                        bitmap = call.appIcon,
                        fallbackIcon = iconForActivity(call),
                        tint = accentColor,
                        contentDescription = call.callStateLabel,
                        sizeDp = 28
                    )
                }
                Column {
                    Text(
                        text = call.callerName,
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            IconButton(
                onClick = { callbacks.onOpenSource(call) },
                modifier = Modifier.testTag("call_open_app_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open call app",
                    tint = tokens.secondaryTextColor
                )
            }
        }

        // Real equal-width call controls row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!call.isOngoing) {
                // Incoming call: equal-width Pick up & Decline pills
                FilledTonalButton(
                    onClick = { callbacks.onCallAnswer(call) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = answerGreen.copy(alpha = 0.28f),
                        contentColor = answerGreen
                    ),
                    modifier = Modifier.weight(1f).testTag("call_answer_btn")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Answer", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { callbacks.onCallEndOrDecline(call) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = declineRed.copy(alpha = 0.28f),
                        contentColor = declineRed
                    ),
                    modifier = Modifier.weight(1f).testTag("call_decline_btn")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Decline", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
            } else {
                // Ongoing call: Mute, Speaker, End Call
                FilledTonalButton(
                    onClick = callbacks::onCallToggleMute,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (call.isMuted) accentColor.copy(alpha = 0.28f) else tokens.chipContainerColor,
                        contentColor = if (call.isMuted) accentColor else tokens.primaryTextColor
                    ),
                    modifier = Modifier.testTag("call_mute_btn")
                ) {
                    AnimatedContent(
                        targetState = call.isMuted,
                        transitionSpec = { AnimationEngine.iosIconSwapTransform(prefs.reducedMotion) },
                        label = "call_mute_icon"
                    ) { muted ->
                        Icon(
                            imageVector = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(if (call.isMuted) "Muted" else "Mute", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = callbacks::onCallToggleSpeaker,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (call.isSpeakerOn) accentColor.copy(alpha = 0.28f) else tokens.chipContainerColor,
                        contentColor = if (call.isSpeakerOn) accentColor else tokens.primaryTextColor
                    ),
                    modifier = Modifier.testTag("call_speaker_btn")
                ) {
                    AnimatedContent(
                        targetState = call.isSpeakerOn,
                        transitionSpec = { AnimationEngine.iosIconSwapTransform(prefs.reducedMotion) },
                        label = "call_speaker_icon"
                    ) { on ->
                        Icon(
                            imageVector = if (on) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeDown,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text("Speaker", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { callbacks.onCallEndOrDecline(call) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = declineRed.copy(alpha = 0.28f),
                        contentColor = declineRed
                    ),
                    modifier = Modifier.testTag("call_end_btn")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("End", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
            }

            // Additional real notification actions exposed by the calling app (e.g., Message, Video, Hold)
            call.actions.filter { a ->
                val t = a.title.lowercase()
                !t.contains("answer") && !t.contains("accept") && !t.contains("decline") &&
                    !t.contains("reject") && !t.contains("hang") && !t.contains("end")
            }.take(3).forEach { action ->
                FilledTonalButton(
                    onClick = { callbacks.onTriggerNotificationAction(action.pendingIntent) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.chipContainerColor,
                        contentColor = tokens.primaryTextColor
                    ),
                    modifier = Modifier.testTag("call_extra_action_btn")
                ) {
                    Text(action.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedProgressRing(
                    progress = progress,
                    accentColor = accentColor,
                    trackColor = tokens.insetColor,
                    size = 48.dp,
                    strokeWidth = 3.5.dp,
                    isActive = battery.isCharging,
                    reducedMotion = prefs.reducedMotion
                ) {
                    Icon(
                        imageVector = iconForActivity(battery),
                        contentDescription = battery.sourceLabel,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = battery.sourceLabel,
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (battery.isFull) "Fully charged" else if (battery.isCharging) "Fast power flowing" else "Below 20% threshold",
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${battery.percentage}%",
                    color = accentColor,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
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

        ChargingEnergyFlowBar(
            progress = progress,
            isCharging = battery.isCharging,
            accentColor = accentColor,
            trackColor = tokens.insetColor,
            reducedMotion = prefs.reducedMotion,
            height = 7.dp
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
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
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

        GlowingProgressBar(
            progress = progress,
            accentColor = accentColor,
            trackColor = tokens.insetColor,
            height = 7.dp,
            isActive = !volume.isMuted,
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { callbacks.onVolumeStep(-1) },
                modifier = Modifier.testTag("volume_down_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease volume",
                    tint = tokens.primaryTextColor
                )
            }
            FilledTonalButton(
                onClick = callbacks::onVolumeToggleMute,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (volume.isMuted) accentColor.copy(alpha = 0.28f) else tokens.chipContainerColor,
                    contentColor = if (volume.isMuted) accentColor else tokens.primaryTextColor
                ),
                modifier = Modifier.testTag("volume_mute_btn")
            ) {
                Icon(
                    imageVector = if (volume.isMuted) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(if (volume.isMuted) "Unmute" else "Mute", maxLines = 1)
            }
            IconButton(
                onClick = { callbacks.onVolumeStep(1) },
                modifier = Modifier.testTag("volume_up_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase volume",
                    tint = tokens.primaryTextColor
                )
            }
        }
    }
}

@Composable
fun IdleQuickHubContent(
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    onCopyResult: (String) -> Unit,
    onOpenApp: () -> Unit,
    onClose: () -> Unit,
    onLaunchAi: (() -> Unit)? = null
) {
    var showCalc by remember { mutableStateOf(false) }
    val horizontalPad = prefs.expandedPaddingDp.coerceIn(10f, 18f).dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(FIXED_EXPANDED_HEIGHT_DP)
            .padding(horizontal = horizontalPad, vertical = 10.dp)
            .testTag("idle_quick_hub_panel"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Quick Island Hub",
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (prefs.showHubFlipClock) {
                    FlipClockGlanceChip(
                        accentColor = tokens.accentColor,
                        compact = true
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("idle_hub_close_icon_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Quick Hub",
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (prefs.showHubQuickCalc && showCalc) {
            QuickCalcBar(
                accentColor = tokens.accentColor,
                onCopyResult = onCopyResult
            )
        } else {
            Text(
                text = "Tap Calc for quick math, Ask AI for voice tasks, or open Dynamic Island.",
                color = tokens.secondaryTextColor,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefs.showHubQuickCalc) {
                FilledTonalButton(
                    onClick = { showCalc = !showCalc },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("idle_hub_calc_toggle_btn")
                ) {
                    Text(if (showCalc) "Hide Calc" else "Calc", maxLines = 1, fontSize = 12.sp)
                }
            }
            if (onLaunchAi != null) {
                FilledTonalButton(
                    onClick = onLaunchAi,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("idle_hub_ask_ai_btn")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ask AI", maxLines = 1, fontSize = 12.sp)
                }
            }
            FilledTonalButton(
                onClick = onOpenApp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("idle_hub_open_app_btn")
            ) {
                Text("Open App", maxLines = 1, fontSize = 12.sp)
            }
            FilledTonalButton(
                onClick = onClose,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("idle_hub_done_btn")
            ) {
                Text("Done", maxLines = 1, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ExpandedAiAssistantCard(
    ai: IslandActivity.AiAssistantActivity,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accent = tokens.accentColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_ai_assistant_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ai.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = ai.statusLabel,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ai.statusLabel,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val body = when {
                    ai.replySummary.isNotBlank() -> ai.replySummary
                    ai.transcript.isNotBlank() -> "\"${ai.transcript}\""
                    ai.isVisionActive -> "Live Vision streaming"
                    ai.isLiveSession -> "Live voice active"
                    else -> "Gemini Assistant ready"
                }
                Text(
                    text = body,
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (ai.executedTools.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ai.executedTools.take(3).forEach { tool ->
                    Text(
                        text = tool,
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = callbacks::onAiLaunchLive,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("ai_card_live_btn")
            ) {
                Text(if (ai.isLiveSession) "Open Live" else "Live", maxLines = 1, fontSize = 12.sp)
            }
            if (ai.isLiveSession) {
                FilledTonalButton(
                    onClick = callbacks::onAiToggleMute,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("ai_card_mute_btn")
                ) {
                    Text(if (ai.isMuted) "Unmute" else "Mute", maxLines = 1, fontSize = 12.sp)
                }
            } else {
                FilledTonalButton(
                    onClick = callbacks::onAiLaunchVoice,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("ai_card_talk_btn")
                ) {
                    Text("Ask", maxLines = 1, fontSize = 12.sp)
                }
            }
            FilledTonalButton(
                onClick = callbacks::onAiStop,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("ai_card_stop_btn")
            ) {
                Text(if (ai.isLiveSession) "End" else "Close", maxLines = 1, fontSize = 12.sp)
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
