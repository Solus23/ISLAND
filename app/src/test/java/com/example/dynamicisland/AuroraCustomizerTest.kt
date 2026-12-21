package com.example.dynamicisland

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.dynamicisland.domain.model.AuroraColorCodec
import com.example.dynamicisland.domain.model.AuroraPalettePreset
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.ui.settings.AuroraCustomizerScreen
import com.example.ui.theme.DynamicIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AuroraCustomizerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun codec_normalizeHex_acceptsValidAndRejectsInvalid() {
        assertEquals("#4CC9F0", AuroraColorCodec.normalizeHex("4cc9f0"))
        assertEquals("#ABCDEF", AuroraColorCodec.normalizeHex("  #abcdef  "))
        assertNull(AuroraColorCodec.normalizeHex("#FFF"))
        assertNull(AuroraColorCodec.normalizeHex("#ZZZZZZ"))
        assertNull(AuroraColorCodec.normalizeHex(""))
    }

    @Test
    fun codec_encodeDecode_roundTripsAndClampsMaxStops() {
        val raw = listOf("#111111", "222222", "bad", "#333333", "#444444", "#555555", "#666666", "#777777")
        val encoded = AuroraColorCodec.encodeHexList(raw)
        val decoded = AuroraColorCodec.decodeHexList(encoded)
        assertEquals(AuroraColorCodec.MAX_STOPS, decoded.size)
        assertEquals(listOf("#111111", "#222222", "#333333", "#444444", "#555555", "#666666"), decoded)
    }

    @Test
    fun codec_resolveHexList_fallsBackWhenCustomTooShortOrCorrupt() {
        assertEquals(
            AuroraPalettePreset.CUSTOM.hexColors,
            AuroraColorCodec.resolveHexList(AuroraPalettePreset.CUSTOM, "")
        )
        assertEquals(
            AuroraPalettePreset.CUSTOM.hexColors,
            AuroraColorCodec.resolveHexList(AuroraPalettePreset.CUSTOM, "[\"#FF0000\"]")
        )
        assertEquals(
            AuroraPalettePreset.CUSTOM.hexColors,
            AuroraColorCodec.resolveHexList(AuroraPalettePreset.CUSTOM, "{not-json")
        )
        val validJson = AuroraColorCodec.encodeHexList(listOf("#00FF00", "#0000FF"))
        assertEquals(
            listOf("#00FF00", "#0000FF"),
            AuroraColorCodec.resolveHexList(AuroraPalettePreset.CUSTOM, validJson)
        )
    }

    @Test
    fun screen_presetsAddReverseRemoveToggleAndResetFlow() {
        var currentPrefs by mutableStateOf(IslandPreferences())
        var backClicked = false

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                AuroraCustomizerScreen(
                    prefs = currentPrefs,
                    onUpdatePrefs = { transform -> currentPrefs = transform(currentPrefs) },
                    onBack = { backClicked = true }
                )
            }
        }

        fun scrollToAndClick(tag: String) {
            composeRule.onNodeWithTag("aurora_customizer_list")
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).performClick()
        }

        // Initial preview displays the live Aurora underglow
        composeRule.onNodeWithTag("music_aurora_underglow").assertIsDisplayed()

        // Select SUNSET_PULSE preset (4 stops)
        scrollToAndClick("aurora_preset_sunset_pulse")
        assertEquals(AuroraPalettePreset.SUNSET_PULSE, currentPrefs.auroraPreset)

        // Add stop -> switches to CUSTOM with 5 stops
        scrollToAndClick("aurora_add_stop_btn")
        assertEquals(AuroraPalettePreset.CUSTOM, currentPrefs.auroraPreset)
        val afterAdd = AuroraColorCodec.decodeHexList(currentPrefs.auroraCustomColorsJson)
        assertEquals(5, afterAdd.size)

        // Add one more stop -> hits MAX_STOPS (6), button becomes disabled
        scrollToAndClick("aurora_add_stop_btn")
        val atMax = AuroraColorCodec.decodeHexList(currentPrefs.auroraCustomColorsJson)
        assertEquals(AuroraColorCodec.MAX_STOPS, atMax.size)
        composeRule.onNodeWithTag("aurora_add_stop_btn").assertIsNotEnabled()

        // Reverse order
        scrollToAndClick("aurora_reverse_btn")
        assertEquals(atMax.reversed(), AuroraColorCodec.decodeHexList(currentPrefs.auroraCustomColorsJson))

        // Remove first stop -> 5 stops
        scrollToAndClick("aurora_stop_remove_0")
        assertEquals(5, AuroraColorCodec.decodeHexList(currentPrefs.auroraCustomColorsJson).size)

        // Toggle enable off -> underglow hides
        scrollToAndClick("aurora_enable_toggle")
        composeRule.waitForIdle()
        assertFalse(currentPrefs.auroraEnabled)
        assertTrue(composeRule.onAllNodesWithTag("music_aurora_underglow").fetchSemanticsNodes().isEmpty())

        // Reset restores defaults (pinned header)
        composeRule.onNodeWithTag("aurora_reset_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(currentPrefs.auroraEnabled)
        assertEquals(AuroraPalettePreset.CLASSIC_APPLE, currentPrefs.auroraPreset)
        assertEquals("", currentPrefs.auroraCustomColorsJson)
        assertEquals(0.85f, currentPrefs.auroraIntensity, 0.001f)
        assertEquals(1.0f, currentPrefs.auroraSpeedMultiplier, 0.001f)
        assertEquals(24f, currentPrefs.auroraSpreadDp, 0.001f)

        // Back button fires callback
        composeRule.onNodeWithTag("aurora_back_btn").performClick()
        assertTrue(backClicked)
    }
}
