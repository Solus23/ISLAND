package com.example.dynamicisland.integrations

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager

class VolumeIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var registered = false
    private var enabled = true

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!enabled || intent == null) return
            if (intent.action == VOLUME_CHANGED_ACTION) {
                val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, AudioManager.STREAM_MUSIC)
                val newVal = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                val prevVal = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                if (newVal >= 0 && newVal != prevVal) {
                    publishStreamVolume(streamType, newVal)
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter(VOLUME_CHANGED_ACTION)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        registered = true
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
        activityManager.removeByType(ActivityType.VOLUME)
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            activityManager.removeByType(ActivityType.VOLUME)
        }
    }

    fun publishStreamVolume(streamType: Int, explicitVolume: Int? = null) {
        if (!enabled) return
        val maxVol = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val currentVol = (explicitVolume ?: audioManager.getStreamVolume(streamType)).coerceIn(0, maxVol)
        val label = when (streamType) {
            AudioManager.STREAM_MUSIC -> "Media"
            AudioManager.STREAM_RING -> "Ringtone"
            AudioManager.STREAM_VOICE_CALL -> "Call"
            AudioManager.STREAM_ALARM -> "Alarm"
            AudioManager.STREAM_NOTIFICATION -> "Alerts"
            else -> "Volume"
        }
        activityManager.upsertActivity(
            IslandActivity.VolumeStatus(
                streamLabel = label,
                currentVolume = currentVol,
                maxVolume = maxVol,
                isMuted = currentVol == 0,
                priority = ActivityPriority.TRANSIENT
            ),
            autoDismissAfterMs = 2400L
        )
    }

    companion object {
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
    }
}
