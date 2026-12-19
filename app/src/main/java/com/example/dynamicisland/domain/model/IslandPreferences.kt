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

/**
 * Built-in one-tap theme profiles inspired by iOS 27, OriginOS 6, and Material Capsule.
 * Preserves user-calibrated camera cutout dimensions and permissions when applied.
 */
enum class StyleProfile(val label: String, val subtitle: String) {
    IOS_27_PURE("iOS 27 Pure", "True black pill, crisp Liquid Glass"),
    ORIGIN_OS_6("OriginOS 6", "Vibrant violet glow & twin bubbles"),
    MATERIAL_CAPSULE("Material Capsule", "Clear adaptive light/dark capsule"),
    MINIMAL_STEALTH("Minimal Stealth", "Compact matte pill, low glow"),
    GAMER_COMPACT("Gamer Compact", "Snappy speed, hides in landscape");

    fun applyTo(prefs: IslandPreferences): IslandPreferences = when (this) {
        IOS_27_PURE -> prefs.copy(
            stylePreset = IslandStylePreset.ADAPTIVE,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ADAPTIVE,
            cornerRadiusDp = 30f,
            glassOpacity = 0.80f,
            glowIntensity = 0.42f,
            animationSpeed = 1.0f,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = true,
            reducedMotion = false
        )
        ORIGIN_OS_6 -> prefs.copy(
            stylePreset = IslandStylePreset.LIQUID_GLASS,
            glassClarity = GlassClarity.CLEAR,
            glassTone = GlassTone.AUTO,
            accentPreset = AccentPreset.ORIGIN_VIOLET,
            cornerRadiusDp = 28f,
            glassOpacity = 0.72f,
            glowIntensity = 0.82f,
            animationSpeed = 1.15f,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = true,
            reducedMotion = false
        )
        MATERIAL_CAPSULE -> prefs.copy(
            stylePreset = IslandStylePreset.LIQUID_GLASS,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.AUTO,
            accentPreset = AccentPreset.ELECTRIC_CYAN,
            cornerRadiusDp = 26f,
            glassOpacity = 0.88f,
            glowIntensity = 0.36f,
            animationSpeed = 1.05f,
            enableSplitBubble = false,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = true,
            reducedMotion = false
        )
        MINIMAL_STEALTH -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ADAPTIVE,
            cornerRadiusDp = 24f,
            glassOpacity = 0.96f,
            glowIntensity = 0.12f,
            animationSpeed = 1.2f,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
            hideWhenIdle = true,
            reducedMotion = true
        )
        GAMER_COMPACT -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.EMERALD,
            cornerRadiusDp = 22f,
            glassOpacity = 0.86f,
            glowIntensity = 0.55f,
            animationSpeed = 1.45f,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
            hideInLandscape = true,
            reducedMotion = false
        )
    }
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
    val enableChargingTelemetry: Boolean = true,
    val enableBluetooth: Boolean = true,
    val enableVolume: Boolean = true,
    val enableTimer: Boolean = true,
    val enableStopwatch: Boolean = true,
    val enableCalls: Boolean = false,
    val enableRingerMode: Boolean = true,
    val enableFlashlight: Boolean = true,
    val enablePrivacyDots: Boolean = true,
    val enableNotificationHistory: Boolean = true,

    // OriginOS Atomic / Origin Island features
    val enableSmartDrop: Boolean = true,
    val enableLiveProgress: Boolean = true,
    val enableNavigationPill: Boolean = true,
    val enableDownloadProgress: Boolean = true,
    val enableOtpQuickCopy: Boolean = true,

    // Companion app theme & visibility rules
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT,
    val hideWhenIdle: Boolean = false,
    val hideInLandscape: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideSensitiveOnLockScreen: Boolean = true,

    // Per-app auto-hide rules (Accessibility package-only check)
    val autoHideInAppsEnabled: Boolean = true,
    val hiddenInPackages: Set<String> = emptySet(),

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
