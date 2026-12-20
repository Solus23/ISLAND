package com.example.dynamicisland.studio

import org.json.JSONArray
import org.json.JSONObject

enum class StudioEffectCategory(val label: String) {
    ADVANCED("Advanced"),
    TOUCH_ENERGY("Touch & Energy"),
    SYSTEM_EVENT("System Events")
}

enum class AnimationRepeatMode(val label: String) {
    ONCE("Once"),
    LOOP("Loop")
}

enum class AnimationDirection(val label: String) {
    AUTO("Auto"),
    LEFT_TO_RIGHT("L → R"),
    RIGHT_TO_LEFT("R → L"),
    TOP_TO_BOTTOM("Top ↓"),
    RADIAL("Radial")
}

enum class IslandEventType(val label: String, val isRealOsEvent: Boolean, val description: String) {
    CHARGING_START("Charging Starts", true, "Broadcast ACTION_POWER_CONNECTED"),
    BATTERY_FULL("Battery Full", true, "BatteryManager reports 100%"),
    BATTERY_LOW("Battery Low", true, "BatteryManager drops below 20%"),
    BLUETOOTH_CONNECTED("Bluetooth Connected", true, "ACL_CONNECTED audio/device broadcast"),
    NETWORK_CHANGED("Network Changed", true, "ConnectivityManager active network callback"),
    ROTATION_CHANGED("Rotation Changed", true, "Accelerometer rotation setting change"),
    HOTSPOT_STATE("Hotspot Sharing", false, "Manual/preview unless OEM exposes tethering notification"),
    ALARM_WAKE("Alarm Wake-up", true, "Detected via clock alarm notification listener"),
    FOCUS_MODE("Focus / DND Transition", true, "ACTION_INTERRUPTION_FILTER_CHANGED"),
    LOCATION_ACTIVE("Location Activity", false, "Manual/preview (Android restricts silent app attribution)"),
    APP_INSTALL("App Installation", true, "Detected via Package Installer notification"),
    RECORDING_STATE("Screen Recording", true, "Android 15+ WindowManager screen recording callback"),
    EARBUDS_BATTERY("Earbuds Battery", true, "Exposed only by compatible Bluetooth headsets"),
    DEVICE_PAIRING("Device Pairing", true, "Bluetooth bond state transition"),
    NOTIFICATION_INCOMING("Incoming Notification", true, "NotificationListenerService alert arrival"),
    MEDIA_PLAYBACK("Media Playback", true, "Active MediaSession track or state change"),
    TOUCH_INTERACT("Touch Interaction", true, "User tap, press, or drag on pill"),
    PROFILE_SWITCH("Profile Switch", true, "Manual or automatic Island Profile switch")
}

data class StudioEffectDefinition(
    val id: String,
    val code: Int,
    val name: String,
    val category: StudioEffectCategory,
    val description: String,
    val defaultDurationMs: Int = 650,
    val defaultPriority: Int = 50
)

data class AnimationRuleConfig(
    val id: String,
    val effectId: String,
    val eventType: IslandEventType,
    val profileId: String = "everyday",
    val enabled: Boolean = true,
    val playbackOrder: Int = 0,
    val priority: Int = 50,
    val startDelayMs: Int = 0,
    val durationMs: Int = 650,
    val repeatMode: AnimationRepeatMode = AnimationRepeatMode.ONCE,
    val speed: Float = 1.0f,
    val intensity: Float = 0.8f,
    val scale: Float = 1.0f,
    val direction: AnimationDirection = AnimationDirection.AUTO
)

data class IslandProfileConfig(
    val id: String,
    val name: String,
    val subtitle: String,
    val isBuiltIn: Boolean = true
)

object AnimationCatalog {

    val builtInProfiles: List<IslandProfileConfig> = listOf(
        IslandProfileConfig("everyday", "Everyday", "Balanced animations & real system events"),
        IslandProfileConfig("gaming", "Gaming", "Fast low-overhead RGB pulse & landscape auto-hide"),
        IslandProfileConfig("study", "Study", "Calm reduced-motion transitions & focus cues"),
        IslandProfileConfig("music", "Music", "Audio-reactive cover art & equalizer focus")
    )

    val allEffects: List<StudioEffectDefinition> = listOf(
        // B. Advanced Animation Effects (43–49)
        StudioEffectDefinition("card_folding", 43, "Card Folding", StudioEffectCategory.ADVANCED, "Smooth vertical fold reveal without clipping"),
        StudioEffectDefinition("digital_teleport", 44, "Digital Teleport", StudioEffectCategory.ADVANCED, "Fast pixel shimmer transition between states"),
        StudioEffectDefinition("elastic_transfer", 45, "Elastic Transfer", StudioEffectCategory.ADVANCED, "Springy pill-to-bubble handoff motion"),
        StudioEffectDefinition("edge_slide", 46, "Edge Slide", StudioEffectCategory.ADVANCED, "Crisp glide from screen corner or notch edge"),
        StudioEffectDefinition("ambient_pulse", 47, "Ambient Pulse", StudioEffectCategory.ADVANCED, "Subtle opaque halo breath around pill rim", defaultDurationMs = 1100),
        StudioEffectDefinition("liquid_blob", 48, "Liquid Blob", StudioEffectCategory.ADVANCED, "Organic vector contour expansion morph", defaultDurationMs = 780),
        StudioEffectDefinition("fullscreen_journey", 49, "Full-Screen Journey", StudioEffectCategory.ADVANCED, "Expanded route progress sweep across header", defaultDurationMs = 950),

        // C. Touch & Energy Effects (67–70)
        StudioEffectDefinition("touch_attraction", 67, "Touch Attraction", StudioEffectCategory.TOUCH_ENERGY, "Pill subtly leans toward finger contact"),
        StudioEffectDefinition("fluid_surface", 68, "Fluid Surface", StudioEffectCategory.TOUCH_ENERGY, "Wave ripple tracking drag velocity"),
        StudioEffectDefinition("rubber_stretch", 69, "Rubber Stretch", StudioEffectCategory.TOUCH_ENERGY, "Tactile elastic resistance at gesture bounds"),
        StudioEffectDefinition("energy_charging", 70, "Energy Charging", StudioEffectCategory.TOUCH_ENERGY, "High-contrast arc sweep for power events", defaultDurationMs = 1000),

        // D. Android System Event Animations (107–123)
        StudioEffectDefinition("charging_pulse", 107, "Charging Pulse", StudioEffectCategory.SYSTEM_EVENT, "Emerald rim pulse when cable connects", defaultPriority = 80),
        StudioEffectDefinition("liquid_battery_fill", 108, "Liquid Battery Fill", StudioEffectCategory.SYSTEM_EVENT, "Horizontal level wave matching real battery %", defaultDurationMs = 1100),
        StudioEffectDefinition("energy_cable_flow", 109, "Energy Cable Flow", StudioEffectCategory.SYSTEM_EVENT, "Directional dot flow from bottom edge", defaultDurationMs = 900),
        StudioEffectDefinition("bluetooth_connection", 110, "Bluetooth Connection", StudioEffectCategory.SYSTEM_EVENT, "Cyan twin-ring burst on headset link", defaultPriority = 75),
        StudioEffectDefinition("network_connection", 111, "Network Connection", StudioEffectCategory.SYSTEM_EVENT, "Signal bar sweep on Wi-Fi/cellular switch"),
        StudioEffectDefinition("rotation_morph", 112, "Rotation Morph", StudioEffectCategory.SYSTEM_EVENT, "180° arc spin matching orientation lock"),
        StudioEffectDefinition("hotspot_sharing", 113, "Hotspot Sharing", StudioEffectCategory.SYSTEM_EVENT, "Pulsing broadcast rings (preview unless notified)"),
        StudioEffectDefinition("alarm_wakeup", 114, "Alarm Wake-up", StudioEffectCategory.SYSTEM_EVENT, "High-priority amber ring flash on alarm", defaultPriority = 95),
        StudioEffectDefinition("focus_mode_transition", 115, "Focus Mode Transition", StudioEffectCategory.SYSTEM_EVENT, "Violet calm fade when DND toggles"),
        StudioEffectDefinition("location_activity", 116, "Location Activity", StudioEffectCategory.SYSTEM_EVENT, "Radar pin sweep (preview / permitted alerts)"),
        StudioEffectDefinition("app_installation", 117, "App Installation", StudioEffectCategory.SYSTEM_EVENT, "Progress ring pulse on install notification"),
        StudioEffectDefinition("recording_state", 118, "Recording State", StudioEffectCategory.SYSTEM_EVENT, "Privacy shield fade for Android 15+ recording", defaultPriority = 100),
        StudioEffectDefinition("charging_time_reveal", 119, "Charging Time Reveal", StudioEffectCategory.SYSTEM_EVENT, "Number ticker reveal for remaining charge ETA"),
        StudioEffectDefinition("earbuds_battery", 120, "Earbuds Battery", StudioEffectCategory.SYSTEM_EVENT, "Left/right battery gauge reveal when reported"),
        StudioEffectDefinition("device_pairing", 121, "Device Pairing", StudioEffectCategory.SYSTEM_EVENT, "Paired lock badge pop on bond confirmation"),
        StudioEffectDefinition("battery_number_flip", 122, "Battery Number Flip", StudioEffectCategory.SYSTEM_EVENT, "Crisp vertical flip counter for battery %"),
        StudioEffectDefinition("full_battery_celebration", 123, "Full Battery Celebration", StudioEffectCategory.SYSTEM_EVENT, "Sparkle burst ring when battery hits 100%", defaultDurationMs = 1200)
    )

    fun effectById(id: String): StudioEffectDefinition? = allEffects.firstOrNull { it.id == id }

    fun defaultRules(): List<AnimationRuleConfig> = listOf(
        AnimationRuleConfig("rule_chg_1", "charging_pulse", IslandEventType.CHARGING_START, playbackOrder = 0, priority = 85),
        AnimationRuleConfig("rule_chg_2", "liquid_battery_fill", IslandEventType.CHARGING_START, playbackOrder = 1, priority = 75, startDelayMs = 120, durationMs = 1000),
        AnimationRuleConfig("rule_chg_3", "energy_cable_flow", IslandEventType.CHARGING_START, playbackOrder = 2, priority = 70, startDelayMs = 200, durationMs = 900),
        AnimationRuleConfig("rule_bt_1", "bluetooth_connection", IslandEventType.BLUETOOTH_CONNECTED, playbackOrder = 0, priority = 80),
        AnimationRuleConfig("rule_bt_2", "device_pairing", IslandEventType.BLUETOOTH_CONNECTED, playbackOrder = 1, priority = 70, startDelayMs = 150),
        AnimationRuleConfig("rule_bt_3", "digital_teleport", IslandEventType.BLUETOOTH_CONNECTED, playbackOrder = 2, priority = 60, startDelayMs = 250),
        AnimationRuleConfig("rule_alm_1", "alarm_wakeup", IslandEventType.ALARM_WAKE, playbackOrder = 0, priority = 95, repeatMode = AnimationRepeatMode.LOOP),
        AnimationRuleConfig("rule_alm_2", "rotation_morph", IslandEventType.ALARM_WAKE, playbackOrder = 1, priority = 80, startDelayMs = 100),
        AnimationRuleConfig("rule_full_1", "full_battery_celebration", IslandEventType.BATTERY_FULL, playbackOrder = 0, priority = 90, durationMs = 1200),
        AnimationRuleConfig("rule_full_2", "ambient_pulse", IslandEventType.BATTERY_FULL, playbackOrder = 1, priority = 75, startDelayMs = 180),
        AnimationRuleConfig("rule_full_3", "battery_number_flip", IslandEventType.BATTERY_FULL, playbackOrder = 2, priority = 65, startDelayMs = 260),
        AnimationRuleConfig("rule_rec_1", "recording_state", IslandEventType.RECORDING_STATE, playbackOrder = 0, priority = 100)
    )

    fun exportRulesJson(rules: List<AnimationRuleConfig>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("effectId", r.effectId)
                    put("eventType", r.eventType.name)
                    put("profileId", r.profileId)
                    put("enabled", r.enabled)
                    put("playbackOrder", r.playbackOrder)
                    put("priority", r.priority)
                    put("startDelayMs", r.startDelayMs)
                    put("durationMs", r.durationMs)
                    put("repeatMode", r.repeatMode.name)
                    put("speed", r.speed.toDouble())
                    put("intensity", r.intensity.toDouble())
                    put("scale", r.scale.toDouble())
                    put("direction", r.direction.name)
                }
            )
        }
        return JSONObject().put("schema", 1).put("rules", arr).toString(2)
    }

    fun importRulesJson(raw: String): Result<List<AnimationRuleConfig>> = runCatching {
        val root = JSONObject(raw)
        val arr = root.getJSONArray("rules")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val event = runCatching { IslandEventType.valueOf(o.getString("eventType")) }.getOrNull() ?: continue
                val repeat = runCatching { AnimationRepeatMode.valueOf(o.optString("repeatMode")) }
                    .getOrDefault(AnimationRepeatMode.ONCE)
                val dir = runCatching { AnimationDirection.valueOf(o.optString("direction")) }
                    .getOrDefault(AnimationDirection.AUTO)
                add(
                    AnimationRuleConfig(
                        id = o.optString("id", "rule_${i}_${System.nanoTime()}"),
                        effectId = o.getString("effectId"),
                        eventType = event,
                        profileId = o.optString("profileId", "everyday").ifBlank { "everyday" },
                        enabled = o.optBoolean("enabled", true),
                        playbackOrder = o.optInt("playbackOrder", i),
                        priority = o.optInt("priority", 50).coerceIn(1, 100),
                        startDelayMs = o.optInt("startDelayMs", 0).coerceIn(0, 5000),
                        durationMs = o.optInt("durationMs", 650).coerceIn(100, 5000),
                        repeatMode = repeat,
                        speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.4f, 2.5f),
                        intensity = o.optDouble("intensity", 0.8).toFloat().coerceIn(0f, 1f),
                        scale = o.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 1.8f),
                        direction = dir
                    )
                )
            }
        }
    }
}
