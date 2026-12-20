package com.example.dynamicisland

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.ai.AgentChatMessage
import com.example.dynamicisland.ai.AiProvider
import com.example.dynamicisland.ai.AiProviderUtils
import com.example.dynamicisland.ai.GeminiDeviceToolExecutor
import com.example.dynamicisland.ai.GeminiRestClient
import com.example.dynamicisland.ai.MultiProviderAiClient
import com.example.dynamicisland.ai.MultiProviderTurnResult
import com.example.dynamicisland.ai.SecureApiKeyStore
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.IslandPreferences
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiProviderAiTest {

    @Test
    fun customEndpointValidatorEnforcesHttpsAndBlocksLocalHosts() {
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.FREEAI, "").getOrThrow() == "https://www.freeai.com/api/v1")
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://api.example.com/v1/").getOrThrow() == "https://api.example.com/v1")
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "http://api.example.com/v1").isFailure)
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://localhost:8080/v1").isFailure)
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://127.0.0.1/v1").isFailure)
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://192.168.1.10/v1").isFailure)
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://169.254.169.254/latest").isFailure)
        assertTrue(AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, "https://user:pass@api.example.com/v1").isFailure)
    }

    @Test
    fun parsesFreeAiOpenAiAnthropicAndGeminiModelLists() {
        val freeAiJson = """
            {
              "data": [
                {"id":"paid/model-x","name":"Model X","owned_by":"vendor","free":false,"context_length":32768},
                {"id":"auto/chat:free","name":"Auto Chat Free","owned_by":"freeai","free":true,"context_length":128000}
              ]
            }
        """.trimIndent()
        val freeAiModels = MultiProviderAiClient.parseOpenAiModels(freeAiJson)
        assertEquals(2, freeAiModels.size)
        assertEquals("auto/chat:free", freeAiModels.first().id)
        assertTrue(freeAiModels.first().isFree)
        assertEquals(128000, freeAiModels.first().contextLength)

        val anthropicJson = """
            {
              "data": [
                {"id":"claude-3-5-sonnet-latest","display_name":"Claude 3.5 Sonnet"},
                {"id":"claude-3-5-haiku-latest","display_name":"Claude 3.5 Haiku"}
              ]
            }
        """.trimIndent()
        val anthropicModels = MultiProviderAiClient.parseAnthropicModels(anthropicJson)
        assertEquals(2, anthropicModels.size)
        assertEquals("claude-3-5-haiku-latest", anthropicModels.first().id)

        val geminiJson = """
            {
              "models": [
                {"name":"models/gemini-2.5-flash","displayName":"Gemini 2.5 Flash","inputTokenLimit":1000000,"supportedGenerationMethods":["generateContent"]},
                {"name":"models/gemini-2.0-flash-live","displayName":"Gemini Live","supportedGenerationMethods":["bidiGenerateContent"]},
                {"name":"models/embedding-001","displayName":"Embedding","supportedGenerationMethods":["embedContent"]}
              ]
            }
        """.trimIndent()
        val (geminiModels, _) = GeminiRestClient.parseListModelsPage(geminiJson)
        assertEquals(2, geminiModels.size)
        assertTrue(geminiModels.any { it.id == "gemini-2.5-flash" && it.supportsGenerate })
        assertTrue(geminiModels.any { it.id == "gemini-2.0-flash-live" && it.isLiveCapable })
    }

    @Test
    fun convertsGeminiToolsAndParsesOpenAiAndAnthropicResponses() {
        val decls = GeminiDeviceToolExecutor.toolDeclarations()
        val openAiPayload = MultiProviderAiClient.buildOpenAiChatPayload(
            modelId = "gpt-4o-mini",
            messages = listOf(AgentChatMessage.User("Set a 2 minute timer")),
            systemInstruction = "Be brief.",
            geminiTools = decls,
            maxTokens = 256
        )
        assertTrue(openAiPayload.has("tools"))
        val firstTool = openAiPayload.getJSONArray("tools").getJSONObject(0)
        assertEquals("function", firstTool.getString("type"))
        val paramType = firstTool.getJSONObject("function").getJSONObject("parameters").getString("type")
        assertEquals("object", paramType)

        val openAiToolResp = """
            {
              "choices": [{
                "message": {
                  "role": "assistant",
                  "tool_calls": [{
                    "id": "call_1",
                    "type": "function",
                    "function": {"name": "set_timer", "arguments": "{\"seconds\":120}"}
                  }]
                }
              }]
            }
        """.trimIndent()
        val parsedOpenAi = MultiProviderAiClient.parseOpenAiChatResponse(openAiToolResp) as MultiProviderTurnResult.ToolCalls
        assertEquals("set_timer", parsedOpenAi.calls.first().name)
        assertEquals(120, parsedOpenAi.calls.first().args.getInt("seconds"))

        val anthropicResp = """
            {
              "content": [
                {"type": "text", "text": "Sure!"},
                {"type": "tool_use", "id": "tu_1", "name": "toggle_flashlight", "input": {"on": true}}
              ]
            }
        """.trimIndent()
        val parsedAnthropic = MultiProviderAiClient.parseAnthropicResponse(anthropicResp) as MultiProviderTurnResult.ToolCalls
        assertEquals("toggle_flashlight", parsedAnthropic.calls.first().name)
        assertTrue(parsedAnthropic.calls.first().args.getBoolean("on"))

        val emptyToolsPayload = MultiProviderAiClient.buildOpenAiChatPayload(
            modelId = "auto/chat:free",
            messages = listOf(AgentChatMessage.User("Hello")),
            systemInstruction = "",
            geminiTools = JSONArray(),
            maxTokens = 16
        )
        assertFalse(emptyToolsPayload.has("tools"))
    }

    @Test
    fun perProviderKeyStoreAndErrorSanitizationStayIsolated() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = SecureApiKeyStore(context)
        store.clearApiKey(AiProvider.GEMINI)
        store.clearApiKey(AiProvider.FREEAI)
        store.clearApiKey(AiProvider.OPENAI)

        store.saveApiKey(AiProvider.FREEAI, "freeai_test_token_123456")
        store.saveApiKey(AiProvider.OPENAI, "sk-test-openai-999999")

        assertFalse(store.hasApiKey(AiProvider.GEMINI))
        assertTrue(store.hasApiKey(AiProvider.FREEAI))
        assertTrue(store.hasApiKey(AiProvider.OPENAI))
        assertEquals("••••3456", store.maskedSuffix(AiProvider.FREEAI))
        assertEquals("••••9999", store.maskedSuffix(AiProvider.OPENAI))
        assertTrue(store.configuredProviders().containsAll(listOf(AiProvider.FREEAI, AiProvider.OPENAI)))

        store.clearApiKey(AiProvider.FREEAI)
        assertFalse(store.hasApiKey(AiProvider.FREEAI))
        assertTrue(store.hasApiKey(AiProvider.OPENAI))

        val scrubbed = AiProviderUtils.sanitizeErrorMessage("Bad key sk-test-openai-999999 rejected", "sk-test-openai-999999")
        assertFalse(scrubbed.contains("sk-test-openai-999999"))
        assertTrue(scrubbed.contains("[REDACTED]"))
    }

    @Test
    fun backupRoundTripsProviderMetadataWithoutSecrets() {
        val prefs = IslandPreferences(
            aiProviderId = "FREEAI",
            aiCustomBaseUrl = "https://api.example.com/v1",
            aiProviderModelsJson = AiProviderUtils.encodeProviderModels(mapOf("FREEAI" to "auto/chat:free", "OPENAI" to "gpt-4o-mini"))
        )
        val json = PreferencesBackupManager.exportToJson(prefs)
        assertFalse(json.contains("apiKey", ignoreCase = true))
        val restored = PreferencesBackupManager.importFromJson(json).getOrThrow()
        assertEquals("FREEAI", restored.aiProviderId)
        assertEquals("https://api.example.com/v1", restored.aiCustomBaseUrl)
        val decoded = AiProviderUtils.decodeProviderModels(restored.aiProviderModelsJson)
        assertEquals("auto/chat:free", decoded["FREEAI"])
        assertEquals("gpt-4o-mini", decoded["OPENAI"])
    }
}
