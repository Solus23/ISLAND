package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
    onIdleTapOpenApp: () -> Unit = {}
) {
    if (uiState.displayState == IslandDisplayState.HIDDEN && !uiState.isDragTargetActive) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primary = uiState.primaryActivity
    val secondary = uiState.secondaryActivity
    val hasActiveActivity = primary != null
    val isDragMode = uiState.isDragTargetActive && prefs.enableSmartDrop
    var idleHubOpen by remember { mutableStateOf(false) }
    LaunchedEffect(hasActiveActivity, prefs.idleTapAction) {
        if (hasActiveActivity || prefs.idleTapAction != IdleTapAction.QUICK_HUB) {
            idleHubOpen = false
        }
    }
    val isExpanded = isDragMode || idleHubOpen || (uiState.displayState == IslandDisplayState.EXPANDED && hasActiveActivity)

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
        speedMultiplier = prefs.animationSpeed
    )
    val shape = if (prefs.idleStyle == IslandIdleStyle.CAMERA_ATTACHED) {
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
    var pillWidthPx by remember { mutableIntStateOf(0) }
    var petJumpTick by remember { mutableLongStateOf(0L) }

    // Discrete one-shot impulse animatables (never run continuously when idle).
    val notificationStretchX = remember { Animatable(1f) }
    val notificationFlash = remember { Animatable(0f) }
    val chargingPulse = remember { Animatable(1f) }
    val anticipationScaleX = remember { Animatable(1f) }
    var previousPrimaryId by remember { mutableStateOf<String?>(null) }
    var previousExpanded by remember { mutableStateOf(isExpanded) }

    LaunchedEffect(isExpanded, prefs.expandedAutoCollapseSec, primary?.id) {
        val delaySec = prefs.expandedAutoCollapseSec
        if (isExpanded && !isDragMode && delaySec > 0) {
            delay(delaySec * 1000L)
            if (idleHubOpen) {
                idleHubOpen = false
            } else {
                callbacks.onCollapse()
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

    LaunchedEffect(isExpanded) {
        if (isExpanded && !previousExpanded && !prefs.reducedMotion) {
            // Brief horizontal anticipation impulse before main container stretches.
            anticipationScaleX.snapTo(0.965f)
            anticipationScaleX.animateTo(
                targetValue = 1f,
                animationSpec = AnimationEngine.iosSpring(
                    reducedMotion = false,
                    speedMultiplier = prefs.animationSpeed,
                    dampingRatio = feel.damping,
                    baseStiffness = feel.stiffness + 70f
                )
            )
        }
        previousExpanded = isExpanded
    }

    val idleInteractive = prefs.idleTapAction != IdleTapAction.NONE
    val pressScale by animateFloatAsState(
        targetValue = when {
            uiState.isDragHovered -> 1.03f
            isPressed && (hasActiveActivity || idleInteractive) && !prefs.reducedMotion -> 0.97f
            else -> 1f
        },
        animationSpec = AnimationEngine.iosSpring(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = feel.damping,
            baseStiffness = feel.stiffness + 90f
        ),
        label = "pill_press_scale"
    )

    val swipeThresholdPx = with(density) { (58f / prefs.gestureSensitivity.coerceIn(0.5f, 2.0f)).dp.toPx() }
    val showDetachedBubble = !isExpanded && prefs.enableSplitBubble && secondary != null
    val bubbleSizeDp = prefs.compactHeightDp.coerceIn(32f, 44f).dp
    val bubbleGapPx = with(density) { 8.dp.roundToPx() }
    val bubbleWidthPx = with(density) { bubbleSizeDp.roundToPx() }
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
    val expandedTopOffsetPx = with(density) {
        (if (isExpanded) prefs.expandedTopOffsetDp.coerceIn(0f, 36f) else 0f).dp.roundToPx()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = boxHorizontalAlignment
    ) {
        val maxExpandedWidth = (maxWidth - 16.dp).coerceIn(120.dp, 420.dp)
        val minExpandedWidth = 220.dp.coerceAtMost(maxExpandedWidth)
        val widthFraction = (prefs.expandedWidthPercent.coerceIn(70f, 98f) / 100f)
        val expandedWidth = (maxWidth * widthFraction).coerceIn(minExpandedWidth, maxExpandedWidth)
        val maxCompactWidth = if (showDetachedBubble) {
            (maxWidth - 108.dp).coerceAtMost(240.dp)
        } else {
            (maxWidth - 36.dp).coerceAtMost(290.dp)
        }.coerceAtLeast(120.dp)
        val minCompactWidth = prefs.compactWidthDp.coerceIn(104f, 220f).dp.coerceAtMost(maxCompactWidth)

        Column(
            horizontalAlignment = columnHorizontalAlignment,
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    IntOffset(
                        x = if (prefs.dragRepositionEnabled && !isExpanded) {
                            dragOffsetX.roundToInt()
                        } else if (hasActiveActivity) {
                            (dragOffsetX * 0.25f).roundToInt()
                        } else 0,
                        y = expandedTopOffsetPx + if (prefs.dragRepositionEnabled && !isExpanded) {
                            dragOffsetY.roundToInt()
                        } else if (hasActiveActivity) {
                            (dragOffsetY.coerceAtMost(14f) * 0.35f).roundToInt()
                        } else 0
                    )
                }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    scaleX = pressScale * anticipationScaleX.value * notificationStretchX.value * chargingPulse.value
                    scaleY = pressScale * chargingPulse.value
                }
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = boxHorizontalAlignment
            ) {
                Box(
                    modifier = Modifier
                        .onSizeChanged { pillWidthPx = it.width }
                        .pointerInput(
                            hasActiveActivity,
                            uiState.displayState,
                            primary?.id,
                            prefs.tapAction,
                            prefs.idleTapAction,
                            prefs.doubleTapOpensApp,
                            prefs.longPressAction
                        ) {
                            if (!hasActiveActivity && prefs.idleTapAction == IdleTapAction.NONE) return@pointerInput
                            val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = {
                                    if (!hasActiveActivity) {
                                        performHaptic()
                                        petJumpTick = System.currentTimeMillis()
                                        when (prefs.idleTapAction) {
                                            IdleTapAction.OPEN_APP -> onIdleTapOpenApp()
                                            IdleTapAction.QUICK_HUB -> idleHubOpen = !idleHubOpen
                                            IdleTapAction.NONE -> Unit
                                        }
                                        return@detectTapGestures
                                    }
                                    val nowMs = android.os.SystemClock.uptimeMillis()
                                    val isDoubleTap = prefs.doubleTapOpensApp &&
                                        lastTapTimeMs > 0L &&
                                        (nowMs - lastTapTimeMs) <= doubleTapTimeoutMs
                                    if (isDoubleTap) {
                                        lastTapTimeMs = 0L
                                        petJumpTick = System.currentTimeMillis()
                                        performHaptic()
                                        onDoubleTapOpenSource()
                                    } else {
                                        lastTapTimeMs = nowMs
                                        petJumpTick = System.currentTimeMillis()
                                        val active = primary
                                        performHaptic()
                                        when (prefs.tapAction) {
                                            TapAction.EXPAND_COLLAPSE -> onTapToggleExpand()
                                            TapAction.OPEN_APP -> callbacks.onOpenSource(active)
                                            TapAction.TOGGLE_PLAYBACK -> {
                                                if (active is IslandActivity.MediaPlayback) {
                                                    callbacks.onMediaTogglePlayPause()
                                                } else {
                                                    onTapToggleExpand()
                                                }
                                            }
                                        }
                                    }
                                },
                                onLongPress = {
                                    performHaptic(HapticFeedbackType.LongPress)
                                    when (prefs.longPressAction) {
                                        LongPressAction.CONTEXT_MENU -> onLongPressContextMenu()
                                        LongPressAction.DISMISS_CURRENT -> onSwipeDismiss()
                                        LongPressAction.SWITCH_ACTIVITY -> {
                                            lastSwitchDirection = 1
                                            onSwipeSwitchActivity(1)
                                        }
                                    }
                                }
                            )
                        }
                        .pointerInput(
                            hasActiveActivity,
                            isExpanded,
                            primary?.id,
                            prefs.swipeHorizontalEnabled,
                            prefs.swipeUpToDismissEnabled,
                            prefs.dragRepositionEnabled,
                            prefs.gestureSensitivity
                        ) {
                            if (!hasActiveActivity && !prefs.dragRepositionEnabled) return@pointerInput
                            val velocityTracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = { velocityTracker.resetTracking() },
                                onDragEnd = {
                                    val velocity = velocityTracker.calculateVelocity()
                                    if (prefs.dragRepositionEnabled && !isExpanded) {
                                        val dxDp = with(density) { dragOffsetX.toDp().value }
                                        val dyDp = with(density) { dragOffsetY.toDp().value }
                                        onDragRepositionEnd(dxDp, dyDp)
                                    } else if (hasActiveActivity) {
                                        when (
                                            AnimationEngine.resolveGestureRelease(
                                                dragX = dragOffsetX,
                                                dragY = dragOffsetY,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                                distanceThresholdPx = swipeThresholdPx,
                                                allowHorizontal = prefs.swipeHorizontalEnabled,
                                                allowSwipeUp = prefs.swipeUpToDismissEnabled
                                            )
                                        ) {
                                            GestureReleaseAction.COLLAPSE_OR_DISMISS -> {
                                                performHaptic(HapticFeedbackType.LongPress)
                                                if (isExpanded) {
                                                    callbacks.onCollapse()
                                                } else {
                                                    onSwipeDismiss()
                                                }
                                            }
                                            GestureReleaseAction.SWITCH_NEXT -> {
                                                lastSwitchDirection = 1
                                                performHaptic()
                                                onSwipeSwitchActivity(1)
                                            }
                                            GestureReleaseAction.SWITCH_PREV -> {
                                                lastSwitchDirection = -1
                                                performHaptic()
                                                onSwipeSwitchActivity(-1)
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
                        rgbCircularBorderEnabled = prefs.rgbCircularBorderEnabled
                    ) {
                        AnimatedContent(
                            targetState = Triple(
                                isExpanded,
                                when {
                                    isDragMode -> "drag_target"
                                    idleHubOpen -> "idle_hub"
                                    else -> primary?.id
                                },
                                uiState.showContextMenu
                            ),
                            contentAlignment = Alignment.TopCenter,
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
                            },
                            label = "island_mode_transition"
                        ) { (expanded, key, contextMenu) ->
                            when {
                                key == "drag_target" -> {
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth)) {
                                        DragDropTargetContent(
                                            isHovered = uiState.isDragHovered,
                                            tokens = tokens
                                        )
                                    }
                                }
                                key == "idle_hub" -> {
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth)) {
                                        IdleQuickHubContent(
                                            prefs = prefs,
                                            tokens = tokens,
                                            onCopyResult = { ans -> callbacks.onCopyText("Calc", ans) },
                                            onOpenApp = {
                                                idleHubOpen = false
                                                onIdleTapOpenApp()
                                            },
                                            onClose = { idleHubOpen = false }
                                        )
                                    }
                                }
                                expanded && primary != null -> {
                                    Box(modifier = Modifier.widthIn(min = expandedWidth, max = expandedWidth)) {
                                        ExpandedIslandContent(
                                            primaryActivity = primary,
                                            allActivities = uiState.activities,
                                            pinnedDrops = uiState.pinnedDrops,
                                            showContextMenu = contextMenu,
                                            prefs = prefs,
                                            tokens = tokens,
                                            callbacks = callbacks,
                                            redactSensitiveContent = redactSensitiveContent,
                                            accessibilityActionsAvailable = accessibilityActionsAvailable
                                        )
                                    }
                                }
                                else -> {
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
                                                (primary as? IslandActivity.BatteryStatus)?.isCharging == true,
                                            pixelMatrixEnabled = prefs.pixelMatrixEnabled,
                                            reducedMotion = prefs.reducedMotion,
                                            speedMultiplier = prefs.animationSpeed,
                                            transferFraction = (primary as? IslandActivity.LiveProgressActivity)
                                                ?.takeIf { !it.isIndeterminate }?.progress,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        CompactIslandContent(
                                            primaryActivity = primary,
                                            secondaryActivity = secondary,
                                            prefs = prefs,
                                            tokens = tokens,
                                            showInlineSecondaryBadge = !prefs.enableSplitBubble,
                                            redactSensitiveContent = redactSensitiveContent,
                                            privacyDots = uiState.privacyDots
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detached twin-pill circular secondary bubble positioned beside the centered pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset {
                            IntOffset(
                                x = (pillWidthPx / 2f + bubbleGapPx + bubbleWidthPx / 2f).roundToInt(),
                                y = 0
                            )
                        }
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDetachedBubble && pillWidthPx > 0,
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
