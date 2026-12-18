package com.example.dynamicisland.engine

import androidx.compose.ui.graphics.Color
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CoralCall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.OriginViolet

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
            is IslandActivity.TimerActivity -> if (activity.isFinished) CoralCall else AmberAlert
            is IslandActivity.StopwatchActivity -> ElectricCyan
            is IslandActivity.MediaPlayback -> OriginViolet
            is IslandActivity.NotificationAlert -> ElectricCyan
            is IslandActivity.BluetoothDeviceActivity -> ElectricCyan
            is IslandActivity.BatteryStatus -> when {
                activity.isLow -> CoralCall
                activity.isCharging || activity.isFull -> EmeraldCharge
                else -> ElectricCyan
            }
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

    fun resolveSurfaceAlpha(
        displayState: IslandDisplayState,
        prefs: IslandPreferences
    ): Float {
        if (shouldUseTrueAmoledSurface(displayState, prefs)) return 1.0f
        return prefs.glowIntensity.let {
            prefs.glassOpacity.coerceIn(0.65f, 0.98f)
        }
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
            ActivityType.TIMER -> AmberAlert
            ActivityType.STOPWATCH -> ElectricCyan
            ActivityType.MEDIA -> OriginViolet
            ActivityType.NOTIFICATION -> ElectricCyan
            ActivityType.BLUETOOTH -> ElectricCyan
            ActivityType.BATTERY -> EmeraldCharge
            ActivityType.VOLUME -> ElectricCyan
        }
    }
}
