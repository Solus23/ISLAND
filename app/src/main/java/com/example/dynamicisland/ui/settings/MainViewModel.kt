package com.example.dynamicisland.ui.settings

import android.app.PendingIntent
import android.net.Uri
import android.view.DisplayCutout
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.dynamicisland.ai.AiProvider
import com.example.dynamicisland.ai.AiProviderUtils
import com.example.dynamicisland.ai.DiscoveredAiModel
import com.example.dynamicisland.ai.GeminiAgentUiState
import com.example.dynamicisland.ai.GeminiLiveUiState
import com.example.dynamicisland.ai.ModelTestResult
import com.example.dynamicisland.ai.WakeWordService
import com.example.dynamicisland.ai.expansion.AiConversationRecord
import com.example.dynamicisland.ai.expansion.AiMemoryEntry
import com.example.dynamicisland.ai.expansion.MemoryCategory
import com.example.dynamicisland.ai.expansion.SpatialCue
import com.example.dynamicisland.ai.expansion.SpecialistAgentRole
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.cursor.CursorThemeConfig
import com.example.dynamicisland.studio.AnimationRuleConfig
import com.example.dynamicisland.studio.IslandEventType
import com.example.dynamicisland.studio.IslandProfileConfig
import com.example.dynamicisland.studio.QueuedAnimationPlayback
import com.example.dynamicisland.data.CustomActivityIconRepository
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.ActivityHistoryEntry
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.DiagnosticsReport
import com.example.dynamicisland.domain.model.HapticEvent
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
import com.example.dynamicisland.utils.AdbCommandHelper
import com.example.dynamicisland.utils.CutoutHelper
import com.example.dynamicisland.utils.DeviceCompatibilityInfo
import com.example.dynamicisland.utils.ShizukuSnapshot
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
    val shizukuState: StateFlow<ShizukuSnapshot> = container.shizukuManager.state
    val overlayRunning: StateFlow<Boolean> = container.overlayRunning
    val overlayLayerLabel: StateFlow<String> = container.overlayLayerLabel
    val cutoutSummary: StateFlow<String> = container.cutoutSummary
    val lastOverlayError: StateFlow<String?> = container.lastOverlayError
    val notificationListenerConnected: StateFlow<Boolean> = IslandNotificationListenerService.isConnected
    val accessibilityRunning: StateFlow<Boolean> = IslandAccessibilityService.isRunning
    val notificationHistory: StateFlow<List<NotificationHistoryEntry>> =
        container.notificationHistoryRepository.history
    val activityHistoryEntries: StateFlow<List<ActivityHistoryEntry>> =
        container.activityHistoryRepository.entries
    val customIconRepository: CustomActivityIconRepository = container.customActivityIconRepository

    val aiLaunchRequest: StateFlow<AppContainer.AiLaunchRequest?> = container.aiLaunchRequest
    val agentState: StateFlow<GeminiAgentUiState> = container.geminiAgentEngine.state
    val liveState: StateFlow<GeminiLiveUiState> = container.geminiLiveClient.state
    val wakeWordRunning: StateFlow<Boolean> = WakeWordService.isRunning

    private val _activeAiProvider = MutableStateFlow(AiProvider.GEMINI)
    val activeAiProvider: StateFlow<AiProvider> = _activeAiProvider.asStateFlow()

    private val _configuredProviders = MutableStateFlow(container.secureApiKeyStore.configuredProviders())
    val configuredProviders: StateFlow<Set<AiProvider>> = _configuredProviders.asStateFlow()

    private val _hasGeminiApiKey = MutableStateFlow(container.secureApiKeyStore.hasApiKey(AiProvider.GEMINI))
    val hasGeminiApiKey: StateFlow<Boolean> = _hasGeminiApiKey.asStateFlow()

    private val _hasSavedApiKey = MutableStateFlow(container.secureApiKeyStore.hasApiKey(AiProvider.GEMINI))
    val hasSavedApiKey: StateFlow<Boolean> = _hasSavedApiKey.asStateFlow()

    private val _maskedKeySuffix = MutableStateFlow(container.secureApiKeyStore.maskedSuffix(AiProvider.GEMINI))
    val maskedKeySuffix: StateFlow<String> = _maskedKeySuffix.asStateFlow()

    private val _isValidatingKey = MutableStateFlow(false)
    val isValidatingKey: StateFlow<Boolean> = _isValidatingKey.asStateFlow()

    private val _keyValidationMessage = MutableStateFlow<String?>(null)
    val keyValidationMessage: StateFlow<String?> = _keyValidationMessage.asStateFlow()

    private val _discoveredModels = MutableStateFlow<List<DiscoveredAiModel>>(emptyList())
    val discoveredModels: StateFlow<List<DiscoveredAiModel>> = _discoveredModels.asStateFlow()

    private val _isLoadingModels = MutableStateFlow(false)
    val isLoadingModels: StateFlow<Boolean> = _isLoadingModels.asStateFlow()

    private val _modelsError = MutableStateFlow<String?>(null)
    val modelsError: StateFlow<String?> = _modelsError.asStateFlow()

    private val _modelTestResults = MutableStateFlow<Map<String, ModelTestResult>>(emptyMap())
    val modelTestResults: StateFlow<Map<String, ModelTestResult>> = _modelTestResults.asStateFlow()

    private val _testingModelId = MutableStateFlow<String?>(null)
    val testingModelId: StateFlow<String?> = _testingModelId.asStateFlow()

    private val providerModelCache = mutableMapOf<AiProvider, List<DiscoveredAiModel>>()
    private val providerTestCache = mutableMapOf<AiProvider, MutableMap<String, ModelTestResult>>()

    val studioRules: StateFlow<List<AnimationRuleConfig>> = container.animationEventManager.rules
    val studioProfiles: StateFlow<List<IslandProfileConfig>> = container.animationEventManager.profiles
    val studioActiveQueue: StateFlow<List<QueuedAnimationPlayback>> = container.animationEventManager.activeQueue
    val studioEventLog: StateFlow<List<String>> = container.animationEventManager.lastEventLog

    val audioDevices: StateFlow<List<com.example.dynamicisland.integrations.ConnectedAudioDevice>> =
        container.audioDeviceManager.devices
    val audioDeviceStatus: StateFlow<String> = container.audioDeviceManager.statusMessage

    val aiMemories: StateFlow<List<AiMemoryEntry>> = container.personalMemoryManager.memories
    val aiConversations: StateFlow<List<AiConversationRecord>> = container.conversationHistoryManager.conversations
    val selectedAgentRole: StateFlow<SpecialistAgentRole?> = container.agentOrchestrator.selectedRole
    val activeAgentRole: StateFlow<SpecialistAgentRole> = container.agentOrchestrator.activeRole
    val spatialHardwareAvailable: Boolean = container.spatialAudioManager.isSpatialAudioHardwareSupported()
    val crossDevicePairingCode: StateFlow<String> = container.crossDeviceManager.pairingCode
    val crossDeviceStatus: StateFlow<String> = container.crossDeviceManager.statusText

    val cursorThemes: StateFlow<List<CursorThemeConfig>> = container.cursorDesignManager.themes
    val activeCursorTheme: StateFlow<CursorThemeConfig> = container.cursorDesignManager.activeTheme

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
        override fun onClearAllNotifications() {
            val removed = container.activityManager.clearNotificationsOnly()
            _statusBannerMessage.value = if (removed > 0) "Cleared $removed notifications" else "No notifications to clear"
        }
        override fun onSelectActivity(activityId: String) = container.activityManager.selectActivity(activityId)
        override fun onSwitchNext() = container.activityManager.switchActivity(1)
        override fun onTogglePinActivity(activityId: String) = container.activityManager.togglePinActivity(activityId)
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
            if (!focused) {
                container.activityManager.restartAutoCollapse(container.currentPreferences.expandedAutoCollapseSec)
            }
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
        override fun onMediaToggleShuffle() {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                container.activityManager.upsertActivity(
                    preview.copy(isShuffleOn = !preview.isShuffleOn, updatedAtMs = System.currentTimeMillis())
                )
            } else {
                container.mediaIntegration.toggleShuffle()
            }
        }
        override fun onMediaCycleRepeat() {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                val nextMode = (preview.repeatMode + 1) % 3
                container.activityManager.upsertActivity(
                    preview.copy(repeatMode = nextMode, updatedAtMs = System.currentTimeMillis())
                )
            } else {
                val mode = container.mediaIntegration.cycleRepeatMode()
                val label = when (mode) {
                    1 -> "Repeat All enabled"
                    2 -> "Repeat One enabled"
                    else -> "Repeat Off"
                }
                _statusBannerMessage.value = label
            }
        }
        override fun onMediaCycleSleepTimer() {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                val nextSec = when {
                    preview.sleepTimerRemainingSec <= 0 -> 15 * 60
                    preview.sleepTimerRemainingSec <= 15 * 60 -> 30 * 60
                    preview.sleepTimerRemainingSec <= 30 * 60 -> 45 * 60
                    preview.sleepTimerRemainingSec <= 45 * 60 -> 60 * 60
                    else -> 0
                }
                container.activityManager.upsertActivity(
                    preview.copy(sleepTimerRemainingSec = nextSec, updatedAtMs = System.currentTimeMillis())
                )
            } else {
                val mins = container.mediaIntegration.cycleSleepTimer()
                _statusBannerMessage.value = if (mins > 0) "Sleep timer set for $mins min" else "Sleep timer turned off"
            }
        }
        override fun onMediaSetCustomSleepTimer(seconds: Int) {
            val preview = islandUiState.value.primaryActivity as? IslandActivity.MediaPlayback
            if (preview != null && preview.id == "preview_media_demo") {
                container.activityManager.upsertActivity(
                    preview.copy(sleepTimerRemainingSec = seconds.coerceAtLeast(0), updatedAtMs = System.currentTimeMillis())
                )
            } else {
                container.mediaIntegration.setSleepTimerSeconds(seconds)
            }
            _statusBannerMessage.value = if (seconds > 0) {
                val m = seconds / 60
                val s = seconds % 60
                if (m > 0 && s > 0) "Sleep timer set for ${m}m ${s}s" else if (m > 0) "Sleep timer set for ${m}m" else "Sleep timer set for ${s}s"
            } else {
                "Sleep timer turned off"
            }
        }
        override fun onMediaSkipToQueueItem(queueId: Long) {
            container.mediaIntegration.skipToQueueItem(queueId)
        }
        override fun onMediaSearchAndPlay(query: String, targetApp: String?) {
            val result = container.mediaIntegration.searchAndPlaySong(query, targetApp)
            _statusBannerMessage.value = result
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
        override fun onAiLaunchVoice() {
            container.openAiScreen(autoListen = true)
        }
        override fun onAiLaunchLive() {
            container.openAiScreen(startLive = true)
        }
        override fun onAiToggleMute() {
            container.geminiLiveClient.toggleMute()
        }
        override fun onAiStop() {
            container.geminiLiveClient.stopSession()
            container.geminiAgentEngine.stopAll()
        }
    }

    fun refreshPermissions() {
        container.permissionManager.refresh()
        container.shizukuManager.refresh()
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

    fun removeActivityHistoryEntry(id: String) {
        container.removeActivityHistoryEntry(id)
    }

    fun clearActivityHistory() {
        container.clearActivityHistory()
        _statusBannerMessage.value = "Activity history cleared."
    }

    fun importCustomIconUri(targetKey: String, uri: Uri) {
        viewModelScope.launch {
            val ok = container.importCustomIcon(targetKey, uri)
            _statusBannerMessage.value = if (ok) {
                "Custom icon updated."
            } else {
                "Could not import image. Try a PNG or JPEG photo."
            }
        }
    }

    fun clearCustomIcon(targetKey: String) {
        container.clearCustomIcon(targetKey)
        _statusBannerMessage.value = "Restored default activity icon."
    }

    fun triggerHapticEvent(event: HapticEvent) {
        container.triggerHapticEvent(event)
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

    fun refreshShizukuStatus() {
        val snap = container.shizukuManager.refresh()
        container.permissionManager.refresh()
        _statusBannerMessage.value = when {
            container.permissionManager.readSnapshot().writeSecureSettingsGranted ->
                "Unlocked! WRITE_SECURE_SETTINGS is granted."
            snap.isAuthorized -> "Shizuku connected & authorized — tap Unlock Now."
            snap.isBinderAlive -> "Shizuku is running — tap Authorize Shizuku."
            snap.isInstalled -> "Shizuku is installed but stopped. Start it in Shizuku first."
            else -> "Shizuku not installed. Use PC ADB commands or install Shizuku."
        }
    }

    fun requestShizukuPermission() {
        val dispatched = container.shizukuManager.requestPermission()
        if (!dispatched) {
            _statusBannerMessage.value = "Shizuku isn't responding. Open Shizuku, make sure it says Running, then tap Refresh."
        }
    }

    fun runShizukuUnlock() {
        viewModelScope.launch {
            val commands = AdbCommandHelper.buildCommands(packageName)
            val result = container.shizukuManager.executeUnlockCommands(commands)
            container.permissionManager.refresh()
            val granted = container.permissionManager.readSnapshot().writeSecureSettingsGranted
            result.onSuccess {
                _statusBannerMessage.value = if (granted) {
                    "Unlocked via Shizuku! Secure Settings & stability tweaks applied."
                } else {
                    "Commands ran — check the result log inside the Shizuku card."
                }
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Shizuku unlock failed."
            }
        }
    }

    fun getOpenShizukuIntent() = container.shizukuManager.createOpenShizukuIntent()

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

    fun setIdleHubOpen(open: Boolean) {
        container.activityManager.setIdleHubOpen(open, preferences.value.expandedAutoCollapseSec)
    }

    fun onAutoCollapseInteraction(paused: Boolean) {
        container.activityManager.setAutoCollapsePaused(paused)
        if (!paused) {
            container.activityManager.restartAutoCollapse(preferences.value.expandedAutoCollapseSec)
        }
    }

    fun collapseIsland() {
        container.activityManager.setIdleHubOpen(false)
        container.activityManager.collapse()
    }

    fun syncAiProviderFromPrefs(prefs: IslandPreferences) {
        val provider = AiProvider.fromId(prefs.aiProviderId)
        if (_activeAiProvider.value != provider) {
            _activeAiProvider.value = provider
            refreshKeyIndicators(provider)
            _discoveredModels.value = providerModelCache[provider].orEmpty()
            _modelTestResults.value = providerTestCache[provider]?.toMap().orEmpty()
            _modelsError.value = null
            _keyValidationMessage.value = null
        } else {
            refreshKeyIndicators(provider)
        }
    }

    fun selectAiProvider(provider: AiProvider) {
        _activeAiProvider.value = provider
        updatePreferences { it.copy(aiProviderId = provider.id) }
        refreshKeyIndicators(provider)
        _keyValidationMessage.value = null
        _modelsError.value = null
        _discoveredModels.value = providerModelCache[provider].orEmpty()
        _modelTestResults.value = providerTestCache[provider]?.toMap().orEmpty()
        if (container.secureApiKeyStore.hasApiKey(provider) && providerModelCache[provider].isNullOrEmpty()) {
            refreshAvailableModels()
        }
    }

    fun selectedAgentModelFor(provider: AiProvider, prefs: IslandPreferences = preferences.value): String {
        val map = AiProviderUtils.decodeProviderModels(prefs.aiProviderModelsJson)
        val stored = map[provider.id]
        return when {
            !stored.isNullOrBlank() -> stored
            provider == AiProvider.GEMINI -> prefs.aiAgentModel.ifBlank { provider.defaultModel }
            else -> provider.defaultModel
        }
    }

    fun selectAgentModel(provider: AiProvider, modelId: String) {
        val clean = modelId.trim().take(120)
        if (clean.isEmpty()) return
        updatePreferences { p ->
            val updatedMap = AiProviderUtils.decodeProviderModels(p.aiProviderModelsJson).toMutableMap()
            updatedMap[provider.id] = clean
            val encoded = AiProviderUtils.encodeProviderModels(updatedMap)
            if (provider == AiProvider.GEMINI) {
                p.copy(aiAgentModel = clean, aiProviderModelsJson = encoded)
            } else {
                p.copy(aiProviderModelsJson = encoded)
            }
        }
    }

    fun saveApiKey(rawKey: String) {
        val provider = _activeAiProvider.value
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            _keyValidationMessage.value = "API key cannot be empty."
            return
        }
        val persistedSecurely = container.secureApiKeyStore.saveApiKey(provider, cleaned)
        refreshKeyIndicators(provider)
        providerModelCache.remove(provider)
        providerTestCache.remove(provider)
        _modelTestResults.value = emptyMap()
        _keyValidationMessage.value = if (persistedSecurely) {
            "Key encrypted & saved for ${provider.displayName}. Loading models…"
        } else {
            "Key kept in memory only (Keystore unavailable). Loading models…"
        }
        _statusBannerMessage.value = "${provider.shortLabel} key saved."
        refreshAvailableModels(rawInputOrSaved = cleaned)
    }

    fun refreshAvailableModels(rawInputOrSaved: String = "") {
        val provider = _activeAiProvider.value
        val candidate = rawInputOrSaved.trim().ifBlank { container.secureApiKeyStore.getApiKey(provider).orEmpty() }
        if (candidate.isBlank()) {
            _modelsError.value = "Enter or save a ${provider.displayName} API key first."
            return
        }
        val customUrl = preferences.value.aiCustomBaseUrl
        _isLoadingModels.value = true
        _modelsError.value = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                container.multiProviderAiClient.listModels(
                    provider = provider,
                    apiKey = candidate,
                    customBaseUrl = customUrl
                )
            }
            _isLoadingModels.value = false
            result.fold(
                onSuccess = { models ->
                    providerModelCache[provider] = models
                    if (_activeAiProvider.value == provider) {
                        _discoveredModels.value = models
                        _modelsError.value = null
                        val currentModel = selectedAgentModelFor(provider)
                        val shouldAutoPick = currentModel.isBlank() ||
                            (models.none { it.id == currentModel } && currentModel == provider.defaultModel)
                        if (shouldAutoPick) {
                            val pick = models.firstOrNull { it.supportsGenerate && it.isFree }
                                ?: models.firstOrNull { it.supportsGenerate }
                                ?: models.firstOrNull()
                            if (pick != null) selectAgentModel(provider, pick.id)
                        }
                        _keyValidationMessage.value = "Key valid: loaded ${models.size} models for ${provider.shortLabel}."
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Could not load models."
                    if (_activeAiProvider.value == provider) {
                        _modelsError.value = msg
                        _keyValidationMessage.value = "Model load failed: $msg"
                    }
                }
            )
        }
    }

    fun validateApiKey(rawInputOrSaved: String) {
        val provider = _activeAiProvider.value
        val modelId = selectedAgentModelFor(provider)
        testModel(modelId = modelId, rawInputOrSaved = rawInputOrSaved)
    }

    fun testModel(modelId: String, rawInputOrSaved: String = "", isLiveOnly: Boolean = false) {
        val provider = _activeAiProvider.value
        val candidate = rawInputOrSaved.trim().ifBlank { container.secureApiKeyStore.getApiKey(provider).orEmpty() }
        if (candidate.isBlank()) {
            _keyValidationMessage.value = "Enter or save a ${provider.displayName} API key first."
            return
        }
        val cleanModel = modelId.trim()
        if (cleanModel.isEmpty()) {
            _keyValidationMessage.value = "Select or enter a model ID first."
            return
        }
        val customUrl = preferences.value.aiCustomBaseUrl
        _isValidatingKey.value = true
        _testingModelId.value = cleanModel
        _keyValidationMessage.value = "Testing $cleanModel…"
        viewModelScope.launch {
            val testRes = withContext(Dispatchers.IO) {
                container.multiProviderAiClient.testModel(
                    provider = provider,
                    apiKey = candidate,
                    modelId = cleanModel,
                    customBaseUrl = customUrl,
                    isLiveOnly = isLiveOnly
                )
            }
            _isValidatingKey.value = false
            _testingModelId.value = null
            val bucket = providerTestCache.getOrPut(provider) { mutableMapOf() }
            bucket[cleanModel] = testRes
            if (_activeAiProvider.value == provider) {
                _modelTestResults.value = bucket.toMap()
                _keyValidationMessage.value = if (testRes.ok) {
                    "Key valid: $cleanModel (${testRes.latencyMs} ms)"
                } else {
                    "Test failed ($cleanModel): ${testRes.message}"
                }
            }
        }
    }

    fun testModelsBatch(modelIds: List<String>, rawInputOrSaved: String = "") {
        val provider = _activeAiProvider.value
        val candidate = rawInputOrSaved.trim().ifBlank { container.secureApiKeyStore.getApiKey(provider).orEmpty() }
        if (candidate.isBlank()) {
            _keyValidationMessage.value = "Enter or save a ${provider.displayName} API key first."
            return
        }
        val targets = modelIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(5)
        if (targets.isEmpty()) return
        val customUrl = preferences.value.aiCustomBaseUrl
        _isValidatingKey.value = true
        viewModelScope.launch {
            var passed = 0
            for (modelId in targets) {
                if (_activeAiProvider.value != provider) break
                _testingModelId.value = modelId
                _keyValidationMessage.value = "Testing $modelId…"
                val res = withContext(Dispatchers.IO) {
                    container.multiProviderAiClient.testModel(
                        provider = provider,
                        apiKey = candidate,
                        modelId = modelId,
                        customBaseUrl = customUrl
                    )
                }
                if (res.ok) passed++
                val bucket = providerTestCache.getOrPut(provider) { mutableMapOf() }
                bucket[modelId] = res
                if (_activeAiProvider.value == provider) {
                    _modelTestResults.value = bucket.toMap()
                }
            }
            _isValidatingKey.value = false
            _testingModelId.value = null
            if (_activeAiProvider.value == provider) {
                _keyValidationMessage.value = "Key valid: $passed/${targets.size} tested models responded."
            }
        }
    }

    fun clearApiKey() {
        val provider = _activeAiProvider.value
        container.secureApiKeyStore.clearApiKey(provider)
        if (provider == AiProvider.GEMINI) {
            container.geminiLiveClient.stopSession()
        }
        container.geminiAgentEngine.stopAll()
        providerModelCache.remove(provider)
        providerTestCache.remove(provider)
        _discoveredModels.value = emptyList()
        _modelTestResults.value = emptyMap()
        _modelsError.value = null
        refreshKeyIndicators(provider)
        _keyValidationMessage.value = "Saved ${provider.shortLabel} API key cleared."
        _statusBannerMessage.value = "Saved ${provider.shortLabel} API key cleared."
    }

    private fun refreshKeyIndicators(provider: AiProvider) {
        _configuredProviders.value = container.secureApiKeyStore.configuredProviders()
        _hasGeminiApiKey.value = container.secureApiKeyStore.hasApiKey(AiProvider.GEMINI)
        _hasSavedApiKey.value = container.secureApiKeyStore.hasApiKey(provider)
        _maskedKeySuffix.value = container.secureApiKeyStore.maskedSuffix(provider)
    }

    fun toggleWakeWord(enabled: Boolean) {
        updatePreferences { it.copy(wakeWordEnabled = enabled) }
        if (enabled) {
            WakeWordService.start(container.appContext)
            _statusBannerMessage.value = "Wake word listener started."
        } else {
            WakeWordService.stop(container.appContext)
            _statusBannerMessage.value = "Wake word listener stopped."
        }
    }

    fun startAiVoicePrompt() {
        container.geminiAgentEngine.startVoicePrompt()
    }

    fun submitAiTextPrompt(prompt: String) {
        val memoryCtx = if (preferences.value.aiMemoryEnabled) {
            container.personalMemoryManager.formatContextPrompt(prompt)
        } else {
            ""
        }
        val (_, routed) = container.agentOrchestrator.buildRoutedPrompt(prompt, memoryContext = memoryCtx)
        container.geminiAgentEngine.submitPrompt(routed)
        container.conversationHistoryManager.saveOrAppend(
            id = null,
            prompt = prompt,
            reply = "Sent via ${container.agentOrchestrator.activeRole.value.label}"
        )
    }

    fun selectStudioProfile(profileId: String) {
        updatePreferences { it.copy(activeProfileId = profileId) }
        container.animationEventManager.dispatchEvent(
            eventType = IslandEventType.PROFILE_SWITCH,
            profileId = profileId,
            reducedMotion = preferences.value.reducedMotion,
            performanceMode = preferences.value.performanceMode
        )
        container.spatialAudioManager.playCue(SpatialCue.PROFILE_SWITCH, preferences.value.spatialAudioEnabled, preferences.value.spatialAudioVolume)
    }

    fun addStudioProfile(name: String) = container.animationEventManager.addCustomProfile(name, "Custom user profile")
    fun toggleStudioEffect(effectId: String, eventType: IslandEventType, profileId: String) =
        container.animationEventManager.toggleEffectForEvent(effectId, eventType, profileId)
    fun updateStudioRule(rule: AnimationRuleConfig) = container.animationEventManager.upsertRule(rule)
    fun moveStudioRuleOrder(ruleId: String, delta: Int) = container.animationEventManager.moveRuleOrder(ruleId, delta)
    fun duplicateStudioRule(ruleId: String) = container.animationEventManager.duplicateRule(ruleId)
    fun removeStudioRule(ruleId: String) = container.animationEventManager.removeRule(ruleId)
    fun previewStudioEvent(eventType: IslandEventType) {
        container.animationEventManager.dispatchEvent(
            eventType = eventType,
            profileId = preferences.value.activeProfileId,
            reducedMotion = preferences.value.reducedMotion,
            performanceMode = preferences.value.performanceMode,
            isManualPreview = true
        )
    }
    fun resetStudioDefaults() {
        container.animationEventManager.resetDefaults()
        _statusBannerMessage.value = "Animation Studio rules reset."
    }
    fun exportStudioRulesJson() {
        container.copyText("Animation Studio JSON", container.animationEventManager.exportJson())
        _statusBannerMessage.value = "Copied Animation Studio JSON."
    }

    fun addAiMemory(cat: MemoryCategory, title: String, content: String) =
        container.personalMemoryManager.addOrUpdate(cat, title, content)
    fun deleteAiMemory(id: String) = container.personalMemoryManager.delete(id)
    fun clearAiMemories() = container.personalMemoryManager.clearAll()
    fun selectAgentRole(role: SpecialistAgentRole?) = container.agentOrchestrator.setManualRole(role)
    fun pinConversation(id: String) = container.conversationHistoryManager.togglePin(id)
    fun deleteConversation(id: String) = container.conversationHistoryManager.delete(id)
    fun resumeConversation(id: String) {
        val ctx = container.conversationHistoryManager.buildResumeContext(id)
        if (ctx.isNotBlank()) {
            container.geminiAgentEngine.submitPrompt(ctx)
            _statusBannerMessage.value = "Restored conversation context."
        }
    }
    fun testSpatialCue() =
        container.spatialAudioManager.playCue(SpatialCue.EXPAND, enabled = true, volumeFraction = preferences.value.spatialAudioVolume)
    fun regeneratePairingCode() = container.crossDeviceManager.regeneratePairingCode()
    fun refreshAudioDevices() {
        container.audioDeviceManager.refresh()
    }
    fun selectAudioDevice(deviceId: Int) {
        container.audioDeviceManager.selectCommunicationDevice(deviceId)
    }
    fun openBluetoothSettings() {
        container.audioDeviceManager.openSystemBluetoothSettings()
    }

    fun selectCursorTheme(theme: CursorThemeConfig) = container.cursorDesignManager.selectTheme(theme)
    fun updateCursorTheme(transform: (CursorThemeConfig) -> CursorThemeConfig) = container.cursorDesignManager.updateActive(transform)
    fun toggleCursorEffect(code: Int) = container.cursorDesignManager.toggleEffect(code)
    fun saveNewCursorTheme(name: String) {
        container.cursorDesignManager.saveAsNewTheme(name)
        _statusBannerMessage.value = "Saved cursor theme \"$name\"."
    }
    fun duplicateCursorTheme() = container.cursorDesignManager.duplicateActive()
    fun deleteCursorTheme(id: String) = container.cursorDesignManager.deleteTheme(id)
    fun resetCursorDefaults() {
        container.cursorDesignManager.resetDefaults()
        _statusBannerMessage.value = "Cursor themes reset."
    }
    fun exportCursorThemeJson() {
        container.copyText("Cursor Theme JSON", container.cursorDesignManager.exportActiveJson())
        _statusBannerMessage.value = "Copied Cursor Theme JSON."
    }
    fun proposeCursorFromPrompt(prompt: String) {
        val candidate = container.cursorDesignManager.proposeFromNaturalLanguage(prompt)
        container.cursorDesignManager.updateActive { candidate }
        _statusBannerMessage.value = "Updated cursor style from description."
    }

    fun startLiveSession(enableVision: Boolean) {
        container.geminiLiveClient.startSession(enableVision = enableVision)
    }

    fun stopLiveSession() {
        container.geminiLiveClient.stopSession()
    }

    fun toggleLiveMute() {
        container.geminiLiveClient.toggleMute()
    }

    fun toggleLiveVision() {
        container.geminiLiveClient.toggleVisionEnabled()
    }

    fun toggleLiveVisionPaused() {
        container.geminiLiveClient.toggleVisionPaused()
    }

    fun sendLiveVisionFrame(jpegBytes: ByteArray) {
        container.geminiLiveClient.sendVisionFrame(jpegBytes)
    }

    fun consumeAiLaunchRequest() {
        container.consumeAiLaunchRequest()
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
