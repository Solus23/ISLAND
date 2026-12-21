package com.example.dynamicisland.integrations

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.DeviceStatusKind
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import java.util.function.Consumer

/**
 * Unified event-driven real-OS device status monitor.
 * Uses only public non-root Android APIs (no polling loops, no fabricated data):
 * - Wi-Fi connectivity via ConnectivityManager.NetworkCallback (SSID omitted without location perm)
 * - Airplane mode via ACTION_AIRPLANE_MODE_CHANGED
 * - Do Not Disturb via NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED
 * - Battery Saver via PowerManager.ACTION_POWER_SAVE_MODE_CHANGED
 * - Rotation Lock via ContentObserver on Settings.System.ACCELERATOR_ROTATION
 * - USB Connection via android.hardware.usb.action.USB_STATE / ACTION_BATTERY_CHANGED
 * - Screen Recording via WindowManager.addScreenRecordingCallback (API 35+ only)
 */
class DeviceStatusMonitor(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val onStudioEvent: ((com.example.dynamicisland.studio.IslandEventType) -> Unit)? = null
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private var enabled = true
    private var started = false
    private var lastRotationLocked: Boolean? = null
    private var lastWifiConnected: Boolean? = null
    private var screenRecordingCallback: Consumer<Int>? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!enabled || intent == null) return
            when (intent.action) {
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val on = intent.getBooleanExtra("state", false)
                    publishStatus(
                        kind = DeviceStatusKind.AIRPLANE,
                        title = if (on) "Airplane Mode On" else "Airplane Mode Off",
                        subtitle = if (on) "Wireless radios paused" else "Cellular & Wi-Fi restored",
                        isActive = on,
                        autoDismissMs = if (on) null else 3500L
                    )
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val filter = notificationManager?.currentInterruptionFilter
                        ?: NotificationManager.INTERRUPTION_FILTER_ALL
                    val active = filter != NotificationManager.INTERRUPTION_FILTER_ALL
                    val modeText = when (filter) {
                        NotificationManager.INTERRUPTION_FILTER_NONE -> "Total silence"
                        NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms only"
                        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority only"
                        else -> "Notifications allowed"
                    }
                    publishStatus(
                        kind = DeviceStatusKind.DND,
                        title = if (active) "Do Not Disturb" else "DND Off",
                        subtitle = modeText,
                        isActive = active,
                        autoDismissMs = 4500L
                    )
                    onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.FOCUS_MODE)
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val saving = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
                    publishStatus(
                        kind = DeviceStatusKind.BATTERY_SAVER,
                        title = if (saving) "Battery Saver On" else "Battery Saver Off",
                        subtitle = if (saving) "Background limits active" else "Full performance restored",
                        isActive = saving,
                        autoDismissMs = 4500L
                    )
                }
                "android.hardware.usb.action.USB_STATE" -> {
                    val connected = intent.getBooleanExtra("connected", false)
                    val mtp = intent.getBooleanExtra("mtp", false)
                    val ptp = intent.getBooleanExtra("ptp", false)
                    val subtitle = when {
                        !connected -> "USB cable disconnected"
                        mtp -> "File transfer (MTP) ready"
                        ptp -> "Photo transfer (PTP) ready"
                        else -> "USB connected"
                    }
                    if (connected) {
                        publishStatus(
                            kind = DeviceStatusKind.USB,
                            title = "USB Connected",
                            subtitle = subtitle,
                            isActive = true,
                            autoDismissMs = 5000L
                        )
                    } else {
                        activityManager.removeActivity(idFor(DeviceStatusKind.USB))
                    }
                }
            }
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (!enabled) return
            if (lastWifiConnected == true) return
            lastWifiConnected = true
            publishStatus(
                kind = DeviceStatusKind.WIFI,
                title = "Wi-Fi Connected",
                subtitle = "Network active (SSID requires Location perm)",
                isActive = true,
                autoDismissMs = 3500L
            )
            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.NETWORK_CHANGED)
        }

        override fun onLost(network: Network) {
            if (!enabled) return
            if (lastWifiConnected == false) return
            lastWifiConnected = false
            publishStatus(
                kind = DeviceStatusKind.WIFI,
                title = "Wi-Fi Disconnected",
                subtitle = "Switched off Wi-Fi network",
                isActive = false,
                autoDismissMs = 3500L
            )
            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.NETWORK_CHANGED)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!enabled || intent?.action != Intent.ACTION_PACKAGE_ADDED) return
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            val pkg = intent.data?.schemeSpecificPart.orEmpty()
            val label = runCatching {
                val info = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(pkg.substringAfterLast('.'))
            if (label.isNotBlank()) {
                publishStatus(
                    kind = DeviceStatusKind.APP_INSTALL,
                    title = "App Installed",
                    subtitle = label,
                    isActive = true,
                    autoDismissMs = 5000L
                )
                onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.APP_INSTALL)
            }
        }
    }

    private val rotationObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (!enabled) return
            val autoRotate = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
            }.getOrDefault(1)
            val locked = autoRotate == 0
            if (lastRotationLocked == locked) return
            lastRotationLocked = locked
            publishStatus(
                kind = DeviceStatusKind.ROTATION,
                title = if (locked) "Rotation Locked" else "Auto-Rotate On",
                subtitle = if (locked) "Portrait lock enabled" else "Screen follows orientation",
                isActive = locked,
                autoDismissMs = 3500L
            )
            onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.ROTATION_CHANGED)
        }
    }

    fun start() {
        if (started) return
        started = true
        lastRotationLocked = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        }.getOrNull()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction("android.hardware.usb.action.USB_STATE")
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        runCatching {
            val pkgFilter = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply { addDataScheme("package") }
            ContextCompat.registerReceiver(context, packageReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)
        }

        runCatching {
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(req, wifiCallback)
        }

        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                rotationObserver
            )
        }

        if (Build.VERSION.SDK_INT >= 35) {
            registerScreenRecordingApi35()
        }
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { context.unregisterReceiver(packageReceiver) }
        runCatching { connectivityManager?.unregisterNetworkCallback(wifiCallback) }
        runCatching { context.contentResolver.unregisterContentObserver(rotationObserver) }
        if (Build.VERSION.SDK_INT >= 35) {
            unregisterScreenRecordingApi35()
        }
        activityManager.removeByType(ActivityType.DEVICE_STATUS)
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            activityManager.removeByType(ActivityType.DEVICE_STATUS)
        }
    }

    /**
     * Triggers an immediate snapshot of real USB/Battery Saver/DND/Rotation states for diagnostics or preview.
     */
    fun isBatterySaverActive(): Boolean =
        runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)

    fun isUsbPlugged(): Boolean {
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return false
        return sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) == BatteryManager.BATTERY_PLUGGED_USB
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun registerScreenRecordingApi35() {
        val wm = windowManager ?: return
        runCatching {
            val callback = Consumer<Int> { state ->
                if (!enabled) return@Consumer
                val recording = state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
                if (recording) {
                    publishStatus(
                        kind = DeviceStatusKind.SCREEN_RECORDING,
                        title = "Screen Recording",
                        subtitle = "Active capture detected (Android 15+)",
                        isActive = true,
                        autoDismissMs = null
                    )
                    onStudioEvent?.invoke(com.example.dynamicisland.studio.IslandEventType.RECORDING_STATE)
                } else {
                    activityManager.removeActivity(idFor(DeviceStatusKind.SCREEN_RECORDING))
                }
            }
            screenRecordingCallback = callback
            val initial = wm.addScreenRecordingCallback(context.mainExecutor, callback)
            if (initial == WindowManager.SCREEN_RECORDING_STATE_VISIBLE && enabled) {
                publishStatus(
                    kind = DeviceStatusKind.SCREEN_RECORDING,
                    title = "Screen Recording",
                    subtitle = "Active capture detected (Android 15+)",
                    isActive = true,
                    autoDismissMs = null
                )
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun unregisterScreenRecordingApi35() {
        val wm = windowManager ?: return
        val cb = screenRecordingCallback ?: return
        runCatching { wm.removeScreenRecordingCallback(cb) }
        screenRecordingCallback = null
    }

    private fun publishStatus(
        kind: DeviceStatusKind,
        title: String,
        subtitle: String,
        isActive: Boolean,
        autoDismissMs: Long?
    ) {
        val priority = when (kind) {
            DeviceStatusKind.SCREEN_RECORDING -> ActivityPriority.HIGH
            DeviceStatusKind.AIRPLANE, DeviceStatusKind.DND -> ActivityPriority.MEDIUM_HIGH
            else -> ActivityPriority.MEDIUM
        }
        activityManager.upsertActivity(
            activity = IslandActivity.DeviceStatusActivity(
                id = idFor(kind),
                kind = kind,
                title = title,
                subtitle = subtitle,
                isActive = isActive,
                isApiLimited = kind == DeviceStatusKind.SCREEN_RECORDING && Build.VERSION.SDK_INT < 35,
                priority = priority
            ),
            autoDismissAfterMs = autoDismissMs
        )
    }

    companion object {
        fun idFor(kind: DeviceStatusKind): String = "device_status_${kind.name.lowercase()}"
    }
}
