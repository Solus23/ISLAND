package com.example.dynamicisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.dynamicisland.domain.model.ActivityHistoryEntry
import com.example.dynamicisland.domain.model.ActivityHistoryStatus
import com.example.dynamicisland.domain.model.ActivityType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Context.activityHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_island_activity_history"
)

/**
 * Smart Activity History repository (Phase 6).
 *
 * Local-only ring buffer persisted in DataStore. Never stores sensitive notification bodies,
 * bitmaps, or PendingIntents. Clearing history never terminates active live activities.
 */
class ActivityHistoryRepository(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val _entries = MutableStateFlow<List<ActivityHistoryEntry>>(emptyList())
    val entries: StateFlow<List<ActivityHistoryEntry>> = _entries.asStateFlow()

    @Volatile
    private var enabled: Boolean = true
    @Volatile
    private var retentionDays: Int = 7
    @Volatile
    private var maxItems: Int = 80

    init {
        scope.launch {
            context.activityHistoryDataStore.data.collectLatest { prefs ->
                _entries.value = prune(
                    entries = deserialize(prefs[KEY_ENTRIES_JSON].orEmpty()),
                    retentionDays = retentionDays,
                    maxItems = maxItems
                )
            }
        }
    }

    fun updatePolicy(enabled: Boolean, retentionDays: Int, maxItems: Int) {
        this.enabled = enabled
        this.retentionDays = retentionDays.coerceIn(1, 30)
        this.maxItems = maxItems.coerceIn(20, 200)
    }

    fun recordAsync(entry: ActivityHistoryEntry) {
        if (!enabled) return
        scope.launch { record(entry) }
    }

    fun markFinishedAsync(activityId: String, status: ActivityHistoryStatus, endTimeMs: Long = System.currentTimeMillis()) {
        if (!enabled) return
        scope.launch {
            context.activityHistoryDataStore.edit { prefs ->
                val current = deserialize(prefs[KEY_ENTRIES_JSON].orEmpty())
                val next = finishEntry(current, activityId, status, endTimeMs, retentionDays, maxItems)
                prefs[KEY_ENTRIES_JSON] = serialize(next)
                _entries.value = next
            }
        }
    }

    suspend fun record(entry: ActivityHistoryEntry) {
        if (!enabled) return
        context.activityHistoryDataStore.edit { prefs ->
            val current = deserialize(prefs[KEY_ENTRIES_JSON].orEmpty())
            val next = upsertEntry(current, entry, retentionDays, maxItems)
            prefs[KEY_ENTRIES_JSON] = serialize(next)
            _entries.value = next
        }
    }

    suspend fun remove(id: String) {
        context.activityHistoryDataStore.edit { prefs ->
            val current = deserialize(prefs[KEY_ENTRIES_JSON].orEmpty())
            val next = current.filterNot { it.id == id }
            prefs[KEY_ENTRIES_JSON] = serialize(next)
            _entries.value = next
        }
    }

    suspend fun clearAll() {
        context.activityHistoryDataStore.edit { prefs ->
            prefs[KEY_ENTRIES_JSON] = "[]"
            _entries.value = emptyList()
        }
    }

    companion object {
        private val KEY_ENTRIES_JSON = stringPreferencesKey("smart_activity_history_json")
        private const val DEDUPE_WINDOW_MS = 4_000L

        fun upsertEntry(
            existing: List<ActivityHistoryEntry>,
            incoming: ActivityHistoryEntry,
            retentionDays: Int = 7,
            maxItems: Int = 80,
            nowMs: Long = System.currentTimeMillis()
        ): List<ActivityHistoryEntry> {
            val cleanTitle = incoming.title.trim().take(80)
            if (cleanTitle.isEmpty()) return existing
            val normalized = incoming.copy(title = cleanTitle)

            // Deduplicate rapid repeated updates for the same activity/title
            val dup = existing.firstOrNull { prev ->
                prev.id == normalized.id &&
                    prev.title == normalized.title &&
                    prev.status == normalized.status &&
                    kotlin.math.abs((normalized.endTimeMs ?: normalized.startTimeMs) - (prev.endTimeMs ?: prev.startTimeMs)) < DEDUPE_WINDOW_MS
            }
            if (dup != null) return existing

            val withoutPrev = existing.filterNot { it.id == normalized.id }
            return prune(listOf(normalized) + withoutPrev, retentionDays, maxItems, nowMs)
        }

        fun finishEntry(
            existing: List<ActivityHistoryEntry>,
            activityId: String,
            status: ActivityHistoryStatus,
            endTimeMs: Long,
            retentionDays: Int = 7,
            maxItems: Int = 80
        ): List<ActivityHistoryEntry> {
            val updated = existing.map { entry ->
                if (entry.id == activityId && entry.endTimeMs == null) {
                    entry.copy(endTimeMs = endTimeMs, status = status)
                } else {
                    entry
                }
            }
            return prune(updated, retentionDays, maxItems, endTimeMs)
        }

        fun prune(
            entries: List<ActivityHistoryEntry>,
            retentionDays: Int,
            maxItems: Int,
            nowMs: Long = System.currentTimeMillis()
        ): List<ActivityHistoryEntry> {
            val cutoffMs = nowMs - (retentionDays.coerceIn(1, 30) * 86_400_000L)
            return entries
                .filter { (it.endTimeMs ?: it.startTimeMs) >= cutoffMs || it.startTimeMs <= 0L }
                .sortedByDescending { it.endTimeMs ?: it.startTimeMs }
                .take(maxItems.coerceIn(1, 200))
        }

        fun serialize(entries: List<ActivityHistoryEntry>): String {
            val array = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("type", entry.activityType.name)
                    put("packageName", entry.packageName)
                    put("appName", entry.appName)
                    put("title", entry.title)
                    put("startTimeMs", entry.startTimeMs)
                    if (entry.endTimeMs != null) put("endTimeMs", entry.endTimeMs)
                    put("status", entry.status.name)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserialize(json: String): List<ActivityHistoryEntry> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val type = runCatching { ActivityType.valueOf(obj.optString("type")) }.getOrNull()
                            ?: ActivityType.NOTIFICATION
                        val status = runCatching { ActivityHistoryStatus.valueOf(obj.optString("status")) }.getOrNull()
                            ?: ActivityHistoryStatus.COMPLETED
                        val end = if (obj.has("endTimeMs")) obj.optLong("endTimeMs") else null
                        add(
                            ActivityHistoryEntry(
                                id = id,
                                activityType = type,
                                packageName = obj.optString("packageName"),
                                appName = obj.optString("appName").ifBlank { obj.optString("packageName") },
                                title = obj.optString("title"),
                                startTimeMs = obj.optLong("startTimeMs", 0L),
                                endTimeMs = end,
                                status = status
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
