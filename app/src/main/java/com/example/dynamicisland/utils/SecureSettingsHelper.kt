package com.example.dynamicisland.utils

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Optional privileged Settings helper unlocked when the user runs the one-time
 * `adb shell pm grant <pkg> android.permission.WRITE_SECURE_SETTINGS` command.
 *
 * Enables:
 * - Suppressing duplicate Android heads-up notification popups (with safe restore).
 * - Self-healing NotificationListenerService and AccessibilityService bindings if an OEM drops them.
 */
object SecureSettingsHelper {

    private const val KEY_HEADS_UP_ENABLED = "heads_up_notifications_enabled"
    private const val KEY_ENABLED_NOTIFICATION_LISTENERS = "enabled_notification_listeners"

    fun hasWriteSecureSettings(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSystemHeadsUpEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, KEY_HEADS_UP_ENABLED, 1) == 1
        }.getOrDefault(true)
    }

    fun setSystemHeadsUpEnabled(context: Context, enabled: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            Settings.Global.putInt(
                context.contentResolver,
                KEY_HEADS_UP_ENABLED,
                if (enabled) 1 else 0
            )
        }.getOrDefault(false)
    }

    fun ensureNotificationListenerEnabled(context: Context, serviceComponent: ComponentName): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            val current = Settings.Secure.getString(
                context.contentResolver,
                KEY_ENABLED_NOTIFICATION_LISTENERS
            ).orEmpty()
            val updated = addComponentToColonList(current, serviceComponent)
            if (updated == current) return@runCatching true
            Settings.Secure.putString(
                context.contentResolver,
                KEY_ENABLED_NOTIFICATION_LISTENERS,
                updated
            )
        }.getOrDefault(false)
    }

    fun ensureAccessibilityServiceEnabled(context: Context, serviceComponent: ComponentName): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            val current = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val updated = addComponentToColonList(current, serviceComponent)
            val wroteList = if (updated == current) {
                true
            } else {
                Settings.Secure.putString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    updated
                )
            }
            val wroteFlag = Settings.Secure.putInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                1
            )
            wroteList && wroteFlag
        }.getOrDefault(false)
    }

    fun addComponentToColonList(existing: String, component: ComponentName): String {
        val full = component.flattenToString()
        val short = component.flattenToShortString()
        val entries = existing
            .split(':')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        val alreadyPresent = entries.any { it.equals(full, ignoreCase = true) || it.equals(short, ignoreCase = true) }
        if (!alreadyPresent) {
            entries.add(full)
        }
        return entries.joinToString(":")
    }
}
