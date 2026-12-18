package com.example.dynamicisland.domain.model

enum class IslandStylePreset {
    AMOLED,
    LIQUID_GLASS,
    ADAPTIVE
}

/**
 * iOS 27 Liquid Glass clarity preset: Clear (high translucency & refraction),
 * Balanced (default frosted depth), or Tinted (higher opacity for maximum legibility).
 */
enum class GlassClarity(val label: String) {
    CLEAR("Clear"),
    BALANCED("Balanced"),
    TINTED("Tinted")
}

/**
 * iOS 27 adaptive glass tone reacting to Light vs. Dark system appearance.
 */
enum class GlassTone(val label: String) {
    AUTO("Auto"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AppThemeMode(val label: String) {
    LIGHT("Soft Light"),
    DARK("Soft Dark"),
    SYSTEM("System")
}

enum class AccentPreset(val label: String, val colorHex: Long) {
    ADAPTIVE("Adaptive", 0xFF38BDF8),
    ELECTRIC_CYAN("Electric Cyan", 0xFF38BDF8),
    ORIGIN_VIOLET("Origin Violet", 0xFF8B5CF6),
    EMERALD("Emerald", 0xFF34D399),
    AMBER("Amber", 0xFFFBBF24),
    CORAL("Coral", 0xFFFB7185)
}

enum class TapAction(val label: String) {
    EXPAND_COLLAPSE("Expand / Collapse"),
    OPEN_APP("Open Source App"),
    TOGGLE_PLAYBACK("Play / Pause Media")
}

enum class LongPressAction(val label: String) {
    CONTEXT_MENU("Show Quick Actions"),
    DISMISS_CURRENT("Dismiss Activity"),
    SWITCH_ACTIVITY("Cycle Next Activity")
}

data class IslandPreferences(
    val islandEnabled: Boolean = false,
    val stylePreset: IslandStylePreset = IslandStylePreset.ADAPTIVE,
    val glassClarity: GlassClarity = GlassClarity.BALANCED,
    val glassTone: GlassTone = GlassTone.DARK,
    val compactWidthDp: Float = 136f,
    val compactHeightDp: Float = 36f,
    val topMarginDp: Float = 10f,
    val horizontalOffsetDp: Float = 0f,
    val cornerRadiusDp: Float = 28f,
    val glassOpacity: Float = 0.78f,
    val glowIntensity: Float = 0.62f,
    val animationSpeed: Float = 1.0f,
    val accentPreset: AccentPreset = AccentPreset.ADAPTIVE,
    val reducedMotion: Boolean = false,

    // iOS 27 visual enhancements
    val enableSplitBubble: Boolean = true,
    val enableLiveWaveform: Boolean = true,
    val enableArtworkTint: Boolean = true,
    val enableBackdropBlur: Boolean = true,

    // Activity toggles
    val enableNotifications: Boolean = true,
    val enableMedia: Boolean = true,
    val enableCharging: Boolean = true,
    val enableBatteryAlerts: Boolean = true,
    val enableBluetooth: Boolean = true,
    val enableVolume: Boolean = true,
    val enableTimer: Boolean = true,
    val enableStopwatch: Boolean = true,
    val enableCalls: Boolean = false,
    val enableRingerMode: Boolean = true,
    val enableFlashlight: Boolean = true,

    // OriginOS Atomic / Origin Island features
    val enableSmartDrop: Boolean = true,
    val enableLiveProgress: Boolean = true,
    val enableOtpQuickCopy: Boolean = true,

    // Companion app theme & visibility rules
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT,
    val hideWhenIdle: Boolean = false,
    val hideInLandscape: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideSensitiveOnLockScreen: Boolean = true,

    // Third-party power mode
    val preferAccessibilityOverlay: Boolean = true,
    val suppressSystemHeadsUp: Boolean = false,

    // Notification app filter
    val filterAllApps: Boolean = true,
    val allowedNotificationPackages: Set<String> = emptySet(),

    // Gestures
    val tapAction: TapAction = TapAction.EXPAND_COLLAPSE,
    val longPressAction: LongPressAction = LongPressAction.CONTEXT_MENU,
    val swipeHorizontalEnabled: Boolean = true,
    val swipeUpToDismissEnabled: Boolean = true,
    val gestureSensitivity: Float = 1.0f,
    val autoHideDurationSec: Int = 5,
    val hapticFeedback: Boolean = true,
    val autoStartOnBoot: Boolean = false
)
