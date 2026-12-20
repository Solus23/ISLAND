package com.example.dynamicisland.ai.expansion

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build

enum class SpatialCue {
    EXPAND,
    COLLAPSE,
    NOTIFICATION,
    AI_WAKE,
    CHARGING,
    DEVICE_CONNECTED,
    PROFILE_SWITCH
}

/**
 * Feature 226 — Optional spatial-style audio cue player honoring system volume & silent/vibrate mode.
 * Uses Android's lightweight ToneGenerator with honest stereo/mono fallback (never claims spatial hardware when absent).
 */
class SpatialAudioFeedbackManager(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun isSpatialAudioHardwareSupported(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            runCatching { audioManager?.spatializer?.isAvailable == true }.getOrDefault(false)
        } else {
            false
        }
    }

    fun playCue(cue: SpatialCue, enabled: Boolean, volumeFraction: Float) {
        if (!enabled) return
        val ringer = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringer != AudioManager.RINGER_MODE_NORMAL) return
        val vol = (volumeFraction.coerceIn(0f, 1f) * 80).toInt().coerceIn(5, 80)
        val (tone, ms) = when (cue) {
            SpatialCue.EXPAND -> ToneGenerator.TONE_PROP_BEEP to 45
            SpatialCue.COLLAPSE -> ToneGenerator.TONE_PROP_ACK to 35
            SpatialCue.NOTIFICATION -> ToneGenerator.TONE_PROP_BEEP2 to 65
            SpatialCue.AI_WAKE -> ToneGenerator.TONE_SUP_PIP to 85
            SpatialCue.CHARGING -> ToneGenerator.TONE_PROP_PROMPT to 70
            SpatialCue.DEVICE_CONNECTED -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 60
            SpatialCue.PROFILE_SWITCH -> ToneGenerator.TONE_PROP_BEEP to 50
        }
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, vol)
            tg.startTone(tone, ms)
            tg.release()
        }
    }
}

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class LyricsSnapshot(
    val previous: String?,
    val current: String?,
    val upcoming: String?,
    val isTimestamped: Boolean
)

/**
 * Feature 232 — Timestamped LRC lyrics parser & manual sync offset helper.
 * Works strictly with lyrics actually supplied by the playing media metadata or user-pasted LRC.
 */
object LyricsCompanion {

    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")

    fun parse(rawLyrics: String): List<LyricLine> {
        if (rawLyrics.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricLine>()
        var anyTimestamp = false
        rawLyrics.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val match = lrcRegex.matchEntire(trimmed)
            if (match != null) {
                anyTimestamp = true
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    parsed.add(LyricLine((min * 60 + sec) * 1000 + ms, text))
                }
            } else {
                parsed.add(LyricLine(-1L, trimmed))
            }
        }
        return if (anyTimestamp) parsed.filter { it.timestampMs >= 0L }.sortedBy { it.timestampMs } else parsed
    }

    fun sliceAt(lines: List<LyricLine>, playbackPositionMs: Long, syncOffsetMs: Long = 0L): LyricsSnapshot {
        if (lines.isEmpty()) return LyricsSnapshot(null, null, null, isTimestamped = false)
        val hasTimestamps = lines.any { it.timestampMs >= 0L }
        if (!hasTimestamps) {
            return LyricsSnapshot(
                previous = null,
                current = lines.firstOrNull()?.text,
                upcoming = lines.getOrNull(1)?.text,
                isTimestamped = false
            )
        }
        val targetMs = (playbackPositionMs + syncOffsetMs).coerceAtLeast(0L)
        val idx = lines.indexOfLast { it.timestampMs <= targetMs }.coerceAtLeast(0)
        return LyricsSnapshot(
            previous = lines.getOrNull(idx - 1)?.text,
            current = lines.getOrNull(idx)?.text,
            upcoming = lines.getOrNull(idx + 1)?.text,
            isTimestamped = true
        )
    }
}
