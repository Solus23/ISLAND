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
    val wordProgress: Float = 0f,
    val nextLineText: String? = null,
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

        // Attempt 2: flexible search (helps YouTube / YT Music titles with suffixes or "Artist - Title")
        if (resolved == null) {
            val (splitArtist, splitTitle) = splitDashArtistTitle(cleanTitle)
            val effectiveTitle = splitTitle.ifBlank { cleanTitle }
            val effectiveArtist = cleanArtist.ifBlank { splitArtist }
            val query = if (effectiveArtist.isNotBlank()) "$effectiveTitle $effectiveArtist" else effectiveTitle
            val searchUrl = "https://lrclib.net/api/search?q=${enc(query)}"
            resolved = httpGet(searchUrl)?.let { body ->
                runCatching {
                    val arr = JSONArray(body)
                    pickBestSearchResult(arr, effectiveTitle, effectiveArtist, durationSec)
                }.getOrNull()
            }

            // Attempt 3: title-only fallback if channel name / feat. hurt the query
            if (resolved == null && effectiveArtist.isNotBlank()) {
                val fallbackUrl = "https://lrclib.net/api/search?q=${enc(effectiveTitle)}"
                resolved = httpGet(fallbackUrl)?.let { body ->
                    runCatching {
                        val arr = JSONArray(body)
                        pickBestSearchResult(arr, effectiveTitle, effectiveArtist, durationSec)
                    }.getOrNull()
                }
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

    private fun pickBestSearchResult(
        arr: JSONArray,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Int
    ): ParsedSyncedTrack? {
        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        val normTitle = normalizeForMatch(targetTitle)
        val normArtist = normalizeForMatch(targetArtist)
        val count = arr.length().coerceAtMost(12)
        for (i in 0 until count) {
            val obj = arr.optJSONObject(i) ?: continue
            val itemSynced = obj.optString("syncedLyrics", "")
            val hasSynced = itemSynced.isNotBlank() && itemSynced != "null"
            val itemTitle = normalizeForMatch(obj.optString("trackName", obj.optString("name", "")))
            val itemArtist = normalizeForMatch(obj.optString("artistName", ""))
            val itemDur = obj.optDouble("duration", 0.0).toInt()

            var score = if (hasSynced) 120 else 0
            // Title similarity (critical to avoid matching wrong songs with similar lengths)
            score += when {
                normTitle.isNotEmpty() && itemTitle == normTitle -> 90
                normTitle.isNotEmpty() && (itemTitle.contains(normTitle) || normTitle.contains(itemTitle)) -> 55
                else -> tokenOverlapScore(normTitle, itemTitle, maxPoints = 45)
            }
            // Artist similarity
            if (normArtist.isNotEmpty()) {
                score += when {
                    itemArtist == normArtist -> 60
                    itemArtist.contains(normArtist) || normArtist.contains(itemArtist) -> 36
                    else -> tokenOverlapScore(normArtist, itemArtist, maxPoints = 25)
                }
            }
            // Duration closeness
            if (targetDurationSec > 0 && itemDur > 0) {
                val diff = kotlin.math.abs(itemDur - targetDurationSec)
                score -= (diff * 2).coerceAtMost(70)
            }
            if (score > bestScore) {
                bestScore = score
                bestObj = obj
            }
        }
        return if (bestScore >= 60) bestObj?.let { parseLrcLibObject(it) } else null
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
                val next = track.lines.getOrNull(1)?.text?.take(90)
                return SyncedLyricFrame(text, activeWordIndex = -1, wordProgress = 0f, nextLineText = next, isTimestamped = false)
            }
            val targetMs = (positionMs + syncOffsetMs).coerceAtLeast(0L)
            val idx = track.lines.indexOfLast { it.timestampMs <= targetMs }
            if (idx < 0) return null
            val current = track.lines[idx]
            val nextLine = track.lines.getOrNull(idx + 1)
            val words = current.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return null

            val nextStart = nextLine?.timestampMs
                ?: durationMs.takeIf { it > current.timestampMs }
                ?: (current.timestampMs + estimateNaturalLineMs(words))
            val rawLineSpan = (nextStart - current.timestampMs).coerceIn(400L, 20_000L)

            // Prefer exact per-word timestamps if the LRC provides <mm:ss.xx> tags
            val timedWords = track.wordLines[current.timestampMs]
            val (wordIndex, wordProgress) = if (!timedWords.isNullOrEmpty()) {
                val lastIdx = timedWords.indexOfLast { it.timestampMs <= targetMs }
                    .coerceIn(0, (timedWords.size - 1).coerceAtLeast(0))
                val wStart = timedWords[lastIdx].timestampMs
                val wEnd = timedWords.getOrNull(lastIdx + 1)?.timestampMs ?: nextStart
                val wSpan = (wEnd - wStart).coerceAtLeast(80L)
                val prog = ((targetMs - wStart).toFloat() / wSpan.toFloat()).coerceIn(0f, 1f)
                lastIdx.coerceIn(0, (words.size - 1).coerceAtLeast(0)) to prog
            } else {
                // Syllable + punctuation-pause weighted distribution capped to natural vocal phrase duration
                // so trailing instrumental gaps don't stretch words into slow motion.
                val naturalCapMs = (estimateNaturalLineMs(words) * 1.38f).toLong().coerceAtLeast(1400L)
                val vocalSpanMs = minOf(rawLineSpan, naturalCapMs).coerceAtLeast(450L)
                val weights = FloatArray(words.size) { estimateWordTimingWeight(words[it]) }
                val totalWeight = weights.sum().coerceAtLeast(1f)
                val elapsedMs = (targetMs - current.timestampMs).coerceAtLeast(0L)
                if (elapsedMs >= vocalSpanMs) {
                    (words.size - 1) to 1f
                } else {
                    var acc = 0f
                    var resolvedIdx = 0
                    var resolvedProg = 0f
                    val progressInPhrase = elapsedMs.toFloat() / vocalSpanMs.toFloat()
                    for (i in weights.indices) {
                        val wFrac = weights[i] / totalWeight
                        if (progressInPhrase <= acc + wFrac || i == weights.lastIndex) {
                            resolvedIdx = i
                            resolvedProg = ((progressInPhrase - acc) / wFrac.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                            break
                        }
                        acc += wFrac
                    }
                    resolvedIdx to resolvedProg
                }
            }

            return SyncedLyricFrame(
                lineText = current.text.take(120),
                activeWordIndex = wordIndex,
                wordProgress = wordProgress,
                nextLineText = nextLine?.text?.take(100),
                isTimestamped = true
            )
        }

        private fun estimateWordTimingWeight(word: String): Float {
            val cleaned = word.lowercase().filter { it.isLetterOrDigit() }
            if (cleaned.isEmpty()) return 0.5f
            val vowelGroups = Regex("[aeiouy]+").findAll(cleaned).count().coerceAtLeast(1)
            val lengthBonus = (cleaned.length * 0.14f)
            val pauseBonus = when {
                word.endsWith("...") || word.endsWith("…") -> 1.1f
                word.endsWith(".") || word.endsWith("!") || word.endsWith("?") -> 0.85f
                word.endsWith(",") || word.endsWith(";") || word.endsWith(":") || word.endsWith("—") -> 0.55f
                else -> 0f
            }
            return (0.45f + vowelGroups * 0.65f + lengthBonus + pauseBonus).coerceIn(0.45f, 4.2f)
        }

        private fun estimateNaturalLineMs(words: List<String>): Long {
            val totalSyllables = words.sumOf { w ->
                val cleaned = w.lowercase().filter { it.isLetterOrDigit() }
                Regex("[aeiouy]+").findAll(cleaned).count().coerceAtLeast(1)
            }
            // Average singing pace ~280ms per syllable + 140ms breathing lead/trail
            return (totalSyllables * 285L + 350L).coerceIn(1200L, 9500L)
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
                .replace(Regex("""\s*(?:feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun splitDashArtistTitle(title: String): Pair<String, String> {
            val sep = listOf(" - ", " — ", " – ").firstOrNull { title.contains(it) } ?: return "" to title
            val parts = title.split(sep, limit = 2)
            return if (parts.size == 2 && parts[0].length in 2..36 && parts[1].length >= 2) {
                parts[0].trim() to parts[1].trim()
            } else {
                "" to title
            }
        }

        private fun normalizeForMatch(s: String): String {
            return s.lowercase()
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun tokenOverlapScore(target: String, candidate: String, maxPoints: Int): Int {
            if (target.isBlank() || candidate.isBlank()) return 0
            val a = target.split(" ").filter { it.length >= 2 }.toSet()
            val b = candidate.split(" ").filter { it.length >= 2 }.toSet()
            if (a.isEmpty() || b.isEmpty()) return 0
            val overlap = a.intersect(b).size.toFloat() / a.size.toFloat()
            return (overlap * maxPoints).toInt()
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
