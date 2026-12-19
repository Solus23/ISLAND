package com.example.dynamicisland.domain.model

data class PermissionSnapshot(
    val overlayGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val bluetoothConnectGranted: Boolean = false,
    val readPhoneStateGranted: Boolean = false,
    val answerPhoneCallsGranted: Boolean = false,
    val accessibilityServiceEnabled: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val writeSecureSettingsGranted: Boolean = false
) {
    val coreOverlayReady: Boolean
        get() = overlayGranted || accessibilityServiceEnabled

    val powerScorePercent: Int
        get() {
            var score = 0
            if (overlayGranted) score += 20
            if (notificationListenerGranted) score += 25
            if (accessibilityServiceEnabled) score += 25
            if (ignoringBatteryOptimizations) score += 15
            if (writeSecureSettingsGranted) score += 15
            return score.coerceIn(0, 100)
        }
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
    val overlayLayerLabel: String = "Stopped",
    val notificationListenerConnected: Boolean,
    val accessibilityEnabled: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val writeSecureSettingsGranted: Boolean = false,
    val cutoutSummary: String = "Not calibrated",
    val activeActivityCount: Int,
    val activePrimaryType: String,
    val displayState: String,
    val supportsRenderEffectBlur: Boolean,
    val lastError: String? = null
)
