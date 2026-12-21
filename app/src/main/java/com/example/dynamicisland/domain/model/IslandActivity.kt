package com.example.dynamicisland.domain.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.engine.SmartIntentKind

enum class ActivityType {
    CALL,
    SMART_DROP,
    LIVE_PROGRESS,
    TIMER,
    STOPWATCH,
    FLASHLIGHT,
    MEDIA,
    NOTIFICATION,
    RINGER,
    BLUETOOTH,
    BATTERY,
    VOLUME,
    DEVICE_STATUS,
    AI_ASSISTANT
}

enum class DeviceStatusKind(val label: String) {
    WIFI("Wi-Fi"),
    AIRPLANE("Airplane Mode"),
    DND("Do Not Disturb"),
    BATTERY_SAVER("Battery Saver"),
    ROTATION("Rotation"),
    USB("USB Connected"),
    APP_INSTALL("App Installed"),
    SCREEN_RECORDING("Screen Recording")
}

enum class ActivityPriority(val weight: Int) {
    CRITICAL(100),
    HIGH(80),
    MEDIUM_HIGH(70),
    MEDIUM(55),
    LOW(35),
    TRANSIENT(25)
}

enum class IslandDisplayState {
    IDLE,
    COMPACT,
    EXPANDED,
    DISMISSING,
    HIDDEN
}

enum class BluetoothCategory {
    HEADPHONES,
    SPEAKER,
    WATCH,
    CAR,
    GENERIC
}

enum class JourneyKind(val label: String) {
    DELIVERY("Delivery"),
    RIDE("Ride"),
    FLIGHT("Flight"),
    NAVIGATION("Navigation"),
    DOWNLOAD("Progress"),
    VOICE_RECORDING("Voice Recorder"),
    GENERIC("Live Update")
}

enum class NavigationDirection(val label: String) {
    STRAIGHT("Straight"),
    LEFT("Turn Left"),
    RIGHT("Turn Right"),
    SLIGHT_LEFT("Slight Left"),
    SLIGHT_RIGHT("Slight Right"),
    U_TURN("U-Turn"),
    ROUNDABOUT("Roundabout"),
    ARRIVE("Arrive")
}

enum class RingerModeState(val label: String) {
    SILENT("Silent"),
    VIBRATE("Vibrate"),
    RING("Ring")
}

data class PrivacyDotState(
    val cameraActive: Boolean = false,
    val micActive: Boolean = false
) {
    val anyActive: Boolean
        get() = cameraActive || micActive
}

data class NotificationHistoryEntry(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val otpCode: String? = null
)

data class NotificationActionItem(
    val title: String,
    val actionIndex: Int,
    val pendingIntent: PendingIntent? = null,
    val remoteInput: RemoteInput? = null,
    val isMarkAsRead: Boolean = false
)

data class PinnedDropItem(
    val id: String,
    val kind: SmartIntentKind,
    val label: String,
    val payload: String,
    val imageUri: String? = null,
    val pinnedAtMs: Long = System.currentTimeMillis()
)

sealed class IslandActivity {
    abstract val id: String
    abstract val type: ActivityType
    abstract val priority: ActivityPriority
    abstract val updatedAtMs: Long
    abstract val autoCollapseEligible: Boolean

    data class CallStatus(
        override val id: String = "call_active",
        val callerName: String,
        val callStateLabel: String,
        val startedAtElapsedMs: Long,
        val isOngoing: Boolean,
        val packageName: String? = null,
        val appIcon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val actions: List<NotificationActionItem> = emptyList(),
        val isSpeakerOn: Boolean = false,
        val isMuted: Boolean = false,
        override val priority: ActivityPriority = ActivityPriority.CRITICAL,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.CALL
    }

    /**
     * OriginOS Atomic / Origin Island smart drop, share, or clipboard intent card.
     */
    data class SmartDropActivity(
        override val id: String = "smart_drop_active",
        val kind: SmartIntentKind,
        val displayTitle: String,
        val primaryValue: String,
        val rawContent: String,
        val actions: List<SmartActionOption>,
        val imageUri: String? = null,
        val previewBitmap: Bitmap? = null,
        val sourceLabel: String = "Origin Drop",
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.SMART_DROP
    }

    /**
     * OriginOS / iOS Live Activity journey & progress tracker (delivery, ride, flight, navigation, downloads).
     */
    data class LiveProgressActivity(
        override val id: String,
        val journeyKind: JourneyKind,
        val title: String,
        val subtitle: String,
        val etaLabel: String,
        val progress: Float,
        val isIndeterminate: Boolean = false,
        val appName: String,
        val packageName: String,
        val appIcon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val actions: List<NotificationActionItem> = emptyList(),
        val navigationDirection: NavigationDirection? = null,
        val distanceLabel: String? = null,
        val isUpload: Boolean = false,
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.LIVE_PROGRESS
    }

    data class TimerActivity(
        override val id: String = "timer_primary",
        val label: String = "Timer",
        val totalDurationMs: Long,
        val remainingMs: Long,
        val isRunning: Boolean,
        val endElapsedMs: Long,
        val isFinished: Boolean = false,
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.TIMER
    }

    data class StopwatchActivity(
        override val id: String = "stopwatch_primary",
        val label: String = "Stopwatch",
        val elapsedMs: Long,
        val isRunning: Boolean,
        val startedAtElapsedMs: Long,
        val lapCount: Int = 0,
        val lastLapMs: Long = 0L,
        override val priority: ActivityPriority = ActivityPriority.MEDIUM_HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.STOPWATCH
    }

    enum class ShortVideoKind {
        NONE,
        INSTAGRAM_REELS,
        YOUTUBE_SHORTS
    }

    data class MediaQueueEntry(
        val queueId: Long,
        val title: String,
        val subtitle: String = ""
    )

    data class NotificationMessageEntry(
        val sender: String,
        val text: String,
        val timestampMs: Long = 0L
    )

    data class MediaPlayback(
        override val id: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val appName: String,
        val packageName: String,
        val isPlaying: Boolean,
        val durationMs: Long,
        val positionMs: Long,
        val artwork: Bitmap? = null,
        val appIcon: Bitmap? = null,
        val accentColorArgb: Int? = null,
        val audioOutputLabel: String? = null,
        val customActionLabel: String? = null,
        val customActionId: String? = null,
        val shuffleActionId: String? = null,
        val repeatActionId: String? = null,
        val isShuffleOn: Boolean = false,
        val repeatMode: Int = 0, // 0 = off, 1 = all, 2 = one
        val sleepTimerRemainingSec: Int = 0,
        val queueItems: List<MediaQueueEntry> = emptyList(),
        val lyricsLine: String? = null,
        val lyricsWordIndex: Int = -1,
        val lyricsWordProgress: Float = 0f,
        val lyricsNextLine: String? = null,
        val lyricsIsSynced: Boolean = false,
        val shortVideoKind: ShortVideoKind = ShortVideoKind.NONE,
        override val priority: ActivityPriority = ActivityPriority.MEDIUM,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.MEDIA
    }

    data class NotificationAlert(
        override val id: String,
        val notificationKey: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val timestampMs: Long,
        val appIcon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val actions: List<NotificationActionItem> = emptyList(),
        val isClearable: Boolean = true,
        val otpCode: String? = null,
        val groupKey: String? = null,
        val customAccentHex: String? = null,
        val priorityOffset: Int = 0,
        val conversationTitle: String? = null,
        val messages: List<NotificationMessageEntry> = emptyList(),
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.NOTIFICATION
    }

    data class BluetoothDeviceActivity(
        override val id: String,
        val deviceName: String,
        val category: BluetoothCategory,
        val isConnected: Boolean,
        val batteryPercent: Int? = null,
        override val priority: ActivityPriority = ActivityPriority.LOW,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.BLUETOOTH
    }

    data class BatteryStatus(
        override val id: String = "battery_status",
        val percentage: Int,
        val isCharging: Boolean,
        val isFull: Boolean,
        val isLow: Boolean,
        val sourceLabel: String,
        val chargingWatts: Float? = null,
        val currentMa: Int? = null,
        val voltageVolts: Float? = null,
        val temperatureC: Float? = null,
        val isBatterySaver: Boolean = false,
        override val priority: ActivityPriority = ActivityPriority.LOW,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.BATTERY
    }

    data class VolumeStatus(
        override val id: String = "volume_status",
        val streamLabel: String,
        val currentVolume: Int,
        val maxVolume: Int,
        val isMuted: Boolean,
        override val priority: ActivityPriority = ActivityPriority.TRANSIENT,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.VOLUME
    }

    data class RingerStatus(
        override val id: String = "ringer_status",
        val mode: RingerModeState,
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.RINGER
    }

    data class FlashlightStatus(
        override val id: String = "flashlight_status",
        val cameraId: String,
        val isOn: Boolean = true,
        override val priority: ActivityPriority = ActivityPriority.MEDIUM_HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.FLASHLIGHT
    }

    /**
     * Real OS hardware/system status indicator (Wi-Fi, Airplane Mode, DND, Battery Saver,
     * Auto-Rotate lock, USB connection, and API 35+ Screen Recording).
     */
    data class DeviceStatusActivity(
        override val id: String,
        val kind: DeviceStatusKind,
        val title: String,
        val subtitle: String,
        val isActive: Boolean,
        val isApiLimited: Boolean = false,
        override val priority: ActivityPriority = ActivityPriority.MEDIUM,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = true
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.DEVICE_STATUS
    }

    /**
     * Live Gemini AI voice assistant / automated task / Live Talking & Live Vision activity.
     */
    data class AiAssistantActivity(
        override val id: String = "gemini_ai_assistant",
        val statusLabel: String,
        val transcript: String = "",
        val replySummary: String = "",
        val executedTools: List<String> = emptyList(),
        val isListening: Boolean = false,
        val isThinking: Boolean = false,
        val isLiveSession: Boolean = false,
        val isMuted: Boolean = false,
        val isVisionActive: Boolean = false,
        val micLevel: Float = 0f,
        override val priority: ActivityPriority = ActivityPriority.HIGH,
        override val updatedAtMs: Long = System.currentTimeMillis(),
        override val autoCollapseEligible: Boolean = false
    ) : IslandActivity() {
        override val type: ActivityType = ActivityType.AI_ASSISTANT
    }
}

data class IslandUiState(
    val displayState: IslandDisplayState = IslandDisplayState.IDLE,
    val activities: List<IslandActivity> = emptyList(),
    val selectedActivityId: String? = null,
    val peekingNotificationId: String? = null,
    val showContextMenu: Boolean = false,
    val isDragTargetActive: Boolean = false,
    val isDragHovered: Boolean = false,
    val pinnedDrops: List<PinnedDropItem> = emptyList(),
    val privacyDots: PrivacyDotState = PrivacyDotState(),
    val isIdleHubOpen: Boolean = false,
    val autoCollapsePaused: Boolean = false,
    val autoCollapseRestartToken: Long = 0L,
    val pinnedActivityIds: Set<String> = emptySet()
) {
    /** All persisted items (live activities + notifications) for the extended pill. */
    val primaryActivity: IslandActivity?
        get() = activities.firstOrNull { it.id == selectedActivityId } ?: activities.firstOrNull()

    val secondaryActivity: IslandActivity?
        get() {
            val primary = primaryActivity ?: return null
            return activities.firstOrNull { it.id != primary.id }
        }

    /** Only unread/persisted NotificationAlert entries (excludes live activities). */
    val notificationCount: Int
        get() = activities.count { it.type == ActivityType.NOTIFICATION }

    /** Live ongoing/transient non-notification activities eligible to occupy the compact pill. */
    val liveActivities: List<IslandActivity>
        get() = activities.filter { it.type != ActivityType.NOTIFICATION }

    /**
     * Compact-pill primary slot rule:
     * 1) If a new notification is actively peeking (3s window), show it temporarily.
     * 2) Otherwise show ONLY live activities (never persistent notifications).
     * 3) Return null if no live activity and no active peek (counter mini pill stays visible).
     */
    val compactPrimaryActivity: IslandActivity?
        get() {
            val peekId = peekingNotificationId
            if (peekId != null) {
                val peeking = activities.firstOrNull {
                    it.id == peekId && it.type == ActivityType.NOTIFICATION
                }
                if (peeking != null) return peeking
            }
            val live = liveActivities
            return live.firstOrNull { it.id == selectedActivityId } ?: live.firstOrNull()
        }

    val compactSecondaryActivity: IslandActivity?
        get() = otherLiveMiniPillActivities.firstOrNull()

    /**
     * Detached mini pill rule:
     * - Never show the counter mini pill.
     * - Never show the main compact pill's active activity or originating app icon.
     * - Show ONLY other concurrent live activities from different apps, strictly capped at 4.
     */
    val otherLiveMiniPillActivities: List<IslandActivity>
        get() {
            val main = compactPrimaryActivity
            val mainId = main?.id
            val mainPkg = main?.originPackageName?.lowercase()?.takeIf { it.isNotBlank() }
            val seenPackages = mutableSetOf<String>()
            val out = mutableListOf<IslandActivity>()
            for (item in liveActivities) {
                if (item.id == mainId) continue
                val pkg = item.originPackageName?.lowercase()?.takeIf { it.isNotBlank() }
                if (pkg != null && mainPkg != null && pkg == mainPkg) continue
                if (pkg != null && !seenPackages.add(pkg)) continue
                out.add(item)
                if (out.size == 4) break
            }
            return out
        }

    val hasMultipleActivities: Boolean
        get() = activities.size > 1
}

val IslandActivity.originPackageName: String?
    get() = when (this) {
        is IslandActivity.MediaPlayback -> packageName
        is IslandActivity.NotificationAlert -> packageName
        is IslandActivity.LiveProgressActivity -> packageName
        is IslandActivity.CallStatus -> packageName
        else -> null
    }
