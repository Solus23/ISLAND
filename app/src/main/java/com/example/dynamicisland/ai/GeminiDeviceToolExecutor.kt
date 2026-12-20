package com.example.dynamicisland.ai

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.integrations.MediaIntegration
import com.example.dynamicisland.integrations.TimerIntegration
import com.example.dynamicisland.services.IslandAccessibilityService
import org.json.JSONArray
import org.json.JSONObject

data class ToolExecutionResult(
    val toolName: String,
    val summary: String,
    val responseJson: JSONObject
)

/**
 * Real Android device action executor for Gemini function calling.
 * Respects runtime permissions, DND access, Accessibility connection, and user opt-in for notifications.
 */
class GeminiDeviceToolExecutor(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val timerIntegration: TimerIntegration,
    private val mediaIntegration: MediaIntegration,
    private val allowNotificationActions: () -> Boolean
) {

    fun execute(call: GeminiFunctionCall): ToolExecutionResult {
        val args = call.args
        val result: JSONObject = when (call.name) {
            "set_timer" -> {
                val seconds = args.optInt("seconds", 60).coerceIn(1, 86400)
                val label = args.optString("label", "Timer").ifBlank { "Timer" }.take(32)
                timerIntegration.startTimer(seconds * 1000L, label)
                ok("Started $label for ${seconds}s")
            }
            "control_stopwatch" -> {
                when (args.optString("action").lowercase()) {
                    "start", "toggle", "pause" -> {
                        timerIntegration.toggleStopwatch()
                        ok("Toggled stopwatch")
                    }
                    "lap" -> {
                        timerIntegration.lapStopwatch()
                        ok("Recorded stopwatch lap")
                    }
                    "reset", "stop" -> {
                        timerIntegration.resetStopwatch()
                        ok("Reset stopwatch")
                    }
                    else -> err("Unsupported stopwatch action")
                }
            }
            "set_alarm" -> setAlarm(
                hour = args.optInt("hour", 8).coerceIn(0, 23),
                minute = args.optInt("minute", 0).coerceIn(0, 59),
                message = args.optString("message", "Alarm").take(40)
            )
            "toggle_flashlight" -> setFlashlight(args.optBoolean("on", true))
            "set_volume" -> setVolume(
                stream = args.optString("stream", "media"),
                percent = args.optInt("percent", 50).coerceIn(0, 100),
                mute = if (args.has("mute")) args.optBoolean("mute") else null
            )
            "set_ringer_mode" -> setRingerMode(args.optString("mode", "ring"))
            "open_app" -> openApp(args.optString("app_name", ""))
            "web_search" -> webSearch(args.optString("query", ""))
            "dial_number" -> dialNumber(args.optString("number", ""))
            "compose_sms" -> composeSms(
                number = args.optString("number", ""),
                body = args.optString("body", "")
            )
            "control_media" -> controlMedia(args.optString("action", "toggle"))
            "search_and_play_song" -> {
                val query = args.optString("query", "")
                val app = args.optString("app", "").ifBlank { null }
                val msg = mediaIntegration.searchAndPlaySong(query, app)
                if (query.isBlank()) err(msg) else ok(msg)
            }
            "set_music_sleep_timer" -> {
                val minutes = args.optInt("minutes", 0).coerceIn(0, 180)
                mediaIntegration.setSleepTimerMinutes(minutes)
                if (minutes <= 0) ok("Music sleep timer cancelled") else ok("Music sleep timer set for $minutes min")
            }
            "play_queue_song" -> {
                val title = args.optString("title", "")
                if (mediaIntegration.playQueueItemByQuery(title)) {
                    ok("Playing '$title' from queue")
                } else {
                    ok(mediaIntegration.searchAndPlaySong(title))
                }
            }
            "system_action" -> performSystemAction(args.optString("action", ""))
            "get_active_notifications" -> readActiveNotifications()
            "reply_notification" -> replyToNotification(
                appOrSender = args.optString("target", ""),
                replyText = args.optString("reply", "")
            )
            else -> err("Unknown tool: ${call.name}")
        }
        val summary = result.optString("message", result.optString("status", call.name))
        return ToolExecutionResult(
            toolName = call.name,
            summary = summary,
            responseJson = result
        )
    }

    private fun setAlarm(hour: Int, minute: Int, message: String): JSONObject {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            ok("Opened alarm clock for %02d:%02d".format(hour, minute))
        } else {
            err("No clock app available to set alarm")
        }
    }

    private fun setFlashlight(turnOn: Boolean): JSONObject {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return err("Camera flashlight service unavailable")
        val cameraId = runCatching {
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull() ?: return err("No flashlight available on this device")

        return runCatching {
            cm.setTorchMode(cameraId, turnOn)
            ok(if (turnOn) "Flashlight turned ON" else "Flashlight turned OFF")
        }.getOrElse {
            err(it.message ?: "Unable to toggle flashlight")
        }
    }

    private fun setVolume(stream: String, percent: Int, mute: Boolean?): JSONObject {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return err("Audio service unavailable")
        val streamType = when (stream.lowercase()) {
            "ring" -> AudioManager.STREAM_RING
            "alarm" -> AudioManager.STREAM_ALARM
            "call" -> AudioManager.STREAM_VOICE_CALL
            else -> AudioManager.STREAM_MUSIC
        }
        return runCatching {
            if (mute != null) {
                am.adjustStreamVolume(
                    streamType,
                    if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE,
                    0
                )
                ok(if (mute) "Muted $stream volume" else "Unmuted $stream volume")
            } else {
                val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
                val target = ((percent / 100f) * max).toInt().coerceIn(0, max)
                am.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
                ok("Set $stream volume to $percent%")
            }
        }.getOrElse {
            err(it.message ?: "Cannot adjust volume (check DND permission)")
        }
    }

    private fun setRingerMode(mode: String): JSONObject {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return err("Audio service unavailable")
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val normalized = mode.lowercase()
        val targetMode = when (normalized) {
            "silent", "dnd" -> AudioManager.RINGER_MODE_SILENT
            "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        if (targetMode == AudioManager.RINGER_MODE_SILENT && nm != null && !nm.isNotificationPolicyAccessGranted) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
            return err("Opened Do Not Disturb access settings — grant access to switch to silent")
        }
        return runCatching {
            am.ringerMode = targetMode
            ok("Switched ringer mode to $normalized")
        }.getOrElse {
            err(it.message ?: "Unable to change ringer mode")
        }
    }

    private fun openApp(appName: String): JSONObject {
        val target = appName.trim().lowercase()
        if (target.isEmpty()) return err("App name was empty")
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
        val found = matches.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label == target || info.activityInfo.packageName.lowercase() == target
        } ?: matches.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            label.contains(target) || info.activityInfo.packageName.lowercase().contains(target)
        } ?: return err("App '$appName' not found")

        val launch = pm.getLaunchIntentForPackage(found.activityInfo.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return err("Cannot launch $appName")
        return if (runCatching { context.startActivity(launch) }.isSuccess) {
            ok("Opened ${found.loadLabel(pm)}")
        } else {
            err("Failed to open $appName")
        }
    }

    private fun webSearch(query: String): JSONObject {
        if (query.isBlank()) return err("Search query was empty")
        val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(query.trim()))
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            ok("Searching web for '$query'")
        } else {
            err("No browser available")
        }
    }

    private fun dialNumber(number: String): JSONObject {
        val cleaned = number.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return err("Phone number missing")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            ok("Opened dialer for $cleaned")
        } else {
            err("Unable to open dialer")
        }
    }

    private fun composeSms(number: String, body: String): JSONObject {
        val uri = Uri.parse("smsto:${number.filter { it.isDigit() || it == '+' }}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            ok("Opened SMS composer")
        } else {
            err("Unable to open SMS app")
        }
    }

    private fun controlMedia(action: String): JSONObject {
        return when (action.lowercase()) {
            "play", "pause", "toggle" -> {
                mediaIntegration.togglePlayPause()
                ok("Toggled media playback")
            }
            "next", "skip" -> {
                mediaIntegration.skipToNext()
                ok("Skipped to next track")
            }
            "previous", "prev", "back" -> {
                mediaIntegration.skipToPrevious()
                ok("Skipped to previous track")
            }
            "shuffle" -> {
                val direct = mediaIntegration.toggleShuffle()
                ok(if (direct) "Toggled shuffle on player" else "Toggled shuffle preference")
            }
            "repeat", "loop", "unloop" -> {
                val mode = mediaIntegration.cycleRepeatMode()
                val label = when (mode) { 1 -> "Repeat all"; 2 -> "Repeat one"; else -> "Repeat off" }
                ok("Set loop mode: $label")
            }
            else -> err("Unsupported media action: $action")
        }
    }

    private fun performSystemAction(action: String): JSONObject {
        val ok = when (action.lowercase()) {
            "screenshot" -> IslandAccessibilityService.takeScreenshot()
            "lock", "lock_screen" -> IslandAccessibilityService.lockScreen()
            "shade", "notifications" -> IslandAccessibilityService.openNotificationShade()
            else -> return err("Unsupported system action: $action")
        }
        return if (ok) {
            ok("Performed $action")
        } else {
            err("Enable Dynamic Island Accessibility Service to perform $action")
        }
    }

    private fun readActiveNotifications(): JSONObject {
        if (!allowNotificationActions()) {
            return err("Notification actions are disabled in AI Agent settings")
        }
        val items = activityManager.uiState.value.activities
            .filterIsInstance<IslandActivity.NotificationAlert>()
            .take(6)
        val arr = JSONArray()
        items.forEach { n ->
            arr.put(
                JSONObject()
                    .put("app", n.appName)
                    .put("title", n.title)
                    .put("text", n.text)
                    .put("canReply", n.actions.any { it.remoteInput != null })
            )
        }
        return JSONObject()
            .put("status", "ok")
            .put("count", items.size)
            .put("notifications", arr)
            .put("message", "Found ${items.size} active notifications")
    }

    private fun replyToNotification(appOrSender: String, replyText: String): JSONObject {
        if (!allowNotificationActions()) {
            return err("Notification replies are disabled in AI Agent settings")
        }
        if (replyText.isBlank()) return err("Reply text is empty")
        val target = appOrSender.trim().lowercase()
        val alert = activityManager.uiState.value.activities
            .filterIsInstance<IslandActivity.NotificationAlert>()
            .firstOrNull { n ->
                n.actions.any { it.remoteInput != null } && (
                    target.isEmpty() ||
                        n.appName.lowercase().contains(target) ||
                        n.title.lowercase().contains(target)
                    )
            } ?: return err("No replyable notification found matching '$appOrSender'")
        val replyAction = alert.actions.first { it.remoteInput != null }
        val sent = IslandNotificationListenerService.sendInlineReply(context, replyAction, replyText.trim())
        return if (sent) ok("Replied to ${alert.title}") else err("Failed to send reply")
    }

    private fun ok(message: String) = JSONObject().put("status", "ok").put("message", message)
    private fun err(message: String) = JSONObject().put("status", "error").put("message", message)

    companion object {
        const val SYSTEM_INSTRUCTION =
            "You are Island AI, a concise voice assistant embedded inside an Android Dynamic Island app. " +
                "Execute user requests using the provided device tools whenever possible. " +
                "Keep spoken replies brief (1-2 short sentences), natural, and helpful. " +
                "Never pretend a tool succeeded if it returned status=error."

        fun toolDeclarations(): JSONArray = JSONArray().apply {
            put(
                fn("set_timer", "Start a countdown timer in the Dynamic Island.", obj(
                    "seconds" to prop("integer", "Timer duration in seconds"),
                    "label" to prop("string", "Short label for the timer")
                ), listOf("seconds"))
            )
            put(
                fn("control_stopwatch", "Start, pause, lap, or reset the stopwatch.", obj(
                    "action" to prop("string", "One of: start, pause, toggle, lap, reset")
                ), listOf("action"))
            )
            put(
                fn("set_alarm", "Open the Clock app to set an alarm.", obj(
                    "hour" to prop("integer", "Hour 0-23"),
                    "minute" to prop("integer", "Minute 0-59"),
                    "message" to prop("string", "Alarm label")
                ), listOf("hour", "minute"))
            )
            put(
                fn("toggle_flashlight", "Turn the device flashlight ON or OFF.", obj(
                    "on" to prop("boolean", "true to turn on, false to turn off")
                ), listOf("on"))
            )
            put(
                fn("set_volume", "Adjust or mute Android volume.", obj(
                    "stream" to prop("string", "media, ring, alarm, or call"),
                    "percent" to prop("integer", "0 to 100"),
                    "mute" to prop("boolean", "Optional mute toggle")
                ), emptyList())
            )
            put(
                fn("set_ringer_mode", "Switch ringer mode between ring, vibrate, or silent.", obj(
                    "mode" to prop("string", "ring, vibrate, or silent")
                ), listOf("mode"))
            )
            put(
                fn("open_app", "Launch an installed Android app by name.", obj(
                    "app_name" to prop("string", "App name or package")
                ), listOf("app_name"))
            )
            put(
                fn("web_search", "Open a Google web search in the browser.", obj(
                    "query" to prop("string", "Search query")
                ), listOf("query"))
            )
            put(
                fn("dial_number", "Open the phone dialer with a number.", obj(
                    "number" to prop("string", "Phone number")
                ), listOf("number"))
            )
            put(
                fn("compose_sms", "Open the SMS app with a recipient and message draft.", obj(
                    "number" to prop("string", "Recipient phone number"),
                    "body" to prop("string", "SMS message text")
                ), listOf("body"))
            )
            put(
                fn("control_media", "Control active music playback including shuffle and loop/repeat.", obj(
                    "action" to prop("string", "play, pause, toggle, next, previous, shuffle, repeat, loop, or unloop")
                ), listOf("action"))
            )
            put(
                fn("search_and_play_song", "Search and play a song in Spotify, Samsung Music, YT Music, or YouTube.", obj(
                    "query" to prop("string", "Song title and optional artist"),
                    "app" to prop("string", "Optional app: spotify, samsung music, yt music, or youtube")
                ), listOf("query"))
            )
            put(
                fn("set_music_sleep_timer", "Set or cancel a music sleep timer that pauses playback automatically.", obj(
                    "minutes" to prop("integer", "Minutes until playback pauses (0 to cancel)")
                ), listOf("minutes"))
            )
            put(
                fn("play_queue_song", "Choose and play a song from the current player's up-next queue by title.", obj(
                    "title" to prop("string", "Song title to select from queue")
                ), listOf("title"))
            )
            put(
                fn("system_action", "Perform screenshot, lock screen, or open notification shade (requires Accessibility).", obj(
                    "action" to prop("string", "screenshot, lock, or shade")
                ), listOf("action"))
            )
            put(
                fn("get_active_notifications", "Read active notifications currently inside Dynamic Island.", JSONObject(), emptyList())
            )
            put(
                fn("reply_notification", "Send an inline reply to an active notification.", obj(
                    "target" to prop("string", "Sender or app name"),
                    "reply" to prop("string", "Reply message text")
                ), listOf("reply"))
            )
        }

        private fun fn(
            name: String,
            description: String,
            properties: JSONObject,
            required: List<String>
        ): JSONObject = JSONObject().apply {
            put("name", name)
            put("description", description)
            put(
                "parameters",
                JSONObject().apply {
                    put("type", "OBJECT")
                    put("properties", properties)
                    if (required.isNotEmpty()) {
                        put("required", JSONArray(required))
                    }
                }
            )
        }

        private fun prop(type: String, description: String): JSONObject =
            JSONObject().put("type", type.uppercase()).put("description", description)

        private fun obj(vararg pairs: Pair<String, JSONObject>): JSONObject = JSONObject().apply {
            pairs.forEach { (k, v) -> put(k, v) }
        }
    }
}
