package com.example.dynamicisland.domain.model

import androidx.compose.runtime.Immutable

/**
 * Adaptive extended-pill layout modes (Phase 2).
 */
enum class ExtendedPanelPreset(val label: String, val subtitle: String) {
    AUTO("Auto Adaptive", "Sized dynamically by activity, content & font scale"),
    COMPACT_EXTENDED("Compact Panel", "Slimmer footprint for quick glances"),
    STANDARD("Standard", "Balanced 192dp Dynamic Island panel"),
    EXPANDED_PANEL("Expanded Panel", "Roomy panel with extra breathing room"),
    MULTI_ACTIVITY("Multi-Activity", "Extra height for switching & grouped items"),
    NOTIFICATION_FOCUSED("Notification Focus", "Optimized for long messages & replies"),
    MEDIA_FOCUSED("Media Focus", "Tuned for cover art, controls & lyrics")
}

/**
 * Context-aware activity priority ordering (Phase 5).
 */
enum class ActivityPriorityMode(val label: String) {
    BALANCED("Balanced"),
    CALLS_AND_ALERTS("Calls & Alerts"),
    MEDIA_FIRST("Media First")
}

/**
 * Smart notification grouping priority order (Phase 8).
 */
enum class NotificationGroupPriorityMode(val label: String) {
    URGENT_FIRST("Urgent First"),
    CONVERSATIONS_FIRST("Chats First"),
    RECENT_FIRST("Most Recent")
}

/**
 * Discrete haptic events synchronized to animation milestones (Phase 7).
 */
enum class HapticEvent {
    EXPAND,
    COLLAPSE,
    PAGE_SWITCH,
    NOTIFICATION_ARRIVAL,
    DISMISS,
    CONTROL_TAP,
    GESTURE_SUCCESS,
    ACTIVITY_TRANSITION
}

/**
 * Curated built-in icons assignable to any app or activity type (Phase 9).
 */
enum class BuiltInActivityIcon(val id: String, val label: String) {
    MUSIC("music", "Music"),
    CHAT("chat", "Chat"),
    CALL("call", "Call"),
    TIMER("timer", "Timer"),
    BOLT("bolt", "Bolt"),
    STAR("star", "Star"),
    ROCKET("rocket", "Rocket"),
    GAMEPAD("gamepad", "Game"),
    HEART("heart", "Heart"),
    HEADPHONES("headphones", "Audio"),
    NAVIGATION("nav", "Map"),
    SPARKLE("sparkle", "Sparkle");

    companion object {
        fun fromId(id: String?): BuiltInActivityIcon? =
            if (id.isNullOrBlank()) null else entries.firstOrNull { it.id == id }
    }
}

enum class ActivityHistoryStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    DISMISSED("Dismissed"),
    UPDATED("Updated")
}

@Immutable
data class ExtendedPillDimensions(
    val widthDp: Float,
    val heightDp: Float,
    val cornerRadiusDp: Float,
    val resolvedLayout: ExtendedPanelPreset
)

@Immutable
data class ActivityHistoryEntry(
    val id: String,
    val activityType: ActivityType,
    val packageName: String,
    val appName: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val status: ActivityHistoryStatus = ActivityHistoryStatus.COMPLETED
)

@Immutable
data class NotificationGroup(
    val groupKey: String,
    val packageName: String,
    val appName: String,
    val conversationTitle: String?,
    val notifications: List<IslandActivity.NotificationAlert>,
    val highestPriorityScore: Int,
    val latestTimestampMs: Long
) {
    val count: Int get() = notifications.size
    val latest: IslandActivity.NotificationAlert get() = notifications.first()
}

@Immutable
data class CustomIconAssignment(
    val targetKey: String,
    val builtInIconId: String? = null,
    val imageFileName: String? = null
) {
    val isEmpty: Boolean get() = builtInIconId.isNullOrBlank() && imageFileName.isNullOrBlank()
}
