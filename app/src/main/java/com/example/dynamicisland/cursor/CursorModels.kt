package com.example.dynamicisland.cursor

import org.json.JSONArray
import org.json.JSONObject

enum class CursorEffectGroup(val label: String) {
    APPEARANCE("Appearance 251–260"),
    MOVEMENT("Movement 261–270"),
    CLICK("Click 271–280"),
    HOVER("Hover 281–290"),
    SPECIAL("Special 291–300")
}

data class CursorEffectDef(
    val code: Int,
    val id: String,
    val name: String,
    val group: CursorEffectGroup,
    val description: String
)

enum class CursorPreviewMode(val label: String) {
    STATIC("Static"),
    MOVE("Move"),
    HOVER("Hover"),
    CLICK("Click"),
    DOUBLE_CLICK("2× Click"),
    DRAG("Drag"),
    SCROLL("Scroll"),
    GESTURE("Gesture"),
    SEQUENCE("Sequence")
}

enum class AirMouseGesture(val label: String) {
    INDEX_POINT("Index Point"),
    PINCH("Thumb + Index Pinch"),
    DOUBLE_PINCH("Two Quick Pinches"),
    HOLD_PINCH("Hold Pinch"),
    HOLD_PINCH_MOVE("Hold Pinch + Move"),
    TWO_FINGER_MOVE("Two-Finger Move"),
    CLOSED_FIST("Closed Fist"),
    OPEN_PALM_HOLD("Open Palm Hold"),
    THREE_FINGER_UP("Three-Finger Swipe Up"),
    HOME_GESTURE("Home Gesture"),
    THUMBS_UP("Thumbs Up"),
    THUMBS_DOWN("Thumbs Down"),
    HAND_SWIPE_LR("Hand Move L/R")
}

enum class AirMouseAction(val label: String) {
    MOVE_CURSOR("Move Cursor"),
    LEFT_CLICK("Left Click"),
    DOUBLE_CLICK("Double Click"),
    LONG_PRESS("Long Press"),
    DRAG("Drag"),
    SCROLL("Scroll"),
    BACK("Back"),
    PAUSE("Pause Tracking"),
    RECENTS("Recent Apps"),
    HOME("Home"),
    CONFIRM("Confirm"),
    CANCEL("Cancel"),
    PREV_NEXT("Previous / Next")
}

data class CursorThemeConfig(
    val id: String,
    val name: String,
    val appearanceCode: Int = 251,
    val primaryColorHex: String = "#38BDF8",
    val secondaryColorHex: String = "#8B5CF6",
    val sizeDp: Float = 26f,
    val opacity: Float = 0.96f,
    val glowIntensity: Float = 0.72f,
    val outlineWidthDp: Float = 2.0f,
    val rotationDeg: Float = 0f,
    val smoothing: Float = 0.65f,
    val sensitivity: Float = 1.15f,
    val trailLength: Int = 10,
    val particleCount: Int = 8,
    val reducedMotion: Boolean = false,
    val enabledEffects: Set<Int> = setOf(251, 261, 264, 271, 281, 296),
    val gestureMappings: Map<AirMouseGesture, AirMouseAction> = defaultGestureMappings()
)

fun defaultGestureMappings(): Map<AirMouseGesture, AirMouseAction> = mapOf(
    AirMouseGesture.INDEX_POINT to AirMouseAction.MOVE_CURSOR,
    AirMouseGesture.PINCH to AirMouseAction.LEFT_CLICK,
    AirMouseGesture.DOUBLE_PINCH to AirMouseAction.DOUBLE_CLICK,
    AirMouseGesture.HOLD_PINCH to AirMouseAction.LONG_PRESS,
    AirMouseGesture.HOLD_PINCH_MOVE to AirMouseAction.DRAG,
    AirMouseGesture.TWO_FINGER_MOVE to AirMouseAction.SCROLL,
    AirMouseGesture.CLOSED_FIST to AirMouseAction.BACK,
    AirMouseGesture.OPEN_PALM_HOLD to AirMouseAction.PAUSE,
    AirMouseGesture.THREE_FINGER_UP to AirMouseAction.RECENTS,
    AirMouseGesture.HOME_GESTURE to AirMouseAction.HOME,
    AirMouseGesture.THUMBS_UP to AirMouseAction.CONFIRM,
    AirMouseGesture.THUMBS_DOWN to AirMouseAction.CANCEL,
    AirMouseGesture.HAND_SWIPE_LR to AirMouseAction.PREV_NEXT
)

object CursorCatalog {

    /** Complete 50 customizable cursor effects (codes 251–300). */
    val allEffects: List<CursorEffectDef> = listOf(
        // A. Cursor Appearance (251–260)
        CursorEffectDef(251, "neon_pointer", "Neon Pointer", CursorEffectGroup.APPEARANCE, "Sharp glowing neon vector outline"),
        CursorEffectDef(252, "holographic", "Holographic Cursor", CursorEffectGroup.APPEARANCE, "Iridescent cyan-violet gradient rim"),
        CursorEffectDef(253, "glass_cursor", "Glass Cursor", CursorEffectGroup.APPEARANCE, "Crisp translucent vector rim reflection (zero blur)"),
        CursorEffectDef(254, "pixel_cursor", "Pixel Cursor", CursorEffectGroup.APPEARANCE, "Retro crisp pixel-matrix pointer"),
        CursorEffectDef(255, "liquid_cursor", "Liquid Cursor", CursorEffectGroup.APPEARANCE, "Organic fluid teardrop contour"),
        CursorEffectDef(256, "energy_cursor", "Energy Cursor", CursorEffectGroup.APPEARANCE, "Animated electric arc prongs"),
        CursorEffectDef(257, "firefly_cursor", "Firefly Cursor", CursorEffectGroup.APPEARANCE, "Warm trailing light sparks"),
        CursorEffectDef(258, "galaxy_cursor", "Galaxy Cursor", CursorEffectGroup.APPEARANCE, "Miniature rotating orbital star ring"),
        CursorEffectDef(259, "minimal_dot", "Minimal Dot", CursorEffectGroup.APPEARANCE, "Clean circular minimalist pointer"),
        CursorEffectDef(260, "custom_shape", "Custom Shape", CursorEffectGroup.APPEARANCE, "Diamond / chevron selectable vector shape"),

        // B. Movement Animations (261–270)
        CursorEffectDef(261, "smooth_follow", "Smooth Follow", CursorEffectGroup.MOVEMENT, "Exponential low-jitter tracking interpolation"),
        CursorEffectDef(262, "magnetic_attraction", "Magnetic Attraction", CursorEffectGroup.MOVEMENT, "Gentle snap toward nearby targets"),
        CursorEffectDef(263, "elastic_movement", "Elastic Movement", CursorEffectGroup.MOVEMENT, "Springy trailing halo behind pointer"),
        CursorEffectDef(264, "motion_trail", "Motion Trail", CursorEffectGroup.MOVEMENT, "Smooth tapered motion ribbon"),
        CursorEffectDef(265, "particle_trail", "Particle Trail", CursorEffectGroup.MOVEMENT, "Lightweight fading sparks along path"),
        CursorEffectDef(266, "teleport_movement", "Teleport Movement", CursorEffectGroup.MOVEMENT, "Fast burst fade across jumps"),
        CursorEffectDef(267, "fluid_wave", "Fluid Wave", CursorEffectGroup.MOVEMENT, "Sinusoidal tail ripple in transit"),
        CursorEffectDef(268, "speed_reaction", "Speed Reaction", CursorEffectGroup.MOVEMENT, "Pointer stretches subtly with velocity"),
        CursorEffectDef(269, "direction_rotation", "Direction Rotation", CursorEffectGroup.MOVEMENT, "Aligns tip heading with travel vector"),
        CursorEffectDef(270, "spring_return", "Spring Return", CursorEffectGroup.MOVEMENT, "Damped bounce settling on stop"),

        // C. Click & Interaction Animations (271–280)
        CursorEffectDef(271, "ripple_click", "Ripple Click", CursorEffectGroup.CLICK, "Expanding circular ring on confirmed tap"),
        CursorEffectDef(272, "pulse_click", "Pulse Click", CursorEffectGroup.CLICK, "Crisp scale pulse on press"),
        CursorEffectDef(273, "target_lock", "Target Lock", CursorEffectGroup.CLICK, "Corner crosshairs snap on click"),
        CursorEffectDef(274, "energy_burst", "Energy Burst", CursorEffectGroup.CLICK, "Radial spark burst on activation"),
        CursorEffectDef(275, "pinch_compression", "Pinch Compression", CursorEffectGroup.CLICK, "Pointer tightens during thumb-index pinch"),
        CursorEffectDef(276, "double_click_echo", "Double-Click Echo", CursorEffectGroup.CLICK, "Twin concentric wave echo"),
        CursorEffectDef(277, "long_press_charge", "Long-Press Charge", CursorEffectGroup.CLICK, "Circular fill arc showing hold progress"),
        CursorEffectDef(278, "drag_connection", "Drag Connection", CursorEffectGroup.CLICK, "Anchor tether line while dragging"),
        CursorEffectDef(279, "drop_landing", "Drop Landing", CursorEffectGroup.CLICK, "Soft settle ring on release"),
        CursorEffectDef(280, "right_click_reveal", "Context Menu Reveal", CursorEffectGroup.CLICK, "Quick radial menu indicator"),

        // D. Hover & Selection Animations (281–290)
        CursorEffectDef(281, "hover_glow", "Hover Glow", CursorEffectGroup.HOVER, "Accent rim brightens over clickable nodes"),
        CursorEffectDef(282, "hover_expansion", "Hover Expansion", CursorEffectGroup.HOVER, "Subtle scale lift on interactive focus"),
        CursorEffectDef(283, "element_magnet", "Element Magnet", CursorEffectGroup.HOVER, "Centers inside exposed accessibility button"),
        CursorEffectDef(284, "selection_ring", "Selection Ring", CursorEffectGroup.HOVER, "Crisp halo around selected control"),
        CursorEffectDef(285, "loading_orbit", "Loading Orbit", CursorEffectGroup.HOVER, "Spinning arc during action dispatch"),
        CursorEffectDef(286, "success_checkmark", "Success Checkmark", CursorEffectGroup.HOVER, "Green check flash only on true success"),
        CursorEffectDef(287, "error_shake", "Error Shake", CursorEffectGroup.HOVER, "Brief horizontal shake when action fails"),
        CursorEffectDef(288, "focus_brackets", "Focus Brackets", CursorEffectGroup.HOVER, "Corner brackets framing active target"),
        CursorEffectDef(289, "smart_preview", "Smart Preview", CursorEffectGroup.HOVER, "Compact action hint pill beside cursor"),
        CursorEffectDef(290, "context_morph", "Context Morph", CursorEffectGroup.HOVER, "Shifts shape over text fields vs buttons"),

        // E. Special Advanced Effects (291–300)
        CursorEffectDef(291, "cursor_morphing", "Cursor Morphing", CursorEffectGroup.SPECIAL, "Morphs arrow / hand / drag / loading"),
        CursorEffectDef(292, "dual_cursor", "Dual Cursor", CursorEffectGroup.SPECIAL, "Shows raw hand point + smoothed pointer"),
        CursorEffectDef(293, "hand_beam", "Hand Connection Beam", CursorEffectGroup.SPECIAL, "Subtle line connecting hand & cursor"),
        CursorEffectDef(294, "gesture_ring", "Gesture Recognition Ring", CursorEffectGroup.SPECIAL, "Progress halo while gesture stabilizes"),
        CursorEffectDef(295, "confidence_indicator", "Confidence Indicator", CursorEffectGroup.SPECIAL, "Arc visualizing tracking confidence"),
        CursorEffectDef(296, "idle_breathing", "Idle Breathing", CursorEffectGroup.SPECIAL, "Gentle alpha/scale pulse when still"),
        CursorEffectDef(297, "cursor_docking", "Cursor Docking", CursorEffectGroup.SPECIAL, "Auto-tucks neatly against screen edge"),
        CursorEffectDef(298, "edge_bounce", "Edge Bounce", CursorEffectGroup.SPECIAL, "Soft damped bounce off display edges"),
        CursorEffectDef(299, "adaptive_visibility", "Adaptive Visibility", CursorEffectGroup.SPECIAL, "Boosts contrast over light/dark screens"),
        CursorEffectDef(300, "animation_profile_sys", "Animation Profile System", CursorEffectGroup.SPECIAL, "Switch full cursor presets instantaneously")
    )

    val starterThemes: List<CursorThemeConfig> = listOf(
        CursorThemeConfig("preset_neon_blue", "Neon Blue", 251, "#38BDF8", "#0EA5E9", enabledEffects = setOf(251, 261, 264, 271, 281, 296)),
        CursorThemeConfig("preset_holographic", "Holographic", 252, "#8B5CF6", "#38BDF8", enabledEffects = setOf(252, 261, 265, 274, 288, 291)),
        CursorThemeConfig("preset_glass", "Glass", 253, "#E2E8F0", "#94A3B8", glowIntensity = 0.45f, enabledEffects = setOf(253, 261, 272, 282, 296)),
        CursorThemeConfig("preset_minimal", "Minimal", 259, "#FFFFFF", "#38BDF8", sizeDp = 18f, trailLength = 4, particleCount = 0, enabledEffects = setOf(259, 261, 272, 299)),
        CursorThemeConfig("preset_energy", "Energy", 256, "#FBBF24", "#FB7185", enabledEffects = setOf(256, 263, 265, 274, 277, 294)),
        CursorThemeConfig("preset_pixel", "Pixel", 254, "#34D399", "#38BDF8", enabledEffects = setOf(254, 266, 273, 288, 295)),
        CursorThemeConfig("preset_galaxy", "Galaxy", 258, "#A78BFA", "#38BDF8", enabledEffects = setOf(258, 267, 265, 276, 285, 296)),
        CursorThemeConfig("preset_liquid", "Liquid", 255, "#2DD4BF", "#38BDF8", enabledEffects = setOf(255, 263, 267, 271, 278, 279))
    )

    fun exportThemeJson(theme: CursorThemeConfig): String {
        val arr = JSONArray()
        theme.enabledEffects.sorted().forEach { arr.put(it) }
        return JSONObject()
            .put("schema", 1)
            .put("id", theme.id)
            .put("name", theme.name)
            .put("appearanceCode", theme.appearanceCode)
            .put("primaryColorHex", theme.primaryColorHex)
            .put("secondaryColorHex", theme.secondaryColorHex)
            .put("sizeDp", theme.sizeDp.toDouble())
            .put("opacity", theme.opacity.toDouble())
            .put("glowIntensity", theme.glowIntensity.toDouble())
            .put("outlineWidthDp", theme.outlineWidthDp.toDouble())
            .put("smoothing", theme.smoothing.toDouble())
            .put("sensitivity", theme.sensitivity.toDouble())
            .put("trailLength", theme.trailLength)
            .put("particleCount", theme.particleCount)
            .put("reducedMotion", theme.reducedMotion)
            .put("enabledEffects", arr)
            .toString(2)
    }

    fun importThemeJson(raw: String): Result<CursorThemeConfig> = runCatching {
        val o = JSONObject(raw)
        val arr = o.optJSONArray("enabledEffects") ?: JSONArray()
        val effects = buildSet {
            for (i in 0 until arr.length()) add(arr.getInt(i))
        }.ifEmpty { setOf(251, 261, 271) }
        CursorThemeConfig(
            id = o.optString("id", "custom_${System.nanoTime()}"),
            name = o.optString("name", "Imported Cursor").take(32),
            appearanceCode = o.optInt("appearanceCode", 251).coerceIn(251, 260),
            primaryColorHex = o.optString("primaryColorHex", "#38BDF8"),
            secondaryColorHex = o.optString("secondaryColorHex", "#8B5CF6"),
            sizeDp = o.optDouble("sizeDp", 26.0).toFloat().coerceIn(12f, 52f),
            opacity = o.optDouble("opacity", 0.96).toFloat().coerceIn(0.2f, 1.0f),
            glowIntensity = o.optDouble("glowIntensity", 0.72).toFloat().coerceIn(0f, 1f),
            outlineWidthDp = o.optDouble("outlineWidthDp", 2.0).toFloat().coerceIn(0.5f, 6f),
            smoothing = o.optDouble("smoothing", 0.65).toFloat().coerceIn(0.1f, 0.95f),
            sensitivity = o.optDouble("sensitivity", 1.15).toFloat().coerceIn(0.4f, 2.5f),
            trailLength = o.optInt("trailLength", 10).coerceIn(0, 24),
            particleCount = o.optInt("particleCount", 8).coerceIn(0, 20),
            reducedMotion = o.optBoolean("reducedMotion", false),
            enabledEffects = effects
        )
    }
}
