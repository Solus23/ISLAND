package com.example.dynamicisland.data

import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.PerAppRule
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
            put("glassOpacity", 1.0)
            put("glowIntensity", prefs.glowIntensity.toDouble())
            put("animationSpeed", prefs.animationSpeed.toDouble())
            put("accentPreset", prefs.accentPreset.name)
            put("fxMode", prefs.fxMode.name)
            put("reducedMotion", prefs.reducedMotion)
            put("cutoutProfile", prefs.cutoutProfile.name)

            put("enableSplitBubble", prefs.enableSplitBubble)
            put("enableLiveWaveform", prefs.enableLiveWaveform)
            put("enableArtworkTint", prefs.enableArtworkTint)
            put("enableBackdropBlur", false)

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
            put("enableDeviceStatusIndicators", prefs.enableDeviceStatusIndicators)
            put("enableNotificationHistory", prefs.enableNotificationHistory)

            put("enableSmartDrop", prefs.enableSmartDrop)
            put("enableLiveProgress", prefs.enableLiveProgress)
            put("enableNavigationPill", prefs.enableNavigationPill)
            put("enableDownloadProgress", prefs.enableDownloadProgress)
            put("enableOtpQuickCopy", prefs.enableOtpQuickCopy)

            put("appThemeMode", AppThemeMode.DARK.name)
            put("hideWhenIdle", prefs.hideWhenIdle)
            put("hideInLandscape", prefs.hideInLandscape)
            put("showOnLockScreen", prefs.showOnLockScreen)
            put("hideSensitiveOnLockScreen", prefs.hideSensitiveOnLockScreen)

            put("autoHideInAppsEnabled", prefs.autoHideInAppsEnabled)
            put("hiddenInPackages", JSONArray(prefs.hiddenInPackages.sorted()))
            put("perAppRules", encodePerAppRules(prefs.perAppRules))

            put("preferAccessibilityOverlay", prefs.preferAccessibilityOverlay)
            put("suppressSystemHeadsUp", prefs.suppressSystemHeadsUp)

            put("filterAllApps", prefs.filterAllApps)
            put("allowedNotificationPackages", JSONArray(prefs.allowedNotificationPackages.sorted()))

            put("tapAction", prefs.tapAction.name)
            put("doubleTapOpensApp", prefs.doubleTapOpensApp)
            put("dragRepositionEnabled", prefs.dragRepositionEnabled)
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
            glassTone = GlassTone.DARK,
            compactWidthDp = floatInRange(root, "compactWidthDp", current.compactWidthDp, 104f, 220f),
            compactHeightDp = floatInRange(root, "compactHeightDp", current.compactHeightDp, 28f, 48f),
            topMarginDp = floatInRange(root, "topMarginDp", current.topMarginDp, 0f, 48f),
            horizontalOffsetDp = floatInRange(root, "horizontalOffsetDp", current.horizontalOffsetDp, -80f, 80f),
            cornerRadiusDp = floatInRange(root, "cornerRadiusDp", current.cornerRadiusDp, 16f, 38f),
            glassOpacity = 1.0f,
            glowIntensity = floatInRange(root, "glowIntensity", current.glowIntensity, 0f, 1f),
            animationSpeed = floatInRange(root, "animationSpeed", current.animationSpeed, 0.6f, 1.6f),
            accentPreset = enumOrDefault(root.optString("accentPreset"), current.accentPreset),
            fxMode = enumOrDefault(root.optString("fxMode"), current.fxMode),
            reducedMotion = root.optBoolean("reducedMotion", current.reducedMotion),
            cutoutProfile = enumOrDefault(root.optString("cutoutProfile"), current.cutoutProfile),

            enableSplitBubble = root.optBoolean("enableSplitBubble", current.enableSplitBubble),
            enableLiveWaveform = root.optBoolean("enableLiveWaveform", current.enableLiveWaveform),
            enableArtworkTint = root.optBoolean("enableArtworkTint", current.enableArtworkTint),
            enableBackdropBlur = false,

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
            enableDeviceStatusIndicators = root.optBoolean("enableDeviceStatusIndicators", current.enableDeviceStatusIndicators),
            enableNotificationHistory = root.optBoolean("enableNotificationHistory", current.enableNotificationHistory),

            enableSmartDrop = root.optBoolean("enableSmartDrop", current.enableSmartDrop),
            enableLiveProgress = root.optBoolean("enableLiveProgress", current.enableLiveProgress),
            enableNavigationPill = root.optBoolean("enableNavigationPill", current.enableNavigationPill),
            enableDownloadProgress = root.optBoolean("enableDownloadProgress", current.enableDownloadProgress),
            enableOtpQuickCopy = root.optBoolean("enableOtpQuickCopy", current.enableOtpQuickCopy),

            appThemeMode = AppThemeMode.DARK,
            hideWhenIdle = root.optBoolean("hideWhenIdle", current.hideWhenIdle),
            hideInLandscape = root.optBoolean("hideInLandscape", current.hideInLandscape),
            showOnLockScreen = root.optBoolean("showOnLockScreen", current.showOnLockScreen),
            hideSensitiveOnLockScreen = root.optBoolean("hideSensitiveOnLockScreen", current.hideSensitiveOnLockScreen),

            autoHideInAppsEnabled = root.optBoolean("autoHideInAppsEnabled", current.autoHideInAppsEnabled),
            hiddenInPackages = readStringSet(root, "hiddenInPackages", current.hiddenInPackages),
            perAppRules = readPerAppRules(root, "perAppRules", current.perAppRules),

            preferAccessibilityOverlay = root.optBoolean("preferAccessibilityOverlay", current.preferAccessibilityOverlay),
            suppressSystemHeadsUp = root.optBoolean("suppressSystemHeadsUp", current.suppressSystemHeadsUp),

            filterAllApps = root.optBoolean("filterAllApps", current.filterAllApps),
            allowedNotificationPackages = readStringSet(root, "allowedNotificationPackages", current.allowedNotificationPackages),

            tapAction = enumOrDefault(root.optString("tapAction"), current.tapAction),
            doubleTapOpensApp = root.optBoolean("doubleTapOpensApp", current.doubleTapOpensApp),
            dragRepositionEnabled = root.optBoolean("dragRepositionEnabled", current.dragRepositionEnabled),
            longPressAction = enumOrDefault(root.optString("longPressAction"), current.longPressAction),
            swipeHorizontalEnabled = root.optBoolean("swipeHorizontalEnabled", current.swipeHorizontalEnabled),
            swipeUpToDismissEnabled = root.optBoolean("swipeUpToDismissEnabled", current.swipeUpToDismissEnabled),
            gestureSensitivity = floatInRange(root, "gestureSensitivity", current.gestureSensitivity, 0.5f, 2.0f),
            autoHideDurationSec = root.optInt("autoHideDurationSec", current.autoHideDurationSec).coerceIn(3, 15),
            hapticFeedback = root.optBoolean("hapticFeedback", current.hapticFeedback),
            autoStartOnBoot = root.optBoolean("autoStartOnBoot", current.autoStartOnBoot)
        )
    }

    private fun encodePerAppRules(rules: Map<String, PerAppRule>): JSONObject {
        val obj = JSONObject()
        rules.forEach { (pkg, rule) ->
            obj.put(
                pkg,
                JSONObject().apply {
                    put("notificationsEnabled", rule.notificationsEnabled)
                    put("priorityOffset", rule.priorityOffset)
                    put("privacyHideBody", rule.privacyHideBody)
                    if (!rule.customAccentHex.isNullOrBlank()) {
                        put("customAccentHex", rule.customAccentHex)
                    }
                }
            )
        }
        return obj
    }

    private fun readPerAppRules(
        root: JSONObject,
        key: String,
        fallback: Map<String, PerAppRule>
    ): Map<String, PerAppRule> {
        val obj = root.optJSONObject(key) ?: return fallback
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val item = obj.optJSONObject(pkg) ?: continue
                put(
                    pkg,
                    PerAppRule(
                        packageName = pkg,
                        notificationsEnabled = item.optBoolean("notificationsEnabled", true),
                        priorityOffset = item.optInt("priorityOffset", 0).coerceIn(-30, 30),
                        privacyHideBody = item.optBoolean("privacyHideBody", false),
                        customAccentHex = item.optString("customAccentHex").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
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
