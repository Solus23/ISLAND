package com.example.dynamicisland.engine

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

enum class GestureReleaseAction {
    NONE,
    COLLAPSE_OR_DISMISS,
    SWITCH_NEXT,
    SWITCH_PREV
}

object AnimationEngine {

    /** Overlapping morph timing constants tuned for 60 FPS / 90Hz OLED fluidity. */
    const val ANTICIPATION_MS = 60
    const val MAIN_EXPAND_MS = 190
    const val CONTENT_TRANSITION_MS = 150
    const val FINAL_SETTLE_MS = 95

    private val IosSmoothEasing: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    private val CrispSettleEasing: Easing = CubicBezierEasing(0.18f, 0.90f, 0.32f, 1.0f)
    private val TopCenterOrigin = TransformOrigin(0.5f, 0.0f)

    fun <T> iosSpring(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        baseStiffness: Float = 360f
    ) = if (reducedMotion) {
        tween<T>(durationMillis = 120, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        spring<T>(
            dampingRatio = dampingRatio.coerceIn(0.55f, Spring.DampingRatioNoBouncy),
            stiffness = baseStiffness * clampedSpeed
        )
    }

    fun dpMorphSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        baseStiffness: Float = 360f,
        isExpanding: Boolean = true
    ) = if (reducedMotion) {
        tween<Dp>(durationMillis = 120, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        if (dampingRatio >= 0.99f) {
            val baseMs = if (isExpanding) (MAIN_EXPAND_MS + 110) else (MAIN_EXPAND_MS + 65)
            tween<Dp>(
                durationMillis = (baseMs / clampedSpeed).toInt().coerceAtLeast(160),
                easing = IosSmoothEasing
            )
        } else {
            iosSpring<Dp>(
                reducedMotion = false,
                speedMultiplier = clampedSpeed,
                dampingRatio = dampingRatio,
                baseStiffness = baseStiffness
            )
        }
    }

    /**
     * Center-anchored overlapping size morph:
     * - Expanding: silky iOS cubic deceleration outward from top center with zero overshoot.
     * - Collapsing: smooth crisp contraction straight back to compact center pill.
     */
    fun intSizeMorphSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        isExpanding: Boolean = true,
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        baseStiffness: Float = 360f
    ) = if (reducedMotion) {
        tween<IntSize>(durationMillis = 120, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        val noBounce = dampingRatio >= 0.99f
        if (noBounce) {
            val baseMs = if (isExpanding) (MAIN_EXPAND_MS + 110) else (MAIN_EXPAND_MS + 65)
            tween<IntSize>(
                durationMillis = (baseMs / clampedSpeed).toInt().coerceAtLeast(160),
                easing = IosSmoothEasing
            )
        } else if (isExpanding) {
            spring<IntSize>(
                dampingRatio = dampingRatio.coerceIn(0.55f, 1.0f),
                stiffness = baseStiffness * clampedSpeed
            )
        } else {
            spring<IntSize>(
                dampingRatio = (dampingRatio + 0.06f).coerceIn(0.65f, 1.0f),
                stiffness = (baseStiffness + 50f) * clampedSpeed
            )
        }
    }

    /** Crisp smooth icon/label morph for play/pause, mute, speaker, favorite, and copy toggles. */
    fun iosIconSwapTransform(reducedMotion: Boolean = false): ContentTransform = if (reducedMotion) {
        fadeIn(tween(80)) togetherWith fadeOut(tween(60))
    } else {
        (fadeIn(tween(150, easing = IosSmoothEasing)) +
            scaleIn(initialScale = 0.78f, animationSpec = tween(170, easing = IosSmoothEasing))) togetherWith
            (fadeOut(tween(100, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.80f, animationSpec = tween(100, easing = FastOutSlowInEasing)))
    }

    /** Critically damped button press feedback with silky iOS release. */
    fun iosPressScaleSpec(reducedMotion: Boolean = false) = if (reducedMotion) {
        tween<Float>(durationMillis = 60)
    } else {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 560f)
    }

    fun accentColorSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Color>(durationMillis = 90)
    } else {
        val duration = (CONTENT_TRANSITION_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        tween<Color>(durationMillis = duration, easing = CrispSettleEasing)
    }

    fun floatProgressSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Float>(durationMillis = 100)
    } else {
        val duration = ((MAIN_EXPAND_MS + 60) / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        tween<Float>(durationMillis = duration, easing = IosSmoothEasing)
    }

    /**
     * Discrete charging pulse scale spec (runs only once per plug-in event, never loops while idle).
     */
    fun chargingPulseSpec(reducedMotion: Boolean) = if (reducedMotion) {
        tween<Float>(durationMillis = 80)
    } else {
        keyframes<Float> {
            durationMillis = 360
            1.0f at 0 using CrispSettleEasing
            1.045f at 130 using IosSmoothEasing
            0.99f at 245 using FastOutSlowInEasing
            1.0f at 360 using CrispSettleEasing
        }
    }

    /**
     * Notification arrival horizontal stretch impulse (50-80ms anticipation + crisp settle).
     */
    fun notificationStretchSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Float>(durationMillis = 80)
    } else {
        val scale = 1f / speedMultiplier.coerceIn(0.6f, 1.8f)
        val peakMs = (ANTICIPATION_MS * scale).toInt().coerceAtLeast(40)
        val settleMs = ((ANTICIPATION_MS + MAIN_EXPAND_MS + FINAL_SETTLE_MS) * scale).toInt().coerceAtLeast(180)
        keyframes<Float> {
            durationMillis = settleMs
            1.0f at 0
            1.055f at peakMs using IosSmoothEasing
            0.992f at (settleMs * 0.68f).toInt() using FastOutSlowInEasing
            1.0f at settleMs using CrispSettleEasing
        }
    }

    /**
     * Synchronized top-center continuous morph for expand/collapse:
     * - Expand: slight anticipation -> width/height container morph -> staggered content fade & scale in.
     * - Collapse: controls fade out swiftly FIRST -> height/width contract back to compact center pill.
     */
    fun expandCollapseTransform(
        isExpanding: Boolean,
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        baseStiffness: Float = 360f
    ): ContentTransform {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        val sizeSpec = intSizeMorphSpec(reducedMotion, clampedSpeed, isExpanding, dampingRatio, baseStiffness)
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = fadeIn(tween(110)),
                initialContentExit = fadeOut(tween(80)),
                sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
            )
        }

        val enterDuration = ((if (isExpanding) MAIN_EXPAND_MS + 60 else CONTENT_TRANSITION_MS) / clampedSpeed).toInt()
        val exitDuration = ((if (isExpanding) 55 else 45) / clampedSpeed).toInt().coerceAtLeast(30)
        val enterDelay = ((if (isExpanding) 35 else 60) / clampedSpeed).toInt()

        // Pure opacity cross-fade for content (zero scale/slide/bounce while the pill container morphs smoothly).
        val enter = fadeIn(
            animationSpec = tween(durationMillis = enterDuration, delayMillis = enterDelay, easing = IosSmoothEasing)
        )
        val exit = fadeOut(
            animationSpec = tween(durationMillis = exitDuration, easing = FastOutSlowInEasing)
        )

        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
        )
    }

    /**
     * Smoothly resolves a gesture drag release using both displacement threshold and fling velocity.
     */
    fun resolveGestureRelease(
        dragX: Float,
        dragY: Float,
        velocityX: Float,
        velocityY: Float,
        distanceThresholdPx: Float,
        velocityThresholdPxPerSec: Float = 650f,
        allowHorizontal: Boolean,
        allowSwipeUp: Boolean
    ): GestureReleaseAction {
        if (allowSwipeUp && (dragY < -distanceThresholdPx || (dragY < -distanceThresholdPx * 0.45f && velocityY < -velocityThresholdPxPerSec))) {
            return GestureReleaseAction.COLLAPSE_OR_DISMISS
        }
        if (allowHorizontal) {
            val strongHorizontal = abs(dragX) > distanceThresholdPx ||
                (abs(dragX) > distanceThresholdPx * 0.45f && abs(velocityX) > velocityThresholdPxPerSec)
            if (strongHorizontal) {
                return if (dragX < 0f || velocityX < -velocityThresholdPxPerSec) {
                    GestureReleaseAction.SWITCH_NEXT
                } else {
                    GestureReleaseAction.SWITCH_PREV
                }
            }
        }
        return GestureReleaseAction.NONE
    }

    fun stackedPeekEnter(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): EnterTransition {
        if (reducedMotion) return fadeIn(tween(100))
        val clamped = speedMultiplier.coerceIn(0.6f, 1.8f)
        val duration = (MAIN_EXPAND_MS / clamped).toInt()
        val delay = (ANTICIPATION_MS / clamped).toInt()
        return fadeIn(tween(duration, delayMillis = delay, easing = CrispSettleEasing)) +
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(duration, delayMillis = delay, easing = IosSmoothEasing)
            )
    }

    fun stackedPeekExit(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ExitTransition {
        if (reducedMotion) return fadeOut(tween(80))
        val duration = (FINAL_SETTLE_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return fadeOut(tween(duration)) +
            shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(duration, easing = FastOutSlowInEasing)
            )
    }

    fun notificationEntrance(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): EnterTransition {
        val duration = if (reducedMotion) 100 else (MAIN_EXPAND_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return if (reducedMotion) {
            fadeIn(tween(duration))
        } else {
            fadeIn(tween(duration)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(duration, easing = IosSmoothEasing)) +
                slideInVertically(initialOffsetY = { -it / 5 }, animationSpec = tween(duration, easing = IosSmoothEasing))
        }
    }

    fun notificationExit(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ExitTransition {
        val duration = if (reducedMotion) 80 else (CONTENT_TRANSITION_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return if (reducedMotion) {
            fadeOut(tween(duration))
        } else {
            fadeOut(tween(duration)) +
                scaleOut(targetScale = 0.94f, animationSpec = tween(duration, easing = IosSmoothEasing)) +
                slideOutVertically(targetOffsetY = { -it / 5 }, animationSpec = tween(duration, easing = IosSmoothEasing))
        }
    }

    fun activitySwitchTransform(
        direction: Int,
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ContentTransform {
        val sizeSpec = intSizeMorphSpec(reducedMotion, speedMultiplier, isExpanding = true)
        val duration = if (reducedMotion) 100 else (CONTENT_TRANSITION_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = fadeIn(tween(duration)),
                initialContentExit = fadeOut(tween(duration)),
                sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
            )
        }
        val sign = if (direction >= 0) 1 else -1
        val slideSpec = tween<IntOffset>(durationMillis = duration, easing = CrispSettleEasing)
        return ContentTransform(
            targetContentEnter = slideInHorizontally(animationSpec = slideSpec) { width -> sign * (width / 4) } +
                fadeIn(tween(duration)),
            initialContentExit = slideOutHorizontally(animationSpec = slideSpec) { width -> -sign * (width / 4) } +
                fadeOut(tween((duration * 0.6f).toInt().coerceAtLeast(50))),
            sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
        )
    }

    fun artworkTransition(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ContentTransform {
        val duration = if (reducedMotion) 90 else (CONTENT_TRANSITION_MS / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return fadeIn(tween(duration, easing = IosSmoothEasing)) togetherWith fadeOut(tween(duration))
    }

    fun gestureSnapSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 460f
    )

    /** Smooth, playful bubbly spring for companion UI press-bounce, tab pops, and switch squash. */
    fun bubblyScaleSpring(
        reducedMotion: Boolean = false,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Float>(durationMillis = 100, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 460f * clampedSpeed
        )
    }

    /** Spring spec for bubbly Dp motion such as switch thumbs and selected indicators. */
    fun bubblyDpSpring(
        reducedMotion: Boolean = false,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Dp>(durationMillis = 110, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        spring<Dp>(
            dampingRatio = 0.62f,
            stiffness = 480f * clampedSpeed
        )
    }

    /** Smooth tinted color transition for bubbly interactive UI states. */
    fun bubblyColorSpec(
        reducedMotion: Boolean = false,
        speedMultiplier: Float = 1.0f
    ) = tween<Color>(
        durationMillis = if (reducedMotion) 90 else (200 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt(),
        easing = CrispSettleEasing
    )

    /** Bubbly screen transition entering a destination in the companion app. */
    fun bubblyNavEnter(
        reducedMotion: Boolean = false,
        speedMultiplier: Float = 1.0f
    ): EnterTransition {
        if (reducedMotion) return fadeIn(tween(110))
        val clamped = speedMultiplier.coerceIn(0.6f, 1.8f)
        val duration = (220 / clamped).toInt()
        return fadeIn(tween(duration, easing = CrispSettleEasing)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 420f * clamped
                )
            ) +
            slideInVertically(
                initialOffsetY = { (it * 0.045f).toInt() },
                animationSpec = tween(duration, easing = IosSmoothEasing)
            )
    }

    /** Smooth exit transition leaving a destination in the companion app. */
    fun bubblyNavExit(
        reducedMotion: Boolean = false,
        speedMultiplier: Float = 1.0f
    ): ExitTransition {
        if (reducedMotion) return fadeOut(tween(90))
        val duration = (150 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return fadeOut(tween(duration, easing = FastOutSlowInEasing)) +
            scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(duration, easing = FastOutSlowInEasing)
            )
    }
}
