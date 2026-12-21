package com.example.dynamicisland.engine

import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.NotificationGroup
import com.example.dynamicisland.domain.model.NotificationGroupPriorityMode

/**
 * Smart Notification Grouping engine (Phase 8).
 * Groups notifications by package + conversation/group key, deduplicates identical entries,
 * and orders groups according to the selected priority mode.
 */
object NotificationGroupEngine {

    fun group(
        activities: List<IslandActivity>,
        priorityMode: NotificationGroupPriorityMode = NotificationGroupPriorityMode.URGENT_FIRST
    ): List<NotificationGroup> {
        val alerts = activities
            .filterIsInstance<IslandActivity.NotificationAlert>()
            .distinctBy { it.id }

        if (alerts.isEmpty()) return emptyList()

        val bucketed = alerts.groupBy { alert ->
            val convo = alert.conversationTitle?.trim()?.takeIf { it.isNotBlank() }
            val grp = alert.groupKey?.trim()?.takeIf { it.isNotBlank() }
            when {
                convo != null -> "${alert.packageName}::chat::$convo"
                grp != null -> "${alert.packageName}::grp::$grp"
                else -> "${alert.packageName}::app"
            }
        }

        return bucketed.map { (key, list) ->
            val sorted = list.sortedByDescending { it.timestampMs }
            val latest = sorted.first()
            val priorityScore = sorted.maxOf { computeNotificationScore(it, priorityMode) }
            NotificationGroup(
                groupKey = key,
                packageName = latest.packageName,
                appName = latest.appName,
                conversationTitle = latest.conversationTitle?.takeIf { it.isNotBlank() },
                notifications = sorted,
                highestPriorityScore = priorityScore,
                latestTimestampMs = latest.timestampMs
            )
        }.sortedWith(
            compareByDescending<NotificationGroup> { it.highestPriorityScore }
                .thenByDescending { it.latestTimestampMs }
        )
    }

    fun computeNotificationScore(
        alert: IslandActivity.NotificationAlert,
        mode: NotificationGroupPriorityMode
    ): Int {
        val isUrgent = alert.otpCode != null ||
            alert.title.contains("call", ignoreCase = true) ||
            alert.title.contains("urgent", ignoreCase = true) ||
            alert.title.contains("security", ignoreCase = true)
        val isConversation = !alert.conversationTitle.isNullOrBlank() || alert.messages.isNotEmpty()
        val base = alert.priority.weight + alert.priorityOffset
        return when (mode) {
            NotificationGroupPriorityMode.URGENT_FIRST -> when {
                isUrgent -> base + 40
                isConversation -> base + 20
                else -> base
            }
            NotificationGroupPriorityMode.CONVERSATIONS_FIRST -> when {
                isConversation -> base + 40
                isUrgent -> base + 25
                else -> base
            }
            NotificationGroupPriorityMode.RECENT_FIRST -> alert.priorityOffset
        }
    }
}
