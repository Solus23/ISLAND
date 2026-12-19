package com.example.dynamicisland.domain.model

enum class IslandStylePreset(val displayName: String) {
    AMOLED("AMOLED Pure"),
    LIQUID_GLASS("Graphite Pro"),
    ADAPTIVE("Charcoal Studio")
}

/**
 * Legacy clarity enum retained for DataStore/backup compatibility.
 * All surfaces render strictly opaque (100% alpha, zero blur).
 */
enum class GlassClarity(val label: String) {
    CLEAR("Sharp"),
    BALANCED("Balanced"),
    TINTED("High Contrast")
}

/**
 * Legacy tone enum retained for DataStore/backup compatibility.
 * App and overlay always render in strict opaque AMOLED dark mode.
 */
enum class GlassTone(val label: String) {
    AUTO("AMOLED Dark"),
    DARK("AMOLED Dark"),
    LIGHT("AMOLED Dark")
}

enum class AppThemeMode(val label: String) {
    LIGHT("AMOLED Dark"),
    DARK("AMOLED Dark"),
    SYSTEM("AMOLED Dark")
}

enum class AccentPreset(val label: String, val colorHex: Long) {
    ADAPTIVE("Adaptive", 0xFF38BDF8),
    ELECTRIC_CYAN("Electric Cyan", 0xFF38BDF8),
    ORIGIN_VIOLET("Origin Violet", 0xFF8B5CF6),
    EMERALD("Emerald", 0xFF34D399),
    AMBER("Amber", 0xFFFBBF24),
    CORAL("Coral", 0xFFFB7185)
}

/**
 * Opaque-safe GPU animation FX modes for the Dynamic Island pill, preview stage, and companion UI.
 * All modes keep pure #000000 AMOLED / solid charcoal interiors with zero blur or glassmorphism.
 */
enum class AnimationFxMode(val label: String, val subtitle: String) {
    OFF("Classic", "Static opaque hairline borders"),
    BUBBLY_CLEAN("Bubbly", "Bouncy spring controls & rising ring bubbles"),
    NEON_GAMING("Gaming RGB", "Chasing neon RGB sweep & micro-nodes"),
    ANIME_ENERGY("Anime Aura", "Electric speed-lines & twin energy arcs"),
    MAGICAL_SPARKLE("Magical", "Twinkling starlight sparkles & prism shimmer")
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

enum class CutoutProfile(val label: String, val subtitle: String) {
    AUTO("Auto Detect", "Reads system DisplayCutout insets"),
    GALAXY_A14_5G("Galaxy A14 5G", "Infinity-V notch • 1080×2408 • 90Hz"),
    CENTER_PUNCH_HOLE("Center Hole", "Standard centered camera cutout"),
    CUSTOM("Manual", "Use custom sliders or drag position")
}

data class PerAppRule(
    val packageName: String,
    val notificationsEnabled: Boolean = true,
    val priorityOffset: Int = 0,
    val privacyHideBody: Boolean = false,
    val customAccentHex: String? = null
)

/**
 * Built-in one-tap opaque AMOLED theme profiles.
 * Strictly zero glass, zero blur, zero translucency. Preserves user-calibrated cutout dimensions.
 */
enum class StyleProfile(val label: String, val subtitle: String) {
    IOS_27_PURE("AMOLED Pure", "Pure black pill & pure black panels"),
    ORIGIN_OS_6("Origin Charcoal", "Charcoal panels, violet accent & twin pill"),
    MATERIAL_CAPSULE("Graphite Pro", "Solid slate-charcoal panels & cyan ring"),
    MINIMAL_STEALTH("Minimal Stealth", "Compact matte pill, reduced motion"),
    GAMER_COMPACT("Gamer Compact", "Snappy morph, auto-hide in landscape");

    fun applyTo(prefs: IslandPreferences): IslandPreferences = when (this) {
        IOS_27_PURE -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ADAPTIVE,
            cornerRadiusDp = 30f,
            glassOpacity = 1.0f,
            glowIntensity = 0.42f,
            animationSpeed = 1.0f,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            appThemeMode = AppThemeMode.DARK,
            reducedMotion = false,
            fxMode = AnimationFxMode.MAGICAL_SPARKLE
        )
        ORIGIN_OS_6 -> prefs.copy(
            stylePreset = IslandStylePreset.ADAPTIVE,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ORIGIN_VIOLET,
            cornerRadiusDp = 28f,
            glassOpacity = 1.0f,
            glowIntensity = 0.78f,
            animationSpeed = 1.1f,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            appThemeMode = AppThemeMode.DARK,
            reducedMotion = false,
            fxMode = AnimationFxMode.ANIME_ENERGY
        )
        MATERIAL_CAPSULE -> prefs.copy(
            stylePreset = IslandStylePreset.LIQUID_GLASS,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ELECTRIC_CYAN,
            cornerRadiusDp = 26f,
            glassOpacity = 1.0f,
            glowIntensity = 0.48f,
            animationSpeed = 1.05f,
            enableSplitBubble = false,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            appThemeMode = AppThemeMode.DARK,
            reducedMotion = false,
            fxMode = AnimationFxMode.BUBBLY_CLEAN
        )
        MINIMAL_STEALTH -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ADAPTIVE,
            cornerRadiusDp = 24f,
            glassOpacity = 1.0f,
            glowIntensity = 0.12f,
            animationSpeed = 1.2f,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
            appThemeMode = AppThemeMode.DARK,
            hideWhenIdle = true,
            reducedMotion = true,
            fxMode = AnimationFxMode.OFF
        )
        GAMER_COMPACT -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.EMERALD,
            cornerRadiusDp = 22f,
            glassOpacity = 1.0f,
            glowIntensity = 0.55f,
            animationSpeed = 1.45f,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
            appThemeMode = AppThemeMode.DARK,
            hideInLandscape = true,
            reducedMotion = false,
            fxMode = AnimationFxMode.NEON_GAMING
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
    val glassOpacity: Float = 1.0f,
    val glowIntensity: Float = 0.55f,
    val animationSpeed: Float = 1.0f,
    val accentPreset: AccentPreset = AccentPreset.ADAPTIVE,
    val fxMode: AnimationFxMode = AnimationFxMode.MAGICAL_SPARKLE,
    val reducedMotion: Boolean = false,
    val cutoutProfile: CutoutProfile = CutoutProfile.AUTO,

    // Visual enhancements (strictly opaque — blur permanently disabled)
    val enableSplitBubble: Boolean = true,
    val enableLiveWaveform: Boolean = true,
    val enableArtworkTint: Boolean = true,
    val enableBackdropBlur: Boolean = false,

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
    val enableDeviceStatusIndicators: Boolean = true,
    val enableNotificationHistory: Boolean = true,

    // Live Activity & Smart Drop features
    val enableSmartDrop: Boolean = true,
    val enableLiveProgress: Boolean = true,
    val enableNavigationPill: Boolean = true,
    val enableDownloadProgress: Boolean = true,
    val enableOtpQuickCopy: Boolean = true,

    // Companion app theme (locked to AMOLED dark) & visibility rules
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,
    val hideWhenIdle: Boolean = false,
    val hideInLandscape: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideSensitiveOnLockScreen: Boolean = true,

    // Per-app auto-hide & priority/privacy rules
    val autoHideInAppsEnabled: Boolean = true,
    val hiddenInPackages: Set<String> = emptySet(),
    val perAppRules: Map<String, PerAppRule> = emptyMap(),

    // Third-party power mode
    val preferAccessibilityOverlay: Boolean = true,
    val suppressSystemHeadsUp: Boolean = false,

    // Notification app filter
    val filterAllApps: Boolean = true,
    val allowedNotificationPackages: Set<String> = emptySet(),

    // Gestures
    val tapAction: TapAction = TapAction.EXPAND_COLLAPSE,
    val doubleTapOpensApp: Boolean = true,
    val dragRepositionEnabled: Boolean = false,
    val longPressAction: LongPressAction = LongPressAction.CONTEXT_MENU,
    val swipeHorizontalEnabled: Boolean = true,
    val swipeUpToDismissEnabled: Boolean = true,
    val gestureSensitivity: Float = 1.0f,
    val autoHideDurationSec: Int = 5,
    val hapticFeedback: Boolean = true,
    val autoStartOnBoot: Boolean = false
)
