package com.example.dynamicisland.ai.expansion

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

enum class MemoryCategory(val label: String) {
    PREFERENCE("Preference"),
    LANGUAGE("Language"),
    STYLE("Response Style"),
    NOTE("Saved Note"),
    COMMAND("Frequent Command"),
    ISLAND_CONFIG("Island Config"),
    SUMMARY("Summary")
}

data class AiMemoryEntry(
    val id: String,
    val category: MemoryCategory,
    val title: String,
    val content: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Feature 215 — Local-only user-approved AI Personal Memory manager.
 * Retrieves only relevant memories for a given prompt and never saves raw audio or camera frames.
 */
class PersonalMemoryManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _memories = MutableStateFlow(load())
    val memories: StateFlow<List<AiMemoryEntry>> = _memories.asStateFlow()

    fun addOrUpdate(category: MemoryCategory, title: String, content: String, existingId: String? = null) {
        val cleanTitle = title.trim().take(60)
        val cleanContent = content.trim().take(500)
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) return
        val entry = AiMemoryEntry(
            id = existingId ?: "mem_${System.nanoTime()}",
            category = category,
            title = cleanTitle.ifEmpty { category.label },
            content = cleanContent,
            updatedAtMs = System.currentTimeMillis()
        )
        _memories.update { list ->
            val idx = list.indexOfFirst { it.id == entry.id }
            val next = if (idx >= 0) list.toMutableList().apply { set(idx, entry) } else listOf(entry) + list
            persist(next)
            next
        }
    }

    fun delete(id: String) {
        _memories.update { list ->
            val next = list.filterNot { it.id == id }
            persist(next)
            next
        }
    }

    fun clearAll() {
        _memories.value = emptyList()
        persist(emptyList())
    }

    fun search(query: String): List<AiMemoryEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _memories.value
        return _memories.value.filter {
            it.title.lowercase().contains(q) ||
                it.content.lowercase().contains(q) ||
                it.category.label.lowercase().contains(q)
        }
    }

    /** Returns only top relevant memories matching prompt keywords instead of sending the full database. */
    fun relevantContextFor(prompt: String, maxItems: Int = 5): List<AiMemoryEntry> {
        val tokens = prompt.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
            .toSet()
        if (tokens.isEmpty()) return _memories.value.filter { it.category == MemoryCategory.PREFERENCE || it.category == MemoryCategory.LANGUAGE }.take(maxItems)
        return _memories.value
            .map { mem ->
                val haystack = "${mem.title} ${mem.content}".lowercase()
                val score = tokens.count { haystack.contains(it) } +
                    if (mem.category == MemoryCategory.LANGUAGE || mem.category == MemoryCategory.STYLE) 1 else 0
                mem to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<AiMemoryEntry, Int>> { it.second }.thenByDescending { it.first.updatedAtMs })
            .take(maxItems)
            .map { it.first }
    }

    fun formatContextPrompt(prompt: String): String {
        val items = relevantContextFor(prompt)
        if (items.isEmpty()) return ""
        return buildString {
            appendLine("User-approved memory context:")
            items.forEach { appendLine("- [${it.category.label}] ${it.title}: ${it.content}") }
        }.trim()
    }

    fun exportJson(): String {
        val arr = JSONArray()
        _memories.value.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("category", m.category.name)
                    .put("title", m.title)
                    .put("content", m.content)
                    .put("updatedAtMs", m.updatedAtMs)
            )
        }
        return JSONObject().put("schema", 1).put("memories", arr).toString(2)
    }

    fun importJson(raw: String): Result<Int> = runCatching {
        val arr = JSONObject(raw).getJSONArray("memories")
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cat = runCatching { MemoryCategory.valueOf(o.optString("category")) }.getOrDefault(MemoryCategory.NOTE)
                add(
                    AiMemoryEntry(
                        id = o.optString("id", "mem_${i}_${System.nanoTime()}"),
                        category = cat,
                        title = o.optString("title", cat.label).take(60),
                        content = o.optString("content").take(500),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                    )
                )
            }
        }
        _memories.value = parsed
        persist(parsed)
        parsed.size
    }

    private fun load(): List<AiMemoryEntry> {
        val raw = prefs?.getString(KEY_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONObject(raw).getJSONArray("memories")
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cat = runCatching { MemoryCategory.valueOf(o.optString("category")) }.getOrDefault(MemoryCategory.NOTE)
                    add(
                        AiMemoryEntry(
                            id = o.optString("id", "mem_$i"),
                            category = cat,
                            title = o.optString("title"),
                            content = o.optString("content"),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<AiMemoryEntry>) {
        prefs?.edit()?.putString(KEY_JSON, exportJsonOf(list))?.apply()
    }

    private fun exportJsonOf(list: List<AiMemoryEntry>): String {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("category", m.category.name)
                    .put("title", m.title)
                    .put("content", m.content)
                    .put("updatedAtMs", m.updatedAtMs)
            )
        }
        return JSONObject().put("schema", 1).put("memories", arr).toString()
    }

    companion object {
        private const val PREFS_NAME = "og_island_ai_memory"
        private const val KEY_JSON = "memories_json"
    }
}
