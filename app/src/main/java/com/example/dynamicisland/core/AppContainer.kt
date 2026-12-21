package com.example.dynamicisland.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.DisplayCutout
import com.example.dynamicisland.ai.GeminiAgentEngine
import com.example.dynamicisland.ai.GeminiDeviceToolExecutor
import com.example.dynamicisland.ai.GeminiLiveWsClient
import com.example.dynamicisland.ai.GeminiRestClient
import com.example.dynamicisland.ai.SecureApiKeyStore
import com.example.dynamicisland.ai.WakeWordService
import com.example.dynamicisland.ai.expansion.AgentOrchestrator
import com.example.dynamicisland.ai.expansion.ConversationHistoryManager
import com.example.dynamicisland.ai.expansion.CrossDeviceManager
import com.example.dynamicisland.ai.expansion.PersonalMemoryManager
import com.example.dynamicisland.ai.expansion.SpatialAudioFeedbackManager
import com.example.dynamicisland.cursor.CursorDesignManager
import com.example.dynamicisland.studio.AnimationEventManager
import com.example.dynamicisland.data.ActivityHistoryRepository
import com.example.dynamicisland.data.CustomActivityIconRepository
import com.example.dynamicisland.data.DataStorePreferencesRepository
import com.example.dynamicisland.data.NotificationHistoryRepository
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.CustomIconAssignment
import com.example.dynamicisland.domain.model.HapticEvent
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.repository.PreferencesRepository
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.HapticSyncCoordinator
import com.example.dynamicisland.engine.SmartActionType
import com.example.dynamicisland.integrations.BatteryIntegration
import com.example.dynamicisland.integrations.BluetoothIntegration
import com.example.dynamicisland.integrations.CallIntegration
import com.example.dynamicisland.integrations.ClipboardAndDropIntegration
import com.example.dynamicisland.integrations.DeviceStatusMonitor
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.integrations.MediaIntegration
import com.example.dynamicisland.integrations.PrivacyIndicatorIntegration
import com.example.dynamicisland.integrations.RingerAndFlashlightIntegration
import com.example.dynamicisland.integrations.TimerIntegration
import com.example.dynamicisland.integrations.VolumeIntegration
import com.example.dynamicisland.permissions.PermissionManager
import com.example.dynamicisland.services.IslandAccessibilityService
import com.example.dynamicisland.services.IslandOverlayService
import com.example.dynamicisland.services.TestNotificationHelper
import com.example.dynamicisland.utils.CutoutCalibration
import com.example.dynamicisland.utils.CutoutHelper
import com.example.dynamicisland.utils.SecureSettingsHelper
import com.example.dynamicisland.utils.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppContainer(val appContext: Context) {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferencesRepository: PreferencesRepository = DataStorePreferencesRepository(appContext)
    val notificationHistoryRepository = NotificationHistoryRepository(appContext, applicationScope)
    val activityHistoryRepository = ActivityHistoryRepository(appContext, applicationScope)
    val customActivityIconRepository = CustomActivityIconRepository(appContext)
    val hapticSyncCoordinator = HapticSyncCoordinator(appContext)
    val permissionManager = PermissionManager(appContext)
    val shizukuManager = ShizukuManager(appContext)
    val stateEngine = ActivityStateEngine()
    val activityManager = IslandActivityManager(
        stateEngine = stateEngine,
        scope = applicationScope,
        onHistoryStarted = { entry -> activityHistoryRepository.recordAsync(entry) },
        onHistoryFinished = { id, status -> activityHistoryRepository.markFinishedAsync(id, status) },
        onHapticEvent = { event -> triggerHapticEvent(event) }
    )

    val animationEventManager = AnimationEventManager(appContext)
    val personalMemoryManager = PersonalMemoryManager(appContext)
    val conversationHistoryManager = ConversationHistoryManager(appContext)
    val agentOrchestrator = AgentOrchestrator()
    val spatialAudioManager = SpatialAudioFeedbackManager(appContext)
    val crossDeviceManager = CrossDeviceManager(appContext)
    val cursorDesignManager = CursorDesignManager(appContext)

    fun dispatchStudioEvent(eventType: com.example.dynamicisland.studio.IslandEventType) {
        val prefs = currentPreferences
        animationEventManager.dispatchEvent(
            eventType = eventType,
            profileId = prefs.activeProfileId,
            reducedMotion = prefs.reducedMotion,
            performanceMode = prefs.performanceMode
        )
    }

    val batteryIntegration = BatteryIntegration(appContext, activityManager, onStudioEvent = ::dispatchStudioEvent)
    val bluetoothIntegration = BluetoothIntegration(appContext, activityManager, onStudioEvent = ::dispatchStudioEvent)
    val audioDeviceManager = com.example.dynamicisland.integrations.AudioDeviceManager(
        context = appContext,
        bluetoothBatteryLookup = { name -> bluetoothIntegration.batteryLevelForDeviceName(name) }
    )
    val volumeIntegration = VolumeIntegration(appContext, activityManager)
    val timerIntegration = TimerIntegration(activityManager, applicationScope)
    val mediaIntegration = MediaIntegration(appContext, activityManager, applicationScope)
    val callIntegration = CallIntegration(appContext, activityManager, applicationScope)
    val clipboardAndDropIntegration = ClipboardAndDropIntegration(appContext, activityManager)
    val ringerAndFlashlightIntegration = RingerAndFlashlightIntegration(appContext, activityManager)
    val privacyIndicatorIntegration = PrivacyIndicatorIntegration(appContext, activityManager)
    val deviceStatusMonitor = DeviceStatusMonitor(appContext, activityManager, onStudioEvent = ::dispatchStudioEvent)
    val testNotificationHelper = TestNotificationHelper(appContext)

    val secureApiKeyStore = SecureApiKeyStore(appContext)
    val geminiRestClient = GeminiRestClient()
    val multiProviderAiClient = com.example.dynamicisland.ai.MultiProviderAiClient(geminiRestClient = geminiRestClient)
    val geminiToolExecutor = GeminiDeviceToolExecutor(
        context = appContext,
        activityManager = activityManager,
        timerIntegration = timerIntegration,
        mediaIntegration = mediaIntegration,
        allowNotificationActions = { currentPreferences.aiAllowNotifActions }
    )
    val geminiAgentEngine = GeminiAgentEngine(
        context = appContext,
        keyStore = secureApiKeyStore,
        multiProviderClient = multiProviderAiClient,
        toolExecutor = geminiToolExecutor,
        activityManager = activityManager,
        prefsProvider = { currentPreferences },
        scope = applicationScope
    )
    val geminiLiveClient = GeminiLiveWsClient(
        keyStore = secureApiKeyStore,
        toolExecutor = geminiToolExecutor,
        activityManager = activityManager,
        prefsProvider = { currentPreferences },
        scope = applicationScope
    )

    data class AiLaunchRequest(
        val id: Long = System.currentTimeMillis(),
        val startLive: Boolean = false,
        val startVision: Boolean = false,
        val autoListen: Boolean = false
    )

    private val _aiLaunchRequest = MutableStateFlow<AiLaunchRequest?>(null)
    val aiLaunchRequest: StateFlow<AiLaunchRequest?> = _aiLaunchRequest.asStateFlow()

    fun consumeAiLaunchRequest() {
        _aiLaunchRequest.value = null
    }

    fun openAiScreen(startLive: Boolean = false, startVision: Boolean = false, autoListen: Boolean = false) {
        _aiLaunchRequest.value = AiLaunchRequest(
            id = System.nanoTime(),
            startLive = startLive,
            startVision = startVision,
            autoListen = autoListen
        )
        launchSelf()
    }

    private val _preferencesState = MutableStateFlow(IslandPreferences())
    val preferencesState: StateFlow<IslandPreferences> = _preferencesState.asStateFlow()

    val currentPreferences: IslandPreferences
        get() = _preferencesState.value

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _overlayLayerLabel = MutableStateFlow("Stopped")
    val overlayLayerLabel: StateFlow<String> = _overlayLayerLabel.asStateFlow()

    private val _lastOverlayError = MutableStateFlow<String?>(null)
    val lastOverlayError: StateFlow<String?> = _lastOverlayError.asStateFlow()

    private val _cutoutSummary = MutableStateFlow("Not calibrated")
    val cutoutSummary: StateFlow<String> = _cutoutSummary.asStateFlow()

    private val _cutoutCalibration = MutableStateFlow<CutoutCalibration?>(null)
    val cutoutCalibration: StateFlow<CutoutCalibration?> = _cutoutCalibration.asStateFlow()

    private var headsUpSuppressedByUs = false

    init {
        shizukuManager.start { granted ->
            if (granted) {
                permissionManager.refresh()
            }
        }
        applicationScope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                _preferencesState.value = prefs
                applyPreferencesToIntegrations(prefs)
                syncOverlayServiceState(prefs)
            }
        }
    }

    fun startCoreIntegrations() {
        val prefs = _preferencesState.value
        applyPreferencesToIntegrations(prefs)
        batteryIntegration.start()
        bluetoothIntegration.start()
        volumeIntegration.start()
        ringerAndFlashlightIntegration.start()
        if (permissionManager.readSnapshot().notificationListenerGranted) {
            mediaIntegration.start()
        }
        if (prefs.enableCalls) {
            callIntegration.start()
        }
        clipboardAndDropIntegration.start()
        privacyIndicatorIntegration.start()
        deviceStatusMonitor.start()
    }

    fun stopCoreIntegrations() {
        batteryIntegration.stop()
        bluetoothIntegration.stop()
        volumeIntegration.stop()
        mediaIntegration.stop()
        callIntegration.stop()
        clipboardAndDropIntegration.stop()
        ringerAndFlashlightIntegration.stop()
        privacyIndicatorIntegration.stop()
        deviceStatusMonitor.stop()
        timerIntegration.stopAll()
        geminiLiveClient.stopSession()
        geminiAgentEngine.stopAndClearCard()
        WakeWordService.stop(appContext)
    }

    fun setOverlayServiceStatus(
        running: Boolean,
        layerLabel: String = if (running) "Standard Overlay" else "Stopped",
        error: String? = null
    ) {
        _overlayRunning.value = running
        _overlayLayerLabel.value = if (running) layerLabel else "Stopped"
        if (error != null || running) {
            _lastOverlayError.value = error
        }
    }

    fun syncOverlayServiceState(prefs: IslandPreferences = _preferencesState.value) {
        val perms = permissionManager.readSnapshot()
        val accessibilityLive = IslandAccessibilityService.isRunning.value

        if (prefs.islandEnabled) {
            if (prefs.preferAccessibilityOverlay && accessibilityLive) {
                val attached = IslandAccessibilityService.attachIfActive()
                if (attached) {
                    appContext.stopService(Intent(appContext, IslandOverlayService::class.java))
                    applyHeadsUpPreference(prefs)
                    return
                }
            } else if (IslandAccessibilityService.isOverlayAttached.value) {
                IslandAccessibilityService.detachIfActive()
            }

            if (perms.overlayGranted) {
                startCoreIntegrations()
                val intent = Intent(appContext, IslandOverlayService::class.java)
                runCatching {
                    appContext.startForegroundService(intent)
                }.onFailure { err ->
                    _lastOverlayError.value = err.message ?: "Failed to start overlay service"
                }
                applyHeadsUpPreference(prefs)
            }
        } else {
            if (IslandAccessibilityService.isOverlayAttached.value) {
                IslandAccessibilityService.detachIfActive()
            }
            if (_overlayRunning.value || perms.overlayGranted) {
                runCatching { appContext.stopService(Intent(appContext, IslandOverlayService::class.java)) }
            }
            restoreSystemHeadsUpIfModified()
        }
    }

    fun applyHeadsUpPreference(prefs: IslandPreferences = _preferencesState.value): Boolean {
        if (!SecureSettingsHelper.hasWriteSecureSettings(appContext)) return false
        return if (prefs.islandEnabled && prefs.suppressSystemHeadsUp && prefs.enableNotifications) {
            val ok = SecureSettingsHelper.setSystemHeadsUpEnabled(appContext, false)
            if (ok) headsUpSuppressedByUs = true
            ok
        } else if (headsUpSuppressedByUs) {
            restoreSystemHeadsUpIfModified()
        } else {
            true
        }
    }

    fun restoreSystemHeadsUpIfModified(): Boolean {
        if (!SecureSettingsHelper.hasWriteSecureSettings(appContext)) return false
        headsUpSuppressedByUs = false
        return SecureSettingsHelper.setSystemHeadsUpEnabled(appContext, true)
    }

    fun attemptSelfHealIfGranted(): Boolean {
        if (!SecureSettingsHelper.hasWriteSecureSettings(appContext)) return false
        val listenerOk = SecureSettingsHelper.ensureNotificationListenerEnabled(
            appContext,
            permissionManager.notificationListenerComponent
        )
        val accessibilityOk = if (currentPreferences.preferAccessibilityOverlay) {
            SecureSettingsHelper.ensureAccessibilityServiceEnabled(
                appContext,
                permissionManager.accessibilityServiceComponent
            )
        } else true
        requestNotificationListenerRebind()
        permissionManager.refresh()
        return listenerOk || accessibilityOk
    }

    fun requestNotificationListenerRebind() {
        IslandNotificationListenerService.requestRebindSafely(appContext)
    }

    fun resyncLiveActivities() {
        mediaIntegration.refreshActiveSessions()
        IslandNotificationListenerService.resyncActiveNotifications(appContext)
    }

    fun detectCutoutCalibration(fallbackCutout: DisplayCutout? = null): CutoutCalibration {
        val result = CutoutHelper.detectCalibration(appContext, fallbackCutout)
        _cutoutSummary.value = result.summary
        _cutoutCalibration.value = result
        return result
    }

    fun handleDismissActivity(activity: IslandActivity) {
        when (activity) {
            is IslandActivity.NotificationAlert -> {
                IslandNotificationListenerService.dismissNotificationIfAllowed(activity)
                activityManager.removeActivity(activity.id)
            }
            is IslandActivity.TimerActivity -> timerIntegration.resetTimer(activity.id)
            is IslandActivity.StopwatchActivity -> timerIntegration.resetStopwatch()
            is IslandActivity.FlashlightStatus -> ringerAndFlashlightIntegration.turnOffFlashlight()
            is IslandActivity.BatteryStatus -> {
                batteryIntegration.onUserDismissed()
                activityManager.dismissCurrentActivity()
            }
            else -> activityManager.dismissCurrentActivity()
        }
    }

    fun openActivitySource(activity: IslandActivity) {
        when (activity) {
            is IslandActivity.NotificationAlert -> {
                if (activity.contentIntent != null) {
                    IslandNotificationListenerService.triggerPendingIntent(activity.contentIntent)
                } else {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.MediaPlayback -> launchPackage(activity.packageName)
            is IslandActivity.CallStatus -> {
                if (activity.contentIntent != null) {
                    IslandNotificationListenerService.triggerPendingIntent(activity.contentIntent)
                } else {
                    activity.packageName?.let { launchPackage(it) }
                }
            }
            is IslandActivity.LiveProgressActivity -> {
                if (activity.contentIntent != null) {
                    IslandNotificationListenerService.triggerPendingIntent(activity.contentIntent)
                } else {
                    launchPackage(activity.packageName)
                }
            }
            is IslandActivity.SmartDropActivity -> {
                val primaryAction = activity.actions.firstOrNull { it.type != SmartActionType.PIN_TO_SHELF }
                if (primaryAction != null) {
                    clipboardAndDropIntegration.executeAction(primaryAction, activity)
                } else {
                    launchSelf()
                }
            }
            else -> launchSelf()
        }
    }

    fun seekMediaTo(positionMs: Long) {
        mediaIntegration.seekTo(positionMs)
    }

    fun copyText(label: String, text: String) {
        clipboardAndDropIntegration.copyToClipboard(label, text)
    }

    fun mutePackageNotifications(packageName: String) {
        if (packageName.isBlank()) return
        applicationScope.launch {
            preferencesRepository.updatePreferences { prefs ->
                val existing = prefs.perAppRules[packageName] ?: com.example.dynamicisland.domain.model.PerAppRule(packageName)
                prefs.copy(
                    perAppRules = prefs.perAppRules + (packageName to existing.copy(notificationsEnabled = false))
                )
            }
        }
        activityManager.uiState.value.activities
            .filterIsInstance<IslandActivity.NotificationAlert>()
            .filter { it.packageName == packageName }
            .forEach { activityManager.removeActivity(it.id) }
    }

    fun adjustVolumeStep(delta: Int) {
        val am = appContext.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
        val dir = if (delta >= 0) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER
        runCatching { am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, dir, 0) }
    }

    fun toggleVolumeMute() {
        val am = appContext.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
        runCatching {
            am.adjustStreamVolume(
                android.media.AudioManager.STREAM_MUSIC,
                android.media.AudioManager.ADJUST_TOGGLE_MUTE,
                0
            )
        }
    }

    private fun launchSelf() {
        val launch = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launch != null) runCatching { appContext.startActivity(launch) }
    }

    private fun launchPackage(packageName: String) {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    private fun applyPreferencesToIntegrations(prefs: IslandPreferences) {
        batteryIntegration.updatePreferences(
            chargingEnabled = prefs.enableCharging,
            batteryAlertsEnabled = prefs.enableBatteryAlerts,
            telemetryEnabled = prefs.enableChargingTelemetry
        )
        bluetoothIntegration.setEnabled(prefs.enableBluetooth)
        volumeIntegration.setEnabled(prefs.enableVolume)
        ringerAndFlashlightIntegration.updatePreferences(
            showRinger = prefs.enableRingerMode,
            showFlashlight = prefs.enableFlashlight
        )
        timerIntegration.updatePreferences(
            timerEnabled = prefs.enableTimer,
            stopwatchEnabled = prefs.enableStopwatch
        )
        mediaIntegration.setEnabled(prefs.enableMedia)
        mediaIntegration.setShowLyrics(prefs.showMediaLyrics)
        callIntegration.setEnabled(prefs.enableCalls)
        clipboardAndDropIntegration.setEnabled(prefs.enableSmartDrop)
        privacyIndicatorIntegration.setEnabled(prefs.enablePrivacyDots)
        deviceStatusMonitor.setEnabled(prefs.enableDeviceStatusIndicators)
        activityManager.setPriorityMode(prefs.activityPriorityMode)
        activityHistoryRepository.updatePolicy(
            enabled = prefs.enableActivityHistory,
            retentionDays = prefs.activityHistoryRetentionDays,
            maxItems = prefs.activityHistoryMaxItems
        )
        if (!prefs.enableNotifications) {
            activityManager.removeByType(ActivityType.NOTIFICATION)
        }
        if (!prefs.enableLiveProgress && !prefs.enableNavigationPill && !prefs.enableDownloadProgress) {
            activityManager.removeByType(ActivityType.LIVE_PROGRESS)
        }
        val micGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (prefs.wakeWordEnabled && micGranted && secureApiKeyStore.configuredProviders().isNotEmpty()) {
            if (!WakeWordService.isRunning.value) {
                WakeWordService.start(appContext)
            }
        } else if (WakeWordService.isRunning.value) {
            WakeWordService.stop(appContext)
        }
    }

    fun triggerHapticEvent(event: HapticEvent) {
        hapticSyncCoordinator.trigger(event, currentPreferences)
    }

    fun removeActivityHistoryEntry(id: String) {
        applicationScope.launch {
            activityHistoryRepository.remove(id)
        }
    }

    fun clearActivityHistory() {
        applicationScope.launch {
            activityHistoryRepository.clearAll()
        }
    }

    suspend fun importCustomIcon(targetKey: String, uri: Uri): Boolean {
        val fileName = customActivityIconRepository.importImageFromUri(targetKey, uri) ?: return false
        val currentMap = CustomActivityIconRepository.decodeAssignments(currentPreferences.customIconAssignmentsJson)
        val oldFile = currentMap[targetKey]?.imageFileName
        val updated = currentMap.toMutableMap().apply {
            put(targetKey, CustomIconAssignment(targetKey = targetKey, imageFileName = fileName))
        }
        preferencesRepository.updatePreferences {
            it.copy(customIconAssignmentsJson = CustomActivityIconRepository.encodeAssignments(updated))
        }
        if (oldFile != null && oldFile != fileName) {
            customActivityIconRepository.deleteImageFile(oldFile)
        }
        return true
    }

    fun clearCustomIcon(targetKey: String) {
        val currentMap = CustomActivityIconRepository.decodeAssignments(currentPreferences.customIconAssignmentsJson)
        val oldFile = currentMap[targetKey]?.imageFileName
        val updated = currentMap.toMutableMap().apply { remove(targetKey) }
        applicationScope.launch {
            preferencesRepository.updatePreferences {
                it.copy(customIconAssignmentsJson = CustomActivityIconRepository.encodeAssignments(updated))
            }
        }
        customActivityIconRepository.deleteImageFile(oldFile)
    }
}
