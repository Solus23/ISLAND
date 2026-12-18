package com.example.dynamicisland.engine

import androidx.compose.ui.graphics.Color
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CoralCall
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted

data class LiquidGlassTokens(
    val isTrueAmoled: Boolean,
    val isLightGlass: Boolean,
    val surfaceAlpha: Float,
    val surfaceTopColor: Color,
    val surfaceBottomColor: Color,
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
        if (prefs.accentPreset != AccentPreset.ADAPTIVE) {
            return Color(prefs.accentPreset.colorHex)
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
            null -> ElectricCyan
        }
    }

    fun shouldUseTrueAmoledSurface(
        displayState: IslandDisplayState,
        prefs: IslandPreferences
    ): Boolean {
        return when (prefs.stylePreset) {
            IslandStylePreset.AMOLED -> true
            IslandStylePreset.LIQUID_GLASS -> false
            IslandStylePreset.ADAPTIVE -> displayState == IslandDisplayState.COMPACT ||
                displayState == IslandDisplayState.IDLE
        }
    }

    fun shouldUseLightGlass(
        displayState: IslandDisplayState,
        prefs: IslandPreferences,
        systemDarkTheme: Boolean
    ): Boolean {
        if (shouldUseTrueAmoledSurface(displayState, prefs)) return false
        return when (prefs.glassTone) {
            GlassTone.DARK -> false
            GlassTone.LIGHT -> true
            GlassTone.AUTO -> !systemDarkTheme
        }
    }

    fun resolveSurfaceAlpha(
        displayState: IslandDisplayState,
        prefs: IslandPreferences
    ): Float {
        if (shouldUseTrueAmoledSurface(displayState, prefs)) return 1.0f
        val base = prefs.glassOpacity.coerceIn(0.32f, 0.98f)
        val clarityFactor = when (prefs.glassClarity) {
            GlassClarity.CLEAR -> 0.66f
            GlassClarity.BALANCED -> 0.90f
            GlassClarity.TINTED -> 1.14f
        }
        return (base * clarityFactor).coerceIn(0.28f, 0.96f)
    }

    fun resolveTokens(
        displayState: IslandDisplayState,
        activity: IslandActivity?,
        prefs: IslandPreferences,
        systemDarkTheme: Boolean
    ): LiquidGlassTokens {
        val isAmoled = shouldUseTrueAmoledSurface(displayState, prefs)
        val isLight = shouldUseLightGlass(displayState, prefs, systemDarkTheme)
        val alpha = resolveSurfaceAlpha(displayState, prefs)
        val accent = resolveAccentColor(activity, prefs)

        val (highlightAlpha, refraction, blurRadius) = when (prefs.glassClarity) {
            GlassClarity.CLEAR -> Triple(0.46f, 1.0f, 36)
            GlassClarity.BALANCED -> Triple(0.32f, 0.78f, 26)
            GlassClarity.TINTED -> Triple(0.20f, 0.55f, 18)
        }

        val (topColor, bottomColor) = when {
            isAmoled -> Color.Black to Color.Black
            isLight -> Color(0xFFF6F9FF).copy(alpha = (alpha + 0.08f).coerceAtMost(0.95f)) to
                Color(0xFFDCE6F7).copy(alpha = alpha)
            else -> Color(0xFF141A2B).copy(alpha = (alpha + 0.04f).coerceAtMost(0.96f)) to
                Color(0xFF070A12).copy(alpha = alpha)
        }

        val primaryText = if (isLight) SlateInk else CrystalWhite
        val secondaryText = if (isLight) SlateMuted else FrostMuted
        val chipContainer = if (isLight) {
            Color(0xFF0F172A).copy(alpha = 0.09f)
        } else {
            Color.White.copy(alpha = 0.11f)
        }

        return LiquidGlassTokens(
            isTrueAmoled = isAmoled,
            isLightGlass = isLight,
            surfaceAlpha = alpha,
            surfaceTopColor = topColor,
            surfaceBottomColor = bottomColor,
            primaryTextColor = primaryText,
            secondaryTextColor = secondaryText,
            chipContainerColor = chipContainer,
            accentColor = accent,
            highlightAlpha = if (isAmoled) 0.14f else highlightAlpha,
            refractionIntensity = if (isAmoled) 0.25f else refraction,
            blurRadiusPx = if (isAmoled || !prefs.enableBackdropBlur) 0 else blurRadius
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
        }
    }
}
