package com.example.dynamicisland.integrations

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.utils.ColorExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MediaIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager,
    private val scope: CoroutineScope
) {
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val listenerComponent =
        ComponentName(context, IslandNotificationListenerService::class.java)

    private var enabled = true
    private var showLyrics = true
    private var registered = false
    private var activeController: MediaController? = null
    private var progressJob: Job? = null
    private var lyricsFetchJob: Job? = null
    private var sleepTimerJob: Job? = null
    private val lyricsResolver = SyncedLyricsResolver()
    private var activeTrackKey: String? = null
    @Volatile
    private var activeParsedLyrics: ParsedSyncedTrack? = null
    @Volatile
    private var localShuffleOn: Boolean = false
    @Volatile
    private var localRepeatMode: Int = 0 // 0=off, 1=all, 2=one
    @Volatile
    private var sleepTimerRemainingSec: Int = 0

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromController(activeController)
        }

        override fun onSessionDestroyed() {
            detachActiveController()
            refreshActiveSessions()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleSessionsChanged(controllers.orEmpty())
    }

    fun start() {
        val manager = mediaSessionManager ?: return
        if (registered) return
        runCatching {
            manager.addOnActiveSessionsChangedListener(
                sessionsListener,
                listenerComponent,
                Handler(Looper.getMainLooper())
            )
            registered = true
            refreshActiveSessions()
        }
    }

    fun stop() {
        progressJob?.cancel()
        detachActiveController()
        val manager = mediaSessionManager
        if (registered && manager != null) {
            runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        }
        registered = false
        activityManager.removeByType(ActivityType.MEDIA)
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            progressJob?.cancel()
            lyricsFetchJob?.cancel()
            activityManager.removeByType(ActivityType.MEDIA)
        } else {
            refreshActiveSessions()
        }
    }

    fun setShowLyrics(enabled: Boolean) {
        showLyrics = enabled
        if (!enabled) {
            lyricsFetchJob?.cancel()
            activeParsedLyrics = null
        } else {
            publishFromController(activeController)
        }
    }

    fun refreshActiveSessions() {
        val manager = mediaSessionManager ?: return
        if (!enabled) return
        val controllers = runCatching {
            manager.getActiveSessions(listenerComponent)
        }.getOrNull() ?: return
        handleSessionsChanged(controllers)
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun performCustomAction(actionId: String) {
        if (actionId.isBlank()) return
        runCatching {
            activeController?.transportControls?.sendCustomAction(actionId, null)
        }
    }

    fun toggleShuffle(): Boolean {
        val controller = activeController
        val shuffleAction = controller?.playbackState?.customActions?.firstOrNull { ca ->
            val n = "${ca.action} ${ca.name}".lowercase()
            n.contains("shuffle")
        }
        localShuffleOn = !localShuffleOn
        if (shuffleAction != null && controller != null) {
            runCatching { controller.transportControls.sendCustomAction(shuffleAction.action, null) }
            publishFromController(controller)
            return true
        }
        publishFromController(controller)
        return false
    }

    fun cycleRepeatMode(): Int {
        val controller = activeController
        val repeatAction = controller?.playbackState?.customActions?.firstOrNull { ca ->
            val n = "${ca.action} ${ca.name}".lowercase()
            n.contains("repeat") || n.contains("loop")
        }
        localRepeatMode = (localRepeatMode + 1) % 3
        if (repeatAction != null && controller != null) {
            runCatching { controller.transportControls.sendCustomAction(repeatAction.action, null) }
        }
        publishFromController(controller)
        return localRepeatMode
    }

    fun skipToQueueItem(queueId: Long) {
        val controller = activeController ?: return
        runCatching { controller.transportControls.skipToQueueItem(queueId) }
    }

    fun playQueueItemByQuery(query: String): Boolean {
        val controller = activeController ?: return false
        val q = query.trim().lowercase()
        if (q.isEmpty()) return false
        val match = controller.queue.orEmpty().firstOrNull { item ->
            val t = item.description.title?.toString()?.lowercase().orEmpty()
            val s = item.description.subtitle?.toString()?.lowercase().orEmpty()
            t.contains(q) || s.contains(q)
        } ?: return false
        runCatching { controller.transportControls.skipToQueueItem(match.queueId) }
        return true
    }

    fun cycleSleepTimer(): Int {
        val nextMinutes = when {
            sleepTimerRemainingSec <= 0 -> 15
            sleepTimerRemainingSec <= 15 * 60 -> 30
            sleepTimerRemainingSec <= 30 * 60 -> 45
            sleepTimerRemainingSec <= 45 * 60 -> 60
            else -> 0
        }
        setSleepTimerMinutes(nextMinutes)
        return nextMinutes
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepTimerRemainingSec = 0
            publishFromController(activeController)
            return
        }
        sleepTimerRemainingSec = minutes * 60
        publishFromController(activeController)
        sleepTimerJob = scope.launch {
            while (isActive && sleepTimerRemainingSec > 0) {
                delay(1000L)
                sleepTimerRemainingSec = (sleepTimerRemainingSec - 1).coerceAtLeast(0)
                if (sleepTimerRemainingSec == 0) {
                    activeController?.transportControls?.pause()
                }
                publishSleepTimerTick()
            }
        }
    }

    private fun publishSleepTimerTick() {
        val pkg = activeController?.packageName ?: return
        val currentState = activityManager.uiState.value.activities
            .filterIsInstance<IslandActivity.MediaPlayback>()
            .firstOrNull { it.id == "media_$pkg" } ?: return
        activityManager.upsertActivity(
            currentState.copy(
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    /**
     * Searches and plays a song inside the active or requested music app
     * (Spotify, Samsung Music, YT Music, YouTube) using real Android intents.
     * Falls back to queue skipping if a matching song is already queued.
     */
    fun searchAndPlaySong(query: String, targetAppName: String? = null): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return "Empty song query"
        // If user didn't request a specific different app and it's in the live queue, jump right to it!
        if (targetAppName.isNullOrBlank() && playQueueItemByQuery(trimmed)) {
            return "Playing '$trimmed' from queue"
        }
        val targetPkg = resolveTargetMediaPackage(targetAppName)
        // 1. Direct MediaStore play-from-search intent for supported players (Spotify, Samsung Music, YT Music, YouTube)
        val searchIntent = android.content.Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, trimmed)
            putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            if (!targetPkg.isNullOrBlank()) setPackage(targetPkg)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(searchIntent) }.isSuccess) {
            return "Searching & playing '$trimmed'"
        }
        // 2. App-specific deep-link search URI fallback
        val encoded = android.net.Uri.encode(trimmed)
        val fallbackUri = when {
            targetPkg?.contains("spotify") == true -> "spotify:search:$encoded"
            targetPkg?.contains("youtube.music") == true -> "https://music.youtube.com/search?q=$encoded"
            targetPkg?.contains("youtube") == true -> "https://www.youtube.com/results?search_query=$encoded"
            else -> null
        }
        if (fallbackUri != null) {
            val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(fallbackUri)).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(viewIntent) }.isSuccess) {
                return "Opened search for '$trimmed'"
            }
        }
        // 3. Generic implicit play-from-search fallback
        val genericIntent = android.content.Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, trimmed)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(genericIntent) }.isSuccess) {
            "Searching music players for '$trimmed'"
        } else {
            "No compatible music player found for '$trimmed'"
        }
    }

    private fun resolveTargetMediaPackage(targetAppName: String?): String? {
        val lower = targetAppName?.trim()?.lowercase().orEmpty()
        return when {
            lower.contains("spotify") -> "com.spotify.music"
            lower.contains("samsung") -> "com.sec.android.app.music"
            lower.contains("yt music") || lower.contains("youtube music") -> "com.google.android.apps.youtube.music"
            lower.contains("youtube") -> "com.google.android.youtube"
            else -> activeController?.packageName
        }
    }

    fun openMediaApp() {
        val pkg = activeController?.packageName ?: return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launchIntent) }
    }

    private fun handleSessionsChanged(controllers: List<MediaController>) {
        if (!enabled) return
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        }

        if (preferred == null) {
            detachActiveController()
            activityManager.removeByType(ActivityType.MEDIA)
            return
        }

        if (activeController?.sessionToken != preferred.sessionToken) {
            detachActiveController()
            activeController = preferred
            preferred.registerCallback(controllerCallback, Handler(Looper.getMainLooper()))
        }
        publishFromController(preferred)
    }

    private fun detachActiveController() {
        progressJob?.cancel()
        lyricsFetchJob?.cancel()
        activeTrackKey = null
        activeParsedLyrics = null
        activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
        activeController = null
    }

    private fun publishFromController(controller: MediaController?) {
        if (!enabled || controller == null) return
        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE

        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            progressJob?.cancel()
            activityManager.removeByType(ActivityType.MEDIA)
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) {
            // Do not fabricate track info when metadata is absent
            return
        }

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val artwork = extractArtwork(metadata)
        val accentArgb = ColorExtractor.extractVibrantAccentArgb(artwork)
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING
        val pkg = controller.packageName
        val appName = resolveAppLabel(pkg)
        val appIcon = IslandNotificationListenerService.resolveAppIcon(context, pkg)
        val position = computeCurrentPosition(playbackState, duration)
        val audioOutput = resolveAudioOutputLabel()
        val favoriteAction = playbackState?.customActions?.firstOrNull { ca ->
            val n = "${ca.action} ${ca.name}".lowercase()
            n.contains("fav") || n.contains("like") || n.contains("heart") || n.contains("save") || n.contains("thumb")
        }
        val shuffleAction = playbackState?.customActions?.firstOrNull { ca ->
            val n = "${ca.action} ${ca.name}".lowercase()
            n.contains("shuffle")
        }
        val repeatAction = playbackState?.customActions?.firstOrNull { ca ->
            val n = "${ca.action} ${ca.name}".lowercase()
            n.contains("repeat") || n.contains("loop")
        }
        val queueEntries = runCatching {
            controller.queue.orEmpty().take(12).mapNotNull { item ->
                val qTitle = item.description.title?.toString()?.trim().orEmpty()
                if (qTitle.isEmpty()) null else IslandActivity.MediaQueueEntry(
                    queueId = item.queueId,
                    title = qTitle,
                    subtitle = item.description.subtitle?.toString()?.trim().orEmpty()
                )
            }
        }.getOrDefault(emptyList())
        val trackKey = "${pkg}|${title.lowercase()}|${artist.lowercase()}|${duration / 5000L}"
        val rawMetadataLyrics = metadata?.getString("android.media.metadata.LYRICS")
            ?: metadata?.getString("com.google.android.music.lyrics")
            ?: metadata?.getString("lyrics")
        if (trackKey != activeTrackKey) {
            activeTrackKey = trackKey
            lyricsFetchJob?.cancel()
            activeParsedLyrics = if (showLyrics) {
                lyricsResolver.parseLocal(rawMetadataLyrics, source = "metadata")
                    ?: lyricsResolver.getCached(title, artist, duration)
            } else {
                null
            }
            if (showLyrics && activeParsedLyrics == null && !lyricsResolver.hasCached(title, artist, duration)) {
                val expectedKey = trackKey
                lyricsFetchJob = scope.launch {
                    val fetched = lyricsResolver.fetchFromLrcLib(title, artist, album, duration)
                    if (activeTrackKey == expectedKey && fetched != null) {
                        activeParsedLyrics = fetched
                        publishFromController(activeController)
                    }
                }
            }
        } else if (showLyrics && activeParsedLyrics == null && !rawMetadataLyrics.isNullOrBlank()) {
            activeParsedLyrics = lyricsResolver.parseLocal(rawMetadataLyrics, source = "metadata")
        }

        val lyricFrame = if (showLyrics) {
            SyncedLyricsResolver.resolveFrame(activeParsedLyrics, position, duration)
        } else null

        activityManager.upsertActivity(
            IslandActivity.MediaPlayback(
                id = "media_$pkg",
                title = title,
                artist = artist,
                album = album,
                appName = appName,
                packageName = pkg,
                isPlaying = isPlaying,
                durationMs = duration,
                positionMs = position,
                artwork = artwork,
                appIcon = appIcon,
                accentColorArgb = accentArgb,
                audioOutputLabel = audioOutput,
                customActionLabel = favoriteAction?.name?.toString(),
                customActionId = favoriteAction?.action,
                shuffleActionId = shuffleAction?.action,
                repeatActionId = repeatAction?.action,
                isShuffleOn = localShuffleOn,
                repeatMode = localRepeatMode,
                sleepTimerRemainingSec = sleepTimerRemainingSec,
                queueItems = queueEntries,
                lyricsLine = lyricFrame?.lineText,
                lyricsWordIndex = lyricFrame?.activeWordIndex ?: -1,
                lyricsWordProgress = lyricFrame?.wordProgress ?: 0f,
                lyricsNextLine = lyricFrame?.nextLineText,
                lyricsIsSynced = lyricFrame?.isTimestamped == true,
                priority = if (isPlaying) ActivityPriority.MEDIUM_HIGH else ActivityPriority.MEDIUM
            )
        )

        if (isPlaying && (duration > 0L || lyricFrame?.isTimestamped == true)) {
            startProgressTicker(controller, duration)
        } else {
            progressJob?.cancel()
        }
    }

    private fun startProgressTicker(controller: MediaController, durationMs: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && enabled && activeController?.sessionToken == controller.sessionToken) {
                val hasSyncedLyrics = showLyrics && activeParsedLyrics?.isTimestamped == true
                delay(if (hasSyncedLyrics) 80L else 1000L)
                val ps = controller.playbackState ?: break
                if (ps.state != PlaybackState.STATE_PLAYING) break
                val currentPos = computeCurrentPosition(ps, durationMs)
                // Support Repeat-One fallback when player doesn't expose its own repeat custom action
                if (localRepeatMode == 2 && durationMs > 2000L && currentPos >= durationMs - 350L) {
                    controller.transportControls.seekTo(0L)
                }
                val currentState = activityManager.uiState.value.activities
                    .filterIsInstance<IslandActivity.MediaPlayback>()
                    .firstOrNull { it.id == "media_${controller.packageName}" } ?: break
                val lyricFrame = if (showLyrics) {
                    SyncedLyricsResolver.resolveFrame(activeParsedLyrics, currentPos, durationMs)
                } else null
                activityManager.upsertActivity(
                    currentState.copy(
                        positionMs = currentPos,
                        sleepTimerRemainingSec = sleepTimerRemainingSec,
                        lyricsLine = lyricFrame?.lineText,
                        lyricsWordIndex = lyricFrame?.activeWordIndex ?: -1,
                        lyricsWordProgress = lyricFrame?.wordProgress ?: 0f,
                        lyricsNextLine = lyricFrame?.nextLineText,
                        lyricsIsSynced = lyricFrame?.isTimestamped == true,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun extractArtwork(metadata: MediaMetadata?): Bitmap? {
        val raw = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: return null
        return if (raw.width > 256 || raw.height > 256) {
            runCatching { Bitmap.createScaledBitmap(raw, 256, 256, true) }.getOrDefault(raw)
        } else {
            raw
        }
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName)
    }

    private fun resolveAudioOutputLabel(): String? {
        val devices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull() ?: return null
        val external = devices.firstOrNull { dev ->
            when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> true
                else -> false
            }
        }
        return when {
            external == null -> "Phone Speaker"
            !external.productName.isNullOrBlank() -> external.productName.toString().take(24)
            external.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || external.type == AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth Audio"
            else -> "Headphones"
        }
    }

    companion object {
        fun computeCurrentPosition(state: PlaybackState?, durationMs: Long): Long {
            if (state == null) return 0L
            val basePos = state.position.coerceAtLeast(0L)
            val computed = if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
                val delta = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
                basePos + (delta * state.playbackSpeed).toLong()
            } else {
                basePos
            }
            return if (durationMs > 0L) computed.coerceIn(0L, durationMs) else computed
        }
    }
}
