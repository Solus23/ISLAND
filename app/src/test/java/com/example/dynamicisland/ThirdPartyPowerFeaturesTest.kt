package com.example.dynamicisland

import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.integrations.RingerAndFlashlightIntegration
import com.example.dynamicisland.utils.AdbCommandHelper
import com.example.dynamicisland.utils.CutoutHelper
import com.example.dynamicisland.utils.SecureSettingsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThirdPartyPowerFeaturesTest {

    @Test
    fun `cutout calibration handles missing, center, left, and right punch holes`() {
        val none = CutoutHelper.computeCalibration(null, screenWidthPx = 1080, density = 3f)
        assertFalse(none.hasCutout)
        assertEquals(0f, none.horizontalOffsetDp, 0.01f)

        val center = CutoutHelper.computeCalibration(Rect(495, 18, 585, 108), screenWidthPx = 1080, density = 3f)
        assertTrue(center.hasCutout)
        assertEquals(0f, center.horizontalOffsetDp, 1f)
        assertTrue(center.summary.contains("Center"))

        val left = CutoutHelper.computeCalibration(Rect(42, 18, 132, 108), screenWidthPx = 1080, density = 3f)
        assertTrue(left.hasCutout)
        assertTrue(left.horizontalOffsetDp < -18f)
        assertTrue(left.summary.contains("Left"))

        val right = CutoutHelper.computeCalibration(Rect(948, 18, 1038, 108), screenWidthPx = 1080, density = 3f)
        assertTrue(right.hasCutout)
        assertTrue(right.horizontalOffsetDp > 18f)
        assertTrue(right.summary.contains("Right"))
    }

    @Test
    fun `adb command helper builds individual and combined commands for package`() {
        val pkg = "com.aistudio.dynamicisland.vxkpqm"
        val commands = AdbCommandHelper.buildCommands(pkg)
        assertEquals(5, commands.size)
        assertTrue(commands.all { it.command.contains(pkg) })
        assertTrue(commands.any { it.command.contains("WRITE_SECURE_SETTINGS") })
        assertTrue(commands.any { it.command.contains("deviceidle") })
        assertTrue(commands.any { it.command.contains("appops") })

        val combined = AdbCommandHelper.buildCombinedShellCommand(pkg)
        assertTrue(combined.startsWith("adb shell \""))
        assertTrue(combined.contains("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS"))
        assertTrue(combined.contains("dumpsys deviceidle whitelist +$pkg"))
    }

    @Test
    fun `secure settings component list appends and deduplicates full and short names`() {
        val component = ComponentName("com.example.app", "com.example.app.MyService")
        val full = component.flattenToString()
        val short = component.flattenToShortString()

        assertEquals(full, SecureSettingsHelper.addComponentToColonList("", component))
        assertEquals(
            "com.other/Svc:$full",
            SecureSettingsHelper.addComponentToColonList("com.other/Svc", component)
        )
        assertEquals(full, SecureSettingsHelper.addComponentToColonList(full, component))
        assertEquals(
            "com.other/Svc:$short",
            SecureSettingsHelper.addComponentToColonList("com.other/Svc:$short", component)
        )
    }

    @Test
    fun `ringer and flashlight integration publishes changes and clears torch off`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL

        val manager = IslandActivityManager()
        val integration = RingerAndFlashlightIntegration(context, manager)
        integration.start()

        // Unchanged initial mode should stay silent/quiet
        integration.evaluateRingerMode(AudioManager.RINGER_MODE_NORMAL)
        assertNull(manager.uiState.value.primaryActivity)

        integration.evaluateRingerMode(AudioManager.RINGER_MODE_SILENT)
        assertEquals(
            RingerModeState.SILENT,
            (manager.uiState.value.primaryActivity as IslandActivity.RingerStatus).mode
        )

        integration.evaluateRingerMode(AudioManager.RINGER_MODE_VIBRATE)
        assertEquals(
            RingerModeState.VIBRATE,
            (manager.uiState.value.primaryActivity as IslandActivity.RingerStatus).mode
        )

        integration.evaluateTorchChanged("0", enabled = true)
        assertTrue(manager.uiState.value.activities.any { it is IslandActivity.FlashlightStatus && it.isOn })

        integration.evaluateTorchChanged("0", enabled = false)
        assertFalse(manager.uiState.value.activities.any { it is IslandActivity.FlashlightStatus })

        integration.stop()
    }

    @Test
    fun `permission snapshot computes core overlay readiness and power score`() {
        val empty = PermissionSnapshot()
        assertFalse(empty.coreOverlayReady)
        assertEquals(0, empty.powerScorePercent)

        val accessibilityOnly = PermissionSnapshot(accessibilityServiceEnabled = true)
        assertTrue(accessibilityOnly.coreOverlayReady)
        assertEquals(25, accessibilityOnly.powerScorePercent)

        val overlayOnly = PermissionSnapshot(overlayGranted = true)
        assertTrue(overlayOnly.coreOverlayReady)
        assertEquals(20, overlayOnly.powerScorePercent)

        val full = PermissionSnapshot(
            overlayGranted = true,
            notificationListenerGranted = true,
            accessibilityServiceEnabled = true,
            ignoringBatteryOptimizations = true,
            writeSecureSettingsGranted = true
        )
        assertTrue(full.coreOverlayReady)
        assertEquals(100, full.powerScorePercent)
    }
}
