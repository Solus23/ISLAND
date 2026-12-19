package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.TapAction
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.glass.AdaptiveIslandShape
import com.example.dynamicisland.ui.glass.DarkGlassSurface
import com.example.dynamicisland.ui.glass.StackedGlassPeek
import kotlin.math.abs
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
    systemDarkTheme: Boolean = isSystemInDarkTheme(),
    redactSensitiveContent: Boolean = false,
    accessibilityActionsAvailable: Boolean = false
) {
    if (uiState.displayState == IslandDisplayState.HIDDEN && !uiState.isDragTargetActive) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primary = uiState.primaryActivity
    val secondary = uiState.secondaryActivity
    val hasActiveActivity = primary != null
    val isDragMode = uiState.isDragTargetActive && prefs.enableSmartDrop
    val isExpanded = isDragMode || (uiState.displayState == IslandDisplayState.EXPANDED && hasActiveActivity)

    val effectiveState = if (isDragMode) IslandDisplayState.EXPANDED else uiState.displayState
    val tokens = LiquidGlassEngine.resolveTokens(
        displayState = effectiveState,
        activity = primary,
        prefs = prefs,
        systemDarkTheme = systemDarkTheme
    )
    val showGlow = isDragMode || LiquidGlassEngine.shouldShowGlow(uiState.displayState, primary, prefs)

    val targetCornerDp = if (isExpanded) prefs.cornerRadiusDp.dp else (prefs.compactHeightDp / 2f).dp
    val shape = AdaptiveIslandShape(
        isExpanded = isExpanded,
        expandedCornerRadius = prefs.cornerRadiusDp.dp,
        compactCornerRadius = (prefs.compactHeightDp / 2f).dp,
        reducedMotion = prefs.reducedMotion,
        speedMultiplier = prefs.animationSpeed
    )

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }
    var lastSwitchDirection by remember { mutableIntStateOf(1) }
    var pillWidthPx by remember { mutableIntStateOf(0) }

    // Idle pill stays completely inert on tap (no press-bounce or haptic pulse)
    val dropletScale by animateFloatAsState(
        targetValue = when {
            uiState.isDragHovered -> 1.03f
            isPressed && hasActiveActivity && !prefs.reducedMotion -> 0.965f
            else -> 1f
        },
        animationSpec = AnimationEngine.iosSpring(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = 0.78f,
            baseStiffness = 520f
        ),
        label = "droplet_press_scale"
    )

    val swipeThresholdPx = (72f / prefs.gestureSensitivity.coerceIn(0.5f, 2.0f))
    val showDetachedBubble = !isExpanded && prefs.enableSplitBubble && secondary != null
    val bubbleSizeDp = prefs.compactHeightDp.coerceIn(32f, 44f).dp
    val bubbleGapPx = with(density) { 8.dp.roundToPx() }
    val bubbleWidthPx = with(density) { bubbleSizeDp.roundToPx() }

    fun performHaptic(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (prefs.hapticFeedback) {
            haptics.performHapticFeedback(type)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxExpandedWidth = (maxWidth - 20.dp).coerceIn(120.dp, 420.dp)
        val minExpandedWidth = 260.dp.coerceAtMost(maxExpandedWidth)
        val expandedWidth = (maxWidth * 0.94f).coerceIn(minExpandedWidth, maxExpandedWidth)
        val maxCompactWidth = if (showDetachedBubble) {
            (maxWidth - 108.dp).coerceAtMost(240.dp)
        } else {
            (maxWidth - 36.dp).coerceAtMost(290.dp)
        }.coerceAtLeast(120.dp)
        val minCompactWidth = prefs.compactWidthDp.coerceIn(104f, 220f).dp.coerceAtMost(maxCompactWidth)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    IntOffset(
                        x = if (hasActiveActivity) (dragOffsetX * 0.25f).roundToInt() else 0,
                        y = if (hasActiveActivity) (dragOffsetY.coerceAtMost(14f) * 0.35f).roundToInt() else 0
                    )
                }
                .graphicsLayer {
                    scaleX = dropletScale
                    scaleY = dropletScale
                }
        ) {
            // Overlay the detached secondary bubble outside the main pill's layout flow
            // so expanding/collapsing never shifts the pill off the camera cutout center.
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .onSizeChanged { pillWidthPx = it.width }
                        .pointerInput(hasActiveActivity, uiState.displayState, primary?.id, prefs.tapAction, prefs.longPressAction) {
                            if (!hasActiveActivity) return@pointerInput
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = {
                                    val active = primary ?: return@detectTapGestures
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
                                },
                                onLongPress = {
                                    if (primary == null) return@detectTapGestures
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
                            primary?.id,
                            prefs.swipeHorizontalEnabled,
                            prefs.swipeUpToDismissEnabled,
                            prefs.gestureSensitivity
                        ) {
                            if (!hasActiveActivity) return@pointerInput
                            detectDragGestures(
                                onDragEnd = {
                                    when {
                                        prefs.swipeUpToDismissEnabled && dragOffsetY < -swipeThresholdPx && primary != null -> {
                                            performHaptic(HapticFeedbackType.LongPress)
                                            onSwipeDismiss()
                                        }
                                        prefs.swipeHorizontalEnabled && abs(dragOffsetX) > swipeThresholdPx -> {
                                            val dir = if (dragOffsetX < 0) 1 else -1
                                            lastSwitchDirection = dir
                                            performHaptic()
                                            onSwipeSwitchActivity(dir)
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
                        isDragHighlighted = isDragMode
                    ) {
                        AnimatedContent(
                            targetState = Triple(
                                isExpanded,
                                if (isDragMode) "drag_target" else primary?.id,
                                uiState.showContextMenu
                            ),
                            contentAlignment = Alignment.TopCenter,
                            transitionSpec = {
                                val expandStateChanged = initialState.first != targetState.first
                                if (expandStateChanged) {
                                    AnimationEngine.expandCollapseTransform(
                                        isExpanding = targetState.first,
                                        reducedMotion = prefs.reducedMotion,
                                        speedMultiplier = prefs.animationSpeed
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

                // Detached iOS twin-pill circular secondary bubble positioned beside the centered pill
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

            // Smoothly animated stacked live-activity depth peek beneath expanded card
            AnimatedVisibility(
                visible = isExpanded && !isDragMode && uiState.hasMultipleActivities,
                enter = AnimationEngine.stackedPeekEnter(prefs.reducedMotion, prefs.animationSpeed),
                exit = AnimationEngine.stackedPeekExit(prefs.reducedMotion, prefs.animationSpeed)
            ) {
                StackedGlassPeek(
                    cornerRadius = (prefs.cornerRadiusDp - 6f).coerceAtLeast(14f).dp,
                    isLightGlass = tokens.isLightGlass,
                    accentColor = tokens.accentColor,
                    modifier = Modifier
                        .widthIn(max = expandedWidth)
                        .testTag("stacked_glass_peek")
                )
            }
        }
    }
}
