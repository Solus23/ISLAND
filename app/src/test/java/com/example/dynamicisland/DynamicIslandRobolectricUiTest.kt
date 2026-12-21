package com.example.dynamicisland

import android.app.PendingIntent
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.settings.DynamicIslandApp
import com.example.dynamicisland.ui.settings.MainViewModel
import com.example.ui.theme.DynamicIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DynamicIslandRobolectricUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val noopCallbacks = object : IslandInteractionCallbacks {
        override fun onCollapse() {}
        override fun onDismiss(activity: IslandActivity) {}
        override fun onSelectActivity(activityId: String) {}
        override fun onSwitchNext() {}
        override fun onOpenSource(activity: IslandActivity) {}
        override fun onTriggerNotificationAction(intent: PendingIntent?) {}
        override fun onMediaTogglePlayPause() {}
        override fun onMediaNext() {}
        override fun onMediaPrevious() {}
        override fun onTimerToggle() {}
        override fun onTimerReset() {}
        override fun onStopwatchToggle() {}
        override fun onStopwatchLap() {}
        override fun onStopwatchReset() {}
        override fun onCloseContextMenu() {}
    }

    @Test
    fun `compact and expanded island render and toggle via tap`() {
        val manager = IslandActivityManager()
        manager.upsertActivity(
            IslandActivity.MediaPlayback(
                id = "media_test",
                title = "Aurora Waves",
                artist = "Glass Ensemble",
                appName = "Music",
                packageName = "com.example.music",
                isPlaying = true,
                durationMs = 180_000L,
                positionMs = 30_000L
            )
        )

        composeRule.setContent {
            val state by manager.uiState.collectAsState()
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = state,
                    prefs = IslandPreferences(),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = { manager.toggleExpanded() },
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compact_active_pill").assertIsDisplayed()
        composeRule.onNodeWithText("Aurora Waves").assertIsDisplayed()

        // Tap to expand
        composeRule.onNodeWithTag("dynamic_island_surface").performClick()
        composeRule.waitForIdle()

        assertEquals(IslandDisplayState.EXPANDED, manager.uiState.value.displayState)
        composeRule.onNodeWithTag("expanded_island_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("media_play_pause_btn").assertIsDisplayed()
    }

    @Test
    fun `twin-pill bubble and stacked glass peek render with multiple activities`() {
        val manager = IslandActivityManager()
        manager.upsertActivity(
            IslandActivity.MediaPlayback(
                id = "media_1",
                title = "Night Drive",
                artist = "Synth",
                appName = "Music",
                packageName = "com.example.music",
                isPlaying = false,
                durationMs = 180_000L,
                positionMs = 45_000L
            )
        )
        manager.upsertActivity(
            IslandActivity.TimerActivity(
                id = "timer_1",
                label = "Tea",
                totalDurationMs = 60_000L,
                remainingMs = 30_000L,
                isRunning = false,
                endElapsedMs = 0L
            )
        )

        composeRule.setContent {
            val state by manager.uiState.collectAsState()
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = state,
                    prefs = IslandPreferences(enableSplitBubble = true, enableLiveWaveform = false),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = { manager.toggleExpanded() },
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detached_secondary_bubble").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)

        // Expand with multiple activities active — no separate box underneath the extended pill
        composeRule.onNodeWithTag("dynamic_island_surface").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expanded_island_panel").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)

        // Switch activities while expanded — still no separate box underneath
        manager.switchActivity(1)
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)

        // Repeated collapse and expand — never leaves a detached box
        manager.collapse()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)
        manager.expand()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expanded_island_panel").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)
    }

    @Test
    fun `surface engine selects pure amoled for compact and solid charcoal for expanded adaptive mode`() {
        val adaptivePrefs = IslandPreferences(stylePreset = IslandStylePreset.ADAPTIVE)
        assertTrue(LiquidGlassEngine.shouldUseTrueAmoledSurface(IslandDisplayState.COMPACT, adaptivePrefs))
        assertTrue(LiquidGlassEngine.shouldUseTrueAmoledSurface(IslandDisplayState.IDLE, adaptivePrefs))
        assertFalse(LiquidGlassEngine.shouldUseTrueAmoledSurface(IslandDisplayState.EXPANDED, adaptivePrefs))

        val expandedTokens = LiquidGlassEngine.resolveTokens(
            displayState = IslandDisplayState.EXPANDED,
            activity = null,
            prefs = adaptivePrefs,
            systemDarkTheme = true
        )
        assertEquals(1.0f, expandedTokens.surfaceAlpha, 0.001f)
        assertEquals(0, expandedTokens.blurRadiusPx)
        assertFalse(expandedTokens.isLightGlass)

        val amoledPrefs = IslandPreferences(stylePreset = IslandStylePreset.AMOLED)
        assertTrue(LiquidGlassEngine.shouldUseTrueAmoledSurface(IslandDisplayState.EXPANDED, amoledPrefs))
    }

    @Test
    fun `customization dashboard navigates across all five tabs and updates preview`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val viewModel = MainViewModel(container)

        composeRule.setContent {
            DynamicIslandApp(viewModel = viewModel)
        }

        // Wait for the unskippable 5s movie intro + 3s gaming loading screen to finish.
        composeRule.mainClock.advanceTimeBy(8500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("island_preview_stage").assertIsDisplayed()

        // Scroll to demo timer button inside Home scrolling list beneath pinned preview
        composeRule.onNodeWithTag("home_settings_list")
            .performScrollToNode(hasTestTag("start_demo_timer_btn"))
        composeRule.onNodeWithTag("start_demo_timer_btn").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        assertTrue(viewModel.islandUiState.value.activities.isNotEmpty())
        composeRule.onNodeWithTag("home_settings_list")
            .performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compact_active_pill", useUnmergedTree = true).assertIsDisplayed()

        // Navigate through Appearance, Activities, Gestures, Settings
        composeRule.onNodeWithTag("nav_appearance").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_activities").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activities_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_gestures").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gestures_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        container.timerIntegration.resetTimer()
    }
}
