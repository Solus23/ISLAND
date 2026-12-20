package com.example.dynamicisland.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class AiActionLogItem(
    val timestampMs: Long = System.currentTimeMillis(),
    val prompt: String,
    val reply: String,
    val tools: List<String> = emptyList(),
    val isError: Boolean = false,
    val providerLabel: String = ""
)

data class GeminiAgentUiState(
    val isListening: Boolean = false,
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val lastReply: String = "",
    val lastError: String? = null,
    val actionLog: List<AiActionLogItem> = emptyList()
)

/**
 * Coordinates push-to-talk SpeechRecognizer capture, multi-turn function calling across
 * Google Gemini, OpenAI-compatible APIs (FreeAI.com, OpenAI, OpenRouter, Groq, DeepSeek,
 * Mistral, Together, xAI, Custom HTTPS), and Anthropic Claude, plus TextToSpeech output.
 */
class GeminiAgentEngine(
    private val context: Context,
    private val keyStore: SecureApiKeyStore,
    private val multiProviderClient: MultiProviderAiClient,
    private val toolExecutor: GeminiDeviceToolExecutor,
    private val activityManager: IslandActivityManager,
    private val prefsProvider: () -> IslandPreferences,
    private val scope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(GeminiAgentUiState())
    val state: StateFlow<GeminiAgentUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var activeJob: Job? = null
    private var onMicReleasedCallback: (() -> Unit)? = null

    fun setOnMicReleased(callback: () -> Unit) {
        onMicReleasedCallback = callback
    }

    fun startVoicePrompt() {
        val provider = activeProvider(prefsProvider())
        val key = keyStore.getApiKey(provider)
        if (key.isNullOrBlank()) {
            val msg = "Add your ${provider.displayName} API key in AI Agent settings first."
            _state.update { it.copy(lastError = msg, isListening = false) }
            publishCard(status = "API Key Needed", reply = msg, listening = false, thinking = false)
            return
        }
        WakeWordService.pauseForExternalMic()
        mainHandler.post {
            stopListeningInternal(notifyRelease = false)
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.update { it.copy(lastError = "Speech recognition unavailable on this device.") }
                onMicReleasedCallback?.invoke()
                return@post
            }
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
                speechRecognizer = it
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update { it.copy(isListening = true, partialTranscript = "", lastError = null) }
                    publishCard(status = "Listening…", listening = true, thinking = false)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    _state.update { it.copy(isListening = false) }
                }

                override fun onError(error: Int) {
                    stopListeningInternal(notifyRelease = true)
                    if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        _state.update { it.copy(lastError = "Voice capture failed (code $error)") }
                    }
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    stopListeningInternal(notifyRelease = false)
                    if (spoken.isNotEmpty()) {
                        submitPrompt(spoken)
                    } else {
                        onMicReleasedCallback?.invoke()
                        WakeWordService.resumeAfterExternalMic()
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _state.update { it.copy(partialTranscript = partial) }
                    if (partial.isNotBlank()) {
                        publishCard(status = "Listening…", transcript = partial, listening = true, thinking = false)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching {
                recognizer.startListening(intent)
            }.onFailure { err ->
                stopListeningInternal(notifyRelease = true)
                _state.update { it.copy(lastError = err.message ?: "Could not start microphone") }
            }
        }
    }

    fun submitPrompt(promptText: String) {
        val cleaned = promptText.trim()
        if (cleaned.isEmpty()) return
        val prefs = prefsProvider()
        val provider = activeProvider(prefs)
        val modelId = activeModelFor(provider, prefs)
        val apiKey = keyStore.getApiKey(provider)
        if (apiKey.isNullOrBlank()) {
            _state.update { it.copy(lastError = "Save your ${provider.displayName} API key first.") }
            return
        }
        val badgeLabel = "${provider.shortLabel} • $modelId"
        activeJob?.cancel()
        activeJob = scope.launch {
            _state.update {
                it.copy(
                    isListening = false,
                    isThinking = true,
                    partialTranscript = cleaned,
                    lastError = null
                )
            }
            publishCard(status = "Thinking…", transcript = cleaned, listening = false, thinking = true)

            val tools = GeminiDeviceToolExecutor.toolDeclarations()
            val messages = mutableListOf<AgentChatMessage>(AgentChatMessage.User(cleaned))
            val executedLabels = mutableListOf<String>()
            var finalReply = ""
            var errorMsg: String? = null

            repeat(MAX_TOOL_ROUNDS) {
                when (
                    val res = multiProviderClient.sendTurn(
                        provider = provider,
                        apiKey = apiKey,
                        modelId = modelId,
                        customBaseUrl = prefs.aiCustomBaseUrl,
                        messages = messages,
                        systemInstruction = GeminiDeviceToolExecutor.SYSTEM_INSTRUCTION,
                        geminiToolDeclarations = tools
                    )
                ) {
                    is MultiProviderTurnResult.ToolCalls -> {
                        messages.add(
                            AgentChatMessage.Assistant(
                                toolCalls = res.calls,
                                rawGeminiContent = res.rawGeminiContent
                            )
                        )
                        val toolResults = mutableListOf<Pair<ProviderToolCall, JSONObject>>()
                        for (call in res.calls) {
                            val exec = toolExecutor.execute(GeminiFunctionCall(name = call.name, args = call.args))
                            executedLabels.add(exec.summary)
                            toolResults.add(call to exec.responseJson)
                        }
                        messages.add(AgentChatMessage.ToolResults(toolResults))
                        publishCard(
                            status = "Running Task…",
                            transcript = cleaned,
                            tools = executedLabels,
                            listening = false,
                            thinking = true
                        )
                    }
                    is MultiProviderTurnResult.Text -> {
                        finalReply = res.message
                        return@repeat
                    }
                    is MultiProviderTurnResult.Error -> {
                        errorMsg = res.message
                        return@repeat
                    }
                }
            }

            if (errorMsg != null) {
                _state.update {
                    it.copy(
                        isThinking = false,
                        lastError = errorMsg,
                        actionLog = (listOf(
                            AiActionLogItem(
                                prompt = cleaned,
                                reply = errorMsg,
                                tools = executedLabels,
                                isError = true,
                                providerLabel = badgeLabel
                            )
                        ) + it.actionLog).take(25)
                    )
                }
                publishCard(status = "AI Error", transcript = cleaned, reply = errorMsg, tools = executedLabels, listening = false, thinking = false)
            } else {
                val reply = finalReply.ifBlank {
                    if (executedLabels.isNotEmpty()) executedLabels.joinToString(". ") else "Done."
                }
                _state.update {
                    it.copy(
                        isThinking = false,
                        lastReply = reply,
                        actionLog = (listOf(
                            AiActionLogItem(
                                prompt = cleaned,
                                reply = reply,
                                tools = executedLabels,
                                providerLabel = badgeLabel
                            )
                        ) + it.actionLog).take(25)
                    )
                }
                publishCard(
                    status = provider.shortLabel,
                    transcript = cleaned,
                    reply = reply,
                    tools = executedLabels,
                    listening = false,
                    thinking = false
                )
                if (prefs.aiSpeakReplies) {
                    speakReply(reply)
                }
            }
            WakeWordService.resumeAfterExternalMic()
        }
    }

    private fun activeProvider(prefs: IslandPreferences): AiProvider =
        AiProvider.fromId(prefs.aiProviderId)

    private fun activeModelFor(provider: AiProvider, prefs: IslandPreferences): String {
        val map = AiProviderUtils.decodeProviderModels(prefs.aiProviderModelsJson)
        val saved = map[provider.id]
        return when {
            !saved.isNullOrBlank() -> saved
            provider == AiProvider.GEMINI -> prefs.aiAgentModel.ifBlank { provider.defaultModel }
            else -> provider.defaultModel
        }
    }

    fun stopAndClearCard() {
        activeJob?.cancel()
        mainHandler.post { stopListeningInternal(notifyRelease = true) }
        runCatching { tts?.stop() }
        _state.update { it.copy(isListening = false, isThinking = false, isSpeaking = false) }
        activityManager.removeActivity(AI_ACTIVITY_ID)
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    fun stopAll() {
        activeJob?.cancel()
        activeJob = null
        mainHandler.post {
            stopListeningInternal(notifyRelease = true)
            runCatching { tts?.stop() }
        }
        _state.update { it.copy(isThinking = false, isSpeaking = false, isListening = false) }
        activityManager.removeActivity(AI_ACTIVITY_ID)
    }

    private fun stopListeningInternal(notifyRelease: Boolean) {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _state.update { it.copy(isListening = false) }
        if (notifyRelease) {
            onMicReleasedCallback?.invoke()
            WakeWordService.resumeAfterExternalMic()
        }
    }

    private fun speakReply(text: String) {
        if (text.isBlank()) return
        val engine = tts
        if (engine != null) {
            runCatching { engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "island_ai_reply") }
            return
        }
        scope.launch(Dispatchers.Main) {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "island_ai_reply")
                }
            }
        }
    }

    private fun publishCard(
        status: String,
        transcript: String = "",
        reply: String = "",
        tools: List<String> = emptyList(),
        listening: Boolean,
        thinking: Boolean
    ) {
        activityManager.upsertActivity(
            IslandActivity.AiAssistantActivity(
                id = AI_ACTIVITY_ID,
                statusLabel = status,
                transcript = transcript,
                replySummary = reply,
                executedTools = tools,
                isListening = listening,
                isThinking = thinking,
                isLiveSession = false,
                updatedAtMs = System.currentTimeMillis()
            ),
            autoDismissAfterMs = if (!listening && !thinking) 9_000L else null,
            selectImmediately = true
        )
    }

    companion object {
        const val AI_ACTIVITY_ID = "gemini_ai_assistant"
        private const val MAX_TOOL_ROUNDS = 4
    }
}
