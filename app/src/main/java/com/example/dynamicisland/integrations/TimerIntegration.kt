package com.example.dynamicisland.integrations

import android.os.SystemClock
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Manages multiple concurrent app-owned countdown timers plus one stopwatch with lap recording.
 * Zero-argument timer methods operate on the most recently updated timer for backward compatibility.
 */
class TimerIntegration(
    private val activityManager: IslandActivityManager,
    private val scope: CoroutineScope,
    private val elapsedTimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private data class TimerSlot(
        val id: String,
        val label: String,
        val totalMs: Long,
        var remainingMs: Long,
        var endElapsedMs: Long,
        var isRunning: Boolean,
        var isFinished: Boolean = false,
        var job: Job? = null
    )

    private var timerEnabled = true
    private var stopwatchEnabled = true

    private val timers = linkedMapOf<String, TimerSlot>()
    private var timerCounter = 0
    private var stopwatchJob: Job? = null

    private var stopwatchAccumulatedMs: Long = 0L
    private var stopwatchStartedAtMs: Long = 0L
    private var stopwatchRunning: Boolean = false
    private var stopwatchLapCount: Int = 0
    private var stopwatchLastLapMs: Long = 0L

    val activeTimerCount: Int
        get() = timers.size

    fun updatePreferences(timerEnabled: Boolean, stopwatchEnabled: Boolean) {
        this.timerEnabled = timerEnabled
        this.stopwatchEnabled = stopwatchEnabled
        if (!timerEnabled) {
            resetAllTimers()
        }
        if (!stopwatchEnabled) {
            resetStopwatch()
        }
    }

    fun startTimer(durationMs: Long, label: String = "Timer", timerId: String? = null): String? {
        if (!timerEnabled || durationMs <= 0L) return null
        val id = timerId ?: run {
            if (timers.isEmpty()) "timer_primary" else "timer_${++timerCounter}"
        }
        timers[id]?.job?.cancel()
        val now = elapsedTimeProvider()
        val slot = TimerSlot(
            id = id,
            label = label,
            totalMs = durationMs,
            remainingMs = durationMs,
            endElapsedMs = now + durationMs,
            isRunning = true
        )
        timers[id] = slot
        publishTimerState(slot, now)
        startTimerTicker(slot)
        return id
    }

    fun pauseTimer(timerId: String? = null) {
        val slot = resolveSlot(timerId) ?: return
        if (!slot.isRunning) return
        val now = elapsedTimeProvider()
        slot.remainingMs = computeRemainingMs(slot.endElapsedMs, now)
        slot.isRunning = false
        slot.job?.cancel()
        publishTimerState(slot, now)
    }

    fun resumeTimer(timerId: String? = null) {
        if (!timerEnabled) return
        val slot = resolveSlot(timerId) ?: return
        if (slot.isRunning || slot.remainingMs <= 0L) return
        val now = elapsedTimeProvider()
        slot.endElapsedMs = now + slot.remainingMs
        slot.isRunning = true
        slot.isFinished = false
        publishTimerState(slot, now)
        startTimerTicker(slot)
    }

    fun toggleTimer(timerId: String? = null) {
        val slot = resolveSlot(timerId) ?: return
        if (slot.isRunning) pauseTimer(slot.id) else resumeTimer(slot.id)
    }

    fun resetTimer(timerId: String? = null) {
        val targetId = timerId ?: resolveSlot(null)?.id
        if (targetId == null) {
            resetAllTimers()
            return
        }
        val slot = timers.remove(targetId)
        slot?.job?.cancel()
        activityManager.removeActivity(targetId)
    }

    fun resetAllTimers() {
        timers.values.forEach { it.job?.cancel() }
        timers.clear()
        activityManager.removeByType(ActivityType.TIMER)
    }

    fun startStopwatch() {
        if (!stopwatchEnabled) return
        val now = elapsedTimeProvider()
        stopwatchAccumulatedMs = 0L
        stopwatchStartedAtMs = now
        stopwatchLapCount = 0
        stopwatchLastLapMs = 0L
        stopwatchRunning = true
        publishStopwatchState(now)
        startStopwatchTicker()
    }

    fun pauseStopwatch() {
        if (!stopwatchRunning) return
        val now = elapsedTimeProvider()
        stopwatchAccumulatedMs = computeStopwatchElapsedMs(stopwatchAccumulatedMs, stopwatchStartedAtMs, now)
        stopwatchRunning = false
        stopwatchJob?.cancel()
        publishStopwatchState(now)
    }

    fun resumeStopwatch() {
        if (!stopwatchEnabled || stopwatchRunning) return
        val now = elapsedTimeProvider()
        stopwatchStartedAtMs = now
        stopwatchRunning = true
        publishStopwatchState(now)
        startStopwatchTicker()
    }

    fun toggleStopwatch() {
        if (stopwatchRunning) pauseStopwatch() else resumeStopwatch()
    }

    fun lapStopwatch() {
        if (!stopwatchEnabled) return
        val now = elapsedTimeProvider()
        val elapsed = if (stopwatchRunning) {
            computeStopwatchElapsedMs(stopwatchAccumulatedMs, stopwatchStartedAtMs, now)
        } else {
            stopwatchAccumulatedMs
        }
        stopwatchLapCount += 1
        stopwatchLastLapMs = elapsed
        publishStopwatchState(now)
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchRunning = false
        stopwatchAccumulatedMs = 0L
        stopwatchStartedAtMs = 0L
        stopwatchLapCount = 0
        stopwatchLastLapMs = 0L
        activityManager.removeByType(ActivityType.STOPWATCH)
    }

    fun stopAll() {
        timers.values.forEach { it.job?.cancel() }
        stopwatchJob?.cancel()
    }

    private fun resolveSlot(timerId: String?): TimerSlot? {
        if (timerId != null) return timers[timerId]
        val selected = activityManager.uiState.value.selectedActivityId
        if (selected != null && timers.containsKey(selected)) return timers[selected]
        return timers.values.firstOrNull()
    }

    private fun startTimerTicker(slot: TimerSlot) {
        slot.job?.cancel()
        slot.job = scope.launch {
            while (isActive && slot.isRunning) {
                val now = elapsedTimeProvider()
                val remaining = computeRemainingMs(slot.endElapsedMs, now)
                slot.remainingMs = remaining
                if (remaining <= 0L) {
                    slot.isRunning = false
                    slot.isFinished = true
                    publishTimerFinished(slot)
                    break
                } else {
                    publishTimerState(slot, now)
                }
                delay(250L)
            }
        }
    }

    private fun startStopwatchTicker() {
        stopwatchJob?.cancel()
        stopwatchJob = scope.launch {
            while (isActive && stopwatchRunning) {
                publishStopwatchState(elapsedTimeProvider())
                delay(150L)
            }
        }
    }

    private fun publishTimerState(slot: TimerSlot, nowElapsed: Long) {
        val remaining = if (slot.isRunning) {
            computeRemainingMs(slot.endElapsedMs, nowElapsed)
        } else {
            slot.remainingMs
        }
        activityManager.upsertActivity(
            IslandActivity.TimerActivity(
                id = slot.id,
                label = slot.label,
                totalDurationMs = slot.totalMs,
                remainingMs = remaining,
                isRunning = slot.isRunning,
                endElapsedMs = slot.endElapsedMs,
                isFinished = false,
                priority = ActivityPriority.HIGH
            )
        )
    }

    private fun publishTimerFinished(slot: TimerSlot) {
        activityManager.upsertActivity(
            IslandActivity.TimerActivity(
                id = slot.id,
                label = "${slot.label} Done",
                totalDurationMs = slot.totalMs,
                remainingMs = 0L,
                isRunning = false,
                endElapsedMs = 0L,
                isFinished = true,
                priority = ActivityPriority.CRITICAL
            ),
            autoDismissAfterMs = 6000L
        )
    }

    private fun publishStopwatchState(nowElapsed: Long) {
        val elapsed = if (stopwatchRunning) {
            computeStopwatchElapsedMs(stopwatchAccumulatedMs, stopwatchStartedAtMs, nowElapsed)
        } else {
            stopwatchAccumulatedMs
        }
        activityManager.upsertActivity(
            IslandActivity.StopwatchActivity(
                label = "Stopwatch",
                elapsedMs = elapsed,
                isRunning = stopwatchRunning,
                startedAtElapsedMs = stopwatchStartedAtMs,
                lapCount = stopwatchLapCount,
                lastLapMs = stopwatchLastLapMs,
                priority = ActivityPriority.MEDIUM_HIGH
            )
        )
    }

    companion object {
        fun computeRemainingMs(endElapsedMs: Long, currentElapsedMs: Long): Long {
            return (endElapsedMs - currentElapsedMs).coerceAtLeast(0L)
        }

        fun computeStopwatchElapsedMs(
            accumulatedMs: Long,
            startedAtElapsedMs: Long,
            currentElapsedMs: Long
        ): Long {
            return (accumulatedMs + (currentElapsedMs - startedAtElapsedMs).coerceAtLeast(0L))
        }
    }
}
