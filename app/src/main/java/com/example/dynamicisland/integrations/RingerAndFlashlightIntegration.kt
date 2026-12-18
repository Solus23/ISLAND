package com.example.dynamicisland.integrations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.dynamicisland.domain.usecase.IslandActivityManager

/**
 * Zero-permission iOS/OriginOS-style indicators for:
 * - Ringer mode changes (Silent / Vibrate / Ring) via AudioManager.RINGER_MODE_CHANGED_ACTION
 * - Active flashlight / torch via CameraManager.TorchCallback (with one-tap Turn Off)
 */
class RingerAndFlashlightIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private var ringerEnabled = true
    private var flashlightEnabled = true
    private var ringerRegistered = false
    private var torchRegistered = false
    private var lastRingerMode: Int? = null
    private var activeTorchCameraId: String? = null

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!ringerEnabled || intent?.action != AudioManager.RINGER_MODE_CHANGED_ACTION) return
            val mode = intent.getIntExtra(
                AudioManager.EXTRA_RINGER_MODE,
                audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
            )
            evaluateRingerMode(mode)
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            evaluateTorchChanged(cameraId, enabled)
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (activeTorchCameraId == cameraId) {
                evaluateTorchChanged(cameraId, false)
            }
        }
    }

    fun start() {
        if (!ringerRegistered) {
            lastRingerMode = runCatching { audioManager?.ringerMode }.getOrNull()
            runCatching {
                ContextCompat.registerReceiver(
                    context,
                    ringerReceiver,
                    IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
                    ContextCompat.RECEIVER_EXPORTED
                )
                ringerRegistered = true
            }
        }
        val cam = cameraManager
        if (!torchRegistered && cam != null) {
            runCatching {
                cam.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
                torchRegistered = true
            }
        }
    }

    fun stop() {
        if (ringerRegistered) {
            runCatching { context.unregisterReceiver(ringerReceiver) }
            ringerRegistered = false
        }
        val cam = cameraManager
        if (torchRegistered && cam != null) {
            runCatching { cam.unregisterTorchCallback(torchCallback) }
            torchRegistered = false
        }
        activeTorchCameraId = null
        activityManager.removeByType(ActivityType.RINGER)
        activityManager.removeByType(ActivityType.FLASHLIGHT)
    }

    fun updatePreferences(showRinger: Boolean, showFlashlight: Boolean) {
        ringerEnabled = showRinger
        flashlightEnabled = showFlashlight
        if (!showRinger) {
            activityManager.removeByType(ActivityType.RINGER)
        }
        if (!showFlashlight) {
            activityManager.removeByType(ActivityType.FLASHLIGHT)
        }
    }

    fun evaluateRingerMode(audioManagerMode: Int) {
        val previous = lastRingerMode
        lastRingerMode = audioManagerMode
        // Ignore sticky/unchanged initial broadcast so app launch stays quiet
        if (!ringerEnabled || previous == audioManagerMode) return
        val mapped = when (audioManagerMode) {
            AudioManager.RINGER_MODE_SILENT -> RingerModeState.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> RingerModeState.VIBRATE
            else -> RingerModeState.RING
        }
        activityManager.upsertActivity(
            activity = IslandActivity.RingerStatus(
                mode = mapped,
                priority = ActivityPriority.HIGH,
                updatedAtMs = System.currentTimeMillis()
            ),
            autoDismissAfterMs = 3_200L,
            selectImmediately = true
        )
    }

    fun evaluateTorchChanged(cameraId: String, enabled: Boolean) {
        if (enabled) {
            activeTorchCameraId = cameraId
            if (flashlightEnabled) {
                activityManager.upsertActivity(
                    activity = IslandActivity.FlashlightStatus(
                        cameraId = cameraId,
                        isOn = true,
                        priority = ActivityPriority.MEDIUM_HIGH,
                        updatedAtMs = System.currentTimeMillis()
                    ),
                    selectImmediately = true
                )
            }
        } else if (activeTorchCameraId == null || activeTorchCameraId == cameraId) {
            activeTorchCameraId = null
            activityManager.removeByType(ActivityType.FLASHLIGHT)
        }
    }

    fun turnOffFlashlight(): Boolean {
        val cam = cameraManager ?: return false
        val id = activeTorchCameraId
            ?: runCatching { cam.cameraIdList.firstOrNull() }.getOrNull()
            ?: return false
        val success = runCatching {
            cam.setTorchMode(id, false)
        }.isSuccess
        if (success) {
            activeTorchCameraId = null
            activityManager.removeByType(ActivityType.FLASHLIGHT)
        }
        return success
    }
}
