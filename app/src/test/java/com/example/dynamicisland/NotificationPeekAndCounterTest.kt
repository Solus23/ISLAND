package com.example.dynamicisland

import android.app.PendingIntent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.settings.ActivitiesScreen
import com.example.ui.theme.DynamicIslandTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class NotificationPeekAndCounterTest {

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

    private fun notification(id: String, title: String, pkg: String = "com.whatsapp"): IslandActivity.NotificationAlert {
        return IslandActivity.NotificationAlert(
            id = id,
            notificationKey = id,
            packageName = pkg,
            appName = "WhatsApp",
            title = title,
            text = "Real message body",
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun media(id: String = "media_com.spotify.music", title: String = "Track One"): IslandActivity.MediaPlayback {
        return IslandActivity.MediaPlayback(
            id = id,
            title = title,
            artist = "Artist",
            album = "Album",
            appName = "Spotify",
            packageName = "com.spotify.music",
            isPlaying = true,
            durationMs = 180_000L,
            positionMs = 45_000L
        )
    }

    @Test
    fun notification_peeksFor3sThenRetreatsFromCompactWhilePersistingInExtendedPill() = runTest {
        val manager = IslandActivityManager(stateEngine = ActivityStateEngine(), scope = backgroundScope)
        val alert = notification("notif_1", "Alice")

        manager.upsertActivity(
            activity = alert,
            autoDismissAfterMs = null,
            peekOnCompactMs = IslandActivityManager.NOTIFICATION_PEEK_DURATION_MS
        )
        runCurrent()

        // During the 3s window, compact pill shows the notification
        assertEquals("notif_1", manager.uiState.value.compactPrimaryActivity?.id)
        assertEquals(1, manager.uiState.value.notificationCount)

        // Still peeking at 2.9s
        advanceTimeBy(2_900L)
        runCurrent()
        assertEquals("notif_1", manager.uiState.value.compactPrimaryActivity?.id)

        // After 3s total, compact pill retreats to null (live activities only), notification stays persisted!
        advanceTimeBy(200L)
        runCurrent()
        assertNull(manager.uiState.value.compactPrimaryActivity)
        assertEquals(1, manager.uiState.value.activities.size)
        assertEquals(1, manager.uiState.value.notificationCount)
        assertEquals("notif_1", manager.uiState.value.primaryActivity?.id)
    }

    @Test
    fun notification_peeksOverLiveActivityThenRevertsToLiveActivityAndCounterExcludesLive() = runTest {
        val manager = IslandActivityManager(stateEngine = ActivityStateEngine(), scope = backgroundScope)
        val liveMedia = media()
        val liveTimer = IslandActivity.TimerActivity(
            id = "timer_1",
            label = "Pasta",
            totalDurationMs = 60_000L,
            remainingMs = 45_000L,
            endElapsedMs = 45_000L,
            isRunning = true
        )
        manager.upsertActivity(liveMedia)
        manager.upsertActivity(liveTimer)
        runCurrent()

        // Live activities do NOT count as notifications
        assertEquals(0, manager.uiState.value.notificationCount)
        assertEquals(2, manager.uiState.value.liveActivities.size)

        // New notification peeks temporarily on compact pill
        manager.upsertActivity(
            activity = notification("notif_2", "Bob"),
            autoDismissAfterMs = null,
            peekOnCompactMs = IslandActivityManager.NOTIFICATION_PEEK_DURATION_MS
        )
        runCurrent()
        assertEquals("notif_2", manager.uiState.value.compactPrimaryActivity?.id)
        assertEquals(1, manager.uiState.value.notificationCount)

        // After 3s, compact pill returns to live activity; notification remains in extended pill
        advanceTimeBy(3_050L)
        runCurrent()
        assertTrue(manager.uiState.value.compactPrimaryActivity !is IslandActivity.NotificationAlert)
        assertEquals(1, manager.uiState.value.notificationCount)
        assertEquals(3, manager.uiState.value.activities.size)

        // Clear All Notifications removes only notifications and keeps all live activities
        val cleared = manager.clearNotificationsOnly()
        assertEquals(1, cleared)
        assertEquals(0, manager.uiState.value.notificationCount)
        assertEquals(2, manager.uiState.value.activities.size)
        assertNull(manager.uiState.value.peekingNotificationId)
    }

    @Test
    fun compactView_hidesCountMiniPillWhenOnlyLiveActivitiesExist() {
        val uiState = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(
                media(),
                IslandActivity.TimerActivity(
                    id = "timer_1",
                    label = "Tea",
                    totalDurationMs = 120_000L,
                    remainingMs = 90_000L,
                    endElapsedMs = 90_000L,
                    isRunning = true
                )
            )
        )
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = uiState,
                    prefs = IslandPreferences(reducedMotion = true, enableSplitBubble = true),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = {},
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("activity_count_mini_pill").fetchSemanticsNodes().size)
    }

    @Test
    fun compactView_showsNotificationCountMiniPillAfterPeekEndsAndNoLiveActivityExists() {
        val uiState = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(
                notification("n1", "Alice"),
                notification("n2", "Bob")
            ),
            peekingNotificationId = null
        )
        assertNull(uiState.compactPrimaryActivity)
        assertEquals(2, uiState.notificationCount)

        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = uiState,
                    prefs = IslandPreferences(reducedMotion = true, enableSplitBubble = true),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = {},
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activity_count_mini_pill").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun activitiesScreen_customSleepTimerSupportsHoursMinutesSecondsAndShowsRemaining() {
        var appliedSeconds = -1
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                ActivitiesScreen(
                    prefs = IslandPreferences(),
                    permissions = PermissionSnapshot(),
                    installedApps = emptyList(),
                    onUpdatePrefs = {},
                    onRequestBluetoothPermission = {},
                    onRequestPhonePermission = {},
                    onOpenAppFilter = {},
                    onToggleAllowedApp = {},
                    onStartTimerSeconds = {},
                    onStartStopwatch = {},
                    onSetSleepTimerSeconds = { appliedSeconds = it },
                    activeSleepTimerRemainingSec = 3909 // 1:05:09
                )
            }
        }
        composeRule.onNodeWithTag("custom_sleep_remaining_label").assertIsDisplayed()
        composeRule.onNodeWithText("1:05:09").assertIsDisplayed()

        composeRule.onNodeWithTag("custom_sleep_hours_input").performTextClearance()
        composeRule.onNodeWithTag("custom_sleep_hours_input").performTextInput("1")
        composeRule.onNodeWithTag("custom_sleep_minutes_input").performTextClearance()
        composeRule.onNodeWithTag("custom_sleep_minutes_input").performTextInput("25")
        composeRule.onNodeWithTag("custom_sleep_seconds_input").performTextClearance()
        composeRule.onNodeWithTag("custom_sleep_seconds_input").performTextInput("30")
        composeRule.onNodeWithTag("custom_sleep_start_btn").performClick()

        assertEquals(1 * 3600 + 25 * 60 + 30, appliedSeconds)
    }
}
