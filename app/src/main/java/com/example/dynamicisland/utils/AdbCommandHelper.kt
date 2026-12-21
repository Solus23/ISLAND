package com.example.dynamicisland.utils

data class AdbCommandItem(
    val id: String,
    val title: String,
    val description: String,
    val command: String,
    val shellCommand: String = command.removePrefix("adb shell ").trim()
)

/**
 * Generates exact one-time shell commands for personal/sideloaded installations.
 * Supports both PC ADB (`adb shell ...`) and Shizuku / rish / on-device shell (raw command).
 */
object AdbCommandHelper {

    fun buildCommands(packageName: String): List<AdbCommandItem> {
        val pkg = packageName.trim()
        return listOf(
            AdbCommandItem(
                id = "secure_settings",
                title = "Unlock Secure Settings",
                description = "Allows hiding duplicate system popups and auto-repairing killed Notification/Accessibility bridges.",
                command = "adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS",
                shellCommand = "pm grant $pkg android.permission.WRITE_SECURE_SETTINGS"
            ),
            AdbCommandItem(
                id = "doze_whitelist",
                title = "Doze & Standby Whitelist",
                description = "Prevents Android Doze from throttling notifications or stopping the overlay.",
                command = "adb shell dumpsys deviceidle whitelist +$pkg",
                shellCommand = "dumpsys deviceidle whitelist +$pkg"
            ),
            AdbCommandItem(
                id = "bg_run",
                title = "Unrestricted Background Execution",
                description = "Keeps the bridge responsive on aggressive OEM ROMs (Vivo, Xiaomi, Realme, Samsung).",
                command = "adb shell cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                shellCommand = "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
            ),
            AdbCommandItem(
                id = "overlay_op",
                title = "Pre-Grant Overlay Permission",
                description = "Directly allows drawing overlays without digging into settings.",
                command = "adb shell cmd appops set $pkg SYSTEM_ALERT_WINDOW allow",
                shellCommand = "cmd appops set $pkg SYSTEM_ALERT_WINDOW allow"
            ),
            AdbCommandItem(
                id = "clipboard_bg",
                title = "Background Clipboard (OEM-Dependent)",
                description = "Lets Origin Smart Drop catch copied text automatically on supported Android 10–14 builds.",
                command = "adb shell cmd appops set $pkg READ_CLIPBOARD_IN_BACKGROUND allow",
                shellCommand = "cmd appops set $pkg READ_CLIPBOARD_IN_BACKGROUND allow"
            )
        )
    }

    fun buildCombinedRawShellCommand(packageName: String): String {
        val pkg = packageName.trim()
        return listOf(
            "pm grant $pkg android.permission.WRITE_SECURE_SETTINGS",
            "dumpsys deviceidle whitelist +$pkg",
            "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
            "cmd appops set $pkg SYSTEM_ALERT_WINDOW allow",
            "cmd appops set $pkg READ_CLIPBOARD_IN_BACKGROUND allow"
        ).joinToString(" && ")
    }

    fun buildCombinedShellCommand(packageName: String): String {
        val inner = buildCombinedRawShellCommand(packageName)
        return "adb shell \"$inner\""
    }
}
