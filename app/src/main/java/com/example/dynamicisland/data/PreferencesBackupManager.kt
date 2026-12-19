package com.example.dynamicisland.data

import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.TapAction
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON serializer/deserializer for zero-permission SAF settings backup & restore.
 * Validates schemaVersion, safely falls back on unknown enums, clamps numeric ranges,
 * and preserves the live `islandEnabled` toggle from the current runtime state.
 */
object PreferencesBackupManager {
    const val SCHEMA_VERSION = 1

    fun exportToJson(prefs: IslandPreferences): String {
        val root = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("stylePreset", prefs.stylePreset.name)
            put("glassClarity", prefs.glassClarity.name)
            put("glassTone", prefs.glassTone.name)
            put("compactWidthDp", prefs.compactWidthDp.toDouble())
            put("compactHeightDp", prefs.compactHeightDp.toDouble())
            put("topMarginDp", prefs.topMarginDp.toDouble())
            put("horizontalOffsetDp", prefs.horizontalOffsetDp.toDouble())
            put("cornerRadiusDp", prefs.cornerRadiusDp.toDouble())
            put("glassOpacity", prefs.glassOpacity.toDouble())
            put("glowIntensity", prefs.glowIntensity.toDouble())
            put("animationSpeed", prefs.animationSpeed.toDouble())
            put("accentPreset", prefs.accentPreset.name)
            put("reducedMotion", prefs.reducedMotion)

            put("enableSplitBubble", prefs.enableSplitBubble)
            put("enableLiveWaveform", prefs.enableLiveWaveform)
            put("enableArtworkTint", prefs.enableArtworkTint)
            put("enableBackdropBlur", prefs.enableBackdropBlur)

            put("enableNotifications", prefs.enableNotifications)
            put("enableMedia", prefs.enableMedia)
            put("enableCharging", prefs.enableCharging)
            put("enableBatteryAlerts", prefs.enableBatteryAlerts)
            put("enableChargingTelemetry", prefs.enableChargingTelemetry)
            put("enableBluetooth", prefs.enableBluetooth)
            put("enableVolume", prefs.enableVolume)
            put("enableTimer", prefs.enableTimer)
            put("enableStopwatch", prefs.enableStopwatch)
            put("enableCalls", prefs.enableCalls)
            put("enableRingerMode", prefs.enableRingerMode)
            put("enableFlashlight", prefs.enableFlashlight)
            put("enablePrivacyDots", prefs.enablePrivacyDots)
            put("enableNotificationHistory", prefs.enableNotificationHistory)

            put("enableSmartDrop", prefs.enableSmartDrop)
            put("enableLiveProgress", prefs.enableLiveProgress)
            put("enableNavigationPill", prefs.enableNavigationPill)
            put("enableDownloadProgress", prefs.enableDownloadProgress)
            put("enableOtpQuickCopy", prefs.enableOtpQuickCopy)

            put("appThemeMode", prefs.appThemeMode.name)
            put("hideWhenIdle", prefs.hideWhenIdle)
            put("hideInLandscape", prefs.hideInLandscape)
            put("showOnLockScreen", prefs.showOnLockScreen)
            put("hideSensitiveOnLockScreen", prefs.hideSensitiveOnLockScreen)

            put("autoHideInAppsEnabled", prefs.autoHideInAppsEnabled)
            put("hiddenInPackages", JSONArray(prefs.hiddenInPackages.sorted()))

            put("preferAccessibilityOverlay", prefs.preferAccessibilityOverlay)
            put("suppressSystemHeadsUp", prefs.suppressSystemHeadsUp)

            put("filterAllApps", prefs.filterAllApps)
            put("allowedNotificationPackages", JSONArray(prefs.allowedNotificationPackages.sorted()))

            put("tapAction", prefs.tapAction.name)
            put("longPressAction", prefs.longPressAction.name)
            put("swipeHorizontalEnabled", prefs.swipeHorizontalEnabled)
            put("swipeUpToDismissEnabled", prefs.swipeUpToDismissEnabled)
            put("gestureSensitivity", prefs.gestureSensitivity.toDouble())
            put("autoHideDurationSec", prefs.autoHideDurationSec)
            put("hapticFeedback", prefs.hapticFeedback)
            put("autoStartOnBoot", prefs.autoStartOnBoot)
        }
        return root.toString(2)
    }

    fun importFromJson(
        json: String,
        current: IslandPreferences = IslandPreferences()
    ): Result<IslandPreferences> = runCatching {
        require(json.isNotBlank()) { "Backup file is empty." }
        val root = JSONObject(json)
        val version = root.optInt("schemaVersion", -1)
        require(version == SCHEMA_VERSION) {
            "Unsupported backup version ($version). Expected version $SCHEMA_VERSION."
        }

        current.copy(
            islandEnabled = current.islandEnabled,
            stylePreset = enumOrDefault(root.optString("stylePreset"), current.stylePreset),
            glassClarity = enumOrDefault(root.optString("glassClarity"), current.glassClarity),
            glassTone = enumOrDefault(root.optString("glassTone"), current.glassTone),
            compactWidthDp = floatInRange(root, "compactWidthDp", current.compactWidthDp, 104f, 220f),
            compactHeightDp = floatInRange(root, "compactHeightDp", current.compactHeightDp, 28f, 48f),
            topMarginDp = floatInRange(root, "topMarginDp", current.topMarginDp, 0f, 48f),
            horizontalOffsetDp = floatInRange(root, "horizontalOffsetDp", current.horizontalOffsetDp, -80f, 80f),
            cornerRadiusDp = floatInRange(root, "cornerRadiusDp", current.cornerRadiusDp, 16f, 38f),
            glassOpacity = floatInRange(root, "glassOpacity", current.glassOpacity, 0.32f, 0.98f),
            glowIntensity = floatInRange(root, "glowIntensity", current.glowIntensity, 0f, 1f),
            animationSpeed = floatInRange(root, "animationSpeed", current.animationSpeed, 0.6f, 1.6f),
            accentPreset = enumOrDefault(root.optString("accentPreset"), current.accentPreset),
            reducedMotion = root.optBoolean("reducedMotion", current.reducedMotion),

            enableSplitBubble = root.optBoolean("enableSplitBubble", current.enableSplitBubble),
            enableLiveWaveform = root.optBoolean("enableLiveWaveform", current.enableLiveWaveform),
            enableArtworkTint = root.optBoolean("enableArtworkTint", current.enableArtworkTint),
            enableBackdropBlur = root.optBoolean("enableBackdropBlur", current.enableBackdropBlur),

            enableNotifications = root.optBoolean("enableNotifications", current.enableNotifications),
            enableMedia = root.optBoolean("enableMedia", current.enableMedia),
            enableCharging = root.optBoolean("enableCharging", current.enableCharging),
            enableBatteryAlerts = root.optBoolean("enableBatteryAlerts", current.enableBatteryAlerts),
            enableChargingTelemetry = root.optBoolean("enableChargingTelemetry", current.enableChargingTelemetry),
            enableBluetooth = root.optBoolean("enableBluetooth", current.enableBluetooth),
            enableVolume = root.optBoolean("enableVolume", current.enableVolume),
            enableTimer = root.optBoolean("enableTimer", current.enableTimer),
            enableStopwatch = root.optBoolean("enableStopwatch", current.enableStopwatch),
            enableCalls = root.optBoolean("enableCalls", current.enableCalls),
            enableRingerMode = root.optBoolean("enableRingerMode", current.enableRingerMode),
            enableFlashlight = root.optBoolean("enableFlashlight", current.enableFlashlight),
            enablePrivacyDots = root.optBoolean("enablePrivacyDots", current.enablePrivacyDots),
            enableNotificationHistory = root.optBoolean("enableNotificationHistory", current.enableNotificationHistory),

            enableSmartDrop = root.optBoolean("enableSmartDrop", current.enableSmartDrop),
            enableLiveProgress = root.optBoolean("enableLiveProgress", current.enableLiveProgress),
            enableNavigationPill = root.optBoolean("enableNavigationPill", current.enableNavigationPill),
            enableDownloadProgress = root.optBoolean("enableDownloadProgress", current.enableDownloadProgress),
            enableOtpQuickCopy = root.optBoolean("enableOtpQuickCopy", current.enableOtpQuickCopy),

            appThemeMode = enumOrDefault(root.optString("appThemeMode"), current.appThemeMode),
            hideWhenIdle = root.optBoolean("hideWhenIdle", current.hideWhenIdle),
            hideInLandscape = root.optBoolean("hideInLandscape", current.hideInLandscape),
            showOnLockScreen = root.optBoolean("showOnLockScreen", current.showOnLockScreen),
            hideSensitiveOnLockScreen = root.optBoolean("hideSensitiveOnLockScreen", current.hideSensitiveOnLockScreen),

            autoHideInAppsEnabled = root.optBoolean("autoHideInAppsEnabled", current.autoHideInAppsEnabled),
            hiddenInPackages = readStringSet(root, "hiddenInPackages", current.hiddenInPackages),

            preferAccessibilityOverlay = root.optBoolean("preferAccessibilityOverlay", current.preferAccessibilityOverlay),
            suppressSystemHeadsUp = root.optBoolean("suppressSystemHeadsUp", current.suppressSystemHeadsUp),

            filterAllApps = root.optBoolean("filterAllApps", current.filterAllApps),
            allowedNotificationPackages = readStringSet(root, "allowedNotificationPackages", current.allowedNotificationPackages),

            tapAction = enumOrDefault(root.optString("tapAction"), current.tapAction),
            longPressAction = enumOrDefault(root.optString("longPressAction"), current.longPressAction),
            swipeHorizontalEnabled = root.optBoolean("swipeHorizontalEnabled", current.swipeHorizontalEnabled),
            swipeUpToDismissEnabled = root.optBoolean("swipeUpToDismissEnabled", current.swipeUpToDismissEnabled),
            gestureSensitivity = floatInRange(root, "gestureSensitivity", current.gestureSensitivity, 0.5f, 2.0f),
            autoHideDurationSec = root.optInt("autoHideDurationSec", current.autoHideDurationSec).coerceIn(3, 15),
            hapticFeedback = root.optBoolean("hapticFeedback", current.hapticFeedback),
            autoStartOnBoot = root.optBoolean("autoStartOnBoot", current.autoStartOnBoot)
        )
    }

    private fun floatInRange(
        root: JSONObject,
        key: String,
        fallback: Float,
        min: Float,
        max: Float
    ): Float {
        if (!root.has(key)) return fallback
        val raw = root.optDouble(key, fallback.toDouble())
        if (raw.isNaN() || raw.isInfinite()) return fallback
        return raw.toFloat().coerceIn(min, max)
    }

    private fun readStringSet(
        root: JSONObject,
        key: String,
        fallback: Set<String>
    ): Set<String> {
        val array = root.optJSONArray(key) ?: return fallback
        return buildSet {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T {
        if (name.isBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }
}
