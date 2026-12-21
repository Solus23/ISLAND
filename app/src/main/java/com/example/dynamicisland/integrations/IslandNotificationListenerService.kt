package com.example.dynamicisland.integrations

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.dynamicisland.core.DynamicIslandApplication
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.NavigationDirection
import com.example.dynamicisland.domain.model.NotificationActionItem
import com.example.dynamicisland.domain.model.NotificationHistoryEntry
import com.example.dynamicisland.engine.SmartIntentRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.regex.Pattern

object NotificationParser {
    private val ETA_REGEX = Pattern.compile(
        "(?i)\\b(\\d{1,3}\\s?(?:min|mins|minute|minutes|hr|hrs|hour|hours|s))\\b"
    )
    private val DISTANCE_REGEX = Pattern.compile(
        "(?i)\\b(\\d+(?:\\.\\d+)?\\s?(?:km|mi|ft|m|yd|yds))\\b"
    )

    data class ParsedProgress(
        val journeyKind: JourneyKind,
        val progress: Float,
        val isIndeterminate: Boolean,
        val etaLabel: String,
        val navigationDirection: NavigationDirection? = null,
        val distanceLabel: String? = null,
        val isUpload: Boolean = false
    )

    data class ParsedNotification(
        val title: String,
        val text: String,
        val category: String?,
        val isMediaStyle: Boolean,
        val isCallCategory: Boolean,
        val isOngoing: Boolean,
        val actions: List<NotificationActionItem>,
        val otpCode: String? = null,
        val liveProgress: ParsedProgress? = null,
        val conversationTitle: String? = null,
        val messages: List<IslandActivity.NotificationMessageEntry> = emptyList()
    )

    fun parse(notification: Notification, defaultAppName: String): ParsedNotification? {
        val extras = notification.extras ?: return null
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim()?.takeIf { it.isNotBlank() }

        // Extract FULL real MessagingStyle history (WhatsApp, Instagram, Telegram, SMS, Messenger, etc.)
        val threadMessages = extractMessagingStyleEntries(extras, rawTitle, defaultAppName)
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotBlank() } }
            .orEmpty()
        val combinedFallback = when {
            threadMessages.isNotEmpty() -> threadMessages.last().text
            bigText.isNotBlank() -> bigText
            textLines.isNotEmpty() -> textLines.joinToString("\n")
            bodyText.isNotBlank() -> bodyText
            else -> subText
        }

        val finalTitle = conversationTitle ?: rawTitle.ifBlank {
            threadMessages.lastOrNull()?.sender?.takeIf { it.isNotBlank() } ?: defaultAppName
        }
        val finalText = combinedFallback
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
                    val freeFormInput = action.remoteInputs?.firstOrNull { it.allowFreeFormInput }
                    val isMarkAsRead = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
                        action.semanticAction == Notification.Action.SEMANTIC_ACTION_MARK_AS_READ) ||
                        label.contains("mark as read", ignoreCase = true) ||
                        label.equals("read", ignoreCase = true)
                    NotificationActionItem(
                        title = label,
                        actionIndex = idx,
                        pendingIntent = intent,
                        remoteInput = freeFormInput,
                        isMarkAsRead = isMarkAsRead
                    )
                } else {
                    null
                }
            }
            ?.take(8)
            ?: emptyList()

        val otpCode = SmartIntentRecognizer.extractOtpFromNotification(finalTitle, finalText)

        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val actionLabels = parsedActions.joinToString(" ") { it.title }
        val liveProgress = parseLiveProgress(
            title = finalTitle,
            text = finalText,
            appName = defaultAppName,
            actionLabels = actionLabels,
            category = notification.category,
            isOngoing = isOngoing,
            hasChronometer = hasChronometer,
            progress = progressVal,
            progressMax = progressMax,
            indeterminate = indeterminate
        )

        val fallbackThread = if (threadMessages.isEmpty() && textLines.size > 1) {
            textLines.map { line ->
                val sepIdx = line.indexOf(':')
                if (sepIdx in 1..28) {
                    IslandActivity.NotificationMessageEntry(
                        sender = line.substring(0, sepIdx).trim(),
                        text = line.substring(sepIdx + 1).trim(),
                        timestampMs = notification.`when`
                    )
                } else {
                    IslandActivity.NotificationMessageEntry(
                        sender = rawTitle.ifBlank { defaultAppName },
                        text = line,
                        timestampMs = notification.`when`
                    )
                }
            }
        } else {
            threadMessages
        }

        return ParsedNotification(
            title = finalTitle,
            text = finalText,
            category = notification.category,
            isMediaStyle = isMedia,
            isCallCategory = isCall,
            isOngoing = isOngoing,
            actions = parsedActions,
            otpCode = otpCode,
            liveProgress = liveProgress,
            conversationTitle = conversationTitle,
            messages = fallbackThread
        )
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyleEntries(
        extras: Bundle,
        fallbackSender: String,
        defaultAppName: String
    ): List<IslandActivity.NotificationMessageEntry> {
        val out = mutableListOf<IslandActivity.NotificationMessageEntry>()
        val keys = arrayOf(Notification.EXTRA_HISTORIC_MESSAGES, Notification.EXTRA_MESSAGES)
        for (key in keys) {
            val arr = runCatching { extras.getParcelableArray(key) }.getOrNull() ?: continue
            for (item in arr) {
                val bundle = item as? Bundle ?: continue
                val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
                if (msgText.isBlank()) continue
                val senderName = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    (bundle.getParcelable("sender_person") as? android.app.Person)?.name?.toString()?.trim()
                } else {
                    null
                }
                    ?: bundle.getCharSequence("sender")?.toString()?.trim()
                    ?: fallbackSender.ifBlank { defaultAppName }
                val ts = bundle.getLong("time", 0L)
                out.add(
                    IslandActivity.NotificationMessageEntry(
                        sender = senderName,
                        text = msgText,
                        timestampMs = ts
                    )
                )
            }
        }
        return out
    }

    private fun parseLiveProgress(
        title: String,
        text: String,
        appName: String = "",
        actionLabels: String = "",
        category: String?,
        isOngoing: Boolean,
        hasChronometer: Boolean = false,
        progress: Int,
        progressMax: Int,
        indeterminate: Boolean
    ): ParsedProgress? {
        val hasProgressBar = progressMax > 0 || indeterminate
        val lower = "$title $text $appName $actionLabels".lowercase()
        val hasStopRecordingAction = lower.containsAny("save and stop", "stop recording", "pause recording", "finish recording")

        val detectedKind = when {
            lower.containsAny("out for delivery", "delivering", "courier", "order arriving", "picked up your order", "preparing your order", "doorstep", "in transit", "parcel", "package delivered", "shipped") ->
                JourneyKind.DELIVERY
            lower.containsAny("driver is", "ride arriving", "cab arriving", "uber", "lyft", "ola", "en route to pickup", "trip in progress") ->
                JourneyKind.RIDE
            lower.containsAny("boarding", "gate ", "flight ", "departing", "landing in") ->
                JourneyKind.FLIGHT
            isOngoing && (
                lower.containsAny("voice recording", "recording audio", "recording in progress", "voice memo", "screen recorder", "recorder", "starting recorder") ||
                    hasStopRecordingAction ||
                    (hasChronometer && lower.containsAny("record", "mic", "glip", "audio"))
                ) ->
                JourneyKind.VOICE_RECORDING
            category == Notification.CATEGORY_NAVIGATION ||
                lower.containsAny(
                    "turn left", "turn right", "slight left", "slight right",
                    "u-turn", "uturn", "roundabout", "head north", "head south",
                    "head east", "head west", "continue on", "merge onto", "take exit",
                    "arrived at destination", "eta "
                ) ->
                JourneyKind.NAVIGATION
            (hasProgressBar || isOngoing) && lower.containsAny("quick share", "nearby share", "receiving file", "sending file", "transferring") ->
                JourneyKind.DOWNLOAD
            hasProgressBar && (category == Notification.CATEGORY_PROGRESS || lower.containsAny("downloading", "uploading", "backup", "installing", "exporting", "syncing")) ->
                JourneyKind.DOWNLOAD
            isOngoing && (lower.containsAny("workout", "running session", "cycling", "walking session", "calories burned", "heart rate") || (category == Notification.CATEGORY_WORKOUT)) ->
                JourneyKind.GENERIC
            isOngoing && lower.containsAny("live score", "halftime", "full time", "inning", "quarter ", "overtime", "wicket", "penalty shootout", "match live") ->
                JourneyKind.GENERIC
            hasProgressBar && isOngoing ->
                JourneyKind.GENERIC
            else -> null
        } ?: return null

        val navigationDirection = if (detectedKind == JourneyKind.NAVIGATION) {
            parseNavigationDirection(lower)
        } else {
            null
        }
        val distanceLabel = if (detectedKind == JourneyKind.NAVIGATION) {
            parseDistanceLabel("$title $text")
        } else {
            null
        }
        val isUpload = detectedKind == JourneyKind.DOWNLOAD &&
            lower.containsAny("uploading", "upload ", "backup", "backing up", "sending file", "syncing")

        val ratio = if (progressMax > 0) {
            (progress.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            when (detectedKind) {
                JourneyKind.DELIVERY -> when {
                    lower.contains("arriving") || lower.contains("doorstep") -> 0.85f
                    lower.contains("picked up") || lower.contains("out for delivery") || lower.contains("on the way") -> 0.6f
                    lower.contains("preparing") -> 0.28f
                    else -> 0.45f
                }
                JourneyKind.RIDE -> if (lower.contains("arriving") || lower.contains("1 min")) 0.88f else 0.52f
                JourneyKind.FLIGHT -> if (lower.contains("boarding")) 0.72f else if (lower.contains("landing")) 0.9f else 0.4f
                JourneyKind.NAVIGATION -> if (navigationDirection == NavigationDirection.ARRIVE) 1f else 0.45f
                else -> 0f
            }
        }

        val etaMatcher = ETA_REGEX.matcher("$title $text")
        val etaLabel = when {
            etaMatcher.find() -> etaMatcher.group(1).orEmpty()
            distanceLabel != null -> distanceLabel
            progressMax > 0 && !indeterminate -> "${(ratio * 100).toInt()}%"
            detectedKind == JourneyKind.DELIVERY && lower.contains("arriving") -> "Soon"
            detectedKind == JourneyKind.FLIGHT && lower.contains("boarding") -> "Boarding"
            detectedKind == JourneyKind.DOWNLOAD && isUpload -> "Uploading"
            detectedKind == JourneyKind.DOWNLOAD -> "Downloading"
            detectedKind == JourneyKind.VOICE_RECORDING -> "Recording"
            else -> detectedKind.label
        }

        val isActuallyIndeterminate = (!hasProgressBar && (detectedKind == JourneyKind.GENERIC || detectedKind == JourneyKind.VOICE_RECORDING)) ||
            (hasProgressBar && indeterminate)

        return ParsedProgress(
            journeyKind = detectedKind,
            progress = ratio,
            isIndeterminate = isActuallyIndeterminate,
            etaLabel = etaLabel,
            navigationDirection = navigationDirection,
            distanceLabel = distanceLabel,
            isUpload = isUpload
        )
    }

    fun parseNavigationDirection(rawText: String): NavigationDirection {
        val lower = rawText.lowercase()
        return when {
            lower.containsAny("u-turn", "uturn", "make a u") -> NavigationDirection.U_TURN
            lower.containsAny("roundabout", "traffic circle") -> NavigationDirection.ROUNDABOUT
            lower.containsAny("slight left", "keep left", "bear left") -> NavigationDirection.SLIGHT_LEFT
            lower.containsAny("slight right", "keep right", "bear right") -> NavigationDirection.SLIGHT_RIGHT
            lower.containsAny("turn left", "left onto", "left on ") -> NavigationDirection.LEFT
            lower.containsAny("turn right", "right onto", "right on ") -> NavigationDirection.RIGHT
            lower.containsAny("arrived", "destination is", "you have reached") -> NavigationDirection.ARRIVE
            else -> NavigationDirection.STRAIGHT
        }
    }

    fun parseDistanceLabel(rawText: String): String? {
        val matcher = DISTANCE_REGEX.matcher(rawText)
        return if (matcher.find()) matcher.group(1)?.trim() else null
    }

    private fun String.containsAny(vararg needles: String): Boolean {
        return needles.any { this.contains(it) }
    }

    fun shouldProcessPackage(
        packageName: String,
        selfPackageName: String,
        prefs: IslandPreferences
    ): Boolean {
        if (packageName == selfPackageName) {
            return true
        }
        if (prefs.filterAllApps) return true
        return prefs.allowedNotificationPackages.contains(packageName)
    }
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
                ?.sortedByDescending { it.postTime }
                ?.forEach { processPostedNotification(it, prefs, peekOnCompact = false) }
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
        processPostedNotification(sbn, prefs, peekOnCompact = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val notification = sbn.notification
        if (notification.category == Notification.CATEGORY_CALL) {
            container.callIntegration.onCallNotificationRemoved()
        }
        container.activityManager.removeActivity(activityIdFor(sbn.key))
        container.activityManager.removeActivity(progressActivityIdFor(sbn.key))
        // If an ongoing app swapped notification keys (e.g. "Starting recorder..." -> live timer bar),
        // re-scan activeNotifications immediately so live recording/delivery stays visible.
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) {
            val prefs = container.currentPreferences
            runCatching { activeNotifications }
                .getOrNull()
                ?.filter { it.packageName == sbn.packageName && it.key != sbn.key }
                ?.forEach { processPostedNotification(it, prefs, peekOnCompact = false) }
        }
    }

    private fun processPostedNotification(
        sbn: StatusBarNotification,
        prefs: IslandPreferences,
        peekOnCompact: Boolean = true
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
                val callIcon = resolveAppIconBitmap(this, sbn.packageName)
                container.callIntegration.onCallNotificationPosted(
                    callerName = parsed.title,
                    stateLabel = parsed.text.ifBlank { "Ongoing Call" },
                    isOngoing = parsed.isOngoing,
                    packageName = sbn.packageName,
                    appIcon = callIcon,
                    contentIntent = notification.contentIntent,
                    actions = parsed.actions
                )
                if (prefs.autoExpandOnAlert && !parsed.isOngoing) {
                    container.activityManager.expand(autoCollapseAfterSec = 0)
                }
            }
            return
        }

        if (!prefs.enableNotifications) return
        if (sbn.packageName != packageName && !prefs.filterAllApps &&
            !prefs.allowedNotificationPackages.contains(sbn.packageName)
        ) {
            return
        }

        val iconBitmap = resolveAppIconBitmap(this, sbn.packageName)

        // Route live delivery/ride/flight/navigation/progress notifications to OriginOS LiveProgressActivity
        val live = parsed.liveProgress
        val allowLiveKind = live != null && when (live.journeyKind) {
            JourneyKind.NAVIGATION -> prefs.enableNavigationPill
            JourneyKind.DOWNLOAD -> prefs.enableDownloadProgress
            else -> prefs.enableLiveProgress
        }
        if (live != null && allowLiveKind) {
            container.activityManager.upsertActivity(
                activity = IslandActivity.LiveProgressActivity(
                    id = progressActivityIdFor(sbn.key),
                    journeyKind = live.journeyKind,
                    title = parsed.title,
                    subtitle = parsed.text.ifBlank { appLabel },
                    etaLabel = live.etaLabel,
                    progress = live.progress,
                    isIndeterminate = live.isIndeterminate,
                    appName = appLabel,
                    packageName = sbn.packageName,
                    appIcon = iconBitmap,
                    contentIntent = notification.contentIntent,
                    actions = parsed.actions,
                    navigationDirection = live.navigationDirection,
                    distanceLabel = live.distanceLabel,
                    isUpload = live.isUpload,
                    priority = ActivityPriority.HIGH,
                    updatedAtMs = System.currentTimeMillis()
                ),
                autoDismissAfterMs = if (parsed.isOngoing) null else 18_000L
            )
            return
        }

        // Only skip silent low-importance system-service background notifications; allow real
        // ongoing live activities from user apps (timers, recorders, maps, rides, downloads, etc.).
        val isSilentSystemService = parsed.isOngoing &&
            sbn.packageName != packageName &&
            (sbn.packageName == "android" || sbn.packageName == "com.android.systemui") &&
            parsed.actions.isEmpty()
        if (isSilentSystemService) {
            return
        }

        val appRule = prefs.perAppRules[sbn.packageName]
        if (appRule != null && !appRule.notificationsEnabled) {
            return
        }

        val resolvedOtp = if (prefs.enableOtpQuickCopy && appRule?.privacyHideBody != true) parsed.otpCode else null
        val displayBody = if (appRule?.privacyHideBody == true) "Hidden by per-app privacy rule" else parsed.text
        val displayMessages = if (appRule?.privacyHideBody == true) emptyList() else parsed.messages
        val activity = IslandActivity.NotificationAlert(
            id = activityIdFor(sbn.key),
            notificationKey = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            title = parsed.title,
            text = displayBody,
            timestampMs = sbn.postTime,
            appIcon = iconBitmap,
            contentIntent = notification.contentIntent,
            actions = parsed.actions,
            isClearable = sbn.isClearable,
            otpCode = resolvedOtp,
            groupKey = sbn.groupKey,
            customAccentHex = appRule?.customAccentHex,
            priorityOffset = appRule?.priorityOffset ?: 0,
            conversationTitle = parsed.conversationTitle,
            messages = displayMessages,
            priority = ActivityPriority.HIGH
        )

        if (prefs.enableNotificationHistory) {
            container.applicationScope.launch {
                container.notificationHistoryRepository.record(
                    NotificationHistoryEntry(
                        id = "${sbn.key}_${sbn.postTime}",
                        packageName = sbn.packageName,
                        appName = appLabel,
                        title = parsed.title,
                        text = parsed.text,
                        timestampMs = sbn.postTime,
                        otpCode = resolvedOtp
                    )
                )
            }
        }

        // Persist notifications in the extended pill until manually dismissed or cleared via
        // "Clear All Notifications". Live arrivals peek on the normal compact pill for 3s only.
        container.activityManager.upsertActivity(
            activity = activity,
            autoDismissAfterMs = null,
            peekOnCompactMs = if (peekOnCompact) {
                com.example.dynamicisland.domain.usecase.IslandActivityManager.NOTIFICATION_PEEK_DURATION_MS
            } else {
                null
            }
        )
        if (prefs.autoExpandOnAlert) {
            val collapseSec = if (prefs.expandedAutoCollapseSec > 0) {
                prefs.expandedAutoCollapseSec
            } else {
                prefs.autoHideDurationSec.coerceIn(3, 15)
            }
            container.activityManager.expand(autoCollapseAfterSec = collapseSec)
        }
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
        fun progressActivityIdFor(key: String): String = "progress_$key"

        fun resolveAppIcon(context: Context, pkg: String): Bitmap? = runCatching {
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

        fun dismissNotificationIfAllowed(alert: IslandActivity.NotificationAlert) {
            if (!alert.isClearable) return
            val service = activeInstance?.get() ?: return
            runCatching { service.cancelNotification(alert.notificationKey) }
        }

        fun triggerPendingIntent(pendingIntent: PendingIntent?) {
            if (pendingIntent == null) return
            val sentWithOpts = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    val opts = android.app.ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                    pendingIntent.send(null, 0, null, null, null, null, opts)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (!sentWithOpts) {
                runCatching { pendingIntent.send() }
            }
        }

        fun sendInlineReply(
            context: Context,
            action: NotificationActionItem,
            replyText: String
        ): Boolean {
            val trimmed = replyText.trim()
            val pending = action.pendingIntent ?: return false
            val remoteInput = action.remoteInput ?: return false
            if (trimmed.isEmpty()) return false
            return runCatching {
                val results = Bundle().apply {
                    putCharSequence(remoteInput.resultKey, trimmed)
                }
                val fillInIntent = Intent()
                RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillInIntent, results)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = android.app.ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                    pending.send(context, 0, fillInIntent, null, null, null, opts)
                } else {
                    pending.send(context, 0, fillInIntent)
                }
                true
            }.getOrDefault(false)
        }

        fun requestRebindSafely(context: Context) {
            runCatching {
                requestRebind(ComponentName(context, IslandNotificationListenerService::class.java))
            }
        }

        fun resyncActiveNotifications(context: Context) {
            val service = activeInstance?.get() ?: return
            val container = (context.applicationContext as? DynamicIslandApplication)?.container ?: return
            val prefs = container.currentPreferences
            if (!prefs.enableNotifications && !prefs.enableLiveProgress && !prefs.enableNavigationPill && !prefs.enableDownloadProgress) {
                return
            }
            runCatching { service.activeNotifications }
                .getOrNull()
                ?.filter { (it.notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 || it.notification.category == Notification.CATEGORY_CALL }
                ?.take(8)
                ?.forEach { service.processPostedNotification(it, prefs, peekOnCompact = false) }
        }
    }
}
