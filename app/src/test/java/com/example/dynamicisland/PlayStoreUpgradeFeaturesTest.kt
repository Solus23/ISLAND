package com.example.dynamicisland

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.data.NotificationHistoryRepository
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.NavigationDirection
import com.example.dynamicisland.domain.model.NotificationHistoryEntry
import com.example.dynamicisland.domain.model.StyleProfile
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.BatteryIntegration
import com.example.dynamicisland.integrations.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayStoreUpgradeFeaturesTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun mapsNavigationParser_extractsTurnDirectionAndDistance() {
        val notification = Notification.Builder(context, "test")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setCategory(Notification.CATEGORY_NAVIGATION)
            .setContentTitle("Turn right onto Market St")
            .setContentText("In 350 m • ETA 8 min")
            .setOngoing(true)
            .build()

        val parsed = NotificationParser.parse(notification, "Maps")
        assertNotNull(parsed)
        val live = requireNotNull(parsed?.liveProgress)
        assertEquals(JourneyKind.NAVIGATION, live.journeyKind)
        assertEquals(NavigationDirection.RIGHT, live.navigationDirection)
        assertEquals("350 m", live.distanceLabel)
        assertEquals("8 min", live.etaLabel)
    }

    @Test
    fun navigationDirectionParser_handlesAllTurns() {
        assertEquals(NavigationDirection.LEFT, NotificationParser.parseNavigationDirection("Turn left on Main"))
        assertEquals(NavigationDirection.SLIGHT_LEFT, NotificationParser.parseNavigationDirection("Keep left at fork"))
        assertEquals(NavigationDirection.SLIGHT_RIGHT, NotificationParser.parseNavigationDirection("Slight right onto I-80"))
        assertEquals(NavigationDirection.U_TURN, NotificationParser.parseNavigationDirection("Make a U-turn ahead"))
        assertEquals(NavigationDirection.ROUNDABOUT, NotificationParser.parseNavigationDirection("At roundabout take 2nd exit"))
        assertEquals(NavigationDirection.ARRIVE, NotificationParser.parseNavigationDirection("You have arrived at destination"))
        assertEquals(NavigationDirection.STRAIGHT, NotificationParser.parseNavigationDirection("Continue on Broadway"))
    }

    @Test
    fun downloadAndUploadParser_distinguishesDirectionAndProgress() {
        val uploadNotif = Notification.Builder(context, "test")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentTitle("Uploading photo backup")
            .setContentText("24 of 40 items")
            .setProgress(100, 60, false)
            .setOngoing(true)
            .build()

        val parsedUpload = NotificationParser.parse(uploadNotif, "Photos")
        val uploadLive = requireNotNull(parsedUpload?.liveProgress)
        assertEquals(JourneyKind.DOWNLOAD, uploadLive.journeyKind)
        assertTrue(uploadLive.isUpload)
        assertEquals(0.6f, uploadLive.progress, 0.01f)
        assertEquals("60%", uploadLive.etaLabel)

        val downloadNotif = Notification.Builder(context, "test")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentTitle("Downloading system update")
            .setProgress(100, 35, false)
            .setOngoing(true)
            .build()

        val parsedDownload = NotificationParser.parse(downloadNotif, "Files")
        val downloadLive = requireNotNull(parsedDownload?.liveProgress)
        assertFalse(downloadLive.isUpload)
        assertEquals(0.35f, downloadLive.progress, 0.01f)
    }

    @Test
    fun batteryTelemetry_normalizesMicroAmpsAndMilliAmpsAndOmitsSentinels() {
        // Standard microamps: 4,000,000 uA = 4000 mA at 5.0V = 20.0W
        val microAmps = BatteryIntegration.computeChargingTelemetry(
            rawCurrentNow = 4_000_000,
            voltageMv = 5_000,
            tempTenthsC = 325,
            isCharging = true
        )
        assertEquals(4000, microAmps.currentMa)
        assertEquals(5.0f, microAmps.voltageVolts!!, 0.01f)
        assertEquals(20.0f, microAmps.chargingWatts!!, 0.1f)
        assertEquals(32.5f, microAmps.temperatureC!!, 0.1f)

        // OEM milliamps quirk: -2400 mA at 4.2V = 10.08W
        val milliAmps = BatteryIntegration.computeChargingTelemetry(
            rawCurrentNow = -2_400,
            voltageMv = 4_200,
            tempTenthsC = 290,
            isCharging = true
        )
        assertEquals(2400, milliAmps.currentMa)
        assertEquals(10.08f, milliAmps.chargingWatts!!, 0.1f)

        // Zero / unsupported sentinel must omit wattage cleanly
        val sentinel = BatteryIntegration.computeChargingTelemetry(
            rawCurrentNow = Int.MIN_VALUE,
            voltageMv = -1,
            tempTenthsC = Int.MIN_VALUE,
            isCharging = true
        )
        assertNull(sentinel.chargingWatts)
        assertNull(sentinel.currentMa)
        assertNull(sentinel.voltageVolts)
        assertNull(sentinel.temperatureC)
    }

    @Test
    fun notificationHistory_enforcesCapDedupeAndJsonRoundTrip() {
        var entries = emptyList<NotificationHistoryEntry>()
        val baseTime = 1_700_000_000_000L

        for (i in 1..45) {
            entries = NotificationHistoryRepository.appendEntry(
                existing = entries,
                newEntry = NotificationHistoryEntry(
                    id = "id_$i",
                    packageName = "com.example.chat",
                    appName = "Chat",
                    title = "Message $i",
                    text = "Body $i",
                    timestampMs = baseTime + (i * 5_000L),
                    otpCode = if (i == 45) "849201" else null
                )
            )
        }
        assertEquals(NotificationHistoryRepository.MAX_HISTORY_ENTRIES, entries.size)
        assertEquals("Message 45", entries.first().title)
        assertEquals("849201", entries.first().otpCode)

        // Rapid duplicate within 2s is suppressed
        val afterDup = NotificationHistoryRepository.appendEntry(
            existing = entries,
            newEntry = entries.first().copy(id = "dup_id", timestampMs = entries.first().timestampMs + 500L)
        )
        assertEquals(NotificationHistoryRepository.MAX_HISTORY_ENTRIES, afterDup.size)
        assertEquals("id_45", afterDup.first().id)

        val json = NotificationHistoryRepository.serialize(entries)
        val restored = NotificationHistoryRepository.deserialize(json)
        assertEquals(entries.size, restored.size)
        assertEquals(entries.first().otpCode, restored.first().otpCode)
    }

    @Test
    fun preferencesBackup_roundTripsClampsRangesAndRejectsBadSchema() {
        val original = IslandPreferences(
            islandEnabled = false,
            glassClarity = GlassClarity.CLEAR,
            accentPreset = AccentPreset.ORIGIN_VIOLET,
            compactWidthDp = 152f,
            enableNavigationPill = false,
            enablePrivacyDots = true,
            hiddenInPackages = setOf("com.game.one", "com.camera.two")
        )
        val json = PreferencesBackupManager.exportToJson(original)
        val imported = PreferencesBackupManager.importFromJson(
            json = json,
            current = IslandPreferences(islandEnabled = true)
        ).getOrThrow()

        // Preserves live islandEnabled toggle from current runtime
        assertTrue(imported.islandEnabled)
        assertEquals(GlassClarity.CLEAR, imported.glassClarity)
        assertEquals(AccentPreset.ORIGIN_VIOLET, imported.accentPreset)
        assertEquals(152f, imported.compactWidthDp, 0.01f)
        assertFalse(imported.enableNavigationPill)
        assertEquals(setOf("com.game.one", "com.camera.two"), imported.hiddenInPackages)

        // Clamps out-of-range numeric values & preserves appThemeMode while keeping pill opaque/no-blur
        val legacyPayload = """{"schemaVersion":1,"compactWidthDp":999,"autoHideDurationSec":120,"glassOpacity":0.42,"enableBackdropBlur":true,"appThemeMode":"LIGHT","glassTone":"LIGHT"}"""
        val clamped = PreferencesBackupManager.importFromJson(legacyPayload).getOrThrow()
        assertEquals(220f, clamped.compactWidthDp, 0.01f)
        assertEquals(15, clamped.autoHideDurationSec)
        assertEquals(1.0f, clamped.glassOpacity, 0.001f)
        assertFalse(clamped.enableBackdropBlur)
        assertEquals(AppThemeMode.LIGHT, clamped.appThemeMode)
        assertEquals(GlassTone.DARK, clamped.glassTone)

        // Rejects unsupported schemaVersion
        val badSchema = PreferencesBackupManager.importFromJson("""{"schemaVersion":99}""")
        assertTrue(badSchema.isFailure)
    }

    @Test
    fun styleProfile_preservesCalibratedCutoutOffsets() {
        val calibrated = IslandPreferences(
            compactWidthDp = 168f,
            compactHeightDp = 41f,
            topMarginDp = 14f,
            horizontalOffsetDp = -12f
        )
        StyleProfile.entries.forEach { profile ->
            val applied = profile.applyTo(calibrated)
            assertEquals(168f, applied.compactWidthDp, 0.01f)
            assertEquals(41f, applied.compactHeightDp, 0.01f)
            assertEquals(14f, applied.topMarginDp, 0.01f)
            assertEquals(-12f, applied.horizontalOffsetDp, 0.01f)
        }
    }

    @Test
    fun idlePill_toggleExpandedIsStrictlyNoOp() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val manager = IslandActivityManager(stateEngine = ActivityStateEngine(), scope = scope)
        assertEquals(IslandDisplayState.IDLE, manager.uiState.value.displayState)
        assertNull(manager.uiState.value.primaryActivity)

        manager.toggleExpanded(5)
        assertEquals(IslandDisplayState.IDLE, manager.uiState.value.displayState)
    }
}
