package com.example.dynamicisland.utils

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.DisplayCutout
import android.view.WindowManager
import kotlin.math.roundToInt

data class CutoutCalibration(
    val topMarginDp: Float,
    val horizontalOffsetDp: Float,
    val compactWidthDp: Float,
    val compactHeightDp: Float,
    val hasCutout: Boolean,
    val summary: String,
    val cutoutWidthDp: Float = 0f,
    val cutoutHeightDp: Float = 0f
)

object CutoutHelper {

    /**
     * Samsung Galaxy A14 5G (SM-A146B/U) Infinity-V LCD cutout profile:
     * 1080×2408 (~400 ppi, 90Hz). The centered V-notch sits ~36dp tall inside the status bar.
     */
    fun galaxyA145gPreset(): CutoutCalibration = CutoutCalibration(
        topMarginDp = 4f,
        horizontalOffsetDp = 0f,
        compactWidthDp = 152f,
        compactHeightDp = 38f,
        hasCutout = true,
        summary = "Galaxy A14 5G Infinity-V (1080×2408 • 90Hz • centered 38dp notch)",
        cutoutWidthDp = 46f,
        cutoutHeightDp = 36f
    )

    fun centerPunchHolePreset(): CutoutCalibration = CutoutCalibration(
        topMarginDp = 10f,
        horizontalOffsetDp = 0f,
        compactWidthDp = 140f,
        compactHeightDp = 36f,
        hasCutout = true,
        summary = "Centered punch-hole • 140×36 dp",
        cutoutWidthDp = 30f,
        cutoutHeightDp = 28f
    )

    fun clampHorizontalOffsetDp(offsetDp: Float): Float = offsetDp.coerceIn(-80f, 80f)

    fun clampTopMarginDp(topMarginDp: Float): Float = topMarginDp.coerceIn(0f, 48f)

    fun detectCalibration(
        context: Context,
        fallbackCutout: DisplayCutout? = null
    ): CutoutCalibration {
        val metrics = context.resources.displayMetrics
        val density = metrics.density.coerceAtLeast(0.75f)
        val screenWidthPx = readScreenWidthPx(context, metrics.widthPixels)
        val cutout = fallbackCutout ?: readWindowCutout(context)

        val topRect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && cutout != null) {
            selectTopCutoutRect(cutout.boundingRects, screenWidthPx)
        } else {
            null
        }

        return computeCalibration(
            cutoutRect = topRect,
            screenWidthPx = screenWidthPx,
            density = density
        )
    }

    fun selectTopCutoutRect(rects: List<Rect>, screenWidthPx: Int): Rect? {
        if (rects.isEmpty()) return null
        return rects
            .filter { it.width() > 0 && it.height() > 0 && it.top <= 160 }
            .minByOrNull { kotlin.math.abs(it.centerX() - screenWidthPx / 2) }
    }

    fun computeCalibration(
        cutoutRect: Rect?,
        screenWidthPx: Int,
        density: Float
    ): CutoutCalibration {
        if (cutoutRect == null || cutoutRect.width() <= 0 || cutoutRect.height() <= 0 || screenWidthPx <= 0) {
            return CutoutCalibration(
                topMarginDp = 8f,
                horizontalOffsetDp = 0f,
                compactWidthDp = 136f,
                compactHeightDp = 36f,
                hasCutout = false,
                summary = "No top cutout detected • Centered",
                cutoutWidthDp = 0f,
                cutoutHeightDp = 0f
            )
        }

        val cutoutWidthDp = cutoutRect.width() / density
        val cutoutHeightDp = cutoutRect.height() / density
        val cutoutTopDp = cutoutRect.top / density
        val cutoutCenterX = cutoutRect.exactCenterX()
        val screenCenterX = screenWidthPx / 2f

        val heightDp = (cutoutHeightDp + 6f).coerceIn(32f, 46f).roundToInt().toFloat()
        val verticalPad = ((heightDp - cutoutHeightDp) / 2f).coerceAtLeast(0f)
        val topMarginDp = (cutoutTopDp - verticalPad).coerceIn(0f, 48f).roundToInt().toFloat()

        // Compact pill surrounds the physical camera cutout with sleek left/right wings
        val widthDp = (cutoutWidthDp + 96f).coerceIn(132f, 184f).roundToInt().toFloat()

        val rawOffsetDp = (cutoutCenterX - screenCenterX) / density
        val offsetDp = rawOffsetDp.coerceIn(-80f, 80f).roundToInt().toFloat()

        val positionLabel = when {
            offsetDp < -18f -> "Left"
            offsetDp > 18f -> "Right"
            else -> "Center"
        }

        return CutoutCalibration(
            topMarginDp = topMarginDp,
            horizontalOffsetDp = offsetDp,
            compactWidthDp = widthDp,
            compactHeightDp = heightDp,
            hasCutout = true,
            summary = "$positionLabel punch-hole (${cutoutWidthDp.roundToInt()}×${cutoutHeightDp.roundToInt()} dp)",
            cutoutWidthDp = cutoutWidthDp.coerceIn(18f, 120f),
            cutoutHeightDp = cutoutHeightDp.coerceIn(18f, 64f)
        )
    }

    private fun readScreenWidthPx(context: Context, fallback: Int): Int {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return fallback
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wm.currentWindowMetrics.bounds.width() }.getOrDefault(fallback)
        } else {
            fallback
        }
    }

    private fun readWindowCutout(context: Context): DisplayCutout? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
        return runCatching {
            wm.currentWindowMetrics.windowInsets.displayCutout
        }.getOrNull()
    }
}
