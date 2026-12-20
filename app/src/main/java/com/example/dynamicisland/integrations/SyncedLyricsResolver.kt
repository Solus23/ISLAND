package com.example.dynamicisland.integrations

import com.example.dynamicisland.ai.expansion.LyricLine
import com.example.dynamicisland.ai.expansion.LyricsCompanion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.LinkedHashMap

data class TimedWord(
    val timestampMs: Long,
    val word: String
)

data class ParsedSyncedTrack(
    val lines: List<LyricLine>,
    val wordLines: Map<Long, List<TimedWord>> = emptyMap(),
    val isTimestamped: Boolean = false,
    val source: String = "metadata"
)

data class SyncedLyricFrame(
    val lineText: String,
    val activeWordIndex: Int,
    val isTimestamped: Boolean
)

/**
 * Resolves real timestamped synced lyrics for YouTube, YT Music, Spotify, Samsung Music,
 * and other media players:
 *  1. Prefers lyrics supplied directly in Android MediaMetadata (including enhanced LRC word tags).
 *  2. Falls back to the free, public, no-API-key LRCLIB synced-lyrics endpoint (https://lrclib.net).
 * Never fabricates lyrics; returns null when unavailable or offline.
 */
class SyncedLyricsResolver {

    private val cache = object : LinkedHashMap<String, ParsedSyncedTrack?>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ParsedSyncedTrack?>?): Boolean = size > 40
    }
    private val cacheLock = Any()

    fun parseLocal(rawLyrics: String?, source: String = "metadata"): ParsedSyncedTrack? {
        if (rawLyrics.isNullOrBlank()) return null
        val enhancedWords = parseEnhancedWordLines(rawLyrics)
        val sanitizedForLines = if (enhancedWords.isNotEmpty()) {
            rawLyrics.replace(ENHANCED_WORD_TAG_REGEX, "")
        } else {
            rawLyrics
        }
        val lines = LyricsCompanion.parse(sanitizedForLines)
        if (lines.isEmpty()) return null
        val hasTimestamps = lines.any { it.timestampMs >= 0L }
        return ParsedSyncedTrack(
            lines = lines,
            wordLines = enhancedWords,
            isTimestamped = hasTimestamps,
            source = source
        )
    }

    fun getCached(title: String, artist: String, durationMs: Long): ParsedSyncedTrack? {
        val key = cacheKey(title, artist, durationMs)
        return synchronized(cacheLock) { cache[key] }
    }

    fun hasCached(title: String, artist: String, durationMs: Long): Boolean {
        val key = cacheKey(title, artist, durationMs)
        return synchronized(cacheLock) { cache.containsKey(key) }
    }

    suspend fun fetchFromLrcLib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): ParsedSyncedTrack? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanTrackTitle(title)
        if (cleanTitle.isBlank()) return@withContext null
        val cleanArtist = cleanArtistName(artist)
        val key = cacheKey(title, artist, durationMs)

        synchronized(cacheLock) {
            if (cache.containsKey(key)) return@withContext cache[key]
        }

        val durationSec = if (durationMs > 0L) (durationMs / 1000L).toInt() else 0
        var resolved: ParsedSyncedTrack? = null

        // Attempt 1: exact match via /api/get when artist & duration are known
        if (cleanArtist.isNotBlank()) {
            val url = buildString {
                append("https://lrclib.net/api/get?track_name=")
                append(enc(cleanTitle))
                append("&artist_name=")
                append(enc(cleanArtist))
                if (album.isNotBlank()) {
                    append("&album_name=").append(enc(album))
                }
                if (durationSec in 15..1200) {
                    append("&duration=").append(durationSec)
                }
            }
            resolved = httpGet(url)?.let { body ->
                runCatching { parseLrcLibObject(JSONObject(body)) }.getOrNull()
            }
        }

        // Attempt 2: flexible search (helps YouTube / YT Music titles with suffixes or channel names)
        if (resolved == null) {
            val query = if (cleanArtist.isNotBlank()) "$cleanTitle $cleanArtist" else cleanTitle
            val searchUrl = "https://lrclib.net/api/search?q=${enc(query)}"
            resolved = httpGet(searchUrl)?.let { body ->
                runCatching {
                    val arr = JSONArray(body)
                    pickBestSearchResult(arr, durationSec)
                }.getOrNull()
            }
        }

        synchronized(cacheLock) {
            cache[key] = resolved
        }
        resolved
    }

    private fun parseLrcLibObject(obj: JSONObject): ParsedSyncedTrack? {
        val synced = obj.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        if (synced != null) {
            parseLocal(synced, source = "lrclib")?.let { return it }
        }
        val plain = obj.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        if (plain != null) {
            return parseLocal(plain, source = "lrclib")
        }
        return null
    }

    private fun pickBestSearchResult(arr: JSONArray, targetDurationSec: Int): ParsedSyncedTrack? {
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        val count = arr.length().coerceAtMost(8)
        for (i in 0 until count) {
            val obj = arr.optJSONObject(i) ?: continue
            val hasSynced = !obj.optString("syncedLyrics", "").isNullOrBlank() &&
                obj.optString("syncedLyrics") != "null"
            val itemDur = obj.optDouble("duration", 0.0).toInt()
            var score = if (hasSynced) 100 else 0
            if (targetDurationSec > 0 && itemDur > 0) {
                val diff = kotlin.math.abs(itemDur - targetDurationSec)
                score -= diff.coerceAtMost(60)
            }
            if (score > bestScore) {
                bestScore = score
                bestObj = obj
            }
        }
        return bestObj?.let { parseLrcLibObject(it) }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "OGIsland/1.0 (Android Synced Lyrics)")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private val ENHANCED_LINE_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        private val ENHANCED_WORD_TAG_REGEX = Regex("""<(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?>""")
        private val TITLE_NOISE_REGEX = Regex(
            """\s*[\(\[](official\s*(music\s*)?video|official\s*audio|lyric\s*video|lyrics|4k|hd|mv|visualizer|full\s*song|audio|video)[\)\]]\s*""",
            RegexOption.IGNORE_CASE
        )

        fun resolveFrame(
            track: ParsedSyncedTrack?,
            positionMs: Long,
            durationMs: Long,
            syncOffsetMs: Long = 0L
        ): SyncedLyricFrame? {
            if (track == null || track.lines.isEmpty()) return null
            if (!track.isTimestamped) {
                val text = track.lines.first().text.take(90)
                return SyncedLyricFrame(text, activeWordIndex = -1, isTimestamped = false)
            }
            val targetMs = (positionMs + syncOffsetMs).coerceAtLeast(0L)
            val idx = track.lines.indexOfLast { it.timestampMs <= targetMs }
            if (idx < 0) return null
            val current = track.lines[idx]
            val words = current.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return null

            // Prefer real per-word timestamps if the LRC provides <mm:ss.xx> tags
            val timedWords = track.wordLines[current.timestampMs]
            val wordIndex = if (!timedWords.isNullOrEmpty()) {
                timedWords.indexOfLast { it.timestampMs <= targetMs }.coerceIn(0, (words.size - 1).coerceAtLeast(0))
            } else {
                val nextStart = track.lines.getOrNull(idx + 1)?.timestampMs
                    ?: durationMs.takeIf { it > current.timestampMs }
                    ?: (current.timestampMs + 4000L)
                val lineSpan = (nextStart - current.timestampMs).coerceIn(600L, 12_000L)
                val frac = ((targetMs - current.timestampMs).toFloat() / lineSpan.toFloat()).coerceIn(0f, 0.999f)
                (frac * words.size).toInt().coerceIn(0, words.size - 1)
            }

            return SyncedLyricFrame(
                lineText = current.text.take(110),
                activeWordIndex = wordIndex,
                isTimestamped = true
            )
        }

        fun parseEnhancedWordLines(rawLyrics: String): Map<Long, List<TimedWord>> {
            val map = mutableMapOf<Long, List<TimedWord>>()
            rawLyrics.lineSequence().forEach { line ->
                val match = ENHANCED_LINE_REGEX.matchEntire(line.trim()) ?: return@forEach
                val body = match.groupValues[4]
                val wordMatches = ENHANCED_WORD_TAG_REGEX.findAll(body).toList()
                if (wordMatches.isEmpty()) return@forEach
                val lineTs = parseTimestamp(match.groupValues[1], match.groupValues[2], match.groupValues[3])
                val timed = mutableListOf<TimedWord>()
                wordMatches.forEachIndexed { idx, wm ->
                    val ts = parseTimestamp(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3])
                    val start = wm.range.last + 1
                    val end = wordMatches.getOrNull(idx + 1)?.range?.first ?: body.length
                    val word = body.substring(start, end).trim()
                    if (word.isNotEmpty()) {
                        timed.add(TimedWord(ts, word))
                    }
                }
                if (timed.isNotEmpty()) map[lineTs] = timed
            }
            return map
        }

        fun cleanTrackTitle(raw: String): String {
            return raw.replace(TITLE_NOISE_REGEX, " ")
                .substringBefore(" | ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun cleanArtistName(raw: String): String {
            return raw.replace(" - Topic", "", ignoreCase = true)
                .replace("VEVO", "", ignoreCase = true)
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun parseTimestamp(minStr: String, secStr: String, fracStr: String): Long {
            val min = minStr.toLongOrNull() ?: 0L
            val sec = secStr.toLongOrNull() ?: 0L
            val ms = when (fracStr.length) {
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                3 -> fracStr.toLongOrNull() ?: 0L
                else -> 0L
            }
            return (min * 60 + sec) * 1000L + ms
        }

        private fun cacheKey(title: String, artist: String, durationMs: Long): String {
            val durBucket = if (durationMs > 0L) (durationMs / 5000L) else 0L
            return "${cleanTrackTitle(title).lowercase()}|${cleanArtistName(artist).lowercase()}|$durBucket"
        }

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}
