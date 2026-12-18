package com.example.dynamicisland.engine

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

object AnimationEngine {

    private val IosSmoothEasing: Easing = FastOutSlowInEasing

    fun <T> iosSpring(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f,
        dampingRatio: Float = 0.86f,
        baseStiffness: Float = 390f
    ) = if (reducedMotion) {
        tween<T>(durationMillis = 150, easing = IosSmoothEasing)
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
        dampingRatio = 0.88f,
        baseStiffness = 380f
    )

    fun intSizeMorphSpec(
        reducedMotion: Boolean,
        speedMultiplier: Float = 1.0f
    ) = iosSpring<IntSize>(
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        dampingRatio = 0.88f,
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
        val duration = if (reducedMotion) 120 else (240 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()
        if (reducedMotion) {
            return fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
        }
        val sign = if (direction >= 0) 1 else -1
        val slideSpec = tween<IntOffset>(durationMillis = duration, easing = IosSmoothEasing)
        return (slideInHorizontally(animationSpec = slideSpec) { width -> sign * (width / 3) } +
            fadeIn(tween(duration))) togetherWith
            (slideOutHorizontally(animationSpec = slideSpec) { width -> -sign * (width / 3) } +
                fadeOut(tween(duration / 2)))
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
