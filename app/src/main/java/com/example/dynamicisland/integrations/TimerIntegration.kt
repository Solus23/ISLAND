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

class TimerIntegration(
    private val activityManager: IslandActivityManager,
    private val scope: CoroutineScope,
    private val elapsedTimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var timerEnabled = true
    private var stopwatchEnabled = true

    private var timerJob: Job? = null
    private var stopwatchJob: Job? = null

    private var timerTotalMs: Long = 0L
    private var timerRemainingMs: Long = 0L
    private var timerEndElapsedMs: Long = 0L
    private var timerRunning: Boolean = false
    private var timerLabel: String = "Timer"

    private var stopwatchAccumulatedMs: Long = 0L
    private var stopwatchStartedAtMs: Long = 0L
    private var stopwatchRunning: Boolean = false
    private var stopwatchLapCount: Int = 0
    private var stopwatchLastLapMs: Long = 0L

    fun updatePreferences(timerEnabled: Boolean, stopwatchEnabled: Boolean) {
        this.timerEnabled = timerEnabled
        this.stopwatchEnabled = stopwatchEnabled
        if (!timerEnabled) {
            resetTimer()
        }
        if (!stopwatchEnabled) {
            resetStopwatch()
        }
    }

    fun startTimer(durationMs: Long, label: String = "Timer") {
        if (!timerEnabled || durationMs <= 0L) return
        val now = elapsedTimeProvider()
        timerTotalMs = durationMs
        timerRemainingMs = durationMs
        timerEndElapsedMs = now + durationMs
        timerLabel = label
        timerRunning = true
        publishTimerState(now)
        startTimerTicker()
    }

    fun pauseTimer() {
        if (!timerRunning) return
        val now = elapsedTimeProvider()
        timerRemainingMs = computeRemainingMs(timerEndElapsedMs, now)
        timerRunning = false
        timerJob?.cancel()
        publishTimerState(now)
    }

    fun resumeTimer() {
        if (!timerEnabled || timerRunning || timerRemainingMs <= 0L) return
        val now = elapsedTimeProvider()
        timerEndElapsedMs = now + timerRemainingMs
        timerRunning = true
        publishTimerState(now)
        startTimerTicker()
    }

    fun toggleTimer() {
        if (timerRunning) pauseTimer() else resumeTimer()
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerRunning = false
        timerTotalMs = 0L
        timerRemainingMs = 0L
        timerEndElapsedMs = 0L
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
        timerJob?.cancel()
        stopwatchJob?.cancel()
    }

    private fun startTimerTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && timerRunning) {
                val now = elapsedTimeProvider()
                val remaining = computeRemainingMs(timerEndElapsedMs, now)
                timerRemainingMs = remaining
                if (remaining <= 0L) {
                    timerRunning = false
                    publishTimerFinished()
                    break
                } else {
                    publishTimerState(now)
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

    private fun publishTimerState(nowElapsed: Long) {
        val remaining = if (timerRunning) {
            computeRemainingMs(timerEndElapsedMs, nowElapsed)
        } else {
            timerRemainingMs
        }
        activityManager.upsertActivity(
            IslandActivity.TimerActivity(
                label = timerLabel,
                totalDurationMs = timerTotalMs,
                remainingMs = remaining,
                isRunning = timerRunning,
                endElapsedMs = timerEndElapsedMs,
                isFinished = false,
                priority = ActivityPriority.HIGH
            )
        )
    }

    private fun publishTimerFinished() {
        activityManager.upsertActivity(
            IslandActivity.TimerActivity(
                label = "$timerLabel Done",
                totalDurationMs = timerTotalMs,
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
