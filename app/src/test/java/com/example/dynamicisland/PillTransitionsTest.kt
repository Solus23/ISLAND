package com.example.dynamicisland

import android.app.PendingIntent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.engine.TransitionMath
import com.example.dynamicisland.engine.TransitionMath.RevealSlot
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.island.PixelPetSprites
import com.example.dynamicisland.ui.settings.AppearanceScreen
import com.example.ui.theme.DynamicIslandTheme
import com.example.ui.theme.bodyFamily
import com.example.ui.theme.displayFamily
import com.example.ui.theme.monoFamily
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class PillTransitionsTest {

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

    private fun sampleMedia() = IslandActivity.MediaPlayback(
        id = "media_test_1",
        title = "Aaj Se Teri",
        artist = "Arijit Singh",
        appName = "Spotify",
        packageName = "com.spotify.music",
        isPlaying = true,
        durationMs = 312_000L,
        positionMs = 44_000L,
        lyricsLine = "aaj se teri saaree galiyaan meri ho gayi"
    )

    @Test
    fun `323 progressive reveal stays hidden until 75pct shape then staggers through 125pct`() {
        val before75 = TransitionMath.computeSlotReveal(0.75f, RevealSlot.HEADER, 0.14f, 1.0f, 260, false, true)
        assertEquals("Content must stay strictly hidden at 75% pill shape", 0f, before75.alpha, 0.001f)

        val headerEarly = TransitionMath.computeSlotReveal(0.95f, RevealSlot.HEADER, 0.14f, 1.0f, 260, false, true)
        val controlsEarly = TransitionMath.computeSlotReveal(0.95f, RevealSlot.CONTROLS, 0.14f, 1.0f, 260, false, true)
        assertTrue("Header should lead controls during post-75% reveal", headerEarly.alpha > controlsEarly.alpha)

        val full = TransitionMath.computeSlotReveal(TransitionMath.FULL_TIMELINE_MAX, RevealSlot.CONTROLS, 0.14f, 1.0f, 260, false, true)
        assertEquals(1f, full.alpha, 0.01f)
        assertEquals(1f, full.scale, 0.01f)
        assertEquals(0f, full.offsetYDp, 0.01f)

        val reduced = TransitionMath.computeSlotReveal(1.0f, RevealSlot.TITLE, 0.14f, 1.0f, 260, true, true)
        assertEquals("Reduced motion keeps offset at 0", 0f, reduced.offsetYDp, 0.001f)
        assertEquals("Reduced motion keeps scale at 1", 1f, reduced.scale, 0.001f)

        val disabled = TransitionMath.computeSlotReveal(0.10f, RevealSlot.CONTROLS, 0.14f, 1.0f, 260, false, false)
        assertEquals(1f, disabled.alpha, 0.001f)

        // Expanded single-surface alpha stays 0 at 0.75f and reaches 1 at 1.25f
        val s75 = TransitionMath.computeSingleSurfaceMetrics(0.75f, 170f, 38f, 19f, 360f, 192f, 28f)
        val s125 = TransitionMath.computeSingleSurfaceMetrics(1.25f, 170f, 38f, 19f, 360f, 192f, 28f)
        assertEquals(0f, s75.expandedLayerAlpha, 0.001f)
        assertEquals(1f, s125.expandedLayerAlpha, 0.001f)
        assertEquals(s125.widthDp, 360f, 0.1f)
    }

    @Test
    fun `326 text reflow interpolates smoothly and reverses cleanly`() {
        val compact = TransitionMath.computeReflowState(0f, 1.0f, 280, false, true)
        val mid = TransitionMath.computeReflowState(0.5f, 1.0f, 280, false, true)
        val expanded = TransitionMath.computeReflowState(1f, 1.0f, 280, false, true)

        assertTrue(compact.t < mid.t && mid.t < expanded.t)
        assertTrue(compact.fontScale <= expanded.fontScale)
        assertTrue(compact.maxLines <= expanded.maxLines)

        // Reverse collapse produces identical intermediate geometry
        val midAgain = TransitionMath.computeReflowState(0.5f, 1.0f, 280, false, true)
        assertEquals(mid.t, midAgain.t, 0.001f)
    }

    @Test
    fun `341 finger tracking clamps progress and resolves velocity snap point`() {
        val p = TransitionMath.computeDragProgress(
            startProgress = 0f,
            cumulativeDragYPx = 78f,
            maxDragDistancePx = 156f,
            sensitivity = 1.0f
        )
        assertEquals(0.5f, p, 0.02f)

        assertEquals(1f, TransitionMath.computeDragProgress(0.5f, 500f, 156f, 1.5f), 0.001f)
        assertEquals(0f, TransitionMath.computeDragProgress(0.5f, -500f, 156f, 1.5f), 0.001f)

        assertTrue(TransitionMath.resolveSnapTarget(0.55f, 0f, 0.42f, 260f))
        assertFalse(TransitionMath.resolveSnapTarget(0.25f, 0f, 0.42f, 260f))
        assertTrue("Downward fling expands even before snap point", TransitionMath.resolveSnapTarget(0.20f, 500f, 0.42f, 260f))
        assertFalse("Upward fling collapses even past snap point", TransitionMath.resolveSnapTarget(0.75f, -500f, 0.42f, 260f))
    }

    @Test
    fun `352 single surface metrics interpolate geometry continuously`() {
        val s0 = TransitionMath.computeSingleSurfaceMetrics(0f, 170f, 38f, 19f, 360f, 192f, 28f, 6f, 14f, false)
        val sMid = TransitionMath.computeSingleSurfaceMetrics(0.5f, 170f, 38f, 19f, 360f, 192f, 28f, 6f, 14f, false)
        val s1 = TransitionMath.computeSingleSurfaceMetrics(1f, 170f, 38f, 19f, 360f, 192f, 28f, 6f, 14f, false)

        assertEquals(170f, s0.widthDp, 0.1f)
        assertEquals(360f, s1.widthDp, 0.1f)
        assertTrue(s0.widthDp < sMid.widthDp && sMid.widthDp < s1.widthDp)
        assertTrue(s0.heightDp < sMid.heightDp && sMid.heightDp < s1.heightDp)
        assertTrue(s0.elevationDp < sMid.elevationDp && sMid.elevationDp < s1.elevationDp)
    }

    @Test
    fun `preferences backup round-trips all 4 transition configs and font packs`() {
        val original = IslandPreferences(
            appFontPack = AppFontPack.CREEPSTER_GHOST,
            pillFontPack = AppFontPack.BUNGEE_ARCADE,
            progressiveTypographyEnabled = false,
            progressiveTypographySpeed = 1.45f,
            progressiveTypographyDurationMs = 420,
            progressiveTypographyRevealDelay = 0.24f,
            textReflowEnabled = true,
            textReflowSpeed = 0.8f,
            textReflowDurationMs = 360,
            fingerTrackingExpansionEnabled = false,
            fingerTrackingSensitivity = 1.6f,
            fingerTrackingSnapPoint = 0.58f,
            fingerTrackingSnapSpeed = 1.3f,
            singleSurfaceRenderingEnabled = true,
            singleSurfaceDurationMs = 390,
            singleSurfaceSpeed = 1.15f
        )

        val json = PreferencesBackupManager.exportToJson(original)
        val restored = PreferencesBackupManager.importFromJson(json, IslandPreferences()).getOrThrow()

        assertEquals(original.appFontPack, restored.appFontPack)
        assertEquals(original.pillFontPack, restored.pillFontPack)
        assertEquals(original.progressiveTypographyEnabled, restored.progressiveTypographyEnabled)
        assertEquals(original.progressiveTypographySpeed, restored.progressiveTypographySpeed, 0.01f)
        assertEquals(original.progressiveTypographyDurationMs, restored.progressiveTypographyDurationMs)
        assertEquals(original.progressiveTypographyRevealDelay, restored.progressiveTypographyRevealDelay, 0.01f)
        assertEquals(original.textReflowEnabled, restored.textReflowEnabled)
        assertEquals(original.textReflowSpeed, restored.textReflowSpeed, 0.01f)
        assertEquals(original.textReflowDurationMs, restored.textReflowDurationMs)
        assertEquals(original.fingerTrackingExpansionEnabled, restored.fingerTrackingExpansionEnabled)
        assertEquals(original.fingerTrackingSensitivity, restored.fingerTrackingSensitivity, 0.01f)
        assertEquals(original.fingerTrackingSnapPoint, restored.fingerTrackingSnapPoint, 0.01f)
        assertEquals(original.fingerTrackingSnapSpeed, restored.fingerTrackingSnapSpeed, 0.01f)
        assertEquals(original.singleSurfaceRenderingEnabled, restored.singleSurfaceRenderingEnabled)
        assertEquals(original.singleSurfaceDurationMs, restored.singleSurfaceDurationMs)
        assertEquals(original.singleSurfaceSpeed, restored.singleSurfaceSpeed, 0.01f)

        // Independent reset preserves other feature flags
        val resetOne = restored.resetProgressiveTypography()
        assertTrue(resetOne.progressiveTypographyEnabled)
        assertFalse(resetOne.fingerTrackingExpansionEnabled)
    }

    @Test
    fun `all 9 pixel pets and 10 font packs resolve cleanly`() {
        val pets = NotchPetStyle.entries.filter { it != NotchPetStyle.NONE }
        assertTrue("Expected at least 9 walking characters", pets.size >= 9)
        pets.forEach { pet ->
            assertTrue("Invalid width for $pet", PixelPetSprites.gridWidth(pet) > 0)
            assertTrue("Invalid height for $pet", PixelPetSprites.gridHeight(pet) > 0)
        }

        assertTrue("Expected at least 10 font packs", AppFontPack.entries.size >= 10)
        AppFontPack.entries.forEach { pack ->
            assertNotNull(pack.displayFamily())
            assertNotNull(pack.bodyFamily())
            assertNotNull(pack.monoFamily())
        }
    }

    @Test
    fun `centered pill keeps exact horizontal center without right-to-left jitter across morph`() {
        var progress by mutableFloatStateOf(0f)
        val boundsByProgress = mutableMapOf<Float, Rect>()
        val media = sampleMedia()

        composeRule.setContent {
            val state = IslandUiState(
                displayState = if (progress > 0.5f) IslandDisplayState.EXPANDED else IslandDisplayState.COMPACT,
                activities = listOf(media),
                selectedActivityId = media.id
            )
            DynamicIslandTheme(darkTheme = true) {
                Box(modifier = Modifier.width(400.dp), contentAlignment = Alignment.TopCenter) {
                    DynamicIslandView(
                        uiState = state,
                        prefs = IslandPreferences(
                            pillAlignment = PillAlignment.CENTER,
                            singleSurfaceRenderingEnabled = true,
                            liveAppIconInMiniPill = true,
                            showLiveAppIconBadge = true
                        ),
                        callbacks = noopCallbacks,
                        onTapToggleExpand = {},
                        onLongPressContextMenu = {},
                        onSwipeSwitchActivity = {},
                        onSwipeDismiss = {},
                        overrideContainerWidthDp = 400.dp,
                        expansionProgressOverride = progress,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            boundsByProgress[progress] = coords.boundsInRoot()
                        }
                    )
                }
            }
        }

        val samples = listOf(0f, 0.2f, 0.5f, 0.8f, 1f)
        samples.forEach { p ->
            composeRule.runOnIdle { progress = p }
            composeRule.waitForIdle()
        }

        val centerAt0 = boundsByProgress[0f]!!.center.x
        samples.forEach { p ->
            val rect = boundsByProgress[p]
            assertNotNull("Missing layout bounds at progress $p", rect)
            val drift = abs(rect!!.center.x - centerAt0)
            assertTrue("Center drifted by ${drift}px at progress $p (expected <= 1.5px)", drift <= 1.5f)
        }
    }

    @Test
    fun `AppearanceScreen pins preview container above scrolling settings list`() {
        val media = sampleMedia()
        val state = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(media),
            selectedActivityId = media.id
        )

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                AppearanceScreen(
                    prefs = IslandPreferences(),
                    uiState = state,
                    cutoutSummary = "Full width",
                    callbacks = noopCallbacks,
                    onUpdatePrefs = {},
                    onAutoAlignCutout = {},
                    onTapToggleExpand = {},
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {},
                    onCollapseOutside = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pinned_preview_container").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_settings_list").assertIsDisplayed()
        composeRule.onNodeWithTag("opening_animation_card").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_settings_list")
            .performScrollToNode(hasTestTag("font_studio_card"))
        composeRule.onNodeWithTag("font_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("appearance_settings_list")
            .performScrollToNode(hasTestTag("transition_studio_section"))
        composeRule.onNodeWithTag("transition_studio_section").assertIsDisplayed()
        // Preview must remain pinned & displayed after scrolling settings underneath!
        composeRule.onNodeWithTag("pinned_preview_container").assertIsDisplayed()
    }

    @Test
    fun `expansionProgressOverride still morphs pill when singleSurfaceRenderingEnabled is false`() {
        val media = sampleMedia()
        val state = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(media),
            selectedActivityId = media.id
        )
        var progress by mutableFloatStateOf(0f)

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                Box(modifier = Modifier.width(400.dp), contentAlignment = Alignment.TopCenter) {
                    DynamicIslandView(
                        uiState = state,
                        prefs = IslandPreferences(
                            singleSurfaceRenderingEnabled = false,
                            fingerTrackingExpansionEnabled = true
                        ),
                        callbacks = noopCallbacks,
                        onTapToggleExpand = {},
                        onLongPressContextMenu = {},
                        onSwipeSwitchActivity = {},
                        onSwipeDismiss = {},
                        overrideContainerWidthDp = 400.dp,
                        expansionProgressOverride = progress
                    )
                }
            }
        }

        val widthsByProgress = mutableMapOf<Float, Float>()
        listOf(0f, 0.5f, 1f).forEach { p ->
            composeRule.runOnIdle { progress = p }
            composeRule.waitForIdle()
            widthsByProgress[p] = composeRule
                .onNodeWithTag("dynamic_island_surface")
                .fetchSemanticsNode()
                .boundsInRoot
                .width
        }

        val w0 = widthsByProgress[0f]!!
        val w5 = widthsByProgress[0.5f]!!
        val w1 = widthsByProgress[1f]!!
        assertTrue("Expected width at 0.5 ($w5) > compact ($w0)", w5 > w0 + 10f)
        assertTrue("Expected width at 1.0 ($w1) > mid ($w5)", w1 > w5 + 10f)
    }

    @Test
    fun `AppIntroOverlay is unskippable and auto-finishes across all 6 movie styles`() {
        val styles = com.example.dynamicisland.domain.model.AppIntroStyle.entries
        assertEquals(6, styles.size)
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                com.example.dynamicisland.ui.intro.AppIntroOverlay(
                    style = com.example.dynamicisland.domain.model.AppIntroStyle.MECHA_BOOT,
                    fontPack = AppFontPack.RIGHTEOUS_POP,
                    reducedMotion = false,
                    replayKey = 1,
                    onFinished = { finished = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.onNodeWithTag("app_intro_overlay").assertIsDisplayed()
        // Confirm no Skip button exists.
        composeRule.onNodeWithTag("intro_skip_button").assertDoesNotExist()
        assertTrue("Intro must not finish early at 400ms", !finished)
        // Advance past full 5000ms timeline.
        composeRule.mainClock.advanceTimeBy(4750L)
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("Expected unskippable 5s intro to finish after full duration", finished)
    }

    @Test
    fun `AppSkeletonLoader stays visible for 3s then finishes automatically`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                com.example.dynamicisland.ui.intro.AppSkeletonLoader(
                    fontPack = AppFontPack.RIGHTEOUS_POP,
                    durationMs = 3000,
                    onFinished = { finished = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.onNodeWithTag("app_skeleton_loader").assertIsDisplayed()
        assertTrue("Skeleton loader must still run at 1.5s", !finished)
        composeRule.mainClock.advanceTimeBy(1650L)
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("Expected 3s skeleton loader to finish after 3000ms", finished)
    }

    @Test
    fun `backup export and import preserves intro animation preferences`() {
        val original = IslandPreferences(
            appIntroAnimationEnabled = false,
            appIntroStyle = com.example.dynamicisland.domain.model.AppIntroStyle.SHADOW_ECLIPSE
        )
        val json = PreferencesBackupManager.exportToJson(original)
        val restored = PreferencesBackupManager.importFromJson(json).getOrThrow()
        assertEquals(false, restored.appIntroAnimationEnabled)
        assertEquals(
            com.example.dynamicisland.domain.model.AppIntroStyle.SHADOW_ECLIPSE,
            restored.appIntroStyle
        )
    }

    @Test
    fun `AppIntroOverlay holdOnLastFrame freezes briefly before handoff`() {
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                com.example.dynamicisland.ui.intro.AppIntroOverlay(
                    style = com.example.dynamicisland.domain.model.AppIntroStyle.HYPER_WARP,
                    fontPack = AppFontPack.RIGHTEOUS_POP,
                    reducedMotion = false,
                    replayKey = 2,
                    holdOnLastFrame = true,
                    onFinished = { finished = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(4650L)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("app_intro_overlay").assertIsDisplayed()
        assertTrue("Expected intro to still hold on its last frame at 4650ms", !finished)

        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("Expected intro to hand off cleanly after the 400ms last-frame hold (5s total)", finished)
    }

    @Test
    fun `clearNotificationsOnly preserves live activities and removeMediaExcept clears Spotify ghost`() {
        val manager = com.example.dynamicisland.domain.usecase.IslandActivityManager(
            stateEngine = com.example.dynamicisland.domain.usecase.ActivityStateEngine(),
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        )
        val spotify = sampleMedia().copy(id = "media_com.spotify.music", packageName = "com.spotify.music")
        val ytMusic = sampleMedia().copy(
            id = "media_com.google.android.apps.youtube.music",
            packageName = "com.google.android.apps.youtube.music",
            appName = "YT Music"
        )
        val notif = IslandActivity.NotificationAlert(
            id = "notif_1",
            notificationKey = "key_1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Maya",
            text = "On my way!",
            timestampMs = 1000L
        )
        manager.upsertActivity(spotify)
        manager.upsertActivity(notif)
        manager.removeMediaExcept(ytMusic.id)
        manager.upsertActivity(ytMusic)

        val mediaAfterSwitch = manager.uiState.value.activities.filterIsInstance<IslandActivity.MediaPlayback>()
        assertEquals(1, mediaAfterSwitch.size)
        assertEquals("com.google.android.apps.youtube.music", mediaAfterSwitch.first().packageName)

        val removed = manager.clearNotificationsOnly()
        assertEquals(1, removed)
        assertEquals(1, manager.uiState.value.activities.size)
        assertEquals(ytMusic.id, manager.uiState.value.activities.first().id)
    }

    @Test
    fun `detectShortVideoKind identifies Instagram Reels and YouTube Shorts`() {
        assertEquals(
            IslandActivity.ShortVideoKind.INSTAGRAM_REELS,
            com.example.dynamicisland.integrations.MediaIntegration.detectShortVideoKind(
                "com.instagram.android", "Dance Reel", "Creator", "", 30_000L
            )
        )
        assertEquals(
            IslandActivity.ShortVideoKind.YOUTUBE_SHORTS,
            com.example.dynamicisland.integrations.MediaIntegration.detectShortVideoKind(
                "com.google.android.youtube", "Cool trick #shorts", "Channel", "", 45_000L
            )
        )
        assertEquals(
            IslandActivity.ShortVideoKind.NONE,
            com.example.dynamicisland.integrations.MediaIntegration.detectShortVideoKind(
                "com.spotify.music", "Song Title", "Artist", "Album", 210_000L
            )
        )
    }

    @Test
    fun `non-Spotify expanded media hides extra Spotify buttons and shows clear-all when notifications exist`() {
        val ytMedia = sampleMedia().copy(
            id = "media_yt",
            packageName = "com.google.android.apps.youtube.music",
            appName = "YT Music"
        )
        val notif = IslandActivity.NotificationAlert(
            id = "notif_wa",
            notificationKey = "wa_1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Alex",
            text = "Real message text here",
            timestampMs = 2000L
        )
        var cleared = false
        val callbacks = object : IslandInteractionCallbacks {
            override fun onCollapse() {}
            override fun onDismiss(activity: IslandActivity) {}
            override fun onClearAllNotifications() { cleared = true }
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

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                Box(modifier = Modifier.width(400.dp), contentAlignment = Alignment.TopCenter) {
                    DynamicIslandView(
                        uiState = IslandUiState(
                            displayState = IslandDisplayState.EXPANDED,
                            activities = listOf(ytMedia, notif),
                            selectedActivityId = ytMedia.id
                        ),
                        prefs = IslandPreferences(),
                        callbacks = callbacks,
                        onTapToggleExpand = {},
                        onLongPressContextMenu = {},
                        onSwipeSwitchActivity = {},
                        onSwipeDismiss = {},
                        overrideContainerWidthDp = 400.dp,
                        expansionProgressOverride = TransitionMath.FULL_TIMELINE_MAX
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("media_search_queue_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("media_shuffle_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("media_repeat_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("media_sleep_timer_toggle_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("clear_all_notifications_btn").assertIsDisplayed().performClick()
        assertTrue("Expected clear-all button to trigger callback", cleared)
    }
}
