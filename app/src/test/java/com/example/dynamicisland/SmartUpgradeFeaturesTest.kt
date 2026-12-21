package com.example.dynamicisland

import android.app.PendingIntent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.dynamicisland.data.ActivityHistoryRepository
import com.example.dynamicisland.data.CustomActivityIconRepository
import com.example.dynamicisland.domain.model.ActivityHistoryEntry
import com.example.dynamicisland.domain.model.ActivityHistoryStatus
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityPriorityMode
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.BuiltInActivityIcon
import com.example.dynamicisland.domain.model.CustomIconAssignment
import com.example.dynamicisland.domain.model.ExtendedPanelPreset
import com.example.dynamicisland.domain.model.HapticEvent
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.NotificationGroupPriorityMode
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.AdaptivePillSizer
import com.example.dynamicisland.engine.HapticSyncCoordinator
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.engine.NotificationGroupEngine
import com.example.dynamicisland.ui.island.ActivityHistoryActions
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.ExtendedPageIndicatorRow
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.island.LocalActivityHistoryActions
import com.example.dynamicisland.ui.island.LocalActivityHistoryEntries
import com.example.dynamicisland.ui.island.SmartActivityHistoryPanel
import com.example.dynamicisland.ui.island.SmartNotificationGroupStrip
import com.example.ui.theme.DynamicIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SmartUpgradeFeaturesTest {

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
    fun adaptivePillSizer_adaptsByActivityLyricsFontScaleAndLandscape() {
        val prefs = IslandPreferences(adaptiveExpandedSizingEnabled = true, showMediaLyrics = true)
        val mediaWithLyrics = IslandActivity.MediaPlayback(
            id = "m1",
            title = "Midnight",
            artist = "Artist",
            album = "Album",
            appName = "Spotify",
            packageName = "com.spotify.music",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 45_000L,
            lyricsLine = "Running through the night"
        )
        val timer = IslandActivity.TimerActivity(
            id = "t1",
            label = "Pasta",
            totalDurationMs = 60_000L,
            remainingMs = 30_000L,
            isRunning = true,
            endElapsedMs = 90_000L
        )
        val longNotif = IslandActivity.NotificationAlert(
            id = "n1",
            notificationKey = "n1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Team Chat",
            text = "A".repeat(260),
            timestampMs = 1000L,
            isClearable = true
        )

        val mediaDims = AdaptivePillSizer.calculate(mediaWithLyrics, listOf(mediaWithLyrics), prefs, 412f)
        val timerDims = AdaptivePillSizer.calculate(timer, listOf(timer), prefs, 412f)
        val notifDims = AdaptivePillSizer.calculate(longNotif, listOf(longNotif), prefs, 412f)
        val largeFontDims = AdaptivePillSizer.calculate(mediaWithLyrics, listOf(mediaWithLyrics), prefs, 412f, fontScale = 1.35f)
        val landscapeDims = AdaptivePillSizer.calculate(longNotif, listOf(longNotif), prefs, 915f, isLandscape = true)

        assertTrue("Media with lyrics should be taller than compact timer", mediaDims.heightDp > timerDims.heightDp)
        assertTrue("Long notification should be taller than compact timer", notifDims.heightDp > timerDims.heightDp)
        assertTrue("Large fontScale should increase height", largeFontDims.heightDp > mediaDims.heightDp)
        assertTrue("Landscape height should stay bounded", landscapeDims.heightDp <= 208f)

        val fixedPresetDims = AdaptivePillSizer.calculate(
            timer,
            listOf(timer),
            prefs.copy(adaptiveExpandedSizingEnabled = false, preferredPanelPreset = ExtendedPanelPreset.AUTO),
            412f
        )
        assertEquals(AdaptivePillSizer.STANDARD_HEIGHT_DP, fixedPresetDims.heightDp, 0.01f)
    }

    @Test
    fun activityPriorityMode_reordersWithoutDroppingLowerPriority() {
        val manager = IslandActivityManager()
        val media = IslandActivity.MediaPlayback(
            id = "media_1",
            title = "Track",
            artist = "Band",
            album = "LP",
            appName = "Spotify",
            packageName = "com.spotify.music",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 10_000L,
            priority = ActivityPriority.MEDIUM,
            updatedAtMs = 100L
        )
        val notif = IslandActivity.NotificationAlert(
            id = "notif_1",
            notificationKey = "notif_1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Alex",
            text = "Hello",
            timestampMs = 120L,
            isClearable = true,
            priority = ActivityPriority.HIGH,
            updatedAtMs = 120L
        )
        manager.upsertActivity(media)
        manager.upsertActivity(notif)
        assertEquals(2, manager.uiState.value.activities.size)

        manager.setPriorityMode(ActivityPriorityMode.MEDIA_FIRST)
        assertEquals(2, manager.uiState.value.activities.size)
        assertEquals("media_1", manager.uiState.value.activities.first().id)

        manager.setPriorityMode(ActivityPriorityMode.CALLS_AND_ALERTS)
        assertEquals(2, manager.uiState.value.activities.size)
        assertEquals("notif_1", manager.uiState.value.activities.first().id)
    }

    @Test
    fun hapticSyncCoordinator_honorsTogglesAndAmplitudeBounds() {
        val enabledPrefs = IslandPreferences(hapticFeedback = true, hapticIntensity = 0.8f)
        assertTrue(HapticSyncCoordinator.shouldFire(HapticEvent.EXPAND, enabledPrefs))
        assertTrue(HapticSyncCoordinator.shouldFire(HapticEvent.PAGE_SWITCH, enabledPrefs))
        assertFalse(HapticSyncCoordinator.shouldFire(HapticEvent.EXPAND, enabledPrefs.copy(hapticFeedback = false)))
        assertFalse(HapticSyncCoordinator.shouldFire(HapticEvent.EXPAND, enabledPrefs.copy(hapticOnExpand = false)))
        assertTrue(HapticSyncCoordinator.resolveDurationMs(HapticEvent.DISMISS) > HapticSyncCoordinator.resolveDurationMs(HapticEvent.PAGE_SWITCH))
        val amp = HapticSyncCoordinator.resolveAmplitude(HapticEvent.EXPAND, 0.7f)
        assertTrue(amp in 18..255)
    }

    @Test
    fun notificationGroupEngine_groupsDeduplicatesAndOrdersByPriority() {
        val n1 = IslandActivity.NotificationAlert(
            id = "wa_1", notificationKey = "wa_1", packageName = "com.whatsapp", appName = "WhatsApp",
            title = "Mom", text = "Dinner?", conversationTitle = "Family", timestampMs = 100L, isClearable = true
        )
        val n2 = IslandActivity.NotificationAlert(
            id = "wa_2", notificationKey = "wa_2", packageName = "com.whatsapp", appName = "WhatsApp",
            title = "Dad", text = "On my way", conversationTitle = "Family", timestampMs = 200L, isClearable = true
        )
        val n3 = IslandActivity.NotificationAlert(
            id = "bank_1", notificationKey = "bank_1", packageName = "com.bank", appName = "Bank",
            title = "Security Alert", text = "OTP 123456", otpCode = "123456", timestampMs = 150L, isClearable = true
        )

        val urgentOrder = NotificationGroupEngine.group(
            listOf(n1, n2, n2, n3),
            NotificationGroupPriorityMode.URGENT_FIRST
        )
        assertEquals(2, urgentOrder.size)
        assertEquals("com.bank", urgentOrder.first().packageName)
        assertEquals(2, urgentOrder.last().count)

        val convoOrder = NotificationGroupEngine.group(
            listOf(n1, n2, n3),
            NotificationGroupPriorityMode.CONVERSATIONS_FIRST
        )
        assertEquals("com.whatsapp", convoOrder.first().packageName)
        assertEquals("Family", convoOrder.first().conversationTitle)
    }

    @Test
    fun activityHistoryRepository_dedupesFinishesPrunesAndRoundTripsJson() {
        val now = 10_000_000_000L
        val e1 = ActivityHistoryEntry(
            id = "t1", activityType = ActivityType.TIMER, packageName = "com.example",
            appName = "Timer", title = "Pasta Timer", startTimeMs = now - 10_000L, status = ActivityHistoryStatus.ACTIVE
        )
        val list1 = ActivityHistoryRepository.upsertEntry(emptyList(), e1, retentionDays = 7, maxItems = 20, nowMs = now)
        assertEquals(1, list1.size)

        // Rapid duplicate should be ignored
        val dup = e1.copy(startTimeMs = now - 9_000L)
        val list2 = ActivityHistoryRepository.upsertEntry(list1, dup, retentionDays = 7, maxItems = 20, nowMs = now)
        assertEquals(1, list2.size)

        // Mark finished
        val finished = ActivityHistoryRepository.finishEntry(list2, "t1", ActivityHistoryStatus.COMPLETED, now, 7, 20)
        assertEquals(ActivityHistoryStatus.COMPLETED, finished.first().status)
        assertEquals(now, finished.first().endTimeMs)

        // Retention pruning drops stale items
        val stale = ActivityHistoryEntry(
            id = "old", activityType = ActivityType.MEDIA, packageName = "com.spotify.music",
            appName = "Spotify", title = "Old Song", startTimeMs = now - (10L * 86_400_000L), status = ActivityHistoryStatus.DISMISSED
        )
        val pruned = ActivityHistoryRepository.prune(finished + stale, retentionDays = 3, maxItems = 20, nowMs = now)
        assertEquals(1, pruned.size)
        assertEquals("t1", pruned.first().id)

        // JSON round-trip
        val restored = ActivityHistoryRepository.deserialize(ActivityHistoryRepository.serialize(pruned))
        assertEquals(pruned, restored)
    }

    @Test
    fun customActivityIconRepository_encodesDecodesAndResolvesFallback() {
        val map = mapOf(
            "com.spotify.music" to CustomIconAssignment("com.spotify.music", builtInIconId = BuiltInActivityIcon.ROCKET.id),
            "type:MEDIA" to CustomIconAssignment("type:MEDIA", builtInIconId = BuiltInActivityIcon.HEADPHONES.id)
        )
        val decoded = CustomActivityIconRepository.decodeAssignments(CustomActivityIconRepository.encodeAssignments(map))
        assertEquals(BuiltInActivityIcon.ROCKET.id, CustomActivityIconRepository.resolveForActivity(decoded, "com.spotify.music", "MEDIA")?.builtInIconId)
        assertEquals(BuiltInActivityIcon.HEADPHONES.id, CustomActivityIconRepository.resolveForActivity(decoded, "com.other.player", "MEDIA")?.builtInIconId)
        assertNull(CustomActivityIconRepository.resolveForActivity(decoded, "com.other.app", "TIMER"))
        assertNotNull(CustomActivityIconRepository.vectorForBuiltIn(BuiltInActivityIcon.SPARKLE.id))
    }

    @Test
    fun smartExtendedUi_historyPanelGroupStripAndIndicatorsWork() {
        val tokens = LiquidGlassEngine.resolveTokens(
            displayState = IslandDisplayState.EXPANDED,
            activity = null,
            prefs = IslandPreferences(),
            systemDarkTheme = true
        )
        var cleared = false
        val entries = listOf(
            ActivityHistoryEntry("h1", ActivityType.MEDIA, "com.spotify.music", "Spotify", "Starlight", 1000L, 2000L, ActivityHistoryStatus.COMPLETED),
            ActivityHistoryEntry("h2", ActivityType.TIMER, "com.example", "Clock", "Focus", 3000L, null, ActivityHistoryStatus.ACTIVE)
        )
        val group = NotificationGroupEngine.group(
            listOf(
                IslandActivity.NotificationAlert("a1", "a1", "com.whatsapp", "WhatsApp", "Sam", "Hey", conversationTitle = "Sam", timestampMs = 100L, isClearable = true),
                IslandActivity.NotificationAlert("a2", "a2", "com.whatsapp", "WhatsApp", "Sam", "Call?", conversationTitle = "Sam", timestampMs = 200L, isClearable = true)
            )
        )
        var selectedNotif = ""

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    ExtendedPageIndicatorRow(
                        pageCount = 3,
                        currentPage = 1,
                        accentColor = tokens.accentColor,
                        inactiveColor = tokens.secondaryTextColor
                    )
                    SmartNotificationGroupStrip(
                        groups = group,
                        activeAlertId = "a1",
                        expandByDefault = false,
                        tokens = tokens,
                        onSelectNotification = { selectedNotif = it },
                        onDismissNotification = {}
                    )
                    SmartActivityHistoryPanel(
                        entries = entries,
                        tokens = tokens,
                        onRemove = {},
                        onClearAll = { cleared = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("extended_page_indicators").assertIsDisplayed()
        composeRule.onNodeWithTag("notification_group_header").performClick()
        composeRule.onNodeWithText("Sam: Call?").performClick()
        assertEquals("a2", selectedNotif)
        composeRule.onNodeWithTag("history_clear_all_btn").performClick()
        assertTrue(cleared)
    }

    @Test
    fun expandedDynamicIsland_supportsHistoryToggleAndNeverShowsStackedPeek() {
        val manager = IslandActivityManager()
        val media = IslandActivity.MediaPlayback(
            id = "m1", title = "Night Drive", artist = "Synth", album = "Wave",
            appName = "Spotify", packageName = "com.spotify.music", isPlaying = true,
            durationMs = 200_000L, positionMs = 30_000L
        )
        val timer = IslandActivity.TimerActivity(
            id = "t1", label = "Tea", totalDurationMs = 120_000L, remainingMs = 90_000L,
            isRunning = true, endElapsedMs = 150_000L
        )
        manager.upsertActivity(media)
        manager.upsertActivity(timer)
        manager.expand()
        val prefs = IslandPreferences(
            adaptiveExpandedSizingEnabled = true,
            swipeablePagesEnabled = true,
            enableActivityHistory = true
        )

        composeRule.setContent {
            val uiState by manager.uiState.collectAsState()
            DynamicIslandTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalActivityHistoryEntries provides emptyList(),
                    LocalActivityHistoryActions provides ActivityHistoryActions()
                ) {
                    DynamicIslandView(
                        uiState = uiState,
                        prefs = prefs,
                        callbacks = noopCallbacks,
                        onTapToggleExpand = {},
                        onLongPressContextMenu = {},
                        onSwipeSwitchActivity = {},
                        onSwipeDismiss = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("stacked_glass_peek").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("header_history_toggle_btn").performClick()
        composeRule.onNodeWithTag("smart_activity_history_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("history_empty_state").assertIsDisplayed()
        assertEquals(IslandDisplayState.EXPANDED, manager.uiState.value.displayState)
    }
}
