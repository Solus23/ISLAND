package com.example.dynamicisland.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.dynamicisland.domain.model.NotificationHistoryEntry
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

private val Context.historyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dynamic_island_history"
)

/**
 * Local-only ring-buffer repository storing up to 40 recent notification entries in DataStore.
 * Never persists app icons, bitmaps, or PendingIntents.
 */
class NotificationHistoryRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val _history = MutableStateFlow<List<NotificationHistoryEntry>>(emptyList())
    val history: StateFlow<List<NotificationHistoryEntry>> = _history.asStateFlow()

    init {
        scope.launch {
            context.historyDataStore.data.collectLatest { prefs ->
                val raw = prefs[KEY_HISTORY_JSON].orEmpty()
                _history.value = deserialize(raw)
            }
        }
    }

    suspend fun record(entry: NotificationHistoryEntry) {
        context.historyDataStore.edit { prefs ->
            val current = deserialize(prefs[KEY_HISTORY_JSON].orEmpty())
            val next = appendEntry(current, entry, MAX_HISTORY_ENTRIES)
            prefs[KEY_HISTORY_JSON] = serialize(next)
            _history.value = next
        }
    }

    suspend fun remove(id: String) {
        context.historyDataStore.edit { prefs ->
            val current = deserialize(prefs[KEY_HISTORY_JSON].orEmpty())
            val next = current.filterNot { it.id == id }
            prefs[KEY_HISTORY_JSON] = serialize(next)
            _history.value = next
        }
    }

    suspend fun clearAll() {
        context.historyDataStore.edit { prefs ->
            prefs[KEY_HISTORY_JSON] = "[]"
            _history.value = emptyList()
        }
    }

    companion object {
        const val MAX_HISTORY_ENTRIES = 40
        private const val DEDUPE_WINDOW_MS = 2_000L
        private val KEY_HISTORY_JSON = stringPreferencesKey("history_entries_json")

        fun appendEntry(
            existing: List<NotificationHistoryEntry>,
            newEntry: NotificationHistoryEntry,
            maxSize: Int = MAX_HISTORY_ENTRIES
        ): List<NotificationHistoryEntry> {
            val trimmedTitle = newEntry.title.trim()
            val trimmedText = newEntry.text.trim()
            if (trimmedTitle.isEmpty() && trimmedText.isEmpty()) return existing

            val normalized = newEntry.copy(title = trimmedTitle, text = trimmedText)
            val isRapidDuplicate = existing.any { prev ->
                prev.packageName == normalized.packageName &&
                    prev.title == normalized.title &&
                    prev.text == normalized.text &&
                    kotlin.math.abs(normalized.timestampMs - prev.timestampMs) <= DEDUPE_WINDOW_MS
            }
            if (isRapidDuplicate) return existing

            return (listOf(normalized) + existing.filterNot { it.id == normalized.id })
                .take(maxSize.coerceAtLeast(1))
        }

        fun serialize(entries: List<NotificationHistoryEntry>): String {
            val array = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("packageName", entry.packageName)
                    put("appName", entry.appName)
                    put("title", entry.title)
                    put("text", entry.text)
                    put("timestampMs", entry.timestampMs)
                    if (!entry.otpCode.isNullOrBlank()) {
                        put("otpCode", entry.otpCode)
                    }
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserialize(json: String): List<NotificationHistoryEntry> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val pkg = obj.optString("packageName")
                        val appName = obj.optString("appName").ifBlank { pkg }
                        val title = obj.optString("title")
                        val text = obj.optString("text")
                        val ts = obj.optLong("timestampMs", 0L)
                        val otp = obj.optString("otpCode").takeIf { it.isNotBlank() }
                        add(
                            NotificationHistoryEntry(
                                id = id,
                                packageName = pkg,
                                appName = appName,
                                title = title,
                                text = text,
                                timestampMs = ts,
                                otpCode = otp
                            )
                        )
                    }
                }.take(MAX_HISTORY_ENTRIES)
            }.getOrDefault(emptyList())
        }
    }
}
