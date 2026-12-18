package com.example.dynamicisland.domain.usecase

import com.example.dynamicisland.domain.model.IslandDisplayState

sealed interface IslandStateEvent {
    data object ActivityAdded : IslandStateEvent
    data object AllActivitiesCleared : IslandStateEvent
    data object ExpandRequested : IslandStateEvent
    data object CollapseRequested : IslandStateEvent
    data object DismissStarted : IslandStateEvent
    data class DismissCompleted(val hasRemainingActivities: Boolean) : IslandStateEvent
    data object HideRequested : IslandStateEvent
    data class ShowRequested(val hasActivities: Boolean) : IslandStateEvent
}

class ActivityStateEngine {

    fun transition(
        current: IslandDisplayState,
        event: IslandStateEvent
    ): IslandDisplayState {
        return when (event) {
            IslandStateEvent.HideRequested -> IslandDisplayState.HIDDEN

            is IslandStateEvent.ShowRequested -> {
                if (current == IslandDisplayState.HIDDEN) {
                    if (event.hasActivities) IslandDisplayState.COMPACT else IslandDisplayState.IDLE
                } else {
                    current
                }
            }

            IslandStateEvent.ActivityAdded -> when (current) {
                IslandDisplayState.IDLE,
                IslandDisplayState.DISMISSING -> IslandDisplayState.COMPACT
                IslandDisplayState.COMPACT -> IslandDisplayState.COMPACT
                IslandDisplayState.EXPANDED -> IslandDisplayState.EXPANDED
                IslandDisplayState.HIDDEN -> IslandDisplayState.HIDDEN
            }

            IslandStateEvent.AllActivitiesCleared -> when (current) {
                IslandDisplayState.HIDDEN -> IslandDisplayState.HIDDEN
                else -> IslandDisplayState.IDLE
            }

            IslandStateEvent.ExpandRequested -> when (current) {
                IslandDisplayState.COMPACT,
                IslandDisplayState.EXPANDED -> IslandDisplayState.EXPANDED
                IslandDisplayState.IDLE,
                IslandDisplayState.DISMISSING,
                IslandDisplayState.HIDDEN -> current
            }

            IslandStateEvent.CollapseRequested -> when (current) {
                IslandDisplayState.EXPANDED,
                IslandDisplayState.COMPACT -> IslandDisplayState.COMPACT
                IslandDisplayState.IDLE,
                IslandDisplayState.DISMISSING,
                IslandDisplayState.HIDDEN -> current
            }

            IslandStateEvent.DismissStarted -> when (current) {
                IslandDisplayState.COMPACT,
                IslandDisplayState.EXPANDED -> IslandDisplayState.DISMISSING
                IslandDisplayState.IDLE,
                IslandDisplayState.DISMISSING,
                IslandDisplayState.HIDDEN -> current
            }

            is IslandStateEvent.DismissCompleted -> when (current) {
                IslandDisplayState.DISMISSING,
                IslandDisplayState.COMPACT,
                IslandDisplayState.EXPANDED -> {
                    if (event.hasRemainingActivities) IslandDisplayState.COMPACT
                    else IslandDisplayState.IDLE
                }
                IslandDisplayState.IDLE,
                IslandDisplayState.HIDDEN -> current
            }
        }
    }
}
