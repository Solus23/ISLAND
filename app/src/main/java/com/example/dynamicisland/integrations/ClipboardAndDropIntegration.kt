package com.example.dynamicisland.integrations

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.dynamicisland.domain.model.ActivityPriority
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.domain.usecase.IslandActivityManager
import com.example.dynamicisland.engine.SmartActionOption
import com.example.dynamicisland.engine.SmartActionType
import com.example.dynamicisland.engine.SmartIntentKind
import com.example.dynamicisland.engine.SmartIntentRecognizer
import java.util.UUID

/**
 * OriginOS Atomic / Origin Island Super Drag-and-Drop, Share Sheet, Clipboard,
 * and local Transfer Station integration.
 *
 * Note on Android privacy: Android 10+ (API 29+) restricts reading the system clipboard
 * in the background unless the app currently has input focus. Explicit user actions
 * (Paste button, Android Share Sheet via ShareToIslandActivity, and cross-app DragEvent drops)
 * work reliably across Android versions without invasive permissions.
 */
class ClipboardAndDropIntegration(
    private val context: Context,
    private val activityManager: IslandActivityManager
) {
    private val clipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private var enabled = true
    private var registered = false
    private var lastClipSignature: String? = null
    private val pinnedItems = mutableListOf<PinnedDropItem>()

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (!enabled) return@OnPrimaryClipChangedListener
        inspectClipboard(expandImmediately = false)
    }

    fun start() {
        val manager = clipboardManager ?: return
        if (registered) return
        runCatching {
            manager.addPrimaryClipChangedListener(clipListener)
            registered = true
        }
    }

    fun stop() {
        val manager = clipboardManager ?: return
        if (!registered) return
        runCatching { manager.removePrimaryClipChangedListener(clipListener) }
        registered = false
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            activityManager.removeByType(ActivityType.SMART_DROP)
            activityManager.setDragTargetState(active = false, hovered = false)
        }
    }

    fun inspectClipboard(expandImmediately: Boolean = true): Boolean {
        if (!enabled) return false
        val clip = runCatching { clipboardManager?.primaryClip }.getOrNull() ?: return false
        if (clip.itemCount <= 0) return false
        val item = clip.getItemAt(0) ?: return false
        val text = item.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.isBlank()) return false

        val signature = "txt:${text.hashCode()}:${text.length}"
        if (!expandImmediately && signature == lastClipSignature) return false
        lastClipSignature = signature

        return handleDroppedText(
            rawText = text,
            sourceLabel = "Clipboard",
            expandImmediately = expandImmediately
        )
    }

    fun handleClipData(clipData: ClipData?, sourceLabel: String = "Super Drop"): Boolean {
        if (!enabled || clipData == null || clipData.itemCount <= 0) return false
        val item = clipData.getItemAt(0) ?: return false
        val uri = item.uri
        if (uri != null) {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            if (mime.startsWith("image/")) {
                return handleDroppedImage(uri, sourceLabel = sourceLabel)
            }
        }
        val text = item.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.isNotBlank()) {
            return handleDroppedText(text, sourceLabel = sourceLabel, expandImmediately = true)
        }
        return false
    }

    fun handleDroppedText(
        rawText: String,
        sourceLabel: String = "Origin Drop",
        expandImmediately: Boolean = true
    ): Boolean {
        if (!enabled) return false
        val recognized = SmartIntentRecognizer.recognizeText(rawText) ?: return false
        val activity = IslandActivity.SmartDropActivity(
            id = "smart_drop_active",
            kind = recognized.kind,
            displayTitle = recognized.displayTitle,
            primaryValue = recognized.primaryValue,
            rawContent = recognized.rawContent,
            actions = recognized.actions,
            sourceLabel = sourceLabel,
            priority = ActivityPriority.HIGH,
            updatedAtMs = System.currentTimeMillis()
        )
        activityManager.upsertActivity(
            activity = activity,
            autoDismissAfterMs = 20_000L,
            selectImmediately = true
        )
        if (expandImmediately) {
            activityManager.expand(autoCollapseAfterSec = 0)
        }
        return true
    }

    fun handleDroppedImage(
        uri: Uri,
        sourceLabel: String = "Origin Drop",
        expandImmediately: Boolean = true
    ): Boolean {
        if (!enabled) return false
        val label = resolveUriDisplayName(uri) ?: "Shared Image"
        val bitmap = decodeThumbnail(uri)
        val recognized = SmartIntentRecognizer.recognizeImage(uri.toString(), label)
        val activity = IslandActivity.SmartDropActivity(
            id = "smart_drop_active",
            kind = recognized.kind,
            displayTitle = recognized.displayTitle,
            primaryValue = recognized.primaryValue,
            rawContent = recognized.rawContent,
            actions = recognized.actions,
            imageUri = uri.toString(),
            previewBitmap = bitmap,
            sourceLabel = sourceLabel,
            priority = ActivityPriority.HIGH,
            updatedAtMs = System.currentTimeMillis()
        )
        activityManager.upsertActivity(
            activity = activity,
            autoDismissAfterMs = 20_000L,
            selectImmediately = true
        )
        if (expandImmediately) {
            activityManager.expand(autoCollapseAfterSec = 0)
        }
        return true
    }

    fun copyToClipboard(label: String, text: String) {
        if (text.isBlank()) return
        lastClipSignature = "txt:${text.hashCode()}:${text.length}"
        clipboardManager?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun pinCurrentDrop(activity: IslandActivity.SmartDropActivity) {
        val item = PinnedDropItem(
            id = UUID.randomUUID().toString(),
            kind = activity.kind,
            label = activity.displayTitle.take(28),
            payload = activity.primaryValue,
            imageUri = activity.imageUri
        )
        pinnedItems.removeAll { it.payload == item.payload }
        pinnedItems.add(0, item)
        while (pinnedItems.size > 4) {
            pinnedItems.removeAt(pinnedItems.lastIndex)
        }
        activityManager.setPinnedDrops(pinnedItems.toList())
    }

    fun removePinnedDrop(id: String) {
        pinnedItems.removeAll { it.id == id }
        activityManager.setPinnedDrops(pinnedItems.toList())
    }

    fun executeAction(action: SmartActionOption, activity: IslandActivity.SmartDropActivity) {
        when (action.type) {
            SmartActionType.COPY_VALUE -> {
                copyToClipboard(activity.kind.label, action.payload)
            }
            SmartActionType.OPEN_URL -> {
                launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(action.payload)))
                activityManager.collapse()
            }
            SmartActionType.DIAL_PHONE -> {
                launchIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(action.payload)}")))
                activityManager.collapse()
            }
            SmartActionType.SEND_SMS -> {
                launchIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(action.payload)}")))
                activityManager.collapse()
            }
            SmartActionType.SEND_EMAIL -> {
                launchIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(action.payload)}")))
                activityManager.collapse()
            }
            SmartActionType.OPEN_MAPS -> {
                val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(action.payload)}")
                val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri)
                if (!launchIntent(mapsIntent)) {
                    val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(action.payload)}")
                    launchIntent(Intent(Intent.ACTION_VIEW, webUri))
                }
                activityManager.collapse()
            }
            SmartActionType.SEARCH_WEB -> {
                val searchUri = Uri.parse("https://www.google.com/search?q=${Uri.encode(action.payload)}")
                launchIntent(Intent(Intent.ACTION_VIEW, searchUri))
                activityManager.collapse()
            }
            SmartActionType.SHARE_CONTENT -> {
                val shareIntent = if (activity.kind == SmartIntentKind.IMAGE && activity.imageUri != null) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(activity.imageUri))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, action.payload)
                    }
                }
                launchIntent(Intent.createChooser(shareIntent, "Share via Origin Island"))
                activityManager.collapse()
            }
            SmartActionType.PIN_TO_SHELF -> {
                pinCurrentDrop(activity)
            }
        }
    }

    fun reopenPinnedItem(item: PinnedDropItem) {
        val uri = item.imageUri?.let { Uri.parse(it) }
        if (item.kind == SmartIntentKind.IMAGE && uri != null) {
            handleDroppedImage(uri, sourceLabel = "Transfer Shelf", expandImmediately = true)
        } else {
            handleDroppedText(item.payload, sourceLabel = "Transfer Shelf", expandImmediately = true)
        }
    }

    private fun launchIntent(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun resolveUriDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun decodeThumbnail(uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@use null
                if (raw.width > 200 || raw.height > 200) {
                    Bitmap.createScaledBitmap(raw, 160, 160, true)
                } else {
                    raw
                }
            }
        }.getOrNull()
    }
}
