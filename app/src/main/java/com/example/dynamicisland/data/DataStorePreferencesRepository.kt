package com.example.dynamicisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.example.dynamicisland.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_island_prefs"
)

class DataStorePreferencesRepository(
    private val context: Context
) : PreferencesRepository {

    private object Keys {
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val STYLE_PRESET = stringPreferencesKey("style_preset")
        val GLASS_CLARITY = stringPreferencesKey("glass_clarity")
        val GLASS_TONE = stringPreferencesKey("glass_tone")
        val COMPACT_WIDTH_DP = floatPreferencesKey("compact_width_dp")
        val COMPACT_HEIGHT_DP = floatPreferencesKey("compact_height_dp")
        val TOP_MARGIN_DP = floatPreferencesKey("top_margin_dp")
        val HORIZONTAL_OFFSET_DP = floatPreferencesKey("horizontal_offset_dp")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FX_MODE = stringPreferencesKey("fx_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")

        val ENABLE_SPLIT_BUBBLE = booleanPreferencesKey("enable_split_bubble")
        val ENABLE_LIVE_WAVEFORM = booleanPreferencesKey("enable_live_waveform")
        val ENABLE_ARTWORK_TINT = booleanPreferencesKey("enable_artwork_tint")
        val ENABLE_BACKDROP_BLUR = booleanPreferencesKey("enable_backdrop_blur")

        val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")
        val ENABLE_MEDIA = booleanPreferencesKey("enable_media")
        val ENABLE_CHARGING = booleanPreferencesKey("enable_charging")
        val ENABLE_BATTERY_ALERTS = booleanPreferencesKey("enable_battery_alerts")
        val ENABLE_CHARGING_TELEMETRY = booleanPreferencesKey("enable_charging_telemetry")
        val ENABLE_BLUETOOTH = booleanPreferencesKey("enable_bluetooth")
        val ENABLE_VOLUME = booleanPreferencesKey("enable_volume")
        val ENABLE_TIMER = booleanPreferencesKey("enable_timer")
        val ENABLE_STOPWATCH = booleanPreferencesKey("enable_stopwatch")
        val ENABLE_CALLS = booleanPreferencesKey("enable_calls")
        val ENABLE_RINGER_MODE = booleanPreferencesKey("enable_ringer_mode")
        val ENABLE_FLASHLIGHT = booleanPreferencesKey("enable_flashlight")
        val ENABLE_PRIVACY_DOTS = booleanPreferencesKey("enable_privacy_dots")
        val ENABLE_NOTIFICATION_HISTORY = booleanPreferencesKey("enable_notification_history")

        val ENABLE_SMART_DROP = booleanPreferencesKey("enable_smart_drop")
        val ENABLE_LIVE_PROGRESS = booleanPreferencesKey("enable_live_progress")
        val ENABLE_NAVIGATION_PILL = booleanPreferencesKey("enable_navigation_pill")
        val ENABLE_DOWNLOAD_PROGRESS = booleanPreferencesKey("enable_download_progress")
        val ENABLE_OTP_QUICK_COPY = booleanPreferencesKey("enable_otp_quick_copy")

        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val HIDE_WHEN_IDLE = booleanPreferencesKey("hide_when_idle")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
        val HIDE_SENSITIVE_LOCK_SCREEN = booleanPreferencesKey("hide_sensitive_lock_screen")
        val AUTO_HIDE_IN_APPS_ENABLED = booleanPreferencesKey("auto_hide_in_apps_enabled")
        val HIDDEN_IN_PACKAGES = stringSetPreferencesKey("hidden_in_packages")
        val PREFER_ACCESSIBILITY_OVERLAY = booleanPreferencesKey("prefer_accessibility_overlay")
        val SUPPRESS_SYSTEM_HEADS_UP = booleanPreferencesKey("suppress_system_heads_up")

        val FILTER_ALL_APPS = booleanPreferencesKey("filter_all_apps")
        val ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_notification_packages")

        val TAP_ACTION = stringPreferencesKey("tap_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val SWIPE_HORIZONTAL = booleanPreferencesKey("swipe_horizontal")
        val SWIPE_UP_DISMISS = booleanPreferencesKey("swipe_up_dismiss")
        val GESTURE_SENSITIVITY = floatPreferencesKey("gesture_sensitivity")
        val AUTO_HIDE_DURATION_SEC = intPreferencesKey("auto_hide_duration_sec")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val CUTOUT_PROFILE = stringPreferencesKey("cutout_profile")
        val ENABLE_DEVICE_STATUS = booleanPreferencesKey("enable_device_status_indicators")
        val DOUBLE_TAP_OPENS_APP = booleanPreferencesKey("double_tap_opens_app")
        val DRAG_REPOSITION_ENABLED = booleanPreferencesKey("drag_reposition_enabled")
        val PER_APP_RULES_JSON = stringPreferencesKey("per_app_rules_json")
    }

    override val preferences: Flow<IslandPreferences> = context.islandDataStore.data.map(::mapPreferences)

    override suspend fun updatePreferences(transform: (IslandPreferences) -> IslandPreferences) {
        context.islandDataStore.edit { mutablePrefs ->
            val current = mapPreferences(mutablePrefs)
            val updated = transform(current)
            mutablePrefs[Keys.ISLAND_ENABLED] = updated.islandEnabled
            mutablePrefs[Keys.STYLE_PRESET] = updated.stylePreset.name
            mutablePrefs[Keys.GLASS_CLARITY] = updated.glassClarity.name
            mutablePrefs[Keys.GLASS_TONE] = updated.glassTone.name
            mutablePrefs[Keys.COMPACT_WIDTH_DP] = updated.compactWidthDp
            mutablePrefs[Keys.COMPACT_HEIGHT_DP] = updated.compactHeightDp
            mutablePrefs[Keys.TOP_MARGIN_DP] = updated.topMarginDp
            mutablePrefs[Keys.HORIZONTAL_OFFSET_DP] = updated.horizontalOffsetDp
            mutablePrefs[Keys.CORNER_RADIUS_DP] = updated.cornerRadiusDp
            mutablePrefs[Keys.GLASS_OPACITY] = 1.0f
            mutablePrefs[Keys.GLOW_INTENSITY] = updated.glowIntensity
            mutablePrefs[Keys.ANIMATION_SPEED] = updated.animationSpeed
            mutablePrefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            mutablePrefs[Keys.FX_MODE] = updated.fxMode.name
            mutablePrefs[Keys.REDUCED_MOTION] = updated.reducedMotion
            mutablePrefs[Keys.CUTOUT_PROFILE] = updated.cutoutProfile.name
            mutablePrefs[Keys.ENABLE_SPLIT_BUBBLE] = updated.enableSplitBubble
            mutablePrefs[Keys.ENABLE_LIVE_WAVEFORM] = updated.enableLiveWaveform
            mutablePrefs[Keys.ENABLE_ARTWORK_TINT] = updated.enableArtworkTint
            mutablePrefs[Keys.ENABLE_BACKDROP_BLUR] = false
            mutablePrefs[Keys.ENABLE_NOTIFICATIONS] = updated.enableNotifications
            mutablePrefs[Keys.ENABLE_MEDIA] = updated.enableMedia
            mutablePrefs[Keys.ENABLE_CHARGING] = updated.enableCharging
            mutablePrefs[Keys.ENABLE_BATTERY_ALERTS] = updated.enableBatteryAlerts
            mutablePrefs[Keys.ENABLE_CHARGING_TELEMETRY] = updated.enableChargingTelemetry
            mutablePrefs[Keys.ENABLE_BLUETOOTH] = updated.enableBluetooth
            mutablePrefs[Keys.ENABLE_VOLUME] = updated.enableVolume
            mutablePrefs[Keys.ENABLE_TIMER] = updated.enableTimer
            mutablePrefs[Keys.ENABLE_STOPWATCH] = updated.enableStopwatch
            mutablePrefs[Keys.ENABLE_CALLS] = updated.enableCalls
            mutablePrefs[Keys.ENABLE_RINGER_MODE] = updated.enableRingerMode
            mutablePrefs[Keys.ENABLE_FLASHLIGHT] = updated.enableFlashlight
            mutablePrefs[Keys.ENABLE_PRIVACY_DOTS] = updated.enablePrivacyDots
            mutablePrefs[Keys.ENABLE_DEVICE_STATUS] = updated.enableDeviceStatusIndicators
            mutablePrefs[Keys.ENABLE_NOTIFICATION_HISTORY] = updated.enableNotificationHistory
            mutablePrefs[Keys.ENABLE_SMART_DROP] = updated.enableSmartDrop
            mutablePrefs[Keys.ENABLE_LIVE_PROGRESS] = updated.enableLiveProgress
            mutablePrefs[Keys.ENABLE_NAVIGATION_PILL] = updated.enableNavigationPill
            mutablePrefs[Keys.ENABLE_DOWNLOAD_PROGRESS] = updated.enableDownloadProgress
            mutablePrefs[Keys.ENABLE_OTP_QUICK_COPY] = updated.enableOtpQuickCopy
            mutablePrefs[Keys.APP_THEME_MODE] = AppThemeMode.DARK.name
            mutablePrefs[Keys.HIDE_WHEN_IDLE] = updated.hideWhenIdle
            mutablePrefs[Keys.HIDE_IN_LANDSCAPE] = updated.hideInLandscape
            mutablePrefs[Keys.SHOW_ON_LOCK_SCREEN] = updated.showOnLockScreen
            mutablePrefs[Keys.HIDE_SENSITIVE_LOCK_SCREEN] = updated.hideSensitiveOnLockScreen
            mutablePrefs[Keys.AUTO_HIDE_IN_APPS_ENABLED] = updated.autoHideInAppsEnabled
            mutablePrefs[Keys.HIDDEN_IN_PACKAGES] = updated.hiddenInPackages
            mutablePrefs[Keys.PER_APP_RULES_JSON] = encodePerAppRules(updated.perAppRules)
            mutablePrefs[Keys.PREFER_ACCESSIBILITY_OVERLAY] = updated.preferAccessibilityOverlay
            mutablePrefs[Keys.SUPPRESS_SYSTEM_HEADS_UP] = updated.suppressSystemHeadsUp
            mutablePrefs[Keys.FILTER_ALL_APPS] = updated.filterAllApps
            mutablePrefs[Keys.ALLOWED_PACKAGES] = updated.allowedNotificationPackages
            mutablePrefs[Keys.TAP_ACTION] = updated.tapAction.name
            mutablePrefs[Keys.DOUBLE_TAP_OPENS_APP] = updated.doubleTapOpensApp
            mutablePrefs[Keys.DRAG_REPOSITION_ENABLED] = updated.dragRepositionEnabled
            mutablePrefs[Keys.LONG_PRESS_ACTION] = updated.longPressAction.name
            mutablePrefs[Keys.SWIPE_HORIZONTAL] = updated.swipeHorizontalEnabled
            mutablePrefs[Keys.SWIPE_UP_DISMISS] = updated.swipeUpToDismissEnabled
            mutablePrefs[Keys.GESTURE_SENSITIVITY] = updated.gestureSensitivity
            mutablePrefs[Keys.AUTO_HIDE_DURATION_SEC] = updated.autoHideDurationSec
            mutablePrefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
            mutablePrefs[Keys.AUTO_START_ON_BOOT] = updated.autoStartOnBoot
        }
    }

    override suspend fun resetPreferences() {
        context.islandDataStore.edit { it.clear() }
    }

    private fun mapPreferences(prefs: Preferences): IslandPreferences {
        return IslandPreferences(
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: false,
            stylePreset = prefs[Keys.STYLE_PRESET]?.let { runCatching { IslandStylePreset.valueOf(it) }.getOrNull() }
                ?: IslandStylePreset.ADAPTIVE,
            glassClarity = prefs[Keys.GLASS_CLARITY]?.let { runCatching { GlassClarity.valueOf(it) }.getOrNull() }
                ?: GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            compactWidthDp = prefs[Keys.COMPACT_WIDTH_DP] ?: 136f,
            compactHeightDp = prefs[Keys.COMPACT_HEIGHT_DP] ?: 36f,
            topMarginDp = prefs[Keys.TOP_MARGIN_DP] ?: 10f,
            horizontalOffsetDp = prefs[Keys.HORIZONTAL_OFFSET_DP] ?: 0f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS_DP] ?: 28f,
            glassOpacity = 1.0f,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.55f,
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.ADAPTIVE,
            fxMode = prefs[Keys.FX_MODE]?.let { runCatching { AnimationFxMode.valueOf(it) }.getOrNull() }
                ?: AnimationFxMode.MAGICAL_SPARKLE,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            cutoutProfile = prefs[Keys.CUTOUT_PROFILE]?.let { runCatching { CutoutProfile.valueOf(it) }.getOrNull() }
                ?: CutoutProfile.AUTO,
            enableSplitBubble = prefs[Keys.ENABLE_SPLIT_BUBBLE] ?: true,
            enableLiveWaveform = prefs[Keys.ENABLE_LIVE_WAVEFORM] ?: true,
            enableArtworkTint = prefs[Keys.ENABLE_ARTWORK_TINT] ?: true,
            enableBackdropBlur = false,
            enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: true,
            enableMedia = prefs[Keys.ENABLE_MEDIA] ?: true,
            enableCharging = prefs[Keys.ENABLE_CHARGING] ?: true,
            enableBatteryAlerts = prefs[Keys.ENABLE_BATTERY_ALERTS] ?: true,
            enableChargingTelemetry = prefs[Keys.ENABLE_CHARGING_TELEMETRY] ?: true,
            enableBluetooth = prefs[Keys.ENABLE_BLUETOOTH] ?: true,
            enableVolume = prefs[Keys.ENABLE_VOLUME] ?: true,
            enableTimer = prefs[Keys.ENABLE_TIMER] ?: true,
            enableStopwatch = prefs[Keys.ENABLE_STOPWATCH] ?: true,
            enableCalls = prefs[Keys.ENABLE_CALLS] ?: false,
            enableRingerMode = prefs[Keys.ENABLE_RINGER_MODE] ?: true,
            enableFlashlight = prefs[Keys.ENABLE_FLASHLIGHT] ?: true,
            enablePrivacyDots = prefs[Keys.ENABLE_PRIVACY_DOTS] ?: true,
            enableDeviceStatusIndicators = prefs[Keys.ENABLE_DEVICE_STATUS] ?: true,
            enableNotificationHistory = prefs[Keys.ENABLE_NOTIFICATION_HISTORY] ?: true,
            enableSmartDrop = prefs[Keys.ENABLE_SMART_DROP] ?: true,
            enableLiveProgress = prefs[Keys.ENABLE_LIVE_PROGRESS] ?: true,
            enableNavigationPill = prefs[Keys.ENABLE_NAVIGATION_PILL] ?: true,
            enableDownloadProgress = prefs[Keys.ENABLE_DOWNLOAD_PROGRESS] ?: true,
            enableOtpQuickCopy = prefs[Keys.ENABLE_OTP_QUICK_COPY] ?: true,
            appThemeMode = AppThemeMode.DARK,
            hideWhenIdle = prefs[Keys.HIDE_WHEN_IDLE] ?: false,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: true,
            showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
            hideSensitiveOnLockScreen = prefs[Keys.HIDE_SENSITIVE_LOCK_SCREEN] ?: true,
            autoHideInAppsEnabled = prefs[Keys.AUTO_HIDE_IN_APPS_ENABLED] ?: true,
            hiddenInPackages = prefs[Keys.HIDDEN_IN_PACKAGES] ?: emptySet(),
            perAppRules = decodePerAppRules(prefs[Keys.PER_APP_RULES_JSON]),
            preferAccessibilityOverlay = prefs[Keys.PREFER_ACCESSIBILITY_OVERLAY] ?: true,
            suppressSystemHeadsUp = prefs[Keys.SUPPRESS_SYSTEM_HEADS_UP] ?: false,
            filterAllApps = prefs[Keys.FILTER_ALL_APPS] ?: true,
            allowedNotificationPackages = prefs[Keys.ALLOWED_PACKAGES] ?: emptySet(),
            tapAction = prefs[Keys.TAP_ACTION]?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
                ?: TapAction.EXPAND_COLLAPSE,
            doubleTapOpensApp = prefs[Keys.DOUBLE_TAP_OPENS_APP] ?: true,
            dragRepositionEnabled = prefs[Keys.DRAG_REPOSITION_ENABLED] ?: false,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { runCatching { LongPressAction.valueOf(it) }.getOrNull() }
                ?: LongPressAction.CONTEXT_MENU,
            swipeHorizontalEnabled = prefs[Keys.SWIPE_HORIZONTAL] ?: true,
            swipeUpToDismissEnabled = prefs[Keys.SWIPE_UP_DISMISS] ?: true,
            gestureSensitivity = prefs[Keys.GESTURE_SENSITIVITY] ?: 1.0f,
            autoHideDurationSec = prefs[Keys.AUTO_HIDE_DURATION_SEC] ?: 5,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false
        )
    }

    private fun encodePerAppRules(rules: Map<String, PerAppRule>): String {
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
        return obj.toString()
    }

    private fun decodePerAppRules(raw: String?): Map<String, PerAppRule> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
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
        }.getOrDefault(emptyMap())
    }
}
