package com.example.dynamicisland.services

import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.domain.model.DeviceStatusKind
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.NotificationActionItem
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.engine.AdaptivePillSizer
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.ui.island.ActivityHistoryActions
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.HapticCallbackHolder
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.island.LocalActivityHistoryActions
import com.example.dynamicisland.ui.island.LocalActivityHistoryEntries
import com.example.dynamicisland.ui.island.LocalCustomIconResolver
import com.example.dynamicisland.ui.island.LocalHapticSync
import com.example.dynamicisland.ui.island.buildCustomIconResolver
import com.example.dynamicisland.utils.CutoutHelper
import com.example.dynamicisland.utils.OverlayBoundsManager
import com.example.ui.theme.DynamicIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Shared floating-window host used by both [IslandOverlayService] (TYPE_APPLICATION_OVERLAY)
 * and [IslandAccessibilityService] (TYPE_ACCESSIBILITY_OVERLAY). Strictly opaque AMOLED surface
 * with zero window blur, dynamic keyboard focus for inline replies, cross-app DragEvent drops,
 * drag-to-reposition safe clamping, and lock-screen / landscape / idle visibility rules.
 */
class IslandOverlayHost(
    private val serviceContext: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val windowType: Int,
    private val layerLabel: String,
    private val onStatusChanged: (running: Boolean, layer: String, error: String?) -> Unit
) {
    private val windowManager = serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyguardManager = serviceContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

    private var overlayView: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var stateObserverJob: Job? = null
    private var collapseShrinkJob: Job? = null
    private var expandCommitJob: Job? = null
    private var pendingExpandLayoutListener: android.view.View.OnLayoutChangeListener? = null
    private var lastWasWide: Boolean = false
    private var lastParamsKey: WindowParamsKey? = null

    private var screenReceiverRegistered: Boolean = false

    private val isReplyFocusedFlow = MutableStateFlow(false)
    private val isDeviceLockedFlow = MutableStateFlow(readKeyguardLocked())
    private val isLandscapeFlow = MutableStateFlow(readIsLandscape(serviceContext.resources.configuration))
    private val screenWidthPxFlow = MutableStateFlow(readScreenWidthPx())
    private val isWindowWideFlow = MutableStateFlow(false)
    private val isVisualExpandAllowedFlow = MutableStateFlow(false)
    private val isFingerDragActiveFlow = MutableStateFlow(false)

    val isAttached: Boolean
        get() = overlayView != null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val locked = when (intent?.action) {
                Intent.ACTION_USER_PRESENT -> false
                Intent.ACTION_SCREEN_OFF -> true
                else -> readKeyguardLocked()
            }
            isDeviceLockedFlow.value = locked
            if (locked) {
                isReplyFocusedFlow.value = false
                container.activityManager.collapse()
            }
        }
    }

    fun attachIfNeeded(): Boolean {
        if (overlayView != null) {
            onStatusChanged(true, layerLabel, null)
            return true
        }

        registerSystemObservers()

        val lifecycleOwner = OverlayLifecycleOwner().apply {
            performRestore()
            handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            handleLifecycleEvent(Lifecycle.Event.ON_START)
            handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        overlayLifecycleOwner = lifecycleOwner

        screenWidthPxFlow.value = readScreenWidthPx()
        val prefs = container.currentPreferences
        val initialWidthPx = WindowManager.LayoutParams.WRAP_CONTENT
        val params = createLayoutParams(
            prefs = prefs,
            targetWidthPx = initialWidthPx,
            targetHeightPx = WindowManager.LayoutParams.WRAP_CONTENT,
            isWideWindow = false,
            isReplyFocused = false,
            isTouchPassthrough = false
        )
        layoutParams = params
        lastParamsKey = WindowParamsKey(
            width = params.width,
            height = params.height,
            gravity = params.gravity,
            flags = params.flags,
            x = params.x,
            y = params.y,
            softInputMode = params.softInputMode
        )

        val composeView = ComposeView(serviceContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                setOnApplyWindowInsetsListener { _, insets ->
                    val cutout = insets.displayCutout
                    if (cutout != null) {
                        container.detectCutoutCalibration(cutout)
                    }
                    insets
                }
            }
            if (container.cutoutCalibration.value == null) {
                container.detectCutoutCalibration()
            }

            setOnTouchListener { _, event ->
                val state = container.activityManager.uiState.value
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    !isReplyFocusedFlow.value &&
                    container.currentPreferences.tapOutsideToCollapse &&
                    (state.displayState == IslandDisplayState.EXPANDED || state.isIdleHubOpen)
                ) {
                    isReplyFocusedFlow.value = false
                    container.activityManager.setAutoCollapsePaused(false)
                    container.activityManager.collapse()
                    true
                } else {
                    false
                }
            }

            setOnDragListener { _, event ->
                when (event.action) {
                    DragEvent.ACTION_DRAG_STARTED -> {
                        val enabled = container.currentPreferences.enableSmartDrop
                        if (enabled) {
                            container.activityManager.setDragTargetState(active = true, hovered = false)
                        }
                        enabled
                    }
                    DragEvent.ACTION_DRAG_ENTERED -> {
                        if (container.currentPreferences.enableSmartDrop) {
                            container.activityManager.setDragTargetState(active = true, hovered = true)
                        }
                        true
                    }
                    DragEvent.ACTION_DRAG_EXITED -> {
                        if (container.currentPreferences.enableSmartDrop) {
                            container.activityManager.setDragTargetState(active = true, hovered = false)
                        }
                        true
                    }
                    DragEvent.ACTION_DROP -> {
                        container.activityManager.setDragTargetState(active = false, hovered = false)
                        if (container.currentPreferences.enableSmartDrop) {
                            container.clipboardAndDropIntegration.handleClipData(event.clipData, "Super Drop")
                        } else {
                            false
                        }
                    }
                    DragEvent.ACTION_DRAG_ENDED -> {
                        container.activityManager.setDragTargetState(active = false, hovered = false)
                        true
                    }
                    else -> false
                }
            }

            setContent {
                val uiState by container.activityManager.uiState.collectAsStateWithLifecycle()
                val currentPrefs by container.preferencesState.collectAsStateWithLifecycle()
                val isLocked by isDeviceLockedFlow.collectAsStateWithLifecycle()
                val isLandscape by isLandscapeFlow.collectAsStateWithLifecycle()
                val accessibilityActive by IslandAccessibilityService.isRunning.collectAsStateWithLifecycle()
                val foregroundPkg by IslandAccessibilityService.foregroundPackage.collectAsStateWithLifecycle()
                val screenWidthPx by screenWidthPxFlow.collectAsStateWithLifecycle()
                val isWindowWide by isWindowWideFlow.collectAsStateWithLifecycle()
                val isVisualExpandAllowed by isVisualExpandAllowedFlow.collectAsStateWithLifecycle()
                val studioQueue by container.animationEventManager.activeQueue.collectAsStateWithLifecycle()
                val cutoutCalibration by container.cutoutCalibration.collectAsStateWithLifecycle()
                val historyEntries by container.activityHistoryRepository.entries.collectAsStateWithLifecycle()
                val customIconResolver = remember(currentPrefs.customIconAssignmentsJson) {
                    buildCustomIconResolver(container.customActivityIconRepository, currentPrefs.customIconAssignmentsJson)
                }
                val historyActions = remember {
                    ActivityHistoryActions(
                        onRemoveEntry = { id -> container.removeActivityHistoryEntry(id) },
                        onClearAll = { container.clearActivityHistory() }
                    )
                }
                val hapticHolder = remember {
                    HapticCallbackHolder(onEvent = { event -> container.triggerHapticEvent(event) })
                }
                val density = LocalDensity.current
                val stableContainerWidthDp = remember(screenWidthPx, density.density) {
                    (with(density) { screenWidthPx.toDp() } - 16.dp).coerceAtLeast(180.dp)
                }
                val callbacks = remember { createInteractionCallbacks() }

                val isDragMode = uiState.isDragTargetActive && currentPrefs.enableSmartDrop
                val isScreenRecordingActive = uiState.activities.any {
                    it is IslandActivity.DeviceStatusActivity &&
                        it.kind == DeviceStatusKind.SCREEN_RECORDING &&
                        it.isActive
                }
                val hideForRecording = currentPrefs.hideDuringScreenRecording && isScreenRecordingActive
                val hideForManual = currentPrefs.manualHideIsland
                val hideForLock = isLocked && !currentPrefs.showOnLockScreen
                val hideForLandscape = isLandscape && currentPrefs.hideInLandscape && !isDragMode
                val hideForIdle = currentPrefs.hideWhenIdle && uiState.primaryActivity == null && !isDragMode
                val hideForApp = currentPrefs.autoHideInAppsEnabled &&
                    foregroundPkg != null &&
                    currentPrefs.hiddenInPackages.contains(foregroundPkg) &&
                    !isDragMode
                val suppressCompletely = hideForRecording || hideForManual || hideForLock || hideForLandscape || hideForIdle || hideForApp
                val redactSensitive = isLocked && currentPrefs.showOnLockScreen && currentPrefs.hideSensitiveOnLockScreen
                val isIdleHubNow = uiState.isIdleHubOpen && uiState.primaryActivity == null
                val isExpandedNow = (uiState.displayState == IslandDisplayState.EXPANDED && uiState.primaryActivity != null) || isDragMode || isIdleHubNow
                val boxAlign = when (currentPrefs.pillAlignment) {
                    PillAlignment.START -> Alignment.TopStart
                    PillAlignment.CENTER -> Alignment.TopCenter
                    PillAlignment.END -> Alignment.TopEnd
                }
                val rootModifier = if (isWindowWide) {
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (isExpandedNow && currentPrefs.tapOutsideToCollapse) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    isReplyFocusedFlow.value = false
                                    container.activityManager.setAutoCollapsePaused(false)
                                    container.activityManager.collapse()
                                }
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 8.dp)
                } else {
                    Modifier.wrapContentSize(align = boxAlign)
                }
                val pillOffsetModifier = if (isWindowWide) {
                    Modifier.offset(x = currentPrefs.horizontalOffsetDp.dp)
                } else {
                    Modifier
                }

                DynamicIslandTheme(
                    darkTheme = true,
                    appFontPack = currentPrefs.appFontPack,
                    pillFontPack = currentPrefs.pillFontPack
                ) {
                    CompositionLocalProvider(
                        LocalCustomIconResolver provides customIconResolver,
                        LocalActivityHistoryEntries provides historyEntries,
                        LocalActivityHistoryActions provides historyActions,
                        LocalHapticSync provides hapticHolder
                    ) {
                        if (!suppressCompletely) {
                            Box(
                                modifier = rootModifier,
                                contentAlignment = boxAlign
                            ) {
                                DynamicIslandView(
                                uiState = uiState,
                                prefs = currentPrefs,
                                callbacks = callbacks,
                                systemDarkTheme = true,
                                redactSensitiveContent = redactSensitive,
                                accessibilityActionsAvailable = accessibilityActive,
                                overrideContainerWidthDp = stableContainerWidthDp,
                                isVisualExpandAllowed = isVisualExpandAllowed,
                                fillParentWidth = isWindowWide,
                                onCollapseSettled = { shrinkWindowToCompactIfIdle() },
                                studioActiveQueue = studioQueue,
                                cutoutCalibration = cutoutCalibration,
                                modifier = pillOffsetModifier,
                                onTapToggleExpand = {
                                    if (container.activityManager.uiState.value.primaryActivity == null) {
                                        container.resyncLiveActivities()
                                    }
                                    if (container.activityManager.uiState.value.primaryActivity != null) {
                                        container.activityManager.toggleExpanded(container.currentPreferences.expandedAutoCollapseSec)
                                    }
                                },
                                onDragExpansionCommit = { expand ->
                                    if (expand) {
                                        if (container.activityManager.uiState.value.primaryActivity == null) {
                                            container.resyncLiveActivities()
                                        }
                                        if (container.activityManager.uiState.value.primaryActivity != null) {
                                            container.activityManager.expand(container.currentPreferences.expandedAutoCollapseSec)
                                        }
                                    } else {
                                        container.activityManager.collapse()
                                    }
                                },
                                onDragExpansionActiveChange = { active ->
                                    isFingerDragActiveFlow.value = active
                                },
                                onToggleIdleHub = { open ->
                                    if (open) {
                                        container.resyncLiveActivities()
                                        if (container.activityManager.uiState.value.primaryActivity != null) {
                                            container.activityManager.expand(container.currentPreferences.expandedAutoCollapseSec)
                                            return@DynamicIslandView
                                        }
                                    }
                                    container.activityManager.setIdleHubOpen(open, container.currentPreferences.expandedAutoCollapseSec)
                                },
                                onAutoCollapseInteraction = { paused ->
                                    if (paused) {
                                        container.activityManager.setAutoCollapsePaused(true)
                                    } else if (!isReplyFocusedFlow.value) {
                                        container.activityManager.restartAutoCollapse(container.currentPreferences.expandedAutoCollapseSec)
                                    }
                                },
                                onIdleTapOpenApp = {
                                    val launch = serviceContext.packageManager.getLaunchIntentForPackage(serviceContext.packageName)
                                    if (launch != null) {
                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        runCatching { serviceContext.startActivity(launch) }
                                    }
                                },
                                onDoubleTapOpenSource = {
                                    if (container.currentPreferences.doubleTapOpensApp) {
                                        container.activityManager.uiState.value.primaryActivity?.let { primary ->
                                            container.activityManager.collapse()
                                            container.openActivitySource(primary)
                                        }
                                    }
                                },
                                onLongPressContextMenu = {
                                    val cur = container.activityManager.uiState.value.showContextMenu
                                    container.activityManager.setContextMenuVisible(!cur)
                                },
                                onSwipeSwitchActivity = { direction ->
                                    container.activityManager.switchActivity(direction)
                                },
                                onSwipeDismiss = {
                                    uiState.primaryActivity?.let { container.handleDismissActivity(it) }
                                },
                                onDragRepositionEnd = { deltaXDp, deltaYDp ->
                                    if (currentPrefs.dragRepositionEnabled) {
                                        scope.launch {
                                            container.preferencesRepository.updatePreferences { p ->
                                                p.copy(
                                                    horizontalOffsetDp = CutoutHelper.clampHorizontalOffsetDp(
                                                        p.horizontalOffsetDp + deltaXDp
                                                    ),
                                                    topMarginDp = CutoutHelper.clampTopMarginDp(
                                                        p.topMarginDp + deltaYDp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        }
                    }
                }
            }
        }

        val attached = runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            onStatusChanged(true, layerLabel, null)
        }.onFailure { err ->
            unregisterSystemObservers()
            onStatusChanged(false, "Stopped", err.message ?: "Window attach failed")
            runCatching { lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY) }
            overlayLifecycleOwner = null
        }.isSuccess

        if (attached) {
            observeLayoutChanges()
        }
        return attached
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        isLandscapeFlow.value = readIsLandscape(newConfig)
        screenWidthPxFlow.value = readScreenWidthPx()
        refreshLayoutParams()
    }

    fun detachSafely() {
        stateObserverJob?.cancel()
        stateObserverJob = null
        collapseShrinkJob?.cancel()
        collapseShrinkJob = null
        expandCommitJob?.cancel()
        expandCommitJob = null
        clearPendingExpandLayoutListener()
        lastWasWide = false
        isWindowWideFlow.value = false
        isVisualExpandAllowedFlow.value = false
        isFingerDragActiveFlow.value = false
        lastParamsKey = null
        isReplyFocusedFlow.value = false
        container.activityManager.setAutoCollapsePaused(false)
        unregisterSystemObservers()

        val view = overlayView
        overlayView = null
        if (view != null) {
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager.removeViewImmediate(view)
                }
            }
        }
        overlayLifecycleOwner?.let { owner ->
            runCatching {
                owner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                owner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
                owner.clearStore()
            }
        }
        overlayLifecycleOwner = null
        layoutParams = null
        onStatusChanged(false, "Stopped", null)
    }

    private fun registerSystemObservers() {
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    serviceContext,
                    screenReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenReceiverRegistered = true
            }
        }
    }

    private fun unregisterSystemObservers() {
        if (screenReceiverRegistered) {
            runCatching { serviceContext.unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
    }

    private fun observeLayoutChanges() {
        stateObserverJob?.cancel()
        stateObserverJob = scope.launch {
            val deviceStateFlow = combine(
                isReplyFocusedFlow,
                isDeviceLockedFlow,
                isLandscapeFlow,
                IslandAccessibilityService.foregroundPackage,
                isFingerDragActiveFlow
            ) { replyFocused, locked, landscape, fgPkg, fingerDragActive ->
                DeviceSnapshot(replyFocused, locked, landscape, fgPkg, fingerDragActive)
            }
            combine(
                container.preferencesState,
                container.activityManager.uiState,
                deviceStateFlow
            ) { prefs, state, dev ->
                LayoutSnapshot(
                    prefs = prefs,
                    displayState = state.displayState,
                    hasActivity = state.primaryActivity != null,
                    hasSecondary = state.secondaryActivity != null,
                    isDragTargetActive = state.isDragTargetActive,
                    isIdleHubOpen = state.isIdleHubOpen,
                    replyFocused = dev.replyFocused,
                    isLocked = dev.isLocked,
                    isLandscape = dev.isLandscape,
                    foregroundPackage = dev.foregroundPackage,
                    isFingerDragActive = dev.isFingerDragActive
                )
            }.collect { snap ->
                val isDragMode = snap.isDragTargetActive && snap.prefs.enableSmartDrop
                val isIdleHub = snap.isIdleHubOpen && !snap.hasActivity
                val isExpanded = (snap.displayState == IslandDisplayState.EXPANDED && snap.hasActivity) || isIdleHub
                val isScreenRecordingActive = container.activityManager.uiState.value.activities.any {
                    it is IslandActivity.DeviceStatusActivity &&
                        it.kind == DeviceStatusKind.SCREEN_RECORDING &&
                        it.isActive
                }
                val hideForRecording = snap.prefs.hideDuringScreenRecording && isScreenRecordingActive
                val hideForManual = snap.prefs.manualHideIsland
                val hideForLock = snap.isLocked && !snap.prefs.showOnLockScreen
                val hideForLandscape = snap.isLandscape && snap.prefs.hideInLandscape && !isDragMode
                val hideForIdle = snap.prefs.hideWhenIdle && !snap.hasActivity && !isDragMode
                val hideForApp = snap.prefs.autoHideInAppsEnabled &&
                    snap.foregroundPackage != null &&
                    snap.prefs.hiddenInPackages.contains(snap.foregroundPackage) &&
                    !isDragMode
                val suppress = hideForRecording || hideForManual || hideForLock || hideForLandscape || hideForIdle || hideForApp
                val wantWide = !suppress && (isExpanded || isDragMode || snap.isFingerDragActive)
                // Reserve side width ONLY for other concurrent live mini pills (max 4, never counter or main pill app).
                val hasSidePill = !suppress && container.activityManager.uiState.value.otherLiveMiniPillActivities.isNotEmpty()
                applyWidthTransition(
                    prefs = snap.prefs,
                    wantWide = wantWide,
                    hasSidePill = hasSidePill,
                    isReplyFocused = !suppress && snap.replyFocused && isExpanded,
                    isTouchPassthrough = suppress
                )
            }
        }
    }

    private fun refreshLayoutParams() {
        val prefs = container.currentPreferences
        val state = container.activityManager.uiState.value
        val fgPkg = IslandAccessibilityService.foregroundPackage.value
        val isDragMode = state.isDragTargetActive && prefs.enableSmartDrop
        val isIdleHub = state.isIdleHubOpen && state.primaryActivity == null
        val isExpanded = (state.displayState == IslandDisplayState.EXPANDED && state.primaryActivity != null) || isIdleHub
        val hideForApp = prefs.autoHideInAppsEnabled &&
            fgPkg != null &&
            prefs.hiddenInPackages.contains(fgPkg) &&
            !isDragMode
        val isScreenRecordingActive = state.activities.any {
            it is IslandActivity.DeviceStatusActivity &&
                it.kind == DeviceStatusKind.SCREEN_RECORDING &&
                it.isActive
        }
        val suppress = (prefs.hideDuringScreenRecording && isScreenRecordingActive) ||
            prefs.manualHideIsland ||
            (isDeviceLockedFlow.value && !prefs.showOnLockScreen) ||
            (isLandscapeFlow.value && prefs.hideInLandscape && !isDragMode) ||
            (prefs.hideWhenIdle && state.primaryActivity == null && !isDragMode) ||
            hideForApp
        val wantWide = !suppress && (isExpanded || isDragMode || isFingerDragActiveFlow.value)
        val hasSidePill = !suppress && state.otherLiveMiniPillActivities.isNotEmpty()
        applyWidthTransition(
            prefs = prefs,
            wantWide = wantWide,
            hasSidePill = hasSidePill,
            isReplyFocused = !suppress && isReplyFocusedFlow.value && isExpanded,
            isTouchPassthrough = suppress
        )
    }

    private fun applyWidthTransition(
        prefs: IslandPreferences,
        wantWide: Boolean,
        hasSidePill: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ) {
        val compactWidthPx = computeCompactWindowWidthPx(prefs, hasSidePill)
        val expandedHeightPx = computeExpandedWindowHeightPx()
        if (wantWide) {
            collapseShrinkJob?.cancel()
            collapseShrinkJob = null
            val alreadyWide = lastWasWide && isWindowWideFlow.value
            lastWasWide = true
            updateWindowLayoutParams(
                prefs = prefs,
                targetWidthPx = WindowManager.LayoutParams.MATCH_PARENT,
                targetHeightPx = expandedHeightPx,
                isWideWindow = true,
                isReplyFocused = isReplyFocused,
                isTouchPassthrough = isTouchPassthrough
            )
            if (alreadyWide) {
                isWindowWideFlow.value = true
                isVisualExpandAllowedFlow.value = true
            } else {
                // Commit MATCH_PARENT at WindowManager FIRST while keeping Compose centered at its compact size.
                // Only switch Compose to fillMaxWidth + expand once the View's actual layout width matches the screen,
                // preventing the 1-frame right-to-left snap during tap-to-expand.
                expandCommitJob?.cancel()
                clearPendingExpandLayoutListener()
                val view = overlayView
                val targetScreenW = screenWidthPxFlow.value
                if (view != null && view.isAttachedToWindow) {
                    if (view.width >= (targetScreenW * 0.92f).toInt()) {
                        isWindowWideFlow.value = true
                        isVisualExpandAllowedFlow.value = true
                    } else {
                        var committed = false
                        val commitNow = {
                            if (!committed && lastWasWide) {
                                committed = true
                                clearPendingExpandLayoutListener()
                                isWindowWideFlow.value = true
                                isVisualExpandAllowedFlow.value = true
                            }
                        }
                        val listener = object : android.view.View.OnLayoutChangeListener {
                            override fun onLayoutChange(
                                v: android.view.View?,
                                left: Int,
                                top: Int,
                                right: Int,
                                bottom: Int,
                                oldLeft: Int,
                                oldTop: Int,
                                oldRight: Int,
                                oldBottom: Int
                            ) {
                                val newW = right - left
                                if (newW >= targetScreenW - 4) {
                                    commitNow()
                                }
                            }
                        }
                        pendingExpandLayoutListener = listener
                        view.addOnLayoutChangeListener(listener)
                        view.postOnAnimation {
                            if (view.width >= targetScreenW - 4) {
                                commitNow()
                            }
                        }
                        expandCommitJob = scope.launch {
                            delay(48L)
                            commitNow()
                        }
                    }
                } else {
                    isWindowWideFlow.value = true
                    isVisualExpandAllowedFlow.value = true
                }
            }
        } else if (lastWasWide && !isTouchPassthrough) {
            expandCommitJob?.cancel()
            expandCommitJob = null
            clearPendingExpandLayoutListener()
            // Collapse visually inside the steady MATCH_PARENT window first, then shrink only after settle callback.
            isVisualExpandAllowedFlow.value = false
            updateWindowLayoutParams(
                prefs = prefs,
                targetWidthPx = WindowManager.LayoutParams.MATCH_PARENT,
                targetHeightPx = expandedHeightPx,
                isWideWindow = true,
                isReplyFocused = false,
                isTouchPassthrough = false
            )
            collapseShrinkJob?.cancel()
            val animBaseMs = if (prefs.singleSurfaceRenderingEnabled) {
                prefs.singleSurfaceDurationMs.toFloat()
            } else {
                AnimationEngine.MAIN_EXPAND_MS.toFloat()
            }
            val effectiveSpeed = (if (prefs.singleSurfaceRenderingEnabled) prefs.singleSurfaceSpeed else 1f) *
                prefs.animationSpeed.coerceIn(0.6f, 1.8f)
            val safetyDelayMs = if (prefs.reducedMotion) {
                320L
            } else {
                ((animBaseMs + 520f) / effectiveSpeed.coerceAtLeast(0.4f))
                    .toLong()
                    .coerceAtLeast(620L)
            }
            collapseShrinkJob = scope.launch {
                delay(safetyDelayMs)
                shrinkWindowToCompactIfIdle()
            }
        } else {
            expandCommitJob?.cancel()
            expandCommitJob = null
            clearPendingExpandLayoutListener()
            collapseShrinkJob?.cancel()
            collapseShrinkJob = null
            lastWasWide = false
            isVisualExpandAllowedFlow.value = false
            isWindowWideFlow.value = false
            updateWindowLayoutParams(
                prefs = prefs,
                targetWidthPx = compactWidthPx,
                targetHeightPx = WindowManager.LayoutParams.WRAP_CONTENT,
                isWideWindow = false,
                isReplyFocused = false,
                isTouchPassthrough = isTouchPassthrough
            )
        }
    }

    private fun clearPendingExpandLayoutListener() {
        val listener = pendingExpandLayoutListener ?: return
        pendingExpandLayoutListener = null
        overlayView?.removeOnLayoutChangeListener(listener)
    }

    private fun shrinkWindowToCompactIfIdle() {
        val state = container.activityManager.uiState.value
        val prefs = container.currentPreferences
        val isDragMode = state.isDragTargetActive && prefs.enableSmartDrop
        val isIdleHub = state.isIdleHubOpen && state.primaryActivity == null
        val isExpanded = (state.displayState == IslandDisplayState.EXPANDED && state.primaryActivity != null) || isIdleHub
        if (isExpanded || isDragMode || isFingerDragActiveFlow.value) return
        collapseShrinkJob?.cancel()
        collapseShrinkJob = null
        lastWasWide = false
        isVisualExpandAllowedFlow.value = false
        val hasSide = state.primaryActivity != null
        // Update WindowManager bounds and Compose wide flag on the same frame to avoid a 1-frame lateral jump.
        updateWindowLayoutParams(
            prefs = prefs,
            targetWidthPx = computeCompactWindowWidthPx(prefs, hasSide),
            targetHeightPx = WindowManager.LayoutParams.WRAP_CONTENT,
            isWideWindow = false,
            isReplyFocused = false,
            isTouchPassthrough = false
        )
        isWindowWideFlow.value = false
    }

    private fun computeCompactWindowWidthPx(prefs: IslandPreferences, hasSidePill: Boolean): Int {
        if (!hasSidePill) return WindowManager.LayoutParams.WRAP_CONTENT
        val density = serviceContext.resources.displayMetrics.density
        // Account strictly for other concurrent live mini pills (max 4; never counter or main-pill active app).
        val uiState = container.activityManager.uiState.value
        val activeSidePills = if (prefs.enableSplitBubble) {
            uiState.otherLiveMiniPillActivities.size.coerceIn(1, 4)
        } else {
            return WindowManager.LayoutParams.WRAP_CONTENT
        }
        val actualCompactDp = (prefs.compactWidthDp.coerceIn(112f, 168f) + 38f).coerceIn(144f, 196f) + 12f
        val perSideCount = if (prefs.pillAlignment == PillAlignment.CENTER) {
            ((activeSidePills + 1) / 2).coerceIn(1, 2)
        } else {
            activeSidePills.coerceIn(1, 4)
        }
        val bubbleAllowanceDp = 50f * perSideCount
        val sideAllowance = if (prefs.pillAlignment == PillAlignment.CENTER) {
            bubbleAllowanceDp * 2f + 24f
        } else {
            bubbleAllowanceDp + 16f
        }
        val neededPx = kotlin.math.round((actualCompactDp + sideAllowance) * density).toInt()
        return neededPx.coerceAtMost(screenWidthPxFlow.value)
    }

    private fun computeExpandedWindowHeightPx(): Int {
        val density = serviceContext.resources.displayMetrics.density
        val fontScale = serviceContext.resources.configuration.fontScale
        val isLandscape = readIsLandscape(serviceContext.resources.configuration)
        val screenHeightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { windowManager.currentWindowMetrics.bounds.height() }
                .getOrDefault(serviceContext.resources.displayMetrics.heightPixels)
        } else {
            serviceContext.resources.displayMetrics.heightPixels
        }
        val screenWidthDp = (screenWidthPxFlow.value / density).coerceAtLeast(240f)
        val screenHeightDp = (screenHeightPx / density).coerceAtLeast(480f)
        val prefs = container.currentPreferences
        val state = container.activityManager.uiState.value
        val dims = AdaptivePillSizer.calculate(
            primary = state.primaryActivity,
            allActivities = state.activities,
            prefs = prefs,
            screenWidthDp = screenWidthDp,
            fontScale = fontScale,
            isLandscape = isLandscape,
            isDragMode = state.isDragTargetActive && prefs.enableSmartDrop,
            idleHubOpen = state.isIdleHubOpen && state.primaryActivity == null
        )
        val budgetDp = AdaptivePillSizer.computeWindowHeightBudgetDp(
            prefs = prefs,
            adaptiveHeightDp = maxOf(dims.heightDp, if (prefs.enableActivityHistory) 252f else dims.heightDp),
            screenHeightDp = screenHeightDp
        )
        val fallbackDp = OverlayBoundsManager.computeTightExpandedWindowHeightDp(prefs)
        val preferred = (maxOf(budgetDp, fallbackDp) * density).toInt()
        return preferred.coerceAtMost((screenHeightPx * 0.56f).toInt().coerceAtLeast(240))
    }

    private fun computeWindowX(prefs: IslandPreferences, isWideWindow: Boolean, density: Float): Int {
        if (isWideWindow) return 0
        val offsetPx = kotlin.math.round(prefs.horizontalOffsetDp * density).toInt()
        val edgePadPx = kotlin.math.round(8f * density).toInt()
        return when (prefs.pillAlignment) {
            PillAlignment.CENTER -> offsetPx
            PillAlignment.START -> edgePadPx + offsetPx
            PillAlignment.END -> edgePadPx - offsetPx
        }
    }

    private fun computeGravity(prefs: IslandPreferences): Int {
        val horizontal = when (prefs.pillAlignment) {
            PillAlignment.START -> Gravity.START
            PillAlignment.CENTER -> Gravity.CENTER_HORIZONTAL
            PillAlignment.END -> Gravity.END
        }
        return Gravity.TOP or horizontal
    }

    private fun createLayoutParams(
        prefs: IslandPreferences,
        targetWidthPx: Int,
        targetHeightPx: Int,
        isWideWindow: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ): WindowManager.LayoutParams {
        val density = serviceContext.resources.displayMetrics.density
        val flags = computeFlags(isReplyFocused, isTouchPassthrough)
        return WindowManager.LayoutParams(
            targetWidthPx,
            targetHeightPx,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = computeGravity(prefs)
            x = computeWindowX(prefs, isWideWindow, density)
            y = kotlin.math.round(prefs.topMarginDp * density).toInt()
            softInputMode = if (isReplyFocused) {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
            } else {
                WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun updateWindowLayoutParams(
        prefs: IslandPreferences,
        targetWidthPx: Int,
        targetHeightPx: Int,
        isWideWindow: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = serviceContext.resources.displayMetrics.density
        val newGravity = computeGravity(prefs)
        val newFlags = computeFlags(isReplyFocused, isTouchPassthrough)
        val newX = computeWindowX(prefs, isWideWindow, density)
        val newY = kotlin.math.round(prefs.topMarginDp * density).toInt()
        val newSoftInput = if (isReplyFocused) {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        }
        val key = WindowParamsKey(
            width = targetWidthPx,
            height = targetHeightPx,
            gravity = newGravity,
            flags = newFlags,
            x = newX,
            y = newY,
            softInputMode = newSoftInput
        )
        if (key == lastParamsKey) return
        lastParamsKey = key
        params.width = key.width
        params.height = key.height
        params.gravity = key.gravity
        params.flags = key.flags
        params.x = key.x
        params.y = key.y
        params.softInputMode = key.softInputMode
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun computeFlags(isReplyFocused: Boolean, isTouchPassthrough: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (!isReplyFocused) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (isTouchPassthrough) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        return flags
    }

    private fun readKeyguardLocked(): Boolean {
        return runCatching { keyguardManager?.isKeyguardLocked == true }.getOrDefault(false)
    }

    private fun readIsLandscape(config: Configuration): Boolean {
        return config.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

    private fun readScreenWidthPx(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { windowManager.currentWindowMetrics.bounds.width() }
                .getOrDefault(serviceContext.resources.displayMetrics.widthPixels)
        } else {
            serviceContext.resources.displayMetrics.widthPixels
        }.coerceAtLeast(320)
    }

    private fun createInteractionCallbacks() = object : IslandInteractionCallbacks {
        override fun onCollapse() {
            isReplyFocusedFlow.value = false
            container.activityManager.setAutoCollapsePaused(false)
            container.activityManager.collapse()
        }
        override fun onDismiss(activity: IslandActivity) {
            isReplyFocusedFlow.value = false
            container.activityManager.setAutoCollapsePaused(false)
            container.handleDismissActivity(activity)
        }
        override fun onClearAllNotifications() {
            isReplyFocusedFlow.value = false
            container.activityManager.clearNotificationsOnly()
        }
        override fun onSelectActivity(activityId: String) = container.activityManager.selectActivity(activityId)
        override fun onSwitchNext() = container.activityManager.switchActivity(1)
        override fun onTogglePinActivity(activityId: String) = container.activityManager.togglePinActivity(activityId)
        override fun onOpenSource(activity: IslandActivity) {
            isReplyFocusedFlow.value = false
            container.activityManager.setAutoCollapsePaused(false)
            container.activityManager.collapse()
            container.openActivitySource(activity)
        }
        override fun onTriggerNotificationAction(intent: PendingIntent?) {
            IslandNotificationListenerService.triggerPendingIntent(intent)
        }
        override fun onSendNotificationReply(
            alert: IslandActivity.NotificationAlert,
            action: NotificationActionItem,
            replyText: String
        ) {
            val sent = IslandNotificationListenerService.sendInlineReply(serviceContext, action, replyText)
            isReplyFocusedFlow.value = false
            container.activityManager.setAutoCollapsePaused(false)
            if (sent) {
                container.activityManager.collapse()
            }
        }
        override fun onReplyFocusChanged(focused: Boolean) {
            isReplyFocusedFlow.value = focused
            if (focused) {
                container.activityManager.setAutoCollapsePaused(true)
            } else {
                container.activityManager.restartAutoCollapse(container.currentPreferences.expandedAutoCollapseSec)
            }
        }
        override fun onMediaTogglePlayPause() = container.mediaIntegration.togglePlayPause()
        override fun onMediaNext() = container.mediaIntegration.skipToNext()
        override fun onMediaPrevious() = container.mediaIntegration.skipToPrevious()
        override fun onMediaSeekTo(positionMs: Long) = container.seekMediaTo(positionMs)
        override fun onMediaCustomAction(actionId: String) {
            container.mediaIntegration.performCustomAction(actionId)
        }
        override fun onMediaToggleShuffle() {
            container.mediaIntegration.toggleShuffle()
        }
        override fun onMediaCycleRepeat() {
            container.mediaIntegration.cycleRepeatMode()
        }
        override fun onMediaCycleSleepTimer() {
            container.mediaIntegration.cycleSleepTimer()
        }
        override fun onMediaSetCustomSleepTimer(seconds: Int) {
            container.mediaIntegration.setSleepTimerSeconds(seconds)
        }
        override fun onMediaSkipToQueueItem(queueId: Long) {
            container.mediaIntegration.skipToQueueItem(queueId)
        }
        override fun onMediaSearchAndPlay(query: String, targetApp: String?) {
            isReplyFocusedFlow.value = false
            container.activityManager.setAutoCollapsePaused(false)
            container.mediaIntegration.searchAndPlaySong(query, targetApp)
            container.activityManager.collapse()
        }
        override fun onTimerToggle() = container.timerIntegration.toggleTimer()
        override fun onTimerReset() = container.timerIntegration.resetTimer()
        override fun onTimerToggleById(id: String) = container.timerIntegration.toggleTimer(id)
        override fun onTimerResetById(id: String) = container.timerIntegration.resetTimer(id)
        override fun onCycleNotificationGroup(packageName: String, direction: Int) {
            container.activityManager.cycleNotificationInGroup(packageName, direction)
        }
        override fun onStopwatchToggle() = container.timerIntegration.toggleStopwatch()
        override fun onStopwatchLap() = container.timerIntegration.lapStopwatch()
        override fun onStopwatchReset() = container.timerIntegration.resetStopwatch()
        override fun onTurnOffFlashlight() {
            container.ringerAndFlashlightIntegration.turnOffFlashlight()
        }
        override fun onPerformSystemAction(action: String) {
            container.activityManager.collapse()
            when (action) {
                "screenshot" -> IslandAccessibilityService.takeScreenshot()
                "lock" -> IslandAccessibilityService.lockScreen()
                "shade" -> IslandAccessibilityService.openNotificationShade()
            }
        }
        override fun onCloseContextMenu() = container.activityManager.setContextMenuVisible(false)
        override fun onCopyText(label: String, text: String) = container.copyText(label, text)
        override fun onCallAnswer(call: IslandActivity.CallStatus) {
            container.callIntegration.answerCall()
        }
        override fun onCallEndOrDecline(call: IslandActivity.CallStatus) {
            container.callIntegration.endOrDeclineCall()
        }
        override fun onCallToggleSpeaker() {
            container.callIntegration.toggleSpeaker()
        }
        override fun onCallToggleMute() {
            container.callIntegration.toggleMute()
        }
        override fun onMuteApp(packageName: String) {
            container.mutePackageNotifications(packageName)
        }
        override fun onVolumeStep(delta: Int) {
            container.adjustVolumeStep(delta)
        }
        override fun onVolumeToggleMute() {
            container.toggleVolumeMute()
        }
        override fun onSmartDropAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {
            container.clipboardAndDropIntegration.executeAction(action, activity)
        }
        override fun onReopenPinnedDrop(item: PinnedDropItem) {
            container.clipboardAndDropIntegration.reopenPinnedItem(item)
        }
        override fun onRemovePinnedDrop(id: String) {
            container.clipboardAndDropIntegration.removePinnedDrop(id)
        }
        override fun onAiLaunchVoice() {
            container.activityManager.collapse()
            container.openAiScreen(startLive = false, autoListen = true)
        }
        override fun onAiLaunchLive() {
            container.activityManager.collapse()
            container.openAiScreen(startLive = true, autoListen = false)
        }
        override fun onAiToggleMute() {
            container.geminiLiveClient.toggleMute()
        }
        override fun onAiStop() {
            container.geminiLiveClient.stopSession()
            container.geminiAgentEngine.stopAndClearCard()
        }
    }

    private data class DeviceSnapshot(
        val replyFocused: Boolean,
        val isLocked: Boolean,
        val isLandscape: Boolean,
        val foregroundPackage: String?,
        val isFingerDragActive: Boolean
    )

    private data class WindowParamsKey(
        val width: Int,
        val height: Int,
        val gravity: Int,
        val flags: Int,
        val x: Int,
        val y: Int,
        val softInputMode: Int
    )

    private data class LayoutSnapshot(
        val prefs: IslandPreferences,
        val displayState: IslandDisplayState,
        val hasActivity: Boolean,
        val hasSecondary: Boolean,
        val isDragTargetActive: Boolean,
        val isIdleHubOpen: Boolean,
        val replyFocused: Boolean,
        val isLocked: Boolean,
        val isLandscape: Boolean,
        val foregroundPackage: String?,
        val isFingerDragActive: Boolean
    )

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        override val viewModelStore: ViewModelStore
            get() = store

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }

        fun clearStore() {
            store.clear()
        }
    }
}
