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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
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
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.NotificationActionItem
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.utils.CutoutHelper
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
    private var lastWasWide: Boolean = false

    private var screenReceiverRegistered: Boolean = false

    private val isReplyFocusedFlow = MutableStateFlow(false)
    private val isDeviceLockedFlow = MutableStateFlow(readKeyguardLocked())
    private val isLandscapeFlow = MutableStateFlow(readIsLandscape(serviceContext.resources.configuration))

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

        val prefs = container.currentPreferences
        val params = createLayoutParams(
            prefs = prefs,
            useWide = false,
            isExpanded = false,
            isReplyFocused = false,
            isTouchPassthrough = false
        )
        layoutParams = params

        val composeView = ComposeView(serviceContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)

            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    container.currentPreferences.tapOutsideToCollapse &&
                    container.activityManager.uiState.value.displayState == IslandDisplayState.EXPANDED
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
                val callbacks = remember { createInteractionCallbacks() }
                val isSystemDark = isSystemInDarkTheme()

                val isDragMode = uiState.isDragTargetActive && currentPrefs.enableSmartDrop
                val hideForLock = isLocked && !currentPrefs.showOnLockScreen
                val hideForLandscape = isLandscape && currentPrefs.hideInLandscape && !isDragMode
                val hideForIdle = currentPrefs.hideWhenIdle && uiState.primaryActivity == null && !isDragMode
                val hideForApp = currentPrefs.autoHideInAppsEnabled &&
                    foregroundPkg != null &&
                    currentPrefs.hiddenInPackages.contains(foregroundPkg) &&
                    !isDragMode
                val suppressCompletely = hideForLock || hideForLandscape || hideForIdle || hideForApp
                val redactSensitive = isLocked && currentPrefs.showOnLockScreen && currentPrefs.hideSensitiveOnLockScreen

                DynamicIslandTheme {
                    if (!suppressCompletely) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            DynamicIslandView(
                                uiState = uiState,
                                prefs = currentPrefs,
                                callbacks = callbacks,
                                systemDarkTheme = true,
                                redactSensitiveContent = redactSensitive,
                                accessibilityActionsAvailable = accessibilityActive,
                                onTapToggleExpand = {
                                    val delaySec = if (currentPrefs.expandedAutoCollapseSec > 0) {
                                        currentPrefs.expandedAutoCollapseSec
                                    } else {
                                        currentPrefs.autoHideDurationSec
                                    }
                                    container.activityManager.toggleExpanded(delaySec)
                                },
                                onIdleTapOpenApp = {
                                    val launch = serviceContext.packageManager.getLaunchIntentForPackage(serviceContext.packageName)
                                    if (launch != null) {
                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        runCatching { serviceContext.startActivity(launch) }
                                    }
                                },
                                onDoubleTapOpenSource = {
                                    if (currentPrefs.doubleTapOpensApp) {
                                        uiState.primaryActivity?.let { primary ->
                                            container.activityManager.collapse()
                                            container.openActivitySource(primary)
                                        }
                                    }
                                },
                                onLongPressContextMenu = {
                                    container.activityManager.setContextMenuVisible(!uiState.showContextMenu)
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
        refreshLayoutParams()
    }

    fun detachSafely() {
        stateObserverJob?.cancel()
        stateObserverJob = null
        collapseShrinkJob?.cancel()
        collapseShrinkJob = null
        lastWasWide = false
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
                IslandAccessibilityService.foregroundPackage
            ) { replyFocused, locked, landscape, fgPkg ->
                DeviceSnapshot(replyFocused, locked, landscape, fgPkg)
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
                    isDragTargetActive = state.isDragTargetActive,
                    replyFocused = dev.replyFocused,
                    isLocked = dev.isLocked,
                    isLandscape = dev.isLandscape,
                    foregroundPackage = dev.foregroundPackage
                )
            }.collect { snap ->
                val isDragMode = snap.isDragTargetActive && snap.prefs.enableSmartDrop
                val isExpanded = snap.displayState == IslandDisplayState.EXPANDED && snap.hasActivity
                val hideForLock = snap.isLocked && !snap.prefs.showOnLockScreen
                val hideForLandscape = snap.isLandscape && snap.prefs.hideInLandscape && !isDragMode
                val hideForIdle = snap.prefs.hideWhenIdle && !snap.hasActivity && !isDragMode
                val hideForApp = snap.prefs.autoHideInAppsEnabled &&
                    snap.foregroundPackage != null &&
                    snap.prefs.hiddenInPackages.contains(snap.foregroundPackage) &&
                    !isDragMode
                val suppress = hideForLock || hideForLandscape || hideForIdle || hideForApp
                val wantWide = !suppress && (isExpanded || isDragMode)
                applyWidthTransition(
                    prefs = snap.prefs,
                    wantWide = wantWide,
                    isExpanded = wantWide,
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
        val isExpanded = state.displayState == IslandDisplayState.EXPANDED && state.primaryActivity != null
        val hideForApp = prefs.autoHideInAppsEnabled &&
            fgPkg != null &&
            prefs.hiddenInPackages.contains(fgPkg) &&
            !isDragMode
        val suppress = (isDeviceLockedFlow.value && !prefs.showOnLockScreen) ||
            (isLandscapeFlow.value && prefs.hideInLandscape && !isDragMode) ||
            (prefs.hideWhenIdle && state.primaryActivity == null && !isDragMode) ||
            hideForApp
        val wantWide = !suppress && (isExpanded || isDragMode)
        applyWidthTransition(
            prefs = prefs,
            wantWide = wantWide,
            isExpanded = wantWide,
            isReplyFocused = !suppress && isReplyFocusedFlow.value && isExpanded,
            isTouchPassthrough = suppress
        )
    }

    private fun applyWidthTransition(
        prefs: IslandPreferences,
        wantWide: Boolean,
        isExpanded: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ) {
        if (wantWide) {
            collapseShrinkJob?.cancel()
            collapseShrinkJob = null
            lastWasWide = true
            updateWindowLayoutParams(prefs, true, isExpanded, isReplyFocused, isTouchPassthrough)
        } else if (lastWasWide && !isTouchPassthrough) {
            // Keep window MATCH_PARENT briefly so the collapse spring finishes without horizontal clipping.
            updateWindowLayoutParams(prefs, true, false, false, false)
            collapseShrinkJob?.cancel()
            val delayMs = if (prefs.reducedMotion) 120L else (320f / prefs.animationSpeed.coerceIn(0.6f, 1.6f)).toLong()
            collapseShrinkJob = scope.launch {
                delay(delayMs)
                lastWasWide = false
                updateWindowLayoutParams(
                    prefs = container.currentPreferences,
                    useWide = false,
                    isExpanded = false,
                    isReplyFocused = false,
                    isTouchPassthrough = false
                )
            }
        } else {
            collapseShrinkJob?.cancel()
            collapseShrinkJob = null
            lastWasWide = false
            updateWindowLayoutParams(prefs, false, false, false, isTouchPassthrough)
        }
    }

    private fun createLayoutParams(
        prefs: IslandPreferences,
        useWide: Boolean,
        isExpanded: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ): WindowManager.LayoutParams {
        val density = serviceContext.resources.displayMetrics.density
        val flags = computeFlags(isReplyFocused, isTouchPassthrough)
        return WindowManager.LayoutParams(
            if (useWide) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (prefs.horizontalOffsetDp * density).toInt()
            y = (prefs.topMarginDp * density).toInt()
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
        useWide: Boolean,
        isExpanded: Boolean,
        isReplyFocused: Boolean,
        isTouchPassthrough: Boolean
    ) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = serviceContext.resources.displayMetrics.density
        params.width = if (useWide) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        params.flags = computeFlags(isReplyFocused, isTouchPassthrough)
        params.x = (prefs.horizontalOffsetDp * density).toInt()
        params.y = (prefs.topMarginDp * density).toInt()
        params.softInputMode = if (isReplyFocused) {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        } else {
            WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED
        }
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
        override fun onSelectActivity(activityId: String) = container.activityManager.selectActivity(activityId)
        override fun onSwitchNext() = container.activityManager.switchActivity(1)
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
            container.activityManager.setAutoCollapsePaused(focused)
        }
        override fun onMediaTogglePlayPause() = container.mediaIntegration.togglePlayPause()
        override fun onMediaNext() = container.mediaIntegration.skipToNext()
        override fun onMediaPrevious() = container.mediaIntegration.skipToPrevious()
        override fun onMediaSeekTo(positionMs: Long) = container.seekMediaTo(positionMs)
        override fun onMediaCustomAction(actionId: String) {
            container.mediaIntegration.performCustomAction(actionId)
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
        override fun onSmartDropAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {
            container.clipboardAndDropIntegration.executeAction(action, activity)
        }
        override fun onReopenPinnedDrop(item: PinnedDropItem) {
            container.clipboardAndDropIntegration.reopenPinnedItem(item)
        }
        override fun onRemovePinnedDrop(id: String) {
            container.clipboardAndDropIntegration.removePinnedDrop(id)
        }
    }

    private data class DeviceSnapshot(
        val replyFocused: Boolean,
        val isLocked: Boolean,
        val isLandscape: Boolean,
        val foregroundPackage: String?
    )

    private data class LayoutSnapshot(
        val prefs: IslandPreferences,
        val displayState: IslandDisplayState,
        val hasActivity: Boolean,
        val isDragTargetActive: Boolean,
        val replyFocused: Boolean,
        val isLocked: Boolean,
        val isLandscape: Boolean,
        val foregroundPackage: String?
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
