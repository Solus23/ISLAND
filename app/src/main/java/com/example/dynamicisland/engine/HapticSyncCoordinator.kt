package com.example.dynamicisland.engine

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.example.dynamicisland.domain.model.HapticEvent
import com.example.dynamicisland.domain.model.IslandPreferences

/**
 * Synchronized Haptic Feedback Coordinator (Phase 7).
 *
 * Fires crisp, throttled discrete haptic impulses coordinated with actual animation milestones
 * (never per-frame). Respects master toggle, per-event toggles, intensity, device ringer/vibration
 * settings, and Android API level capabilities.
 */
class HapticSyncCoordinator(
    private val context: Context,
    private val elapsedTimeMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private var lastTriggerMs: Long = 0L
    private var lastEvent: HapticEvent? = null

    fun trigger(event: HapticEvent, prefs: IslandPreferences): Boolean {
        if (!shouldFire(event, prefs)) return false
        val now = elapsedTimeMs()
        if (event == lastEvent && (now - lastTriggerMs) < MIN_SAME_EVENT_GAP_MS) return false
        if ((now - lastTriggerMs) < MIN_GLOBAL_GAP_MS) return false
        if (!isDeviceHapticsEnabled()) return false

        val vib = vibrator ?: return false
        if (!runCatching { vib.hasVibrator() }.getOrDefault(false)) return false

        val amplitude = resolveAmplitude(event, prefs.hapticIntensity)
        val durationMs = resolveDurationMs(event)

        val ok = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vib.hasAmplitudeControl()) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
            true
        }.getOrDefault(false)

        if (ok) {
            lastTriggerMs = now
            lastEvent = event
        }
        return ok
    }

    private fun isDeviceHapticsEnabled(): Boolean {
        val sysEnabled = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1)
        }.getOrDefault(1)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val silent = am?.ringerMode == AudioManager.RINGER_MODE_SILENT
        return sysEnabled != 0 && !silent
    }

    companion object {
        const val MIN_GLOBAL_GAP_MS = 45L
        const val MIN_SAME_EVENT_GAP_MS = 110L

        fun shouldFire(event: HapticEvent, prefs: IslandPreferences): Boolean {
            if (!prefs.hapticFeedback || prefs.hapticIntensity <= 0.05f) return false
            return when (event) {
                HapticEvent.EXPAND -> prefs.hapticOnExpand
                HapticEvent.COLLAPSE -> prefs.hapticOnCollapse
                HapticEvent.PAGE_SWITCH -> prefs.hapticOnPageSwitch
                HapticEvent.NOTIFICATION_ARRIVAL -> prefs.hapticOnNotifArrival
                HapticEvent.DISMISS -> prefs.hapticOnDismiss
                HapticEvent.CONTROL_TAP -> prefs.hapticOnControls
                HapticEvent.GESTURE_SUCCESS,
                HapticEvent.ACTIVITY_TRANSITION -> prefs.hapticOnTransitions
            }
        }

        fun resolveDurationMs(event: HapticEvent): Long = when (event) {
            HapticEvent.CONTROL_TAP, HapticEvent.PAGE_SWITCH -> 10L
            HapticEvent.COLLAPSE -> 12L
            HapticEvent.EXPAND, HapticEvent.GESTURE_SUCCESS -> 16L
            HapticEvent.NOTIFICATION_ARRIVAL, HapticEvent.ACTIVITY_TRANSITION -> 18L
            HapticEvent.DISMISS -> 22L
        }

        fun resolveAmplitude(event: HapticEvent, intensity: Float): Int {
            val base = when (event) {
                HapticEvent.CONTROL_TAP, HapticEvent.PAGE_SWITCH -> 0.42f
                HapticEvent.COLLAPSE -> 0.48f
                HapticEvent.EXPAND, HapticEvent.GESTURE_SUCCESS -> 0.68f
                HapticEvent.NOTIFICATION_ARRIVAL, HapticEvent.ACTIVITY_TRANSITION -> 0.72f
                HapticEvent.DISMISS -> 0.85f
            }
            return (base * intensity.coerceIn(0.1f, 1.0f) * 255f).toInt().coerceIn(18, 255)
        }
    }
}
