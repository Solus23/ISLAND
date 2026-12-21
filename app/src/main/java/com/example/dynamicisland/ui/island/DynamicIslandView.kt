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
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import com.example.dynamicisland.engine.TransitionMath
import com.example.dynamicisland.ui.glass.AdaptiveIslandShape
import com.example.dynamicisland.ui.glass.CameraCollarToPillShape
import com.example.dynamicisland.ui.glass.DarkGlassSurface
import com.example.dynamicisland.ui.glass.StackedGlassPeek
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.LocalPillFontPack
import com.example.ui.theme.buildAppTypography
import com.example.ui.theme.displayFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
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
    cutoutCalibration: com.example.dynamicisland.utils.CutoutCalibration? = null,
    onDragExpansionCommit: ((Boolean) -> Unit)? = null,
    onDragExpansionActiveChange: ((Boolean) -> Unit)? = null,
    expansionProgressOverride: Float? = null
) {
    if (uiState.displayState == IslandDisplayState.HIDDEN && !uiState.isDragTargetActive) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primary = uiState.primaryActivity
    val compactPrimary = uiState.compactPrimaryActivity
    val compactSecondary = uiState.compactSecondaryActivity
    val notificationCount = uiState.notificationCount
    val hasActiveActivity = primary != null
    val isDragMode = uiState.isDragTargetActive && prefs.enableSmartDrop
    val idleHubOpen = uiState.isIdleHubOpen && !hasActiveActivity && prefs.idleTapAction == IdleTapAction.QUICK_HUB
    val rawExpanded = isDragMode || idleHubOpen || (uiState.displayState == IslandDisplayState.EXPANDED && hasActiveActivity)
    val isExpanded = rawExpanded && isVisualExpandAllowed

    val surfaceActivity = if (isExpanded) primary else compactPrimary
    val effectiveState = if (isDragMode || idleHubOpen) IslandDisplayState.EXPANDED else uiState.displayState
    val tokens = LiquidGlassEngine.resolveTokens(
        displayState = effectiveState,
        activity = surfaceActivity,
        prefs = prefs,
        systemDarkTheme = systemDarkTheme
    )
    val showGlow = isDragMode || idleHubOpen || LiquidGlassEngine.shouldShowGlow(uiState.displayState, surfaceActivity, prefs)

    val feel = prefs.animationFeel
    val expandedCornerDp = prefs.expandedCornerRadiusDp.coerceIn(16f, 40f).dp
    val targetCornerDp = if (isExpanded) expandedCornerDp else (prefs.compactHeightDp / 2f).dp
    val collarMorphProgress by animateFloatAsState(
        targetValue = if (isExpanded || compactPrimary != null) 1f else 0f,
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
    LaunchedEffect(primary, isExpanded) {
        if (primary != null) {
            lastRenderedPrimary = primary
        } else if (!isExpanded) {
            lastRenderedPrimary = null
        }
    }

    // Reset transient drag deltas when morphing between compact and expanded so taps never drift.
    LaunchedEffect(isExpanded) {
        dragOffsetX = 0f
        dragOffsetY = 0f
    }

    val latestPrimary by rememberUpdatedState(primary)
    val latestCompactPrimary by rememberUpdatedState(compactPrimary)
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
    val latestOnDragExpansionCommit by rememberUpdatedState(onDragExpansionCommit)
    val latestOnDragExpansionActiveChange by rememberUpdatedState(onDragExpansionActiveChange)
    val coroutineScope = rememberCoroutineScope()
    val transitionConfig = remember(prefs) { PillTransitionConfig.fromPreferences(prefs) }
    val expansionAnim = remember { Animatable(if (isExpanded) TransitionMath.FULL_TIMELINE_MAX else 0f) }
    var isDraggingExpansion by remember { mutableStateOf(false) }
    var isSnappingExpansion by remember { mutableStateOf(false) }
    var snapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var dragStartProgress by remember { mutableFloatStateOf(0f) }
    var dragLockedVertical by remember { mutableStateOf<Boolean?>(null) }

    // Synchronize the single source-of-truth expansion scalar (0f -> 1.25f on expand so shape finishes
    // at 1.0f and elements smoothly stagger from 75% to 125% with silky iOS-style damped spring).
    LaunchedEffect(isExpanded, isDraggingExpansion, isSnappingExpansion, expansionProgressOverride, prefs.singleSurfaceDurationMs, prefs.singleSurfaceSpeed, prefs.reducedMotion) {
        if (expansionProgressOverride != null || isDraggingExpansion || isSnappingExpansion) return@LaunchedEffect
        val target = if (isExpanded) TransitionMath.FULL_TIMELINE_MAX else 0f
        if (abs(expansionAnim.value - target) < 0.001f) return@LaunchedEffect
        if (prefs.reducedMotion) {
            expansionAnim.animateTo(targetValue = target, animationSpec = tween(durationMillis = 120))
        } else {
            val speed = (prefs.singleSurfaceSpeed * prefs.animationSpeed).coerceIn(0.6f, 1.8f)
            expansionAnim.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = if (isExpanded) 0.78f else 0.90f,
                    stiffness = (if (isExpanded) 380f else 460f) * speed
                )
            )
        }
    }
    val currentExpansionProgress = (expansionProgressOverride ?: expansionAnim.value).coerceIn(0f, TransitionMath.FULL_TIMELINE_MAX)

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

    LaunchedEffect(compactPrimary?.id, compactPrimary?.updatedAtMs) {
        val currentId = compactPrimary?.id
        if (currentId != null && currentId != previousPrimaryId) {
            if (compactPrimary is IslandActivity.NotificationAlert) {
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
            } else if (compactPrimary is IslandActivity.BatteryStatus && compactPrimary.isCharging && !prefs.reducedMotion && prefs.chargingPulseEnabled) {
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
    val showDetachedBubble = !isExpanded && prefs.enableSplitBubble && compactSecondary != null
    val showLiveAppMiniPill = !isExpanded && prefs.showLiveAppIconBadge && prefs.liveAppIconInMiniPill && compactPrimary != null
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
    val isSingleSurfaceSettling = (prefs.singleSurfaceRenderingEnabled || isDraggingExpansion || isSnappingExpansion) && (
        expansionAnim.isRunning || isDraggingExpansion || isSnappingExpansion || currentExpansionProgress > 0.005f
    )
    LaunchedEffect(
        prefs.singleSurfaceRenderingEnabled,
        isSingleSurfaceSettling,
        isDraggingExpansion,
        isSnappingExpansion,
        modeTransition.isRunning,
        modeTransition.currentState.first,
        modeTransition.targetState.first,
        rawExpanded,
        isExpanded
    ) {
        if (modeTransition.targetState.first || rawExpanded || isExpanded) {
            wasPreviouslyExpanded = true
        } else if (wasPreviouslyExpanded) {
            val settled = if (prefs.singleSurfaceRenderingEnabled || isDraggingExpansion || isSnappingExpansion) {
                !isSingleSurfaceSettling && !expansionAnim.isRunning && expansionAnim.value <= 0.005f
            } else {
                !modeTransition.isRunning && !modeTransition.currentState.first && !isDraggingExpansion && !isSnappingExpansion
            }
            if (settled) {
                wasPreviouslyExpanded = false
                latestOnCollapseSettled()
            }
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

    // Camera cutout safe zone removed per user request — full pill width available.
    val cutoutNoGoWidthDp = 0f

    BoxWithConstraints(
        modifier = modifier.then(containerWidthModifier),
        contentAlignment = boxHorizontalAlignment
    ) {
        val effectiveMaxWidth = overrideContainerWidthDp ?: maxWidth
        val maxExpandedWidth = (effectiveMaxWidth - 16.dp).coerceIn(120.dp, 420.dp)
        val minExpandedWidth = 220.dp.coerceAtMost(maxExpandedWidth)
        val widthFraction = (prefs.expandedWidthPercent.coerceIn(70f, 98f) / 100f)
        val expandedWidth = (effectiveMaxWidth * widthFraction).coerceIn(minExpandedWidth, maxExpandedWidth)

        // Sleek compact pill cap (no cutout safe zone blocking the middle)
        val hardCompactCapDp = (prefs.compactWidthDp.coerceIn(112f, 168f) + 38f).coerceIn(144f, 196f)
        val maxCompactWidth = hardCompactCapDp.dp.coerceAtMost((effectiveMaxWidth - 36.dp).coerceAtLeast(120.dp))
        val minCompactWidth = prefs.compactWidthDp.coerceIn(104f, 176f).dp.coerceAtMost(maxCompactWidth)
        val maxCompactWidthPx = with(density) { maxCompactWidth.roundToPx() }
        val minCompactWidthPx = with(density) { minCompactWidth.roundToPx() }
        val latestRawExpanded by rememberUpdatedState(rawExpanded)
        val latestSingleSurfaceActive by rememberUpdatedState(isSingleSurfaceSettling)
        val latestMaxCompactPx by rememberUpdatedState(maxCompactWidthPx)
        val latestTransitionRunning by rememberUpdatedState(modeTransition.isRunning)
        val latestTransitionWasExpanded by rememberUpdatedState(modeTransition.currentState.first)
        val fingerDragRangePx = with(density) { 156.dp.toPx() }
        val fingerVelocityThresholdPx = with(density) { 260.dp.toPx() }

        val safeAnchorCompactWidthPx = anchorCompactWidthPx.coerceIn(minCompactWidthPx, maxCompactWidthPx.coerceAtLeast(minCompactWidthPx))
        val compactAnchorDp = with(density) { safeAnchorCompactWidthPx.toDp() }.coerceIn(minCompactWidth, maxCompactWidth)
        val singleSurfaceMetrics = TransitionMath.computeSingleSurfaceMetrics(
            progress = currentExpansionProgress,
            compactWidthDp = compactAnchorDp.value,
            compactHeightDp = prefs.compactHeightDp.coerceAtLeast(32f),
            compactCornerRadiusDp = (prefs.compactHeightDp / 2f).coerceIn(14f, 28f),
            expandedWidthDp = expandedWidth.value,
            expandedHeightDp = FIXED_EXPANDED_HEIGHT_DP.value,
            expandedCornerRadiusDp = expandedCornerDp.value,
            compactElevationDp = 6f,
            expandedElevationDp = 14f,
            reducedMotion = prefs.reducedMotion
        )
        val useSingleSurface = (prefs.singleSurfaceRenderingEnabled || isDraggingExpansion || isSnappingExpansion || expansionProgressOverride != null) &&
            (isExpanded || rawExpanded || currentExpansionProgress > 0.002f || isDraggingExpansion || isSnappingExpansion || expansionProgressOverride != null)
        val activeShape = when {
            useSingleSurface -> RoundedCornerShape(singleSurfaceMetrics.cornerRadiusDp.dp)
            prefs.singleSurfaceRenderingEnabled -> RoundedCornerShape((prefs.compactHeightDp / 2f).coerceIn(14f, 28f).dp)
            else -> shape
        }

        Box(
            modifier = containerWidthModifier,
            contentAlignment = boxHorizontalAlignment
        ) {
            // ── LAYER 1: MAIN PILL (isolated container — single dedicated expand/collapse animation) ──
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
                            // Critical: never overwrite compact anchor width while expanding, collapsing, or dragging
                            if (!latestIsExpanded &&
                                !latestRawExpanded &&
                                !latestSingleSurfaceActive &&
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
                                        if (latestIsExpanded) {
                                            latestOnTapToggleExpand()
                                        } else {
                                            val compactActive = latestCompactPrimary
                                            if (compactActive == null) {
                                                // Only persisted notifications exist (compact pill retreated after 3s peek) — expand to browse them.
                                                latestOnTapToggleExpand()
                                            } else {
                                                when (p.tapAction) {
                                                    TapAction.EXPAND_COLLAPSE -> latestOnTapToggleExpand()
                                                    TapAction.OPEN_APP -> latestCallbacks.onOpenSource(compactActive)
                                                    TapAction.TOGGLE_PLAYBACK -> {
                                                        if (compactActive is IslandActivity.MediaPlayback) {
                                                            latestCallbacks.onMediaTogglePlayPause()
                                                        } else {
                                                            latestOnTapToggleExpand()
                                                        }
                                                    }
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
                        .pointerInput(swipeThresholdPx, fingerDragRangePx, prefs.fingerTrackingExpansionEnabled) {
                            val velocityTracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    snapJob?.cancel()
                                    snapJob = null
                                    isSnappingExpansion = false
                                    velocityTracker.resetTracking()
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                    dragLockedVertical = null
                                    dragStartProgress = if (expansionProgressOverride != null) expansionProgressOverride else expansionAnim.value
                                },
                                onDragEnd = {
                                    val p = latestPrefs
                                    val expandedNow = latestIsExpanded
                                    val activeNow = latestHasActive
                                    val wasDraggingExpansion = isDraggingExpansion
                                    val velocity = velocityTracker.calculateVelocity()
                                    if (p.dragRepositionEnabled && !expandedNow) {
                                        if (wasDraggingExpansion) {
                                            isDraggingExpansion = false
                                            latestOnDragExpansionActiveChange?.invoke(false)
                                        }
                                        val dxDp = with(density) { dragOffsetX.toDp().value }
                                        val dyDp = with(density) { dragOffsetY.toDp().value }
                                        latestOnDragRepositionEnd(dxDp, dyDp)
                                    } else if (wasDraggingExpansion && activeNow && p.fingerTrackingExpansionEnabled) {
                                        val releaseProgress = expansionAnim.value
                                        val shouldExpand = TransitionMath.resolveSnapTarget(
                                            progress = releaseProgress,
                                            velocityYPxPerSec = velocity.y,
                                            snapPoint = p.fingerTrackingSnapPoint,
                                            velocityThresholdPxPerSec = fingerVelocityThresholdPx
                                        )
                                        isDraggingExpansion = false
                                        isSnappingExpansion = true
                                        val target = if (shouldExpand) TransitionMath.FULL_TIMELINE_MAX else 0f
                                        val snapDuration = TransitionMath.effectiveDurationMs(
                                            baseDurationMs = p.singleSurfaceDurationMs,
                                            speedMultiplier = p.fingerTrackingSnapSpeed,
                                            reducedMotion = p.reducedMotion
                                        )
                                        if (shouldExpand != expandedNow) {
                                            performHaptic(HapticFeedbackType.TextHandleMove)
                                            val commit = latestOnDragExpansionCommit
                                            if (commit != null) {
                                                commit(shouldExpand)
                                            } else {
                                                latestOnTapToggleExpand()
                                            }
                                        }
                                        lateinit var launched: kotlinx.coroutines.Job
                                        launched = coroutineScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                                            try {
                                                expansionAnim.animateTo(
                                                    targetValue = target,
                                                    animationSpec = tween(
                                                        durationMillis = snapDuration,
                                                        easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                                                    )
                                                )
                                                if (snapJob === launched) {
                                                    isSnappingExpansion = false
                                                    snapJob = null
                                                    latestOnDragExpansionActiveChange?.invoke(false)
                                                    if (!shouldExpand) {
                                                        latestOnCollapseSettled()
                                                    }
                                                }
                                            } finally {
                                                if (snapJob === launched) {
                                                    isSnappingExpansion = false
                                                    snapJob = null
                                                    latestOnDragExpansionActiveChange?.invoke(false)
                                                }
                                            }
                                        }
                                        snapJob = launched
                                        launched.start()
                                    } else {
                                        if (wasDraggingExpansion) {
                                            isDraggingExpansion = false
                                            latestOnDragExpansionActiveChange?.invoke(false)
                                        }
                                        if (activeNow) {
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
                                    }
                                    isDraggingExpansion = false
                                    dragLockedVertical = null
                                    dragOffsetX = 0f
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    if (isDraggingExpansion) {
                                        val revertTarget = if (latestIsExpanded) TransitionMath.FULL_TIMELINE_MAX else 0f
                                        isDraggingExpansion = false
                                        isSnappingExpansion = true
                                        lateinit var launched: kotlinx.coroutines.Job
                                        launched = coroutineScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                                            try {
                                                expansionAnim.animateTo(revertTarget, tween(180))
                                                if (snapJob === launched) {
                                                    isSnappingExpansion = false
                                                    snapJob = null
                                                    latestOnDragExpansionActiveChange?.invoke(false)
                                                    if (revertTarget <= 0.005f) {
                                                        latestOnCollapseSettled()
                                                    }
                                                }
                                            } finally {
                                                if (snapJob === launched) {
                                                    isSnappingExpansion = false
                                                    snapJob = null
                                                    latestOnDragExpansionActiveChange?.invoke(false)
                                                }
                                            }
                                        }
                                        snapJob = launched
                                        launched.start()
                                    }
                                    dragLockedVertical = null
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

                                    // 341 — Finger-Tracking Expansion: lock axis smoothly to avoid conflicts with horizontal activity switching.
                                    if (p.fingerTrackingExpansionEnabled && !p.dragRepositionEnabled && latestHasActive) {
                                        if (dragLockedVertical == null && (abs(dragOffsetX) > 10f || abs(dragOffsetY) > 10f)) {
                                            dragLockedVertical = TransitionMath.isVerticalExpansionGesture(dragOffsetX, dragOffsetY, touchSlopPx = 10f)
                                        }
                                        val allowTrack = dragLockedVertical == true &&
                                            ((!latestIsExpanded && dragOffsetY > 0f) || (latestIsExpanded && dragOffsetY < 0f) || isDraggingExpansion)
                                        if (allowTrack && expansionProgressOverride == null) {
                                            if (!isDraggingExpansion) {
                                                isDraggingExpansion = true
                                                latestOnDragExpansionActiveChange?.invoke(true)
                                            }
                                            val nextProgress = TransitionMath.computeDragProgress(
                                                startProgress = dragStartProgress,
                                                cumulativeDragYPx = dragOffsetY,
                                                maxDragDistancePx = fingerDragRangePx,
                                                sensitivity = p.fingerTrackingSensitivity
                                            )
                                            coroutineScope.launch { expansionAnim.snapTo(nextProgress) }
                                        }
                                    }
                                }
                            )
                        }
                        .testTag("dynamic_island_surface")
                ) {
                    DarkGlassSurface(
                        shape = activeShape,
                        tokens = tokens,
                        cornerRadiusForGlow = if (useSingleSurface) singleSurfaceMetrics.cornerRadiusDp.dp else targetCornerDp,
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
                        borderGradientEnabled = prefs.borderGradientEnabled,
                        surfaceProgress = when {
                            useSingleSurface -> singleSurfaceMetrics.borderBlendFraction
                            prefs.singleSurfaceRenderingEnabled -> 0f
                            else -> null
                        },
                        compactSurfaceColor = AmoledBlack,
                        expandedSurfaceColor = if (tokens.isTrueAmoled) AmoledBlack else CharcoalPanel,
                        compactBorderColor = CharcoalBorder,
                        expandedBorderColor = tokens.borderColor,
                        compactElevationDp = 6.dp,
                        expandedElevationDp = 14.dp
                    ) {
                        val pillTypography = remember(prefs.pillFontPack) {
                            buildAppTypography(prefs.pillFontPack)
                        }
                        MaterialTheme(
                            colorScheme = MaterialTheme.colorScheme,
                            typography = pillTypography,
                            shapes = MaterialTheme.shapes
                        ) {
                        ProvideTextStyle(
                            value = LocalTextStyle.current.copy(fontFamily = prefs.pillFontPack.displayFamily())
                        ) {
                        CompositionLocalProvider(
                            LocalExpansionProgress provides currentExpansionProgress,
                            LocalPillTransitionConfig provides transitionConfig,
                            LocalPillFontPack provides prefs.pillFontPack
                        ) {
                        Box {
                            if (useSingleSurface) {
                                // 352 — Single Surface Rendering: ONE continuous surface box interpolating width, height,
                                // corner radius, background, border, shadow, and internal layers from expansionProgress.
                                val renderedPrimary = primary ?: lastRenderedPrimary
                                val showCompactLayer = singleSurfaceMetrics.compactLayerAlpha > 0.01f
                                val showExpandedLayer = singleSurfaceMetrics.expandedLayerAlpha > 0.01f || isDragMode || idleHubOpen
                                Box(
                                    modifier = Modifier
                                        .width(singleSurfaceMetrics.widthDp.dp)
                                        .height(singleSurfaceMetrics.heightDp.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    if (showExpandedLayer) {
                                        Box(
                                            modifier = Modifier
                                                .requiredWidth(expandedWidth)
                                                .requiredHeight(FIXED_EXPANDED_HEIGHT_DP)
                                                .graphicsLayer {
                                                    alpha = if (isDragMode || idleHubOpen) 1f else singleSurfaceMetrics.expandedLayerAlpha
                                                }
                                        ) {
                                            when {
                                                isDragMode -> DragDropTargetContent(
                                                    isHovered = uiState.isDragHovered,
                                                    tokens = tokens
                                                )
                                                idleHubOpen -> IdleQuickHubContent(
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
                                                renderedPrimary != null -> ExpandedIslandContent(
                                                    primaryActivity = renderedPrimary,
                                                    allActivities = uiState.activities.ifEmpty { listOf(renderedPrimary) },
                                                    pinnedDrops = uiState.pinnedDrops,
                                                    showContextMenu = uiState.showContextMenu,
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
                                            }
                                            if (canAutoCollapseNow && prefs.showAutoTimeoutBar && !isDragMode) {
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
                                    if (showCompactLayer && !isDragMode && !idleHubOpen) {
                                        val compactActivity = compactPrimary
                                        val singleCompactProgress: Float? = when (compactActivity) {
                                            is IslandActivity.MediaPlayback -> if (compactActivity.durationMs > 0L) {
                                                (compactActivity.positionMs.toFloat() / compactActivity.durationMs.toFloat()).coerceIn(0f, 1f)
                                            } else null
                                            is IslandActivity.TimerActivity -> if (compactActivity.totalDurationMs > 0L) {
                                                (compactActivity.remainingMs.toFloat() / compactActivity.totalDurationMs.toFloat()).coerceIn(0f, 1f)
                                            } else null
                                            is IslandActivity.LiveProgressActivity -> if (!compactActivity.isIndeterminate) {
                                                compactActivity.progress.coerceIn(0f, 1f)
                                            } else null
                                            is IslandActivity.BatteryStatus -> if (compactActivity.isCharging) {
                                                (compactActivity.percentage / 100f).coerceIn(0f, 1f)
                                            } else null
                                            else -> null
                                        }
                                        val singleCompactProgressActive = when (compactActivity) {
                                            is IslandActivity.MediaPlayback -> compactActivity.isPlaying
                                            is IslandActivity.TimerActivity -> compactActivity.isRunning
                                            is IslandActivity.BatteryStatus -> compactActivity.isCharging
                                            is IslandActivity.LiveProgressActivity -> true
                                            else -> false
                                        }
                                        val singleHasBottomRail = singleCompactProgress != null
                                        Box(
                                            modifier = Modifier
                                                .requiredWidth(compactAnchorDp)
                                                .requiredHeight(prefs.compactHeightDp.coerceAtLeast(32f).dp)
                                                .graphicsLayer {
                                                    alpha = singleSurfaceMetrics.compactLayerAlpha
                                                    scaleX = singleSurfaceMetrics.compactLayerScale
                                                    scaleY = singleSurfaceMetrics.compactLayerScale
                                                }
                                        ) {
                                            BatchedPixelMatrixCanvas(
                                                accentColor = tokens.accentColor,
                                                isIdleCollar = compactActivity == null,
                                                petStyle = prefs.notchPetStyle,
                                                isPetWearingHeadphones = (compactActivity as? IslandActivity.MediaPlayback)?.isPlaying == true,
                                                isPetSleeping = (compactActivity as? IslandActivity.RingerStatus)?.mode == RingerModeState.SILENT,
                                                petJumpTick = petJumpTick,
                                                isRinging = (compactActivity as? IslandActivity.CallStatus)?.isOngoing == false,
                                                isActiveAudio = (compactActivity as? IslandActivity.MediaPlayback)?.isPlaying == true ||
                                                    compactActivity is IslandActivity.CallStatus ||
                                                    (compactActivity as? IslandActivity.BatteryStatus)?.isCharging == true ||
                                                    compactActivity is IslandActivity.LiveProgressActivity,
                                                pixelMatrixEnabled = prefs.pixelMatrixEnabled,
                                                reducedMotion = prefs.reducedMotion,
                                                speedMultiplier = prefs.animationSpeed,
                                                transferFraction = (compactActivity as? IslandActivity.LiveProgressActivity)
                                                    ?.takeIf { !it.isIndeterminate }?.progress,
                                                cutoutExclusionWidthDp = cutoutNoGoWidthDp,
                                                hasBottomProgressRail = singleHasBottomRail,
                                                modifier = Modifier.matchParentSize()
                                            )
                                            CompactWingProgressRail(
                                                progress = singleCompactProgress,
                                                accentColor = tokens.accentColor,
                                                cutoutExclusionWidthDp = cutoutNoGoWidthDp,
                                                isActive = singleCompactProgressActive,
                                                reducedMotion = prefs.reducedMotion,
                                                progressKey = compactActivity?.id,
                                                modifier = Modifier.matchParentSize()
                                            )
                                            CompactIslandContent(
                                                primaryActivity = compactActivity,
                                                secondaryActivity = compactSecondary,
                                                prefs = prefs,
                                                tokens = tokens,
                                                showInlineSecondaryBadge = !prefs.enableSplitBubble,
                                                redactSensitiveContent = redactSensitiveContent,
                                                privacyDots = uiState.privacyDots,
                                                activityCount = notificationCount,
                                                cutoutNoGoWidthDp = 0f,
                                                hasPixelFlow = prefs.pixelMatrixEnabled,
                                                hasBottomProgressRail = singleHasBottomRail
                                            )
                                        }
                                    }
                                    // 326 — Text Reflow Transition shared overlay bridge between compact and expanded anchors.
                                    if (renderedPrimary != null && (compactPrimary != null || isExpanded) && !isDragMode && !idleHubOpen) {
                                        ReflowTransitionOverlay(
                                            activity = if (isExpanded) renderedPrimary else (compactPrimary ?: renderedPrimary),
                                            progress = currentExpansionProgress,
                                            config = transitionConfig,
                                            compactWidthDp = compactAnchorDp,
                                            compactHeightDp = prefs.compactHeightDp.coerceAtLeast(32f).dp,
                                            expandedWidthDp = expandedWidth,
                                            accentColor = tokens.accentColor,
                                            titleColor = tokens.primaryTextColor,
                                            subtitleColor = tokens.secondaryTextColor,
                                            redactSensitiveContent = redactSensitiveContent,
                                            modifier = Modifier.align(Alignment.TopStart)
                                        )
                                    }
                                }
                            } else {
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
                                    val compactProgress: Float? = if (!isCurrentlyCompact) null else when (compactPrimary) {
                                        is IslandActivity.MediaPlayback -> if (compactPrimary.durationMs > 0L) {
                                            (compactPrimary.positionMs.toFloat() / compactPrimary.durationMs.toFloat()).coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.TimerActivity -> if (compactPrimary.totalDurationMs > 0L) {
                                            (compactPrimary.remainingMs.toFloat() / compactPrimary.totalDurationMs.toFloat()).coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.LiveProgressActivity -> if (!compactPrimary.isIndeterminate) {
                                            compactPrimary.progress.coerceIn(0f, 1f)
                                        } else null
                                        is IslandActivity.BatteryStatus -> if (compactPrimary.isCharging) {
                                            (compactPrimary.percentage / 100f).coerceIn(0f, 1f)
                                        } else null
                                        else -> null
                                    }
                                    val compactProgressActive = when (compactPrimary) {
                                        is IslandActivity.MediaPlayback -> compactPrimary.isPlaying
                                        is IslandActivity.TimerActivity -> compactPrimary.isRunning
                                        is IslandActivity.BatteryStatus -> compactPrimary.isCharging
                                        is IslandActivity.LiveProgressActivity -> true
                                        else -> false
                                    }
                                    val hasBottomRail = compactProgress != null
                                    Box(modifier = Modifier.widthIn(min = minCompactWidth, max = maxCompactWidth)) {
                                        BatchedPixelMatrixCanvas(
                                            accentColor = tokens.accentColor,
                                            isIdleCollar = compactPrimary == null,
                                            petStyle = prefs.notchPetStyle,
                                            isPetWearingHeadphones = (compactPrimary as? IslandActivity.MediaPlayback)?.isPlaying == true,
                                            isPetSleeping = (compactPrimary as? IslandActivity.RingerStatus)?.mode == RingerModeState.SILENT,
                                            petJumpTick = petJumpTick,
                                            isRinging = (compactPrimary as? IslandActivity.CallStatus)?.isOngoing == false,
                                            isActiveAudio = (compactPrimary as? IslandActivity.MediaPlayback)?.isPlaying == true ||
                                                compactPrimary is IslandActivity.CallStatus ||
                                                (compactPrimary as? IslandActivity.BatteryStatus)?.isCharging == true ||
                                                compactPrimary is IslandActivity.LiveProgressActivity,
                                            pixelMatrixEnabled = prefs.pixelMatrixEnabled,
                                            reducedMotion = prefs.reducedMotion,
                                            speedMultiplier = prefs.animationSpeed,
                                            transferFraction = (compactPrimary as? IslandActivity.LiveProgressActivity)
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
                                            progressKey = compactPrimary?.id,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        CompactIslandContent(
                                            primaryActivity = compactPrimary,
                                            secondaryActivity = compactSecondary,
                                            prefs = prefs,
                                            tokens = tokens,
                                            showInlineSecondaryBadge = !prefs.enableSplitBubble,
                                            redactSensitiveContent = redactSensitiveContent,
                                            privacyDots = uiState.privacyDots,
                                            activityCount = notificationCount,
                                            cutoutNoGoWidthDp = cutoutNoGoWidthDp,
                                            hasPixelFlow = prefs.pixelMatrixEnabled,
                                            hasBottomProgressRail = hasBottomRail
                                        )
                                    }
                                }
                            }
                            }
                            }
                            com.example.dynamicisland.studio.StudioEffectOverlay(
                                activeQueue = studioActiveQueue,
                                accentColor = tokens.accentColor,
                                reducedMotion = prefs.reducedMotion,
                                cutoutExclusionWidthDp = 0f,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        }
                        }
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

        // ── LAYER 2: INDEPENDENT MINI PILL & SECONDARY BUBBLE LAYER ──
        // Completely decoupled from the main pill's Column, offset, pressScale, notificationStretch,
        // and expand/collapse morph. Uses GPU-only alpha/scale/slideX with zero layout resizing so
        // side pills can NEVER pull or jitter the main pill horizontally.
        val miniPillOnLeft = showDetachedBubble
        val miniCenterYPx = ((compactHeightPx - minTouchPx.coerceAtLeast(miniVisualPx)) / 2f).roundToInt()
        val bubbleCenterYPx = ((compactHeightPx - minTouchPx.coerceAtLeast(bubbleWidthPx)) / 2f).roundToInt()
        val miniTouchPadHalfPx = ((minTouchPx - miniVisualPx).coerceAtLeast(0) / 2f).roundToInt()
        val bubbleTouchPadHalfPx = ((minTouchPx - bubbleWidthPx).coerceAtLeast(0) / 2f).roundToInt()
        val showSidePillsNow = if (prefs.singleSurfaceRenderingEnabled) {
            !isExpanded && !rawExpanded && currentExpansionProgress <= 0.15f
        } else {
            !modeTransition.currentState.first && !isExpanded && !rawExpanded
        }
        val miniTargetVisible = showLiveAppMiniPill && showSidePillsNow && safeAnchorCompactWidthPx > 0
        val bubbleTargetVisible = showDetachedBubble && showSidePillsNow && safeAnchorCompactWidthPx > 0

        val miniAlpha by animateFloatAsState(
            targetValue = if (miniTargetVisible) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (prefs.reducedMotion) 70 else if (miniTargetVisible) 165 else 90,
                delayMillis = if (prefs.reducedMotion) 0 else if (miniTargetVisible) 75 else 0
            ),
            label = "mini_pill_alpha"
        )
        val miniScale by animateFloatAsState(
            targetValue = if (miniTargetVisible) 1f else 0.72f,
            animationSpec = if (prefs.reducedMotion) {
                tween(70)
            } else {
                spring(dampingRatio = 0.80f, stiffness = 540f)
            },
            label = "mini_pill_scale"
        )
        val miniNudgeDp = with(density) { (if (miniPillOnLeft) 10.dp else (-10).dp).toPx() }
        val miniSlidePx by animateFloatAsState(
            targetValue = if (miniTargetVisible || prefs.reducedMotion) 0f else miniNudgeDp,
            animationSpec = tween(durationMillis = if (miniTargetVisible) 165 else 90),
            label = "mini_pill_slide"
        )

        if (miniAlpha > 0.01f && compactPrimary != null) {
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
                        IntOffset(x = xPx + smoothDragX.roundToInt(), y = miniCenterYPx + smoothDragY.roundToInt())
                    }
                    .graphicsLayer {
                        alpha = miniAlpha
                        scaleX = miniScale
                        scaleY = miniScale
                        translationX = miniSlidePx
                    }
            ) {
                LiveAppIconMiniPill(
                    activity = compactPrimary,
                    prefs = prefs,
                    baseTokens = tokens,
                    onClick = {
                        if (miniTargetVisible) {
                            performHaptic()
                            onTapToggleExpand()
                        }
                    }
                )
            }
        }

        // ── STRICT MAX-4 MINI PILL RULE ──
        // At most 4 detached mini pills appear simultaneously, including 1 dedicated glowy NOTIFICATION count mini pill:
        // Slot budget = 1 (LiveAppIconMiniPill if compact live/peek shown) + 1 (ActivityCountMiniPill if notificationCount > 0) + remaining live bubbles.
        val showCountPill = notificationCount > 0
        val usedByCore = (if (showLiveAppMiniPill) 1 else 0) + (if (showCountPill) 1 else 0)
        val remainingBubbleSlots = (4 - usedByCore).coerceAtLeast(0)
        val extraBubbleActivities = if (showDetachedBubble && compactPrimary != null) {
            uiState.liveActivities.filter { it.id != compactPrimary.id }.take(remainingBubbleSlots)
        } else {
            emptyList()
        }

        val countAlpha by animateFloatAsState(
            targetValue = if (showCountPill && showSidePillsNow && safeAnchorCompactWidthPx > 0) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (prefs.reducedMotion) 70 else if (showCountPill && showSidePillsNow) 165 else 90,
                delayMillis = if (prefs.reducedMotion) 0 else if (showCountPill && showSidePillsNow) 65 else 0
            ),
            label = "count_pill_alpha"
        )
        val countScale by animateFloatAsState(
            targetValue = if (showCountPill && showSidePillsNow && safeAnchorCompactWidthPx > 0) 1f else 0.72f,
            animationSpec = if (prefs.reducedMotion) tween(70) else spring(dampingRatio = 0.78f, stiffness = 520f),
            label = "count_pill_scale"
        )

        if (countAlpha > 0.01f && showCountPill) {
            val stepPx = miniVisualPx + miniGapPx
            val leftStackIndex = if (showLiveAppMiniPill && miniPillOnLeft) 1 else 0
            Box(
                modifier = Modifier
                    .align(boxHorizontalAlignment)
                    .offset {
                        val xPx = when (prefs.pillAlignment) {
                            PillAlignment.CENTER -> {
                                val dist = (safeAnchorCompactWidthPx / 2f + miniGapPx + miniVisualPx / 2f + leftStackIndex * stepPx).roundToInt()
                                -dist
                            }
                            PillAlignment.START -> {
                                safeAnchorCompactWidthPx + miniGapPx + (if (showLiveAppMiniPill) stepPx else 0) - miniTouchPadHalfPx
                            }
                            PillAlignment.END -> {
                                -(safeAnchorCompactWidthPx + miniGapPx + (if (showLiveAppMiniPill) stepPx else 0) - miniTouchPadHalfPx)
                            }
                        }
                        IntOffset(x = xPx + smoothDragX.roundToInt(), y = miniCenterYPx + smoothDragY.roundToInt())
                    }
                    .graphicsLayer {
                        alpha = countAlpha
                        scaleX = countScale
                        scaleY = countScale
                    }
            ) {
                ActivityCountMiniPill(
                    count = notificationCount,
                    prefs = prefs,
                    baseTokens = tokens,
                    onClick = {
                        if (showCountPill && showSidePillsNow) {
                            performHaptic()
                            onTapToggleExpand()
                        }
                    }
                )
            }
        }

        val bubbleAlpha by animateFloatAsState(
            targetValue = if (bubbleTargetVisible) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (prefs.reducedMotion) 70 else if (bubbleTargetVisible) 165 else 90,
                delayMillis = if (prefs.reducedMotion) 0 else if (bubbleTargetVisible) 75 else 0
            ),
            label = "secondary_bubble_alpha"
        )
        val bubbleScale by animateFloatAsState(
            targetValue = if (bubbleTargetVisible) 1f else 0.72f,
            animationSpec = if (prefs.reducedMotion) {
                tween(70)
            } else {
                spring(dampingRatio = 0.80f, stiffness = 540f)
            },
            label = "secondary_bubble_scale"
        )
        val bubbleNudgePx = with(density) { (-10).dp.toPx() }
        val bubbleSlidePx by animateFloatAsState(
            targetValue = if (bubbleTargetVisible || prefs.reducedMotion) 0f else bubbleNudgePx,
            animationSpec = tween(durationMillis = if (bubbleTargetVisible) 165 else 90),
            label = "secondary_bubble_slide"
        )

        if (bubbleAlpha > 0.01f && extraBubbleActivities.isNotEmpty()) {
            extraBubbleActivities.forEachIndexed { idx, bubbleActivity ->
                val slotStep = idx * (bubbleWidthPx + bubbleGapPx)
                Box(
                    modifier = Modifier
                        .align(boxHorizontalAlignment)
                        .offset {
                            val xPx = when (prefs.pillAlignment) {
                                PillAlignment.CENTER -> (safeAnchorCompactWidthPx / 2f + bubbleGapPx + bubbleWidthPx / 2f + slotStep).roundToInt()
                                PillAlignment.START -> safeAnchorCompactWidthPx + bubbleGapPx + slotStep - bubbleTouchPadHalfPx
                                PillAlignment.END -> -(safeAnchorCompactWidthPx + bubbleGapPx + slotStep - bubbleTouchPadHalfPx)
                            }
                            IntOffset(x = xPx + smoothDragX.roundToInt(), y = bubbleCenterYPx + smoothDragY.roundToInt())
                        }
                        .graphicsLayer {
                            alpha = bubbleAlpha
                            scaleX = bubbleScale
                            scaleY = bubbleScale
                            translationX = bubbleSlidePx
                        }
                ) {
                    SecondaryActivityBubble(
                        activity = bubbleActivity,
                        prefs = prefs,
                        baseTokens = tokens,
                        onClick = {
                            if (bubbleTargetVisible) {
                                performHaptic()
                                lastSwitchDirection = 1
                                callbacks.onSelectActivity(bubbleActivity.id)
                                onTapToggleExpand()
                            }
                        }
                    )
                }
            }
        }
        }
    }
}
