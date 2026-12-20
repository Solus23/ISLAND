package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import com.example.dynamicisland.domain.model.IdleTapAction
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandIdleStyle
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.dynamicisland.domain.model.TapAction
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.GestureReleaseAction
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.glass.AdaptiveIslandShape
import com.example.dynamicisland.ui.glass.CameraCollarToPillShape
import com.example.dynamicisland.ui.glass.DarkGlassSurface
import com.example.dynamicisland.ui.glass.StackedGlassPeek
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun DynamicIslandView(
    uiState: IslandUiState,
    prefs: IslandPreferences,
    callbacks: IslandInteractionCallbacks,
    onTapToggleExpand: () -> Unit,
    onLongPressContextMenu: () -> Unit,
    onSwipeSwitchActivity: (Int) -> Unit,
    onSwipeDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    systemDarkTheme: Boolean = true,
    redactSensitiveContent: Boolean = false,
    accessibilityActionsAvailable: Boolean = false,
    onDoubleTapOpenSource: () -> Unit = {},
    onDragRepositionEnd: (deltaXDp: Float, deltaYDp: Float) -> Unit = { _, _ -> },
    onIdleTapOpenApp: () -> Unit = {},
    onToggleIdleHub: (Boolean) -> Unit = {},
    onAutoCollapseInteraction: (paused: Boolean) -> Unit = {},
    overrideContainerWidthDp: Dp? = null,
    isVisualExpandAllowed: Boolean = true,
    fillParentWidth: Boolean = true,
    onCollapseSettled: () -> Unit = {},
    studioActiveQueue: List<com.example.dynamicisland.studio.QueuedAnimationPlayback> = emptyList(),
    cutoutCalibration: com.example.dynamicisland.utils.CutoutCalibration? = null
) {
    if (uiState.displayState == IslandDisplayState.HIDDEN && !uiState.isDragTargetActive) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primary = uiState.primaryActivity
    val secondary = uiState.secondaryActivity
    val hasActiveActivity = primary != null
    val isDragMode = uiState.isDragTargetActive && prefs.enableSmartDrop
    val idleHubOpen = uiState.isIdleHubOpen && !hasActiveActivity && prefs.idleTapAction == IdleTapAction.QUICK_HUB
    val rawExpanded = isDragMode || idleHubOpen || (uiState.displayState == IslandDisplayState.EXPANDED && hasActiveActivity)
    val isExpanded = rawExpanded && isVisualExpandAllowed

    val effectiveState = if (isDragMode || idleHubOpen) IslandDisplayState.EXPANDED else uiState.displayState
    val tokens = LiquidGlassEngine.resolveTokens(
        displayState = effectiveState,
        activity = primary,
        prefs = prefs,
        systemDarkTheme = systemDarkTheme
    )
    val showGlow = isDragMode || idleHubOpen || LiquidGlassEngine.shouldShowGlow(uiState.displayState, primary, prefs)

    val feel = prefs.animationFeel
    val expandedCornerDp = prefs.expandedCornerRadiusDp.coerceIn(16f, 40f).dp
    val targetCornerDp = if (isExpanded) expandedCornerDp else (prefs.compactHeightDp / 2f).dp
    val collarMorphProgress by animateFloatAsState(
        targetValue = if (isExpanded || primary != null) 1f else 0f,
        animationSpec = AnimationEngine.iosSpring(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = feel.damping,
            baseStiffness = feel.stiffness
        ),
        label = "camera_collar_morph"
    )
    val baseRoundedShape = AdaptiveIslandShape(
        isExpanded = isExpanded,
        expandedCornerRadius = expandedCornerDp,
        compactCornerRadius = (prefs.compactHeightDp / 2f).dp,
        reducedMotion = prefs.reducedMotion,
        speedMultiplier = prefs.animationSpeed,
        dampingRatio = feel.damping,
        baseStiffness = feel.stiffness
    )
    val modeState = Triple(
        isExpanded,
        when {
            isDragMode -> "drag_target"
            idleHubOpen -> "idle_hub"
            else -> primary?.id
        },
        uiState.showContextMenu
    )
    val modeTransition = updateTransition(targetState = modeState, label = "island_mode_transition")
    val isVisuallyOrSettlingExpanded = isExpanded || rawExpanded || modeTransition.currentState.first

    val shape = if (prefs.idleStyle == IslandIdleStyle.CAMERA_ATTACHED && !isVisuallyOrSettlingExpanded) {
        val earPx = with(density) { prefs.earCurveRadiusDp.dp.toPx() }
        val pillCornerPx = with(density) { targetCornerDp.toPx() }
        CameraCollarToPillShape(
            morphProgress = collarMorphProgress,
            earRadiusPx = earPx,
            pillCornerPx = pillCornerPx
        )
    } else {
        baseRoundedShape
    }

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }
    var lastSwitchDirection by remember { mutableIntStateOf(1) }
    var stableCompactWidthPx by remember { mutableIntStateOf(0) }
    var petJumpTick by remember { mutableLongStateOf(0L) }
    var lastRenderedPrimary by remember { mutableStateOf<IslandActivity?>(primary) }
    LaunchedEffect(primary) {
        if (primary != null) {
            lastRenderedPrimary = primary
        }
    }

    // Reset transient drag deltas when morphing between compact and expanded so taps never drift.
    LaunchedEffect(isExpanded) {
        dragOffsetX = 0f
        dragOffsetY = 0f
    }

    val latestPrimary by rememberUpdatedState(primary)
    val latestHasActive by rememberUpdatedState(hasActiveActivity)
    val latestIsExpanded by rememberUpdatedState(isExpanded)
    val latestPrefs by rememberUpdatedState(prefs)
    val latestCallbacks by rememberUpdatedState(callbacks)
    val latestOnTapToggleExpand by rememberUpdatedState(onTapToggleExpand)
    val latestOnLongPressContextMenu by rememberUpdatedState(onLongPressContextMenu)
    val latestOnSwipeSwitchActivity by rememberUpdatedState(onSwipeSwitchActivity)
    val latestOnSwipeDismiss by rememberUpdatedState(onSwipeDismiss)
    val latestOnDoubleTapOpenSource by rememberUpdatedState(onDoubleTapOpenSource)
    val latestOnDragRepositionEnd by rememberUpdatedState(onDragRepositionEnd)
    val latestOnIdleTapOpenApp by rememberUpdatedState(onIdleTapOpenApp)
    val latestOnToggleIdleHub by rememberUpdatedState(onToggleIdleHub)
    val latestOnAutoCollapseInteraction by rememberUpdatedState(onAutoCollapseInteraction)
    val latestOnCollapseSettled by rememberUpdatedState(onCollapseSettled)
    val latestIdleHubOpen by rememberUpdatedState(idleHubOpen)

    // Discrete one-shot impulse animatables (never run continuously when idle).
    val notificationStretchX = remember { Animatable(1f) }
    val notificationFlash = remember { Animatable(0f) }
    val chargingPulse = remember { Animatable(1f) }
    val timeoutProgress = remember { Animatable(1f) }
    var previousPrimaryId by remember { mutableStateOf<String?>(null) }

    val isLiveAiActive = (primary as? IslandActivity.AiAssistantActivity)?.let {
        it.isLiveSession || it.isListening || it.isThinking
    } == true
    val canAutoCollapseNow = isExpanded &&
        !isDragMode &&
        prefs.expandedAutoCollapseSec > 0 &&
        !uiState.showContextMenu &&
        primary !is IslandActivity.CallStatus &&
        !isLiveAiActive
    val latestCanAutoCollapseNow by rememberUpdatedState(canAutoCollapseNow)

    LaunchedEffect(
        canAutoCollapseNow,
        uiState.autoCollapsePaused,
        uiState.autoCollapseRestartToken,
        prefs.expandedAutoCollapseSec,
        primary?.id,
        idleHubOpen
    ) {
        val delaySec = prefs.expandedAutoCollapseSec
        if (!canAutoCollapseNow || delaySec <= 0) {
            timeoutProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (uiState.autoCollapsePaused) {
            timeoutProgress.stop()
            return@LaunchedEffect
        }
        timeoutProgress.snapTo(1f)
        timeoutProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = delaySec * 1000,
                easing = LinearEasing
            )
        )
        if (!uiState.autoCollapsePaused) {
            if (idleHubOpen) {
                latestOnToggleIdleHub(false)
            } else {
                latestCallbacks.onCollapse()
            }
        }
    }

    LaunchedEffect(primary?.id, primary?.updatedAtMs) {
        val currentId = primary?.id
        if (currentId != null && currentId != previousPrimaryId) {
            if (primary is IslandActivity.NotificationAlert) {
                if (!prefs.reducedMotion && prefs.notificationStretchEnabled) {
                    notificationStretchX.snapTo(1f)
                    notificationStretchX.animateTo(
                        targetValue = 1f,
                        animationSpec = AnimationEngine.notificationStretchSpec(
                            reducedMotion = false,
                            speedMultiplier = prefs.animationSpeed
                        )
                    )
                }
                if (prefs.notificationFlashEnabled) {
                    notificationFlash.snapTo(0.85f)
                    notificationFlash.animateTo(0f, animationSpec = tween(if (prefs.reducedMotion) 120 else 360))
                }
            } else if (primary is IslandActivity.BatteryStatus && primary.isCharging && !prefs.reducedMotion && prefs.chargingPulseEnabled) {
                chargingPulse.snapTo(1f)
                chargingPulse.animateTo(1f, animationSpec = AnimationEngine.chargingPulseSpec(false))
            }
        }
        previousPrimaryId = currentId
    }

    val idleInteractive = prefs.idleTapAction != IdleTapAction.NONE
    val pressScale by animateFloatAsState(
        targetValue = when {
            uiState.isDragHovered -> 1.02f
            isPressed && (hasActiveActivity || idleInteractive) && !prefs.reducedMotion -> 0.985f
            else -> 1f
        },
        animationSpec = AnimationEngine.iosSpring(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = 1.0f,
            baseStiffness = 520f
        ),
        label = "pill_press_scale"
    )

    val swipeThresholdPx = with(density) { (58f / prefs.gestureSensitivity.coerceIn(0.5f, 2.0f)).dp.toPx() }
    val showDetachedBubble = !isExpanded && prefs.enableSplitBubble && secondary != null
    val showLiveAppMiniPill = !isExpanded && prefs.showLiveAppIconBadge && prefs.liveAppIconInMiniPill && primary != null
    val customBorderColor = remember(prefs.customBorderColorHex) {
        prefs.customBorderColorHex?.let(LiquidGlassEngine::parseHexColor)
    }
    val customBorderSecondary = remember(prefs.customBorderSecondaryHex) {
        prefs.customBorderSecondaryHex?.let(LiquidGlassEngine::parseHexColor)
    }
    val bubbleSizeDp = prefs.compactHeightDp.coerceIn(32f, 44f).dp
    val miniPillVisualSizeDp = (prefs.compactHeightDp * 0.68f).coerceIn(22f, 28f).dp
    val minTouchPx = with(density) { 48.dp.roundToPx() }
    val compactHeightPx = with(density) { prefs.compactHeightDp.coerceAtLeast(32f).dp.roundToPx() }
    val bubbleGapPx = with(density) { 6.dp.roundToPx() }
    val miniGapPx = with(density) { 5.dp.roundToPx() }
    val bubbleWidthPx = with(density) { bubbleSizeDp.roundToPx() }
    val miniVisualPx = with(density) { miniPillVisualSizeDp.roundToPx() }
    var lastTapTimeMs by remember(primary?.id) { mutableLongStateOf(0L) }

    fun performHaptic(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (prefs.hapticFeedback) {
            haptics.performHapticFeedback(type)
        }
    }

    val boxHorizontalAlignment = when (prefs.pillAlignment) {
        PillAlignment.START -> Alignment.TopStart
        PillAlignment.CENTER -> Alignment.TopCenter
        PillAlignment.END -> Alignment.TopEnd
    }
    val columnHorizontalAlignment = when (prefs.pillAlignment) {
        PillAlignment.START -> Alignment.Start
        PillAlignment.CENTER -> Alignment.CenterHorizontally
        PillAlignment.END -> Alignment.End
    }
    val animatedExpandedTopOffset by animateDpAsState(
        targetValue = if (isExpanded) prefs.expandedTopOffsetDp.coerceIn(0f, 36f).dp else 0.dp,
        animationSpec = AnimationEngine.dpMorphSpec(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = feel.damping,
            baseStiffness = feel.stiffness,
            isExpanding = isExpanded
        ),
        label = "expanded_top_offset"
    )
    val expandedTopOffsetPx = with(density) { animatedExpandedTopOffset.roundToPx() }
    val visualDragSlopPx = with(density) { 14.dp.toPx() }
    val targetVisualDragX = when {
        prefs.dragRepositionEnabled && !isExpanded -> dragOffsetX
        hasActiveActivity && abs(dragOffsetX) > visualDragSlopPx -> {
            ((abs(dragOffsetX) - visualDragSlopPx) * 0.22f) * if (dragOffsetX < 0f) -1f else 1f
        }
        else -> 0f
    }
    val targetVisualDragY = when {
        prefs.dragRepositionEnabled && !isExpanded -> dragOffsetY
        hasActiveActivity && abs(dragOffsetY) > visualDragSlopPx -> {
            val signed = (abs(dragOffsetY) - visualDragSlopPx) * 0.25f * if (dragOffsetY < 0f) -1f else 1f
            signed.coerceIn(-16f, 6f)
        }
        else -> 0f
    }
    val smoothDragX by animateFloatAsState(
        targetValue = targetVisualDragX,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 620f),
        label = "smooth_drag_x"
    )
    val smoothDragY by animateFloatAsState(
        targetValue = targetVisualDragY,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 620f),
        label = "smooth_drag_y"
    )
    val originX = when (prefs.pillAlignment) {
        PillAlignment.START -> 0f
        PillAlignment.CENTER -> 0.5f
        PillAlignment.END -> 1f
    }
    val fallbackCompactWidthPx = with(density) { prefs.compactWidthDp.coerceIn(104f, 220f).dp.roundToPx() }
    val anchorCompactWidthPx = if (stableCompactWidthPx > 0) stableCompactWidthPx else fallbackCompactWidthPx

    var wasPreviouslyExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(
        modeTransition.isRunning,
        modeTransition.currentState.first,
        modeTransition.targetState.first,
        rawExpanded
    ) {
        if (modeTransition.targetState.first || rawExpanded) {
            wasPreviouslyExpanded = true
        } else if (wasPreviouslyExpanded && !modeTransition.isRunning && !modeTransition.currentState.first) {
            wasPreviouslyExpanded = false
            latestOnCollapseSettled()
        }
    }

    val horizontalAlign = when (prefs.pillAlignment) {
        PillAlignment.START -> Alignment.Start
        PillAlignment.CENTER -> Alignment.CenterHorizontally
        PillAlignment.END -> Alignment.End
    }
    val containerWidthModifier = if (fillParentWidth) {
        Modifier.fillMaxWidth()
    } else {
        Modifier.wrapContentWidth(align = horizontalAlign)
    }

    val cutoutNoGoWidthDp = if (prefs.pillAlignment == PillAlignment.CENTER) {
        com.example.dynamicisland.utils.OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = prefs,
            detectedCalibration = cutoutCalibration,
            isLandscape = false
        )
    } else {
        0f
    }

    BoxWithConstraints(
        modifier = modifier.then(containerWidthModifier),
        contentAlignment = boxHorizontalAlignment
    ) {
        val effectiveMaxWidth = overrideContainerWidthDp ?: maxWidth
        val maxExpandedWidth = (effectiveMaxWidth - 16.dp).coerceIn(120.dp, 420.dp)
        val minExpandedWidth = 220.dp.coerceAtMost(maxExpandedWidth)
        val widthFraction = (prefs.expandedWidthPercent.coerceIn(70f, 98f) / 100f)
        val expandedWidth = (effectiveMaxWidth * widthFraction).coerceIn(minExpandedWidth, maxExpandedWidth)

        // Keep compact pill sleek and compact — never stretch across the screen like a banner!
        val hardCompactCapDp = if (cutoutNoGoWidthDp > 0f) {
            (cutoutNoGoWidthDp + 110f).coerceIn(148f, 196f)
        } else {
            (prefs.compactWidthDp.coerceIn(112f, 168f) + 38f).coerceIn(144f, 196f)
        }
        val maxCompactWidth = hardCompactCapDp.dp.coerceAtMost((effectiveMaxWidth - 36.dp).coerceAtLeast(120.dp))
        val minCompactWidth = if (cutoutNoGoWidthDp > 0f) {
            maxOf(prefs.compactWidthDp.coerceIn(104f, 180f), cutoutNoGoWidthDp + 52f).dp.coerceAtMost(maxCompactWidth)
        } else {
            prefs.compactWidthDp.coerceIn(104f, 176f).dp.coerceAtMost(maxCompactWidth)
        }
        val maxCompactWidthPx = with(density) { maxCompactWidth.roundToPx() }
        val minCompactWidthPx = with(density) { minCompactWidth.roundToPx() }
        val latestMaxCompactPx by rememberUpdatedState(maxCompactWidthPx)
        val latestTransitionRunning by rememberUpdatedState(modeTransition.isRunning)
        val latestTransitionWasExpanded by rememberUpdatedState(modeTransition.currentState.first)

        val safeAnchorCompactWidthPx = anchorCompactWidthPx.coerceIn(minCompactWidthPx, maxCompactWidthPx.coerceAtLeast(minCompactWidthPx))

        Column(
            horizontalAlignment = columnHorizontalAlignment,
            modifier = containerWidthModifier
                .offset {
                    IntOffset(
                        x = smoothDragX.roundToInt(),
                        y = expandedTopOffsetPx + smoothDragY.roundToInt()
                    )
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(originX, 0f)
                    scaleX = pressScale * notificationStretchX.value * chargingPulse.value
                    scaleY = pressScale * chargingPulse.value
                }
        ) {
            Box(
                modifier = containerWidthModifier,
                contentAlignment = boxHorizontalAlignment
            ) {
                Box(
                    modifier = Modifier
                        .onSizeChanged { size ->
                            // Critical: never overwrite compact anchor width with the expanded card width mid-collapse
                            if (!latestIsExpanded &&
                                !latestTransitionRunning &&
                                !latestTransitionWasExpanded &&
                                size.width > 0 &&
                                size.width <= latestMaxCompactPx + 6
                            ) {
                                stableCompactWidthPx = size.width
                            }
                        }
                        .pointerInput(Unit) {
                            // Passive initial-pass observer pauses auto-collapse on ANY touch inside the extended pill
                            // and restarts the full countdown timer once all pointers lift.
                            awaitPointerEventScope {
                                var wasTouching = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val anyPressed = event.changes.any { it.pressed }
                                    if (latestCanAutoCollapseNow) {
                                        if (anyPressed && !wasTouching) {
                                            wasTouching = true
                                            latestOnAutoCollapseInteraction(true)
                                        } else if (!anyPressed && wasTouching) {
                                            wasTouching = false
                                            latestOnAutoCollapseInteraction(false)
                                        }
                                    } else if (wasTouching && !anyPressed) {
                                        wasTouching = false
                                        latestOnAutoCollapseInteraction(false)
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
                            detectTapGestures(
                                onPress = {
                                    val p = latestPrefs
                                    if (!latestHasActive && p.idleTapAction == IdleTapAction.NONE) return@detectTapGestures
                                    isPressed = true
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        isPressed = false
                                    }
                                },
                                onTap = {
                                    val p = latestPrefs
                                    val active = latestPrimary
                                    if (active == null) {
                                        if (p.idleTapAction == IdleTapAction.NONE) return@detectTapGestures
                                        performHaptic()
                                        petJumpTick = System.currentTimeMillis()
                                        when (p.idleTapAction) {
                                            IdleTapAction.OPEN_APP -> latestOnIdleTapOpenApp()
                                            IdleTapAction.QUICK_HUB -> latestOnToggleIdleHub(!latestIdleHubOpen)
                                            IdleTapAction.NONE -> Unit
                                        }
                                        return@detectTapGestures
                                    }
                                    val nowMs = android.os.SystemClock.uptimeMillis()
                                    val isDoubleTap = p.doubleTapOpensApp &&
                                        lastTapTimeMs > 0L &&
                                        (nowMs - lastTapTimeMs) <= doubleTapTimeoutMs
                                    if (isDoubleTap) {
                                        lastTapTimeMs = 0L
                                        petJumpTick = System.currentTimeMillis()
                                        performHaptic()
                                        latestOnDoubleTapOpenSource()
                                    } else {
                                        lastTapTimeMs = nowMs
                                        petJumpTick = System.currentTimeMillis()
                                        performHaptic()
                                        when (p.tapAction) {
                                            TapAction.EXPAND_COLLAPSE -> latestOnTapToggleExpand()
                                            TapAction.OPEN_APP -> latestCallbacks.onOpenSource(active)
                                            TapAction.TOGGLE_PLAYBACK -> {
                                                if (active is IslandActivity.MediaPlayback) {
                                                    latestCallbacks.onMediaTogglePlayPause()
                                                } else {
                                                    latestOnTapToggleExpand()
                                                }
                                            }
                                        }
                                    }
                                },
                                onLongPress = {
                                    val p = latestPrefs
                                    if (!latestHasActive && p.idleTapAction == IdleTapAction.NONE) return@detectTapGestures
                                    performHaptic(HapticFeedbackType.LongPress)
                                    when (p.longPressAction) {
                                        LongPressAction.CONTEXT_MENU -> latestOnLongPressContextMenu()
                                        LongPressAction.DISMISS_CURRENT -> latestOnSwipeDismiss()
                                        LongPressAction.SWITCH_ACTIVITY -> {
                                            lastSwitchDirection = 1
                                            latestOnSwipeSwitchActivity(1)
                                        }
                                    }
                                }
                            )
                        }
                        .pointerInput(swipeThresholdPx) {
                            val velocityTracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    val p = latestPrefs
                                    val expandedNow = latestIsExpanded
                                    val activeNow = latestHasActive
                                    val velocity = velocityTracker.calculateVelocity()
                                    if (p.dragRepositionEnabled && !expandedNow) {
                                        val dxDp = with(density) { dragOffsetX.toDp().value }
                                        val dyDp = with(density) { dragOffsetY.toDp().value }
                                        latestOnDragRepositionEnd(dxDp, dyDp)
                                    } else if (activeNow) {
                                        when (
                                            AnimationEngine.resolveGestureRelease(
                                                dragX = dragOffsetX,
                                                dragY = dragOffsetY,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                                distanceThresholdPx = swipeThresholdPx,
                                                allowHorizontal = p.swipeHorizontalEnabled,
                                                allowSwipeUp = p.swipeUpToDismissEnabled
                                            )
                                        ) {
                                            GestureReleaseAction.COLLAPSE_OR_DISMISS -> {
                                                performHaptic(HapticFeedbackType.LongPress)
                                                val currentActive = latestPrimary
                                                val isPersistentLive = currentActive is IslandActivity.CallStatus ||
                                                    currentActive is IslandActivity.MediaPlayback ||
                                                    currentActive is IslandActivity.LiveProgressActivity ||
                                                    (currentActive as? IslandActivity.TimerActivity)?.isRunning == true ||
                                                    (currentActive as? IslandActivity.StopwatchActivity)?.isRunning == true
                                                if (expandedNow) {
                                                    latestCallbacks.onCollapse()
                                                } else if (!isPersistentLive) {
                                                    latestOnSwipeDismiss()
                                                }
                                            }
                                            GestureReleaseAction.SWITCH_NEXT -> {
                                                lastSwitchDirection = 1
                                                performHaptic()
                                                latestOnSwipeSwitchActivity(1)
                                            }
                                            GestureReleaseAction.SWITCH_PREV -> {
                                                lastSwitchDirection = -1
                                                performHaptic()
                                                latestOnSwipeSwitchActivity(-1)
                                            }
                                            GestureReleaseAction.NONE -> Unit
                                        }
                                    }
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    val p = latestPrefs
                                    if (!latestHasActive && !p.dragRepositionEnabled) return@detectDragGestures
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    dragOffsetX += dragAmount.x
                                    dragOffsetY += dragAmount.y
                                }
                            )
                        }
                        .testTag("dynamic_island_surface")
                ) {
                    DarkGlassSurface(
                        shape = shape,
                        tokens = tokens,
                        cornerRadiusForGlow = targetCornerDp,
                        glowIntensity = prefs.glowIntensity,
                        showGlow = showGlow,
                        isDragHighlighted = isDragMode,
                        accentFlashProgress = notificationFlash.value,
                        reducedMotion = prefs.reducedMotion,
                        fxMode = prefs.fxMode,
                        speedMultiplier = prefs.animationSpeed,
                        rgbCircularBorderEnabled = prefs.rgbCircularBorderEnabled,
                        borderWidthPx = prefs.borderWidthPx,
                        customBorderColor = customBorderColor,
                        customBorderSecondaryColor = customBorderSecondary,
                        borderGradientEnabled = prefs.borderGradientEnabled
                    ) {
                        Box {
                            modeTransition.AnimatedContent(
                            contentAlignment = boxHorizontalAlignment,
                            transitionSpec = {
                                val expandStateChanged = initialState.first != targetState.first
                                if (expandStateChanged) {
                                    AnimationEngine.expandCollapseTransform(
                                        isExpanding = targetState.first,
                                        reducedMotion = prefs.reducedMotion,
                                        speedMultiplier = prefs.animationSpeed,
                                        dampingRatio = feel.damping,
                                        baseStiffness = feel.stiffness
                                    )
                                } else {
                                    AnimationEngine.activitySwitchTransform(
                                        direction = lastSwitchDirection,
                                        reducedMotion = prefs.reducedMotion,
                                        speedMultiplier = prefs.animationSpeed
                                    )
                                }
                            }
                        ) { (expanded, key, contextMenu) ->
                            when {
                                key == "drag_target" -> {
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth).height(FIXED_EXPANDED_HEIGHT_DP)) {
                                        DragDropTargetContent(
                                            isHovered = uiState.isDragHovered,
                                            tokens = tokens
                                        )
                                    }
                                }
                                key == "idle_hub" -> {
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth).height(FIXED_EXPANDED_HEIGHT_DP)) {
                                        IdleQuickHubContent(
                                            prefs = prefs,
                                            tokens = tokens,
                                            onCopyResult = { ans -> callbacks.onCopyText("Calc", ans) },
                                            onOpenApp = {
                                                latestOnToggleIdleHub(false)
                                                onIdleTapOpenApp()
                                            },
                                            onClose = { latestOnToggleIdleHub(false) },
                                            onLaunchAi = {
                                                latestOnToggleIdleHub(false)
                                                callbacks.onAiLaunchVoice()
                                            }
                                        )
                                        if (canAutoCollapseNow && prefs.showAutoTimeoutBar) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 24.dp, vertical = 4.dp)
                                                    .height(2.5.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(tokens.accentColor.copy(alpha = 0.16f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.5.dp)
                                                        .graphicsLayer {
                                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                                            scaleX = timeoutProgress.value.coerceIn(0f, 1f)
                                                            alpha = if (uiState.autoCollapsePaused) 0.45f else 1f
                                                        }
                                                        .clip(RoundedCornerShape(50))
                                                        .background(tokens.accentColor.copy(alpha = 0.85f))
                                                        .testTag("auto_timeout_progress_bar")
                                                )
                                            }
                                        }
                                    }
                                }
                                expanded && (primary != null || lastRenderedPrimary != null) -> {
                                    val renderedPrimary = primary ?: lastRenderedPrimary!!
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth).height(FIXED_EXPANDED_HEIGHT_DP)) {
                                        ExpandedIslandContent(
                                            primaryActivity = renderedPrimary,
                                            allActivities = uiState.activities.ifEmpty { listOf(renderedPrimary) },
                                            pinnedDrops = uiState.pinnedDrops,
                                            showContextMenu = contextMenu,
                                            prefs = prefs,
                                            tokens = tokens,
                                            callbacks = callbacks,
                                            redactSensitiveContent = redactSensitiveContent,
                                            accessibilityActionsAvailable = accessibilityActionsAvailable,
                                            onSwitchDirection = { dir ->
                                                lastSwitchDirection = dir
                                                performHaptic()
                                            },
                                            pinnedActivityIds = uiState.pinnedActivityIds
                                        )
                                        if (canAutoCollapseNow && prefs.showAutoTimeoutBar) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 24.dp, vertical = 4.dp)
                                                    .height(2.5.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(tokens.accentColor.copy(alpha = 0.16f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.5.dp)
                                                        .graphicsLayer {
                                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                                            scaleX = timeoutProgress.value.coerceIn(0f, 1f)
                                                            alpha = if (uiState.autoCollapsePaused) 0.45f else 1f
                                                        }
                                                        .clip(RoundedCornerShape(50))
                                                        .background(tokens.accentColor.copy(alpha = 0.85f))
                                                        .testTag("auto_timeout_progress_bar")
                                                )
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    val isCurrentlyCompact = !modeTransition.currentState.first && !modeTransition.targetState.first
                                    val compactProgress: Float? = if (!isCurrentlyCompact) null else when (primary) {
                                        is IslandActivity.MediaPlayback -> if (primary.durationMs > 0L) {
                                            (primary.positionMs.toFloat() / primary.durationMs.toFloat()).coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.TimerActivity -> if (primary.totalDurationMs > 0L) {
                                            (primary.remainingMs.toFloat() / primary.totalDurationMs.toFloat()).coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.LiveProgressActivity -> if (!primary.isIndeterminate) {
                                            primary.progress.coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.BatteryStatus -> if (primary.isCharging) {
                                            (primary.percentage / 100f).coerceIn(0f, 1f)
                                        } else null
                                        else -> null
                                    }
                                    val compactProgressActive = when (primary) {
                                        is IslandActivity.MediaPlayback -> primary.isPlaying
                                        is IslandActivity.TimerActivity -> primary.isRunning
                                        is IslandActivity.BatteryStatus -> primary.isCharging
                                        is IslandActivity.LiveProgressActivity -> true
                                        else -> false
                                    }
                                    val hasBottomRail = compactProgress != null
                                    Box(modifier = Modifier.widthIn(min = minCompactWidth, max = maxCompactWidth)) {
                                        BatchedPixelMatrixCanvas(
                                            accentColor = tokens.accentColor,
                                            isIdleCollar = primary == null,
                                            petStyle = prefs.notchPetStyle,
                                            isPetWearingHeadphones = (primary as? IslandActivity.MediaPlayback)?.isPlaying == true,
                                            isPetSleeping = (primary as? IslandActivity.RingerStatus)?.mode == RingerModeState.SILENT,
                                            petJumpTick = petJumpTick,
                                            isRinging = (primary as? IslandActivity.CallStatus)?.isOngoing == false,
                                            isActiveAudio = (primary as? IslandActivity.MediaPlayback)?.isPlaying == true ||
                                                primary is IslandActivity.CallStatus ||
                                                (primary as? IslandActivity.BatteryStatus)?.isCharging == true ||
                                                primary is IslandActivity.LiveProgressActivity,
                                            pixelMatrixEnabled = prefs.pixelMatrixEnabled,
                                            reducedMotion = prefs.reducedMotion,
                                            speedMultiplier = prefs.animationSpeed,
                                            transferFraction = (primary as? IslandActivity.LiveProgressActivity)
                                                ?.takeIf { !it.isIndeterminate }?.progress,
                                            cutoutExclusionWidthDp = cutoutNoGoWidthDp,
                                            hasBottomProgressRail = hasBottomRail,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        CompactWingProgressRail(
                                            progress = compactProgress,
                                            accentColor = tokens.accentColor,
                                            cutoutExclusionWidthDp = cutoutNoGoWidthDp,
                                            isActive = compactProgressActive,
                                            reducedMotion = prefs.reducedMotion,
                                            progressKey = primary?.id,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        CompactIslandContent(
                                            primaryActivity = primary,
                                            secondaryActivity = secondary,
                                            prefs = prefs,
                                            tokens = tokens,
                                            showInlineSecondaryBadge = !prefs.enableSplitBubble,
                                            redactSensitiveContent = redactSensitiveContent,
                                            privacyDots = uiState.privacyDots,
                                            activityCount = uiState.activities.size,
                                            cutoutNoGoWidthDp = cutoutNoGoWidthDp,
                                            hasPixelFlow = prefs.pixelMatrixEnabled,
                                            hasBottomProgressRail = hasBottomRail
                                        )
                                    }
                                }
                            }
                            }
                            com.example.dynamicisland.studio.StudioEffectOverlay(
                                activeQueue = studioActiveQueue,
                                accentColor = tokens.accentColor,
                                reducedMotion = prefs.reducedMotion,
                                cutoutExclusionWidthDp = if (!isExpanded) cutoutNoGoWidthDp else 0f,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                }

                // Detached live activity mini app-icon pill (dead-center vertically & locked tightly beside the main pill)
                val miniPillOnLeft = showDetachedBubble
                val miniCenterYPx = ((compactHeightPx - minTouchPx.coerceAtLeast(miniVisualPx)) / 2f).roundToInt()
                val bubbleCenterYPx = ((compactHeightPx - minTouchPx.coerceAtLeast(bubbleWidthPx)) / 2f).roundToInt()
                val miniTouchPadHalfPx = ((minTouchPx - miniVisualPx).coerceAtLeast(0) / 2f).roundToInt()
                val bubbleTouchPadHalfPx = ((minTouchPx - bubbleWidthPx).coerceAtLeast(0) / 2f).roundToInt()
                Box(
                    modifier = Modifier
                        .align(boxHorizontalAlignment)
                        .offset {
                            val xPx = when (prefs.pillAlignment) {
                                PillAlignment.CENTER -> {
                                    val sideOffset = (safeAnchorCompactWidthPx / 2f + miniGapPx + miniVisualPx / 2f).roundToInt()
                                    if (miniPillOnLeft) -sideOffset else sideOffset
                                }
                                PillAlignment.START -> {
                                    val extraBubble = if (showDetachedBubble) bubbleWidthPx + bubbleGapPx else 0
                                    safeAnchorCompactWidthPx + miniGapPx + extraBubble - miniTouchPadHalfPx
                                }
                                PillAlignment.END -> {
                                    val extraBubble = if (showDetachedBubble) bubbleWidthPx + bubbleGapPx else 0
                                    -(safeAnchorCompactWidthPx + miniGapPx + extraBubble - miniTouchPadHalfPx)
                                }
                            }
                            IntOffset(x = xPx, y = miniCenterYPx)
                        }
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showLiveAppMiniPill && !modeTransition.currentState.first && safeAnchorCompactWidthPx > 0,
                        enter = AnimationEngine.stackedPeekEnter(prefs.reducedMotion, prefs.animationSpeed),
                        exit = AnimationEngine.stackedPeekExit(prefs.reducedMotion, prefs.animationSpeed)
                    ) {
                        primary?.let { act ->
                            LiveAppIconMiniPill(
                                activity = act,
                                prefs = prefs,
                                baseTokens = tokens,
                                onClick = {
                                    performHaptic()
                                    onTapToggleExpand()
                                }
                            )
                        }
                    }
                }

                // Detached twin-pill circular secondary bubble (dead-center vertically & locked beside the main pill)
                Box(
                    modifier = Modifier
                        .align(boxHorizontalAlignment)
                        .offset {
                            val xPx = when (prefs.pillAlignment) {
                                PillAlignment.CENTER -> (safeAnchorCompactWidthPx / 2f + bubbleGapPx + bubbleWidthPx / 2f).roundToInt()
                                PillAlignment.START -> safeAnchorCompactWidthPx + bubbleGapPx - bubbleTouchPadHalfPx
                                PillAlignment.END -> -(safeAnchorCompactWidthPx + bubbleGapPx - bubbleTouchPadHalfPx)
                            }
                            IntOffset(x = xPx, y = bubbleCenterYPx)
                        }
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDetachedBubble && !modeTransition.currentState.first && safeAnchorCompactWidthPx > 0,
                        enter = AnimationEngine.stackedPeekEnter(prefs.reducedMotion, prefs.animationSpeed),
                        exit = AnimationEngine.stackedPeekExit(prefs.reducedMotion, prefs.animationSpeed)
                    ) {
                        secondary?.let { sec ->
                            SecondaryActivityBubble(
                                activity = sec,
                                prefs = prefs,
                                baseTokens = tokens,
                                onClick = {
                                    performHaptic()
                                    lastSwitchDirection = 1
                                    callbacks.onSelectActivity(sec.id)
                                    onTapToggleExpand()
                                }
                            )
                        }
                    }
                }
            }

            // Stacked live-activity depth peek beneath expanded card
            AnimatedVisibility(
                visible = isExpanded && !isDragMode && uiState.hasMultipleActivities,
                enter = AnimationEngine.stackedPeekEnter(prefs.reducedMotion, prefs.animationSpeed),
                exit = AnimationEngine.stackedPeekExit(prefs.reducedMotion, prefs.animationSpeed)
            ) {
                StackedGlassPeek(
                    cornerRadius = (prefs.cornerRadiusDp - 6f).coerceAtLeast(14f).dp,
                    isLightGlass = false,
                    accentColor = tokens.accentColor,
                    modifier = Modifier
                        .widthIn(max = expandedWidth)
                        .testTag("stacked_glass_peek")
                )
            }
        }
    }
}
