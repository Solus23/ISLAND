package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    modifier: Modifier = Modifier
) {
    if (uiState.displayState == IslandDisplayState.HIDDEN) return

    val haptics = LocalHapticFeedback.current
    val primary = uiState.primaryActivity
    val isExpanded = uiState.displayState == IslandDisplayState.EXPANDED && primary != null
    val accentColor = LiquidGlassEngine.resolveAccentColor(primary, prefs)
    val isTrueAmoled = LiquidGlassEngine.shouldUseTrueAmoledSurface(uiState.displayState, prefs)
    val surfaceAlpha = LiquidGlassEngine.resolveSurfaceAlpha(uiState.displayState, prefs)
    val showGlow = LiquidGlassEngine.shouldShowGlow(uiState.displayState, primary, prefs)

    val shape = AdaptiveIslandShape(
        isExpanded = isExpanded,
        expandedCornerRadius = prefs.cornerRadiusDp.dp,
        compactCornerRadius = (prefs.compactHeightDp / 2f).dp,
        reducedMotion = prefs.reducedMotion,
        speedMultiplier = prefs.animationSpeed
    )

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var lastSwitchDirection by remember { mutableIntStateOf(1) }

    val swipeThresholdPx = (72f / prefs.gestureSensitivity.coerceIn(0.5f, 2.0f))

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
            Modifier.widthIn(min = 260.dp, max = maxExpandedWidth).fillMaxWidth(0.94f)
        } else {
            Modifier.widthIn(
                min = prefs.compactWidthDp.coerceIn(104f, 240f).dp,
                max = (maxWidth - 36.dp).coerceAtMost(290.dp)
            )
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (dragOffsetX * 0.25f).roundToInt(),
                        y = (dragOffsetY.coerceAtMost(12f) * 0.35f).roundToInt()
                    )
                }
                .then(widthModifier)
                .animateContentSize(
                    animationSpec = AnimationEngine.intSizeMorphSpec(
                        reducedMotion = prefs.reducedMotion,
                        speedMultiplier = prefs.animationSpeed
                    )
                )
                .pointerInput(uiState.displayState, primary?.id, prefs.tapAction, prefs.longPressAction) {
                    detectTapGestures(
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
                isTrueAmoled = isTrueAmoled,
                surfaceAlpha = surfaceAlpha,
                accentColor = accentColor,
                glowIntensity = prefs.glowIntensity,
                showGlow = showGlow
            ) {
                AnimatedContent(
                    targetState = Triple(isExpanded, primary?.id, uiState.showContextMenu),
                    transitionSpec = {
                        AnimationEngine.activitySwitchTransform(
                            direction = lastSwitchDirection,
                            reducedMotion = prefs.reducedMotion,
                            speedMultiplier = prefs.animationSpeed
                        )
                    },
                    label = "island_mode_transition"
                ) { (expanded, _, contextMenu) ->
                    if (expanded && primary != null) {
                        ExpandedIslandContent(
                            primaryActivity = primary,
                            allActivities = uiState.activities,
                            showContextMenu = contextMenu,
                            prefs = prefs,
                            accentColor = accentColor,
                            callbacks = callbacks
                        )
                    } else {
                        CompactIslandContent(
                            primaryActivity = primary,
                            secondaryActivity = uiState.secondaryActivity,
                            prefs = prefs,
                            accentColor = accentColor
                        )
                    }
                }
            }
        }
    }
}
