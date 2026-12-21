package com.example.dynamicisland.engine

import com.example.dynamicisland.domain.model.ActivityPriorityMode
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.ExtendedPanelPreset
import com.example.dynamicisland.domain.model.ExtendedPillDimensions
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.JourneyKind
import kotlin.math.min

/**
 * Adaptive Extended-Pill Dimensions engine (Phase 2) + Context-Aware classification & priority (Phase 5).
 * Pure, deterministic calculations so Compose layout & WindowManager stay synchronized with zero flicker.
 */
object AdaptivePillSizer {

    const val MIN_HEIGHT_DP = 148f
    const val STANDARD_HEIGHT_DP = 192f
    const val MAX_HEIGHT_DP = 296f
    const val MIN_WIDTH_DP = 220f
    const val MAX_WIDTH_DP = 440f

    fun calculate(
        primary: IslandActivity?,
        allActivities: List<IslandActivity>,
        prefs: IslandPreferences,
        screenWidthDp: Float,
        fontScale: Float = 1.0f,
        isLandscape: Boolean = false,
        cutoutSafeMarginDp: Float = 0f,
        isDragMode: Boolean = false,
        idleHubOpen: Boolean = false,
        showHistoryPage: Boolean = false
    ): ExtendedPillDimensions {
        val safeScreenW = screenWidthDp.coerceAtLeast(240f)
        val effectiveMaxW = (safeScreenW - 16f - cutoutSafeMarginDp.coerceAtLeast(0f)).coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP)
        val widthFraction = (prefs.expandedWidthPercent.coerceIn(70f, 98f) / 100f)
        val baseWidth = (safeScreenW * widthFraction).coerceIn(MIN_WIDTH_DP.coerceAtMost(effectiveMaxW), effectiveMaxW)
        val clampedFont = fontScale.coerceIn(0.85f, 1.45f)
        val fontBump = ((clampedFont - 1.0f) * 38f).coerceIn(-6f, 24f)

        val resolvedPreset = resolveLayoutPreset(
            primary = primary,
            allActivities = allActivities,
            prefs = prefs,
            isDragMode = isDragMode,
            idleHubOpen = idleHubOpen,
            showHistoryPage = showHistoryPage
        )

        if (!prefs.adaptiveExpandedSizingEnabled && prefs.preferredPanelPreset == ExtendedPanelPreset.AUTO) {
            val stdHeight = if (isLandscape) STANDARD_HEIGHT_DP.coerceAtMost(184f) else STANDARD_HEIGHT_DP
            return ExtendedPillDimensions(
                widthDp = baseWidth,
                heightDp = stdHeight,
                cornerRadiusDp = prefs.expandedCornerRadiusDp.coerceIn(18f, 36f),
                resolvedLayout = ExtendedPanelPreset.STANDARD
            )
        }

        val (targetWidthScale, baseHeight) = when {
            showHistoryPage -> 0.99f to 248f
            isDragMode -> 0.96f to 164f
            idleHubOpen -> 0.98f to 198f
            resolvedPreset == ExtendedPanelPreset.COMPACT_EXTENDED -> 0.88f to 162f
            resolvedPreset == ExtendedPanelPreset.STANDARD -> 0.96f to STANDARD_HEIGHT_DP
            resolvedPreset == ExtendedPanelPreset.EXPANDED_PANEL -> 1.0f to 232f
            resolvedPreset == ExtendedPanelPreset.MULTI_ACTIVITY -> 1.0f to 224f
            resolvedPreset == ExtendedPanelPreset.NOTIFICATION_FOCUSED -> {
                val notif = primary as? IslandActivity.NotificationAlert
                val textLen = (notif?.text?.length ?: 0) + (notif?.messages?.sumOf { it.text.length } ?: 0)
                val extra = when {
                    textLen > 240 -> 46f
                    textLen > 120 -> 28f
                    textLen > 60 -> 14f
                    else -> 0f
                }
                val hasReplies = notif?.actions?.isNotEmpty() == true
                0.99f to (184f + extra + if (hasReplies) 14f else 0f)
            }
            resolvedPreset == ExtendedPanelPreset.MEDIA_FOCUSED -> {
                val media = primary as? IslandActivity.MediaPlayback
                val hasLyrics = prefs.showMediaLyrics && media?.isPlaying == true && !media.lyricsLine.isNullOrBlank()
                val hasScrubber = prefs.showMediaScrubber
                val base = 178f + (if (hasScrubber) 14f else 0f) + (if (hasLyrics) 22f else 0f)
                0.99f to base
            }
            else -> 0.96f to STANDARD_HEIGHT_DP
        }

        val maxLandscapeHeight = if (isLandscape) 208f else MAX_HEIGHT_DP
        val finalWidth = (baseWidth * targetWidthScale).coerceIn(MIN_WIDTH_DP.coerceAtMost(effectiveMaxW), effectiveMaxW)
        val finalHeight = (baseHeight + fontBump).coerceIn(MIN_HEIGHT_DP, maxLandscapeHeight)
        val cornerDp = prefs.expandedCornerRadiusDp.coerceIn(18f, min(36f, finalHeight / 4f))

        return ExtendedPillDimensions(
            widthDp = finalWidth,
            heightDp = finalHeight,
            cornerRadiusDp = cornerDp,
            resolvedLayout = resolvedPreset
        )
    }

    fun resolveLayoutPreset(
        primary: IslandActivity?,
        allActivities: List<IslandActivity>,
        prefs: IslandPreferences,
        isDragMode: Boolean = false,
        idleHubOpen: Boolean = false,
        showHistoryPage: Boolean = false
    ): ExtendedPanelPreset {
        if (showHistoryPage) return ExtendedPanelPreset.EXPANDED_PANEL
        if (prefs.preferredPanelPreset != ExtendedPanelPreset.AUTO) {
            return prefs.preferredPanelPreset
        }
        if (isDragMode || idleHubOpen || primary == null) return ExtendedPanelPreset.STANDARD
        if (!prefs.contextAwareEnabled) return ExtendedPanelPreset.STANDARD

        return when (primary) {
            is IslandActivity.MediaPlayback -> ExtendedPanelPreset.MEDIA_FOCUSED
            is IslandActivity.NotificationAlert -> {
                val longThread = primary.messages.size >= 2 || primary.text.length > 90
                if (longThread || allActivities.count { it is IslandActivity.NotificationAlert } > 1) {
                    ExtendedPanelPreset.NOTIFICATION_FOCUSED
                } else {
                    ExtendedPanelPreset.STANDARD
                }
            }
            is IslandActivity.CallStatus -> ExtendedPanelPreset.STANDARD
            is IslandActivity.TimerActivity,
            is IslandActivity.StopwatchActivity,
            is IslandActivity.RingerStatus,
            is IslandActivity.VolumeStatus,
            is IslandActivity.FlashlightStatus -> {
                if (allActivities.size >= 3) ExtendedPanelPreset.MULTI_ACTIVITY else ExtendedPanelPreset.COMPACT_EXTENDED
            }
            is IslandActivity.BatteryStatus,
            is IslandActivity.BluetoothDeviceActivity,
            is IslandActivity.DeviceStatusActivity -> ExtendedPanelPreset.COMPACT_EXTENDED
            is IslandActivity.LiveProgressActivity -> when (primary.journeyKind) {
                JourneyKind.NAVIGATION, JourneyKind.FLIGHT, JourneyKind.RIDE, JourneyKind.DELIVERY -> ExtendedPanelPreset.STANDARD
                else -> ExtendedPanelPreset.COMPACT_EXTENDED
            }
            is IslandActivity.SmartDropActivity -> ExtendedPanelPreset.STANDARD
            is IslandActivity.AiAssistantActivity -> ExtendedPanelPreset.EXPANDED_PANEL
        }
    }

    /**
     * Computes a context-aware sorting weight respecting [ActivityPriorityMode] without dropping lower-priority items.
     */
    fun effectivePriorityWeight(
        activity: IslandActivity,
        mode: ActivityPriorityMode
    ): Int {
        val base = activity.priority.weight + (if (activity is IslandActivity.NotificationAlert) activity.priorityOffset else 0)
        val bonus = when (mode) {
            ActivityPriorityMode.BALANCED -> 0
            ActivityPriorityMode.CALLS_AND_ALERTS -> when (activity.type) {
                ActivityType.CALL -> 40
                ActivityType.NOTIFICATION -> 20
                ActivityType.MEDIA -> -5
                else -> 0
            }
            ActivityPriorityMode.MEDIA_FIRST -> when (activity.type) {
                ActivityType.CALL -> 35
                ActivityType.MEDIA -> 25
                ActivityType.NOTIFICATION -> -5
                else -> 0
            }
        }
        return base + bonus
    }

    /**
     * Safe tight overlay window height accounting for top margin, adaptive pill height, and shadow falloff.
     */
    fun computeWindowHeightBudgetDp(
        prefs: IslandPreferences,
        adaptiveHeightDp: Float,
        screenHeightDp: Float
    ): Float {
        val topPad = prefs.topMarginDp.coerceIn(0f, 48f) + prefs.expandedTopOffsetDp.coerceIn(0f, 36f)
        val maxAllowed = (screenHeightDp * 0.56f).coerceAtLeast(248f)
        return (topPad + adaptiveHeightDp + 38f).coerceIn(220f, maxAllowed)
    }
}
