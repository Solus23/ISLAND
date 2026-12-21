package com.example.dynamicisland

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.ui.settings.ShizukuAdbUnlockCard
import com.example.dynamicisland.utils.AdbCommandHelper
import com.example.dynamicisland.utils.ShizukuSnapshot
import com.example.dynamicisland.utils.ShizukuStatus
import com.example.ui.theme.DynamicIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ShizukuUnlockTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adbCommandHelper_buildsBothPcAndRawShellCommands() {
        val pkg = "com.aistudio.dynamicisland.vxkpqm"
        val items = AdbCommandHelper.buildCommands(pkg)
        assertTrue(items.isNotEmpty())
        items.forEach { item ->
            assertTrue(item.command.startsWith("adb shell "))
            assertFalse(item.shellCommand.startsWith("adb shell "))
            assertTrue(item.shellCommand.contains(pkg))
        }
        val rawCombined = AdbCommandHelper.buildCombinedRawShellCommand(pkg)
        assertFalse(rawCombined.startsWith("adb shell"))
        assertTrue(rawCombined.contains("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS"))
        assertTrue(AdbCommandHelper.buildCombinedShellCommand(pkg).startsWith("adb shell \""))
    }

    @Test
    fun shizukuCard_whenPermissionRequired_showsAuthorizeButtonAndCallsHandler() {
        var authClicks = 0
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                ShizukuAdbUnlockCard(
                    prefs = IslandPreferences(),
                    permissions = PermissionSnapshot(writeSecureSettingsGranted = false),
                    shizuku = ShizukuSnapshot(
                        status = ShizukuStatus.PERMISSION_REQUIRED,
                        isInstalled = true,
                        isBinderAlive = true,
                        isAuthorized = false,
                        serverUid = 2000
                    ),
                    packageName = "com.aistudio.dynamicisland.vxkpqm",
                    onRequestShizukuPermission = { authClicks++ },
                    onRunShizukuUnlock = {},
                    onRefreshShizuku = {},
                    onOpenShizuku = {},
                    onOpenDeveloperOptions = {},
                    onOpenAppInfo = {},
                    onToggleSuppressHeadsUp = {},
                    onRestoreSystemHeadsUp = {},
                    onRunSelfHealBridges = {},
                    onCopyCommand = { _, _ -> }
                )
            }
        }
        composeRule.onNodeWithTag("shizuku_authorize_btn").assertIsDisplayed().performClick()
        assertEquals(1, authClicks)
        composeRule.onNodeWithText("Shizuku Connected — Permission Needed").assertIsDisplayed()
    }

    @Test
    fun shizukuCard_whenReady_showsUnlockNowButtonAndCallsHandler() {
        var unlockClicks = 0
        composeRule.setContent {
            DynamicIslandTheme(darkTheme = true) {
                ShizukuAdbUnlockCard(
                    prefs = IslandPreferences(),
                    permissions = PermissionSnapshot(writeSecureSettingsGranted = false),
                    shizuku = ShizukuSnapshot(
                        status = ShizukuStatus.READY,
                        isInstalled = true,
                        isBinderAlive = true,
                        isAuthorized = true,
                        serverUid = 2000,
                        lastResultSummary = "5/5 unlock commands applied via Shizuku.",
                        lastLogLines = listOf("OK: Unlock Secure Settings")
                    ),
                    packageName = "com.aistudio.dynamicisland.vxkpqm",
                    onRequestShizukuPermission = {},
                    onRunShizukuUnlock = { unlockClicks++ },
                    onRefreshShizuku = {},
                    onOpenShizuku = {},
                    onOpenDeveloperOptions = {},
                    onOpenAppInfo = {},
                    onToggleSuppressHeadsUp = {},
                    onRestoreSystemHeadsUp = {},
                    onRunSelfHealBridges = {},
                    onCopyCommand = { _, _ -> }
                )
            }
        }
        composeRule.onNodeWithTag("shizuku_unlock_btn").assertIsDisplayed().performClick()
        assertEquals(1, unlockClicks)
        composeRule.onNodeWithTag("shizuku_result_summary").assertIsDisplayed()
    }
}
