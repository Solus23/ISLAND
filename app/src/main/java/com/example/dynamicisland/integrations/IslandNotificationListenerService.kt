package com.example.dynamicisland.integrations

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.dynamicisland.core.DynamicIslandApplication
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.NotificationActionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object NotificationParser {
    data class ParsedNotification(
        val title: String,
        val text: String,
        val category: String?,
        val isMediaStyle: Boolean,
        val isCallCategory: Boolean,
        val isOngoing: Boolean,
        val actions: List<NotificationActionItem>
    )

    fun parse(notification: Notification, defaultAppName: String): ParsedNotification? {
        val extras = notification.extras ?: return null
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

        val finalTitle = rawTitle.ifBlank { defaultAppName }
        val finalText = bigText.ifBlank { bodyText }.ifBlank { subText }
        if (finalTitle.isBlank() && finalText.isBlank()) return null

        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val hasMediaToken = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val isMedia = hasMediaToken || template.contains("MediaStyle", ignoreCase = true)
        val isCall = notification.category == Notification.CATEGORY_CALL ||
            template.contains("CallStyle", ignoreCase = true)
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

        val parsedActions = notification.actions
            ?.mapIndexedNotNull { idx, action ->
                val label = action.title?.toString()?.trim()
                val intent = action.actionIntent
                if (!label.isNullOrBlank() && intent != null) {
                    NotificationActionItem(
                        title = label,
                        actionIndex = idx,
                        pendingIntent = intent
                    )
                } else {
                    null
                }
            }
            ?.take(3)
            ?: emptyList()

        return ParsedNotification(
            title = finalTitle,
            text = finalText,
            category = notification.category,
            isMediaStyle = isMedia,
            isCallCategory = isCall,
            isOngoing = isOngoing,
            actions = parsedActions
        )
    }

    fun shouldProcessPackage(
        packageName: String,
        selfPackageName: String,
        prefs: IslandPreferences
    ): Boolean {
        if (packageName == selfPackageName && !isTestAlertOverride(packageName)) {
            return true // Self test notifications are checked separately via channel/tag
        }
        if (prefs.filterAllApps) return true
        return prefs.allowedNotificationPackages.contains(packageName)
    }

    private fun isTestAlertOverride(packageName: String): Boolean = false
}

class IslandNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = WeakReference(this)
        _isConnected.value = true
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        container.permissionManager.refresh()
        container.mediaIntegration.start()
        container.mediaIntegration.refreshActiveSessions()

        val prefs = container.currentPreferences
        if (prefs.enableNotifications) {
            runCatching { activeNotifications }
                .getOrNull()
                ?.take(6)
                ?.forEach { processPostedNotification(it, prefs) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        activeInstance = null
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        container.permissionManager.refresh()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val prefs = container.currentPreferences
        processPostedNotification(sbn, prefs)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val notification = sbn.notification
        if (notification.category == Notification.CATEGORY_CALL) {
            container.callIntegration.onCallNotificationRemoved()
        }
        container.activityManager.removeActivity(activityIdFor(sbn.key))
    }

    private fun processPostedNotification(
        sbn: StatusBarNotification,
        prefs: IslandPreferences
    ) {
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val notification = sbn.notification

        // Ignore our own persistent foreground service notification; allow our explicit test notification tag
        if (sbn.packageName == packageName && sbn.tag != TEST_NOTIFICATION_TAG) {
            return
        }

        // Skip group summary duplicates
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return
        }

        val appLabel = resolveAppLabel(sbn.packageName)
        val parsed = NotificationParser.parse(notification, appLabel) ?: return

        // MediaStyle notifications are handled cleanly by MediaIntegration
        if (parsed.isMediaStyle) {
            container.mediaIntegration.refreshActiveSessions()
            return
        }

        // Call notifications route to CallIntegration if enabled
        if (parsed.isCallCategory) {
            if (prefs.enableCalls) {
                container.callIntegration.onCallNotificationPosted(
                    callerName = parsed.title,
                    stateLabel = parsed.text.ifBlank { "Ongoing Call" },
                    isOngoing = parsed.isOngoing,
                    packageName = sbn.packageName,
                    contentIntent = notification.contentIntent
                )
            }
            return
        }

        if (!prefs.enableNotifications) return
        if (sbn.packageName != packageName && !prefs.filterAllApps &&
            !prefs.allowedNotificationPackages.contains(sbn.packageName)
        ) {
            return
        }

        // Skip low-priority silent ongoing system services
        if (parsed.isOngoing && sbn.packageName != packageName) {
            return
        }

        val iconBitmap = resolveAppIconBitmap(this, sbn.packageName)
        val activity = IslandActivity.NotificationAlert(
            id = activityIdFor(sbn.key),
            notificationKey = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            title = parsed.title,
            text = parsed.text,
            timestampMs = sbn.postTime,
            appIcon = iconBitmap,
            contentIntent = notification.contentIntent,
            actions = parsed.actions,
            isClearable = sbn.isClearable,
            priority = ActivityPriority.HIGH
        )

        val autoDismissMs = (prefs.autoHideDurationSec.coerceAtLeast(3) * 1000L) + 4000L
        container.activityManager.upsertActivity(
            activity = activity,
            autoDismissAfterMs = autoDismissMs
        )
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg)
    }

    private fun resolveAppIconBitmap(context: Context, pkg: String): Bitmap? {
        return runCatching {
            val drawable: Drawable = context.packageManager.getApplicationIcon(pkg)
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return Bitmap.createScaledBitmap(drawable.bitmap, 72, 72, true)
            }
            val bitmap = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    companion object {
        const val TEST_NOTIFICATION_TAG = "island_demo_alert"

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private var activeInstance: WeakReference<IslandNotificationListenerService>? = null

        fun activityIdFor(key: String): String = "notif_$key"

        fun dismissNotificationIfAllowed(alert: IslandActivity.NotificationAlert) {
            if (!alert.isClearable) return
            val service = activeInstance?.get() ?: return
            runCatching { service.cancelNotification(alert.notificationKey) }
        }

        fun triggerPendingIntent(pendingIntent: PendingIntent?) {
            if (pendingIntent == null) return
            runCatching { pendingIntent.send() }
        }
    }
}
