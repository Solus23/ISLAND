package com.example.dynamicisland

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.data.PreferencesBackupManager
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.DeviceStatusKind
import com.example.dynamicisland.domain.model.IdleTapAction
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandAnimationFeel
import com.example.dynamicisland.domain.model.IslandIdleStyle
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.domain.model.StyleProfile
import com.example.dynamicisland.ui.island.evalSimpleMath
import com.example.dynamicisland.domain.usecase.ActivityStateEngine
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.GestureReleaseAction
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.integrations.NotificationParser
import com.example.dynamicisland.integrations.TimerIntegration
import com.example.dynamicisland.utils.CutoutHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdvancedUpgradeFeaturesTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun animationEngine_timingConstantsAndGestureVelocitySnap() {
        assertTrue(AnimationEngine.ANTICIPATION_MS in 50..80)
        assertTrue(AnimationEngine.MAIN_EXPAND_MS in 160..220)
        assertTrue(AnimationEngine.CONTENT_TRANSITION_MS in 120..180)
        assertTrue(AnimationEngine.FINAL_SETTLE_MS in 70..120)
        assertEquals(1.0f, IslandAnimationFeel.FLUID.damping, 0.001f)
        assertEquals(1.0f, IslandAnimationFeel.SNAPPY.damping, 0.001f)
        assertEquals(1.0f, IslandAnimationFeel.SOFT.damping, 0.001f)

        // Small drag with high upward velocity still collapses/dismisses
        assertEquals(
            GestureReleaseAction.COLLAPSE_OR_DISMISS,
            AnimationEngine.resolveGestureRelease(
                dragX = 0f,
                dragY = -28f,
                velocityX = 0f,
                velocityY = -900f,
                distanceThresholdPx = 50f,
                allowHorizontal = true,
                allowSwipeUp = true
            )
        )

        // Fast horizontal fling left -> SWITCH_NEXT
        assertEquals(
            GestureReleaseAction.SWITCH_NEXT,
            AnimationEngine.resolveGestureRelease(
                dragX = -30f,
                dragY = 0f,
                velocityX = -850f,
                velocityY = 0f,
                distanceThresholdPx = 50f,
                allowHorizontal = true,
                allowSwipeUp = true
            )
        )

        // Fast horizontal fling right -> SWITCH_PREV
        assertEquals(
            GestureReleaseAction.SWITCH_PREV,
            AnimationEngine.resolveGestureRelease(
                dragX = 30f,
                dragY = 0f,
                velocityX = 850f,
                velocityY = 0f,
                distanceThresholdPx = 50f,
                allowHorizontal = true,
                allowSwipeUp = true
            )
        )

        // Weak drag with low velocity snaps back (NONE)
        assertEquals(
            GestureReleaseAction.NONE,
            AnimationEngine.resolveGestureRelease(
                dragX = 12f,
                dragY = -10f,
                velocityX = 80f,
                velocityY = -50f,
                distanceThresholdPx = 50f,
                allowHorizontal = true,
                allowSwipeUp = true
            )
        )
    }

    @Test
    fun notificationParser_detectsVoiceRecordingOngoingNotification() {
        val recording = Notification.Builder(context, "test")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Voice Recorder")
            .setContentText("Recording audio • 01:24")
            .setOngoing(true)
            .build()

        val parsed = NotificationParser.parse(recording, "Voice Recorder")
        val live = requireNotNull(parsed?.liveProgress)
        assertEquals(JourneyKind.VOICE_RECORDING, live.journeyKind)
        assertTrue(live.isIndeterminate)
    }

    @Test
    fun timerIntegration_supportsMultipleConcurrentTimersById() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val manager = IslandActivityManager(ActivityStateEngine(), scope)
        var fakeNow = 10_000L
        val timerIntegration = TimerIntegration(
            activityManager = manager,
            scope = scope,
            elapsedTimeProvider = { fakeNow }
        )

        val id1 = requireNotNull(timerIntegration.startTimer(60_000L, label = "Tea"))
        val id2 = requireNotNull(timerIntegration.startTimer(180_000L, label = "Pasta"))

        assertNotEquals(id1, id2)
        assertEquals(2, timerIntegration.activeTimerCount)

        val activeTimers1 = manager.uiState.value.activities.filterIsInstance<IslandActivity.TimerActivity>()
        assertEquals(2, activeTimers1.size)
        assertTrue(activeTimers1.first { it.id == id1 }.isRunning)
        assertTrue(activeTimers1.first { it.id == id2 }.isRunning)

        fakeNow += 5_000L
        timerIntegration.toggleTimer(id1)
        val activeTimers2 = manager.uiState.value.activities.filterIsInstance<IslandActivity.TimerActivity>()
        assertEquals(false, activeTimers2.first { it.id == id1 }.isRunning)
        assertEquals(true, activeTimers2.first { it.id == id2 }.isRunning)

        timerIntegration.resetTimer(id1)
        assertEquals(1, timerIntegration.activeTimerCount)
        assertEquals(1, manager.uiState.value.activities.filterIsInstance<IslandActivity.TimerActivity>().size)

        timerIntegration.resetTimer(id2)
        assertEquals(0, timerIntegration.activeTimerCount)
        assertTrue(manager.uiState.value.activities.filterIsInstance<IslandActivity.TimerActivity>().isEmpty())
    }

    @Test
    fun activityManager_respectsPriorityOffsetAndCyclesNotificationGroup() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val manager = IslandActivityManager(ActivityStateEngine(), scope)

        val lowWithBoost = IslandActivity.NotificationAlert(
            id = "n1",
            notificationKey = "k1",
            packageName = "com.example.chat",
            appName = "Chat",
            title = "First",
            text = "Hello",
            timestampMs = 1000L,
            priority = ActivityPriority.MEDIUM,
            priorityOffset = 200
        )
        val normalHigh = IslandActivity.NotificationAlert(
            id = "n2",
            notificationKey = "k2",
            packageName = "com.example.chat",
            appName = "Chat",
            title = "Second",
            text = "World",
            timestampMs = 2000L,
            priority = ActivityPriority.HIGH,
            priorityOffset = 0
        )

        manager.upsertActivity(normalHigh)
        manager.upsertActivity(lowWithBoost)

        assertEquals(2, manager.notificationsForPackage("com.example.chat").size)
        assertEquals("n1", manager.uiState.value.primaryActivity?.id)

        manager.cycleNotificationInGroup("com.example.chat", direction = 1)
        assertEquals("n2", manager.uiState.value.primaryActivity?.id)

        manager.cycleNotificationInGroup("com.example.chat", direction = -1)
        assertEquals("n1", manager.uiState.value.primaryActivity?.id)
    }

    @Test
    fun deviceStatusAccentAndGalaxyA145gPreset_behaveAsExpected() {
        val wifiStatus = IslandActivity.DeviceStatusActivity(
            id = "dev_wifi",
            kind = DeviceStatusKind.WIFI,
            title = "Wi-Fi",
            subtitle = "Connected",
            isActive = true,
            isApiLimited = true
        )
        val prefs = IslandPreferences()
        val accent = LiquidGlassEngine.resolveAccentColor(wifiStatus, prefs)
        assertNotNull(accent)

        val a14Preset = CutoutHelper.galaxyA145gPreset()
        assertEquals(0f, a14Preset.horizontalOffsetDp, 0.01f)
        assertTrue(a14Preset.topMarginDp >= 0f)
        assertTrue(a14Preset.compactWidthDp in 104f..220f)
        assertTrue(a14Preset.summary.contains("Galaxy A14 5G"))
    }

    @Test
    fun animationFxMode_backupRoundTripAndStyleProfiles() {
        val prefs = IslandPreferences(fxMode = AnimationFxMode.NEON_GAMING)
        val json = PreferencesBackupManager.exportToJson(prefs)
        val restored = PreferencesBackupManager.importFromJson(json, IslandPreferences()).getOrThrow()
        assertEquals(AnimationFxMode.NEON_GAMING, restored.fxMode)

        // Legacy backup without fxMode keeps current fallback cleanly
        val legacyJson = json.replace(Regex("\"fxMode\"\\s*:\\s*\"[^\"]+\",?"), "")
        val fallback = IslandPreferences(fxMode = AnimationFxMode.ANIME_ENERGY)
        val legacyRestored = PreferencesBackupManager.importFromJson(legacyJson, fallback).getOrThrow()
        assertEquals(AnimationFxMode.ANIME_ENERGY, legacyRestored.fxMode)

        assertEquals(AnimationFxMode.NEON_GAMING, StyleProfile.GAMER_COMPACT.applyTo(prefs).fxMode)
        assertEquals(AnimationFxMode.ANIME_ENERGY, StyleProfile.ORIGIN_OS_6.applyTo(prefs).fxMode)
        assertEquals(AnimationFxMode.BUBBLY_CLEAN, StyleProfile.MATERIAL_CAPSULE.applyTo(prefs).fxMode)
        assertEquals(AnimationFxMode.MAGICAL_SPARKLE, StyleProfile.IOS_27_PURE.applyTo(prefs).fxMode)
        assertEquals(AnimationFxMode.OFF, StyleProfile.MINIMAL_STEALTH.applyTo(prefs).fxMode)

        assertNotNull(AnimationEngine.bubblyScaleSpring(reducedMotion = false, speedMultiplier = 1.1f))
        assertNotNull(AnimationEngine.bubblyDpSpring(reducedMotion = false, speedMultiplier = 1.0f))
        assertNotNull(AnimationEngine.bubblyNavEnter(reducedMotion = false, speedMultiplier = 1.0f))
        assertNotNull(AnimationEngine.bubblyNavExit(reducedMotion = true, speedMultiplier = 1.0f))
    }

    @Test
    fun referenceRepoFeatures_evalMathAndBackupRoundTrip() {
        assertEquals("998", evalSimpleMath("499*2"))
        assertEquals("12.50", evalSimpleMath("25/2"))
        assertEquals("Err", evalSimpleMath("9/0"))
        assertEquals("", evalSimpleMath(""))

        val prefs = IslandPreferences(
            idleStyle = IslandIdleStyle.CAMERA_ATTACHED,
            earCurveRadiusDp = 16f,
            notchPetStyle = NotchPetStyle.GHOST,
            pixelMatrixEnabled = false,
            rgbCircularBorderEnabled = true,
            showPixelEqualizer = true
        )
        val json = PreferencesBackupManager.exportToJson(prefs)
        val restored = PreferencesBackupManager.importFromJson(json, IslandPreferences()).getOrThrow()
        assertEquals(IslandIdleStyle.CAMERA_ATTACHED, restored.idleStyle)
        assertEquals(16f, restored.earCurveRadiusDp, 0.01f)
        assertEquals(NotchPetStyle.GHOST, restored.notchPetStyle)
        assertEquals(false, restored.pixelMatrixEnabled)
        assertEquals(true, restored.rgbCircularBorderEnabled)
        assertEquals(true, restored.showPixelEqualizer)
    }

    @Test
    fun themeAndExpandedPillSettings_roundTripAndClamp() {
        val custom = IslandPreferences(
            appThemeMode = AppThemeMode.LIGHT,
            useNeumorphism = false,
            animationFeel = IslandAnimationFeel.BUBBLY,
            notificationFlashEnabled = false,
            notificationStretchEnabled = false,
            chargingPulseEnabled = false,
            expandedWidthPercent = 86f,
            expandedPaddingDp = 20f,
            expandedCornerRadiusDp = 34f,
            expandedTopOffsetDp = 12f,
            compactIconScale = 1.15f,
            pillAlignment = PillAlignment.END,
            showIdleIndicatorDot = false,
            showExpandedArtwork = false,
            showMediaScrubber = false,
            showMediaLyrics = false,
            showAudioOutputChip = false,
            showNotificationPreview = false,
            showHubFlipClock = false,
            showHubQuickCalc = false,
            idleTapAction = IdleTapAction.QUICK_HUB,
            tapOutsideToCollapse = false,
            expandedAutoCollapseSec = 10
        )
        val json = PreferencesBackupManager.exportToJson(custom)
        val restored = PreferencesBackupManager.importFromJson(json, IslandPreferences()).getOrThrow()

        assertEquals(AppThemeMode.LIGHT, restored.appThemeMode)
        assertEquals(false, restored.useNeumorphism)
        assertEquals(IslandAnimationFeel.BUBBLY, restored.animationFeel)
        assertEquals(false, restored.notificationFlashEnabled)
        assertEquals(86f, restored.expandedWidthPercent, 0.01f)
        assertEquals(20f, restored.expandedPaddingDp, 0.01f)
        assertEquals(34f, restored.expandedCornerRadiusDp, 0.01f)
        assertEquals(12f, restored.expandedTopOffsetDp, 0.01f)
        assertEquals(1.15f, restored.compactIconScale, 0.01f)
        assertEquals(PillAlignment.END, restored.pillAlignment)
        assertEquals(false, restored.showIdleIndicatorDot)
        assertEquals(false, restored.showExpandedArtwork)
        assertEquals(false, restored.showHubFlipClock)
        assertEquals(IdleTapAction.QUICK_HUB, restored.idleTapAction)
        assertEquals(false, restored.tapOutsideToCollapse)
        assertEquals(10, restored.expandedAutoCollapseSec)

        // StyleProfile must preserve the user's chosen appThemeMode and useNeumorphism
        val profiled = StyleProfile.ORIGIN_OS_6.applyTo(custom)
        assertEquals(AppThemeMode.LIGHT, profiled.appThemeMode)
        assertEquals(false, profiled.useNeumorphism)

        // Out-of-range expanded pill values clamp cleanly
        val oobJson = """{"schemaVersion":1,"expandedWidthPercent":200,"expandedPaddingDp":1,"expandedCornerRadiusDp":99,"expandedTopOffsetDp":-5,"compactIconScale":4.0,"expandedAutoCollapseSec":99}"""
        val clamped = PreferencesBackupManager.importFromJson(oobJson).getOrThrow()
        assertEquals(98f, clamped.expandedWidthPercent, 0.01f)
        assertEquals(10f, clamped.expandedPaddingDp, 0.01f)
        assertEquals(40f, clamped.expandedCornerRadiusDp, 0.01f)
        assertEquals(0f, clamped.expandedTopOffsetDp, 0.01f)
        assertEquals(1.3f, clamped.compactIconScale, 0.01f)
        assertEquals(20, clamped.expandedAutoCollapseSec)
    }

    @Test
    fun borderCustomizerAndLiveIcon_roundTripAndClamp() {
        val prefs = IslandPreferences(
            borderWidthPx = 7f,
            customBorderColorHex = "#FF2A85",
            customBorderSecondaryHex = "#06B6D4",
            borderGradientEnabled = true,
            customAccentColorHex = "#A855F7",
            showLiveAppIconBadge = true,
            liveAppIconInMiniPill = false
        )
        val json = PreferencesBackupManager.exportToJson(prefs)
        val restored = PreferencesBackupManager.importFromJson(json).getOrThrow()
        assertEquals(7f, restored.borderWidthPx, 0.01f)
        assertEquals("#FF2A85", restored.customBorderColorHex)
        assertEquals("#06B6D4", restored.customBorderSecondaryHex)
        assertEquals(true, restored.borderGradientEnabled)
        assertEquals("#A855F7", restored.customAccentColorHex)
        assertEquals(true, restored.showLiveAppIconBadge)
        assertEquals(false, restored.liveAppIconInMiniPill)

        // Clamp borderWidthPx to 0..10 and ignore malformed hex
        val oobJson = """{"schemaVersion":1,"borderWidthPx":42,"customBorderColorHex":"not_hex","customAccentColorHex":"#123456"}"""
        val clamped = PreferencesBackupManager.importFromJson(oobJson, IslandPreferences(customBorderColorHex = "#ABCDEF")).getOrThrow()
        assertEquals(10f, clamped.borderWidthPx, 0.01f)
        assertEquals("#ABCDEF", clamped.customBorderColorHex)
        assertEquals("#123456", clamped.customAccentColorHex)

        val zeroBorderJson = """{"schemaVersion":1,"borderWidthPx":-4}"""
        val zeroed = PreferencesBackupManager.importFromJson(zeroBorderJson).getOrThrow()
        assertEquals(0f, zeroed.borderWidthPx, 0.01f)
    }

    @Test
    fun autoTimeoutAndAutoExpand_roundTripAndDefaults() {
        val defaults = IslandPreferences()
        assertEquals(5, defaults.autoHideDurationSec)
        assertEquals(5, defaults.expandedAutoCollapseSec)
        assertEquals(true, defaults.showAutoTimeoutBar)
        assertEquals(false, defaults.autoExpandOnAlert)

        val custom = defaults.copy(
            autoHideDurationSec = 12,
            expandedAutoCollapseSec = 8,
            showAutoTimeoutBar = false,
            autoExpandOnAlert = true
        )
        val json = PreferencesBackupManager.exportToJson(custom)
        val restored = PreferencesBackupManager.importFromJson(json, defaults).getOrThrow()
        assertEquals(12, restored.autoHideDurationSec)
        assertEquals(8, restored.expandedAutoCollapseSec)
        assertEquals(false, restored.showAutoTimeoutBar)
        assertEquals(true, restored.autoExpandOnAlert)
    }
}
