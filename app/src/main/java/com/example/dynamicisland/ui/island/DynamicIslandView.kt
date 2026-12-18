package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    val primary = uiState.primaryActivity
    val secondary = uiState.secondaryActivity
    val isDragMode = uiState.isDragTargetActive && prefs.enableSmartDrop
    val isExpanded = isDragMode || (uiState.displayState == IslandDisplayState.EXPANDED && primary != null)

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

    val dropletScale by animateFloatAsState(
        targetValue = when {
            uiState.isDragHovered -> 1.03f
            isPressed && !prefs.reducedMotion -> 0.965f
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

    fun performHaptic(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (prefs.hapticFeedback) {
            haptics.performHapticFeedback(type)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxExpandedWidth = (maxWidth - 20.dp).coerceAtMost(420.dp)
        val widthModifier = if (isExpanded) {
            Modifier
                .widthIn(min = 260.dp, max = maxExpandedWidth)
                .fillMaxWidth(0.94f)
        } else {
            val maxCompact = if (showDetachedBubble) {
                (maxWidth - 88.dp).coerceAtMost(240.dp)
            } else {
                (maxWidth - 36.dp).coerceAtMost(290.dp)
            }
            Modifier.widthIn(
                min = prefs.compactWidthDp.coerceIn(104f, 220f).dp,
                max = maxCompact.coerceAtLeast(120.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (dragOffsetX * 0.25f).roundToInt(),
                        y = (dragOffsetY.coerceAtMost(14f) * 0.35f).roundToInt()
                    )
                }
                .graphicsLayer {
                    scaleX = dropletScale
                    scaleY = dropletScale
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .then(widthModifier)
                        .animateContentSize(
                            animationSpec = AnimationEngine.intSizeMorphSpec(
                                reducedMotion = prefs.reducedMotion,
                                speedMultiplier = prefs.animationSpeed
                            )
                        )
                        .pointerInput(uiState.displayState, primary?.id, prefs.tapAction, prefs.longPressAction) {
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    tryAwaitRelease()
                                    isPressed = false
                                },
                                onTap = {
                                    if (primary == null) return@detectTapGestures
                                    performHaptic()
                                    when (prefs.tapAction) {
                                        TapAction.EXPAND_COLLAPSE -> onTapToggleExpand()
                                        TapAction.OPEN_APP -> callbacks.onOpenSource(primary)
                                        TapAction.TOGGLE_PLAYBACK -> {
                                            if (primary is IslandActivity.MediaPlayback) {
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
                            primary?.id,
                            prefs.swipeHorizontalEnabled,
                            prefs.swipeUpToDismissEnabled,
                            prefs.gestureSensitivity
                        ) {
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
                            targetState = Triple(isExpanded, if (isDragMode) "drag_target" else primary?.id, uiState.showContextMenu),
                            transitionSpec = {
                                AnimationEngine.activitySwitchTransform(
                                    direction = lastSwitchDirection,
                                    reducedMotion = prefs.reducedMotion,
                                    speedMultiplier = prefs.animationSpeed
                                )
                            },
                            label = "island_mode_transition"
                        ) { (expanded, key, contextMenu) ->
                            when {
                                key == "drag_target" -> {
                                    DragDropTargetContent(
                                        isHovered = uiState.isDragHovered,
                                        tokens = tokens
                                    )
                                }
                                expanded && primary != null -> {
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
                                else -> {
                                    CompactIslandContent(
                                        primaryActivity = primary,
                                        secondaryActivity = secondary,
                                        prefs = prefs,
                                        tokens = tokens,
                                        showInlineSecondaryBadge = !prefs.enableSplitBubble,
                                        redactSensitiveContent = redactSensitiveContent
                                    )
                                }
                            }
                        }
                    }
                }

                // Detached iOS twin-pill circular secondary bubble
                AnimatedVisibility(
                    visible = showDetachedBubble,
                    enter = fadeIn() + scaleIn(initialScale = 0.6f),
                    exit = fadeOut() + scaleOut(targetScale = 0.6f)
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

            // iOS 27 / OriginOS 6 stacked live-activity depth peek beneath expanded card
            if (isExpanded && !isDragMode && uiState.hasMultipleActivities) {
                StackedGlassPeek(
                    cornerRadius = (prefs.cornerRadiusDp - 6f).coerceAtLeast(14f).dp,
                    isLightGlass = tokens.isLightGlass,
                    accentColor = tokens.accentColor,
                    modifier = Modifier
                        .widthIn(max = maxExpandedWidth)
                        .testTag("stacked_glass_peek")
                )
            }
        }
    }
}
