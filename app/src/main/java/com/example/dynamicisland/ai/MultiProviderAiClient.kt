package com.example.dynamicisland.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ProviderToolCall(
    val id: String,
    val name: String,
    val args: JSONObject
)

sealed class AgentChatMessage {
    data class User(val text: String) : AgentChatMessage()
    data class Assistant(
        val text: String = "",
        val toolCalls: List<ProviderToolCall> = emptyList(),
        val rawGeminiContent: JSONObject? = null
    ) : AgentChatMessage()
    data class ToolResults(
        val results: List<Pair<ProviderToolCall, JSONObject>>
    ) : AgentChatMessage()
}

sealed class MultiProviderTurnResult {
    data class Text(val message: String) : MultiProviderTurnResult()
    data class ToolCalls(
        val calls: List<ProviderToolCall>,
        val rawGeminiContent: JSONObject? = null
    ) : MultiProviderTurnResult()
    data class Error(val message: String, val httpCode: Int = 0) : MultiProviderTurnResult()
}

/**
 * Unified HTTPS client supporting:
 * - Google Gemini (REST generateContent + /v1beta/models discovery)
 * - OpenAI-compatible APIs (FreeAI.com, OpenAI, OpenRouter, Groq, DeepSeek, Mistral, Together, xAI, Custom HTTPS)
 * - Anthropic Claude (/v1/messages + /v1/models)
 *
 * API keys are always sent via request headers (never URL query strings), never logged,
 * and scrubbed from any returned error messages.
 */
class MultiProviderAiClient(
    private val geminiRestClient: GeminiRestClient = GeminiRestClient(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    suspend fun listModels(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String = ""
    ): Result<List<DiscoveredAiModel>> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a ${provider.displayName} API key first."))
        }
        val baseUrl = AiProviderUtils.validateAndNormalizeBaseUrl(provider, customBaseUrl)
            .getOrElse { return@withContext Result.failure(it) }

        if (provider.protocol == AiProviderProtocol.GEMINI) {
            return@withContext geminiRestClient.listModels(cleanedKey)
        }

        val requestBuilder = Request.Builder()
            .url("$baseUrl/models")
            .get()

        when (provider.protocol) {
            AiProviderProtocol.ANTHROPIC -> {
                requestBuilder
                    .addHeader("x-api-key", cleanedKey)
                    .addHeader("anthropic-version", ANTHROPIC_VERSION)
            }
            else -> {
                requestBuilder.addHeader("Authorization", "Bearer $cleanedKey")
                if (provider == AiProvider.OPENROUTER) {
                    requestBuilder.addHeader("X-Title", "Dynamic Island")
                }
            }
        }

        runCatching {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = parseGenericError(raw) ?: "HTTP ${response.code}"
                    throw IllegalStateException(AiProviderUtils.sanitizeErrorMessage(msg, cleanedKey))
                }
                val parsed = when (provider.protocol) {
                    AiProviderProtocol.ANTHROPIC -> parseAnthropicModels(raw)
                    else -> parseOpenAiModels(raw)
                }
                if (parsed.isEmpty()) {
                    throw IllegalStateException("Endpoint responded, but returned no models for this key.")
                }
                parsed
            }
        }.recoverCatching { err ->
            throw IllegalStateException(AiProviderUtils.sanitizeErrorMessage(err.message, cleanedKey))
        }
    }

    suspend fun testModel(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String = "",
        isLiveOnly: Boolean = false
    ): ModelTestResult = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        val cleanedModel = modelId.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext ModelTestResult(cleanedModel, false, 0L, "No API key saved for ${provider.shortLabel}.")
        }
        if (cleanedModel.isEmpty()) {
            return@withContext ModelTestResult(cleanedModel, false, 0L, "Enter or select a model ID first.")
        }
        if (provider == AiProvider.GEMINI && isLiveOnly) {
            return@withContext ModelTestResult(
                modelId = cleanedModel,
                ok = true,
                latencyMs = 0L,
                message = "Live WebSocket model (use Live Talk / Live Vision to connect)."
            )
        }
        val startMs = System.currentTimeMillis()
        val res = sendTurn(
            provider = provider,
            apiKey = cleanedKey,
            modelId = cleanedModel,
            customBaseUrl = customBaseUrl,
            messages = listOf(AgentChatMessage.User("Reply with OK.")),
            systemInstruction = "Respond with OK only.",
            geminiToolDeclarations = JSONArray(),
            maxTokens = 16
        )
        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        when (res) {
            is MultiProviderTurnResult.Text -> ModelTestResult(
                modelId = cleanedModel,
                ok = true,
                latencyMs = latency,
                message = "Working • ${latency} ms • \"${res.message.take(40)}\""
            )
            is MultiProviderTurnResult.ToolCalls -> ModelTestResult(
                modelId = cleanedModel,
                ok = true,
                latencyMs = latency,
                message = "Working • ${latency} ms"
            )
            is MultiProviderTurnResult.Error -> ModelTestResult(
                modelId = cleanedModel,
                ok = false,
                latencyMs = latency,
                message = AiProviderUtils.sanitizeErrorMessage(res.message, cleanedKey)
            )
        }
    }

    suspend fun sendTurn(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String,
        messages: List<AgentChatMessage>,
        systemInstruction: String,
        geminiToolDeclarations: JSONArray,
        maxTokens: Int = 512
    ): MultiProviderTurnResult = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext MultiProviderTurnResult.Error("No ${provider.displayName} API key saved yet.")
        }
        val cleanedModel = modelId.trim().ifBlank { provider.defaultModel }
        if (cleanedModel.isBlank()) {
            return@withContext MultiProviderTurnResult.Error("Select or enter a model ID first.")
        }
        val baseUrl = AiProviderUtils.validateAndNormalizeBaseUrl(provider, customBaseUrl)
            .getOrElse { return@withContext MultiProviderTurnResult.Error(it.message ?: "Invalid endpoint URL.") }

        when (provider.protocol) {
            AiProviderProtocol.GEMINI -> sendGeminiTurn(cleanedKey, cleanedModel, messages, systemInstruction, geminiToolDeclarations)
            AiProviderProtocol.OPENAI_COMPATIBLE -> sendOpenAiTurn(provider, baseUrl, cleanedKey, cleanedModel, messages, systemInstruction, geminiToolDeclarations, maxTokens)
            AiProviderProtocol.ANTHROPIC -> sendAnthropicTurn(baseUrl, cleanedKey, cleanedModel, messages, systemInstruction, geminiToolDeclarations, maxTokens)
        }
    }

    private suspend fun sendGeminiTurn(
        apiKey: String,
        modelId: String,
        messages: List<AgentChatMessage>,
        systemInstruction: String,
        tools: JSONArray
    ): MultiProviderTurnResult {
        val contents = JSONArray()
        messages.forEach { msg ->
            when (msg) {
                is AgentChatMessage.User -> contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
                is AgentChatMessage.Assistant -> {
                    val raw = msg.rawGeminiContent
                    if (raw != null) {
                        contents.put(raw)
                    } else if (msg.text.isNotBlank()) {
                        contents.put(
                            JSONObject()
                                .put("role", "model")
                                .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                        )
                    }
                }
                is AgentChatMessage.ToolResults -> {
                    val parts = JSONArray()
                    msg.results.forEach { (call, responseJson) ->
                        parts.put(
                            JSONObject().put(
                                "functionResponse",
                                JSONObject()
                                    .put("name", call.name)
                                    .put("response", responseJson)
                            )
                        )
                    }
                    contents.put(JSONObject().put("role", "user").put("parts", parts))
                }
            }
        }
        return when (val r = geminiRestClient.sendTurn(apiKey, modelId, contents, systemInstruction, tools)) {
            is GeminiRestResult.Text -> MultiProviderTurnResult.Text(r.message)
            is GeminiRestResult.ToolCalls -> MultiProviderTurnResult.ToolCalls(
                calls = r.calls.mapIndexed { idx, fc -> ProviderToolCall("call_${idx}_${fc.name}", fc.name, fc.args) },
                rawGeminiContent = r.rawModelContent
            )
            is GeminiRestResult.Error -> MultiProviderTurnResult.Error(
                AiProviderUtils.sanitizeErrorMessage(r.message, apiKey),
                r.httpCode
            )
        }
    }

    private fun sendOpenAiTurn(
        provider: AiProvider,
        baseUrl: String,
        apiKey: String,
        modelId: String,
        messages: List<AgentChatMessage>,
        systemInstruction: String,
        geminiTools: JSONArray,
        maxTokens: Int
    ): MultiProviderTurnResult {
        val includeTools = geminiTools.length() > 0 && provider.supportsToolCalls
        val first = executeOpenAiRequest(provider, baseUrl, apiKey, modelId, messages, systemInstruction, if (includeTools) geminiTools else JSONArray(), maxTokens)
        if (first is MultiProviderTurnResult.Error && includeTools && (first.httpCode == 400 || first.httpCode == 422)) {
            val lower = first.message.lowercase()
            if (lower.contains("tool") || lower.contains("function")) {
                return executeOpenAiRequest(provider, baseUrl, apiKey, modelId, messages, systemInstruction, JSONArray(), maxTokens)
            }
        }
        return first
    }

    private fun executeOpenAiRequest(
        provider: AiProvider,
        baseUrl: String,
        apiKey: String,
        modelId: String,
        messages: List<AgentChatMessage>,
        systemInstruction: String,
        geminiTools: JSONArray,
        maxTokens: Int
    ): MultiProviderTurnResult {
        val payload = buildOpenAiChatPayload(modelId, messages, systemInstruction, geminiTools, maxTokens)
        val reqBuilder = Request.Builder()
            .url("$baseUrl/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (provider == AiProvider.OPENROUTER) {
            reqBuilder.addHeader("X-Title", "Dynamic Island")
        }
        return runCatching {
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = parseGenericError(raw) ?: "HTTP ${response.code}"
                    MultiProviderTurnResult.Error(AiProviderUtils.sanitizeErrorMessage(apiMsg, apiKey), response.code)
                } else {
                    parseOpenAiChatResponse(raw)
                }
            }
        }.getOrElse { err ->
            MultiProviderTurnResult.Error(
                AiProviderUtils.sanitizeErrorMessage(err.message ?: "Network error contacting ${provider.displayName}.", apiKey)
            )
        }
    }

    private fun sendAnthropicTurn(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        messages: List<AgentChatMessage>,
        systemInstruction: String,
        geminiTools: JSONArray,
        maxTokens: Int
    ): MultiProviderTurnResult {
        val includeTools = geminiTools.length() > 0
        val payload = buildAnthropicPayload(modelId, messages, systemInstruction, if (includeTools) geminiTools else JSONArray(), maxTokens)
        val request = Request.Builder()
            .url("$baseUrl/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = parseGenericError(raw) ?: "HTTP ${response.code}"
                    MultiProviderTurnResult.Error(AiProviderUtils.sanitizeErrorMessage(apiMsg, apiKey), response.code)
                } else {
                    parseAnthropicResponse(raw)
                }
            }
        }.getOrElse { err ->
            MultiProviderTurnResult.Error(
                AiProviderUtils.sanitizeErrorMessage(err.message ?: "Network error contacting Anthropic API.", apiKey)
            )
        }
    }

    companion object {
        const val ANTHROPIC_VERSION = "2023-06-01"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun parseOpenAiModels(rawJson: String): List<DiscoveredAiModel> {
            val trimmed = rawJson.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("data")
                    ?: JSONObject(trimmed).optJSONArray("models")
                    ?: JSONArray()
            }
            val models = mutableListOf<DiscoveredAiModel>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("name") }.trim()
                if (id.isBlank()) continue
                val displayName = obj.optString("name").ifBlank { id }.trim()
                val ownedBy = obj.optString("owned_by").trim()
                val description = obj.optString("description").take(140).trim()
                val freeFlag = obj.optBoolean("free", false) ||
                    id.contains(":free", ignoreCase = true) ||
                    isZeroPricing(obj.optJSONObject("pricing"))
                val ctx = obj.optInt("context_length", -1).takeIf { it > 0 }
                    ?: obj.optInt("context_window", -1).takeIf { it > 0 }
                models.add(
                    DiscoveredAiModel(
                        id = id,
                        displayName = displayName,
                        ownedBy = ownedBy,
                        description = description,
                        isFree = freeFlag,
                        contextLength = ctx,
                        isLiveCapable = false,
                        supportsGenerate = true
                    )
                )
            }
            return models
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<DiscoveredAiModel> { it.isFree }
                        .thenByDescending { it.id.startsWith("auto/") }
                        .thenBy { it.id.lowercase() }
                )
        }

        private fun isZeroPricing(pricing: JSONObject?): Boolean {
            if (pricing == null) return false
            val p = pricing.optString("prompt").toDoubleOrNull()
            val c = pricing.optString("completion").toDoubleOrNull()
            return p == 0.0 && c == 0.0
        }

        fun parseAnthropicModels(rawJson: String): List<DiscoveredAiModel> {
            val arr = JSONObject(rawJson).optJSONArray("data") ?: JSONArray()
            val models = mutableListOf<DiscoveredAiModel>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isBlank()) continue
                val displayName = obj.optString("display_name").ifBlank { id }.trim()
                models.add(
                    DiscoveredAiModel(
                        id = id,
                        displayName = displayName,
                        ownedBy = "anthropic",
                        isFree = false,
                        supportsGenerate = true
                    )
                )
            }
            return models.distinctBy { it.id }.sortedBy { it.id.lowercase() }
        }

        fun buildOpenAiChatPayload(
            modelId: String,
            messages: List<AgentChatMessage>,
            systemInstruction: String,
            geminiTools: JSONArray,
            maxTokens: Int
        ): JSONObject = JSONObject().apply {
            put("model", modelId)
            put("max_tokens", maxTokens)
            val msgArr = JSONArray()
            if (systemInstruction.isNotBlank()) {
                msgArr.put(JSONObject().put("role", "system").put("content", systemInstruction))
            }
            messages.forEach { msg ->
                when (msg) {
                    is AgentChatMessage.User -> {
                        msgArr.put(JSONObject().put("role", "user").put("content", msg.text))
                    }
                    is AgentChatMessage.Assistant -> {
                        val obj = JSONObject().put("role", "assistant")
                        if (msg.text.isNotBlank()) obj.put("content", msg.text) else obj.put("content", JSONObject.NULL)
                        if (msg.toolCalls.isNotEmpty()) {
                            val callsArr = JSONArray()
                            msg.toolCalls.forEach { tc ->
                                callsArr.put(
                                    JSONObject()
                                        .put("id", tc.id)
                                        .put("type", "function")
                                        .put(
                                            "function",
                                            JSONObject()
                                                .put("name", tc.name)
                                                .put("arguments", tc.args.toString())
                                        )
                                )
                            }
                            obj.put("tool_calls", callsArr)
                        }
                        msgArr.put(obj)
                    }
                    is AgentChatMessage.ToolResults -> {
                        msg.results.forEach { (call, responseJson) ->
                            msgArr.put(
                                JSONObject()
                                    .put("role", "tool")
                                    .put("tool_call_id", call.id)
                                    .put("content", responseJson.toString())
                            )
                        }
                    }
                }
            }
            put("messages", msgArr)
            if (geminiTools.length() > 0) {
                put("tools", convertGeminiToolsToOpenAi(geminiTools))
            }
        }

        fun convertGeminiToolsToOpenAi(geminiTools: JSONArray): JSONArray {
            val out = JSONArray()
            for (i in 0 until geminiTools.length()) {
                val decl = geminiTools.optJSONObject(i) ?: continue
                val name = decl.optString("name")
                if (name.isBlank()) continue
                val params = decl.optJSONObject("parameters")?.let(::lowercaseSchemaTypes)
                    ?: JSONObject().put("type", "object").put("properties", JSONObject())
                out.put(
                    JSONObject()
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", name)
                                .put("description", decl.optString("description"))
                                .put("parameters", params)
                        )
                )
            }
            return out
        }

        private fun lowercaseSchemaTypes(src: JSONObject): JSONObject {
            val out = JSONObject()
            src.keys().forEach { key ->
                val value = src.opt(key)
                when {
                    key == "type" && value is String -> out.put(key, value.lowercase())
                    value is JSONObject -> out.put(key, lowercaseSchemaTypes(value))
                    value is JSONArray -> {
                        val copyArr = JSONArray()
                        for (i in 0 until value.length()) {
                            val item = value.opt(i)
                            copyArr.put(if (item is JSONObject) lowercaseSchemaTypes(item) else item)
                        }
                        out.put(key, copyArr)
                    }
                    else -> out.put(key, value)
                }
            }
            return out
        }

        fun parseOpenAiChatResponse(rawJson: String): MultiProviderTurnResult {
            return runCatching {
                val root = JSONObject(rawJson)
                val first = root.optJSONArray("choices")?.optJSONObject(0)
                    ?: return MultiProviderTurnResult.Error("Provider returned no choices.")
                val message = first.optJSONObject("message")
                    ?: return MultiProviderTurnResult.Error("Provider returned empty message.")
                val toolCallsArr = message.optJSONArray("tool_calls")
                if (toolCallsArr != null && toolCallsArr.length() > 0) {
                    val calls = mutableListOf<ProviderToolCall>()
                    for (i in 0 until toolCallsArr.length()) {
                        val item = toolCallsArr.optJSONObject(i) ?: continue
                        val fn = item.optJSONObject("function") ?: continue
                        val name = fn.optString("name")
                        if (name.isBlank()) continue
                        val id = item.optString("id").ifBlank { "call_${i}_$name" }
                        val argsStr = fn.optString("arguments").ifBlank { "{}" }
                        val argsObj = runCatching { JSONObject(argsStr) }.getOrElse { JSONObject() }
                        calls.add(ProviderToolCall(id = id, name = name, args = argsObj))
                    }
                    if (calls.isNotEmpty()) {
                        return MultiProviderTurnResult.ToolCalls(calls = calls)
                    }
                }
                val contentStr = extractContentString(message.opt("content")).ifBlank { "Done." }
                MultiProviderTurnResult.Text(contentStr)
            }.getOrElse { err ->
                MultiProviderTurnResult.Error("Failed to parse response: ${err.message}")
            }
        }

        private fun extractContentString(content: Any?): String = when (content) {
            is String -> content.trim()
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    val part = content.optJSONObject(i) ?: continue
                    val txt = part.optString("text")
                    if (txt.isNotBlank()) {
                        if (isNotEmpty()) append(' ')
                        append(txt.trim())
                    }
                }
            }
            else -> ""
        }

        fun buildAnthropicPayload(
            modelId: String,
            messages: List<AgentChatMessage>,
            systemInstruction: String,
            geminiTools: JSONArray,
            maxTokens: Int
        ): JSONObject = JSONObject().apply {
            put("model", modelId)
            put("max_tokens", maxTokens)
            if (systemInstruction.isNotBlank()) {
                put("system", systemInstruction)
            }
            val arr = JSONArray()
            messages.forEach { msg ->
                when (msg) {
                    is AgentChatMessage.User -> arr.put(
                        JSONObject().put("role", "user").put("content", msg.text)
                    )
                    is AgentChatMessage.Assistant -> {
                        val content = JSONArray()
                        if (msg.text.isNotBlank()) {
                            content.put(JSONObject().put("type", "text").put("text", msg.text))
                        }
                        msg.toolCalls.forEach { tc ->
                            content.put(
                                JSONObject()
                                    .put("type", "tool_use")
                                    .put("id", tc.id)
                                    .put("name", tc.name)
                                    .put("input", tc.args)
                            )
                        }
                        arr.put(JSONObject().put("role", "assistant").put("content", content))
                    }
                    is AgentChatMessage.ToolResults -> {
                        val content = JSONArray()
                        msg.results.forEach { (tc, responseJson) ->
                            content.put(
                                JSONObject()
                                    .put("type", "tool_result")
                                    .put("tool_use_id", tc.id)
                                    .put("content", responseJson.toString())
                            )
                        }
                        arr.put(JSONObject().put("role", "user").put("content", content))
                    }
                }
            }
            put("messages", arr)
            if (geminiTools.length() > 0) {
                val toolsArr = JSONArray()
                for (i in 0 until geminiTools.length()) {
                    val decl = geminiTools.optJSONObject(i) ?: continue
                    val name = decl.optString("name")
                    if (name.isBlank()) continue
                    val schema = decl.optJSONObject("parameters")?.let(::lowercaseSchemaTypes)
                        ?: JSONObject().put("type", "object").put("properties", JSONObject())
                    toolsArr.put(
                        JSONObject()
                            .put("name", name)
                            .put("description", decl.optString("description"))
                            .put("input_schema", schema)
                    )
                }
                put("tools", toolsArr)
            }
        }

        fun parseAnthropicResponse(rawJson: String): MultiProviderTurnResult {
            return runCatching {
                val root = JSONObject(rawJson)
                val content = root.optJSONArray("content") ?: JSONArray()
                val calls = mutableListOf<ProviderToolCall>()
                val textBuilder = StringBuilder()
                for (i in 0 until content.length()) {
                    val block = content.optJSONObject(i) ?: continue
                    when (block.optString("type")) {
                        "tool_use" -> {
                            val name = block.optString("name")
                            if (name.isNotBlank()) {
                                calls.add(
                                    ProviderToolCall(
                                        id = block.optString("id").ifBlank { "tool_${i}_$name" },
                                        name = name,
                                        args = block.optJSONObject("input") ?: JSONObject()
                                    )
                                )
                            }
                        }
                        "text" -> {
                            val txt = block.optString("text")
                            if (txt.isNotBlank()) {
                                if (textBuilder.isNotEmpty()) textBuilder.append(' ')
                                textBuilder.append(txt.trim())
                            }
                        }
                    }
                }
                if (calls.isNotEmpty()) {
                    MultiProviderTurnResult.ToolCalls(calls = calls)
                } else {
                    MultiProviderTurnResult.Text(textBuilder.toString().ifBlank { "Done." })
                }
            }.getOrElse { err ->
                MultiProviderTurnResult.Error("Failed to parse Anthropic response: ${err.message}")
            }
        }

        fun parseGenericError(rawJson: String): String? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val root = JSONObject(rawJson)
                when (val errObj = root.opt("error")) {
                    is JSONObject -> errObj.optString("message").takeIf { it.isNotBlank() }
                    is String -> errObj.takeIf { it.isNotBlank() }
                    else -> root.optString("message").takeIf { it.isNotBlank() }
                        ?: root.optString("detail").takeIf { it.isNotBlank() }
                }
            }.getOrNull()
        }
    }
}
