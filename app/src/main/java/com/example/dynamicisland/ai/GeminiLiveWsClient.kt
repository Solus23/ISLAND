package com.example.dynamicisland.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

enum class LiveConnectionState {
    IDLE,
    CONNECTING,
    LISTENING,
    SPEAKING,
    ERROR
}

data class GeminiLiveUiState(
    val connectionState: LiveConnectionState = LiveConnectionState.IDLE,
    val isMuted: Boolean = false,
    val isVisionEnabled: Boolean = false,
    val isVisionPaused: Boolean = false,
    val micLevel: Float = 0f,
    val liveCaption: String = "",
    val lastError: String? = null,
    val toolLog: List<String> = emptyList()
)

/**
 * Real bidirectional Gemini Live WebSocket client (`BidiGenerateContent`):
 * - 16 kHz PCM mono uplink from AudioRecord
 * - 24 kHz PCM mono downlink to AudioTrack with barge-in interrupt flush
 * - Optional ~1 fps JPEG Live Vision frames from CameraX
 * - Mid-session tool execution via [GeminiDeviceToolExecutor]
 */
class GeminiLiveWsClient(
    private val keyStore: SecureApiKeyStore,
    private val toolExecutor: GeminiDeviceToolExecutor,
    private val activityManager: IslandActivityManager,
    private val prefsProvider: () -> IslandPreferences,
    private val scope: CoroutineScope,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
) {
    private val _state = MutableStateFlow(GeminiLiveUiState())
    val state: StateFlow<GeminiLiveUiState> = _state.asStateFlow()

    private var webSocket: WebSocket? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var captureJob: Job? = null
    private var lastFrameSentMs: Long = 0L

    fun startSession(enableVision: Boolean) {
        val apiKey = keyStore.getApiKey()?.trim().orEmpty()
        if (apiKey.isEmpty()) {
            _state.update {
                it.copy(
                    connectionState = LiveConnectionState.ERROR,
                    lastError = "Add your Gemini API key in AI Agent settings first."
                )
            }
            return
        }
        stopSession()
        WakeWordService.pauseForExternalMic()

        val modelName = prefsProvider().aiLiveModel
            .trim()
            .removePrefix("models/")
            .ifBlank { GeminiRestClient.DEFAULT_LIVE_MODEL }

        _state.value = GeminiLiveUiState(
            connectionState = LiveConnectionState.CONNECTING,
            isVisionEnabled = enableVision,
            liveCaption = if (enableVision) "Connecting Live Vision…" else "Connecting Live Voice…"
        )
        publishIslandCard()

        val wsUrl = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$apiKey"
        val request = Request.Builder().url(wsUrl).build()

        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val setup = JSONObject().put(
                    "setup",
                    JSONObject().apply {
                        put("model", "models/$modelName")
                        put(
                            "generationConfig",
                            JSONObject()
                                .put("responseModalities", JSONArray().put("AUDIO"))
                        )
                        put(
                            "systemInstruction",
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", GeminiDeviceToolExecutor.SYSTEM_INSTRUCTION))
                            )
                        )
                        put(
                            "tools",
                            JSONArray().put(JSONObject().put("functionDeclarations", GeminiDeviceToolExecutor.toolDeclarations()))
                        )
                    }
                )
                webSocket.send(setup.toString())
                initAudioTrack()
                startMicCapture()
                _state.update {
                    it.copy(
                        connectionState = LiveConnectionState.LISTENING,
                        liveCaption = if (enableVision) "Live Vision ready — talk naturally" else "Live Voice ready — talk naturally",
                        lastError = null
                    )
                }
                publishIslandCard()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleServerFrame(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val safeMsg = (t.message ?: "Live WebSocket connection failed")
                    .replace(apiKey, "[REDACTED]")
                _state.update {
                    it.copy(
                        connectionState = LiveConnectionState.ERROR,
                        lastError = safeMsg
                    )
                }
                releaseAudio()
                publishIslandCard()
                WakeWordService.resumeAfterExternalMic()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                releaseAudio()
                _state.update {
                    it.copy(
                        connectionState = LiveConnectionState.IDLE,
                        micLevel = 0f
                    )
                }
                activityManager.removeActivity(GeminiAgentEngine.AI_ACTIVITY_ID)
                WakeWordService.resumeAfterExternalMic()
            }
        })
    }

    fun stopSession() {
        captureJob?.cancel()
        captureJob = null
        runCatching { webSocket?.close(1000, "User ended session") }
        webSocket = null
        releaseAudio()
        _state.update {
            it.copy(
                connectionState = LiveConnectionState.IDLE,
                isVisionEnabled = false,
                micLevel = 0f
            )
        }
        activityManager.removeActivity(GeminiAgentEngine.AI_ACTIVITY_ID)
        WakeWordService.resumeAfterExternalMic()
    }

    fun toggleMute() {
        _state.update { it.copy(isMuted = !it.isMuted) }
        publishIslandCard()
    }

    fun toggleVisionEnabled() {
        _state.update { it.copy(isVisionEnabled = !it.isVisionEnabled, isVisionPaused = false) }
        publishIslandCard()
    }

    fun toggleVisionPaused() {
        _state.update { it.copy(isVisionPaused = !it.isVisionPaused) }
        publishIslandCard()
    }

    /** Sends a JPEG frame at ~1 fps when Live Vision is active and unpaused. */
    fun sendVisionFrame(jpegBytes: ByteArray) {
        val current = _state.value
        if (!current.isVisionEnabled || current.isVisionPaused) return
        if (current.connectionState != LiveConnectionState.LISTENING &&
            current.connectionState != LiveConnectionState.SPEAKING
        ) return
        val now = System.currentTimeMillis()
        if (now - lastFrameSentMs < 950L) return
        lastFrameSentMs = now

        val socket = webSocket ?: return
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val frame = JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "mediaChunks",
                JSONArray().put(
                    JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", b64)
                )
            )
        )
        socket.send(frame.toString())
    }

    @SuppressLint("MissingPermission")
    private fun startMicCapture() {
        captureJob?.cancel()
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                INPUT_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        }.getOrNull() ?: return

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            return
        }
        audioRecord = recorder
        recorder.startRecording()

        captureJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(3200) // ~100ms at 16kHz 16-bit mono
            while (isActive && audioRecord === recorder) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val rms = computeRms(buffer, read)
                    val level = if (_state.value.isMuted) 0f else (rms / 6500f).coerceIn(0f, 1f)
                    _state.update { it.copy(micLevel = level) }
                    if (!_state.value.isMuted) {
                        val b64 = Base64.encodeToString(buffer, 0, read, Base64.NO_WRAP)
                        val chunk = JSONObject().put(
                            "realtimeInput",
                            JSONObject().put(
                                "mediaChunks",
                                JSONArray().put(
                                    JSONObject()
                                        .put("mimeType", "audio/pcm;rate=16000")
                                        .put("data", b64)
                                )
                            )
                        )
                        webSocket?.send(chunk.toString())
                    }
                }
            }
        }
    }

    private fun initAudioTrack() {
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)
        audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(OUTPUT_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .also { it.play() }
        }.getOrNull()
    }

    private fun handleServerFrame(raw: String) {
        runCatching {
            val root = JSONObject(raw)
            val serverContent = root.optJSONObject("serverContent")
            if (serverContent != null) {
                if (serverContent.optBoolean("interrupted", false)) {
                    runCatching {
                        audioTrack?.pause()
                        audioTrack?.flush()
                        audioTrack?.play()
                    }
                    _state.update { it.copy(connectionState = LiveConnectionState.LISTENING) }
                    publishIslandCard()
                }
                val modelTurn = serverContent.optJSONObject("modelTurn")
                val parts = modelTurn?.optJSONArray("parts")
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        val inline = part.optJSONObject("inlineData")
                        if (inline != null && inline.optString("mimeType").startsWith("audio/")) {
                            val pcmBytes = Base64.decode(inline.optString("data"), Base64.DEFAULT)
                            audioTrack?.write(pcmBytes, 0, pcmBytes.size)
                            if (_state.value.connectionState != LiveConnectionState.SPEAKING) {
                                _state.update { it.copy(connectionState = LiveConnectionState.SPEAKING) }
                                publishIslandCard()
                            }
                        }
                        val txt = part.optString("text")
                        if (txt.isNotBlank()) {
                            _state.update { it.copy(liveCaption = txt.trim().take(180)) }
                            publishIslandCard()
                        }
                    }
                }
                if (serverContent.optBoolean("turnComplete", false)) {
                    _state.update { it.copy(connectionState = LiveConnectionState.LISTENING) }
                    publishIslandCard()
                }
            }

            val toolCall = root.optJSONObject("toolCall")
            val fnCalls = toolCall?.optJSONArray("functionCalls")
            if (fnCalls != null && fnCalls.length() > 0) {
                val responses = JSONArray()
                val summaries = mutableListOf<String>()
                for (i in 0 until fnCalls.length()) {
                    val fc = fnCalls.optJSONObject(i) ?: continue
                    val id = fc.optString("id")
                    val name = fc.optString("name")
                    val args = fc.optJSONObject("args") ?: JSONObject()
                    val result = toolExecutor.execute(GeminiFunctionCall(name = name, args = args))
                    summaries.add(result.summary)
                    responses.put(
                        JSONObject()
                            .put("id", id)
                            .put("name", name)
                            .put("response", result.responseJson)
                    )
                }
                _state.update { it.copy(toolLog = (summaries + it.toolLog).take(12)) }
                val reply = JSONObject().put("toolResponse", JSONObject().put("functionResponses", responses))
                webSocket?.send(reply.toString())
                publishIslandCard()
            }
        }
    }

    private fun releaseAudio() {
        captureJob?.cancel()
        captureJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
    }

    private fun publishIslandCard() {
        val st = _state.value
        val label = when (st.connectionState) {
            LiveConnectionState.CONNECTING -> "Live Connecting"
            LiveConnectionState.LISTENING -> if (st.isVisionEnabled && !st.isVisionPaused) "Live Vision" else "Live Listening"
            LiveConnectionState.SPEAKING -> "Gemini Speaking"
            LiveConnectionState.ERROR -> "Live Error"
            LiveConnectionState.IDLE -> return
        }
        activityManager.upsertActivity(
            IslandActivity.AiAssistantActivity(
                id = GeminiAgentEngine.AI_ACTIVITY_ID,
                statusLabel = label,
                replySummary = st.lastError ?: st.liveCaption,
                executedTools = st.toolLog.take(3),
                isListening = st.connectionState == LiveConnectionState.LISTENING,
                isLiveSession = true,
                isMuted = st.isMuted,
                isVisionActive = st.isVisionEnabled && !st.isVisionPaused,
                micLevel = st.micLevel,
                updatedAtMs = System.currentTimeMillis()
            ),
            selectImmediately = true
        )
    }

    private fun computeRms(bytes: ByteArray, length: Int): Float {
        var sum = 0.0
        var samples = 0
        var i = 0
        while (i + 1 < length) {
            val sample = (bytes[i + 1].toInt() shl 8) or (bytes[i].toInt() and 0xFF)
            sum += sample * sample.toDouble()
            samples++
            i += 2
        }
        return if (samples > 0) sqrt(sum / samples).toFloat() else 0f
    }

    companion object {
        private const val INPUT_SAMPLE_RATE = 16000
        private const val OUTPUT_SAMPLE_RATE = 24000
    }
}
