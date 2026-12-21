package com.example.dynamicisland.domain.usecase

import com.example.dynamicisland.domain.model.ActivityHistoryEntry
import com.example.dynamicisland.domain.model.ActivityHistoryStatus
import com.example.dynamicisland.domain.model.ActivityPriorityMode
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.HapticEvent
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.domain.model.originPackageName
import com.example.dynamicisland.engine.AdaptivePillSizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IslandActivityManager(
    private val stateEngine: ActivityStateEngine = ActivityStateEngine(),
    private val scope: CoroutineScope? = null,
    private val onHistoryStarted: ((ActivityHistoryEntry) -> Unit)? = null,
    private val onHistoryFinished: ((activityId: String, status: ActivityHistoryStatus) -> Unit)? = null,
    private val onHapticEvent: ((HapticEvent) -> Unit)? = null
) {
    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    @Volatile
    private var priorityMode: ActivityPriorityMode = ActivityPriorityMode.BALANCED

    fun setPriorityMode(mode: ActivityPriorityMode) {
        if (priorityMode == mode) return
        priorityMode = mode
        synchronized(lock) {
            val sorted = sortedActivitiesLocked()
            _uiState.update { it.copy(activities = sorted) }
        }
    }

    private val lock = Any()
    private val activeMap = linkedMapOf<String, IslandActivity>()
    private val pinnedIds = linkedSetOf<String>()
    private var transientJobs = mutableMapOf<String, Job>()
    private var autoCollapseJob: Job? = null
    private var notificationPeekJob: Job? = null
    @Volatile
    private var autoCollapsePaused: Boolean = false

    fun upsertActivity(
        activity: IslandActivity,
        autoDismissAfterMs: Long? = null,
        selectImmediately: Boolean = false,
        peekOnCompactMs: Long? = null
    ) {
        val shouldStartPeek = activity is IslandActivity.NotificationAlert &&
            peekOnCompactMs != null && peekOnCompactMs > 0L
        synchronized(lock) {
            val existing = activeMap[activity.id]
            if (existing != null && existing.updatedAtMs > activity.updatedAtMs) {
                return
            }
            activeMap[activity.id] = activity
            val sorted = sortedActivitiesLocked()
            val prev = _uiState.value
            val currentSelected = prev.selectedActivityId
            val resolvedSelected = when {
                selectImmediately -> activity.id
                currentSelected != null && sorted.any { it.id == currentSelected } &&
                    (prev.displayState == IslandDisplayState.EXPANDED || existing != null) -> currentSelected
                else -> sorted.firstOrNull()?.id
            }

            val nextDisplayState = stateEngine.transition(
                prev.displayState,
                IslandStateEvent.ActivityAdded
            )
            _uiState.value = prev.copy(
                displayState = nextDisplayState,
                activities = sorted,
                selectedActivityId = resolvedSelected,
                peekingNotificationId = if (shouldStartPeek) activity.id else prev.peekingNotificationId,
                showContextMenu = prev.showContextMenu && nextDisplayState == IslandDisplayState.EXPANDED,
                isIdleHubOpen = false
            )
            if (existing == null) {
                onHistoryStarted?.invoke(toHistoryEntry(activity))
                if (activity is IslandActivity.NotificationAlert) {
                    onHapticEvent?.invoke(HapticEvent.NOTIFICATION_ARRIVAL)
                } else {
                    onHapticEvent?.invoke(HapticEvent.ACTIVITY_TRANSITION)
                }
            }
        }

        if (shouldStartPeek) {
            scheduleNotificationPeek(activity.id, peekOnCompactMs!!)
        }

        if (autoDismissAfterMs != null && autoDismissAfterMs > 0L && !pinnedIds.contains(activity.id)) {
            scheduleTransientDismiss(activity.id, autoDismissAfterMs)
        } else {
            cancelTransientDismiss(activity.id)
        }
    }

    fun togglePinActivity(activityId: String) {
        val nowPinned: Boolean
        synchronized(lock) {
            if (!activeMap.containsKey(activityId)) return
            nowPinned = if (pinnedIds.contains(activityId)) {
                pinnedIds.remove(activityId)
                false
            } else {
                pinnedIds.add(activityId)
                true
            }
            val sorted = sortedActivitiesLocked()
            _uiState.update { state ->
                state.copy(
                    activities = sorted,
                    pinnedActivityIds = pinnedIds.toSet()
                )
            }
        }
        if (nowPinned) {
            cancelTransientDismiss(activityId)
        }
    }

    fun removeActivity(activityId: String) {
        cancelTransientDismiss(activityId)
        synchronized(lock) {
            pinnedIds.remove(activityId)
            val removed = activeMap.remove(activityId) ?: return
            onHistoryFinished?.invoke(removed.id, ActivityHistoryStatus.COMPLETED)
            val sorted = sortedActivitiesLocked()
            val prev = _uiState.value
            if (sorted.isEmpty()) {
                autoCollapseJob?.cancel()
                notificationPeekJob?.cancel()
                notificationPeekJob = null
                val nextState = stateEngine.transition(
                    prev.displayState,
                    IslandStateEvent.AllActivitiesCleared
                )
                _uiState.value = prev.copy(
                    displayState = nextState,
                    activities = emptyList(),
                    selectedActivityId = null,
                    peekingNotificationId = null,
                    showContextMenu = false,
                    pinnedActivityIds = emptySet()
                )
            } else {
                val clearedPeek = if (prev.peekingNotificationId == activityId) {
                    notificationPeekJob?.cancel()
                    notificationPeekJob = null
                    null
                } else {
                    prev.peekingNotificationId
                }
                val currentSelected = prev.selectedActivityId
                val nextSelected = if (currentSelected != null && sorted.any { it.id == currentSelected }) {
                    currentSelected
                } else {
                    sorted.first().id
                }
                _uiState.update { state ->
                    state.copy(
                        activities = sorted,
                        selectedActivityId = nextSelected,
                        peekingNotificationId = clearedPeek,
                        pinnedActivityIds = pinnedIds.toSet()
                    )
                }
            }
        }
    }

    fun removeByType(type: ActivityType) {
        val idsToRemove = synchronized(lock) {
            activeMap.values.filter { it.type == type }.map { it.id }
        }
        idsToRemove.forEach { removeActivity(it) }
    }

    fun expand(autoCollapseAfterSec: Int? = null) {
        synchronized(lock) {
            if (activeMap.isEmpty()) return
            val next = stateEngine.transition(_uiState.value.displayState, IslandStateEvent.ExpandRequested)
            _uiState.update {
                it.copy(
                    displayState = next,
                    showContextMenu = false,
                    isIdleHubOpen = false,
                    autoCollapsePaused = false,
                    autoCollapseRestartToken = it.autoCollapseRestartToken + 1L
                )
            }
        }
        autoCollapsePaused = false
        scheduleAutoCollapse(autoCollapseAfterSec)
    }

    fun collapse() {
        autoCollapseJob?.cancel()
        autoCollapsePaused = false
        synchronized(lock) {
            val next = stateEngine.transition(_uiState.value.displayState, IslandStateEvent.CollapseRequested)
            _uiState.update {
                it.copy(
                    displayState = next,
                    showContextMenu = false,
                    isIdleHubOpen = false,
                    autoCollapsePaused = false
                )
            }
        }
    }

    fun setIdleHubOpen(open: Boolean, autoCollapseAfterSec: Int? = null) {
        synchronized(lock) {
            if (open && activeMap.isNotEmpty()) return
            _uiState.update {
                it.copy(
                    isIdleHubOpen = open,
                    showContextMenu = false,
                    autoCollapsePaused = if (open) false else it.autoCollapsePaused,
                    autoCollapseRestartToken = if (open) it.autoCollapseRestartToken + 1L else it.autoCollapseRestartToken
                )
            }
        }
        if (open) {
            autoCollapsePaused = false
            scheduleAutoCollapse(autoCollapseAfterSec)
        } else {
            autoCollapseJob?.cancel()
            autoCollapsePaused = false
        }
    }

    fun toggleIdleHub(autoCollapseAfterSec: Int? = null) {
        setIdleHubOpen(!_uiState.value.isIdleHubOpen, autoCollapseAfterSec)
    }

    fun toggleExpanded(autoCollapseAfterSec: Int? = null) {
        val (current, hasActivities) = synchronized(lock) {
            _uiState.value.displayState to activeMap.isNotEmpty()
        }
        if (current == IslandDisplayState.EXPANDED) {
            collapse()
        } else if (hasActivities) {
            expand(autoCollapseAfterSec)
        }
    }

    fun switchActivity(direction: Int) {
        synchronized(lock) {
            val list = _uiState.value.activities
            if (list.size <= 1) return
            val currentId = _uiState.value.selectedActivityId ?: list.first().id
            val currentIndex = list.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            val nextIndex = ((currentIndex + direction) % list.size + list.size) % list.size
            _uiState.update {
                it.copy(
                    selectedActivityId = list[nextIndex].id,
                    showContextMenu = false
                )
            }
        }
    }

    fun selectActivity(activityId: String) {
        synchronized(lock) {
            if (activeMap.containsKey(activityId)) {
                _uiState.update { it.copy(selectedActivityId = activityId) }
            }
        }
    }

    /**
     * Returns all active notifications grouped by originating package name, newest first.
     */
    fun notificationsForPackage(packageName: String): List<IslandActivity.NotificationAlert> {
        synchronized(lock) {
            return activeMap.values
                .filterIsInstance<IslandActivity.NotificationAlert>()
                .filter { it.packageName == packageName }
                .sortedByDescending { it.updatedAtMs }
        }
    }

    /**
     * Cycles through active notifications belonging to the same app group without leaving the card.
     */
    fun cycleNotificationInGroup(packageName: String, direction: Int) {
        synchronized(lock) {
            val group = activeMap.values
                .filterIsInstance<IslandActivity.NotificationAlert>()
                .filter { it.packageName == packageName }
                .sortedByDescending { it.updatedAtMs }
            if (group.size <= 1) return
            val currentId = _uiState.value.selectedActivityId
            val currentIndex = group.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            val nextIndex = ((currentIndex + direction) % group.size + group.size) % group.size
            _uiState.update { it.copy(selectedActivityId = group[nextIndex].id) }
        }
    }

    fun dismissCurrentActivity() {
        val targetId = synchronized(lock) {
            val primary = _uiState.value.primaryActivity ?: return
            val dismissingState = stateEngine.transition(
                _uiState.value.displayState,
                IslandStateEvent.DismissStarted
            )
            _uiState.update { it.copy(displayState = dismissingState, showContextMenu = false) }
            primary.id
        }
        cancelTransientDismiss(targetId)
        synchronized(lock) {
            pinnedIds.remove(targetId)
            activeMap.remove(targetId)
            onHistoryFinished?.invoke(targetId, ActivityHistoryStatus.DISMISSED)
            onHapticEvent?.invoke(HapticEvent.DISMISS)
            val sorted = sortedActivitiesLocked()
            val prev = _uiState.value
            val finalState = stateEngine.transition(
                prev.displayState,
                IslandStateEvent.DismissCompleted(hasRemainingActivities = sorted.isNotEmpty())
            )
            val clearedPeek = if (prev.peekingNotificationId == targetId) {
                notificationPeekJob?.cancel()
                notificationPeekJob = null
                null
            } else {
                prev.peekingNotificationId
            }
            _uiState.value = prev.copy(
                displayState = finalState,
                activities = sorted,
                selectedActivityId = sorted.firstOrNull()?.id,
                peekingNotificationId = clearedPeek,
                showContextMenu = false,
                pinnedActivityIds = pinnedIds.toSet()
            )
        }
    }

    /**
     * Removes ONLY NotificationAlert items from the pill while preserving all live activities
     * (music, calls, timers, stopwatch, charging, navigation, downloads, Bluetooth, etc.).
     */
    fun clearNotificationsOnly(): Int {
        val removedIds: List<String>
        synchronized(lock) {
            removedIds = activeMap.values
                .filter { it.type == ActivityType.NOTIFICATION }
                .map { it.id }
            if (removedIds.isEmpty()) return 0
            removedIds.forEach {
                pinnedIds.remove(it)
                activeMap.remove(it)
            }
            val sorted = sortedActivitiesLocked()
            val prev = _uiState.value
            val prevSelected = prev.selectedActivityId
            val nextSelected = if (prevSelected != null && sorted.any { it.id == prevSelected }) {
                prevSelected
            } else {
                sorted.firstOrNull()?.id
            }
            val nextDisplayState = if (sorted.isEmpty()) {
                IslandDisplayState.COMPACT
            } else {
                prev.displayState
            }
            notificationPeekJob?.cancel()
            notificationPeekJob = null
            _uiState.value = prev.copy(
                displayState = nextDisplayState,
                activities = sorted,
                selectedActivityId = nextSelected,
                peekingNotificationId = null,
                showContextMenu = false,
                pinnedActivityIds = pinnedIds.toSet()
            )
        }
        removedIds.forEach { cancelTransientDismiss(it) }
        return removedIds.size
    }

    /**
     * Removes any stale MEDIA activities other than [keepId] so switching players
     * (e.g., Spotify -> YouTube / YT Music / Samsung Music) never leaves a ghost player card.
     */
    fun removeMediaExcept(keepId: String) {
        val staleIds: List<String>
        synchronized(lock) {
            staleIds = activeMap.values
                .filter { it.type == ActivityType.MEDIA && it.id != keepId }
                .map { it.id }
            if (staleIds.isEmpty()) return
            staleIds.forEach {
                pinnedIds.remove(it)
                activeMap.remove(it)
            }
            val sorted = sortedActivitiesLocked()
            val prev = _uiState.value
            val nextSelected = if (prev.selectedActivityId != null && sorted.any { it.id == prev.selectedActivityId }) {
                prev.selectedActivityId
            } else {
                sorted.firstOrNull()?.id
            }
            val nextDisplayState = if (sorted.isEmpty()) {
                IslandDisplayState.COMPACT
            } else {
                prev.displayState
            }
            _uiState.value = prev.copy(
                displayState = nextDisplayState,
                activities = sorted,
                selectedActivityId = nextSelected,
                pinnedActivityIds = pinnedIds.toSet()
            )
        }
        staleIds.forEach { cancelTransientDismiss(it) }
    }

    fun setAutoCollapsePaused(paused: Boolean) {
        autoCollapsePaused = paused
        if (paused) {
            autoCollapseJob?.cancel()
        }
        synchronized(lock) {
            if (_uiState.value.autoCollapsePaused != paused) {
                _uiState.update { it.copy(autoCollapsePaused = paused) }
            }
        }
    }

    fun restartAutoCollapse(autoCollapseAfterSec: Int?) {
        autoCollapsePaused = false
        synchronized(lock) {
            _uiState.update {
                it.copy(
                    autoCollapsePaused = false,
                    autoCollapseRestartToken = it.autoCollapseRestartToken + 1L
                )
            }
        }
        val state = _uiState.value
        val canSchedule = state.isIdleHubOpen ||
            (state.displayState == IslandDisplayState.EXPANDED && state.primaryActivity != null)
        if (canSchedule) {
            scheduleAutoCollapse(autoCollapseAfterSec)
        }
    }

    fun setContextMenuVisible(visible: Boolean) {
        synchronized(lock) {
            if (activeMap.isEmpty()) return
            val nextDisplay = if (visible) {
                stateEngine.transition(_uiState.value.displayState, IslandStateEvent.ExpandRequested)
            } else {
                _uiState.value.displayState
            }
            _uiState.update { it.copy(displayState = nextDisplay, showContextMenu = visible) }
        }
    }

    fun setDragTargetState(active: Boolean, hovered: Boolean) {
        synchronized(lock) {
            _uiState.update {
                it.copy(
                    isDragTargetActive = active,
                    isDragHovered = active && hovered
                )
            }
        }
    }

    fun setPinnedDrops(items: List<PinnedDropItem>) {
        synchronized(lock) {
            _uiState.update { it.copy(pinnedDrops = items.take(4)) }
        }
    }

    fun setPrivacyDots(dots: com.example.dynamicisland.domain.model.PrivacyDotState) {
        synchronized(lock) {
            if (_uiState.value.privacyDots == dots) return
            _uiState.update { it.copy(privacyDots = dots) }
        }
    }

    fun setHidden(hidden: Boolean) {
        synchronized(lock) {
            val hasActivities = activeMap.isNotEmpty()
            val next = if (hidden) {
                stateEngine.transition(_uiState.value.displayState, IslandStateEvent.HideRequested)
            } else {
                stateEngine.transition(
                    _uiState.value.displayState,
                    IslandStateEvent.ShowRequested(hasActivities)
                )
            }
            _uiState.update { it.copy(displayState = next, showContextMenu = false) }
        }
    }

    fun clearAll() {
        autoCollapseJob?.cancel()
        notificationPeekJob?.cancel()
        notificationPeekJob = null
        transientJobs.values.forEach { it.cancel() }
        transientJobs.clear()
        synchronized(lock) {
            activeMap.clear()
            pinnedIds.clear()
            val prev = _uiState.value
            val next = stateEngine.transition(
                prev.displayState,
                IslandStateEvent.AllActivitiesCleared
            )
            _uiState.value = prev.copy(
                displayState = next,
                activities = emptyList(),
                selectedActivityId = null,
                peekingNotificationId = null,
                showContextMenu = false,
                pinnedActivityIds = emptySet()
            )
        }
    }

    private fun sortedActivitiesLocked(): List<IslandActivity> {
        return activeMap.values.sortedWith(
            compareByDescending<IslandActivity> { pinnedIds.contains(it.id) }
                .thenByDescending { effectivePriorityWeight(it) }
                .thenByDescending { it.updatedAtMs }
        )
    }

    private fun effectivePriorityWeight(activity: IslandActivity): Int {
        return AdaptivePillSizer.effectivePriorityWeight(activity, priorityMode)
    }

    private fun toHistoryEntry(activity: IslandActivity): ActivityHistoryEntry {
        val (appName, title) = when (activity) {
            is IslandActivity.MediaPlayback -> activity.appName.ifBlank { "Media" } to activity.title.ifBlank { "Playing" }
            is IslandActivity.NotificationAlert -> activity.appName.ifBlank { "App" } to activity.title.ifBlank { "Notification" }
            is IslandActivity.CallStatus -> "Phone" to activity.callerName.ifBlank { "Call" }
            is IslandActivity.TimerActivity -> "Timer" to activity.label.ifBlank { "Timer" }
            is IslandActivity.StopwatchActivity -> "Stopwatch" to activity.label.ifBlank { "Stopwatch" }
            is IslandActivity.BatteryStatus -> "Battery" to "${activity.percentage}% • ${activity.sourceLabel}"
            is IslandActivity.BluetoothDeviceActivity -> "Bluetooth" to activity.deviceName
            is IslandActivity.VolumeStatus -> "Volume" to (if (activity.maxVolume > 0) "${(activity.currentVolume * 100) / activity.maxVolume}%" else "${activity.currentVolume}")
            is IslandActivity.RingerStatus -> "Ringer" to activity.mode.label
            is IslandActivity.FlashlightStatus -> "Flashlight" to if (activity.isOn) "Torch On" else "Torch Off"
            is IslandActivity.LiveProgressActivity -> activity.appName.ifBlank { activity.journeyKind.label } to activity.title
            is IslandActivity.SmartDropActivity -> activity.sourceLabel to activity.displayTitle
            is IslandActivity.DeviceStatusActivity -> "System" to activity.title
            is IslandActivity.AiAssistantActivity -> "Assistant" to activity.statusLabel.ifBlank { "Assistant" }
        }
        return ActivityHistoryEntry(
            id = activity.id,
            activityType = activity.type,
            packageName = activity.originPackageName.orEmpty(),
            appName = appName,
            title = title,
            startTimeMs = activity.updatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
            endTimeMs = null,
            status = ActivityHistoryStatus.ACTIVE
        )
    }

    private fun scheduleTransientDismiss(activityId: String, delayMs: Long) {
        val coroutineScope = scope ?: return
        transientJobs[activityId]?.cancel()
        transientJobs[activityId] = coroutineScope.launch {
            delay(delayMs)
            removeActivity(activityId)
        }
    }

    private fun cancelTransientDismiss(activityId: String) {
        transientJobs.remove(activityId)?.cancel()
    }

    private fun scheduleNotificationPeek(activityId: String, delayMs: Long) {
        val coroutineScope = scope ?: return
        notificationPeekJob?.cancel()
        notificationPeekJob = coroutineScope.launch {
            delay(delayMs)
            synchronized(lock) {
                if (_uiState.value.peekingNotificationId == activityId) {
                    _uiState.update { it.copy(peekingNotificationId = null) }
                }
            }
        }
    }

    private fun scheduleAutoCollapse(autoCollapseAfterSec: Int?) {
        autoCollapseJob?.cancel()
        val seconds = autoCollapseAfterSec ?: return
        if (seconds <= 0) return
        val coroutineScope = scope ?: return
        autoCollapseJob = coroutineScope.launch {
            delay(seconds * 1000L)
            if (autoCollapsePaused) return@launch
            val current = _uiState.value
            val primary = current.primaryActivity
            when {
                current.isIdleHubOpen && !current.showContextMenu -> {
                    setIdleHubOpen(false)
                }
                current.displayState == IslandDisplayState.EXPANDED &&
                    primary?.autoCollapseEligible == true &&
                    !current.showContextMenu -> {
                    collapse()
                }
            }
        }
    }

    companion object {
        const val NOTIFICATION_PEEK_DURATION_MS = 3_000L
    }
}
