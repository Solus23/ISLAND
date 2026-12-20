package com.example.dynamicisland.cursor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages persisted custom cursor themes, active theme state, natural-language cursor
 * customization proposals (for Gemini confirmation), and real Android Accessibility gesture dispatch.
 */
class CursorDesignManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themes = MutableStateFlow(loadThemes())
    val themes: StateFlow<List<CursorThemeConfig>> = _themes.asStateFlow()

    private val _activeTheme = MutableStateFlow(_themes.value.firstOrNull() ?: CursorCatalog.starterThemes.first())
    val activeTheme: StateFlow<CursorThemeConfig> = _activeTheme.asStateFlow()

    fun selectTheme(theme: CursorThemeConfig) {
        _activeTheme.value = theme
    }

    fun updateActive(transform: (CursorThemeConfig) -> CursorThemeConfig) {
        val next = transform(_activeTheme.value)
        _activeTheme.value = next
        _themes.update { list ->
            val idx = list.indexOfFirst { it.id == next.id }
            val updated = if (idx >= 0) list.toMutableList().apply { set(idx, next) } else list + next
            persistThemes(updated)
            updated
        }
    }

    fun toggleEffect(code: Int) {
        updateActive { theme ->
            val nextSet = theme.enabledEffects.toMutableSet()
            if (code in 251..260) {
                nextSet.removeAll { it in 251..260 }
                nextSet.add(code)
                theme.copy(appearanceCode = code, enabledEffects = nextSet)
            } else {
                if (!nextSet.add(code)) nextSet.remove(code)
                theme.copy(enabledEffects = nextSet)
            }
        }
    }

    fun saveAsNewTheme(name: String): CursorThemeConfig {
        val clean = name.trim().ifBlank { "Custom Cursor" }.take(28)
        val created = _activeTheme.value.copy(id = "custom_${System.nanoTime()}", name = clean)
        _activeTheme.value = created
        _themes.update { list ->
            val next = list + created
            persistThemes(next)
            next
        }
        return created
    }

    fun duplicateActive() {
        val src = _activeTheme.value
        saveAsNewTheme("${src.name} Copy")
    }

    fun deleteTheme(id: String) {
        _themes.update { list ->
            val remaining = list.filterNot { it.id == id }.ifEmpty { CursorCatalog.starterThemes }
            persistThemes(remaining)
            if (_activeTheme.value.id == id) {
                _activeTheme.value = remaining.first()
            }
            remaining
        }
    }

    fun resetDefaults() {
        val starters = CursorCatalog.starterThemes
        _themes.value = starters
        _activeTheme.value = starters.first()
        persistThemes(starters)
    }

    fun exportActiveJson(): String = CursorCatalog.exportThemeJson(_activeTheme.value)

    /**
     * Parses simple natural-language cursor requests from Gemini into a candidate theme
     * that can be previewed and explicitly confirmed before saving.
     */
    fun proposeFromNaturalLanguage(prompt: String, base: CursorThemeConfig = _activeTheme.value): CursorThemeConfig {
        val p = prompt.lowercase()
        var next = base
        val fx = base.enabledEffects.toMutableSet()
        when {
            p.contains("neon blue") || p.contains("cyan") -> next = next.copy(primaryColorHex = "#38BDF8", secondaryColorHex = "#0EA5E9", appearanceCode = 251)
            p.contains("violet") || p.contains("purple") || p.contains("holographic") -> next = next.copy(primaryColorHex = "#8B5CF6", secondaryColorHex = "#38BDF8", appearanceCode = 252)
            p.contains("emerald") || p.contains("green") || p.contains("pixel") -> next = next.copy(primaryColorHex = "#34D399", secondaryColorHex = "#2DD4BF", appearanceCode = 254)
            p.contains("energy") || p.contains("amber") || p.contains("gold") -> next = next.copy(primaryColorHex = "#FBBF24", secondaryColorHex = "#FB7185", appearanceCode = 256)
            p.contains("galaxy") -> next = next.copy(primaryColorHex = "#A78BFA", secondaryColorHex = "#38BDF8", appearanceCode = 258)
            p.contains("liquid") -> next = next.copy(primaryColorHex = "#2DD4BF", secondaryColorHex = "#38BDF8", appearanceCode = 255)
            p.contains("glass") -> next = next.copy(primaryColorHex = "#E2E8F0", secondaryColorHex = "#94A3B8", appearanceCode = 253)
            p.contains("minimal") || p.contains("dot") -> next = next.copy(primaryColorHex = "#FFFFFF", appearanceCode = 259)
        }
        fx.removeAll { it in 251..260 }
        fx.add(next.appearanceCode)
        if (p.contains("particle")) fx.add(265)
        if (p.contains("trail")) fx.add(264)
        if (p.contains("ripple")) fx.add(271)
        if (p.contains("burst")) fx.add(274)
        if (p.contains("glow")) fx.add(281)
        if (p.contains("dual")) fx.add(292)
        return next.copy(enabledEffects = fx)
    }

    private fun loadThemes(): List<CursorThemeConfig> {
        val raw = prefs?.getString(KEY_THEMES, null) ?: return CursorCatalog.starterThemes
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    CursorCatalog.importThemeJson(arr.getJSONObject(i).toString()).getOrNull()?.let(::add)
                }
            }.ifEmpty { CursorCatalog.starterThemes }
        }.getOrDefault(CursorCatalog.starterThemes)
    }

    private fun persistThemes(list: List<CursorThemeConfig>) {
        val arr = JSONArray()
        list.forEach { t -> arr.put(JSONObject(CursorCatalog.exportThemeJson(t))) }
        prefs?.edit()?.putString(KEY_THEMES, arr.toString())?.apply()
    }

    companion object {
        private const val PREFS_NAME = "og_island_cursor_studio"
        private const val KEY_THEMES = "cursor_themes_json"

        /**
         * Dispatches a real tap gesture through the active Android AccessibilityService.
         * Returns false on protected windows or when Accessibility is disabled.
         */
        fun dispatchTap(service: AccessibilityService?, xPx: Float, yPx: Float): Boolean {
            if (service == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
            val path = Path().apply { moveTo(xPx.coerceAtLeast(1f), yPx.coerceAtLeast(1f)) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
            return runCatching {
                service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
            }.getOrDefault(false)
        }

        fun dispatchDrag(service: AccessibilityService?, fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long = 280L): Boolean {
            if (service == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
            val path = Path().apply {
                moveTo(fromX.coerceAtLeast(1f), fromY.coerceAtLeast(1f))
                lineTo(toX.coerceAtLeast(1f), toY.coerceAtLeast(1f))
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(100L, 1200L))
            return runCatching {
                service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
            }.getOrDefault(false)
        }
    }
}
