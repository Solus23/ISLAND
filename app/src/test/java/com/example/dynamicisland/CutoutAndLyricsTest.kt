package com.example.dynamicisland

import android.app.PendingIntent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.CutoutProtectionMode
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.SyncedLyricsResolver
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.utils.CutoutHelper
import com.example.dynamicisland.utils.OverlayBoundsManager
import com.example.ui.theme.DynamicIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CutoutAndLyricsTest {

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
    fun `computeCutoutNoGoWidthDp handles AUTO MANUAL HYBRID and landscape`() {
        val a14 = CutoutHelper.galaxyA145gPreset()

        // AUTO with detected Galaxy A14 cutout + padding (46 + 4*2 = 54)
        val autoDetected = OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = IslandPreferences(
                cutoutProtectionMode = CutoutProtectionMode.AUTO,
                cutoutManualPaddingDp = 4f
            ),
            detectedCalibration = a14,
            isLandscape = false
        )
        assertEquals(54f, autoDetected, 0.01f)

        // AUTO with GALAXY_A14_5G profile fallback even when no cutout is detected
        val autoProfile = OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = IslandPreferences(
                cutoutProtectionMode = CutoutProtectionMode.AUTO,
                cutoutProfile = CutoutProfile.GALAXY_A14_5G,
                cutoutManualPaddingDp = 2f
            ),
            detectedCalibration = null,
            isLandscape = false
        )
        assertEquals(50f, autoProfile, 0.01f)

        // MANUAL uses manual width + padding (70 + 3*2 = 76)
        val manual = OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = IslandPreferences(
                cutoutProtectionMode = CutoutProtectionMode.MANUAL,
                cutoutManualWidthDp = 70f,
                cutoutManualPaddingDp = 3f
            ),
            detectedCalibration = a14,
            isLandscape = false
        )
        assertEquals(76f, manual, 0.01f)

        // HYBRID takes max(auto, manual) + padding (max(46, 62) + 2*2 = 66)
        val hybrid = OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = IslandPreferences(
                cutoutProtectionMode = CutoutProtectionMode.HYBRID,
                cutoutManualWidthDp = 62f,
                cutoutManualPaddingDp = 2f
            ),
            detectedCalibration = a14,
            isLandscape = false
        )
        assertEquals(66f, hybrid, 0.01f)

        // Landscape disables portrait cutout no-go zone
        val landscape = OverlayBoundsManager.computeCutoutNoGoWidthDp(
            prefs = IslandPreferences(
                cutoutProtectionMode = CutoutProtectionMode.HYBRID,
                cutoutManualWidthDp = 80f
            ),
            detectedCalibration = a14,
            isLandscape = true
        )
        assertEquals(0f, landscape, 0.01f)
    }

    @Test
    fun `SyncedLyricsResolver interpolates words for standard LRC lines`() {
        val resolver = SyncedLyricsResolver()
        val lrc = """
            [00:01.00]Hello bright morning sky
            [00:05.00]Walking into golden light
        """.trimIndent()

        val parsed = resolver.parseLocal(lrc, source = "lrclib")
        assertNotNull(parsed)
        assertTrue(parsed!!.isTimestamped)

        val startFrame = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 1100L, durationMs = 12000L)
        assertNotNull(startFrame)
        assertEquals("Hello bright morning sky", startFrame!!.lineText)
        assertEquals(0, startFrame.activeWordIndex)

        val midFrame = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 3100L, durationMs = 12000L)
        assertNotNull(midFrame)
        assertEquals(2, midFrame!!.activeWordIndex)

        val nextLineFrame = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 5200L, durationMs = 12000L)
        assertNotNull(nextLineFrame)
        assertEquals("Walking into golden light", nextLineFrame!!.lineText)
        assertEquals(0, nextLineFrame.activeWordIndex)
    }

    @Test
    fun `SyncedLyricsResolver honors enhanced LRC per-word timestamps`() {
        val resolver = SyncedLyricsResolver()
        val enhanced = "[00:10.00]<00:10.00>Night <00:10.80>falls <00:12.00>quietly <00:13.20>now"

        val parsed = resolver.parseLocal(enhanced, source = "metadata")
        assertNotNull(parsed)
        assertTrue(parsed!!.wordLines.isNotEmpty())

        val word0 = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 10_200L, durationMs = 60_000L)
        val word1 = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 10_900L, durationMs = 60_000L)
        val word2 = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 12_100L, durationMs = 60_000L)
        val word3 = SyncedLyricsResolver.resolveFrame(parsed, positionMs = 13_400L, durationMs = 60_000L)

        assertEquals("Night falls quietly now", word0?.lineText)
        assertEquals(0, word0?.activeWordIndex)
        assertEquals(1, word1?.activeWordIndex)
        assertEquals(2, word2?.activeWordIndex)
        assertEquals(3, word3?.activeWordIndex)
    }

    @Test
    fun `cleanTrackTitle and cleanArtistName strip YouTube metadata noise`() {
        assertEquals(
            "Nazar Lagi",
            SyncedLyricsResolver.cleanTrackTitle("Nazar Lagi (Official Music Video) | Full Song [4K]")
        )
        assertEquals(
            "Midnight City",
            SyncedLyricsResolver.cleanTrackTitle("Midnight City [Lyrics]")
        )
        assertEquals(
            "Arijit Singh",
            SyncedLyricsResolver.cleanArtistName("Arijit Singh - Topic")
        )
        assertEquals(
            "Coldplay",
            SyncedLyricsResolver.cleanArtistName("ColdplayVEVO")
        )
    }

    @Test
    fun `split-wing compact island keeps cutout no-go zone clear of song title`() {
        val manager = IslandActivityManager()
        manager.upsertActivity(
            IslandActivity.MediaPlayback(
                id = "media_cutout",
                title = "Nazar Lagi",
                artist = "Test Artist",
                appName = "Spotify",
                packageName = "com.spotify.music",
                isPlaying = true,
                durationMs = 200_000L,
                positionMs = 40_000L
            )
        )

        composeRule.setContent {
            val state by manager.uiState.collectAsState()
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = state,
                    prefs = IslandPreferences(
                        cutoutProfile = CutoutProfile.GALAXY_A14_5G,
                        cutoutProtectionMode = CutoutProtectionMode.AUTO
                    ),
                    cutoutCalibration = CutoutHelper.galaxyA145gPreset(),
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
        composeRule.onNodeWithTag("camera_cutout_nogo_zone", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Nazar Lagi").assertDoesNotExist()
    }

    @Test
    fun `CameraCollarToPillShape always uses Outline Rounded when expanded even at morph 0`() {
        val shape = com.example.dynamicisland.ui.glass.CameraCollarToPillShape(
            morphProgress = 0f,
            earRadiusPx = 40f,
            pillCornerPx = 60f
        )
        val density = androidx.compose.ui.unit.Density(density = 2f, fontScale = 1f)
        val outline = shape.createOutline(
            size = androidx.compose.ui.geometry.Size(width = 760f, height = 384f), // 192dp tall
            layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
            density = density
        )
        assertTrue(outline is androidx.compose.ui.graphics.Outline.Rounded)
    }

    @Test
    fun `IdleQuickHubContent keeps close button visible when flip clock is enabled`() {
        val prefs = IslandPreferences(showHubFlipClock = true, showHubQuickCalc = true)
        val tokens = com.example.dynamicisland.engine.LiquidGlassEngine.resolveTokens(
            displayState = com.example.dynamicisland.domain.model.IslandDisplayState.EXPANDED,
            activity = null,
            prefs = prefs,
            systemDarkTheme = true
        )
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                com.example.dynamicisland.ui.island.IdleQuickHubContent(
                    prefs = prefs,
                    tokens = tokens,
                    onCopyResult = {},
                    onOpenApp = {},
                    onClose = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flip_clock_glance_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("idle_hub_close_icon_btn").assertIsDisplayed()
    }

    @Test
    fun `PixelPetSprites uses detailed 2D grids for cat and ghost`() {
        assertEquals(16, com.example.dynamicisland.ui.island.PixelPetSprites.gridWidth(com.example.dynamicisland.domain.model.NotchPetStyle.CYBER_CAT))
        assertEquals(13, com.example.dynamicisland.ui.island.PixelPetSprites.gridHeight(com.example.dynamicisland.domain.model.NotchPetStyle.CYBER_CAT))
        assertEquals(16, com.example.dynamicisland.ui.island.PixelPetSprites.gridWidth(com.example.dynamicisland.domain.model.NotchPetStyle.GHOST))
        assertEquals(13, com.example.dynamicisland.ui.island.PixelPetSprites.gridHeight(com.example.dynamicisland.domain.model.NotchPetStyle.GHOST))
    }
}
