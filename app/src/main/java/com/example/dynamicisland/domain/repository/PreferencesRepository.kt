package com.example.dynamicisland.domain.repository

import com.example.dynamicisland.domain.model.IslandPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val preferences: Flow<IslandPreferences>
    suspend fun updatePreferences(transform: (IslandPreferences) -> IslandPreferences)
    suspend fun resetPreferences()
}
