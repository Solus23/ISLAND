package com.example.dynamicisland

import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.domain.usecase.IslandStateEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityStateEngineAndManagerTest {

    @Test
    fun `state engine enforces valid transitions and blocks invalid ones`() {
        val engine = ActivityStateEngine()

        // Cannot expand from IDLE
        assertEquals(
            IslandDisplayState.IDLE,
            engine.transition(IslandDisplayState.IDLE, IslandStateEvent.ExpandRequested)
        )

        // Activity added moves IDLE -> COMPACT
        assertEquals(
            IslandDisplayState.COMPACT,
            engine.transition(IslandDisplayState.IDLE, IslandStateEvent.ActivityAdded)
        )

        // Expand from COMPACT -> EXPANDED
        assertEquals(
            IslandDisplayState.EXPANDED,
            engine.transition(IslandDisplayState.COMPACT, IslandStateEvent.ExpandRequested)
        )

        // Collapse from EXPANDED -> COMPACT
        assertEquals(
            IslandDisplayState.COMPACT,
            engine.transition(IslandDisplayState.EXPANDED, IslandStateEvent.CollapseRequested)
        )

        // Hidden suppresses activity addition transition
        assertEquals(
            IslandDisplayState.HIDDEN,
            engine.transition(IslandDisplayState.HIDDEN, IslandStateEvent.ActivityAdded)
        )

        // Dismiss completed with remaining activities returns to COMPACT
        assertEquals(
            IslandDisplayState.COMPACT,
            engine.transition(
                IslandDisplayState.DISMISSING,
                IslandStateEvent.DismissCompleted(hasRemainingActivities = true)
            )
        )
    }

    @Test
    fun `activity manager prioritizes critical call over media and battery`() {
        val manager = IslandActivityManager()

        val battery = IslandActivity.BatteryStatus(
            percentage = 82,
            isCharging = true,
            isFull = false,
            isLow = false,
            sourceLabel = "Fast AC",
            priority = ActivityPriority.LOW,
            updatedAtMs = 100L
        )
        val media = IslandActivity.MediaPlayback(
            id = "media_1",
            title = "Midnight",
            artist = "Artist",
            appName = "Music",
            packageName = "com.music",
            isPlaying = true,
            durationMs = 120_000L,
            positionMs = 10_000L,
            priority = ActivityPriority.MEDIUM_HIGH,
            updatedAtMs = 200L
        )
        val call = IslandActivity.CallStatus(
            callerName = "Alex",
            callStateLabel = "On Call",
            startedAtElapsedMs = 5000L,
            isOngoing = true,
            priority = ActivityPriority.CRITICAL,
            updatedAtMs = 300L
        )

        manager.upsertActivity(battery)
        manager.upsertActivity(media)
        manager.upsertActivity(call)

        val state = manager.uiState.value
        assertEquals(IslandDisplayState.COMPACT, state.displayState)
        assertEquals(3, state.activities.size)
        assertEquals(call.id, state.primaryActivity?.id)
        assertEquals(media.id, state.secondaryActivity?.id)
        assertTrue(state.hasMultipleActivities)
    }

    @Test
    fun `activity switching and dismissal update selection and return to idle when empty`() {
        val manager = IslandActivityManager()
        val first = IslandActivity.TimerActivity(
            id = "timer_1",
            totalDurationMs = 60_000L,
            remainingMs = 45_000L,
            isRunning = true,
            endElapsedMs = 50_000L,
            priority = ActivityPriority.HIGH,
            updatedAtMs = 100L
        )
        val second = IslandActivity.MediaPlayback(
            id = "media_1",
            title = "Track",
            artist = "Singer",
            appName = "Player",
            packageName = "com.player",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 20_000L,
            priority = ActivityPriority.MEDIUM,
            updatedAtMs = 200L
        )

        manager.upsertActivity(first)
        manager.upsertActivity(second)
        assertEquals("timer_1", manager.uiState.value.primaryActivity?.id)

        manager.switchActivity(1)
        assertEquals("media_1", manager.uiState.value.primaryActivity?.id)

        manager.dismissCurrentActivity()
        assertEquals(1, manager.uiState.value.activities.size)
        assertEquals("timer_1", manager.uiState.value.primaryActivity?.id)
        assertEquals(IslandDisplayState.COMPACT, manager.uiState.value.displayState)

        manager.dismissCurrentActivity()
        assertTrue(manager.uiState.value.activities.isEmpty())
        assertNull(manager.uiState.value.primaryActivity)
        assertEquals(IslandDisplayState.IDLE, manager.uiState.value.displayState)
        assertFalse(manager.uiState.value.hasMultipleActivities)
    }

    @Test
    fun `stale activity update is ignored`() {
        val manager = IslandActivityManager()
        val newer = IslandActivity.BatteryStatus(
            percentage = 90,
            isCharging = true,
            isFull = false,
            isLow = false,
            sourceLabel = "USB Power",
            updatedAtMs = 5000L
        )
        val stale = newer.copy(percentage = 50, updatedAtMs = 4000L)

        manager.upsertActivity(newer)
        manager.upsertActivity(stale)

        val current = manager.uiState.value.primaryActivity as IslandActivity.BatteryStatus
        assertEquals(90, current.percentage)
    }

    @Test
    fun `stacked activities start empty, cycle LTR and RTL with wrap, and keep selection across ticks`() {
        val manager = IslandActivityManager()
        assertTrue(manager.uiState.value.activities.isEmpty())
        assertEquals(IslandDisplayState.IDLE, manager.uiState.value.displayState)

        val call = IslandActivity.CallStatus(
            id = "call_1",
            callerName = "Sam",
            callStateLabel = "On Call",
            startedAtElapsedMs = 1000L,
            isOngoing = true,
            priority = ActivityPriority.CRITICAL,
            updatedAtMs = 100L
        )
        val timer = IslandActivity.TimerActivity(
            id = "timer_1",
            totalDurationMs = 60_000L,
            remainingMs = 45_000L,
            isRunning = true,
            endElapsedMs = 50_000L,
            priority = ActivityPriority.HIGH,
            updatedAtMs = 200L
        )
        val media = IslandActivity.MediaPlayback(
            id = "media_1",
            title = "Real Song",
            artist = "Artist",
            appName = "Music",
            packageName = "com.music",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 10_000L,
            priority = ActivityPriority.MEDIUM_HIGH,
            updatedAtMs = 300L
        )

        manager.upsertActivity(call)
        manager.upsertActivity(timer)
        manager.upsertActivity(media)
        assertEquals("call_1", manager.uiState.value.primaryActivity?.id)

        // RTL swipe (+1) advances through all 3 stacked activities and wraps
        manager.switchActivity(1)
        assertEquals("timer_1", manager.uiState.value.primaryActivity?.id)

        // Background tick on call (existing activity) must NOT snap selection back away from timer
        manager.upsertActivity(call.copy(updatedAtMs = 400L))
        assertEquals("timer_1", manager.uiState.value.primaryActivity?.id)

        manager.switchActivity(1)
        assertEquals("media_1", manager.uiState.value.primaryActivity?.id)
        manager.switchActivity(1)
        assertEquals("call_1", manager.uiState.value.primaryActivity?.id)

        // LTR swipe (-1) wraps backward cleanly
        manager.switchActivity(-1)
        assertEquals("media_1", manager.uiState.value.primaryActivity?.id)
    }
}
