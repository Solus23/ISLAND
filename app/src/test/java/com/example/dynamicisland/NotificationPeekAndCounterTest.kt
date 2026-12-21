package com.example.dynamicisland

import android.app.Notification
import android.app.PendingIntent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.dynamicisland.domain.model.DeviceStatusKind
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.integrations.DeviceStatusMonitor
import com.example.dynamicisland.integrations.NotificationParser
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.JourneyKind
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

    private fun media(
        id: String = "media_com.spotify.music",
        title: String = "Track One",
        pkg: String = "com.spotify.music",
        isPlaying: Boolean = true
    ): IslandActivity.MediaPlayback {
        return IslandActivity.MediaPlayback(
            id = id,
            title = title,
            artist = "Artist",
            album = "Album",
            appName = "Spotify",
            packageName = pkg,
            isPlaying = isPlaying,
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

        assertEquals("notif_1", manager.uiState.value.compactPrimaryActivity?.id)
        assertEquals(1, manager.uiState.value.notificationCount)

        advanceTimeBy(2_900L)
        runCurrent()
        assertEquals("notif_1", manager.uiState.value.compactPrimaryActivity?.id)

        advanceTimeBy(200L)
        runCurrent()
        assertNull(manager.uiState.value.compactPrimaryActivity)
        assertEquals(1, manager.uiState.value.activities.size)
        assertEquals(1, manager.uiState.value.notificationCount)
        assertEquals("notif_1", manager.uiState.value.primaryActivity?.id)
    }

    @Test
    fun otherLiveMiniPillActivities_excludesMainPillAppAndCapsAtFour() {
        val spotifyMain = media(id = "media_spotify", pkg = "com.spotify.music")
        val spotifyDuplicateProgress = IslandActivity.LiveProgressActivity(
            id = "progress_spotify",
            journeyKind = JourneyKind.DOWNLOAD,
            title = "Downloading playlist",
            subtitle = "Spotify",
            etaLabel = "60%",
            progress = 0.6f,
            appName = "Spotify",
            packageName = "com.spotify.music"
        )
        val maps = IslandActivity.LiveProgressActivity(
            id = "progress_maps",
            journeyKind = JourneyKind.NAVIGATION,
            title = "Turn right",
            subtitle = "Maps",
            etaLabel = "5m",
            progress = 0.5f,
            appName = "Maps",
            packageName = "com.google.android.apps.maps"
        )
        val timer = IslandActivity.TimerActivity(
            id = "timer_1",
            label = "Pasta",
            totalDurationMs = 60_000L,
            remainingMs = 45_000L,
            endElapsedMs = 45_000L,
            isRunning = true
        )
        val stopwatch = IslandActivity.StopwatchActivity(
            id = "sw_1",
            elapsedMs = 12_000L,
            startedAtElapsedMs = 0L,
            isRunning = true
        )
        val delivery = IslandActivity.LiveProgressActivity(
            id = "progress_uber",
            journeyKind = JourneyKind.DELIVERY,
            title = "Order arriving",
            subtitle = "Uber Eats",
            etaLabel = "3m",
            progress = 0.8f,
            appName = "Uber Eats",
            packageName = "com.ubercab.eats"
        )
        val call = IslandActivity.CallStatus(
            id = "call_1",
            callerName = "Sam",
            callStateLabel = "01:12",
            startedAtElapsedMs = 0L,
            isOngoing = true,
            packageName = "com.samsung.android.dialer"
        )
        val notif = notification("n1", "Alice")

        val state = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(spotifyMain, spotifyDuplicateProgress, maps, timer, stopwatch, delivery, call, notif),
            selectedActivityId = spotifyMain.id
        )

        val minis = state.otherLiveMiniPillActivities
        assertEquals(4, minis.size)
        assertTrue(minis.none { it.id == spotifyMain.id })
        assertTrue(minis.none { it.id == spotifyDuplicateProgress.id })
        assertTrue(minis.none { it is IslandActivity.NotificationAlert })
    }

    @Test
    fun compactView_neverShowsCounterOrMainAppMiniPillAndShowsNotifCountInExpandedHeader() {
        val uiState = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(
                media(),
                notification("n1", "Alice"),
                notification("n2", "Bob")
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
        assertEquals(0, composeRule.onAllNodesWithTag("live_app_icon_mini_pill").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("music_aurora_underglow").assertIsDisplayed()
    }

    @Test
    fun compactView_hidesMusicAuroraWhenPaused() {
        val uiState = IslandUiState(
            displayState = IslandDisplayState.COMPACT,
            activities = listOf(media(isPlaying = false))
        )
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = uiState,
                    prefs = IslandPreferences(reducedMotion = true),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = {},
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("music_aurora_underglow").fetchSemanticsNodes().size)
    }

    @Test
    fun expandedView_showsPendingNotificationCountInHeaderAndHidesAurora() {
        val uiState = IslandUiState(
            displayState = IslandDisplayState.EXPANDED,
            activities = listOf(
                media(isPlaying = true),
                notification("n1", "Alice"),
                notification("n2", "Bob")
            )
        )
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                DynamicIslandView(
                    uiState = uiState,
                    prefs = IslandPreferences(reducedMotion = true),
                    callbacks = noopCallbacks,
                    onTapToggleExpand = {},
                    onLongPressContextMenu = {},
                    onSwipeSwitchActivity = {},
                    onSwipeDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expanded_notification_count_badge").assertIsDisplayed()
        composeRule.onNodeWithText("2 unread").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("music_aurora_underglow").fetchSemanticsNodes().size)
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
                    activeSleepTimerRemainingSec = 3909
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

    @Test
    fun deviceStatusKind_appInstallHasDistinctIdFromUsb() {
        assertTrue(DeviceStatusMonitor.idFor(DeviceStatusKind.APP_INSTALL) != DeviceStatusMonitor.idFor(DeviceStatusKind.USB))
    }

    @Test
    fun notificationParser_detectsQuickShareParcelWorkoutAndOngoingSportsScore() {
        fun makeNotif(title: String, text: String, ongoing: Boolean, progressMax: Int = 0, category: String? = null): Notification {
            return Notification().apply {
                extras.putCharSequence(Notification.EXTRA_TITLE, title)
                extras.putCharSequence(Notification.EXTRA_TEXT, text)
                if (ongoing) flags = flags or Notification.FLAG_ONGOING_EVENT
                if (progressMax > 0) {
                    extras.putInt(Notification.EXTRA_PROGRESS_MAX, progressMax)
                    extras.putInt(Notification.EXTRA_PROGRESS, progressMax / 2)
                }
                this.category = category
            }
        }

        val quickShare = NotificationParser.parse(
            makeNotif("Quick Share", "Receiving file photo.jpg", ongoing = true, progressMax = 100),
            "Quick Share"
        )
        assertEquals(JourneyKind.DOWNLOAD, quickShare?.liveProgress?.journeyKind)

        val parcel = NotificationParser.parse(
            makeNotif("Amazon", "Parcel in transit - arriving today", ongoing = false),
            "Amazon"
        )
        assertEquals(JourneyKind.DELIVERY, parcel?.liveProgress?.journeyKind)

        val workout = NotificationParser.parse(
            makeNotif("Samsung Health", "Running session 24 min", ongoing = true, category = Notification.CATEGORY_WORKOUT),
            "Samsung Health"
        )
        assertEquals(JourneyKind.GENERIC, workout?.liveProgress?.journeyKind)

        val sportsOngoing = NotificationParser.parse(
            makeNotif("Match Live", "Team A 2 - 1 Team B • Halftime", ongoing = true),
            "Sports"
        )
        assertEquals(JourneyKind.GENERIC, sportsOngoing?.liveProgress?.journeyKind)

        val sportsPromoNonOngoing = NotificationParser.parse(
            makeNotif("Match Live", "Watch highlights now!", ongoing = false),
            "Sports"
        )
        assertNull(sportsPromoNonOngoing?.liveProgress)
    }
}
