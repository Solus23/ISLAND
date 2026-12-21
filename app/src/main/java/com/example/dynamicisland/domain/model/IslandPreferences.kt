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
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class IslandAnimationFeel(
    val label: String,
    val damping: Float,
    val stiffness: Float
) {
    FLUID("Fluid", 1.0f, 360f),
    BUBBLY("Bubbly", 0.68f, 420f),
    SNAPPY("Snappy", 1.0f, 520f),
    SOFT("Soft", 1.0f, 260f)
}

enum class PillAlignment(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

enum class IdleTapAction(val label: String) {
    NONE("Nothing"),
    OPEN_APP("Open App"),
    QUICK_HUB("Quick Hub")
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

enum class IslandIdleStyle(val label: String, val subtitle: String) {
    FLOATING_PILL("Floating Pill", "Classic rounded pill below status edge"),
    CAMERA_ATTACHED("Camera Collar", "Bezier ear curves hugging the camera cutout")
}

enum class NotchPetStyle(val label: String) {
    NONE("Off"),
    CYBER_CAT("Cyber Cat"),
    GHOST("Pixel Ghost"),
    ORB("Pulse Orb"),
    SHIBA("Shiba Pup"),
    PENGUIN("Penguin"),
    FOX("Red Fox"),
    BUNNY("Hop Bunny"),
    ASTRONAUT("Astro"),
    DINOSAUR("Mini Dino")
}

enum class AppFontPack(val label: String, val tagline: String) {
    SYNE_CYBER("Cyber Syne", "Geometric cyber display"),
    FREDOKA_CARTOON("Fredoka", "Rounded playful cartoon"),
    CREEPSTER_GHOST("Creepster", "Spooky ghost vibes"),
    NOSIFER_HAUNT("Nosifer", "Dripping eerie title"),
    BUNGEE_ARCADE("Bungee", "Chunky comic arcade"),
    RIGHTEOUS_POP("Righteous", "Groovy cartoon pop"),
    MARKER_STREET("Marker", "Edgy street-art ink"),
    SILKSCREEN_PIXEL("Pixel 8-Bit", "Retro pixel game"),
    ORBITRON_SCIFI("Orbitron", "Futuristic sci-fi HUD"),
    AUDIOWIDE_WAVE("Audiowide", "Synthwave neon wide")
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

enum class CutoutProtectionMode(val label: String) {
    AUTO("Auto"),
    MANUAL("Manual"),
    HYBRID("Hybrid")
}

enum class PerformanceMode(val label: String, val particleScale: Float, val frameCapHint: Int) {
    BATTERY_SAVER("Battery Saver", 0.35f, 30),
    BALANCED("Balanced", 0.75f, 60),
    HIGH_ANIMATION("High FX", 1.0f, 90)
}

data class PerAppRule(
    val packageName: String,
    val notificationsEnabled: Boolean = true,
    val priorityOffset: Int = 0,
    val privacyHideBody: Boolean = false,
    val customAccentHex: String? = null
)

enum class AppIntroStyle(val label: String) {
    CYBER_SLASH("Cyber Slash"),
    NEON_OVERDRIVE("Neon Overdrive"),
    ANIME_BURST("Anime Burst"),
    MECHA_BOOT("Mecha Boot"),
    HYPER_WARP("Hyper Warp"),
    SHADOW_ECLIPSE("Shadow Eclipse")
}

/**
 * Built-in one-tap pill style profiles.
 * Preserves user-calibrated cutout dimensions and companion app theme mode.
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
            expandedCornerRadiusDp = 30f,
            glassOpacity = 1.0f,
            glowIntensity = 0.42f,
            animationSpeed = 1.0f,
            animationFeel = IslandAnimationFeel.FLUID,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            reducedMotion = false,
            fxMode = AnimationFxMode.MAGICAL_SPARKLE
        )
        ORIGIN_OS_6 -> prefs.copy(
            stylePreset = IslandStylePreset.ADAPTIVE,
            glassClarity = GlassClarity.BALANCED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ORIGIN_VIOLET,
            cornerRadiusDp = 28f,
            expandedCornerRadiusDp = 28f,
            glassOpacity = 1.0f,
            glowIntensity = 0.78f,
            animationSpeed = 1.1f,
            animationFeel = IslandAnimationFeel.BUBBLY,
            enableSplitBubble = true,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            reducedMotion = false,
            fxMode = AnimationFxMode.ANIME_ENERGY
        )
        MATERIAL_CAPSULE -> prefs.copy(
            stylePreset = IslandStylePreset.LIQUID_GLASS,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ELECTRIC_CYAN,
            cornerRadiusDp = 26f,
            expandedCornerRadiusDp = 26f,
            glassOpacity = 1.0f,
            glowIntensity = 0.48f,
            animationSpeed = 1.05f,
            animationFeel = IslandAnimationFeel.FLUID,
            enableSplitBubble = false,
            enableLiveWaveform = true,
            enableArtworkTint = true,
            enableBackdropBlur = false,
            reducedMotion = false,
            fxMode = AnimationFxMode.BUBBLY_CLEAN
        )
        MINIMAL_STEALTH -> prefs.copy(
            stylePreset = IslandStylePreset.AMOLED,
            glassClarity = GlassClarity.TINTED,
            glassTone = GlassTone.DARK,
            accentPreset = AccentPreset.ADAPTIVE,
            cornerRadiusDp = 24f,
            expandedCornerRadiusDp = 24f,
            glassOpacity = 1.0f,
            glowIntensity = 0.12f,
            animationSpeed = 1.2f,
            animationFeel = IslandAnimationFeel.SNAPPY,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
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
            expandedCornerRadiusDp = 22f,
            glassOpacity = 1.0f,
            glowIntensity = 0.55f,
            animationSpeed = 1.45f,
            animationFeel = IslandAnimationFeel.SNAPPY,
            enableSplitBubble = false,
            enableLiveWaveform = false,
            enableArtworkTint = false,
            enableBackdropBlur = false,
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
    val animationFeel: IslandAnimationFeel = IslandAnimationFeel.FLUID,
    val notificationFlashEnabled: Boolean = true,
    val notificationStretchEnabled: Boolean = true,
    val chargingPulseEnabled: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.ADAPTIVE,
    val fxMode: AnimationFxMode = AnimationFxMode.MAGICAL_SPARKLE,
    val reducedMotion: Boolean = false,
    val cutoutProfile: CutoutProfile = CutoutProfile.AUTO,

    // Extended pill size & position controls
    val expandedWidthPercent: Float = 94f,
    val expandedPaddingDp: Float = 16f,
    val expandedCornerRadiusDp: Float = 28f,
    val expandedTopOffsetDp: Float = 0f,
    val compactIconScale: Float = 1.0f,
    val pillAlignment: PillAlignment = PillAlignment.CENTER,

    // Visual enhancements
    val enableSplitBubble: Boolean = true,
    val enableLiveWaveform: Boolean = true,
    val enableArtworkTint: Boolean = true,
    val enableBackdropBlur: Boolean = false,
    val idleStyle: IslandIdleStyle = IslandIdleStyle.FLOATING_PILL,
    val earCurveRadiusDp: Float = 13f,
    val notchPetStyle: NotchPetStyle = NotchPetStyle.CYBER_CAT,
    val pixelMatrixEnabled: Boolean = true,
    val rgbCircularBorderEnabled: Boolean = true,
    val showPixelEqualizer: Boolean = true,
    val borderWidthPx: Float = 2f,
    val customBorderColorHex: String? = null,
    val customBorderSecondaryHex: String? = null,
    val borderGradientEnabled: Boolean = false,
    val customAccentColorHex: String? = null,
    val showLiveAppIconBadge: Boolean = true,
    val liveAppIconInMiniPill: Boolean = false,

    // What is shown toggles (compact & expanded)
    val showIdleIndicatorDot: Boolean = true,
    val showExpandedArtwork: Boolean = true,
    val showMediaScrubber: Boolean = true,
    val showMediaLyrics: Boolean = true,
    val showAudioOutputChip: Boolean = true,
    val showNotificationPreview: Boolean = true,
    val showHubFlipClock: Boolean = true,
    val showHubQuickCalc: Boolean = true,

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

    // Companion app theme & visibility rules
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useNeumorphism: Boolean = true,
    val hideWhenIdle: Boolean = false,
    val hideInLandscape: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideSensitiveOnLockScreen: Boolean = false,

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

    // Gestures & Interactive controls
    val tapAction: TapAction = TapAction.EXPAND_COLLAPSE,
    val idleTapAction: IdleTapAction = IdleTapAction.NONE,
    val tapOutsideToCollapse: Boolean = true,
    val doubleTapOpensApp: Boolean = true,
    val dragRepositionEnabled: Boolean = false,
    val longPressAction: LongPressAction = LongPressAction.CONTEXT_MENU,
    val swipeHorizontalEnabled: Boolean = true,
    val swipeUpToDismissEnabled: Boolean = true,
    val gestureSensitivity: Float = 1.0f,
    val autoHideDurationSec: Int = 5,
    val expandedAutoCollapseSec: Int = 5,
    val showAutoTimeoutBar: Boolean = true,
    val autoExpandOnAlert: Boolean = false,
    val hapticFeedback: Boolean = true,
    val autoStartOnBoot: Boolean = false,

    // Music expanded cover-art backdrop
    val showExpandedMediaBackdrop: Boolean = true,

    // Non-secret AI Assistant & Wake Word settings (API keys are stored separately in Android Keystore)
    val wakeWordEnabled: Boolean = false,
    val wakePhrase: String = "Hey Island",
    val aiProviderId: String = "GEMINI",
    val aiCustomBaseUrl: String = "",
    val aiProviderModelsJson: String = "{}",
    val aiAgentModel: String = "gemini-3.8-flash",
    val aiLiveModel: String = "gemini-live-1",
    val aiSpeakReplies: Boolean = true,
    val aiAllowNotifActions: Boolean = false,

    // Screen Recording Protection, Camera Cutout Protection, Profiles & Performance
    val hideDuringScreenRecording: Boolean = true,
    val manualHideIsland: Boolean = false,
    val cutoutProtectionMode: CutoutProtectionMode = CutoutProtectionMode.AUTO,
    val cutoutManualWidthDp: Float = 0f,
    val cutoutManualHeightDp: Float = 0f,
    val cutoutManualPaddingDp: Float = 4f,
    val activeProfileId: String = "everyday",
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val spatialAudioEnabled: Boolean = false,
    val spatialAudioVolume: Float = 0.6f,
    val aiMemoryEnabled: Boolean = true,

    // Typography font packs (ghosty, cartoon, retro pixel, sci-fi)
    val appFontPack: AppFontPack = AppFontPack.FREDOKA_CARTOON,
    val pillFontPack: AppFontPack = AppFontPack.RIGHTEOUS_POP,

    // 323 — Progressive Typography Reveal
    val progressiveTypographyEnabled: Boolean = true,
    val progressiveTypographySpeed: Float = 1.0f,
    val progressiveTypographyDurationMs: Int = 260,
    val progressiveTypographyRevealDelay: Float = 0.14f,

    // 326 — Text Reflow Transition
    val textReflowEnabled: Boolean = true,
    val textReflowSpeed: Float = 1.0f,
    val textReflowDurationMs: Int = 280,

    // 341 — Finger-Tracking Expansion
    val fingerTrackingExpansionEnabled: Boolean = true,
    val fingerTrackingSensitivity: Float = 1.0f,
    val fingerTrackingSnapPoint: Float = 0.42f,
    val fingerTrackingSnapSpeed: Float = 1.0f,

    // 352 — Single Surface Rendering
    val singleSurfaceRenderingEnabled: Boolean = true,
    val singleSurfaceDurationMs: Int = 260,
    val singleSurfaceSpeed: Float = 1.0f,

    // Gaming / Anime App Opening Intro Animation
    val appIntroAnimationEnabled: Boolean = true,
    val appIntroStyle: AppIntroStyle = AppIntroStyle.CYBER_SLASH,

    // Phase 2 — Adaptive Extended-Pill Dimensions
    val adaptiveExpandedSizingEnabled: Boolean = true,
    val preferredPanelPreset: ExtendedPanelPreset = ExtendedPanelPreset.AUTO,

    // Phase 3 — Swipeable Activity Pages
    val swipeablePagesEnabled: Boolean = true,
    val showPageIndicators: Boolean = true,

    // Phase 4 — Liquid Morph Transitions
    val liquidMorphEnabled: Boolean = true,
    val liquidMorphIntensity: Float = 0.72f,

    // Phase 5 — Context-Aware Pill & Priority
    val contextAwareEnabled: Boolean = true,
    val activityPriorityMode: ActivityPriorityMode = ActivityPriorityMode.BALANCED,

    // Phase 6 — Smart Activity History
    val enableActivityHistory: Boolean = true,
    val activityHistoryRetentionDays: Int = 7,
    val activityHistoryMaxItems: Int = 80,

    // Phase 7 — Haptic Animation Synchronization
    val hapticIntensity: Float = 0.75f,
    val hapticOnExpand: Boolean = true,
    val hapticOnCollapse: Boolean = true,
    val hapticOnPageSwitch: Boolean = true,
    val hapticOnNotifArrival: Boolean = true,
    val hapticOnDismiss: Boolean = true,
    val hapticOnControls: Boolean = true,
    val hapticOnTransitions: Boolean = true,

    // Phase 8 — Smart Notification Grouping
    val enableNotificationGrouping: Boolean = true,
    val groupExpandByDefault: Boolean = false,
    val groupPriorityOrder: NotificationGroupPriorityMode = NotificationGroupPriorityMode.URGENT_FIRST,

    // Phase 9 — Custom Activity Icons (JSON map of package or "type:<TYPE>" -> assignment)
    val customIconAssignmentsJson: String = "{}",

    // Music Aurora Underglow Customizer
    val auroraEnabled: Boolean = true,
    val auroraPreset: AuroraPalettePreset = AuroraPalettePreset.CLASSIC_APPLE,
    val auroraCustomColorsJson: String = "",
    val auroraIntensity: Float = 0.85f,
    val auroraSpeedMultiplier: Float = 1.0f,
    val auroraSpreadDp: Float = 24f
) {
    fun resetProgressiveTypography(): IslandPreferences = copy(
        progressiveTypographyEnabled = true,
        progressiveTypographySpeed = 1.0f,
        progressiveTypographyDurationMs = 260,
        progressiveTypographyRevealDelay = 0.14f
    )

    fun resetTextReflow(): IslandPreferences = copy(
        textReflowEnabled = true,
        textReflowSpeed = 1.0f,
        textReflowDurationMs = 280
    )

    fun resetFingerTrackingExpansion(): IslandPreferences = copy(
        fingerTrackingExpansionEnabled = true,
        fingerTrackingSensitivity = 1.0f,
        fingerTrackingSnapPoint = 0.42f,
        fingerTrackingSnapSpeed = 1.0f
    )

    fun resetSingleSurfaceRendering(): IslandPreferences = copy(
        singleSurfaceRenderingEnabled = true,
        singleSurfaceDurationMs = 260,
        singleSurfaceSpeed = 1.0f
    )

    fun resetAllPillTransitions(): IslandPreferences =
        resetProgressiveTypography()
            .resetTextReflow()
            .resetFingerTrackingExpansion()
            .resetSingleSurfaceRendering()
}
