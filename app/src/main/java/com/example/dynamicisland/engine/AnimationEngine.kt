package com.example.dynamicisland.engine

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

object AnimationEngine {

    private val IosSmoothEasing: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    private val TopCenterOrigin = TransformOrigin(0.5f, 0.0f)

    fun <T> iosSpring(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        dampingRatio: Float = 0.84f,
        baseStiffness: Float = 380f
    ) = if (reducedMotion) {
        tween<T>(durationMillis = 150, easing = FastOutSlowInEasing)
    } else {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        spring<T>(
            dampingRatio = dampingRatio,
            stiffness = baseStiffness * clampedSpeed
        )
    }

    fun dpMorphSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = iosSpring<Dp>(
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        dampingRatio = 0.82f,
        baseStiffness = 380f
    )

    fun intSizeMorphSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = iosSpring<IntSize>(
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        dampingRatio = 0.82f,
        baseStiffness = 380f
    )

    fun floatProgressSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = if (reducedMotion) {
        tween<Float>(durationMillis = 120)
    } else {
        val duration = (280 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        tween<Float>(durationMillis = duration, easing = IosSmoothEasing)
    }

    /**
     * Synchronized top-center spring morph used when tapping to expand or collapse the pill.
     * Avoids horizontal slide snaps and uses a shared [SizeTransform] so the outer capsule
     * fluidly stretches and shrinks from the camera cutout downward.
     */
    fun expandCollapseTransform(
        isExpanding: Boolean,
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ContentTransform {
        val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
        val sizeSpec = intSizeMorphSpec(reducedMotion, clampedSpeed)
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = fadeIn(tween(140)),
                initialContentExit = fadeOut(tween(100)),
                sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
            )
        }

        val enterDuration = ((if (isExpanding) 250 else 190) / clampedSpeed).toInt()
        val exitDuration = ((if (isExpanding) 110 else 130) / clampedSpeed).toInt()
        val enterDelay = ((if (isExpanding) 45 else 20) / clampedSpeed).toInt()

        val enter = fadeIn(
            animationSpec = tween(durationMillis = enterDuration, delayMillis = enterDelay, easing = IosSmoothEasing)
        ) + scaleIn(
            initialScale = if (isExpanding) 0.90f else 1.04f,
            transformOrigin = TopCenterOrigin,
            animationSpec = iosSpring(
                reducedMotion = false,
                speedMultiplier = clampedSpeed,
                dampingRatio = 0.84f,
                baseStiffness = 400f
            )
        )

        val exit = fadeOut(
            animationSpec = tween(durationMillis = exitDuration, easing = FastOutSlowInEasing)
        ) + scaleOut(
            targetScale = if (isExpanding) 1.03f else 0.92f,
            transformOrigin = TopCenterOrigin,
            animationSpec = tween(durationMillis = exitDuration, easing = FastOutSlowInEasing)
        )

        return ContentTransform(
            targetContentEnter = enter,
            initialContentExit = exit,
            sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
        )
    }

    fun stackedPeekEnter(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): EnterTransition {
        if (reducedMotion) return fadeIn(tween(120))
        val duration = (220 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        val delay = (60 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return fadeIn(tween(duration, delayMillis = delay, easing = IosSmoothEasing)) +
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(duration, delayMillis = delay, easing = IosSmoothEasing)
            )
    }

    fun stackedPeekExit(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ExitTransition {
        if (reducedMotion) return fadeOut(tween(90))
        val duration = (140 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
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
        val duration = if (reducedMotion) 120 else (240 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return if (reducedMotion) {
            fadeIn(tween(duration))
        } else {
            fadeIn(tween(duration)) +
                scaleIn(initialScale = 0.92f, animationSpec = tween(duration, easing = IosSmoothEasing)) +
                slideInVertically(initialOffsetY = { -it / 4 }, animationSpec = tween(duration, easing = IosSmoothEasing))
        }
    }

    fun notificationExit(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ExitTransition {
        val duration = if (reducedMotion) 100 else (180 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return if (reducedMotion) {
            fadeOut(tween(duration))
        } else {
            fadeOut(tween(duration)) +
                scaleOut(targetScale = 0.92f, animationSpec = tween(duration, easing = IosSmoothEasing)) +
                slideOutVertically(targetOffsetY = { -it / 4 }, animationSpec = tween(duration, easing = IosSmoothEasing))
        }
    }

    fun activitySwitchTransform(
        direction: Int,
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ContentTransform {
        val sizeSpec = intSizeMorphSpec(reducedMotion, speedMultiplier)
        val duration = if (reducedMotion) 120 else (240 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        if (reducedMotion) {
            return ContentTransform(
                targetContentEnter = fadeIn(tween(duration)),
                initialContentExit = fadeOut(tween(duration)),
                sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
            )
        }
        val sign = if (direction >= 0) 1 else -1
        val slideSpec = tween<IntOffset>(durationMillis = duration, easing = IosSmoothEasing)
        return ContentTransform(
            targetContentEnter = slideInHorizontally(animationSpec = slideSpec) { width -> sign * (width / 3) } +
                fadeIn(tween(duration)),
            initialContentExit = slideOutHorizontally(animationSpec = slideSpec) { width -> -sign * (width / 3) } +
                fadeOut(tween(duration / 2)),
            sizeTransform = SizeTransform(clip = true) { _, _ -> sizeSpec }
        )
    }

    fun artworkTransition(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ): ContentTransform {
        val duration = if (reducedMotion) 100 else (220 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        return (fadeIn(tween(duration)) + scaleIn(initialScale = 0.94f, animationSpec = tween(duration))) togetherWith
            fadeOut(tween(duration))
    }

    fun gestureSnapSpring() = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 440f
    )
}
