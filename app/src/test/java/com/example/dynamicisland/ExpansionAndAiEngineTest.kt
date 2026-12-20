package com.example.dynamicisland

import com.example.dynamicisland.ai.GeminiRestClient
import com.example.dynamicisland.ai.expansion.AgentOrchestrator
import com.example.dynamicisland.ai.expansion.ConversationHistoryManager
import com.example.dynamicisland.ai.expansion.LyricsCompanion
import com.example.dynamicisland.ai.expansion.MemoryCategory
import com.example.dynamicisland.ai.expansion.PersonalMemoryManager
import com.example.dynamicisland.ai.expansion.SpecialistAgentRole
import com.example.dynamicisland.cursor.CursorCatalog
import com.example.dynamicisland.cursor.CursorDesignManager
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.CutoutProtectionMode
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PerformanceMode
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.studio.AnimationCatalog
import com.example.dynamicisland.studio.AnimationEventManager
import com.example.dynamicisland.studio.IslandEventType
import com.example.dynamicisland.utils.CutoutCalibration
import com.example.dynamicisland.utils.OverlayBoundsManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpansionAndAiEngineTest {

    @Test
    fun idleHubOpensWhenIdleAndAutoClosesOnActivityUpsert() = runTest {
        val manager = IslandActivityManager(ActivityStateEngine(), TestScope(StandardTestDispatcher(testScheduler)))
        manager.setIdleHubOpen(true, autoCollapseAfterSec = 0)
        assertTrue(manager.uiState.value.isIdleHubOpen)

        manager.upsertActivity(
            IslandActivity.TimerActivity(
                id = "t1",
                label = "Focus",
                totalDurationMs = 30_000L,
                remainingMs = 30_000L,
                isRunning = true,
                endElapsedMs = 30_000L
            )
        )
        assertFalse(manager.uiState.value.isIdleHubOpen)
    }

    @Test
    fun autoCollapsePauseAndRestartIncrementToken() = runTest {
        val manager = IslandActivityManager(ActivityStateEngine(), TestScope(StandardTestDispatcher(testScheduler)))
        val initialToken = manager.uiState.value.autoCollapseRestartToken
        manager.setAutoCollapsePaused(true)
        assertTrue(manager.uiState.value.autoCollapsePaused)

        manager.restartAutoCollapse(5)
        assertFalse(manager.uiState.value.autoCollapsePaused)
        assertTrue(manager.uiState.value.autoCollapseRestartToken > initialToken)
    }

    @Test
    fun preferencesBackupRoundTripsNewFieldsWithoutApiKey() {
        val original = IslandPreferences(
            showExpandedMediaBackdrop = false,
            hideDuringScreenRecording = true,
            manualHideIsland = true,
            cutoutProtectionMode = CutoutProtectionMode.HYBRID,
            cutoutManualWidthDp = 42f,
            cutoutManualHeightDp = 34f,
            cutoutManualPaddingDp = 8f,
            activeProfileId = "gaming",
            performanceMode = PerformanceMode.HIGH_ANIMATION,
            spatialAudioEnabled = true,
            spatialAudioVolume = 0.75f,
            aiMemoryEnabled = false,
            wakeWordEnabled = true,
            wakePhrase = "Hey OG"
        )
        val json = PreferencesBackupManager.exportToJson(original)
        assertFalse(json.contains("apiKey", ignoreCase = true))
        assertFalse(json.contains("AIza"))

        val restored = PreferencesBackupManager.importFromJson(json).getOrThrow()
        assertEquals(original.showExpandedMediaBackdrop, restored.showExpandedMediaBackdrop)
        assertEquals(original.hideDuringScreenRecording, restored.hideDuringScreenRecording)
        assertEquals(original.manualHideIsland, restored.manualHideIsland)
        assertEquals(original.cutoutProtectionMode, restored.cutoutProtectionMode)
        assertEquals(original.activeProfileId, restored.activeProfileId)
        assertEquals(original.performanceMode, restored.performanceMode)
        assertEquals(original.spatialAudioEnabled, restored.spatialAudioEnabled)
        assertEquals(original.aiMemoryEnabled, restored.aiMemoryEnabled)
        assertEquals("Hey OG", restored.wakePhrase)
    }

    @Test
    fun geminiRestClientParsesTextFunctionCallAndError() {
        val payload = GeminiRestClient.buildGenerateContentPayload(
            contents = org.json.JSONArray().put(
                org.json.JSONObject().put("role", "user").put(
                    "parts",
                    org.json.JSONArray().put(org.json.JSONObject().put("text", "Set timer"))
                )
            ),
            systemInstruction = "Be concise.",
            tools = org.json.JSONArray()
        )
        assertTrue(payload.has("contents"))
        assertTrue(payload.has("systemInstruction"))

        val textJson = """
            {"candidates":[{"content":{"parts":[{"text":"All done"}]}}]}
        """.trimIndent()
        val textRes = GeminiRestClient.parseGenerateContentResponse(textJson) as com.example.dynamicisland.ai.GeminiRestResult.Text
        assertEquals("All done", textRes.message)

        val fnJson = """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    {"functionCall": {"name": "set_timer", "args": {"seconds": 60}}}
                  ]
                }
              }]
            }
        """.trimIndent()
        val fnRes = GeminiRestClient.parseGenerateContentResponse(fnJson) as com.example.dynamicisland.ai.GeminiRestResult.ToolCalls
        assertEquals(1, fnRes.calls.size)
        assertEquals("set_timer", fnRes.calls.first().name)
        assertEquals(60, fnRes.calls.first().args.getInt("seconds"))

        val errMsg = GeminiRestClient.parseApiError("""{"error":{"message":"API key invalid"}}""")
        assertTrue(errMsg?.contains("API key invalid") == true)
    }

    @Test
    fun overlayBoundsSeparatesRegionsAndComputesCutoutExclusion() {
        val prefs = IslandPreferences(
            cutoutProtectionMode = CutoutProtectionMode.HYBRID,
            cutoutManualWidthDp = 48f,
            cutoutManualHeightDp = 36f,
            cutoutManualPaddingDp = 6f,
            compactWidthDp = 140f,
            compactHeightDp = 36f
        )
        val cal = CutoutCalibration(4f, 0f, 148f, 38f, true, "Galaxy A14 5G")
        val bounds = OverlayBoundsManager.computeBounds(prefs, cal, 412f, isLandscape = false, hasSidePill = true, sidePillCount = 1)
        assertTrue(bounds.visibleIslandBoundsDp.width() == 140f)
        assertTrue(bounds.interactiveTouchBoundsDp.height() >= 48f)
        assertEquals(0f, bounds.cameraExclusionBoundsDp.width(), 0.01f)
        assertTrue(OverlayBoundsManager.computeTightExpandedWindowHeightDp(prefs) < 280f)
    }

    @Test
    fun animationEventManagerPriorityDedupeAndReducedMotion() {
        val mgr = AnimationEventManager()
        val full = mgr.dispatchEvent(IslandEventType.CHARGING_START, isManualPreview = true)
        assertTrue(full.size >= 2)
        assertTrue(full.first().priority >= full.last().priority)

        // Reduced motion collapses to 1 crisp effect
        val reduced = mgr.dispatchEvent(IslandEventType.CHARGING_START, reducedMotion = true, isManualPreview = true)
        assertEquals(1, reduced.size)
        assertTrue(reduced.first().isReducedFallback)

        // JSON export/import round-trip
        val json = mgr.exportJson()
        val imported = AnimationCatalog.importRulesJson(json).getOrThrow()
        assertEquals(mgr.rules.value.size, imported.size)
    }

    @Test
    fun personalMemoryConversationHistoryAndAgentOrchestratorWork() {
        val mem = PersonalMemoryManager()
        mem.addOrUpdate(MemoryCategory.LANGUAGE, "Preferred Language", "Always reply in Bengali or English")
        mem.addOrUpdate(MemoryCategory.NOTE, "Desk Setup", "Galaxy A14 5G mounted on left stand")
        assertEquals(2, mem.memories.value.size)
        val rel = mem.relevantContextFor("Write reply in Bengali")
        assertTrue(rel.any { it.title == "Preferred Language" })
        val imported = mem.importJson(mem.exportJson()).getOrThrow()
        assertEquals(2, imported)

        val history = ConversationHistoryManager()
        val c1 = history.saveOrAppend(null, "Set timer 2m", "Started 2 minute timer")
        val c2 = history.saveOrAppend(null, "Battery status", "Battery is 82%")
        history.togglePin(c1.id)
        assertEquals(c1.id, history.conversations.value.first().id)
        assertTrue(history.buildResumeContext(c1.id).contains("2 minute timer"))
        history.delete(c2.id)
        assertEquals(1, history.conversations.value.size)

        val orch = AgentOrchestrator()
        assertEquals(SpecialistAgentRole.TRANSLATION, orch.route("Translate hello to Hindi"))
        assertEquals(SpecialistAgentRole.PRODUCTIVITY, orch.route("Set a timer for 5 minutes"))
        assertEquals(SpecialistAgentRole.ISLAND_CONTROL, orch.route("Open Animation Studio"))
        assertEquals(SpecialistAgentRole.DEVICE_INFO, orch.route("Check battery charging"))
        assertEquals(SpecialistAgentRole.VISUAL, orch.route("Look at my camera diagram"))
        assertEquals(SpecialistAgentRole.RESEARCH, orch.route("Compare two approaches"))
        assertEquals(SpecialistAgentRole.GENERAL, orch.route("Hello there"))
    }

    @Test
    fun lyricsCompanionParsesLrcAndAppliesOffset() {
        val raw = """
            [00:00.00] Line One
            [00:05.00] Line Two
            [00:10.00] Line Three
        """.trimIndent()
        val lines = LyricsCompanion.parse(raw)
        assertEquals(3, lines.size)
        val at6s = LyricsCompanion.sliceAt(lines, 6000L, syncOffsetMs = 0L)
        assertEquals("Line One", at6s.previous)
        assertEquals("Line Two", at6s.current)
        assertEquals("Line Three", at6s.upcoming)
        assertTrue(at6s.isTimestamped)

        val shifted = LyricsCompanion.sliceAt(lines, 6000L, syncOffsetMs = 4500L)
        assertEquals("Line Three", shifted.current)
    }

    @Test
    fun cursorCatalogHasAll50UniqueEffectsAndNaturalLanguageParser() {
        val codes = CursorCatalog.allEffects.map { it.code }.toSet()
        assertEquals(50, codes.size)
        for (code in 251..300) {
            assertTrue("Missing cursor effect code $code", codes.contains(code))
        }
        assertEquals(8, CursorCatalog.starterThemes.size)

        val mgr = CursorDesignManager()
        val proposed = mgr.proposeFromNaturalLanguage("Make my cursor neon blue with particle trail and ripple click")
        assertEquals(251, proposed.appearanceCode)
        assertTrue(proposed.enabledEffects.contains(265))
        assertTrue(proposed.enabledEffects.contains(264))
        assertTrue(proposed.enabledEffects.contains(271))

        val exported = CursorCatalog.exportThemeJson(proposed)
        val reimported = CursorCatalog.importThemeJson(exported).getOrThrow()
        assertNotNull(reimported)
        assertEquals(proposed.appearanceCode, reimported.appearanceCode)
    }
}
