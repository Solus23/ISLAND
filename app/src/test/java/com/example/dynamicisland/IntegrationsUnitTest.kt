package com.example.dynamicisland

import android.app.Notification
import android.content.Context
import android.os.BatteryManager
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.data.DataStorePreferencesRepository
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.BatteryIntegration
import com.example.dynamicisland.integrations.NotificationParser
import com.example.dynamicisland.integrations.TimerIntegration
import com.example.dynamicisland.permissions.PermissionManager
import com.example.dynamicisland.utils.TimeFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntegrationsUnitTest {

    @Test
    fun `notification parser extracts title text and flags accurately`() {
        val notification = Notification().apply {
            category = Notification.CATEGORY_MESSAGE
            extras = Bundle().apply {
                putCharSequence(Notification.EXTRA_TITLE, "Alice")
                putCharSequence(Notification.EXTRA_TEXT, "See you at 5 PM")
            }
        }

        val parsed = NotificationParser.parse(notification, "Messages")
        assertNotNull(parsed)
        assertEquals("Alice", parsed!!.title)
        assertEquals("See you at 5 PM", parsed.text)
        assertFalse(parsed.isMediaStyle)
        assertFalse(parsed.isCallCategory)
    }

    @Test
    fun `battery integration updates state for charging and low battery without inventing estimates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = IslandActivityManager()
        val battery = BatteryIntegration(context, manager)

        battery.evaluateBatteryUpdate(
            percentage = 48,
            isCharging = true,
            isFull = false,
            pluggedType = BatteryManager.BATTERY_PLUGGED_AC
        )

        val chargingActivity = manager.uiState.value.primaryActivity as IslandActivity.BatteryStatus
        assertEquals(48, chargingActivity.percentage)
        assertTrue(chargingActivity.isCharging)
        assertEquals("Fast AC", chargingActivity.sourceLabel)

        battery.evaluateBatteryUpdate(
            percentage = 15,
            isCharging = false,
            isFull = false,
            pluggedType = 0
        )
        val lowActivity = manager.uiState.value.primaryActivity as IslandActivity.BatteryStatus
        assertTrue(lowActivity.isLow)
        assertFalse(lowActivity.isCharging)
        assertEquals(15, lowActivity.percentage)
    }

    @Test
    fun `timer and stopwatch monotonic calculations and formatting are exact`() {
        assertEquals(12_500L, TimerIntegration.computeRemainingMs(endElapsedMs = 30_000L, currentElapsedMs = 17_500L))
        assertEquals(0L, TimerIntegration.computeRemainingMs(endElapsedMs = 10_000L, currentElapsedMs = 15_000L))
        assertEquals(
            8_200L,
            TimerIntegration.computeStopwatchElapsedMs(
                accumulatedMs = 5_000L,
                startedAtElapsedMs = 10_000L,
                currentElapsedMs = 13_200L
            )
        )
        assertEquals("01:05", TimeFormatter.formatDurationMs(65_000L))
        assertEquals("00:12.4", TimeFormatter.formatStopwatchMs(12_400L))
    }

    @Test
    fun `datastore preferences repository persists and resets settings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DataStorePreferencesRepository(context)

        repo.updatePreferences {
            it.copy(
                stylePreset = IslandStylePreset.LIQUID_GLASS,
                compactWidthDp = 160f,
                autoHideDurationSec = 9
            )
        }
        val updated = repo.preferences.first()
        assertEquals(IslandStylePreset.LIQUID_GLASS, updated.stylePreset)
        assertEquals(160f, updated.compactWidthDp)
        assertEquals(9, updated.autoHideDurationSec)

        repo.resetPreferences()
        val reset = repo.preferences.first()
        assertEquals(IslandStylePreset.ADAPTIVE, reset.stylePreset)
        assertEquals(5, reset.autoHideDurationSec)
    }

    @Test
    fun `permission manager reads default denied overlay and listener states cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val permManager = PermissionManager(context)
        val snapshot = permManager.readSnapshot()
        assertFalse(snapshot.overlayGranted)
        assertFalse(snapshot.notificationListenerGranted)
        assertEquals(IslandDisplayState.IDLE, IslandActivityManager().uiState.value.displayState)
    }
}
