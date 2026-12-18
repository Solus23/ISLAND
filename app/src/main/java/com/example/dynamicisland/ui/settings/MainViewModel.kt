package com.example.dynamicisland.ui.settings

import android.app.PendingIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.DiagnosticsReport
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.utils.DeviceCompatibilityInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    val preferences: StateFlow<IslandPreferences> = container.preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = IslandPreferences()
        )

    val islandUiState: StateFlow<IslandUiState> = container.activityManager.uiState
    val permissions: StateFlow<PermissionSnapshot> = container.permissionManager.permissions
    val overlayRunning: StateFlow<Boolean> = container.overlayRunning
    val lastOverlayError: StateFlow<String?> = container.lastOverlayError
    val notificationListenerConnected: StateFlow<Boolean> = IslandNotificationListenerService.isConnected

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    val islandCallbacks = object : IslandInteractionCallbacks {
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
        override fun onTimerToggle() = container.timerIntegration.toggleTimer()
        override fun onTimerReset() = container.timerIntegration.resetTimer()
        override fun onStopwatchToggle() = container.timerIntegration.toggleStopwatch()
        override fun onStopwatchLap() = container.timerIntegration.lapStopwatch()
        override fun onStopwatchReset() = container.timerIntegration.resetStopwatch()
        override fun onCloseContextMenu() = container.activityManager.setContextMenuVisible(false)
    }

    fun refreshPermissions() {
        container.permissionManager.refresh()
        val prefs = container.currentPreferences
        if (prefs.islandEnabled && container.permissionManager.readSnapshot().overlayGranted) {
            container.syncOverlayServiceState(prefs)
        }
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !container.permissionManager.readSnapshot().overlayGranted) {
                _statusBannerMessage.value = "Grant 'Display Over Other Apps' permission to enable the floating overlay."
                return@launch
            }
            container.preferencesRepository.updatePreferences { it.copy(islandEnabled = enabled) }
        }
    }

    fun updatePreferences(transform: (IslandPreferences) -> IslandPreferences) {
        viewModelScope.launch {
            container.preferencesRepository.updatePreferences(transform)
        }
    }

    fun resetPreferences() {
        viewModelScope.launch {
            container.preferencesRepository.resetPreferences()
            _statusBannerMessage.value = "Preferences reset to defaults."
        }
    }

    fun sendTestNotification() {
        val posted = container.testNotificationHelper.sendTestNotification()
        if (!posted) {
            _statusBannerMessage.value = "Notification permission is required to post a test system notification."
        } else if (!notificationListenerConnected.value) {
            // Also show an in-preview alert labeled clearly as Preview until Notification Listener is connected
            container.activityManager.upsertActivity(
                IslandActivity.NotificationAlert(
                    id = "preview_test_notif",
                    notificationKey = "preview_test_notif",
                    packageName = "com.example",
                    appName = "Preview Alert",
                    title = "Live Flight Update",
                    text = "Grant Notification Access for external app alerts",
                    timestampMs = System.currentTimeMillis(),
                    isClearable = true,
                    priority = ActivityPriority.HIGH
                ),
                autoDismissAfterMs = 8000L
            )
            _statusBannerMessage.value = "Test notification posted! Grant Notification Access to bridge all apps."
        } else {
            _statusBannerMessage.value = "Test system notification sent to Dynamic Island."
        }
    }

    fun startDemoTimer(durationSeconds: Int = 45) {
        container.timerIntegration.startTimer(durationSeconds * 1000L, label = "Timer")
    }

    fun startDemoStopwatch() {
        container.timerIntegration.startStopwatch()
    }

    fun togglePreviewMediaCard() {
        val existing = islandUiState.value.activities
            .firstOrNull { it.id == "preview_media_demo" }
        if (existing != null) {
            container.activityManager.removeActivity("preview_media_demo")
        } else {
            container.activityManager.upsertActivity(
                IslandActivity.MediaPlayback(
                    id = "preview_media_demo",
                    title = "Midnight Glass",
                    artist = "Interactive Preview",
                    album = "Preview Stage",
                    appName = "Preview Player",
                    packageName = "com.example",
                    isPlaying = true,
                    durationMs = 214_000L,
                    positionMs = 68_000L,
                    priority = ActivityPriority.MEDIUM
                )
            )
        }
    }

    fun toggleIslandExpanded() {
        container.activityManager.toggleExpanded(preferences.value.autoHideDurationSec)
    }

    fun collapseIsland() {
        container.activityManager.collapse()
    }

    fun toggleContextMenu() {
        container.activityManager.setContextMenuVisible(!islandUiState.value.showContextMenu)
    }

    fun switchActivity(direction: Int) {
        container.activityManager.switchActivity(direction)
    }

    fun dismissPrimaryActivity() {
        islandUiState.value.primaryActivity?.let { container.handleDismissActivity(it) }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                container.permissionManager.queryLaunchableApps()
            }
            _installedApps.value = apps
        }
    }

    fun toggleAllowedPackage(packageName: String) {
        updatePreferences { prefs ->
            val nextSet = prefs.allowedNotificationPackages.toMutableSet()
            if (nextSet.contains(packageName)) nextSet.remove(packageName) else nextSet.add(packageName)
            prefs.copy(filterAllApps = false, allowedNotificationPackages = nextSet)
        }
    }

    fun clearBannerMessage() {
        _statusBannerMessage.value = null
    }

    fun getOverlayPermissionIntent() = container.permissionManager.createOverlayPermissionIntent()
    fun getNotificationListenerIntent() = container.permissionManager.createNotificationListenerSettingsIntent()
    fun getBatterySettingsIntent() = container.permissionManager.createBatterySettingsIntent()
    fun getAppDetailsIntent() = container.permissionManager.createAppDetailsIntent()

    fun buildDiagnosticsReport(): DiagnosticsReport {
        val state = islandUiState.value
        return DiagnosticsReport(
            androidVersion = DeviceCompatibilityInfo.androidVersion,
            apiLevel = DeviceCompatibilityInfo.apiLevel,
            manufacturer = DeviceCompatibilityInfo.manufacturer,
            model = DeviceCompatibilityInfo.model,
            oemGuidance = DeviceCompatibilityInfo.getOemGuidance(),
            overlayServiceRunning = overlayRunning.value,
            notificationListenerConnected = notificationListenerConnected.value,
            activeActivityCount = state.activities.size,
            activePrimaryType = state.primaryActivity?.type?.name ?: "NONE",
            displayState = state.displayState.name,
            supportsRenderEffectBlur = DeviceCompatibilityInfo.supportsRenderEffectBlur,
            lastError = lastOverlayError.value
        )
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
