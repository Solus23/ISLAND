package com.example.dynamicisland.services

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Optional elevated overlay service for third-party/sideloaded installations.
 *
 * Uses TYPE_ACCESSIBILITY_OVERLAY so Dynamic Island renders above the status bar,
 * lock screen, and more system windows than TYPE_APPLICATION_OVERLAY without requiring root.
 * Configured with `canRetrieveWindowContent="false"`—it never reads screen text or passwords.
 */
class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlayHost: IslandOverlayHost? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isRunning.value = true

        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        overlayHost = IslandOverlayHost(
            serviceContext = this,
            container = container,
            scope = serviceScope,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            layerLabel = "Elevated (Accessibility)",
            onStatusChanged = { running, layer, error ->
                _isOverlayAttached.value = running
                container.setOverlayServiceStatus(running, layer, error)
            }
        )
        container.permissionManager.refresh()
        container.syncOverlayServiceState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Privacy-safe: inspect package name only; window content reading stays disabled.
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()?.trim()
            if (!pkg.isNullOrEmpty() && pkg != packageName) {
                _foregroundPackage.value = pkg
            }
        }
    }

    override fun onInterrupt() {
        // Required override; no speech feedback is active.
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayHost?.onConfigurationChanged(newConfig)
    }

    fun attachElevatedOverlay(): Boolean {
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return false
        container.startCoreIntegrations()
        return overlayHost?.attachIfNeeded() == true
    }

    fun detachElevatedOverlay() {
        overlayHost?.detachSafely()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        overlayHost?.detachSafely()
        overlayHost = null
        _isOverlayAttached.value = false
        _isRunning.value = false
        _foregroundPackage.value = null
        instanceRef = null
        val container = (applicationContext as? DynamicIslandApplication)?.container
        container?.permissionManager?.refresh()
        if (container != null && container.currentPreferences.islandEnabled) {
            container.syncOverlayServiceState()
        }
        serviceScope.cancel()
    }

    companion object {
        private var instanceRef: WeakReference<IslandAccessibilityService>? = null

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _isOverlayAttached = MutableStateFlow(false)
        val isOverlayAttached: StateFlow<Boolean> = _isOverlayAttached.asStateFlow()

        private val _foregroundPackage = MutableStateFlow<String?>(null)
        val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

        fun attachIfActive(): Boolean {
            return instanceRef?.get()?.attachElevatedOverlay() == true
        }

        fun detachIfActive() {
            instanceRef?.get()?.detachElevatedOverlay()
        }

        fun takeScreenshot(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return runCatching {
                instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) == true
            }.getOrDefault(false)
        }

        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return runCatching {
                instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
            }.getOrDefault(false)
        }

        fun openNotificationShade(): Boolean {
            return runCatching {
                instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) == true
            }.getOrDefault(false)
        }
    }
}
