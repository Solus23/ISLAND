package com.example.dynamicisland.ai.expansion

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

data class AiConversationRecord(
    val id: String,
    val title: String,
    val summary: String,
    val transcriptSnippet: String,
    val pinned: Boolean = false,
    val lastActiveMs: Long = System.currentTimeMillis()
)

/**
 * Feature 218 — Local persistent conversation continuity manager.
 * Restores context into a fresh Gemini session when a prior Live session has expired.
 */
class ConversationHistoryManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _conversations = MutableStateFlow(load())
    val conversations: StateFlow<List<AiConversationRecord>> = _conversations.asStateFlow()

    fun saveOrAppend(id: String?, prompt: String, reply: String, titleHint: String? = null): AiConversationRecord {
        val cleanPrompt = prompt.trim().take(240)
        val cleanReply = reply.trim().take(400)
        val existing = id?.let { target -> _conversations.value.firstOrNull { it.id == target } }
        val snippet = buildString {
            if (existing != null && existing.transcriptSnippet.isNotBlank()) {
                appendLine(existing.transcriptSnippet.takeLast(800))
            }
            appendLine("User: $cleanPrompt")
            append("Gemini: $cleanReply")
        }.trim()
        val record = AiConversationRecord(
            id = existing?.id ?: "conv_${System.nanoTime()}",
            title = (titleHint ?: existing?.title ?: cleanPrompt.take(40)).ifBlank { "Conversation" },
            summary = cleanReply.take(160),
            transcriptSnippet = snippet,
            pinned = existing?.pinned ?: false,
            lastActiveMs = System.currentTimeMillis()
        )
        _conversations.update { list ->
            val filtered = list.filterNot { it.id == record.id }
            val next = (listOf(record) + filtered)
                .sortedWith(compareByDescending<AiConversationRecord> { it.pinned }.thenByDescending { it.lastActiveMs })
                .take(MAX_RECORDS)
            persist(next)
            next
        }
        return record
    }

    fun togglePin(id: String) {
        _conversations.update { list ->
            val next = list.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
                .sortedWith(compareByDescending<AiConversationRecord> { it.pinned }.thenByDescending { it.lastActiveMs })
            persist(next)
            next
        }
    }

    fun delete(id: String) {
        _conversations.update { list ->
            val next = list.filterNot { it.id == id }
            persist(next)
            next
        }
    }

    fun search(query: String): List<AiConversationRecord> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _conversations.value
        return _conversations.value.filter {
            it.title.lowercase().contains(q) ||
                it.summary.lowercase().contains(q) ||
                it.transcriptSnippet.lowercase().contains(q)
        }
    }

    fun buildResumeContext(id: String): String {
        val rec = _conversations.value.firstOrNull { it.id == id } ?: return ""
        return "Resuming conversation '${rec.title}'. Prior context:\n${rec.transcriptSnippet.takeLast(900)}"
    }

    private fun load(): List<AiConversationRecord> {
        val raw = prefs?.getString(KEY_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AiConversationRecord(
                            id = o.optString("id"),
                            title = o.optString("title", "Conversation"),
                            summary = o.optString("summary"),
                            transcriptSnippet = o.optString("transcriptSnippet"),
                            pinned = o.optBoolean("pinned", false),
                            lastActiveMs = o.optLong("lastActiveMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<AiConversationRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("summary", r.summary)
                    .put("transcriptSnippet", r.transcriptSnippet)
                    .put("pinned", r.pinned)
                    .put("lastActiveMs", r.lastActiveMs)
            )
        }
        prefs?.edit()?.putString(KEY_JSON, arr.toString())?.apply()
    }

    companion object {
        private const val PREFS_NAME = "og_island_ai_conversations"
        private const val KEY_JSON = "conversations_json"
        private const val MAX_RECORDS = 40
    }
}
