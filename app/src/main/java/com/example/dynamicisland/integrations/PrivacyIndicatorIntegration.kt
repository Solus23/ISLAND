package com.example.dynamicisland.integrations

import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.dynamicisland.domain.model.PrivacyDotState
import com.example.dynamicisland.domain.usecase.IslandActivityManager

/**
 * Zero-permission iOS-style camera & microphone privacy dot monitor.
 * Uses [CameraManager.AvailabilityCallback] (API 21+) and [AudioManager.AudioRecordingCallback] (API 29+).
 * Note: Android intentionally hides which specific app owns the sensor from non-system apps.
 */
class PrivacyIndicatorIntegration(
    context: Context,
    private val activityManager: IslandActivityManager
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var enabled = true
    private var cameraRegistered = false
    private var audioRegistered = false
    private var initializedCameraIds = mutableSetOf<String>()
    private var busyCameraIds = mutableSetOf<String>()
    private var isMicActive = false

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraAvailable(cameraId: String) {
            // Skip initial idle callbacks fired immediately on registration
            val wasTracked = initializedCameraIds.add(cameraId)
            busyCameraIds.remove(cameraId)
            if (!wasTracked || enabled) {
                publishDots()
            }
        }

        override fun onCameraUnavailable(cameraId: String) {
            initializedCameraIds.add(cameraId)
            busyCameraIds.add(cameraId)
            if (enabled) {
                publishDots()
            }
        }
    }

    private var audioCallbackObj: Any? = null

    fun start() {
        val cam = cameraManager
        if (!cameraRegistered && cam != null) {
            runCatching {
                cam.registerAvailabilityCallback(cameraCallback, mainHandler)
                cameraRegistered = true
            }
        }
        val audio = audioManager
        if (!audioRegistered && audio != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cb = object : AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
                    isMicActive = !configs.isNullOrEmpty()
                    if (enabled) publishDots()
                }
            }
            audioCallbackObj = cb
            runCatching {
                audio.registerAudioRecordingCallback(cb, mainHandler)
                audioRegistered = true
                // Seed current state safely
                isMicActive = audio.activeRecordingConfigurations.isNotEmpty()
                if (enabled) publishDots()
            }
        }
    }

    fun stop() {
        val cam = cameraManager
        if (cameraRegistered && cam != null) {
            runCatching { cam.unregisterAvailabilityCallback(cameraCallback) }
            cameraRegistered = false
        }
        val audio = audioManager
        val cb = audioCallbackObj
        if (audioRegistered && audio != null && cb != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("UNCHECKED_CAST")
            runCatching { audio.unregisterAudioRecordingCallback(cb as AudioManager.AudioRecordingCallback) }
            audioRegistered = false
        }
        audioCallbackObj = null
        initializedCameraIds.clear()
        busyCameraIds.clear()
        isMicActive = false
        activityManager.setPrivacyDots(PrivacyDotState())
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            activityManager.setPrivacyDots(PrivacyDotState())
        } else {
            publishDots()
        }
    }

    internal fun evaluateSensorState(cameraBusy: Boolean, micBusy: Boolean): PrivacyDotState {
        return if (!enabled) {
            PrivacyDotState()
        } else {
            PrivacyDotState(cameraActive = cameraBusy, micActive = micBusy)
        }
    }

    private fun publishDots() {
        activityManager.setPrivacyDots(
            evaluateSensorState(cameraBusy = busyCameraIds.isNotEmpty(), micBusy = isMicActive)
        )
    }
}
