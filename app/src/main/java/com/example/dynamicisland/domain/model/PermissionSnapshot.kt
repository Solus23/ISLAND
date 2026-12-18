package com.example.dynamicisland.domain.model

data class PermissionSnapshot(
    val overlayGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val bluetoothConnectGranted: Boolean = false,
    val readPhoneStateGranted: Boolean = false
) {
    val coreOverlayReady: Boolean
        get() = overlayGranted
}

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class DiagnosticsReport(
    val androidVersion: String,
    val apiLevel: Int,
    val manufacturer: String,
    val model: String,
    val oemGuidance: String,
    val overlayServiceRunning: Boolean,
    val notificationListenerConnected: Boolean,
    val activeActivityCount: Int,
    val activePrimaryType: String,
    val displayState: String,
    val supportsRenderEffectBlur: Boolean,
    val lastError: String? = null
)
