package com.example.dynamicisland.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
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
import androidx.core.app.NotificationCompat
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
import com.example.MainActivity
import com.example.R
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.core.DynamicIslandApplication
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.ui.theme.DynamicIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.function.Consumer

class IslandOverlayService : Service() {

    private lateinit var container: AppContainer
    private lateinit var windowManager: WindowManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var overlayView: ComposeView? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var stateObserverJob: Job? = null
    private var crossWindowBlurEnabled: Boolean = false
    private var blurEnabledListener: Consumer<Boolean>? = null

    override fun onCreate() {
        super.onCreate()
        container = (applicationContext as DynamicIslandApplication).container
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            crossWindowBlurEnabled = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
            val listener = Consumer<Boolean> { enabled ->
                crossWindowBlurEnabled = enabled
                val state = container.activityManager.uiState.value
                val prefs = container.currentPreferences
                updateWindowLayoutParams(
                    prefs = prefs,
                    isExpanded = state.displayState == IslandDisplayState.EXPANDED,
                    isDragTargetActive = state.isDragTargetActive && prefs.enableSmartDrop
                )
            }
            blurEnabledListener = listener
            runCatching { windowManager.addCrossWindowBlurEnabledListener(mainExecutor, listener) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            container.setOverlayServiceStatus(false, "Overlay permission is not granted")
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        container.startCoreIntegrations()
        attachOverlayIfNeeded()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val state = container.activityManager.uiState.value
        val prefs = container.currentPreferences
        updateWindowLayoutParams(
            prefs = prefs,
            isExpanded = state.displayState == IslandDisplayState.EXPANDED,
            isDragTargetActive = state.isDragTargetActive && prefs.enableSmartDrop
        )
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurEnabledListener?.let { listener ->
                runCatching { windowManager.removeCrossWindowBlurEnabledListener(listener) }
            }
            blurEnabledListener = null
        }
        stateObserverJob?.cancel()
        detachOverlaySafely()
        container.setOverlayServiceStatus(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            FGS_CHANNEL_ID,
            getString(R.string.fgs_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.fgs_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val tapIntent = PendingIntent.getActivity(
            this,
            1001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, FGS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.fgs_notification_title))
            .setContentText(getString(R.string.fgs_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(tapIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                FGS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(FGS_NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) {
            container.setOverlayServiceStatus(true)
            return
        }
        if (!Settings.canDrawOverlays(this)) return

        val lifecycleOwner = OverlayLifecycleOwner().apply {
            performRestore()
            handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            handleLifecycleEvent(Lifecycle.Event.ON_START)
            handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        overlayLifecycleOwner = lifecycleOwner

        val prefs = container.currentPreferences
        val params = createLayoutParams(prefs, isExpanded = false)
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)

            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE &&
                    container.activityManager.uiState.value.displayState == IslandDisplayState.EXPANDED
                ) {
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
                val callbacks = remember { createInteractionCallbacks() }
                val isSystemDark = isSystemInDarkTheme()

                DynamicIslandTheme {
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
                            systemDarkTheme = isSystemDark,
                            onTapToggleExpand = {
                                container.activityManager.toggleExpanded(currentPrefs.autoHideDurationSec)
                            },
                            onLongPressContextMenu = {
                                container.activityManager.setContextMenuVisible(!uiState.showContextMenu)
                            },
                            onSwipeSwitchActivity = { direction ->
                                container.activityManager.switchActivity(direction)
                            },
                            onSwipeDismiss = {
                                uiState.primaryActivity?.let { container.handleDismissActivity(it) }
                            }
                        )
                    }
                }
            }
        }

        val attached = runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            container.setOverlayServiceStatus(true)
        }.onFailure { err ->
            container.setOverlayServiceStatus(false, err.message ?: "Window attach failed")
            lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            overlayLifecycleOwner = null
        }.isSuccess

        if (attached) {
            observeLayoutChanges()
        }
    }

    private fun observeLayoutChanges() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            combine(
                container.preferencesState,
                container.activityManager.uiState
            ) { prefs, state ->
                Triple(
                    prefs,
                    state.displayState == IslandDisplayState.EXPANDED,
                    state.isDragTargetActive && prefs.enableSmartDrop
                )
            }.collect { (prefs, isExpanded, isDragTargetActive) ->
                updateWindowLayoutParams(prefs, isExpanded, isDragTargetActive)
            }
        }
    }

    private fun createLayoutParams(
        prefs: IslandPreferences,
        isExpanded: Boolean,
        isDragTargetActive: Boolean = false
    ): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        return WindowManager.LayoutParams(
            if (isExpanded || isDragTargetActive) {
                WindowManager.LayoutParams.MATCH_PARENT
            } else {
                WindowManager.LayoutParams.WRAP_CONTENT
            },
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (prefs.horizontalOffsetDp * density).toInt()
            y = (prefs.topMarginDp * density).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            applyBackdropBlur(this, prefs, isExpanded || isDragTargetActive)
        }
    }

    private fun updateWindowLayoutParams(
        prefs: IslandPreferences,
        isExpanded: Boolean,
        isDragTargetActive: Boolean = false
    ) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = resources.displayMetrics.density
        val useWide = isExpanded || isDragTargetActive
        params.width = if (useWide) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            WindowManager.LayoutParams.WRAP_CONTENT
        }
        params.x = (prefs.horizontalOffsetDp * density).toInt()
        params.y = (prefs.topMarginDp * density).toInt()
        applyBackdropBlur(params, prefs, useWide)
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun applyBackdropBlur(
        params: WindowManager.LayoutParams,
        prefs: IslandPreferences,
        isExpanded: Boolean
    ) {
        val shouldBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            isExpanded &&
            prefs.enableBackdropBlur &&
            prefs.stylePreset != IslandStylePreset.AMOLED &&
            crossWindowBlurEnabled

        if (shouldBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val tokens = LiquidGlassEngine.resolveTokens(
                displayState = IslandDisplayState.EXPANDED,
                activity = container.activityManager.uiState.value.primaryActivity,
                prefs = prefs,
                systemDarkTheme = isSystemDark
            )
            @Suppress("DEPRECATION")
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            params.blurBehindRadius = tokens.blurRadiusPx.coerceIn(0, 36)
        } else {
            @Suppress("DEPRECATION")
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.blurBehindRadius = 0
            }
        }
    }

    private fun detachOverlaySafely() {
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
    }

    private fun createInteractionCallbacks() = object : IslandInteractionCallbacks {
        override fun onCollapse() = container.activityManager.collapse()
        override fun onDismiss(activity: IslandActivity) = container.handleDismissActivity(activity)
        override fun onSelectActivity(activityId: String) = container.activityManager.selectActivity(activityId)
        override fun onSwitchNext() = container.activityManager.switchActivity(1)
        override fun onOpenSource(activity: IslandActivity) {
            container.activityManager.collapse()
            container.openActivitySource(activity)
        }
        override fun onTriggerNotificationAction(intent: PendingIntent?) {
            IslandNotificationListenerService.triggerPendingIntent(intent)
        }
        override fun onMediaTogglePlayPause() = container.mediaIntegration.togglePlayPause()
        override fun onMediaNext() = container.mediaIntegration.skipToNext()
        override fun onMediaPrevious() = container.mediaIntegration.skipToPrevious()
        override fun onMediaSeekTo(positionMs: Long) = container.seekMediaTo(positionMs)
        override fun onTimerToggle() = container.timerIntegration.toggleTimer()
        override fun onTimerReset() = container.timerIntegration.resetTimer()
        override fun onStopwatchToggle() = container.timerIntegration.toggleStopwatch()
        override fun onStopwatchLap() = container.timerIntegration.lapStopwatch()
        override fun onStopwatchReset() = container.timerIntegration.resetStopwatch()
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

    companion object {
        private const val FGS_CHANNEL_ID = "dynamic_island_overlay_channel"
        private const val FGS_NOTIFICATION_ID = 1042
    }
}
