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
     * Resolves the horizontal camera cutout no-go zone width (in dp, including padding)
     * that must stay pure black with zero text, icons, animations, or LED dots.
     */
    fun computeCutoutNoGoWidthDp(
        prefs: IslandPreferences,
        detectedCalibration: CutoutCalibration?,
        isLandscape: Boolean = false
    ): Float {
        if (isLandscape) return 0f
        val pad = prefs.cutoutManualPaddingDp.coerceIn(0f, 16f)
        val profileFallbackW = when (prefs.cutoutProfile) {
            com.example.dynamicisland.domain.model.CutoutProfile.GALAXY_A14_5G -> 46f
            com.example.dynamicisland.domain.model.CutoutProfile.CENTER_PUNCH_HOLE -> 32f
            else -> 0f
        }
        val detectedW = if (detectedCalibration?.hasCutout == true) {
            if (detectedCalibration.cutoutWidthDp > 0f) {
                detectedCalibration.cutoutWidthDp
            } else {
                (detectedCalibration.compactWidthDp - 96f).coerceAtLeast(28f)
            }
        } else {
            0f
        }
        val autoW = max(detectedW, profileFallbackW)
        val manualW = prefs.cutoutManualWidthDp.coerceIn(0f, 160f)
        val baseW = when (prefs.cutoutProtectionMode) {
            CutoutProtectionMode.AUTO -> autoW
            CutoutProtectionMode.MANUAL -> manualW
            CutoutProtectionMode.HYBRID -> max(autoW, manualW)
        }
        return if (baseW > 0f) (baseW + pad * 2f).coerceIn(28f, 140f) else 0f
    }

    /**
     * Computes a camera cutout exclusion rectangle in screen dp for AUTO, MANUAL, or HYBRID mode.
     * Ensures no content, icons, particles, or alerts are pushed into the protected cutout area.
     */
    fun computeCameraExclusionDp(
        prefs: IslandPreferences,
        detectedCalibration: CutoutCalibration,
        screenWidthDp: Float,
        isLandscape: Boolean
    ): RectF {
        val pad = prefs.cutoutManualPaddingDp.coerceIn(0f, 16f)
        val autoW = if (detectedCalibration.hasCutout) {
            if (detectedCalibration.cutoutWidthDp > 0f) {
                detectedCalibration.cutoutWidthDp
            } else {
                (detectedCalibration.compactWidthDp - 36f).coerceAtLeast(24f)
            }
        } else 0f
        val autoH = if (detectedCalibration.hasCutout) {
            if (detectedCalibration.cutoutHeightDp > 0f) {
                detectedCalibration.cutoutHeightDp
            } else {
                detectedCalibration.compactHeightDp.coerceAtLeast(20f)
            }
        } else 0f
        val autoTop = detectedCalibration.topMarginDp.coerceAtLeast(0f)
        val autoOffset = detectedCalibration.horizontalOffsetDp

        val width = when (prefs.cutoutProtectionMode) {
            CutoutProtectionMode.AUTO -> autoW
            CutoutProtectionMode.MANUAL -> prefs.cutoutManualWidthDp.coerceIn(0f, 160f)
            CutoutProtectionMode.HYBRID -> max(autoW, prefs.cutoutManualWidthDp.coerceIn(0f, 160f))
        }
        val height = when (prefs.cutoutProtectionMode) {
            CutoutProtectionMode.AUTO -> autoH
            CutoutProtectionMode.MANUAL -> prefs.cutoutManualHeightDp.coerceIn(0f, 72f)
            CutoutProtectionMode.HYBRID -> max(autoH, prefs.cutoutManualHeightDp.coerceIn(0f, 72f))
        }
        if (width <= 0f || height <= 0f || isLandscape) {
            return RectF(0f, 0f, 0f, 0f)
        }
        val centerX = (screenWidthDp / 2f) + autoOffset + when (prefs.cutoutProtectionMode) {
            CutoutProtectionMode.AUTO -> 0f
            CutoutProtectionMode.MANUAL, CutoutProtectionMode.HYBRID -> prefs.horizontalOffsetDp * 0.25f
        }
        val left = (centerX - width / 2f - pad).coerceAtLeast(0f)
        val right = (centerX + width / 2f + pad).coerceAtMost(screenWidthDp)
        val top = max(0f, autoTop - pad * 0.5f)
        val bottom = top + height + pad
        return RectF(left, top, right, bottom)
    }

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
        val expandedTop = topY + prefs.expandedTopOffsetDp.coerceIn(0f, 24f)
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
        val topPad = prefs.topMarginDp.coerceIn(0f, 48f) + prefs.expandedTopOffsetDp.coerceIn(0f, 24f)
        return (topPad + FIXED_EXPANDED_HEIGHT_DP + 28f).coerceIn(210f, 286f)
    }
}
