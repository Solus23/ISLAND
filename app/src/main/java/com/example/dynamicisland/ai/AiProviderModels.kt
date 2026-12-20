package com.example.dynamicisland.ai

import org.json.JSONObject
import java.net.InetAddress
import java.net.URI

enum class AiProviderProtocol {
    GEMINI,
    OPENAI_COMPATIBLE,
    ANTHROPIC
}

enum class AiProvider(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val defaultBaseUrl: String,
    val protocol: AiProviderProtocol,
    val defaultModel: String,
    val keyHint: String,
    val keySourceHint: String,
    val supportsToolCalls: Boolean = true,
    val supportsLiveWebSocket: Boolean = false
) {
    GEMINI(
        id = "GEMINI",
        displayName = "Google Gemini",
        shortLabel = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        protocol = AiProviderProtocol.GEMINI,
        defaultModel = GeminiRestClient.DEFAULT_AGENT_MODEL,
        keyHint = "AIza...",
        keySourceHint = "aistudio.google.com",
        supportsToolCalls = true,
        supportsLiveWebSocket = true
    ),
    FREEAI(
        id = "FREEAI",
        displayName = "FreeAI.com",
        shortLabel = "FreeAI",
        defaultBaseUrl = "https://www.freeai.com/api/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "auto/chat:free",
        keyHint = "FreeAI API token",
        keySourceHint = "freeai.com"
    ),
    OPENAI(
        id = "OPENAI",
        displayName = "OpenAI",
        shortLabel = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "gpt-4o-mini",
        keyHint = "sk-...",
        keySourceHint = "platform.openai.com"
    ),
    OPENROUTER(
        id = "OPENROUTER",
        displayName = "OpenRouter",
        shortLabel = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "openai/gpt-4o-mini",
        keyHint = "sk-or-...",
        keySourceHint = "openrouter.ai"
    ),
    GROQ(
        id = "GROQ",
        displayName = "Groq",
        shortLabel = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "llama-3.3-70b-versatile",
        keyHint = "gsk_...",
        keySourceHint = "console.groq.com"
    ),
    DEEPSEEK(
        id = "DEEPSEEK",
        displayName = "DeepSeek",
        shortLabel = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "deepseek-chat",
        keyHint = "sk-...",
        keySourceHint = "platform.deepseek.com"
    ),
    MISTRAL(
        id = "MISTRAL",
        displayName = "Mistral AI",
        shortLabel = "Mistral",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "mistral-small-latest",
        keyHint = "Mistral API key",
        keySourceHint = "console.mistral.ai"
    ),
    TOGETHER(
        id = "TOGETHER",
        displayName = "Together AI",
        shortLabel = "Together",
        defaultBaseUrl = "https://api.together.xyz/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        keyHint = "Together API key",
        keySourceHint = "api.together.ai"
    ),
    XAI(
        id = "XAI",
        displayName = "xAI Grok",
        shortLabel = "xAI",
        defaultBaseUrl = "https://api.x.ai/v1",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "grok-2-latest",
        keyHint = "xai-...",
        keySourceHint = "console.x.ai"
    ),
    ANTHROPIC(
        id = "ANTHROPIC",
        displayName = "Anthropic Claude",
        shortLabel = "Claude",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        protocol = AiProviderProtocol.ANTHROPIC,
        defaultModel = "claude-3-5-haiku-latest",
        keyHint = "sk-ant-...",
        keySourceHint = "console.anthropic.com"
    ),
    CUSTOM(
        id = "CUSTOM",
        displayName = "Custom Endpoint",
        shortLabel = "Custom",
        defaultBaseUrl = "",
        protocol = AiProviderProtocol.OPENAI_COMPATIBLE,
        defaultModel = "",
        keyHint = "Bearer API key",
        keySourceHint = "Any HTTPS OpenAI-compatible /v1 API"
    );

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: GEMINI
    }
}

data class DiscoveredAiModel(
    val id: String,
    val displayName: String,
    val ownedBy: String = "",
    val description: String = "",
    val isFree: Boolean = false,
    val contextLength: Int? = null,
    val isLiveCapable: Boolean = false,
    val supportsGenerate: Boolean = true
)

data class ModelTestResult(
    val modelId: String,
    val ok: Boolean,
    val latencyMs: Long,
    val message: String,
    val testedAtMs: Long = System.currentTimeMillis()
)

object AiProviderUtils {

    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    /**
     * Validates a user-supplied custom OpenAI-compatible API base URL.
     * Requires HTTPS, forbids embedded credentials, and blocks loopback/private/link-local hosts.
     */
    fun validateAndNormalizeBaseUrl(provider: AiProvider, customBaseUrl: String): Result<String> {
        if (provider != AiProvider.CUSTOM) {
            return Result.success(provider.defaultBaseUrl.trimEnd('/'))
        }
        val raw = customBaseUrl.trim()
        if (raw.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a custom HTTPS base URL (e.g. https://example.com/v1)."))
        }
        val uri = runCatching { URI(raw) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid base URL format."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Custom endpoint must use https:// to protect your API key."))
        }
        if (!uri.rawUserInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Base URL must not contain embedded credentials."))
        }
        val host = uri.host?.lowercase()?.trim().orEmpty()
        if (host.isEmpty()) {
            return Result.failure(IllegalArgumentException("Custom base URL is missing a valid hostname."))
        }
        if (isDisallowedHost(host)) {
            return Result.failure(IllegalArgumentException("Local, loopback, and private network endpoints are blocked."))
        }
        val cleanPath = uri.rawPath.orEmpty().trimEnd('/')
        val portPart = if (uri.port != -1 && uri.port != 443) ":${uri.port}" else ""
        return Result.success("https://$host$portPart$cleanPath")
    }

    internal fun isDisallowedHost(host: String): Boolean {
        val h = host.trim().lowercase().removePrefix("[").removeSuffix("]")
        if (h == "localhost" || h.endsWith(".localhost") || h.endsWith(".local") || h == "::1" || h == "0.0.0.0") {
            return true
        }
        if (h.startsWith("fe80:") || h.startsWith("fc") || h.startsWith("fd")) {
            return true
        }
        if (ipv4Regex.matches(h)) {
            val parts = h.split('.').mapNotNull { it.toIntOrNull() }
            if (parts.size == 4 && parts.all { it in 0..255 }) {
                val a = parts[0]
                val b = parts[1]
                if (a == 0 || a == 10 || a == 127) return true
                if (a == 169 && b == 254) return true
                if (a == 172 && b in 16..31) return true
                if (a == 192 && b == 168) return true
                if (a == 100 && b in 64..127) return true
            }
        }
        // Best-effort check when input is a literal IP already
        val isLiteral = h.contains(':') || ipv4Regex.matches(h)
        if (isLiteral) {
            runCatching {
                val addr = InetAddress.getByName(h)
                if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress) {
                    return true
                }
            }
        }
        return false
    }

    fun decodeProviderModels(rawJson: String?): Map<String, String> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            buildMap {
                obj.keys().forEach { key ->
                    val value = obj.optString(key).trim()
                    if (key.isNotBlank() && value.isNotBlank()) {
                        put(key.uppercase(), value.take(120))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeProviderModels(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            val cleanV = v.trim()
            if (k.isNotBlank() && cleanV.isNotBlank()) {
                obj.put(k.uppercase(), cleanV.take(120))
            }
        }
        return obj.toString()
    }

    fun sanitizeErrorMessage(message: String?, apiKey: String): String {
        val cleaned = message?.trim().orEmpty().ifBlank { "Request failed." }
        return if (apiKey.length >= 6) cleaned.replace(apiKey, "[REDACTED]") else cleaned
    }
}
