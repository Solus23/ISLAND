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

data class GeminiFunctionCall(
    val name: String,
    val args: JSONObject
)

sealed class GeminiRestResult {
    data class Text(val message: String, val rawModelContent: JSONObject? = null) : GeminiRestResult()
    data class ToolCalls(val calls: List<GeminiFunctionCall>, val rawModelContent: JSONObject) : GeminiRestResult()
    data class Error(val message: String, val httpCode: Int = 0) : GeminiRestResult()
}

/**
 * Direct HTTPS Gemini REST client using the user's own API key via `x-goog-api-key` header.
 * Never logs the API key or includes it in exception messages.
 */
class GeminiRestClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {

    suspend fun validateApiKey(apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        val cleanedModel = normalizeModelName(model)
        if (cleanedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a Gemini API key first."))
        }
        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "Reply OK.")))
                    }
                )
            )
            put("generationConfig", JSONObject().put("maxOutputTokens", 8))
        }
        when (val res = generateContent(cleanedKey, cleanedModel, body)) {
            is GeminiRestResult.Text -> Result.success("Key valid ($cleanedModel)")
            is GeminiRestResult.ToolCalls -> Result.success("Key valid ($cleanedModel)")
            is GeminiRestResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun sendTurn(
        apiKey: String,
        model: String,
        contents: JSONArray,
        systemInstruction: String,
        tools: JSONArray
    ): GeminiRestResult = withContext(Dispatchers.IO) {
        val payload = buildGenerateContentPayload(
            contents = contents,
            systemInstruction = systemInstruction,
            tools = tools
        )
        generateContent(apiKey.trim(), normalizeModelName(model), payload)
    }

    suspend fun listModels(apiKey: String): Result<List<DiscoveredAiModel>> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a Gemini API key first."))
        }
        val collected = mutableListOf<DiscoveredAiModel>()
        var pageToken: String? = null
        var pages = 0
        runCatching {
            while (pages < 3) {
                pages++
                val url = buildString {
                    append(BASE_URL)
                    append("?pageSize=100")
                    if (!pageToken.isNullOrBlank()) {
                        append("&pageToken=")
                        append(java.net.URLEncoder.encode(pageToken, Charsets.UTF_8.name()))
                    }
                }
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", cleanedKey)
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMsg = parseApiError(raw) ?: "HTTP ${response.code}"
                        throw IllegalStateException(AiProviderUtils.sanitizeErrorMessage(apiMsg, cleanedKey))
                    }
                    val (models, nextToken) = parseListModelsPage(raw)
                    collected.addAll(models)
                    pageToken = nextToken
                }
                if (pageToken.isNullOrBlank()) break
            }
            collected
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<DiscoveredAiModel> { it.id.contains("gemini", ignoreCase = true) }
                        .thenByDescending { it.isLiveCapable }
                        .thenBy { it.id.lowercase() }
                )
        }
    }

    private fun generateContent(apiKey: String, model: String, payload: JSONObject): GeminiRestResult {
        if (apiKey.isBlank()) {
            return GeminiRestResult.Error("No Gemini API key saved yet.")
        }
        val url = "$BASE_URL/$model:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = parseApiError(raw) ?: "HTTP ${response.code}"
                    GeminiRestResult.Error(AiProviderUtils.sanitizeErrorMessage(apiMsg, apiKey), response.code)
                } else {
                    parseGenerateContentResponse(raw)
                }
            }
        }.getOrElse { err ->
            GeminiRestResult.Error(AiProviderUtils.sanitizeErrorMessage(err.message ?: "Network error contacting Gemini API.", apiKey))
        }
    }

    companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val DEFAULT_AGENT_MODEL = "gemini-3.8-flash"
        const val DEFAULT_LIVE_MODEL = "gemini-live-1"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun normalizeModelName(raw: String): String {
            return raw.trim().removePrefix("models/").ifBlank { DEFAULT_AGENT_MODEL }
        }

        fun buildGenerateContentPayload(
            contents: JSONArray,
            systemInstruction: String,
            tools: JSONArray
        ): JSONObject = JSONObject().apply {
            put("contents", contents)
            if (systemInstruction.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            if (tools.length() > 0) {
                put("tools", JSONArray().put(JSONObject().put("functionDeclarations", tools)))
            }
        }

        fun parseListModelsPage(rawJson: String): Pair<List<DiscoveredAiModel>, String?> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<DiscoveredAiModel>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("name").removePrefix("models/").trim()
                if (id.isBlank()) continue
                val methodsArr = obj.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                val methods = buildSet {
                    for (m in 0 until methodsArr.length()) {
                        add(methodsArr.optString(m).lowercase())
                    }
                }
                val supportsGenerate = methods.contains("generatecontent")
                val isLive = methods.contains("bidigeneratecontent") || id.contains("live", ignoreCase = true)
                if (!supportsGenerate && !isLive) continue
                val displayName = obj.optString("displayName").ifBlank { id }
                val inputLimit = obj.optInt("inputTokenLimit", -1).takeIf { it > 0 }
                out.add(
                    DiscoveredAiModel(
                        id = id,
                        displayName = displayName,
                        ownedBy = "google",
                        description = obj.optString("description").take(140),
                        isFree = false,
                        contextLength = inputLimit,
                        isLiveCapable = isLive,
                        supportsGenerate = supportsGenerate
                    )
                )
            }
            val nextPage = root.optString("nextPageToken").takeIf { it.isNotBlank() }
            return out to nextPage
        }

        fun parseGenerateContentResponse(rawJson: String): GeminiRestResult {
            return runCatching {
                val root = JSONObject(rawJson)
                val candidates = root.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                    ?: return GeminiRestResult.Error("Gemini returned no response candidates.")
                val content = firstCandidate.optJSONObject("content")
                    ?: return GeminiRestResult.Error("Gemini returned empty content.")
                val parts = content.optJSONArray("parts") ?: JSONArray()

                val calls = mutableListOf<GeminiFunctionCall>()
                val textBuilder = StringBuilder()
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    val fc = part.optJSONObject("functionCall")
                    if (fc != null) {
                        val name = fc.optString("name")
                        if (name.isNotBlank()) {
                            calls.add(
                                GeminiFunctionCall(
                                    name = name,
                                    args = fc.optJSONObject("args") ?: JSONObject()
                                )
                            )
                        }
                    } else {
                        val txt = part.optString("text")
                        if (txt.isNotBlank()) {
                            if (textBuilder.isNotEmpty()) textBuilder.append(' ')
                            textBuilder.append(txt.trim())
                        }
                    }
                }

                if (calls.isNotEmpty()) {
                    GeminiRestResult.ToolCalls(calls = calls, rawModelContent = content)
                } else {
                    GeminiRestResult.Text(
                        message = textBuilder.toString().ifBlank { "Done." },
                        rawModelContent = content
                    )
                }
            }.getOrElse { err ->
                GeminiRestResult.Error("Failed to parse Gemini response: ${err.message}")
            }
        }

        fun parseApiError(rawJson: String): String? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val root = JSONObject(rawJson)
                root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }
    }
}
