package com.example.dynamicisland.ai.expansion

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SpecialistAgentRole(
    val label: String,
    val description: String,
    val systemHint: String
) {
    GENERAL("General Assistant", "Everyday answers & quick reasoning", "Be concise, clear, and helpful."),
    RESEARCH("Research", "Structured facts, comparisons & summaries", "Give crisp bulleted findings and flag uncertainty."),
    DEVICE_INFO("Device Info", "Battery, audio, network & Android status", "Report only real OS-exposed device state."),
    ISLAND_CONTROL("Island Control", "Timers, profiles, theme & Animation Studio", "Use approved OG Island tools; ask before big changes."),
    TRANSLATION("Translation", "Live Hindi/English/Bengali & multilingual translation", "Translate accurately while preserving tone."),
    PRODUCTIVITY("Productivity", "Timers, alarms, reminders & quick math", "Execute concrete scheduling or calculation tasks."),
    VISUAL("Visual Understanding", "Camera, object & screen content Q&A", "Describe visible elements concisely and honestly.")
}

data class AgentTaskLog(
    val timestampMs: Long = System.currentTimeMillis(),
    val role: SpecialistAgentRole,
    val prompt: String,
    val status: String
)

/**
 * Feature 217 — Modular single-session Multi-Agent Orchestrator.
 * Routes each prompt to a logical specialist role and reuses the single existing Gemini session.
 */
class AgentOrchestrator {

    private val _selectedRole = MutableStateFlow<SpecialistAgentRole?>(null) // null = Auto
    val selectedRole: StateFlow<SpecialistAgentRole?> = _selectedRole.asStateFlow()

    private val _activeRole = MutableStateFlow(SpecialistAgentRole.GENERAL)
    val activeRole: StateFlow<SpecialistAgentRole> = _activeRole.asStateFlow()

    private val _history = MutableStateFlow<List<AgentTaskLog>>(emptyList())
    val history: StateFlow<List<AgentTaskLog>> = _history.asStateFlow()

    fun setManualRole(role: SpecialistAgentRole?) {
        _selectedRole.value = role
        if (role != null) _activeRole.value = role
    }

    fun route(prompt: String): SpecialistAgentRole {
        _selectedRole.value?.let { manual ->
            _activeRole.value = manual
            record(manual, prompt, "Manual route")
            return manual
        }
        val p = prompt.lowercase()
        val chosen = when {
            p.containsAny("translate", "hindi", "bengali", "spanish", "interpret", "meaning in") ->
                SpecialistAgentRole.TRANSLATION
            p.containsAny("timer", "alarm", "stopwatch", "remind", "schedule", "calculate", "math") ->
                SpecialistAgentRole.PRODUCTIVITY
            p.containsAny("island", "profile", "animation", "studio", "cursor", "theme", "flashlight", "volume", "dnd") ->
                SpecialistAgentRole.ISLAND_CONTROL
            p.containsAny("battery", "wifi", "bluetooth", "charging", "device", "storage", "ram") ->
                SpecialistAgentRole.DEVICE_INFO
            p.containsAny("look", "camera", "screen", "photo", "image", "diagram", "what is this") ->
                SpecialistAgentRole.VISUAL
            p.containsAny("research", "compare", "summarize", "explain", "difference between", "why does") ->
                SpecialistAgentRole.RESEARCH
            else -> SpecialistAgentRole.GENERAL
        }
        _activeRole.value = chosen
        record(chosen, prompt, "Auto-routed")
        return chosen
    }

    fun buildRoutedPrompt(
        prompt: String,
        memoryContext: String = "",
        resumeContext: String = ""
    ): Pair<SpecialistAgentRole, String> {
        val role = route(prompt)
        val composed = buildString {
            appendLine("[Role: ${role.label} — ${role.systemHint}]")
            if (memoryContext.isNotBlank()) appendLine(memoryContext)
            if (resumeContext.isNotBlank()) appendLine(resumeContext)
            append("User request: ")
            append(prompt.trim())
        }
        return role to composed
    }

    private fun record(role: SpecialistAgentRole, prompt: String, status: String) {
        _history.update { list ->
            (listOf(AgentTaskLog(role = role, prompt = prompt.take(80), status = status)) + list).take(20)
        }
    }

    private fun String.containsAny(vararg words: String): Boolean =
        words.any { word ->
            Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(this)
        }
}
