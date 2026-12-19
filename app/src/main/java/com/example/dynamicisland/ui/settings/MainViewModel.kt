package com.example.dynamicisland.ui.settings

import android.app.PendingIntent
import android.net.Uri
import android.view.DisplayCutout
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.DiagnosticsReport
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.NotificationActionItem
import com.example.dynamicisland.domain.model.NotificationHistoryEntry
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.domain.model.StyleProfile
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.engine.SmartActionType
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.services.IslandAccessibilityService
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.utils.CutoutHelper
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

    val packageName: String = container.appContext.packageName

    val preferences: StateFlow<IslandPreferences> = container.preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = IslandPreferences()
        )

    val islandUiState: StateFlow<IslandUiState> = container.activityManager.uiState
    val permissions: StateFlow<PermissionSnapshot> = container.permissionManager.permissions
    val overlayRunning: StateFlow<Boolean> = container.overlayRunning
    val overlayLayerLabel: StateFlow<String> = container.overlayLayerLabel
    val cutoutSummary: StateFlow<String> = container.cutoutSummary
    val lastOverlayError: StateFlow<String?> = container.lastOverlayError
    val notificationListenerConnected: StateFlow<Boolean> = IslandNotificationListenerService.isConnected
    val accessibilityRunning: StateFlow<Boolean> = IslandAccessibilityService.isRunning
    val notificationHistory: StateFlow<List<NotificationHistoryEntry>> =
        container.notificationHistoryRepository.history

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private var previewDropIndex = 0

    val islandCallbacks = object : IslandInteractionCallbacks {
        override fun onCollapse() {
            container.activityManager.setAutoCollapsePaused(false)
            container.activityManager.collapse()
        }
        override fun onDismiss(activity: IslandActivity) {
            container.activityManager.setAutoCollapsePaused(false)
            container.handleDismissActivity(activity)
        }
        override fun onSelectActivity(activityId: String) = container.activityManager.selectActivity(activityId)
        override fun onSwitchNext() = container.activityManager.switchActivity(1)
        override fun onOpenSource(activity: IslandActivity) {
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
            val sent = IslandNotificationListenerService.sendInlineReply(container.appContext, action, replyText)
            container.activityManager.setAutoCollapsePaused(false)
            if (sent) {
                container.activityManager.collapse()
                _statusBannerMessage.value = "Reply sent."
            } else {
                _statusBannerMessage.value = "Could not send reply for this notification."
            }
        }
        override fun onReplyFocusChanged(focused: Boolean) {
            container.activityManager.setAutoCollapsePaused(focused)
        }
        override fun onMediaTogglePlayPause() {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                container.activityManager.upsertActivity(
                    preview.copy(isPlaying = !preview.isPlaying, updatedAtMs = System.currentTimeMillis())
                )
            } else {
                container.mediaIntegration.togglePlayPause()
            }
        }
        override fun onMediaNext() = container.mediaIntegration.skipToNext()
        override fun onMediaPrevious() = container.mediaIntegration.skipToPrevious()
        override fun onMediaSeekTo(positionMs: Long) {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                container.activityManager.upsertActivity(
                    preview.copy(
                        positionMs = positionMs.coerceIn(0L, preview.durationMs.coerceAtLeast(0L)),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            } else {
                container.seekMediaTo(positionMs)
            }
        }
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
            val turnedOff = container.ringerAndFlashlightIntegration.turnOffFlashlight()
            if (!turnedOff) {
                _statusBannerMessage.value = "Unable to turn off flashlight on this device."
            }
        }
        override fun onPerformSystemAction(action: String) {
            container.activityManager.collapse()
            val ok = when (action) {
                "screenshot" -> IslandAccessibilityService.takeScreenshot()
                "lock" -> IslandAccessibilityService.lockScreen()
                "shade" -> IslandAccessibilityService.openNotificationShade()
                else -> false
            }
            if (!ok) {
                _statusBannerMessage.value = "Enable the Elevated Accessibility Overlay to run this quick action."
            }
        }
        override fun onCloseContextMenu() = container.activityManager.setContextMenuVisible(false)
        override fun onCopyText(label: String, text: String) {
            container.copyText(label, text)
            _statusBannerMessage.value = "Copied to clipboard."
        }
        override fun onCallAnswer(call: IslandActivity.CallStatus) {
            val ok = container.callIntegration.answerCall()
            if (!ok) _statusBannerMessage.value = "Open the phone app to answer (no call action exposed)."
        }
        override fun onCallEndOrDecline(call: IslandActivity.CallStatus) {
            val ok = container.callIntegration.endOrDeclineCall()
            if (!ok) _statusBannerMessage.value = "Open the phone app to end (no call action exposed)."
        }
        override fun onCallToggleSpeaker() {
            container.callIntegration.toggleSpeaker()
        }
        override fun onCallToggleMute() {
            container.callIntegration.toggleMute()
        }
        override fun onMuteApp(packageName: String) {
            container.mutePackageNotifications(packageName)
            _statusBannerMessage.value = "Muted notifications for this app."
        }
        override fun onVolumeStep(delta: Int) {
            container.adjustVolumeStep(delta)
        }
        override fun onVolumeToggleMute() {
            container.toggleVolumeMute()
        }
        override fun onSmartDropAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {
            container.clipboardAndDropIntegration.executeAction(action, activity)
            when (action.type) {
                SmartActionType.COPY_VALUE -> _statusBannerMessage.value = "Copied to clipboard."
                SmartActionType.PIN_TO_SHELF -> _statusBannerMessage.value = "Pinned to Transfer Shelf."
                else -> Unit
            }
        }
        override fun onReopenPinnedDrop(item: PinnedDropItem) {
            container.clipboardAndDropIntegration.reopenPinnedItem(item)
        }
        override fun onRemovePinnedDrop(id: String) {
            container.clipboardAndDropIntegration.removePinnedDrop(id)
        }
    }

    fun refreshPermissions() {
        container.permissionManager.refresh()
        val prefs = container.currentPreferences
        if (prefs.islandEnabled && container.permissionManager.readSnapshot().coreOverlayReady) {
            container.syncOverlayServiceState(prefs)
        }
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !container.permissionManager.readSnapshot().coreOverlayReady) {
                _statusBannerMessage.value = "Enable Elevated Overlay (Accessibility) or Standard Overlay first."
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
            container.restoreSystemHeadsUpIfModified()
            container.preferencesRepository.resetPreferences()
            _statusBannerMessage.value = "Preferences reset to defaults."
        }
    }

    fun applyStyleProfile(profile: StyleProfile) {
        updatePreferences { profile.applyTo(it) }
        _statusBannerMessage.value = "Applied ${profile.label} style profile."
    }

    fun applyCutoutProfile(profile: CutoutProfile) {
        val preset = when (profile) {
            CutoutProfile.GALAXY_A14_5G -> CutoutHelper.galaxyA145gPreset()
            CutoutProfile.CENTER_PUNCH_HOLE -> CutoutHelper.centerPunchHolePreset()
            CutoutProfile.AUTO -> container.detectCutoutCalibration(null)
            CutoutProfile.CUSTOM -> null
        }
        updatePreferences { prefs ->
            if (preset != null) {
                prefs.copy(
                    cutoutProfile = profile,
                    topMarginDp = preset.topMarginDp,
                    horizontalOffsetDp = preset.horizontalOffsetDp,
                    compactWidthDp = preset.compactWidthDp,
                    compactHeightDp = preset.compactHeightDp
                )
            } else {
                prefs.copy(cutoutProfile = profile)
            }
        }
        _statusBannerMessage.value = if (preset != null) {
            "Cutout profile: ${preset.summary}"
        } else {
            "Cutout profile set to Custom."
        }
    }

    fun toggleHiddenPackage(targetPackage: String) {
        updatePreferences { prefs ->
            val nextSet = prefs.hiddenInPackages.toMutableSet()
            if (nextSet.contains(targetPackage)) nextSet.remove(targetPackage) else nextSet.add(targetPackage)
            prefs.copy(autoHideInAppsEnabled = true, hiddenInPackages = nextSet)
        }
    }

    fun removeHistoryEntry(id: String) {
        viewModelScope.launch {
            container.notificationHistoryRepository.remove(id)
        }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            container.notificationHistoryRepository.clearAll()
            _statusBannerMessage.value = "Notification history cleared."
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val json = PreferencesBackupManager.exportToJson(container.currentPreferences)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    container.appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Unable to open destination file.")
                }
            }
            _statusBannerMessage.value = if (result.isSuccess) {
                "Settings backup exported."
            } else {
                "Backup failed: ${result.exceptionOrNull()?.message ?: "unknown error"}"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    container.appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read backup file.")
                }.mapCatching { raw ->
                    PreferencesBackupManager.importFromJson(raw, container.currentPreferences).getOrThrow()
                }
            }
            parsed.onSuccess { restored ->
                container.preferencesRepository.updatePreferences { restored }
                _statusBannerMessage.value = "Settings backup restored."
            }.onFailure { err ->
                _statusBannerMessage.value = "Import failed: ${err.message ?: "invalid backup"}"
            }
        }
    }

    fun autoAlignToCutout(fallbackCutout: DisplayCutout?) {
        val calibration = container.detectCutoutCalibration(fallbackCutout)
        updatePreferences { prefs ->
            prefs.copy(
                topMarginDp = calibration.topMarginDp,
                horizontalOffsetDp = calibration.horizontalOffsetDp,
                compactWidthDp = calibration.compactWidthDp,
                compactHeightDp = calibration.compactHeightDp
            )
        }
        _statusBannerMessage.value = "Aligned: ${calibration.summary}"
    }

    fun toggleSuppressHeadsUp(enabled: Boolean) {
        if (!container.permissionManager.readSnapshot().writeSecureSettingsGranted) {
            _statusBannerMessage.value = "Run the one-time ADB Secure Settings command first."
            return
        }
        viewModelScope.launch {
            container.preferencesRepository.updatePreferences { it.copy(suppressSystemHeadsUp = enabled) }
            val updated = container.currentPreferences.copy(suppressSystemHeadsUp = enabled)
            val ok = if (enabled) container.applyHeadsUpPreference(updated) else container.restoreSystemHeadsUpIfModified()
            _statusBannerMessage.value = when {
                !ok -> "Could not update system popup setting."
                enabled -> "Duplicate system popups muted while island is active."
                else -> "Standard system popups restored."
            }
        }
    }

    fun restoreSystemHeadsUp() {
        viewModelScope.launch {
            val ok = container.restoreSystemHeadsUpIfModified()
            container.preferencesRepository.updatePreferences { it.copy(suppressSystemHeadsUp = false) }
            _statusBannerMessage.value = if (ok) {
                "System heads-up popups restored."
            } else {
                "Secure Settings permission is required to modify system popups."
            }
        }
    }

    fun runSelfHealBridges() {
        val ok = container.attemptSelfHealIfGranted()
        _statusBannerMessage.value = if (ok) {
            "Verified and repaired Notification & Accessibility bindings."
        } else {
            "Grant WRITE_SECURE_SETTINGS via ADB first to auto-repair bridges."
        }
    }

    fun reconnectNotificationBridge() {
        container.requestNotificationListenerRebind()
        container.permissionManager.refresh()
        _statusBannerMessage.value = "Requested notification bridge reconnect."
    }

    fun copyCommandToClipboard(label: String, command: String) {
        container.copyText(label, command)
        _statusBannerMessage.value = "Copied $label."
    }

    fun sendTestNotification() {
        val posted = container.testNotificationHelper.sendTestNotification()
        if (!posted) {
            _statusBannerMessage.value = "Notification permission is required to post a test system notification."
        } else if (!notificationListenerConnected.value) {
            container.activityManager.upsertActivity(
                IslandActivity.NotificationAlert(
                    id = "preview_test_notif",
                    notificationKey = "preview_test_notif",
                    packageName = packageName,
                    appName = "Preview Alert",
                    title = "Live Flight Update",
                    text = "Grant Notification Access for external app alerts",
                    timestampMs = System.currentTimeMillis(),
                    isClearable = true,
                    priority = ActivityPriority.HIGH
                ),
                autoDismissAfterMs = 8000L
            )
            _statusBannerMessage.value = "Test notification posted! Grant Notification Bridge to receive all apps."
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
                    title = "Midnight Pulse",
                    artist = "Interactive Preview",
                    album = "Preview Stage",
                    appName = "Preview Player",
                    packageName = packageName,
                    isPlaying = true,
                    durationMs = 214_000L,
                    positionMs = 68_000L,
                    priority = ActivityPriority.MEDIUM
                )
            )
        }
    }

    fun pasteClipboardToIsland() {
        val handled = container.clipboardAndDropIntegration.inspectClipboard(expandImmediately = true)
        if (!handled) {
            _statusBannerMessage.value = if (!preferences.value.enableSmartDrop) {
                "Enable Origin Super Drop in Activities to paste items into the island."
            } else {
                "Clipboard is empty or has no readable text."
            }
        }
    }

    fun triggerPreviewSmartDrop() {
        if (!preferences.value.enableSmartDrop) {
            _statusBannerMessage.value = "Enable Origin Super Drop in Activities first."
            return
        }
        val samples = listOf(
            "Your verification code is 482910",
            "https://developer.android.com/jetpack/compose",
            "1600 Amphitheatre Parkway, Mountain View",
            "+1 (650) 555-0194",
            "Flight EK 204 boarding at Gate B14"
        )
        val payload = samples[previewDropIndex % samples.size]
        previewDropIndex++
        container.clipboardAndDropIntegration.handleDroppedText(
            rawText = payload,
            sourceLabel = "Origin Preview",
            expandImmediately = true
        )
    }

    fun togglePreviewLiveDelivery() {
        if (!preferences.value.enableLiveProgress) {
            _statusBannerMessage.value = "Enable Live Journey & Order Tracker in Activities first."
            return
        }
        val existing = islandUiState.value.activities
            .firstOrNull { it.id == "preview_live_delivery" }
        if (existing != null) {
            container.activityManager.removeActivity("preview_live_delivery")
        } else {
            container.activityManager.upsertActivity(
                IslandActivity.LiveProgressActivity(
                    id = "preview_live_delivery",
                    journeyKind = JourneyKind.DELIVERY,
                    title = "Artisan Coffee Order",
                    subtitle = "Courier is 0.4 km away • Preview",
                    etaLabel = "4 min",
                    progress = 0.72f,
                    appName = "Preview Delivery",
                    packageName = packageName,
                    priority = ActivityPriority.HIGH,
                    updatedAtMs = System.currentTimeMillis()
                ),
                selectImmediately = true
            )
        }
    }

    fun toggleIslandExpanded() {
        container.activityManager.toggleExpanded(preferences.value.expandedAutoCollapseSec)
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
    fun getAccessibilitySettingsIntent() = container.permissionManager.createAccessibilitySettingsIntent()
    fun getDeveloperOptionsIntent() = container.permissionManager.createDeveloperOptionsIntent()
    fun getDirectIgnoreBatteryIntent() = container.permissionManager.createDirectIgnoreBatteryOptimizationIntent()
    fun getBatterySettingsIntent() = container.permissionManager.createBatterySettingsIntent()
    fun getOemAutoStartIntent() = container.permissionManager.createOemAutoStartIntent()
    fun getAppDetailsIntent() = container.permissionManager.createAppDetailsIntent()

    fun buildDiagnosticsReport(): DiagnosticsReport {
        val state = islandUiState.value
        val perms = permissions.value
        return DiagnosticsReport(
            androidVersion = DeviceCompatibilityInfo.androidVersion,
            apiLevel = DeviceCompatibilityInfo.apiLevel,
            manufacturer = DeviceCompatibilityInfo.manufacturer,
            model = DeviceCompatibilityInfo.model,
            oemGuidance = DeviceCompatibilityInfo.getOemGuidance(),
            overlayServiceRunning = overlayRunning.value,
            overlayLayerLabel = overlayLayerLabel.value,
            notificationListenerConnected = notificationListenerConnected.value,
            accessibilityEnabled = perms.accessibilityServiceEnabled,
            ignoringBatteryOptimizations = perms.ignoringBatteryOptimizations,
            writeSecureSettingsGranted = perms.writeSecureSettingsGranted,
            cutoutSummary = cutoutSummary.value,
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
