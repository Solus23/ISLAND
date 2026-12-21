package com.example.dynamicisland.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.dynamicisland.domain.model.BuiltInActivityIcon
import com.example.dynamicisland.domain.model.CustomIconAssignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Custom Activity Icons manager (Phase 9).
 *
 * Supports built-in curated icons and validated Photo Picker / document imports downscaled to
 * 96×96 PNG inside app-private storage (`filesDir/custom_icons/`). Uses an in-memory LRU cache
 * and never modifies original OS app icons or requests broad storage permissions.
 */
class CustomActivityIconRepository(
    private val context: Context
) {
    private val iconDir: File by lazy {
        File(context.filesDir, "custom_icons").apply { mkdirs() }
    }
    private val bitmapCache = LruCache<String, ImageBitmap>(32)

    fun loadCachedImage(fileName: String?): ImageBitmap? {
        if (fileName.isNullOrBlank()) return null
        val safeName = File(fileName).name
        bitmapCache.get(safeName)?.let { return it }
        val file = File(iconDir, safeName)
        if (!file.exists()) return null
        val decoded = runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull() ?: return null
        bitmapCache.put(safeName, decoded)
        return decoded
    }

    suspend fun importImageFromUri(targetKey: String, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri).orEmpty()
            if (mime.isNotBlank() && !mime.startsWith("image/")) return@withContext null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sample = 1
            while (maxDim / (sample * 2) >= TARGET_ICON_PX) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return@withContext null

            val scaled = Bitmap.createScaledBitmap(raw, TARGET_ICON_PX, TARGET_ICON_PX, true)
            if (scaled !== raw) raw.recycle()

            val safeKey = targetKey.replace(Regex("[^a-zA-Z0-9_]"), "_").take(48)
            val fileName = "icon_${safeKey}_${System.currentTimeMillis()}.png"
            val outFile = File(iconDir, fileName)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmapCache.put(fileName, scaled.asImageBitmap())
            fileName
        }.getOrNull()
    }

    fun deleteImageFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val safeName = File(fileName).name
        bitmapCache.remove(safeName)
        runCatching { File(iconDir, safeName).delete() }
    }

    companion object {
        const val TARGET_ICON_PX = 96

        fun decodeAssignments(json: String?): Map<String, CustomIconAssignment> {
            if (json.isNullOrBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(json)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = obj.optJSONObject(key) ?: continue
                        val builtIn = item.optString("builtIn").takeIf { it.isNotBlank() }
                        val file = item.optString("file").takeIf { it.isNotBlank() }
                        if (builtIn != null || file != null) {
                            put(key, CustomIconAssignment(key, builtInIconId = builtIn, imageFileName = file))
                        }
                    }
                }
            }.getOrDefault(emptyMap())
        }

        fun encodeAssignments(map: Map<String, CustomIconAssignment>): String {
            val obj = JSONObject()
            map.forEach { (key, a) ->
                if (!a.isEmpty) {
                    obj.put(
                        key,
                        JSONObject().apply {
                            if (!a.builtInIconId.isNullOrBlank()) put("builtIn", a.builtInIconId)
                            if (!a.imageFileName.isNullOrBlank()) put("file", a.imageFileName)
                        }
                    )
                }
            }
            return obj.toString()
        }

        fun resolveForActivity(
            map: Map<String, CustomIconAssignment>,
            packageName: String?,
            activityTypeKey: String
        ): CustomIconAssignment? {
            if (!packageName.isNullOrBlank()) {
                map[packageName]?.let { return it }
            }
            return map["type:$activityTypeKey"]
        }

        fun vectorForBuiltIn(id: String?): ImageVector? = when (BuiltInActivityIcon.fromId(id)) {
            BuiltInActivityIcon.MUSIC -> Icons.Rounded.MusicNote
            BuiltInActivityIcon.CHAT -> Icons.Rounded.ChatBubble
            BuiltInActivityIcon.CALL -> Icons.Rounded.Call
            BuiltInActivityIcon.TIMER -> Icons.Rounded.Timer
            BuiltInActivityIcon.BOLT -> Icons.Rounded.Bolt
            BuiltInActivityIcon.STAR -> Icons.Rounded.Star
            BuiltInActivityIcon.ROCKET -> Icons.Rounded.RocketLaunch
            BuiltInActivityIcon.GAMEPAD -> Icons.Rounded.SportsEsports
            BuiltInActivityIcon.HEART -> Icons.Rounded.Favorite
            BuiltInActivityIcon.HEADPHONES -> Icons.Rounded.Headphones
            BuiltInActivityIcon.NAVIGATION -> Icons.Rounded.Navigation
            BuiltInActivityIcon.SPARKLE -> Icons.Rounded.AutoAwesome
            null -> null
        }
    }
}
