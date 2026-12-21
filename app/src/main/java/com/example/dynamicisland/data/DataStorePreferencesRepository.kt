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
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.CutoutProtectionMode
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
import com.example.dynamicisland.domain.model.PerformanceMode
import com.example.dynamicisland.domain.model.PillAlignment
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
        val ANIMATION_FEEL = stringPreferencesKey("animation_feel")
        val NOTIFICATION_FLASH_ENABLED = booleanPreferencesKey("notification_flash_enabled")
        val NOTIFICATION_STRETCH_ENABLED = booleanPreferencesKey("notification_stretch_enabled")
        val CHARGING_PULSE_ENABLED = booleanPreferencesKey("charging_pulse_enabled")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FX_MODE = stringPreferencesKey("fx_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")

        val EXPANDED_WIDTH_PERCENT = floatPreferencesKey("expanded_width_percent")
        val EXPANDED_PADDING_DP = floatPreferencesKey("expanded_padding_dp")
        val EXPANDED_CORNER_RADIUS_DP = floatPreferencesKey("expanded_corner_radius_dp")
        val EXPANDED_TOP_OFFSET_DP = floatPreferencesKey("expanded_top_offset_dp")
        val COMPACT_ICON_SCALE = floatPreferencesKey("compact_icon_scale")
        val PILL_ALIGNMENT = stringPreferencesKey("pill_alignment")

        val ENABLE_SPLIT_BUBBLE = booleanPreferencesKey("enable_split_bubble")
        val ENABLE_LIVE_WAVEFORM = booleanPreferencesKey("enable_live_waveform")
        val ENABLE_ARTWORK_TINT = booleanPreferencesKey("enable_artwork_tint")
        val ENABLE_BACKDROP_BLUR = booleanPreferencesKey("enable_backdrop_blur")
        val IDLE_STYLE = stringPreferencesKey("idle_style")
        val EAR_CURVE_RADIUS_DP = floatPreferencesKey("ear_curve_radius_dp")
        val NOTCH_PET_STYLE = stringPreferencesKey("notch_pet_style")
        val PIXEL_MATRIX_ENABLED = booleanPreferencesKey("pixel_matrix_enabled")
        val RGB_CIRCULAR_BORDER = booleanPreferencesKey("rgb_circular_border")
        val SHOW_PIXEL_EQUALIZER = booleanPreferencesKey("show_pixel_equalizer")
        val BORDER_WIDTH_PX = floatPreferencesKey("border_width_px")
        val CUSTOM_BORDER_COLOR_HEX = stringPreferencesKey("custom_border_color_hex")
        val CUSTOM_BORDER_SECONDARY_HEX = stringPreferencesKey("custom_border_secondary_hex")
        val BORDER_GRADIENT_ENABLED = booleanPreferencesKey("border_gradient_enabled")
        val CUSTOM_ACCENT_COLOR_HEX = stringPreferencesKey("custom_accent_color_hex")
        val SHOW_LIVE_APP_ICON_BADGE = booleanPreferencesKey("show_live_app_icon_badge")
        val LIVE_APP_ICON_IN_MINI_PILL = booleanPreferencesKey("live_app_icon_in_mini_pill")

        val SHOW_IDLE_INDICATOR_DOT = booleanPreferencesKey("show_idle_indicator_dot")
        val SHOW_EXPANDED_ARTWORK = booleanPreferencesKey("show_expanded_artwork")
        val SHOW_MEDIA_SCRUBBER = booleanPreferencesKey("show_media_scrubber")
        val SHOW_MEDIA_LYRICS = booleanPreferencesKey("show_media_lyrics")
        val SHOW_AUDIO_OUTPUT_CHIP = booleanPreferencesKey("show_audio_output_chip")
        val SHOW_NOTIFICATION_PREVIEW = booleanPreferencesKey("show_notification_preview")
        val SHOW_HUB_FLIP_CLOCK = booleanPreferencesKey("show_hub_flip_clock")
        val SHOW_HUB_QUICK_CALC = booleanPreferencesKey("show_hub_quick_calc")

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
        val USE_NEUMORPHISM = booleanPreferencesKey("use_neumorphism")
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
        val IDLE_TAP_ACTION = stringPreferencesKey("idle_tap_action")
        val TAP_OUTSIDE_COLLAPSE = booleanPreferencesKey("tap_outside_collapse")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val SWIPE_HORIZONTAL = booleanPreferencesKey("swipe_horizontal")
        val SWIPE_UP_DISMISS = booleanPreferencesKey("swipe_up_dismiss")
        val GESTURE_SENSITIVITY = floatPreferencesKey("gesture_sensitivity")
        val AUTO_HIDE_DURATION_SEC = intPreferencesKey("auto_hide_duration_sec")
        val EXPANDED_AUTO_COLLAPSE_SEC = intPreferencesKey("expanded_auto_collapse_sec")
        val SHOW_AUTO_TIMEOUT_BAR = booleanPreferencesKey("show_auto_timeout_bar")
        val AUTO_EXPAND_ON_ALERT = booleanPreferencesKey("auto_expand_on_alert")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val CUTOUT_PROFILE = stringPreferencesKey("cutout_profile")
        val ENABLE_DEVICE_STATUS = booleanPreferencesKey("enable_device_status_indicators")
        val DOUBLE_TAP_OPENS_APP = booleanPreferencesKey("double_tap_opens_app")
        val DRAG_REPOSITION_ENABLED = booleanPreferencesKey("drag_reposition_enabled")
        val PER_APP_RULES_JSON = stringPreferencesKey("per_app_rules_json")
        val SHOW_EXPANDED_MEDIA_BACKDROP = booleanPreferencesKey("show_expanded_media_backdrop")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_PHRASE = stringPreferencesKey("wake_phrase")
        val AI_PROVIDER_ID = stringPreferencesKey("ai_provider_id")
        val AI_CUSTOM_BASE_URL = stringPreferencesKey("ai_custom_base_url")
        val AI_PROVIDER_MODELS_JSON = stringPreferencesKey("ai_provider_models_json")
        val AI_AGENT_MODEL = stringPreferencesKey("ai_agent_model")
        val AI_LIVE_MODEL = stringPreferencesKey("ai_live_model")
        val AI_SPEAK_REPLIES = booleanPreferencesKey("ai_speak_replies")
        val AI_ALLOW_NOTIF_ACTIONS = booleanPreferencesKey("ai_allow_notif_actions")
        val HIDE_DURING_SCREEN_RECORDING = booleanPreferencesKey("hide_during_screen_recording")
        val MANUAL_HIDE_ISLAND = booleanPreferencesKey("manual_hide_island")
        val CUTOUT_PROTECTION_MODE = stringPreferencesKey("cutout_protection_mode")
        val CUTOUT_MANUAL_WIDTH_DP = floatPreferencesKey("cutout_manual_width_dp")
        val CUTOUT_MANUAL_HEIGHT_DP = floatPreferencesKey("cutout_manual_height_dp")
        val CUTOUT_MANUAL_PADDING_DP = floatPreferencesKey("cutout_manual_padding_dp")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val SPATIAL_AUDIO_ENABLED = booleanPreferencesKey("spatial_audio_enabled")
        val SPATIAL_AUDIO_VOLUME = floatPreferencesKey("spatial_audio_volume")
        val AI_MEMORY_ENABLED = booleanPreferencesKey("ai_memory_enabled")
        val PROGRESSIVE_TYPO_ENABLED = booleanPreferencesKey("progressive_typography_enabled")
        val PROGRESSIVE_TYPO_SPEED = floatPreferencesKey("progressive_typography_speed")
        val PROGRESSIVE_TYPO_DURATION_MS = intPreferencesKey("progressive_typography_duration_ms")
        val PROGRESSIVE_TYPO_REVEAL_DELAY = floatPreferencesKey("progressive_typography_reveal_delay")
        val TEXT_REFLOW_ENABLED = booleanPreferencesKey("text_reflow_enabled")
        val TEXT_REFLOW_SPEED = floatPreferencesKey("text_reflow_speed")
        val TEXT_REFLOW_DURATION_MS = intPreferencesKey("text_reflow_duration_ms")
        val FINGER_TRACKING_ENABLED = booleanPreferencesKey("finger_tracking_expansion_enabled")
        val FINGER_TRACKING_SENSITIVITY = floatPreferencesKey("finger_tracking_sensitivity")
        val FINGER_TRACKING_SNAP_POINT = floatPreferencesKey("finger_tracking_snap_point")
        val FINGER_TRACKING_SNAP_SPEED = floatPreferencesKey("finger_tracking_snap_speed")
        val SINGLE_SURFACE_ENABLED = booleanPreferencesKey("single_surface_rendering_enabled")
        val SINGLE_SURFACE_DURATION_MS = intPreferencesKey("single_surface_duration_ms")
        val SINGLE_SURFACE_SPEED = floatPreferencesKey("single_surface_speed")
        val APP_FONT_PACK = stringPreferencesKey("app_font_pack")
        val PILL_FONT_PACK = stringPreferencesKey("pill_font_pack")
        val APP_INTRO_ENABLED = booleanPreferencesKey("app_intro_animation_enabled")
        val APP_INTRO_STYLE = stringPreferencesKey("app_intro_style")
        val ADAPTIVE_SIZING_ENABLED = booleanPreferencesKey("adaptive_expanded_sizing_enabled")
        val PREFERRED_PANEL_PRESET = stringPreferencesKey("preferred_panel_preset")
        val SWIPEABLE_PAGES_ENABLED = booleanPreferencesKey("swipeable_pages_enabled")
        val SHOW_PAGE_INDICATORS = booleanPreferencesKey("show_page_indicators")
        val LIQUID_MORPH_ENABLED = booleanPreferencesKey("liquid_morph_enabled")
        val LIQUID_MORPH_INTENSITY = floatPreferencesKey("liquid_morph_intensity")
        val CONTEXT_AWARE_ENABLED = booleanPreferencesKey("context_aware_enabled")
        val ACTIVITY_PRIORITY_MODE = stringPreferencesKey("activity_priority_mode")
        val ENABLE_ACTIVITY_HISTORY = booleanPreferencesKey("enable_activity_history")
        val ACTIVITY_HISTORY_RETENTION_DAYS = intPreferencesKey("activity_history_retention_days")
        val ACTIVITY_HISTORY_MAX_ITEMS = intPreferencesKey("activity_history_max_items")
        val HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val HAPTIC_ON_EXPAND = booleanPreferencesKey("haptic_on_expand")
        val HAPTIC_ON_COLLAPSE = booleanPreferencesKey("haptic_on_collapse")
        val HAPTIC_ON_PAGE_SWITCH = booleanPreferencesKey("haptic_on_page_switch")
        val HAPTIC_ON_NOTIF_ARRIVAL = booleanPreferencesKey("haptic_on_notif_arrival")
        val HAPTIC_ON_DISMISS = booleanPreferencesKey("haptic_on_dismiss")
        val HAPTIC_ON_CONTROLS = booleanPreferencesKey("haptic_on_controls")
        val HAPTIC_ON_TRANSITIONS = booleanPreferencesKey("haptic_on_transitions")
        val ENABLE_NOTIF_GROUPING = booleanPreferencesKey("enable_notification_grouping")
        val GROUP_EXPAND_BY_DEFAULT = booleanPreferencesKey("group_expand_by_default")
        val GROUP_PRIORITY_ORDER = stringPreferencesKey("group_priority_order")
        val CUSTOM_ICON_ASSIGNMENTS_JSON = stringPreferencesKey("custom_icon_assignments_json")
        val AURORA_ENABLED = booleanPreferencesKey("aurora_enabled")
        val AURORA_PRESET = stringPreferencesKey("aurora_preset")
        val AURORA_CUSTOM_COLORS_JSON = stringPreferencesKey("aurora_custom_colors_json")
        val AURORA_INTENSITY = floatPreferencesKey("aurora_intensity")
        val AURORA_SPEED_MULTIPLIER = floatPreferencesKey("aurora_speed_multiplier")
        val AURORA_SPREAD_DP = floatPreferencesKey("aurora_spread_dp")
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
            mutablePrefs[Keys.ANIMATION_FEEL] = updated.animationFeel.name
            mutablePrefs[Keys.NOTIFICATION_FLASH_ENABLED] = updated.notificationFlashEnabled
            mutablePrefs[Keys.NOTIFICATION_STRETCH_ENABLED] = updated.notificationStretchEnabled
            mutablePrefs[Keys.CHARGING_PULSE_ENABLED] = updated.chargingPulseEnabled
            mutablePrefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            mutablePrefs[Keys.FX_MODE] = updated.fxMode.name
            mutablePrefs[Keys.REDUCED_MOTION] = updated.reducedMotion
            mutablePrefs[Keys.CUTOUT_PROFILE] = updated.cutoutProfile.name
            mutablePrefs[Keys.EXPANDED_WIDTH_PERCENT] = updated.expandedWidthPercent
            mutablePrefs[Keys.EXPANDED_PADDING_DP] = updated.expandedPaddingDp
            mutablePrefs[Keys.EXPANDED_CORNER_RADIUS_DP] = updated.expandedCornerRadiusDp
            mutablePrefs[Keys.EXPANDED_TOP_OFFSET_DP] = updated.expandedTopOffsetDp
            mutablePrefs[Keys.COMPACT_ICON_SCALE] = updated.compactIconScale
            mutablePrefs[Keys.PILL_ALIGNMENT] = updated.pillAlignment.name
            mutablePrefs[Keys.ENABLE_SPLIT_BUBBLE] = updated.enableSplitBubble
            mutablePrefs[Keys.ENABLE_LIVE_WAVEFORM] = updated.enableLiveWaveform
            mutablePrefs[Keys.ENABLE_ARTWORK_TINT] = updated.enableArtworkTint
            mutablePrefs[Keys.ENABLE_BACKDROP_BLUR] = false
            mutablePrefs[Keys.IDLE_STYLE] = updated.idleStyle.name
            mutablePrefs[Keys.EAR_CURVE_RADIUS_DP] = updated.earCurveRadiusDp
            mutablePrefs[Keys.NOTCH_PET_STYLE] = updated.notchPetStyle.name
            mutablePrefs[Keys.PIXEL_MATRIX_ENABLED] = updated.pixelMatrixEnabled
            mutablePrefs[Keys.RGB_CIRCULAR_BORDER] = updated.rgbCircularBorderEnabled
            mutablePrefs[Keys.SHOW_PIXEL_EQUALIZER] = updated.showPixelEqualizer
            mutablePrefs[Keys.BORDER_WIDTH_PX] = updated.borderWidthPx.coerceIn(0f, 10f)
            if (updated.customBorderColorHex.isNullOrBlank()) {
                mutablePrefs.remove(Keys.CUSTOM_BORDER_COLOR_HEX)
            } else {
                mutablePrefs[Keys.CUSTOM_BORDER_COLOR_HEX] = updated.customBorderColorHex
            }
            if (updated.customBorderSecondaryHex.isNullOrBlank()) {
                mutablePrefs.remove(Keys.CUSTOM_BORDER_SECONDARY_HEX)
            } else {
                mutablePrefs[Keys.CUSTOM_BORDER_SECONDARY_HEX] = updated.customBorderSecondaryHex
            }
            mutablePrefs[Keys.BORDER_GRADIENT_ENABLED] = updated.borderGradientEnabled
            if (updated.customAccentColorHex.isNullOrBlank()) {
                mutablePrefs.remove(Keys.CUSTOM_ACCENT_COLOR_HEX)
            } else {
                mutablePrefs[Keys.CUSTOM_ACCENT_COLOR_HEX] = updated.customAccentColorHex
            }
            mutablePrefs[Keys.SHOW_LIVE_APP_ICON_BADGE] = updated.showLiveAppIconBadge
            mutablePrefs[Keys.LIVE_APP_ICON_IN_MINI_PILL] = updated.liveAppIconInMiniPill
            mutablePrefs[Keys.SHOW_IDLE_INDICATOR_DOT] = updated.showIdleIndicatorDot
            mutablePrefs[Keys.SHOW_EXPANDED_ARTWORK] = updated.showExpandedArtwork
            mutablePrefs[Keys.SHOW_MEDIA_SCRUBBER] = updated.showMediaScrubber
            mutablePrefs[Keys.SHOW_MEDIA_LYRICS] = updated.showMediaLyrics
            mutablePrefs[Keys.SHOW_AUDIO_OUTPUT_CHIP] = updated.showAudioOutputChip
            mutablePrefs[Keys.SHOW_NOTIFICATION_PREVIEW] = updated.showNotificationPreview
            mutablePrefs[Keys.SHOW_HUB_FLIP_CLOCK] = updated.showHubFlipClock
            mutablePrefs[Keys.SHOW_HUB_QUICK_CALC] = updated.showHubQuickCalc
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
            mutablePrefs[Keys.APP_THEME_MODE] = updated.appThemeMode.name
            mutablePrefs[Keys.USE_NEUMORPHISM] = updated.useNeumorphism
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
            mutablePrefs[Keys.IDLE_TAP_ACTION] = updated.idleTapAction.name
            mutablePrefs[Keys.TAP_OUTSIDE_COLLAPSE] = updated.tapOutsideToCollapse
            mutablePrefs[Keys.DOUBLE_TAP_OPENS_APP] = updated.doubleTapOpensApp
            mutablePrefs[Keys.DRAG_REPOSITION_ENABLED] = updated.dragRepositionEnabled
            mutablePrefs[Keys.LONG_PRESS_ACTION] = updated.longPressAction.name
            mutablePrefs[Keys.SWIPE_HORIZONTAL] = updated.swipeHorizontalEnabled
            mutablePrefs[Keys.SWIPE_UP_DISMISS] = updated.swipeUpToDismissEnabled
            mutablePrefs[Keys.GESTURE_SENSITIVITY] = updated.gestureSensitivity
            mutablePrefs[Keys.AUTO_HIDE_DURATION_SEC] = updated.autoHideDurationSec.coerceIn(3, 15)
            mutablePrefs[Keys.EXPANDED_AUTO_COLLAPSE_SEC] = updated.expandedAutoCollapseSec.coerceIn(0, 20)
            mutablePrefs[Keys.SHOW_AUTO_TIMEOUT_BAR] = updated.showAutoTimeoutBar
            mutablePrefs[Keys.AUTO_EXPAND_ON_ALERT] = updated.autoExpandOnAlert
            mutablePrefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
            mutablePrefs[Keys.AUTO_START_ON_BOOT] = updated.autoStartOnBoot
            mutablePrefs[Keys.SHOW_EXPANDED_MEDIA_BACKDROP] = updated.showExpandedMediaBackdrop
            mutablePrefs[Keys.WAKE_WORD_ENABLED] = updated.wakeWordEnabled
            mutablePrefs[Keys.WAKE_PHRASE] = updated.wakePhrase.ifBlank { "Hey Island" }.take(40)
            mutablePrefs[Keys.AI_PROVIDER_ID] = updated.aiProviderId.ifBlank { "GEMINI" }.take(32)
            mutablePrefs[Keys.AI_CUSTOM_BASE_URL] = updated.aiCustomBaseUrl.trim().take(240)
            mutablePrefs[Keys.AI_PROVIDER_MODELS_JSON] = updated.aiProviderModelsJson.ifBlank { "{}" }.take(4000)
            mutablePrefs[Keys.AI_AGENT_MODEL] = updated.aiAgentModel.ifBlank { "gemini-3.8-flash" }.take(120)
            mutablePrefs[Keys.AI_LIVE_MODEL] = updated.aiLiveModel.ifBlank { "gemini-live-1" }.take(120)
            mutablePrefs[Keys.AI_SPEAK_REPLIES] = updated.aiSpeakReplies
            mutablePrefs[Keys.AI_ALLOW_NOTIF_ACTIONS] = updated.aiAllowNotifActions
            mutablePrefs[Keys.HIDE_DURING_SCREEN_RECORDING] = updated.hideDuringScreenRecording
            mutablePrefs[Keys.MANUAL_HIDE_ISLAND] = updated.manualHideIsland
            mutablePrefs[Keys.CUTOUT_PROTECTION_MODE] = updated.cutoutProtectionMode.name
            mutablePrefs[Keys.CUTOUT_MANUAL_WIDTH_DP] = updated.cutoutManualWidthDp.coerceIn(0f, 160f)
            mutablePrefs[Keys.CUTOUT_MANUAL_HEIGHT_DP] = updated.cutoutManualHeightDp.coerceIn(0f, 72f)
            mutablePrefs[Keys.CUTOUT_MANUAL_PADDING_DP] = updated.cutoutManualPaddingDp.coerceIn(0f, 16f)
            mutablePrefs[Keys.ACTIVE_PROFILE_ID] = updated.activeProfileId.ifBlank { "everyday" }.take(40)
            mutablePrefs[Keys.PERFORMANCE_MODE] = updated.performanceMode.name
            mutablePrefs[Keys.SPATIAL_AUDIO_ENABLED] = updated.spatialAudioEnabled
            mutablePrefs[Keys.SPATIAL_AUDIO_VOLUME] = updated.spatialAudioVolume.coerceIn(0f, 1f)
            mutablePrefs[Keys.AI_MEMORY_ENABLED] = updated.aiMemoryEnabled
            mutablePrefs[Keys.PROGRESSIVE_TYPO_ENABLED] = updated.progressiveTypographyEnabled
            mutablePrefs[Keys.PROGRESSIVE_TYPO_SPEED] = updated.progressiveTypographySpeed.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.PROGRESSIVE_TYPO_DURATION_MS] = updated.progressiveTypographyDurationMs.coerceIn(100, 600)
            mutablePrefs[Keys.PROGRESSIVE_TYPO_REVEAL_DELAY] = updated.progressiveTypographyRevealDelay.coerceIn(0.0f, 0.45f)
            mutablePrefs[Keys.TEXT_REFLOW_ENABLED] = updated.textReflowEnabled
            mutablePrefs[Keys.TEXT_REFLOW_SPEED] = updated.textReflowSpeed.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.TEXT_REFLOW_DURATION_MS] = updated.textReflowDurationMs.coerceIn(100, 600)
            mutablePrefs[Keys.FINGER_TRACKING_ENABLED] = updated.fingerTrackingExpansionEnabled
            mutablePrefs[Keys.FINGER_TRACKING_SENSITIVITY] = updated.fingerTrackingSensitivity.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.FINGER_TRACKING_SNAP_POINT] = updated.fingerTrackingSnapPoint.coerceIn(0.2f, 0.8f)
            mutablePrefs[Keys.FINGER_TRACKING_SNAP_SPEED] = updated.fingerTrackingSnapSpeed.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.SINGLE_SURFACE_ENABLED] = updated.singleSurfaceRenderingEnabled
            mutablePrefs[Keys.SINGLE_SURFACE_DURATION_MS] = updated.singleSurfaceDurationMs.coerceIn(100, 600)
            mutablePrefs[Keys.SINGLE_SURFACE_SPEED] = updated.singleSurfaceSpeed.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.APP_FONT_PACK] = updated.appFontPack.name
            mutablePrefs[Keys.PILL_FONT_PACK] = updated.pillFontPack.name
            mutablePrefs[Keys.APP_INTRO_ENABLED] = updated.appIntroAnimationEnabled
            mutablePrefs[Keys.APP_INTRO_STYLE] = updated.appIntroStyle.name
            mutablePrefs[Keys.ADAPTIVE_SIZING_ENABLED] = updated.adaptiveExpandedSizingEnabled
            mutablePrefs[Keys.PREFERRED_PANEL_PRESET] = updated.preferredPanelPreset.name
            mutablePrefs[Keys.SWIPEABLE_PAGES_ENABLED] = updated.swipeablePagesEnabled
            mutablePrefs[Keys.SHOW_PAGE_INDICATORS] = updated.showPageIndicators
            mutablePrefs[Keys.LIQUID_MORPH_ENABLED] = updated.liquidMorphEnabled
            mutablePrefs[Keys.LIQUID_MORPH_INTENSITY] = updated.liquidMorphIntensity.coerceIn(0.2f, 1.0f)
            mutablePrefs[Keys.CONTEXT_AWARE_ENABLED] = updated.contextAwareEnabled
            mutablePrefs[Keys.ACTIVITY_PRIORITY_MODE] = updated.activityPriorityMode.name
            mutablePrefs[Keys.ENABLE_ACTIVITY_HISTORY] = updated.enableActivityHistory
            mutablePrefs[Keys.ACTIVITY_HISTORY_RETENTION_DAYS] = updated.activityHistoryRetentionDays.coerceIn(1, 30)
            mutablePrefs[Keys.ACTIVITY_HISTORY_MAX_ITEMS] = updated.activityHistoryMaxItems.coerceIn(20, 200)
            mutablePrefs[Keys.HAPTIC_INTENSITY] = updated.hapticIntensity.coerceIn(0.1f, 1.0f)
            mutablePrefs[Keys.HAPTIC_ON_EXPAND] = updated.hapticOnExpand
            mutablePrefs[Keys.HAPTIC_ON_COLLAPSE] = updated.hapticOnCollapse
            mutablePrefs[Keys.HAPTIC_ON_PAGE_SWITCH] = updated.hapticOnPageSwitch
            mutablePrefs[Keys.HAPTIC_ON_NOTIF_ARRIVAL] = updated.hapticOnNotifArrival
            mutablePrefs[Keys.HAPTIC_ON_DISMISS] = updated.hapticOnDismiss
            mutablePrefs[Keys.HAPTIC_ON_CONTROLS] = updated.hapticOnControls
            mutablePrefs[Keys.HAPTIC_ON_TRANSITIONS] = updated.hapticOnTransitions
            mutablePrefs[Keys.ENABLE_NOTIF_GROUPING] = updated.enableNotificationGrouping
            mutablePrefs[Keys.GROUP_EXPAND_BY_DEFAULT] = updated.groupExpandByDefault
            mutablePrefs[Keys.GROUP_PRIORITY_ORDER] = updated.groupPriorityOrder.name
            mutablePrefs[Keys.CUSTOM_ICON_ASSIGNMENTS_JSON] = updated.customIconAssignmentsJson.ifBlank { "{}" }.take(12_000)
            mutablePrefs[Keys.AURORA_ENABLED] = updated.auroraEnabled
            mutablePrefs[Keys.AURORA_PRESET] = updated.auroraPreset.name
            mutablePrefs[Keys.AURORA_CUSTOM_COLORS_JSON] = updated.auroraCustomColorsJson.take(512)
            mutablePrefs[Keys.AURORA_INTENSITY] = updated.auroraIntensity.coerceIn(0.2f, 1.0f)
            mutablePrefs[Keys.AURORA_SPEED_MULTIPLIER] = updated.auroraSpeedMultiplier.coerceIn(0.5f, 2.0f)
            mutablePrefs[Keys.AURORA_SPREAD_DP] = updated.auroraSpreadDp.coerceIn(14f, 40f)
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
            animationFeel = prefs[Keys.ANIMATION_FEEL]?.let { runCatching { IslandAnimationFeel.valueOf(it) }.getOrNull() }
                ?: IslandAnimationFeel.FLUID,
            notificationFlashEnabled = prefs[Keys.NOTIFICATION_FLASH_ENABLED] ?: true,
            notificationStretchEnabled = prefs[Keys.NOTIFICATION_STRETCH_ENABLED] ?: true,
            chargingPulseEnabled = prefs[Keys.CHARGING_PULSE_ENABLED] ?: true,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.ADAPTIVE,
            fxMode = prefs[Keys.FX_MODE]?.let { runCatching { AnimationFxMode.valueOf(it) }.getOrNull() }
                ?: AnimationFxMode.MAGICAL_SPARKLE,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            cutoutProfile = prefs[Keys.CUTOUT_PROFILE]?.let { runCatching { CutoutProfile.valueOf(it) }.getOrNull() }
                ?: CutoutProfile.AUTO,
            expandedWidthPercent = prefs[Keys.EXPANDED_WIDTH_PERCENT] ?: 94f,
            expandedPaddingDp = prefs[Keys.EXPANDED_PADDING_DP] ?: 16f,
            expandedCornerRadiusDp = prefs[Keys.EXPANDED_CORNER_RADIUS_DP] ?: 28f,
            expandedTopOffsetDp = prefs[Keys.EXPANDED_TOP_OFFSET_DP] ?: 0f,
            compactIconScale = prefs[Keys.COMPACT_ICON_SCALE] ?: 1.0f,
            pillAlignment = prefs[Keys.PILL_ALIGNMENT]?.let { runCatching { PillAlignment.valueOf(it) }.getOrNull() }
                ?: PillAlignment.CENTER,
            enableSplitBubble = prefs[Keys.ENABLE_SPLIT_BUBBLE] ?: true,
            enableLiveWaveform = prefs[Keys.ENABLE_LIVE_WAVEFORM] ?: true,
            enableArtworkTint = prefs[Keys.ENABLE_ARTWORK_TINT] ?: true,
            enableBackdropBlur = false,
            idleStyle = prefs[Keys.IDLE_STYLE]?.let { runCatching { IslandIdleStyle.valueOf(it) }.getOrNull() }
                ?: IslandIdleStyle.FLOATING_PILL,
            earCurveRadiusDp = prefs[Keys.EAR_CURVE_RADIUS_DP] ?: 13f,
            notchPetStyle = prefs[Keys.NOTCH_PET_STYLE]?.let { runCatching { NotchPetStyle.valueOf(it) }.getOrNull() }
                ?: NotchPetStyle.CYBER_CAT,
            pixelMatrixEnabled = prefs[Keys.PIXEL_MATRIX_ENABLED] ?: true,
            rgbCircularBorderEnabled = prefs[Keys.RGB_CIRCULAR_BORDER] ?: true,
            showPixelEqualizer = prefs[Keys.SHOW_PIXEL_EQUALIZER] ?: true,
            borderWidthPx = (prefs[Keys.BORDER_WIDTH_PX] ?: 2f).coerceIn(0f, 10f),
            customBorderColorHex = prefs[Keys.CUSTOM_BORDER_COLOR_HEX]?.takeIf { it.isNotBlank() },
            customBorderSecondaryHex = prefs[Keys.CUSTOM_BORDER_SECONDARY_HEX]?.takeIf { it.isNotBlank() },
            borderGradientEnabled = prefs[Keys.BORDER_GRADIENT_ENABLED] ?: false,
            customAccentColorHex = prefs[Keys.CUSTOM_ACCENT_COLOR_HEX]?.takeIf { it.isNotBlank() },
            showLiveAppIconBadge = prefs[Keys.SHOW_LIVE_APP_ICON_BADGE] ?: true,
            liveAppIconInMiniPill = prefs[Keys.LIVE_APP_ICON_IN_MINI_PILL] ?: true,
            showIdleIndicatorDot = prefs[Keys.SHOW_IDLE_INDICATOR_DOT] ?: true,
            showExpandedArtwork = prefs[Keys.SHOW_EXPANDED_ARTWORK] ?: true,
            showMediaScrubber = prefs[Keys.SHOW_MEDIA_SCRUBBER] ?: true,
            showMediaLyrics = prefs[Keys.SHOW_MEDIA_LYRICS] ?: true,
            showAudioOutputChip = prefs[Keys.SHOW_AUDIO_OUTPUT_CHIP] ?: true,
            showNotificationPreview = prefs[Keys.SHOW_NOTIFICATION_PREVIEW] ?: true,
            showHubFlipClock = prefs[Keys.SHOW_HUB_FLIP_CLOCK] ?: true,
            showHubQuickCalc = prefs[Keys.SHOW_HUB_QUICK_CALC] ?: true,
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
            appThemeMode = prefs[Keys.APP_THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            useNeumorphism = prefs[Keys.USE_NEUMORPHISM] ?: true,
            hideWhenIdle = prefs[Keys.HIDE_WHEN_IDLE] ?: false,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: true,
            showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
            hideSensitiveOnLockScreen = prefs[Keys.HIDE_SENSITIVE_LOCK_SCREEN] ?: false,
            autoHideInAppsEnabled = prefs[Keys.AUTO_HIDE_IN_APPS_ENABLED] ?: true,
            hiddenInPackages = prefs[Keys.HIDDEN_IN_PACKAGES] ?: emptySet(),
            perAppRules = decodePerAppRules(prefs[Keys.PER_APP_RULES_JSON]),
            preferAccessibilityOverlay = prefs[Keys.PREFER_ACCESSIBILITY_OVERLAY] ?: true,
            suppressSystemHeadsUp = prefs[Keys.SUPPRESS_SYSTEM_HEADS_UP] ?: false,
            filterAllApps = prefs[Keys.FILTER_ALL_APPS] ?: true,
            allowedNotificationPackages = prefs[Keys.ALLOWED_PACKAGES] ?: emptySet(),
            tapAction = prefs[Keys.TAP_ACTION]?.let { runCatching { TapAction.valueOf(it) }.getOrNull() }
                ?: TapAction.EXPAND_COLLAPSE,
            idleTapAction = prefs[Keys.IDLE_TAP_ACTION]?.let { runCatching { IdleTapAction.valueOf(it) }.getOrNull() }
                ?: IdleTapAction.NONE,
            tapOutsideToCollapse = prefs[Keys.TAP_OUTSIDE_COLLAPSE] ?: true,
            doubleTapOpensApp = prefs[Keys.DOUBLE_TAP_OPENS_APP] ?: true,
            dragRepositionEnabled = prefs[Keys.DRAG_REPOSITION_ENABLED] ?: false,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { runCatching { LongPressAction.valueOf(it) }.getOrNull() }
                ?: LongPressAction.CONTEXT_MENU,
            swipeHorizontalEnabled = prefs[Keys.SWIPE_HORIZONTAL] ?: true,
            swipeUpToDismissEnabled = prefs[Keys.SWIPE_UP_DISMISS] ?: true,
            gestureSensitivity = prefs[Keys.GESTURE_SENSITIVITY] ?: 1.0f,
            autoHideDurationSec = (prefs[Keys.AUTO_HIDE_DURATION_SEC] ?: 5).coerceIn(3, 15),
            expandedAutoCollapseSec = (prefs[Keys.EXPANDED_AUTO_COLLAPSE_SEC] ?: 5).coerceIn(0, 20),
            showAutoTimeoutBar = prefs[Keys.SHOW_AUTO_TIMEOUT_BAR] ?: true,
            autoExpandOnAlert = prefs[Keys.AUTO_EXPAND_ON_ALERT] ?: false,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            showExpandedMediaBackdrop = prefs[Keys.SHOW_EXPANDED_MEDIA_BACKDROP] ?: true,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakePhrase = prefs[Keys.WAKE_PHRASE]?.takeIf { it.isNotBlank() } ?: "Hey Island",
            aiProviderId = prefs[Keys.AI_PROVIDER_ID]?.takeIf { it.isNotBlank() } ?: "GEMINI",
            aiCustomBaseUrl = prefs[Keys.AI_CUSTOM_BASE_URL].orEmpty(),
            aiProviderModelsJson = prefs[Keys.AI_PROVIDER_MODELS_JSON]?.takeIf { it.isNotBlank() } ?: "{}",
            aiAgentModel = prefs[Keys.AI_AGENT_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-3.8-flash",
            aiLiveModel = prefs[Keys.AI_LIVE_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-live-1",
            aiSpeakReplies = prefs[Keys.AI_SPEAK_REPLIES] ?: true,
            aiAllowNotifActions = prefs[Keys.AI_ALLOW_NOTIF_ACTIONS] ?: false,
            hideDuringScreenRecording = prefs[Keys.HIDE_DURING_SCREEN_RECORDING] ?: true,
            manualHideIsland = prefs[Keys.MANUAL_HIDE_ISLAND] ?: false,
            cutoutProtectionMode = prefs[Keys.CUTOUT_PROTECTION_MODE]?.let {
                runCatching { CutoutProtectionMode.valueOf(it) }.getOrNull()
            } ?: CutoutProtectionMode.AUTO,
            cutoutManualWidthDp = (prefs[Keys.CUTOUT_MANUAL_WIDTH_DP] ?: 0f).coerceIn(0f, 160f),
            cutoutManualHeightDp = (prefs[Keys.CUTOUT_MANUAL_HEIGHT_DP] ?: 0f).coerceIn(0f, 72f),
            cutoutManualPaddingDp = (prefs[Keys.CUTOUT_MANUAL_PADDING_DP] ?: 4f).coerceIn(0f, 16f),
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: "everyday",
            performanceMode = prefs[Keys.PERFORMANCE_MODE]?.let {
                runCatching { PerformanceMode.valueOf(it) }.getOrNull()
            } ?: PerformanceMode.BALANCED,
            spatialAudioEnabled = prefs[Keys.SPATIAL_AUDIO_ENABLED] ?: false,
            spatialAudioVolume = (prefs[Keys.SPATIAL_AUDIO_VOLUME] ?: 0.6f).coerceIn(0f, 1f),
            aiMemoryEnabled = prefs[Keys.AI_MEMORY_ENABLED] ?: true,
            progressiveTypographyEnabled = prefs[Keys.PROGRESSIVE_TYPO_ENABLED] ?: true,
            progressiveTypographySpeed = (prefs[Keys.PROGRESSIVE_TYPO_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            progressiveTypographyDurationMs = (prefs[Keys.PROGRESSIVE_TYPO_DURATION_MS] ?: 260).coerceIn(100, 600),
            progressiveTypographyRevealDelay = (prefs[Keys.PROGRESSIVE_TYPO_REVEAL_DELAY] ?: 0.14f).coerceIn(0.0f, 0.45f),
            textReflowEnabled = prefs[Keys.TEXT_REFLOW_ENABLED] ?: true,
            textReflowSpeed = (prefs[Keys.TEXT_REFLOW_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            textReflowDurationMs = (prefs[Keys.TEXT_REFLOW_DURATION_MS] ?: 280).coerceIn(100, 600),
            fingerTrackingExpansionEnabled = prefs[Keys.FINGER_TRACKING_ENABLED] ?: true,
            fingerTrackingSensitivity = (prefs[Keys.FINGER_TRACKING_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.0f),
            fingerTrackingSnapPoint = (prefs[Keys.FINGER_TRACKING_SNAP_POINT] ?: 0.42f).coerceIn(0.2f, 0.8f),
            fingerTrackingSnapSpeed = (prefs[Keys.FINGER_TRACKING_SNAP_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            singleSurfaceRenderingEnabled = prefs[Keys.SINGLE_SURFACE_ENABLED] ?: true,
            singleSurfaceDurationMs = (prefs[Keys.SINGLE_SURFACE_DURATION_MS] ?: 260).coerceIn(100, 600),
            singleSurfaceSpeed = (prefs[Keys.SINGLE_SURFACE_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            appFontPack = prefs[Keys.APP_FONT_PACK]?.let { runCatching { AppFontPack.valueOf(it) }.getOrNull() }
                ?: AppFontPack.FREDOKA_CARTOON,
            pillFontPack = prefs[Keys.PILL_FONT_PACK]?.let { runCatching { AppFontPack.valueOf(it) }.getOrNull() }
                ?: AppFontPack.RIGHTEOUS_POP,
            appIntroAnimationEnabled = prefs[Keys.APP_INTRO_ENABLED] ?: true,
            appIntroStyle = prefs[Keys.APP_INTRO_STYLE]?.let {
                runCatching { com.example.dynamicisland.domain.model.AppIntroStyle.valueOf(it) }.getOrNull()
            } ?: com.example.dynamicisland.domain.model.AppIntroStyle.CYBER_SLASH,
            adaptiveExpandedSizingEnabled = prefs[Keys.ADAPTIVE_SIZING_ENABLED] ?: true,
            preferredPanelPreset = prefs[Keys.PREFERRED_PANEL_PRESET]?.let {
                runCatching { com.example.dynamicisland.domain.model.ExtendedPanelPreset.valueOf(it) }.getOrNull()
            } ?: com.example.dynamicisland.domain.model.ExtendedPanelPreset.AUTO,
            swipeablePagesEnabled = prefs[Keys.SWIPEABLE_PAGES_ENABLED] ?: true,
            showPageIndicators = prefs[Keys.SHOW_PAGE_INDICATORS] ?: true,
            liquidMorphEnabled = prefs[Keys.LIQUID_MORPH_ENABLED] ?: true,
            liquidMorphIntensity = (prefs[Keys.LIQUID_MORPH_INTENSITY] ?: 0.72f).coerceIn(0.2f, 1.0f),
            contextAwareEnabled = prefs[Keys.CONTEXT_AWARE_ENABLED] ?: true,
            activityPriorityMode = prefs[Keys.ACTIVITY_PRIORITY_MODE]?.let {
                runCatching { com.example.dynamicisland.domain.model.ActivityPriorityMode.valueOf(it) }.getOrNull()
            } ?: com.example.dynamicisland.domain.model.ActivityPriorityMode.BALANCED,
            enableActivityHistory = prefs[Keys.ENABLE_ACTIVITY_HISTORY] ?: true,
            activityHistoryRetentionDays = (prefs[Keys.ACTIVITY_HISTORY_RETENTION_DAYS] ?: 7).coerceIn(1, 30),
            activityHistoryMaxItems = (prefs[Keys.ACTIVITY_HISTORY_MAX_ITEMS] ?: 80).coerceIn(20, 200),
            hapticIntensity = (prefs[Keys.HAPTIC_INTENSITY] ?: 0.75f).coerceIn(0.1f, 1.0f),
            hapticOnExpand = prefs[Keys.HAPTIC_ON_EXPAND] ?: true,
            hapticOnCollapse = prefs[Keys.HAPTIC_ON_COLLAPSE] ?: true,
            hapticOnPageSwitch = prefs[Keys.HAPTIC_ON_PAGE_SWITCH] ?: true,
            hapticOnNotifArrival = prefs[Keys.HAPTIC_ON_NOTIF_ARRIVAL] ?: true,
            hapticOnDismiss = prefs[Keys.HAPTIC_ON_DISMISS] ?: true,
            hapticOnControls = prefs[Keys.HAPTIC_ON_CONTROLS] ?: true,
            hapticOnTransitions = prefs[Keys.HAPTIC_ON_TRANSITIONS] ?: true,
            enableNotificationGrouping = prefs[Keys.ENABLE_NOTIF_GROUPING] ?: true,
            groupExpandByDefault = prefs[Keys.GROUP_EXPAND_BY_DEFAULT] ?: false,
            groupPriorityOrder = prefs[Keys.GROUP_PRIORITY_ORDER]?.let {
                runCatching { com.example.dynamicisland.domain.model.NotificationGroupPriorityMode.valueOf(it) }.getOrNull()
            } ?: com.example.dynamicisland.domain.model.NotificationGroupPriorityMode.URGENT_FIRST,
            customIconAssignmentsJson = prefs[Keys.CUSTOM_ICON_ASSIGNMENTS_JSON]?.takeIf { it.isNotBlank() } ?: "{}",
            auroraEnabled = prefs[Keys.AURORA_ENABLED] ?: true,
            auroraPreset = prefs[Keys.AURORA_PRESET]?.let {
                runCatching { com.example.dynamicisland.domain.model.AuroraPalettePreset.valueOf(it) }.getOrNull()
            } ?: com.example.dynamicisland.domain.model.AuroraPalettePreset.CLASSIC_APPLE,
            auroraCustomColorsJson = prefs[Keys.AURORA_CUSTOM_COLORS_JSON].orEmpty(),
            auroraIntensity = (prefs[Keys.AURORA_INTENSITY] ?: 0.85f).coerceIn(0.2f, 1.0f),
            auroraSpeedMultiplier = (prefs[Keys.AURORA_SPEED_MULTIPLIER] ?: 1.0f).coerceIn(0.5f, 2.0f),
            auroraSpreadDp = (prefs[Keys.AURORA_SPREAD_DP] ?: 24f).coerceIn(14f, 40f)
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
