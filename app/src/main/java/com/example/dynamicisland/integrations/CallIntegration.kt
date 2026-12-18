package com.example.dynamicisland.integrations

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CallIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val scope: CoroutineScope
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private var enabled = false
    private var started = false
    private var callStartElapsedMs: Long = 0L
    private var activeCallerName: String = "Active Call"
    private var activePackage: String? = null
    private var activeContentIntent: PendingIntent? = null
    private var durationJob: Job? = null

    private var modeChangedListener: AudioManager.OnModeChangedListener? = null
    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyPhoneListener: PhoneStateListener? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (isEnabled) {
            start()
        } else {
            stop()
        }
    }

    fun start() {
        if (!enabled || started) return
        started = true
        registerAudioModeListener()
        registerTelephonyListenerIfPermitted()
    }

    fun stop() {
        started = false
        durationJob?.cancel()
        unregisterAudioModeListener()
        unregisterTelephonyListener()
        activityManager.removeByType(ActivityType.CALL)
    }

    fun onCallNotificationPosted(
        callerName: String,
        stateLabel: String,
        isOngoing: Boolean,
        packageName: String?,
        contentIntent: PendingIntent?
    ) {
        if (!enabled) return
        activeCallerName = callerName.ifBlank { "Active Call" }
        activePackage = packageName
        activeContentIntent = contentIntent
        if (callStartElapsedMs == 0L) {
            callStartElapsedMs = SystemClock.elapsedRealtime()
        }
        publishCallState(stateLabel, isOngoing)
        if (isOngoing) startDurationTicker(stateLabel) else durationJob?.cancel()
    }

    fun onCallNotificationRemoved() {
        if (audioManager.mode != AudioManager.MODE_IN_CALL &&
            audioManager.mode != AudioManager.MODE_IN_COMMUNICATION
        ) {
            clearCall()
        }
    }

    private fun registerAudioModeListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listener = AudioManager.OnModeChangedListener { mode ->
                handleAudioModeChange(mode)
            }
            modeChangedListener = listener
            audioManager.addOnModeChangedListener(context.mainExecutor, listener)
        }
    }

    private fun unregisterAudioModeListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            modeChangedListener?.let {
                runCatching { audioManager.removeOnModeChangedListener(it) }
            }
            modeChangedListener = null
        }
    }

    private fun registerTelephonyListenerIfPermitted() {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val tm = telephonyManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    handleTelephonyState(state)
                }
            }
            telephonyCallback = cb
            runCatching { tm.registerTelephonyCallback(context.mainExecutor, cb) }
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    handleTelephonyState(state)
                }
            }
            legacyPhoneListener = listener
            @Suppress("DEPRECATION")
            runCatching { tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE) }
        }
    }

    private fun unregisterTelephonyListener() {
        val tm = telephonyManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (telephonyCallback as? TelephonyCallback)?.let {
                runCatching { tm.unregisterTelephonyCallback(it) }
            }
            telephonyCallback = null
        } else {
            @Suppress("DEPRECATION")
            legacyPhoneListener?.let {
                runCatching { tm.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
            legacyPhoneListener = null
        }
    }

    private fun handleAudioModeChange(mode: Int) {
        if (!enabled) return
        when (mode) {
            AudioManager.MODE_RINGTONE -> {
                if (callStartElapsedMs == 0L) callStartElapsedMs = SystemClock.elapsedRealtime()
                publishCallState("Incoming Call", isOngoing = false)
            }
            AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION -> {
                if (callStartElapsedMs == 0L) callStartElapsedMs = SystemClock.elapsedRealtime()
                publishCallState("On Call", isOngoing = true)
                startDurationTicker("On Call")
            }
            AudioManager.MODE_NORMAL -> clearCall()
        }
    }

    private fun handleTelephonyState(state: Int) {
        if (!enabled) return
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                if (callStartElapsedMs == 0L) callStartElapsedMs = SystemClock.elapsedRealtime()
                publishCallState("Incoming Call", isOngoing = false)
            }
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                if (callStartElapsedMs == 0L) callStartElapsedMs = SystemClock.elapsedRealtime()
                publishCallState("In Call", isOngoing = true)
                startDurationTicker("In Call")
            }
            TelephonyManager.CALL_STATE_IDLE -> clearCall()
        }
    }

    private fun startDurationTicker(stateLabel: String) {
        durationJob?.cancel()
        durationJob = scope.launch {
            while (isActive && enabled) {
                publishCallState(stateLabel, isOngoing = true)
                delay(1000L)
            }
        }
    }

    private fun publishCallState(stateLabel: String, isOngoing: Boolean) {
        activityManager.upsertActivity(
            IslandActivity.CallStatus(
                callerName = activeCallerName,
                callStateLabel = stateLabel,
                startedAtElapsedMs = callStartElapsedMs,
                isOngoing = isOngoing,
                packageName = activePackage,
                contentIntent = activeContentIntent,
                priority = ActivityPriority.CRITICAL
            )
        )
    }

    private fun clearCall() {
        durationJob?.cancel()
        callStartElapsedMs = 0L
        activeCallerName = "Active Call"
        activePackage = null
        activeContentIntent = null
        activityManager.removeByType(ActivityType.CALL)
    }
}
