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

/**
 * Curated multi-color Aurora underglow presets shown beneath the compact pill during music playback.
 */
enum class AuroraPalettePreset(
    val label: String,
    val hexColors: List<String>
) {
    CLASSIC_APPLE("Apple Classic", listOf("#4CC9F0", "#3B82F6", "#8B5CF6", "#EC4899", "#FB923C")),
    NORTHERN_MINT("Northern Mint", listOf("#34D399", "#2DD4BF", "#38BDF8", "#6366F1")),
    SUNSET_PULSE("Sunset Pulse", listOf("#FACC15", "#FB923C", "#F43F5E", "#A855F7")),
    ELECTRIC_CYBER("Cyber Neon", listOf("#00F5FF", "#3B82F6", "#D946EF", "#F43F5E")),
    SAKURA_NEON("Sakura Glow", listOf("#F9A8D4", "#F472B6", "#C084FC", "#818CF8")),
    OCEAN_ABYSS("Ocean Deep", listOf("#06B6D4", "#0284C7", "#2563EB", "#4F46E5")),
    GOLDEN_EMBER("Golden Ember", listOf("#FEF08A", "#FBBF24", "#F97316", "#EF4444")),
    CUSTOM("Custom", listOf("#4CC9F0", "#8B5CF6", "#EC4899"))
}

object AuroraColorCodec {
    const val MIN_STOPS = 2
    const val MAX_STOPS = 6

    private val hexRegex = Regex("^#?[0-9A-Fa-f]{6}$")

    fun normalizeHex(raw: String): String? {
        val trimmed = raw.trim()
        if (!hexRegex.matches(trimmed)) return null
        return "#" + trimmed.removePrefix("#").uppercase()
    }

    fun encodeHexList(colors: List<String>): String {
        val normalized = colors.mapNotNull(::normalizeHex).take(MAX_STOPS)
        val arr = org.json.JSONArray()
        normalized.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeHexList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    normalizeHex(arr.optString(i))?.let { add(it) }
                    if (size >= MAX_STOPS) break
                }
            }
        }.getOrDefault(emptyList())
    }

    fun resolveHexList(
        preset: AuroraPalettePreset,
        customColorsJson: String?
    ): List<String> {
        if (preset == AuroraPalettePreset.CUSTOM) {
            val parsed = decodeHexList(customColorsJson)
            if (parsed.size >= MIN_STOPS) return parsed
        }
        return preset.hexColors
    }
}

