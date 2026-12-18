package com.example.dynamicisland.domain.usecase

import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandUiState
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
    private val scope: CoroutineScope? = null
) {
    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    private val lock = Any()
    private val activeMap = linkedMapOf<String, IslandActivity>()
    private var transientJobs = mutableMapOf<String, Job>()
    private var autoCollapseJob: Job? = null

    fun upsertActivity(
        activity: IslandActivity,
        autoDismissAfterMs: Long? = null
    ) {
        synchronized(lock) {
            val existing = activeMap[activity.id]
            if (existing != null && existing.updatedAtMs > activity.updatedAtMs) {
                return
            }
            activeMap[activity.id] = activity
            val sorted = sortedActivitiesLocked()
            val currentSelected = _uiState.value.selectedActivityId
            val resolvedSelected = when {
                currentSelected != null && sorted.any { it.id == currentSelected } &&
                    _uiState.value.displayState == IslandDisplayState.EXPANDED -> currentSelected
                else -> sorted.firstOrNull()?.id
            }

            val nextDisplayState = stateEngine.transition(
                _uiState.value.displayState,
                IslandStateEvent.ActivityAdded
            )
            _uiState.value = IslandUiState(
                displayState = nextDisplayState,
                activities = sorted,
                selectedActivityId = resolvedSelected,
                showContextMenu = _uiState.value.showContextMenu && nextDisplayState == IslandDisplayState.EXPANDED
            )
        }

        if (autoDismissAfterMs != null && autoDismissAfterMs > 0L) {
            scheduleTransientDismiss(activity.id, autoDismissAfterMs)
        } else {
            cancelTransientDismiss(activity.id)
        }
    }

    fun removeActivity(activityId: String) {
        cancelTransientDismiss(activityId)
        synchronized(lock) {
            if (activeMap.remove(activityId) == null) return
            val sorted = sortedActivitiesLocked()
            if (sorted.isEmpty()) {
                autoCollapseJob?.cancel()
                val nextState = stateEngine.transition(
                    _uiState.value.displayState,
                    IslandStateEvent.AllActivitiesCleared
                )
                _uiState.value = IslandUiState(
                    displayState = nextState,
                    activities = emptyList(),
                    selectedActivityId = null,
                    showContextMenu = false
                )
            } else {
                val currentSelected = _uiState.value.selectedActivityId
                val nextSelected = if (currentSelected != null && sorted.any { it.id == currentSelected }) {
                    currentSelected
                } else {
                    sorted.first().id
                }
                _uiState.update { state ->
                    state.copy(
                        activities = sorted,
                        selectedActivityId = nextSelected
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
                    showContextMenu = false
                )
            }
        }
        scheduleAutoCollapse(autoCollapseAfterSec)
    }

    fun collapse() {
        autoCollapseJob?.cancel()
        synchronized(lock) {
            val next = stateEngine.transition(_uiState.value.displayState, IslandStateEvent.CollapseRequested)
            _uiState.update {
                it.copy(
                    displayState = next,
                    showContextMenu = false
                )
            }
        }
    }

    fun toggleExpanded(autoCollapseAfterSec: Int? = null) {
        val current = _uiState.value.displayState
        if (current == IslandDisplayState.EXPANDED) {
            collapse()
        } else if (current == IslandDisplayState.COMPACT) {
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
            activeMap.remove(targetId)
            val sorted = sortedActivitiesLocked()
            val finalState = stateEngine.transition(
                _uiState.value.displayState,
                IslandStateEvent.DismissCompleted(hasRemainingActivities = sorted.isNotEmpty())
            )
            _uiState.value = IslandUiState(
                displayState = finalState,
                activities = sorted,
                selectedActivityId = sorted.firstOrNull()?.id,
                showContextMenu = false
            )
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
        transientJobs.values.forEach { it.cancel() }
        transientJobs.clear()
        synchronized(lock) {
            activeMap.clear()
            val next = stateEngine.transition(
                _uiState.value.displayState,
                IslandStateEvent.AllActivitiesCleared
            )
            _uiState.value = IslandUiState(displayState = next)
        }
    }

    private fun sortedActivitiesLocked(): List<IslandActivity> {
        return activeMap.values.sortedWith(
            compareByDescending<IslandActivity> { it.priority.weight }
                .thenByDescending { it.updatedAtMs }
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

    private fun scheduleAutoCollapse(autoCollapseAfterSec: Int?) {
        autoCollapseJob?.cancel()
        val seconds = autoCollapseAfterSec ?: return
        if (seconds <= 0) return
        val coroutineScope = scope ?: return
        autoCollapseJob = coroutineScope.launch {
            delay(seconds * 1000L)
            val current = _uiState.value
            val primary = current.primaryActivity
            if (current.displayState == IslandDisplayState.EXPANDED &&
                (primary?.autoCollapseEligible == true || !current.showContextMenu)
            ) {
                collapse()
            }
        }
    }
}
