package com.example.dynamicisland.engine

import androidx.compose.ui.graphics.Color
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalBorderSubtle
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalInset
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.CoralCall
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.OriginViolet

/**
 * Resolved opaque AMOLED surface tokens for the Dynamic Island pill and expanded panels.
 * Strictly prohibits transparency, blur, glass reflection, and light-glass rendering.
 * Legacy field names remain intact to avoid breaking callers and architecture.
 */
data class LiquidGlassTokens(
    val isTrueAmoled: Boolean,
    val isLightGlass: Boolean,
    val surfaceAlpha: Float,
    val surfaceTopColor: Color,
    val surfaceBottomColor: Color,
    val borderColor: Color,
    val cardColor: Color,
    val insetColor: Color,
    val primaryTextColor: Color,
    val secondaryTextColor: Color,
    val chipContainerColor: Color,
    val accentColor: Color,
    val highlightAlpha: Float,
    val refractionIntensity: Float,
    val blurRadiusPx: Int
)

object LiquidGlassEngine {

    fun resolveAccentColor(
        activity: IslandActivity?,
        prefs: IslandPreferences
    ): Color {
        if (!prefs.customAccentColorHex.isNullOrBlank()) {
            parseHexColor(prefs.customAccentColorHex)?.let { return it }
        }
        if (prefs.accentPreset != AccentPreset.ADAPTIVE) {
            return Color(prefs.accentPreset.colorHex)
        }
        if (activity is IslandActivity.NotificationAlert && !activity.customAccentHex.isNullOrBlank()) {
            parseHexColor(activity.customAccentHex)?.let { return it }
        }
        return when (activity) {
            is IslandActivity.CallStatus -> if (activity.isOngoing) EmeraldCharge else CoralCall
            is IslandActivity.SmartDropActivity -> when (activity.kind) {
                SmartIntentKind.OTP -> AmberAlert
                SmartIntentKind.URL -> ElectricCyan
                SmartIntentKind.PHONE -> EmeraldCharge
                SmartIntentKind.EMAIL -> OriginViolet
                SmartIntentKind.ADDRESS -> EmeraldCharge
                SmartIntentKind.FLIGHT -> ElectricCyan
                SmartIntentKind.IMAGE -> CoralCall
                SmartIntentKind.TEXT -> OriginViolet
            }
            is IslandActivity.LiveProgressActivity -> when (activity.journeyKind) {
                JourneyKind.DELIVERY -> AmberAlert
                JourneyKind.RIDE -> EmeraldCharge
                JourneyKind.FLIGHT -> ElectricCyan
                JourneyKind.NAVIGATION -> ElectricCyan
                JourneyKind.DOWNLOAD -> OriginViolet
                JourneyKind.VOICE_RECORDING -> CoralCall
                JourneyKind.GENERIC -> ElectricCyan
            }
            is IslandActivity.TimerActivity -> if (activity.isFinished) CoralCall else AmberAlert
            is IslandActivity.StopwatchActivity -> ElectricCyan
            is IslandActivity.MediaPlayback -> {
                if (prefs.enableArtworkTint && activity.accentColorArgb != null) {
                    Color(activity.accentColorArgb)
                } else {
                    OriginViolet
                }
            }
            is IslandActivity.NotificationAlert -> {
                if (activity.otpCode != null) AmberAlert else ElectricCyan
            }
            is IslandActivity.BluetoothDeviceActivity -> ElectricCyan
            is IslandActivity.BatteryStatus -> when {
                activity.isLow -> CoralCall
                activity.isCharging || activity.isFull -> EmeraldCharge
                else -> ElectricCyan
            }
            is IslandActivity.RingerStatus -> when (activity.mode) {
                RingerModeState.SILENT -> CoralCall
                RingerModeState.VIBRATE -> ElectricCyan
                RingerModeState.RING -> EmeraldCharge
            }
            is IslandActivity.FlashlightStatus -> AmberAlert
            is IslandActivity.VolumeStatus -> ElectricCyan
            is IslandActivity.DeviceStatusActivity -> when (activity.kind) {
                com.example.dynamicisland.domain.model.DeviceStatusKind.WIFI -> EmeraldCharge
                com.example.dynamicisland.domain.model.DeviceStatusKind.AIRPLANE -> AmberAlert
                com.example.dynamicisland.domain.model.DeviceStatusKind.DND -> OriginViolet
                com.example.dynamicisland.domain.model.DeviceStatusKind.BATTERY_SAVER -> AmberAlert
                com.example.dynamicisland.domain.model.DeviceStatusKind.ROTATION -> ElectricCyan
                com.example.dynamicisland.domain.model.DeviceStatusKind.USB -> ElectricCyan
                com.example.dynamicisland.domain.model.DeviceStatusKind.APP_INSTALL -> EmeraldCharge
                com.example.dynamicisland.domain.model.DeviceStatusKind.SCREEN_RECORDING -> CoralCall
            }
            is IslandActivity.AiAssistantActivity -> if (activity.isLiveSession || activity.isVisionActive) ElectricCyan else OriginViolet
            null -> ElectricCyan
        }
    }

    /**
     * Compact and idle pills are always pure `#000000` AMOLED.
     * In [IslandStylePreset.AMOLED] expanded panels are also pure black; other opaque presets
     * use solid opaque charcoal panels with crisp borders — never translucent glass.
     */
    fun shouldUseTrueAmoledSurface(
        displayState: IslandDisplayState,
        prefs: IslandPreferences
    ): Boolean {
        if (displayState == IslandDisplayState.COMPACT ||
            displayState == IslandDisplayState.IDLE ||
            displayState == IslandDisplayState.HIDDEN
        ) {
            return true
        }
        return prefs.stylePreset == IslandStylePreset.AMOLED
    }

    /** Light glass is strictly prohibited project-wide. */
    fun shouldUseLightGlass(
        displayState: IslandDisplayState,
        prefs: IslandPreferences,
        systemDarkTheme: Boolean
    ): Boolean = false

    /** Every surface in the app is strictly 100% opaque. */
    fun resolveSurfaceAlpha(
        displayState: IslandDisplayState,
        prefs: IslandPreferences
    ): Float = 1.0f

    fun resolveTokens(
        displayState: IslandDisplayState,
        activity: IslandActivity?,
        prefs: IslandPreferences,
        @Suppress("UNUSED_PARAMETER") systemDarkTheme: Boolean
    ): LiquidGlassTokens {
        val isCompactOrIdle = displayState == IslandDisplayState.COMPACT ||
            displayState == IslandDisplayState.IDLE ||
            displayState == IslandDisplayState.HIDDEN
        val isPureBlack = isCompactOrIdle || prefs.stylePreset == IslandStylePreset.AMOLED
        val accent = resolveAccentColor(activity, prefs)

        val (panelColor, borderColor, cardColor, insetColor) = when {
            isCompactOrIdle -> Quad(AmoledBlack, CharcoalBorderSubtle, CharcoalCard, CharcoalInset)
            prefs.stylePreset == IslandStylePreset.AMOLED ->
                Quad(AmoledBlack, Color(0xFF232734), Color(0xFF101218), Color(0xFF0A0B0F))
            prefs.stylePreset == IslandStylePreset.LIQUID_GLASS ->
                // Legacy enum key mapped to Graphite Pro opaque charcoal
                Quad(Color(0xFF161922), Color(0xFF30374A), Color(0xFF1D2230), Color(0xFF0E1017))
            else ->
                // Adaptive -> solid charcoal panel
                Quad(CharcoalPanel, CharcoalBorder, CharcoalCard, CharcoalInset)
        }

        val resolvedBorder = prefs.customBorderColorHex
            ?.takeIf { it.isNotBlank() }
            ?.let(::parseHexColor)
            ?: borderColor

        return LiquidGlassTokens(
            isTrueAmoled = isPureBlack,
            isLightGlass = false,
            surfaceAlpha = 1.0f,
            surfaceTopColor = panelColor,
            surfaceBottomColor = panelColor,
            borderColor = resolvedBorder,
            cardColor = cardColor,
            insetColor = insetColor,
            primaryTextColor = CrystalWhite,
            secondaryTextColor = FrostMuted,
            chipContainerColor = cardColor,
            accentColor = accent,
            highlightAlpha = 0f,
            refractionIntensity = 0f,
            blurRadiusPx = 0
        )
    }

    fun shouldShowGlow(
        displayState: IslandDisplayState,
        activity: IslandActivity?,
        prefs: IslandPreferences
    ): Boolean {
        if (activity == null) return false
        if (displayState == IslandDisplayState.IDLE || displayState == IslandDisplayState.HIDDEN) {
            return false
        }
        return prefs.glowIntensity > 0.05f
    }

    fun activityTint(type: ActivityType): Color {
        return when (type) {
            ActivityType.CALL -> EmeraldCharge
            ActivityType.SMART_DROP -> OriginViolet
            ActivityType.LIVE_PROGRESS -> AmberAlert
            ActivityType.TIMER -> AmberAlert
            ActivityType.STOPWATCH -> ElectricCyan
            ActivityType.FLASHLIGHT -> AmberAlert
            ActivityType.MEDIA -> OriginViolet
            ActivityType.NOTIFICATION -> ElectricCyan
            ActivityType.RINGER -> CoralCall
            ActivityType.BLUETOOTH -> ElectricCyan
            ActivityType.BATTERY -> EmeraldCharge
            ActivityType.VOLUME -> ElectricCyan
            ActivityType.DEVICE_STATUS -> ElectricCyan
            ActivityType.AI_ASSISTANT -> OriginViolet
        }
    }

    fun parseHexColor(hex: String): Color? {
        return runCatching {
            val cleaned = hex.trim().removePrefix("#")
            val argb = when (cleaned.length) {
                6 -> 0xFF000000L or cleaned.toLong(16)
                8 -> cleaned.toLong(16)
                else -> return null
            }
            Color(argb.toInt())
        }.getOrNull()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
