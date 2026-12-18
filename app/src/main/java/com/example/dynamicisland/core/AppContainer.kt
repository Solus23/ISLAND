package com.example.dynamicisland.core

import android.content.Context
import android.content.Intent
import com.example.dynamicisland.data.DataStorePreferencesRepository
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.repository.PreferencesRepository
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.SmartActionType
import com.example.dynamicisland.integrations.BatteryIntegration
import com.example.dynamicisland.integrations.BluetoothIntegration
import com.example.dynamicisland.integrations.CallIntegration
import com.example.dynamicisland.integrations.ClipboardAndDropIntegration
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.integrations.MediaIntegration
import com.example.dynamicisland.integrations.TimerIntegration
import com.example.dynamicisland.integrations.VolumeIntegration
import com.example.dynamicisland.permissions.PermissionManager
import com.example.dynamicisland.services.IslandOverlayService
import com.example.dynamicisland.services.TestNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppContainer(private val context: Context) {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferencesRepository: PreferencesRepository = DataStorePreferencesRepository(context)
    val permissionManager = PermissionManager(context)
    val stateEngine = ActivityStateEngine()
    val activityManager = IslandActivityManager(stateEngine = stateEngine, scope = applicationScope)

    val batteryIntegration = BatteryIntegration(context, activityManager)
    val bluetoothIntegration = BluetoothIntegration(context, activityManager)
    val volumeIntegration = VolumeIntegration(context, activityManager)
    val timerIntegration = TimerIntegration(activityManager, applicationScope)
    val mediaIntegration = MediaIntegration(context, activityManager, applicationScope)
    val callIntegration = CallIntegration(context, activityManager, applicationScope)
    val clipboardAndDropIntegration = ClipboardAndDropIntegration(context, activityManager)
    val testNotificationHelper = TestNotificationHelper(context)

    private val _preferencesState = MutableStateFlow(IslandPreferences())
    val preferencesState: StateFlow<IslandPreferences> = _preferencesState.asStateFlow()

    val currentPreferences: IslandPreferences
        get() = _preferencesState.value

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _lastOverlayError = MutableStateFlow<String?>(null)
    val lastOverlayError: StateFlow<String?> = _lastOverlayError.asStateFlow()

    init {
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
        if (permissionManager.readSnapshot().notificationListenerGranted) {
            mediaIntegration.start()
        }
        if (prefs.enableCalls) {
            callIntegration.start()
        }
        clipboardAndDropIntegration.start()
    }

    fun stopCoreIntegrations() {
        batteryIntegration.stop()
        bluetoothIntegration.stop()
        volumeIntegration.stop()
        mediaIntegration.stop()
        callIntegration.stop()
        clipboardAndDropIntegration.stop()
        timerIntegration.stopAll()
    }

    fun setOverlayServiceStatus(running: Boolean, error: String? = null) {
        _overlayRunning.value = running
        if (error != null || running) {
            _lastOverlayError.value = error
        }
    }

    fun syncOverlayServiceState(prefs: IslandPreferences = _preferencesState.value) {
        val canDraw = permissionManager.readSnapshot().overlayGranted
        if (prefs.islandEnabled && canDraw) {
            startCoreIntegrations()
            val intent = Intent(context, IslandOverlayService::class.java)
            runCatching {
                context.startForegroundService(intent)
            }.onFailure { err ->
                _lastOverlayError.value = err.message ?: "Failed to start overlay service"
            }
        } else if (!prefs.islandEnabled && _overlayRunning.value) {
            context.stopService(Intent(context, IslandOverlayService::class.java))
        }
    }

    fun handleDismissActivity(activity: IslandActivity) {
        when (activity) {
            is IslandActivity.NotificationAlert -> {
                IslandNotificationListenerService.dismissNotificationIfAllowed(activity)
                activityManager.dismissCurrentActivity()
            }
            is IslandActivity.TimerActivity -> {
                timerIntegration.resetTimer()
            }
            is IslandActivity.StopwatchActivity -> {
                timerIntegration.resetStopwatch()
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
            is IslandActivity.MediaPlayback -> {
                launchPackage(activity.packageName)
            }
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

    private fun launchSelf() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (launch != null) runCatching { context.startActivity(launch) }
    }

    private fun launchPackage(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun applyPreferencesToIntegrations(prefs: IslandPreferences) {
        batteryIntegration.updatePreferences(
            chargingEnabled = prefs.enableCharging,
            batteryAlertsEnabled = prefs.enableBatteryAlerts
        )
        bluetoothIntegration.setEnabled(prefs.enableBluetooth)
        volumeIntegration.setEnabled(prefs.enableVolume)
        timerIntegration.updatePreferences(
            timerEnabled = prefs.enableTimer,
            stopwatchEnabled = prefs.enableStopwatch
        )
        mediaIntegration.setEnabled(prefs.enableMedia)
        callIntegration.setEnabled(prefs.enableCalls)
        clipboardAndDropIntegration.setEnabled(prefs.enableSmartDrop)
        if (!prefs.enableNotifications) {
            activityManager.removeByType(ActivityType.NOTIFICATION)
        }
        if (!prefs.enableLiveProgress) {
            activityManager.removeByType(ActivityType.LIVE_PROGRESS)
        }
    }
}
