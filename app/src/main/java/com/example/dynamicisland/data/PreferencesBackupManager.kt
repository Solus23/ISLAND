package com.example.dynamicisland.data

import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IdleTapAction
import com.example.dynamicisland.domain.model.IslandAnimationFeel
import com.example.dynamicisland.domain.model.IslandIdleStyle
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.dynamicisland.domain.model.PerAppRule
import com.example.dynamicisland.domain.model.PillAlignment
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
            put("animationFeel", prefs.animationFeel.name)
            put("notificationFlashEnabled", prefs.notificationFlashEnabled)
            put("notificationStretchEnabled", prefs.notificationStretchEnabled)
            put("chargingPulseEnabled", prefs.chargingPulseEnabled)
            put("accentPreset", prefs.accentPreset.name)
            put("fxMode", prefs.fxMode.name)
            put("reducedMotion", prefs.reducedMotion)
            put("cutoutProfile", prefs.cutoutProfile.name)

            put("expandedWidthPercent", prefs.expandedWidthPercent.toDouble())
            put("expandedPaddingDp", prefs.expandedPaddingDp.toDouble())
            put("expandedCornerRadiusDp", prefs.expandedCornerRadiusDp.toDouble())
            put("expandedTopOffsetDp", prefs.expandedTopOffsetDp.toDouble())
            put("compactIconScale", prefs.compactIconScale.toDouble())
            put("pillAlignment", prefs.pillAlignment.name)

            put("enableSplitBubble", prefs.enableSplitBubble)
            put("enableLiveWaveform", prefs.enableLiveWaveform)
            put("enableArtworkTint", prefs.enableArtworkTint)
            put("enableBackdropBlur", false)
            put("idleStyle", prefs.idleStyle.name)
            put("earCurveRadiusDp", prefs.earCurveRadiusDp.toDouble())
            put("notchPetStyle", prefs.notchPetStyle.name)
            put("pixelMatrixEnabled", prefs.pixelMatrixEnabled)
            put("rgbCircularBorderEnabled", prefs.rgbCircularBorderEnabled)
            put("showPixelEqualizer", prefs.showPixelEqualizer)
            put("borderWidthPx", prefs.borderWidthPx.toDouble())
            if (!prefs.customBorderColorHex.isNullOrBlank()) put("customBorderColorHex", prefs.customBorderColorHex)
            if (!prefs.customBorderSecondaryHex.isNullOrBlank()) put("customBorderSecondaryHex", prefs.customBorderSecondaryHex)
            put("borderGradientEnabled", prefs.borderGradientEnabled)
            if (!prefs.customAccentColorHex.isNullOrBlank()) put("customAccentColorHex", prefs.customAccentColorHex)
            put("showLiveAppIconBadge", prefs.showLiveAppIconBadge)
            put("liveAppIconInMiniPill", prefs.liveAppIconInMiniPill)

            put("showIdleIndicatorDot", prefs.showIdleIndicatorDot)
            put("showExpandedArtwork", prefs.showExpandedArtwork)
            put("showMediaScrubber", prefs.showMediaScrubber)
            put("showMediaLyrics", prefs.showMediaLyrics)
            put("showAudioOutputChip", prefs.showAudioOutputChip)
            put("showNotificationPreview", prefs.showNotificationPreview)
            put("showHubFlipClock", prefs.showHubFlipClock)
            put("showHubQuickCalc", prefs.showHubQuickCalc)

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

            put("appThemeMode", prefs.appThemeMode.name)
            put("useNeumorphism", prefs.useNeumorphism)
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
            put("idleTapAction", prefs.idleTapAction.name)
            put("tapOutsideToCollapse", prefs.tapOutsideToCollapse)
            put("doubleTapOpensApp", prefs.doubleTapOpensApp)
            put("dragRepositionEnabled", prefs.dragRepositionEnabled)
            put("longPressAction", prefs.longPressAction.name)
            put("swipeHorizontalEnabled", prefs.swipeHorizontalEnabled)
            put("swipeUpToDismissEnabled", prefs.swipeUpToDismissEnabled)
            put("gestureSensitivity", prefs.gestureSensitivity.toDouble())
            put("autoHideDurationSec", prefs.autoHideDurationSec)
            put("expandedAutoCollapseSec", prefs.expandedAutoCollapseSec)
            put("showAutoTimeoutBar", prefs.showAutoTimeoutBar)
            put("autoExpandOnAlert", prefs.autoExpandOnAlert)
            put("hapticFeedback", prefs.hapticFeedback)
            put("autoStartOnBoot", prefs.autoStartOnBoot)
            put("showExpandedMediaBackdrop", prefs.showExpandedMediaBackdrop)
            put("wakeWordEnabled", prefs.wakeWordEnabled)
            put("wakePhrase", prefs.wakePhrase)
            put("aiProviderId", prefs.aiProviderId)
            put("aiCustomBaseUrl", prefs.aiCustomBaseUrl)
            put("aiProviderModelsJson", prefs.aiProviderModelsJson)
            put("aiAgentModel", prefs.aiAgentModel)
            put("aiLiveModel", prefs.aiLiveModel)
            put("aiSpeakReplies", prefs.aiSpeakReplies)
            put("aiAllowNotifActions", prefs.aiAllowNotifActions)
            put("hideDuringScreenRecording", prefs.hideDuringScreenRecording)
            put("manualHideIsland", prefs.manualHideIsland)
            put("cutoutProtectionMode", prefs.cutoutProtectionMode.name)
            put("cutoutManualWidthDp", prefs.cutoutManualWidthDp.toDouble())
            put("cutoutManualHeightDp", prefs.cutoutManualHeightDp.toDouble())
            put("cutoutManualPaddingDp", prefs.cutoutManualPaddingDp.toDouble())
            put("activeProfileId", prefs.activeProfileId)
            put("performanceMode", prefs.performanceMode.name)
            put("spatialAudioEnabled", prefs.spatialAudioEnabled)
            put("spatialAudioVolume", prefs.spatialAudioVolume.toDouble())
            put("aiMemoryEnabled", prefs.aiMemoryEnabled)
            put("progressiveTypographyEnabled", prefs.progressiveTypographyEnabled)
            put("progressiveTypographySpeed", prefs.progressiveTypographySpeed.toDouble())
            put("progressiveTypographyDurationMs", prefs.progressiveTypographyDurationMs)
            put("progressiveTypographyRevealDelay", prefs.progressiveTypographyRevealDelay.toDouble())
            put("textReflowEnabled", prefs.textReflowEnabled)
            put("textReflowSpeed", prefs.textReflowSpeed.toDouble())
            put("textReflowDurationMs", prefs.textReflowDurationMs)
            put("fingerTrackingExpansionEnabled", prefs.fingerTrackingExpansionEnabled)
            put("fingerTrackingSensitivity", prefs.fingerTrackingSensitivity.toDouble())
            put("fingerTrackingSnapPoint", prefs.fingerTrackingSnapPoint.toDouble())
            put("fingerTrackingSnapSpeed", prefs.fingerTrackingSnapSpeed.toDouble())
            put("singleSurfaceRenderingEnabled", prefs.singleSurfaceRenderingEnabled)
            put("singleSurfaceDurationMs", prefs.singleSurfaceDurationMs)
            put("singleSurfaceSpeed", prefs.singleSurfaceSpeed.toDouble())
            put("appFontPack", prefs.appFontPack.name)
            put("pillFontPack", prefs.pillFontPack.name)
            put("appIntroAnimationEnabled", prefs.appIntroAnimationEnabled)
            put("appIntroStyle", prefs.appIntroStyle.name)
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
            animationFeel = enumOrDefault(root.optString("animationFeel"), current.animationFeel),
            notificationFlashEnabled = root.optBoolean("notificationFlashEnabled", current.notificationFlashEnabled),
            notificationStretchEnabled = root.optBoolean("notificationStretchEnabled", current.notificationStretchEnabled),
            chargingPulseEnabled = root.optBoolean("chargingPulseEnabled", current.chargingPulseEnabled),
            accentPreset = enumOrDefault(root.optString("accentPreset"), current.accentPreset),
            fxMode = enumOrDefault(root.optString("fxMode"), current.fxMode),
            reducedMotion = root.optBoolean("reducedMotion", current.reducedMotion),
            cutoutProfile = enumOrDefault(root.optString("cutoutProfile"), current.cutoutProfile),

            expandedWidthPercent = floatInRange(root, "expandedWidthPercent", current.expandedWidthPercent, 70f, 98f),
            expandedPaddingDp = floatInRange(root, "expandedPaddingDp", current.expandedPaddingDp, 10f, 24f),
            expandedCornerRadiusDp = floatInRange(root, "expandedCornerRadiusDp", current.expandedCornerRadiusDp, 16f, 40f),
            expandedTopOffsetDp = floatInRange(root, "expandedTopOffsetDp", current.expandedTopOffsetDp, 0f, 36f),
            compactIconScale = floatInRange(root, "compactIconScale", current.compactIconScale, 0.8f, 1.3f),
            pillAlignment = enumOrDefault(root.optString("pillAlignment"), current.pillAlignment),

            enableSplitBubble = root.optBoolean("enableSplitBubble", current.enableSplitBubble),
            enableLiveWaveform = root.optBoolean("enableLiveWaveform", current.enableLiveWaveform),
            enableArtworkTint = root.optBoolean("enableArtworkTint", current.enableArtworkTint),
            enableBackdropBlur = false,
            idleStyle = enumOrDefault(root.optString("idleStyle"), current.idleStyle),
            earCurveRadiusDp = floatInRange(root, "earCurveRadiusDp", current.earCurveRadiusDp, 6f, 22f),
            notchPetStyle = enumOrDefault(root.optString("notchPetStyle"), current.notchPetStyle),
            pixelMatrixEnabled = root.optBoolean("pixelMatrixEnabled", current.pixelMatrixEnabled),
            rgbCircularBorderEnabled = root.optBoolean("rgbCircularBorderEnabled", current.rgbCircularBorderEnabled),
            showPixelEqualizer = root.optBoolean("showPixelEqualizer", current.showPixelEqualizer),
            borderWidthPx = floatInRange(root, "borderWidthPx", current.borderWidthPx, 0f, 10f),
            customBorderColorHex = readOptionalHex(root, "customBorderColorHex", current.customBorderColorHex),
            customBorderSecondaryHex = readOptionalHex(root, "customBorderSecondaryHex", current.customBorderSecondaryHex),
            borderGradientEnabled = root.optBoolean("borderGradientEnabled", current.borderGradientEnabled),
            customAccentColorHex = readOptionalHex(root, "customAccentColorHex", current.customAccentColorHex),
            showLiveAppIconBadge = root.optBoolean("showLiveAppIconBadge", current.showLiveAppIconBadge),
            liveAppIconInMiniPill = root.optBoolean("liveAppIconInMiniPill", current.liveAppIconInMiniPill),

            showIdleIndicatorDot = root.optBoolean("showIdleIndicatorDot", current.showIdleIndicatorDot),
            showExpandedArtwork = root.optBoolean("showExpandedArtwork", current.showExpandedArtwork),
            showMediaScrubber = root.optBoolean("showMediaScrubber", current.showMediaScrubber),
            showMediaLyrics = root.optBoolean("showMediaLyrics", current.showMediaLyrics),
            showAudioOutputChip = root.optBoolean("showAudioOutputChip", current.showAudioOutputChip),
            showNotificationPreview = root.optBoolean("showNotificationPreview", current.showNotificationPreview),
            showHubFlipClock = root.optBoolean("showHubFlipClock", current.showHubFlipClock),
            showHubQuickCalc = root.optBoolean("showHubQuickCalc", current.showHubQuickCalc),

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

            appThemeMode = enumOrDefault(root.optString("appThemeMode"), current.appThemeMode),
            useNeumorphism = root.optBoolean("useNeumorphism", current.useNeumorphism),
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
            idleTapAction = enumOrDefault(root.optString("idleTapAction"), current.idleTapAction),
            tapOutsideToCollapse = root.optBoolean("tapOutsideToCollapse", current.tapOutsideToCollapse),
            doubleTapOpensApp = root.optBoolean("doubleTapOpensApp", current.doubleTapOpensApp),
            dragRepositionEnabled = root.optBoolean("dragRepositionEnabled", current.dragRepositionEnabled),
            longPressAction = enumOrDefault(root.optString("longPressAction"), current.longPressAction),
            swipeHorizontalEnabled = root.optBoolean("swipeHorizontalEnabled", current.swipeHorizontalEnabled),
            swipeUpToDismissEnabled = root.optBoolean("swipeUpToDismissEnabled", current.swipeUpToDismissEnabled),
            gestureSensitivity = floatInRange(root, "gestureSensitivity", current.gestureSensitivity, 0.5f, 2.0f),
            autoHideDurationSec = root.optInt("autoHideDurationSec", current.autoHideDurationSec).coerceIn(3, 15),
            expandedAutoCollapseSec = root.optInt("expandedAutoCollapseSec", current.expandedAutoCollapseSec).coerceIn(0, 20),
            showAutoTimeoutBar = root.optBoolean("showAutoTimeoutBar", current.showAutoTimeoutBar),
            autoExpandOnAlert = root.optBoolean("autoExpandOnAlert", current.autoExpandOnAlert),
            hapticFeedback = root.optBoolean("hapticFeedback", current.hapticFeedback),
            autoStartOnBoot = root.optBoolean("autoStartOnBoot", current.autoStartOnBoot),
            showExpandedMediaBackdrop = root.optBoolean("showExpandedMediaBackdrop", current.showExpandedMediaBackdrop),
            wakeWordEnabled = root.optBoolean("wakeWordEnabled", current.wakeWordEnabled),
            wakePhrase = root.optString("wakePhrase", current.wakePhrase).ifBlank { "Hey Island" }.take(40),
            aiProviderId = root.optString("aiProviderId", current.aiProviderId).ifBlank { "GEMINI" }.take(32),
            aiCustomBaseUrl = root.optString("aiCustomBaseUrl", current.aiCustomBaseUrl).trim().take(240),
            aiProviderModelsJson = root.optString("aiProviderModelsJson", current.aiProviderModelsJson).ifBlank { "{}" }.take(4000),
            aiAgentModel = root.optString("aiAgentModel", current.aiAgentModel).ifBlank { "gemini-3.8-flash" }.take(120),
            aiLiveModel = root.optString("aiLiveModel", current.aiLiveModel).ifBlank { "gemini-live-1" }.take(120),
            aiSpeakReplies = root.optBoolean("aiSpeakReplies", current.aiSpeakReplies),
            aiAllowNotifActions = root.optBoolean("aiAllowNotifActions", current.aiAllowNotifActions),
            hideDuringScreenRecording = root.optBoolean("hideDuringScreenRecording", current.hideDuringScreenRecording),
            manualHideIsland = root.optBoolean("manualHideIsland", current.manualHideIsland),
            cutoutProtectionMode = enumOrDefault(root.optString("cutoutProtectionMode"), current.cutoutProtectionMode),
            cutoutManualWidthDp = floatInRange(root, "cutoutManualWidthDp", current.cutoutManualWidthDp, 0f, 160f),
            cutoutManualHeightDp = floatInRange(root, "cutoutManualHeightDp", current.cutoutManualHeightDp, 0f, 72f),
            cutoutManualPaddingDp = floatInRange(root, "cutoutManualPaddingDp", current.cutoutManualPaddingDp, 0f, 16f),
            activeProfileId = root.optString("activeProfileId", current.activeProfileId).ifBlank { "everyday" }.take(40),
            performanceMode = enumOrDefault(root.optString("performanceMode"), current.performanceMode),
            spatialAudioEnabled = root.optBoolean("spatialAudioEnabled", current.spatialAudioEnabled),
            spatialAudioVolume = floatInRange(root, "spatialAudioVolume", current.spatialAudioVolume, 0f, 1f),
            aiMemoryEnabled = root.optBoolean("aiMemoryEnabled", current.aiMemoryEnabled),
            progressiveTypographyEnabled = root.optBoolean("progressiveTypographyEnabled", current.progressiveTypographyEnabled),
            progressiveTypographySpeed = floatInRange(root, "progressiveTypographySpeed", current.progressiveTypographySpeed, 0.5f, 2.0f),
            progressiveTypographyDurationMs = root.optInt("progressiveTypographyDurationMs", current.progressiveTypographyDurationMs).coerceIn(100, 600),
            progressiveTypographyRevealDelay = floatInRange(root, "progressiveTypographyRevealDelay", current.progressiveTypographyRevealDelay, 0.0f, 0.45f),
            textReflowEnabled = root.optBoolean("textReflowEnabled", current.textReflowEnabled),
            textReflowSpeed = floatInRange(root, "textReflowSpeed", current.textReflowSpeed, 0.5f, 2.0f),
            textReflowDurationMs = root.optInt("textReflowDurationMs", current.textReflowDurationMs).coerceIn(100, 600),
            fingerTrackingExpansionEnabled = root.optBoolean("fingerTrackingExpansionEnabled", current.fingerTrackingExpansionEnabled),
            fingerTrackingSensitivity = floatInRange(root, "fingerTrackingSensitivity", current.fingerTrackingSensitivity, 0.5f, 2.0f),
            fingerTrackingSnapPoint = floatInRange(root, "fingerTrackingSnapPoint", current.fingerTrackingSnapPoint, 0.2f, 0.8f),
            fingerTrackingSnapSpeed = floatInRange(root, "fingerTrackingSnapSpeed", current.fingerTrackingSnapSpeed, 0.5f, 2.0f),
            singleSurfaceRenderingEnabled = root.optBoolean("singleSurfaceRenderingEnabled", current.singleSurfaceRenderingEnabled),
            singleSurfaceDurationMs = root.optInt("singleSurfaceDurationMs", current.singleSurfaceDurationMs).coerceIn(100, 600),
            singleSurfaceSpeed = floatInRange(root, "singleSurfaceSpeed", current.singleSurfaceSpeed, 0.5f, 2.0f),
            appFontPack = enumOrDefault(root.optString("appFontPack"), current.appFontPack),
            pillFontPack = enumOrDefault(root.optString("pillFontPack"), current.pillFontPack),
            appIntroAnimationEnabled = root.optBoolean("appIntroAnimationEnabled", current.appIntroAnimationEnabled),
            appIntroStyle = enumOrDefault(root.optString("appIntroStyle"), current.appIntroStyle)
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

    private fun readOptionalHex(
        root: JSONObject,
        key: String,
        fallback: String?
    ): String? {
        if (!root.has(key)) return fallback
        val raw = root.optString(key).trim()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return null
        val cleaned = raw.removePrefix("#")
        return if ((cleaned.length == 6 || cleaned.length == 8) && cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            "#${cleaned.uppercase()}"
        } else {
            fallback
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T {
        if (name.isBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }
}
