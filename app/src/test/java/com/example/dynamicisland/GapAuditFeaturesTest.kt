package com.example.dynamicisland

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.PerformanceMode
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.AudioDeviceManager
import com.example.dynamicisland.studio.AnimationEventManager
import com.example.dynamicisland.studio.IslandEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GapAuditFeaturesTest {

    @Test
    fun activityPinningPrioritizesPinnedAndCleansUpState() {
        val manager = IslandActivityManager()

        val lowBattery = IslandActivity.BatteryStatus(
            id = "battery_status",
            percentage = 48,
            isCharging = true,
            isFull = false,
            isLow = false,
            sourceLabel = "USB",
            priority = ActivityPriority.LOW,
            updatedAtMs = 100L
        )
        val highAlert = IslandActivity.NotificationAlert(
            id = "notif_1",
            notificationKey = "key_1",
            packageName = "com.example.msg",
            appName = "Messages",
            title = "Alex",
            text = "Ping",
            timestampMs = 200L,
            priority = ActivityPriority.HIGH,
            updatedAtMs = 200L
        )

        manager.upsertActivity(lowBattery)
        manager.upsertActivity(highAlert)

        // Initially higher-priority notification leads
        assertEquals("notif_1", manager.uiState.value.activities.first().id)

        // Pin lower-priority battery status -> sorts ahead of high-priority notification
        manager.togglePinActivity("battery_status")
        assertTrue(manager.uiState.value.pinnedActivityIds.contains("battery_status"))
        assertEquals("battery_status", manager.uiState.value.activities.first().id)

        // Unpin restores normal priority sorting
        manager.togglePinActivity("battery_status")
        assertFalse(manager.uiState.value.pinnedActivityIds.contains("battery_status"))
        assertEquals("notif_1", manager.uiState.value.activities.first().id)

        // Re-pin then dismiss cleans up pinnedActivityIds
        manager.togglePinActivity("notif_1")
        manager.selectActivity("notif_1")
        manager.dismissCurrentActivity()
        assertFalse(manager.uiState.value.pinnedActivityIds.contains("notif_1"))

        // Re-pin remaining and clearAll removes everything
        manager.togglePinActivity("battery_status")
        manager.clearAll()
        assertTrue(manager.uiState.value.activities.isEmpty())
        assertTrue(manager.uiState.value.pinnedActivityIds.isEmpty())
    }

    @Test
    fun animationEventManagerDeduplicatesRealOsEventsAndHonorsReducedMotion() {
        val manager = AnimationEventManager(context = null)

        val first = manager.dispatchEvent(
            eventType = IslandEventType.CHARGING_START,
            profileId = "everyday",
            reducedMotion = false,
            performanceMode = PerformanceMode.BALANCED,
            isManualPreview = false,
            nowMs = 10_000L
        )
        assertTrue(first.isNotEmpty())
        assertTrue(manager.activeQueue.value.isNotEmpty())

        // Duplicate OS burst within dedupe window is suppressed
        val duplicate = manager.dispatchEvent(
            eventType = IslandEventType.CHARGING_START,
            profileId = "everyday",
            reducedMotion = false,
            performanceMode = PerformanceMode.BALANCED,
            isManualPreview = false,
            nowMs = 10_200L
        )
        assertTrue(duplicate.isEmpty())

        // Manual preview bypasses dedupe and reducedMotion applies safe fallback
        val preview = manager.dispatchEvent(
            eventType = IslandEventType.CHARGING_START,
            profileId = "everyday",
            reducedMotion = true,
            performanceMode = PerformanceMode.BALANCED,
            isManualPreview = true,
            nowMs = 10_250L
        )
        assertEquals(1, preview.size)
        assertTrue(preview.first().isReducedFallback)
        assertEquals(180, preview.first().effectiveDurationMs)
    }

    @Test
    fun audioDeviceManagerRefreshesGracefullyWithoutCrashing() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val manager = AudioDeviceManager(
            context = context,
            bluetoothBatteryLookup = { 85 }
        )

        val devices = manager.refresh()
        assertEquals(devices, manager.devices.value)
        assertTrue(manager.statusMessage.value.isNotBlank())
    }
}
