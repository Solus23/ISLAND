package com.example.dynamicisland.utils

import android.graphics.RectF
import com.example.dynamicisland.domain.model.CutoutProtectionMode
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PillAlignment
import kotlin.math.max
import kotlin.math.min

/**
 * Separates the five logical regions of the Dynamic Island overlay so touch interception,
 * gesture handling, and camera cutout avoidance remain decoupled and deterministic.
 */
data class OverlayBoundsSnapshot(
    val visibleIslandBoundsDp: RectF,
    val interactiveTouchBoundsDp: RectF,
    val expandedPanelBoundsDp: RectF,
    val gestureBoundsDp: RectF,
    val cameraExclusionBoundsDp: RectF
) {
    /** Returns true when a touch point (in window dp) falls inside the active interactive bounds. */
    fun shouldInterceptTouch(xDp: Float, yDp: Float, isExpanded: Boolean): Boolean {
        val target = if (isExpanded) expandedPanelBoundsDp else interactiveTouchBoundsDp
        return target.contains(xDp, yDp)
    }

    /** Returns true when the visible pill overlaps the protected camera cutout region. */
    fun overlapsCameraCutout(rectDp: RectF): Boolean {
        if (cameraExclusionBoundsDp.width() <= 0f || cameraExclusionBoundsDp.height() <= 0f) return false
        return RectF.intersects(rectDp, cameraExclusionBoundsDp)
    }
}

object OverlayBoundsManager {

    const val FIXED_EXPANDED_HEIGHT_DP = 192f
    const val MIN_TOUCH_TARGET_DP = 48f

    /**
     * Camera cutout safe zone removed per user request — returns 0f so content, pixel flow,
     * progress rails, and walking characters use the full pill width cleanly.
     */
    fun computeCutoutNoGoWidthDp(
        @Suppress("UNUSED_PARAMETER") prefs: IslandPreferences,
        @Suppress("UNUSED_PARAMETER") detectedCalibration: CutoutCalibration?,
        @Suppress("UNUSED_PARAMETER") isLandscape: Boolean = false
    ): Float = 0f

    /**
     * Camera cutout exclusion disabled so no region of the pill is blocked as a safe zone.
     */
    fun computeCameraExclusionDp(
        @Suppress("UNUSED_PARAMETER") prefs: IslandPreferences,
        @Suppress("UNUSED_PARAMETER") detectedCalibration: CutoutCalibration,
        @Suppress("UNUSED_PARAMETER") screenWidthDp: Float,
        @Suppress("UNUSED_PARAMETER") isLandscape: Boolean
    ): RectF = RectF(0f, 0f, 0f, 0f)

    /**
     * Computes all five logical overlay regions for the current screen state.
     */
    fun computeBounds(
        prefs: IslandPreferences,
        detectedCalibration: CutoutCalibration,
        screenWidthDp: Float,
        isLandscape: Boolean,
        hasSidePill: Boolean,
        sidePillCount: Int
    ): OverlayBoundsSnapshot {
        val compactW = prefs.compactWidthDp.coerceIn(88f, 260f)
        val compactH = prefs.compactHeightDp.coerceIn(28f, 52f)
        val topY = prefs.topMarginDp.coerceIn(0f, 48f)

        val baseLeft = when (prefs.pillAlignment) {
            PillAlignment.START -> (8f + prefs.horizontalOffsetDp).coerceIn(0f, max(0f, screenWidthDp - compactW))
            PillAlignment.END -> (screenWidthDp - 8f - compactW - prefs.horizontalOffsetDp).coerceIn(0f, max(0f, screenWidthDp - compactW))
            PillAlignment.CENTER -> ((screenWidthDp - compactW) / 2f + prefs.horizontalOffsetDp).coerceIn(0f, max(0f, screenWidthDp - compactW))
        }
        val visible = RectF(baseLeft, topY, baseLeft + compactW, topY + compactH)

        val extraSideDp = if (hasSidePill) sidePillCount.coerceIn(1, 2) * 34f else 0f
        val touchPadY = max(0f, (MIN_TOUCH_TARGET_DP - compactH) / 2f)
        val touch = RectF(
            max(0f, visible.left - if (prefs.pillAlignment == PillAlignment.END) extraSideDp else 6f),
            max(0f, visible.top - touchPadY),
            min(screenWidthDp, visible.right + if (prefs.pillAlignment == PillAlignment.END) 6f else extraSideDp),
            visible.bottom + touchPadY
        )

        val expandedW = (screenWidthDp * (prefs.expandedWidthPercent.coerceIn(70f, 98f) / 100f))
            .coerceIn(220f, min(screenWidthDp - 16f, 460f))
        val expandedLeft = ((screenWidthDp - expandedW) / 2f).coerceAtLeast(8f)
        val expandedTop = topY + prefs.expandedTopOffsetDp.coerceIn(0f, 36f)
        val expanded = RectF(
            expandedLeft,
            expandedTop,
            expandedLeft + expandedW,
            expandedTop + FIXED_EXPANDED_HEIGHT_DP
        )

        // Gesture box adds gentle margin strictly around visible pill without intercepting distant screen taps.
        val gesture = RectF(
            max(0f, touch.left - 8f),
            max(0f, touch.top - 4f),
            min(screenWidthDp, touch.right + 8f),
            touch.bottom + 8f
        )

        val cameraExcl = computeCameraExclusionDp(
            prefs = prefs,
            detectedCalibration = detectedCalibration,
            screenWidthDp = screenWidthDp,
            isLandscape = isLandscape
        )

        return OverlayBoundsSnapshot(
            visibleIslandBoundsDp = visible,
            interactiveTouchBoundsDp = touch,
            expandedPanelBoundsDp = expanded,
            gestureBoundsDp = gesture,
            cameraExclusionBoundsDp = cameraExcl
        )
    }

    /** Computes tight expanded overlay window height so space far below the card never blocks touches. */
    fun computeTightExpandedWindowHeightDp(prefs: IslandPreferences): Float {
        val topPad = prefs.topMarginDp.coerceIn(0f, 48f) + prefs.expandedTopOffsetDp.coerceIn(0f, 36f)
        return (topPad + FIXED_EXPANDED_HEIGHT_DP + 48f).coerceIn(228f, 316f)
    }
}
