package com.example.dynamicisland.permissions

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.PermissionSnapshot
import com.example.dynamicisland.integrations.IslandNotificationListenerService
import com.example.dynamicisland.services.IslandAccessibilityService
import com.example.dynamicisland.utils.OemSettingsLauncher
import com.example.dynamicisland.utils.SecureSettingsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PermissionManager(private val context: Context) {

    private val _permissions = MutableStateFlow(readSnapshot())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    val notificationListenerComponent: ComponentName
        get() = ComponentName(context, IslandNotificationListenerService::class.java)

    val accessibilityServiceComponent: ComponentName
        get() = ComponentName(context, IslandAccessibilityService::class.java)

    fun refresh() {
        _permissions.value = readSnapshot()
    }

    fun readSnapshot(): PermissionSnapshot {
        val overlayGranted = Settings.canDrawOverlays(context)
        val listenerGranted = NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)

        val postNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val bluetoothGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val phoneStateGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        val answerPhoneCallsGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = runCatching {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)

        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val secureSettingsGranted = SecureSettingsHelper.hasWriteSecureSettings(context)

        return PermissionSnapshot(
            overlayGranted = overlayGranted,
            notificationListenerGranted = listenerGranted,
            postNotificationsGranted = postNotifGranted,
            bluetoothConnectGranted = bluetoothGranted,
            readPhoneStateGranted = phoneStateGranted,
            answerPhoneCallsGranted = answerPhoneCallsGranted,
            accessibilityServiceEnabled = accessibilityEnabled,
            ignoringBatteryOptimizations = ignoringBattery,
            writeSecureSettingsGranted = secureSettingsGranted
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        if (IslandAccessibilityService.isRunning.value) return true
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        if (enabledServices.isBlank()) return false
        val expectedFull = accessibilityServiceComponent.flattenToString()
        val expectedShort = accessibilityServiceComponent.flattenToShortString()
        return enabledServices
            .split(':')
            .any { it.trim().equals(expectedFull, ignoreCase = true) || it.trim().equals(expectedShort, ignoreCase = true) }
    }

    fun createOverlayPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createNotificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createDeveloperOptionsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createAppDetailsIntent(): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createDirectIgnoreBatteryOptimizationIntent(): Intent {
        return Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createBatterySettingsIntent(): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createOemAutoStartIntent(): Intent {
        return OemSettingsLauncher.resolveBestAutoStartIntent(context) ?: createAppDetailsIntent()
    }

    fun queryLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(packageName = pkg, appName = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }
}
