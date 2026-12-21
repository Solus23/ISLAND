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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.dynamicisland.engine.TransitionMath.RevealSlot
import com.example.dynamicisland.ui.glass.ActivityGlassCard
import com.example.dynamicisland.utils.TimeFormatter
import com.example.ui.theme.LocalPillFontPack
import com.example.ui.theme.bodyFamily
import com.example.ui.theme.displayFamily
import com.example.ui.theme.monoFamily

interface IslandInteractionCallbacks {
    fun onCollapse()
    fun onDismiss(activity: IslandActivity)
    fun onClearAllNotifications() {}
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
    fun onMediaToggleShuffle() {}
    fun onMediaCycleRepeat() {}
    fun onMediaCycleSleepTimer() {}
    fun onMediaSetCustomSleepTimer(seconds: Int) {}
    fun onMediaSkipToQueueItem(queueId: Long) {}
    fun onMediaSearchAndPlay(query: String, targetApp: String? = null) {}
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
    showHistoryPage: Boolean = false,
    onToggleHistoryPage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val horizontalPad = prefs.expandedPaddingDp.coerceIn(10f, 20f).dp
    val verticalPad = (prefs.expandedPaddingDp.coerceIn(10f, 16f) - 4f).coerceIn(4f, 8f).dp
    val currentIndex = allActivities.indexOfFirst { it.id == primaryActivity.id }.coerceAtLeast(0)
    val historyEntries = LocalActivityHistoryEntries.current
    val historyActions = LocalActivityHistoryActions.current
    val hapticSync = LocalHapticSync.current
    val mediaBackdropBitmap = (primaryActivity as? IslandActivity.MediaPlayback)
        ?.takeIf { !showContextMenu && !showHistoryPage && prefs.showExpandedArtwork && prefs.showExpandedMediaBackdrop }
        ?.artwork
    Box(
        modifier = modifier
            .fillMaxSize()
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
        Box(modifier = Modifier.progressiveReveal(RevealSlot.HEADER)) {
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
                onDismissCurrent = { callbacks.onDismiss(primaryActivity) },
                notificationCount = allActivities.count { it is IslandActivity.NotificationAlert },
                onClearAllNotifications = callbacks::onClearAllNotifications,
                showPageIndicators = prefs.showPageIndicators,
                showHistoryButton = prefs.enableActivityHistory,
                isHistoryOpen = showHistoryPage,
                onToggleHistory = onToggleHistoryPage
            )
        }

        val nonMediaReveal = if (primaryActivity !is IslandActivity.MediaPlayback && !showContextMenu) {
            Modifier.progressiveReveal(RevealSlot.BODY)
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(nonMediaReveal)
                .then(if (showHistoryPage) Modifier else Modifier.verticalScroll(rememberScrollState())),
            contentAlignment = Alignment.Center
        ) {
            if (showHistoryPage) {
                SmartActivityHistoryPanel(
                    entries = historyEntries,
                    tokens = tokens,
                    onRemove = historyActions.onRemoveEntry,
                    onClearAll = historyActions.onClearAll,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (showContextMenu) {
                IslandContextMenu(
                    primaryActivity = primaryActivity,
                    hasMultiple = allActivities.size > 1,
                    accessibilityActionsAvailable = accessibilityActionsAvailable,
                    prefs = prefs,
                    tokens = tokens,
                    callbacks = callbacks
                )
            } else if (prefs.swipeablePagesEnabled && allActivities.size > 1) {
                val pagerState = rememberPagerState(
                    initialPage = currentIndex.coerceIn(0, (allActivities.size - 1).coerceAtLeast(0)),
                    pageCount = { allActivities.size }
                )
                LaunchedEffect(primaryActivity.id, allActivities.size) {
                    val target = allActivities.indexOfFirst { it.id == primaryActivity.id }.coerceAtLeast(0)
                    if (pagerState.currentPage != target && target < allActivities.size) {
                        pagerState.animateScrollToPage(target)
                    }
                }
                LaunchedEffect(pagerState.settledPage) {
                    val settled = pagerState.settledPage
                    val targetActivity = allActivities.getOrNull(settled)
                    if (targetActivity != null && targetActivity.id != primaryActivity.id) {
                        val dir = if (settled > currentIndex) 1 else -1
                        onSwitchDirection(dir)
                        hapticSync.onEvent(com.example.dynamicisland.domain.model.HapticEvent.PAGE_SWITCH)
                        callbacks.onSelectActivity(targetActivity.id)
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("extended_activity_pager"),
                    userScrollEnabled = true
                ) { pageIdx ->
                    val pageActivity = allActivities.getOrNull(pageIdx) ?: primaryActivity
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        RenderExpandedActivityCard(
                            activity = pageActivity,
                            allActivities = allActivities,
                            pinnedDrops = pinnedDrops,
                            prefs = prefs,
                            tokens = tokens,
                            redactSensitiveContent = redactSensitiveContent,
                            callbacks = callbacks
                        )
                    }
                }
            } else {
                RenderExpandedActivityCard(
                    activity = primaryActivity,
                    allActivities = allActivities,
                    pinnedDrops = pinnedDrops,
                    prefs = prefs,
                    tokens = tokens,
                    redactSensitiveContent = redactSensitiveContent,
                    callbacks = callbacks
                )
            }
        }
        }
    }
}

@Composable
private fun RenderExpandedActivityCard(
    activity: IslandActivity,
    allActivities: List<IslandActivity>,
    pinnedDrops: List<PinnedDropItem>,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    redactSensitiveContent: Boolean,
    callbacks: IslandInteractionCallbacks
) {
    when (activity) {
        is IslandActivity.SmartDropActivity -> ExpandedSmartDropCard(
            drop = activity,
            pinnedDrops = pinnedDrops,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.LiveProgressActivity -> ExpandedLiveProgressCard(
            live = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.MediaPlayback -> ExpandedMediaCard(
            media = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.NotificationAlert -> {
            val allNotifs = allActivities.filterIsInstance<IslandActivity.NotificationAlert>()
            val samePkg = allNotifs.filter { it.packageName == activity.packageName }
            val groupIdx = samePkg.indexOfFirst { it.id == activity.id }.coerceAtLeast(0)
            ExpandedNotificationCard(
                alert = activity,
                groupCount = samePkg.size,
                groupIndex = groupIdx,
                tokens = tokens,
                redactSensitiveContent = redactSensitiveContent,
                showPreview = prefs.showNotificationPreview,
                callbacks = callbacks,
                allNotifications = allNotifs,
                prefs = prefs
            )
        }
        is IslandActivity.TimerActivity -> ExpandedTimerCard(
            timer = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.StopwatchActivity -> ExpandedStopwatchCard(
            stopwatch = activity,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.CallStatus -> ExpandedCallCard(
            call = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.BatteryStatus -> ExpandedBatteryCard(
            battery = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.BluetoothDeviceActivity -> ExpandedBluetoothCard(
            device = activity,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.VolumeStatus -> ExpandedVolumeCard(
            volume = activity,
            prefs = prefs,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.RingerStatus -> ExpandedRingerCard(
            ringer = activity,
            tokens = tokens
        )
        is IslandActivity.FlashlightStatus -> ExpandedFlashlightCard(
            flashlight = activity,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.DeviceStatusActivity -> ExpandedDeviceStatusCard(
            status = activity,
            tokens = tokens,
            callbacks = callbacks
        )
        is IslandActivity.AiAssistantActivity -> ExpandedAiAssistantCard(
            ai = activity,
            tokens = tokens,
            callbacks = callbacks
        )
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
    onDismissCurrent: () -> Unit,
    notificationCount: Int = 0,
    onClearAllNotifications: () -> Unit = {},
    showPageIndicators: Boolean = true,
    showHistoryButton: Boolean = false,
    isHistoryOpen: Boolean = false,
    onToggleHistory: () -> Unit = {}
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
            .height(48.dp)
            .testTag("multi_activity_switcher"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (hasMultiple) {
            GlowingControlIconButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous active activity",
                onClick = { onSelectDirection(-1) },
                tint = tokens.secondaryTextColor,
                accentColor = accent,
                reducedMotion = reducedMotion,
                visualSize = 28.dp,
                iconSize = 16.dp,
                modifier = Modifier.testTag("activity_prev_btn")
            )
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

            if (notificationCount > 0) {
                val badgeText = if (notificationCount > 99) "99+" else notificationCount.toString()
                Spacer(Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("expanded_notification_count_badge")
                ) {
                    Text(
                        text = "$badgeText unread",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }
            }

            if (hasMultiple && notificationCount == 0 && showPageIndicators) {
                Spacer(Modifier.width(6.dp))
                ExtendedPageIndicatorRow(
                    pageCount = activities.size,
                    currentPage = currentIndex,
                    accentColor = LiquidGlassEngine.activityTint(primaryActivity.type),
                    inactiveColor = tokens.secondaryTextColor
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasMultiple) {
                GlowingControlIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "Next active activity",
                    onClick = { onSelectDirection(1) },
                    tint = tokens.secondaryTextColor,
                    accentColor = accent,
                    reducedMotion = reducedMotion,
                    visualSize = 28.dp,
                    iconSize = 16.dp,
                    modifier = Modifier.testTag("activity_next_btn")
                )
            }
            if (notificationCount > 0) {
                GlowingControlIconButton(
                    icon = Icons.Rounded.ClearAll,
                    contentDescription = "Clear all notifications (keeps live activities)",
                    onClick = onClearAllNotifications,
                    tint = tokens.secondaryTextColor,
                    accentColor = accent,
                    reducedMotion = reducedMotion,
                    visualSize = 28.dp,
                    iconSize = 16.dp,
                    showBadgeDot = notificationCount > 1,
                    modifier = Modifier.testTag("clear_all_notifications_btn")
                )
            }
            if (showHistoryButton) {
                GlowingControlIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = if (isHistoryOpen) "Close activity history" else "Open activity history",
                    onClick = onToggleHistory,
                    tint = tokens.secondaryTextColor,
                    accentColor = accent,
                    isActive = isHistoryOpen,
                    reducedMotion = reducedMotion,
                    visualSize = 28.dp,
                    iconSize = 15.dp,
                    modifier = Modifier.testTag("header_history_toggle_btn")
                )
            }
            GlowingControlIconButton(
                icon = Icons.Rounded.PushPin,
                contentDescription = if (isPinned) "Unpin activity" else "Pin activity",
                onClick = onTogglePin,
                tint = tokens.secondaryTextColor,
                accentColor = accent,
                isActive = isPinned,
                reducedMotion = reducedMotion,
                visualSize = 28.dp,
                iconSize = 14.dp,
                modifier = Modifier.testTag("activity_pin_btn")
            )
            GlowingControlIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Remove activity from pill",
                onClick = onDismissCurrent,
                tint = tokens.secondaryTextColor,
                accentColor = accent,
                reducedMotion = reducedMotion,
                visualSize = 28.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("activity_remove_btn")
            )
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
    val isSpotify = media.packageName == "com.spotify.music"
    var showSearchQueue by remember(media.id) { mutableStateOf(false) }
    var showCustomSleep by remember(media.id) { mutableStateOf(false) }
    var customSleepHours by remember(media.id) { mutableStateOf("0") }
    var customSleepMin by remember(media.id) { mutableStateOf("15") }
    var searchQuery by remember(media.id) { mutableStateOf("") }
    var selectedTargetApp by remember(media.id) { mutableStateOf<String?>(null) }

    val heroHaloPulse: Float = if (media.isPlaying && !prefs.reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "media_hero_play_halo")
        val p by infinite.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "media_hero_halo_alpha"
        )
        p
    } else if (media.isPlaying) 0.85f else 0.4f

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // 1. Track artwork + metadata + Search/Queue & Open actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    BorderStroke(1.dp, accentColor.copy(alpha = if (media.isPlaying) 0.55f else 0.22f)),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("expanded_media_cover_art")
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = media.appName,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            val pillFontPack = LocalPillFontPack.current
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = pillFontPack.displayFamily(),
                        fontSize = 13.5.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.progressiveReveal(RevealSlot.TITLE)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.progressiveReveal(RevealSlot.SUBTITLE)
                ) {
                    val subtitle = if (media.artist.isNotBlank()) "${media.artist} • ${media.appName}" else media.appName
                    Text(
                        text = subtitle,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = pillFontPack.bodyFamily(),
                            fontSize = 10.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (media.sleepTimerRemainingSec > 0) {
                        val timerLabel = TimeFormatter.formatDurationMs(media.sleepTimerRemainingSec * 1000L)
                        Text(
                            text = timerLabel,
                            color = accentColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.20f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("media_sleep_timer_badge")
                        )
                    } else if (prefs.showAudioOutputChip && !media.audioOutputLabel.isNullOrBlank()) {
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
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = media.audioOutputLabel,
                                color = tokens.secondaryTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Sleep timer shortcut for ALL players (custom duration supported)
            GlowingControlIconButton(
                icon = Icons.Rounded.Bedtime,
                contentDescription = "Set sleep timer",
                onClick = {
                    showCustomSleep = !showCustomSleep
                    if (showCustomSleep) showSearchQueue = false
                    callbacks.onReplyFocusChanged(showCustomSleep)
                },
                tint = tokens.secondaryTextColor,
                accentColor = accentColor,
                isActive = showCustomSleep || media.sleepTimerRemainingSec > 0,
                reducedMotion = prefs.reducedMotion,
                visualSize = 30.dp,
                iconSize = 15.dp,
                showBadgeDot = media.sleepTimerRemainingSec > 0 && !showCustomSleep,
                modifier = Modifier.testTag("media_sleep_timer_toggle_btn")
            )

            // Extra song search & live queue button ONLY for Spotify (removed on YouTube / YT Music / Samsung Music)
            if (isSpotify) {
                GlowingControlIconButton(
                    icon = if (showSearchQueue) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (showSearchQueue) "Close song search" else "Search & queue songs",
                    onClick = {
                        val next = !showSearchQueue
                        showSearchQueue = next
                        if (next) showCustomSleep = false
                        if (!next) callbacks.onReplyFocusChanged(false)
                    },
                    tint = tokens.secondaryTextColor,
                    accentColor = accentColor,
                    isActive = showSearchQueue,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 30.dp,
                    iconSize = 15.dp,
                    showBadgeDot = media.queueItems.isNotEmpty() && !showSearchQueue,
                    modifier = Modifier.testTag("media_search_queue_btn")
                )
            }

            GlowingControlIconButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open media app",
                onClick = { callbacks.onOpenSource(media) },
                tint = tokens.secondaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 30.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("media_open_app_btn")
            )
        }

        // 2. Line-by-line NEON WHITE GLOWY synced lyrics with typography transform & particle dissolve exit (zero blur!)
        if (prefs.showMediaLyrics && !media.lyricsLine.isNullOrBlank()) {
            NeonWhiteLyricsRow(
                currentLine = media.lyricsLine,
                isSynced = media.lyricsIsSynced,
                isPlaying = media.isPlaying,
                reducedMotion = prefs.reducedMotion,
                speedMultiplier = prefs.animationSpeed,
                modifier = Modifier.progressiveReveal(RevealSlot.BODY)
            )
        }

        // 3. True animated wavy scrubber / progress bar
        if (prefs.showMediaScrubber && media.durationMs > 0L) {
            var isScrubbing by remember(media.id) { mutableStateOf(false) }
            var scrubFraction by remember(media.id) { mutableFloatStateOf(0f) }
            val liveFraction = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            val displayedFraction = if (isScrubbing) scrubFraction else liveFraction
            val displayedPosMs = (displayedFraction * media.durationMs).toLong()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .progressiveReveal(RevealSlot.CONTROLS),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = TimeFormatter.formatDurationMs(displayedPosMs),
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    WavyProgressBar(
                        progress = displayedFraction,
                        accentColor = accentColor,
                        trackColor = tokens.insetColor,
                        height = 12.dp,
                        strokeWidth = 3.dp,
                        isActive = media.isPlaying || isScrubbing,
                        reducedMotion = prefs.reducedMotion,
                        speedMultiplier = prefs.animationSpeed,
                        showThumb = true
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
                    text = TimeFormatter.formatDurationMs(media.durationMs),
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
        }

        // 4. Spotify-inspired glowing transport controls row: Shuffle | Prev | Hero Play/Pause | Next | Repeat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .progressiveReveal(RevealSlot.CONTROLS),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSpotify) {
                GlowingControlIconButton(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = if (media.isShuffleOn) "Disable shuffle" else "Enable shuffle",
                    onClick = callbacks::onMediaToggleShuffle,
                    tint = tokens.secondaryTextColor,
                    accentColor = accentColor,
                    isActive = media.isShuffleOn,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 32.dp,
                    iconSize = 17.dp,
                    modifier = Modifier.testTag("media_shuffle_btn")
                )
            }

            GlowingControlIconButton(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous track",
                onClick = callbacks::onMediaPrevious,
                tint = tokens.primaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 34.dp,
                iconSize = 22.dp,
                modifier = Modifier.testTag("media_prev_btn")
            )

            val playInteraction = remember { MutableInteractionSource() }
            val playPressed by playInteraction.collectIsPressedAsState()
            val playScale by animateFloatAsState(
                targetValue = if (playPressed && !prefs.reducedMotion) 0.88f else 1f,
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
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = callbacks::onMediaTogglePlayPause
                    )
                    .testTag("media_play_pause_btn"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.56f * heroHaloPulse),
                                accentColor.copy(alpha = 0.20f * heroHaloPulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        ),
                        radius = size.minDimension / 2f,
                        center = center
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(accentColor, accentColor.copy(alpha = 0.72f))
                            )
                        )
                        .border(BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f)), CircleShape),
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
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            GlowingControlIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                onClick = callbacks::onMediaNext,
                tint = tokens.primaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 34.dp,
                iconSize = 22.dp,
                modifier = Modifier.testTag("media_next_btn")
            )

            if (isSpotify) {
                val repeatActive = media.repeatMode > 0
                GlowingControlIconButton(
                    icon = if (media.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (media.repeatMode) {
                        1 -> "Repeat all active, tap for repeat one"
                        2 -> "Repeat one active, tap to turn off"
                        else -> "Enable repeat"
                    },
                    onClick = callbacks::onMediaCycleRepeat,
                    tint = tokens.secondaryTextColor,
                    accentColor = accentColor,
                    isActive = repeatActive,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 32.dp,
                    iconSize = 17.dp,
                    showBadgeDot = media.repeatMode == 2,
                    modifier = Modifier.testTag("media_repeat_btn")
                )
            }
        }

        // Inline custom Sleep Timer input (available on ALL players — force-pauses/stops when timer hits 0)
        AnimatedVisibility(
            visible = showCustomSleep,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("media_custom_sleep_panel"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = customSleepHours,
                    onValueChange = { v -> customSleepHours = v.filter { it.isDigit() }.take(2) },
                    placeholder = { Text("Hr", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.primaryTextColor,
                        unfocusedTextColor = tokens.primaryTextColor,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = tokens.borderColor,
                        cursorColor = accentColor
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .onFocusChanged { callbacks.onReplyFocusChanged(it.isFocused) }
                        .testTag("media_custom_sleep_hours_input")
                )
                OutlinedTextField(
                    value = customSleepMin,
                    onValueChange = { v -> customSleepMin = v.filter { it.isDigit() }.take(2) },
                    placeholder = { Text("Min", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.primaryTextColor,
                        unfocusedTextColor = tokens.primaryTextColor,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = tokens.borderColor,
                        cursorColor = accentColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { callbacks.onReplyFocusChanged(it.isFocused) }
                        .testTag("media_custom_sleep_input")
                )
                FilledTonalButton(
                    onClick = {
                        val hrs = (customSleepHours.toIntOrNull() ?: 0).coerceIn(0, 24)
                        val mins = (customSleepMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                        val totalSec = (hrs * 3600 + mins * 60).coerceAtMost(24 * 3600)
                        callbacks.onMediaSetCustomSleepTimer(totalSec)
                        showCustomSleep = false
                        callbacks.onReplyFocusChanged(false)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = accentColor.copy(alpha = 0.28f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("media_custom_sleep_apply_btn")
                ) {
                    Text("Set", maxLines = 1)
                }
                if (media.sleepTimerRemainingSec > 0) {
                    GlowingControlIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Turn off sleep timer",
                        onClick = {
                            callbacks.onMediaSetCustomSleepTimer(0)
                            showCustomSleep = false
                            callbacks.onReplyFocusChanged(false)
                        },
                        tint = tokens.secondaryTextColor,
                        accentColor = accentColor,
                        reducedMotion = prefs.reducedMotion,
                        visualSize = 32.dp,
                        iconSize = 15.dp,
                        modifier = Modifier.testTag("media_custom_sleep_off_btn")
                    )
                }
            }
        }

        // 5. Spotify-ONLY Song Search, App Picker, Sleep Timer & Live Queue
        AnimatedVisibility(
            visible = isSpotify && showSearchQueue,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)), RoundedCornerShape(12.dp))
                    .padding(8.dp)
                    .testTag("media_search_queue_panel"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search song to play...",
                                color = tokens.secondaryTextColor,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val trimmed = searchQuery.trim()
                                if (trimmed.isNotEmpty()) {
                                    callbacks.onMediaSearchAndPlay(trimmed, selectedTargetApp)
                                    searchQuery = ""
                                    showSearchQueue = false
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = tokens.primaryTextColor,
                            unfocusedTextColor = tokens.primaryTextColor,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = tokens.borderColor,
                            cursorColor = accentColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { callbacks.onReplyFocusChanged(it.isFocused) }
                            .testTag("media_search_input")
                    )
                    GlowingControlIconButton(
                        icon = Icons.Rounded.PlayArrow,
                        contentDescription = "Search and play song",
                        onClick = {
                            val trimmed = searchQuery.trim()
                            if (trimmed.isNotEmpty()) {
                                callbacks.onMediaSearchAndPlay(trimmed, selectedTargetApp)
                                searchQuery = ""
                                showSearchQueue = false
                            }
                        },
                        tint = tokens.primaryTextColor,
                        accentColor = accentColor,
                        isActive = searchQuery.isNotBlank(),
                        reducedMotion = prefs.reducedMotion,
                        visualSize = 34.dp,
                        iconSize = 18.dp,
                        modifier = Modifier.testTag("media_search_submit_btn")
                    )
                }

                // Target app selector + Sleep Timer + Favorite utility chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sleepLabel = if (media.sleepTimerRemainingSec > 0) {
                        "Sleep ${TimeFormatter.formatDurationMs(media.sleepTimerRemainingSec * 1000L)}"
                    } else {
                        "Sleep Timer"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (media.sleepTimerRemainingSec > 0) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                BorderStroke(1.dp, if (media.sleepTimerRemainingSec > 0) accentColor.copy(alpha = 0.55f) else tokens.borderColor),
                                RoundedCornerShape(50)
                            )
                            .clickable(onClick = callbacks::onMediaCycleSleepTimer)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("media_sleep_timer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Cycle sleep timer",
                            tint = if (media.sleepTimerRemainingSec > 0) accentColor else tokens.secondaryTextColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = sleepLabel,
                            color = if (media.sleepTimerRemainingSec > 0) accentColor else tokens.primaryTextColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                        )
                    }

                    val customActionId = media.customActionId
                    if (!customActionId.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.16f))
                                .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)), RoundedCornerShape(50))
                                .clickable { callbacks.onMediaCustomAction(customActionId) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("media_custom_action_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = media.customActionLabel ?: "Favorite",
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = media.customActionLabel ?: "Like",
                                color = tokens.primaryTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                            )
                        }
                    }

                    listOf("Spotify", "YT Music", "YouTube", "Samsung Music").forEach { appName ->
                        val selected = selectedTargetApp == appName
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f))
                                .border(
                                    BorderStroke(1.dp, if (selected) accentColor.copy(alpha = 0.65f) else tokens.borderColor),
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedTargetApp = if (selected) null else appName }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("media_app_chip_${appName.lowercase().replace(' ', '_')}")
                        ) {
                            Text(
                                text = appName,
                                color = if (selected) accentColor else tokens.secondaryTextColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                            )
                        }
                    }
                }

                // Live player queue picker
                if (media.queueItems.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = "Up next queue",
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Up Next (${media.queueItems.size})",
                            color = tokens.secondaryTextColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    media.queueItems.take(6).forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .clickable {
                                    callbacks.onMediaSkipToQueueItem(entry.queueId)
                                    showSearchQueue = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("media_queue_item_${entry.queueId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    color = tokens.primaryTextColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.subtitle.isNotBlank()) {
                                    Text(
                                        text = entry.subtitle,
                                        color = tokens.secondaryTextColor,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play ${entry.title}",
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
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
    callbacks: IslandInteractionCallbacks,
    allNotifications: List<IslandActivity.NotificationAlert> = emptyList(),
    prefs: IslandPreferences? = null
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
            val usedCustomIcon = CustomIconIfAssigned(
                packageName = alert.packageName,
                activityTypeKey = "NOTIFICATION",
                tint = accentColor,
                sizeDp = 42.dp,
                cornerRadiusDp = 12.dp,
                contentDescription = alert.appName
            )
            if (!usedCustomIcon) {
                BitmapOrIconBadge(
                    bitmap = alert.appIcon,
                    fallbackIcon = iconForActivity(alert),
                    tint = accentColor,
                    contentDescription = alert.appName,
                    sizeDp = 42,
                    roundedSquare = true
                )
            }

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
                } else if (showPreview && alert.messages.isNotEmpty()) {
                    // Display FULL real MessagingStyle thread (WhatsApp, Instagram, Telegram, SMS, etc.)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        alert.messages.takeLast(5).forEach { entry ->
                            Text(
                                text = if (entry.sender.isNotBlank() && entry.sender != alert.title) {
                                    "${entry.sender}: ${entry.text}"
                                } else {
                                    entry.text
                                },
                                color = tokens.secondaryTextColor,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("notif_full_message_entry")
                            )
                        }
                    }
                } else if (showPreview && alert.text.isNotBlank()) {
                    Text(
                        text = alert.text,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 6,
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
                            .onFocusChanged { callbacks.onReplyFocusChanged(it.isFocused) }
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

                    alert.actions.take(8).forEach { action ->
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
        if (prefs?.enableNotificationGrouping == true && allNotifications.size > 1 && !redactSensitiveContent) {
            val grouped = remember(allNotifications, prefs.groupPriorityOrder) {
                com.example.dynamicisland.engine.NotificationGroupEngine.group(
                    allNotifications,
                    prefs.groupPriorityOrder
                )
            }
            if (grouped.isNotEmpty()) {
                SmartNotificationGroupStrip(
                    groups = grouped,
                    activeAlertId = alert.id,
                    expandByDefault = prefs.groupExpandByDefault,
                    tokens = tokens,
                    onSelectNotification = callbacks::onSelectActivity,
                    onDismissNotification = callbacks::onDismiss
                )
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

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                GlowingControlIconButton(
                    icon = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (timer.isRunning) "Pause timer" else "Resume timer",
                    onClick = { callbacks.onTimerToggleById(timer.id) },
                    tint = accentColor,
                    accentColor = accentColor,
                    isActive = timer.isRunning,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 36.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.testTag("timer_toggle_btn")
                )
                GlowingControlIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Reset timer",
                    onClick = { callbacks.onTimerResetById(timer.id) },
                    tint = tokens.secondaryTextColor,
                    accentColor = accentColor,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 34.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.testTag("timer_reset_btn")
                )
            }
        }

        WavyProgressBar(
            progress = animatedProgress,
            accentColor = accentColor,
            trackColor = tokens.insetColor,
            height = 10.dp,
            strokeWidth = 3.dp,
            isActive = timer.isRunning,
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            showThumb = false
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

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            GlowingControlIconButton(
                icon = Icons.Rounded.Flag,
                contentDescription = "Lap",
                onClick = callbacks::onStopwatchLap,
                tint = tokens.primaryTextColor,
                accentColor = accentColor,
                visualSize = 34.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("stopwatch_lap_btn")
            )
            GlowingControlIconButton(
                icon = if (stopwatch.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (stopwatch.isRunning) "Pause stopwatch" else "Resume stopwatch",
                onClick = callbacks::onStopwatchToggle,
                tint = accentColor,
                accentColor = accentColor,
                isActive = stopwatch.isRunning,
                visualSize = 36.dp,
                iconSize = 20.dp,
                modifier = Modifier.testTag("stopwatch_toggle_btn")
            )
            GlowingControlIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Reset stopwatch",
                onClick = callbacks::onStopwatchReset,
                tint = tokens.secondaryTextColor,
                accentColor = accentColor,
                visualSize = 34.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("stopwatch_reset_btn")
            )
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

            GlowingControlIconButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open call app",
                onClick = { callbacks.onOpenSource(call) },
                tint = tokens.secondaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 32.dp,
                iconSize = 16.dp,
                modifier = Modifier.testTag("call_open_app_btn")
            )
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
                GlowingControlIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Dismiss battery alert",
                    onClick = { callbacks.onDismiss(battery) },
                    tint = tokens.secondaryTextColor,
                    accentColor = accentColor,
                    reducedMotion = prefs.reducedMotion,
                    visualSize = 30.dp,
                    iconSize = 16.dp
                )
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

        GlowingControlIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Dismiss Bluetooth card",
            onClick = { callbacks.onDismiss(device) },
            tint = tokens.secondaryTextColor,
            accentColor = accentColor,
            visualSize = 30.dp,
            iconSize = 16.dp
        )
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

        WavyProgressBar(
            progress = progress,
            accentColor = accentColor,
            trackColor = tokens.insetColor,
            height = 11.dp,
            strokeWidth = 3.dp,
            isActive = !volume.isMuted,
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            showThumb = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowingControlIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease volume",
                onClick = { callbacks.onVolumeStep(-1) },
                tint = tokens.primaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 34.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("volume_down_btn")
            )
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
            GlowingControlIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase volume",
                onClick = { callbacks.onVolumeStep(1) },
                tint = tokens.primaryTextColor,
                accentColor = accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 34.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("volume_up_btn")
            )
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
            GlowingControlIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close Quick Hub",
                onClick = onClose,
                tint = tokens.secondaryTextColor,
                accentColor = tokens.accentColor,
                reducedMotion = prefs.reducedMotion,
                visualSize = 30.dp,
                iconSize = 16.dp,
                modifier = Modifier.testTag("idle_hub_close_icon_btn")
            )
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
