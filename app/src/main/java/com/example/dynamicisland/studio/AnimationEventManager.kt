package com.example.dynamicisland.studio

import android.content.Context
import com.example.dynamicisland.domain.model.PerformanceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class QueuedAnimationPlayback(
    val ruleId: String,
    val effectId: String,
    val effectName: String,
    val eventType: IslandEventType,
    val priority: Int,
    val startDelayMs: Int,
    val effectiveDurationMs: Int,
    val intensity: Float,
    val scale: Float,
    val repeatMode: AnimationRepeatMode,
    val direction: AnimationDirection,
    val isReducedFallback: Boolean,
    val queuedAtMs: Long = System.currentTimeMillis()
)

/**
 * Centralized Animation Event Manager:
 * Android event → Event Manager → User-defined animation rules → Priority Queue → Renderer.
 * Handles deduplication, interruption/cancellation, priority ordering, reduced-motion fallback,
 * and persistence of user-authored rule combinations across app restarts.
 */
class AnimationEventManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _rules = MutableStateFlow(loadPersistedRules())
    val rules: StateFlow<List<AnimationRuleConfig>> = _rules.asStateFlow()

    private val _profiles = MutableStateFlow(AnimationCatalog.builtInProfiles)
    val profiles: StateFlow<List<IslandProfileConfig>> = _profiles.asStateFlow()

    private val _activeQueue = MutableStateFlow<List<QueuedAnimationPlayback>>(emptyList())
    val activeQueue: StateFlow<List<QueuedAnimationPlayback>> = _activeQueue.asStateFlow()

    private val _lastEventLog = MutableStateFlow<List<String>>(emptyList())
    val lastEventLog: StateFlow<List<String>> = _lastEventLog.asStateFlow()

    private var lastEventTimestamp: MutableMap<IslandEventType, Long> = mutableMapOf()

    /**
     * Dispatches an event through user rules, resolving priority, deduplicating bursts,
     * applying performance-mode & reduced-motion adaptation, and updating the active queue.
     */
    fun dispatchEvent(
        eventType: IslandEventType,
        profileId: String = "everyday",
        reducedMotion: Boolean = false,
        performanceMode: PerformanceMode = PerformanceMode.BALANCED,
        isManualPreview: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): List<QueuedAnimationPlayback> {
        if (!isManualPreview) {
            val prev = lastEventTimestamp[eventType] ?: 0L
            if (nowMs - prev < DEDUPE_WINDOW_MS) return emptyList()
            lastEventTimestamp[eventType] = nowMs
        }

        val matching = _rules.value
            .filter { it.enabled && it.eventType == eventType && (it.profileId == profileId || it.profileId == "everyday") }
            .sortedWith(compareByDescending<AnimationRuleConfig> { it.priority }.thenBy { it.playbackOrder })

        val effectiveRules = if (matching.isEmpty()) emptyList() else matching
        val maxConcurrent = when {
            reducedMotion -> 1
            performanceMode == PerformanceMode.BATTERY_SAVER -> 2
            performanceMode == PerformanceMode.BALANCED -> 4
            else -> 8
        }

        val built = effectiveRules.take(maxConcurrent).map { rule ->
            val def = AnimationCatalog.effectById(rule.effectId)
            val scaledDuration = if (reducedMotion) {
                180
            } else {
                (rule.durationMs / rule.speed.coerceIn(0.4f, 2.5f)).toInt().coerceIn(120, 4000)
            }
            val scaledIntensity = if (reducedMotion) {
                0.25f
            } else {
                (rule.intensity * performanceMode.particleScale).coerceIn(0f, 1f)
            }
            QueuedAnimationPlayback(
                ruleId = rule.id,
                effectId = rule.effectId,
                effectName = def?.name ?: rule.effectId,
                eventType = eventType,
                priority = rule.priority,
                startDelayMs = if (reducedMotion) 0 else rule.startDelayMs,
                effectiveDurationMs = scaledDuration,
                intensity = scaledIntensity,
                scale = if (reducedMotion) 1.0f else rule.scale,
                repeatMode = if (reducedMotion) AnimationRepeatMode.ONCE else rule.repeatMode,
                direction = rule.direction,
                isReducedFallback = reducedMotion,
                queuedAtMs = nowMs
            )
        }

        // Interrupt lower-priority active playback if a higher-priority event arrives.
        val incomingMaxPriority = built.maxOfOrNull { it.priority } ?: 0
        _activeQueue.update { current ->
            val retained = current.filter { it.priority > incomingMaxPriority }
            (built + retained)
                .distinctBy { it.effectId }
                .sortedByDescending { it.priority }
                .take(maxConcurrent)
        }

        val summary = if (built.isEmpty()) {
            "${eventType.label}: no active rules"
        } else {
            val tag = if (isManualPreview) "[Preview] " else ""
            "$tag${eventType.label} → ${built.joinToString(", ") { it.effectName }}"
        }
        _lastEventLog.update { (listOf(summary) + it).take(16) }
        return built
    }

    fun clearQueue() {
        _activeQueue.value = emptyList()
    }

    fun upsertRule(rule: AnimationRuleConfig) {
        _rules.update { list ->
            val idx = list.indexOfFirst { it.id == rule.id }
            val next = if (idx >= 0) list.toMutableList().apply { set(idx, rule) } else list + rule
            persistRules(next)
            next
        }
    }

    fun toggleEffectForEvent(
        effectId: String,
        eventType: IslandEventType,
        profileId: String = "everyday"
    ) {
        val current = _rules.value
        val existing = current.firstOrNull {
            it.effectId == effectId && it.eventType == eventType && it.profileId == profileId
        }
        val next = if (existing != null) {
            current.filterNot { it.id == existing.id }
        } else {
            val def = AnimationCatalog.effectById(effectId)
            val order = current.count { it.eventType == eventType && it.profileId == profileId }
            current + AnimationRuleConfig(
                id = "rule_${System.nanoTime()}",
                effectId = effectId,
                eventType = eventType,
                profileId = profileId,
                enabled = true,
                playbackOrder = order,
                priority = def?.defaultPriority ?: 50,
                durationMs = def?.defaultDurationMs ?: 650
            )
        }
        _rules.value = next
        persistRules(next)
    }

    fun moveRuleOrder(ruleId: String, delta: Int) {
        _rules.update { all ->
            val target = all.firstOrNull { it.id == ruleId } ?: return@update all
            val group = all
                .filter { it.eventType == target.eventType && it.profileId == target.profileId }
                .sortedBy { it.playbackOrder }
                .toMutableList()
            val idx = group.indexOfFirst { it.id == ruleId }
            val newIdx = (idx + delta).coerceIn(0, group.lastIndex)
            if (idx < 0 || idx == newIdx) return@update all
            val moved = group.removeAt(idx)
            group.add(newIdx, moved)
            val reindexed = group.mapIndexed { i, item -> item.copy(playbackOrder = i) }.associateBy { it.id }
            val next = all.map { reindexed[it.id] ?: it }
            persistRules(next)
            next
        }
    }

    fun duplicateRule(ruleId: String) {
        val source = _rules.value.firstOrNull { it.id == ruleId } ?: return
        upsertRule(
            source.copy(
                id = "rule_dup_${System.nanoTime()}",
                playbackOrder = source.playbackOrder + 1
            )
        )
    }

    fun removeRule(ruleId: String) {
        _rules.update { list ->
            val next = list.filterNot { it.id == ruleId }
            persistRules(next)
            next
        }
    }

    fun resetDefaults() {
        val defaults = AnimationCatalog.defaultRules()
        _rules.value = defaults
        persistRules(defaults)
    }

    fun exportJson(): String = AnimationCatalog.exportRulesJson(_rules.value)

    fun importJson(raw: String): Result<Int> {
        return AnimationCatalog.importRulesJson(raw).map { imported ->
            _rules.value = imported
            persistRules(imported)
            imported.size
        }
    }

    fun addCustomProfile(name: String, subtitle: String) {
        val clean = name.trim().take(28)
        if (clean.isEmpty()) return
        val id = "custom_${clean.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis() % 1000}"
        _profiles.update { list ->
            list + IslandProfileConfig(
                id = id,
                name = clean,
                subtitle = subtitle.ifBlank { "Custom profile" }.take(60),
                isBuiltIn = false
            )
        }
    }

    private fun loadPersistedRules(): List<AnimationRuleConfig> {
        val raw = prefs?.getString(KEY_RULES_JSON, null)
        if (raw.isNullOrBlank()) return AnimationCatalog.defaultRules()
        return AnimationCatalog.importRulesJson(raw).getOrElse { AnimationCatalog.defaultRules() }
    }

    private fun persistRules(list: List<AnimationRuleConfig>) {
        prefs?.edit()?.putString(KEY_RULES_JSON, AnimationCatalog.exportRulesJson(list))?.apply()
    }

    companion object {
        private const val PREFS_NAME = "og_island_animation_studio"
        private const val KEY_RULES_JSON = "animation_rules_json"
        private const val DEDUPE_WINDOW_MS = 350L
    }
}
