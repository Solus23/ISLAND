package com.example.dynamicisland.engine

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin transition math for OG Island's four compact-to-expanded pill transition features:
 * - 323: Progressive Typography Reveal
 * - 326: Text Reflow Transition
 * - 341: Finger-Tracking Expansion
 * - 352: Single Surface Rendering
 *
 * Kept free of Android/Compose dependencies for deterministic, allocation-free evaluation
 * on 60/90Hz frames and fast local JVM unit testing.
 */
object TransitionMath {

    /** Reveal transform for a staggered typography slot synchronized to expansion progress (0..1). */
    data class RevealState(
        val alpha: Float,
        val offsetYDp: Float,
        val scale: Float
    )

    /** Interpolated reflow metrics for shared text/header transitioning between compact and expanded anchors. */
    data class ReflowState(
        val t: Float,
        val fontScale: Float,
        val widthFraction: Float,
        val alignmentFraction: Float,
        val offsetXFraction: Float,
        val offsetYFraction: Float,
        val maxLines: Int,
        val letterSpacingSp: Float,
        val lineSpacingMultiplier: Float
    )

    /** Continuous geometry metrics for single-surface compact-to-expanded rendering. */
    data class SingleSurfaceMetrics(
        val widthDp: Float,
        val heightDp: Float,
        val cornerRadiusDp: Float,
        val elevationDp: Float,
        val borderBlendFraction: Float,
        val contentClipFraction: Float,
        val compactLayerAlpha: Float,
        val compactLayerScale: Float,
        val expandedLayerAlpha: Float
    )

    /** Shape reaches 100% at 1.0f; content starts appearing at 0.75f and settles at 1.25f. */
    const val CONTENT_REVEAL_START = 0.75f
    const val FULL_TIMELINE_MAX = 1.25f

    /** Staggered slot windows (0.75f..1.25f timeline) for progressive typography & controls reveal. */
    enum class RevealSlot(
        val baseStart: Float,
        val baseEnd: Float,
        val maxOffsetYDp: Float,
        val initialScale: Float
    ) {
        HEADER(baseStart = 0.75f, baseEnd = 1.05f, maxOffsetYDp = 6f, initialScale = 0.96f),
        TITLE(baseStart = 0.80f, baseEnd = 1.10f, maxOffsetYDp = 9f, initialScale = 0.94f),
        SUBTITLE(baseStart = 0.86f, baseEnd = 1.15f, maxOffsetYDp = 11f, initialScale = 0.94f),
        BODY(baseStart = 0.90f, baseEnd = 1.20f, maxOffsetYDp = 13f, initialScale = 0.95f),
        CONTROLS(baseStart = 0.95f, baseEnd = 1.25f, maxOffsetYDp = 14f, initialScale = 0.93f)
    }

    /** Fast cubic ease-out matching modern OLED sheet deceleration. */
    fun easeOutCubic(raw: Float): Float {
        val t = raw.coerceIn(0f, 1f)
        return 1f - (1f - t).pow(3)
    }

    /** Smooth symmetric ease-in-out for continuous reflow interpolation. */
    fun easeInOutCubic(raw: Float): Float {
        val t = raw.coerceIn(0f, 1f)
        return if (t < 0.5f) {
            4f * t * t * t
        } else {
            1f - ((-2f * t + 2f).pow(3) / 2f)
        }
    }

    fun lerp(start: Float, end: Float, fraction: Float): Float {
        val t = fraction.coerceIn(0f, 1f)
        return start + (end - start) * t
    }

    /** Scales a base duration (ms) by speed multiplier and reduced-motion preference. */
    fun effectiveDurationMs(
        baseDurationMs: Int,
        speedMultiplier: Float,
        reducedMotion: Boolean
    ): Int {
        val clampedBase = baseDurationMs.coerceIn(100, 600)
        if (reducedMotion) {
            return (clampedBase * 0.45f).roundToInt().coerceIn(80, 140)
        }
        val clampedSpeed = speedMultiplier.coerceIn(0.5f, 2.0f)
        return (clampedBase / clampedSpeed).roundToInt().coerceIn(90, 900)
    }

    /**
     * 323 — Progressive Typography Reveal.
     * Computes opacity, vertical translation (dp), and scale for a given slot at [progress].
     * Smoothly reverses when collapsing back toward 0f.
     */
    fun computeRevealState(
        progress: Float,
        slotStart: Float,
        slotEnd: Float,
        delayBias: Float = 0.14f,
        speedMultiplier: Float = 1.0f,
        durationMs: Int = 260,
        reducedMotion: Boolean = false,
        enabled: Boolean = true,
        maxOffsetYDp: Float = 10f,
        initialScale: Float = 0.94f
    ): RevealState {
        if (!enabled) {
            return RevealState(alpha = 1f, offsetYDp = 0f, scale = 1f)
        }
        val p = progress.coerceIn(0f, FULL_TIMELINE_MAX)
        // Strict 75% rule: keep every element hidden until the pill reaches 75% expansion shape.
        if (p <= CONTENT_REVEAL_START) {
            return RevealState(
                alpha = 0f,
                offsetYDp = if (reducedMotion) 0f else maxOffsetYDp,
                scale = if (reducedMotion) 1f else initialScale
            )
        }
        if (p >= FULL_TIMELINE_MAX - 0.001f) {
            return RevealState(alpha = 1f, offsetYDp = 0f, scale = 1f)
        }

        // Shift window start by delayBias while keeping strictly inside [0.75f, 1.25f].
        val speedFactor = speedMultiplier.coerceIn(0.5f, 2.0f)
        val durationStretch = (durationMs.coerceIn(100, 600) / 260f).coerceIn(0.65f, 1.5f)
        val baseWidth = (slotEnd - slotStart).coerceAtLeast(0.14f)
        val adjustedWidth = ((baseWidth * durationStretch) / speedFactor).coerceIn(0.12f, 0.42f)
        val shiftedStart = (slotStart + (delayBias.coerceIn(0f, 0.45f) - 0.14f) * 0.25f)
            .coerceIn(CONTENT_REVEAL_START, FULL_TIMELINE_MAX - 0.10f)
        val adjustedEnd = (shiftedStart + adjustedWidth).coerceIn(shiftedStart + 0.08f, FULL_TIMELINE_MAX)

        val localLinear = ((p - shiftedStart) / (adjustedEnd - shiftedStart)).coerceIn(0f, 1f)
        val eased = easeOutCubic(localLinear)

        return if (reducedMotion) {
            RevealState(alpha = eased, offsetYDp = 0f, scale = 1f)
        } else {
            RevealState(
                alpha = eased,
                offsetYDp = (1f - eased) * maxOffsetYDp,
                scale = lerp(initialScale, 1f, eased)
            )
        }
    }

    /** Convenience overload using a predefined [RevealSlot]. */
    fun computeSlotReveal(
        progress: Float,
        slot: RevealSlot,
        delayBias: Float = 0.14f,
        speedMultiplier: Float = 1.0f,
        durationMs: Int = 260,
        reducedMotion: Boolean = false,
        enabled: Boolean = true
    ): RevealState = computeRevealState(
        progress = progress,
        slotStart = slot.baseStart,
        slotEnd = slot.baseEnd,
        delayBias = delayBias,
        speedMultiplier = speedMultiplier,
        durationMs = durationMs,
        reducedMotion = reducedMotion,
        enabled = enabled,
        maxOffsetYDp = slot.maxOffsetYDp,
        initialScale = slot.initialScale
    )

    /**
     * 326 — Text Reflow Transition.
     * Interpolates alignment, width, line clamping, typography scale, and spacing smoothly
     * between compact (0f) and expanded (1f) layouts, supporting reverse reflow when collapsing.
     */
    fun computeReflowState(
        progress: Float,
        speedMultiplier: Float = 1.0f,
        durationMs: Int = 280,
        reducedMotion: Boolean = false,
        enabled: Boolean = true
    ): ReflowState {
        val p = progress.coerceIn(0f, 1f)
        if (!enabled) {
            val snapped = if (p >= 0.5f) 1f else 0f
            return ReflowState(
                t = snapped,
                fontScale = lerp(0.84f, 1f, snapped),
                widthFraction = lerp(0.55f, 1f, snapped),
                alignmentFraction = lerp(0.5f, 0f, snapped),
                offsetXFraction = 0f,
                offsetYFraction = 0f,
                maxLines = if (snapped >= 0.5f) 2 else 1,
                letterSpacingSp = 0f,
                lineSpacingMultiplier = 1.15f
            )
        }

        val speedFactor = speedMultiplier.coerceIn(0.5f, 2.0f)
        val durationStretch = (durationMs.coerceIn(100, 600) / 280f).coerceIn(0.65f, 1.5f)
        val normalized = (p * (speedFactor / durationStretch).coerceIn(0.75f, 1.45f)).coerceIn(0f, 1f)
        val eased = if (reducedMotion) p else easeInOutCubic(normalized)

        return ReflowState(
            t = eased,
            fontScale = lerp(0.82f, 1.0f, eased),
            widthFraction = lerp(0.54f, 1.0f, eased),
            alignmentFraction = lerp(0.5f, 0.0f, eased),
            offsetXFraction = lerp(0.06f, 0.0f, eased),
            offsetYFraction = lerp(-0.18f, 0.0f, eased),
            maxLines = if (eased >= 0.48f) 2 else 1,
            letterSpacingSp = lerp(-0.15f, 0.0f, eased),
            lineSpacingMultiplier = lerp(1.04f, 1.22f, eased)
        )
    }

    /**
     * 341 — Finger-Tracking Expansion.
     * Maps cumulative vertical finger drag delta to a continuous expansion progress (0f..1f).
     * Dragging downward expands; dragging upward collapses; reversing mid-drag works continuously.
     */
    fun computeDragProgress(
        startProgress: Float,
        cumulativeDragYPx: Float,
        maxDragDistancePx: Float,
        sensitivity: Float = 1.0f
    ): Float {
        val safeRange = maxDragDistancePx.coerceAtLeast(32f)
        val safeSensitivity = sensitivity.coerceIn(0.5f, 2.0f)
        val delta = (cumulativeDragYPx * safeSensitivity) / safeRange
        return (startProgress.coerceIn(0f, 1f) + delta).coerceIn(0f, 1f)
    }

    /**
     * Resolves whether a released finger-tracking gesture should settle expanded (`true`)
     * or collapsed (`false`), combining velocity fling intent and the configured snap point.
     */
    fun resolveSnapTarget(
        progress: Float,
        velocityYPxPerSec: Float,
        snapPoint: Float = 0.42f,
        velocityThresholdPxPerSec: Float = 620f
    ): Boolean {
        val p = progress.coerceIn(0f, 1f)
        val threshold = snapPoint.coerceIn(0.2f, 0.8f)
        val strongFling = velocityThresholdPxPerSec.coerceAtLeast(180f)
        return when {
            velocityYPxPerSec > strongFling && p > 0.08f -> true
            velocityYPxPerSec < -strongFling && p < 0.92f -> false
            else -> p >= threshold
        }
    }

    /**
     * 352 — Single Surface Rendering.
     * Derives EVERY continuous visual property of the pill from the single [progress] scalar
     * so width, height, corner radius, border blend, shadow elevation, and layer visibility stay
     * locked together frame-for-frame with zero seams or dual-surface flashes.
     */
    fun computeSingleSurfaceMetrics(
        progress: Float,
        compactWidthDp: Float,
        compactHeightDp: Float,
        compactCornerRadiusDp: Float,
        expandedWidthDp: Float,
        expandedHeightDp: Float,
        expandedCornerRadiusDp: Float,
        compactElevationDp: Float = 6f,
        expandedElevationDp: Float = 14f,
        reducedMotion: Boolean = false
    ): SingleSurfaceMetrics {
        val timelineRaw = progress.coerceIn(0f, FULL_TIMELINE_MAX)
        val raw = timelineRaw.coerceIn(0f, 1f)
        val eased = if (reducedMotion) raw else easeOutCubic(raw)

        val safeCompactW = compactWidthDp.coerceAtLeast(48f)
        val safeExpandedW = expandedWidthDp.coerceAtLeast(safeCompactW)
        val safeCompactH = compactHeightDp.coerceAtLeast(28f)
        val safeExpandedH = expandedHeightDp.coerceAtLeast(safeCompactH)

        // Compact content glides out cleanly between 0.0..0.38 so it never collides with expanded content.
        val compactAlpha = (1f - (raw / 0.36f)).coerceIn(0f, 1f)
        val compactScale = if (reducedMotion) 1f else lerp(1f, 0.92f, (raw / 0.42f).coerceIn(0f, 1f))
        // Strict 75% -> 100%+25% rule: expanded content stays invisible until shape reaches 75%,
        // then smoothly fades to 100% over the extra 25% post-shape window (0.75..1.25).
        val expandedAlpha = ((timelineRaw - CONTENT_REVEAL_START) / (FULL_TIMELINE_MAX - CONTENT_REVEAL_START)).coerceIn(0f, 1f)

        return SingleSurfaceMetrics(
            widthDp = lerp(safeCompactW, safeExpandedW, eased),
            heightDp = lerp(safeCompactH, safeExpandedH, eased),
            cornerRadiusDp = lerp(compactCornerRadiusDp.coerceAtLeast(10f), expandedCornerRadiusDp.coerceAtLeast(10f), eased),
            elevationDp = lerp(compactElevationDp, expandedElevationDp, eased),
            borderBlendFraction = eased,
            contentClipFraction = eased,
            compactLayerAlpha = compactAlpha,
            compactLayerScale = compactScale,
            expandedLayerAlpha = expandedAlpha
        )
    }

    /**
     * Resolves an intuitive vertical gesture conflict check: returns `true` when the gesture
     * is dominantly vertical and should drive Finger-Tracking Expansion rather than horizontal
     * activity switching.
     */
    fun isVerticalExpansionGesture(dragX: Float, dragY: Float, touchSlopPx: Float = 12f): Boolean {
        val absX = kotlin.math.abs(dragX)
        val absY = kotlin.math.abs(dragY)
        if (absY < touchSlopPx) return false
        return absY > absX * 1.15f
    }
}
