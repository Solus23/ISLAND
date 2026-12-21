package com.example.dynamicisland.ui.island

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.engine.TransitionMath
import com.example.dynamicisland.engine.TransitionMath.RevealSlot
import com.example.ui.theme.LocalPillFontPack
import com.example.ui.theme.displayFamily
import com.example.ui.theme.monoFamily

/**
 * Runtime configuration passed down the Dynamic Island composition tree via [CompositionLocal]
 * so all compact/expanded cards stay synchronized to the exact same expansion progress without
 * rewriting dozens of card signatures.
 */
@Immutable
data class PillTransitionConfig(
    val progressiveTypographyEnabled: Boolean = true,
    val progressiveTypographySpeed: Float = 1.0f,
    val progressiveTypographyDurationMs: Int = 260,
    val progressiveTypographyRevealDelay: Float = 0.14f,
    val textReflowEnabled: Boolean = true,
    val textReflowSpeed: Float = 1.0f,
    val textReflowDurationMs: Int = 280,
    val fingerTrackingExpansionEnabled: Boolean = true,
    val fingerTrackingSensitivity: Float = 1.0f,
    val fingerTrackingSnapPoint: Float = 0.42f,
    val fingerTrackingSnapSpeed: Float = 1.0f,
    val singleSurfaceRenderingEnabled: Boolean = true,
    val singleSurfaceDurationMs: Int = 260,
    val singleSurfaceSpeed: Float = 1.0f,
    val reducedMotion: Boolean = false
) {
    companion object {
        val Default = PillTransitionConfig()

        fun fromPreferences(prefs: IslandPreferences): PillTransitionConfig = PillTransitionConfig(
            progressiveTypographyEnabled = prefs.progressiveTypographyEnabled,
            progressiveTypographySpeed = prefs.progressiveTypographySpeed,
            progressiveTypographyDurationMs = prefs.progressiveTypographyDurationMs,
            progressiveTypographyRevealDelay = prefs.progressiveTypographyRevealDelay,
            textReflowEnabled = prefs.textReflowEnabled,
            textReflowSpeed = prefs.textReflowSpeed,
            textReflowDurationMs = prefs.textReflowDurationMs,
            fingerTrackingExpansionEnabled = prefs.fingerTrackingExpansionEnabled,
            fingerTrackingSensitivity = prefs.fingerTrackingSensitivity,
            fingerTrackingSnapPoint = prefs.fingerTrackingSnapPoint,
            fingerTrackingSnapSpeed = prefs.fingerTrackingSnapSpeed,
            singleSurfaceRenderingEnabled = prefs.singleSurfaceRenderingEnabled,
            singleSurfaceDurationMs = prefs.singleSurfaceDurationMs,
            singleSurfaceSpeed = prefs.singleSurfaceSpeed,
            reducedMotion = prefs.reducedMotion
        )
    }
}

/** Shared expansion progress scalar (`0f` = compact pill, `1f` = fully expanded card). */
val LocalExpansionProgress = compositionLocalOf { 1f }

/** Shared transition configuration derived from [IslandPreferences]. */
val LocalPillTransitionConfig = compositionLocalOf { PillTransitionConfig.Default }

/**
 * 323 — Progressive Typography Reveal modifier.
 * Uses GPU-only `graphicsLayer` transforms (`alpha`, `translationY`, `scaleX`, `scaleY`) so
 * staggered text and control reveals stay completely allocation-free and smooth at 60/90Hz.
 */
@Composable
fun Modifier.progressiveReveal(
    slot: RevealSlot,
    progressOverride: Float? = null,
    configOverride: PillTransitionConfig? = null
): Modifier {
    val progress = progressOverride ?: LocalExpansionProgress.current
    val cfg = configOverride ?: LocalPillTransitionConfig.current
    if (!cfg.progressiveTypographyEnabled || progress >= TransitionMath.FULL_TIMELINE_MAX - 0.001f) return this

    val state = TransitionMath.computeSlotReveal(
        progress = progress,
        slot = slot,
        delayBias = cfg.progressiveTypographyRevealDelay,
        speedMultiplier = cfg.progressiveTypographySpeed,
        durationMs = cfg.progressiveTypographyDurationMs,
        reducedMotion = cfg.reducedMotion,
        enabled = cfg.progressiveTypographyEnabled
    )

    return this.graphicsLayer {
        alpha = state.alpha
        translationY = state.offsetYDp.dp.toPx()
        scaleX = state.scale
        scaleY = state.scale
        transformOrigin = TransformOrigin(0.0f, 0.5f)
    }
}

/**
 * 326 — Text Reflow container modifier.
 * Smoothly adapts typography width, alignment glide, and subtle vertical repositioning between
 * compact and expanded layouts without sudden jumps.
 */
@Composable
fun Modifier.textReflowMotion(
    progressOverride: Float? = null,
    configOverride: PillTransitionConfig? = null
): Modifier {
    val progress = progressOverride ?: LocalExpansionProgress.current
    val cfg = configOverride ?: LocalPillTransitionConfig.current
    if (!cfg.textReflowEnabled || progress >= 0.999f) return this

    val reflow = TransitionMath.computeReflowState(
        progress = progress,
        speedMultiplier = cfg.textReflowSpeed,
        durationMs = cfg.textReflowDurationMs,
        reducedMotion = cfg.reducedMotion,
        enabled = cfg.textReflowEnabled
    )

    return this.graphicsLayer {
        transformOrigin = TransformOrigin(0f, 0.5f)
        scaleX = reflow.fontScale
        scaleY = reflow.fontScale
        translationY = reflow.offsetYFraction * 18.dp.toPx()
    }
}

/**
 * 326 — Shared Reflow Header overlay drawn inside the single continuous pill surface during
 * compact↔expanded transitions (`0.04f < progress < 0.96f`), allowing the primary title and
 * subtitle to smoothly glide from the compact pill position into the expanded header layout.
 * Avoids hard layout snaps and reverses cleanly when collapsing.
 */
@Composable
fun ReflowTransitionOverlay(
    activity: IslandActivity,
    progress: Float,
    config: PillTransitionConfig,
    compactWidthDp: Dp,
    compactHeightDp: Dp,
    expandedWidthDp: Dp,
    accentColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    redactSensitiveContent: Boolean,
    modifier: Modifier = Modifier
) {
    if (!config.textReflowEnabled) return
    val p = progress.coerceIn(0f, 1f)
    // Only appear during the active morph bridge so resting compact & expanded views stay crisp.
    if (p <= 0.03f || p >= 0.97f) return

    val reflow = TransitionMath.computeReflowState(
        progress = p,
        speedMultiplier = config.textReflowSpeed,
        durationMs = config.textReflowDurationMs,
        reducedMotion = config.reducedMotion,
        enabled = true
    )

    // Smooth bell-shaped alpha curve peaking across the middle of the morph.
    val enterFade = (p / 0.16f).coerceIn(0f, 1f)
    val exitFade = ((1f - p) / 0.24f).coerceIn(0f, 1f)
    val overlayAlpha = minOf(enterFade, exitFade)
    if (overlayAlpha <= 0.01f) return

    val (rawTitle, rawSubtitle) = extractReflowSummary(activity, redactSensitiveContent)
    if (rawTitle.isBlank()) return

    val startX = 12f
    val endX = 16f
    val currentX = TransitionMath.lerp(startX, endX, reflow.t).dp

    val startY = ((compactHeightDp.value - 18f) * 0.5f).coerceAtLeast(4f)
    val endY = 14f
    val currentY = TransitionMath.lerp(startY, endY, reflow.t).dp

    val targetWidth = TransitionMath.lerp(
        (compactWidthDp.value - 24f).coerceAtLeast(72f),
        (expandedWidthDp.value - 48f).coerceAtLeast(120f),
        reflow.t
    ).dp

    val titleSize: TextUnit = TransitionMath.lerp(11.5f, 15.5f, reflow.t).sp
    val subtitleAlpha = ((p - 0.18f) / 0.35f).coerceIn(0f, 1f) * overlayAlpha

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = overlayAlpha
                translationX = currentX.toPx()
                translationY = currentY.toPx()
            }
            .width(targetWidth)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(TransitionMath.lerp(6f, 8f, reflow.t).dp)
                        .clip(RoundedCornerShape(50))
                        .graphicsLayer { alpha = 0.9f }
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(color = accentColor)
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                val pillPack = LocalPillFontPack.current
                Text(
                    text = rawTitle,
                    color = titleColor,
                    fontFamily = pillPack.displayFamily(),
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * reflow.lineSpacingMultiplier).sp,
                    letterSpacing = reflow.letterSpacingSp.sp,
                    maxLines = reflow.maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (rawSubtitle.isNotBlank() && subtitleAlpha > 0.04f) {
                val pillPack = LocalPillFontPack.current
                Text(
                    text = rawSubtitle,
                    color = subtitleColor,
                    fontFamily = pillPack.monoFamily(),
                    fontSize = 11.sp,
                    maxLines = if (reflow.t > 0.6f) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(start = 14.dp)
                        .graphicsLayer {
                            alpha = subtitleAlpha
                            translationY = (1f - subtitleAlpha) * 4.dp.toPx()
                        }
                )
            }
        }
    }
}

internal fun extractReflowSummary(
    activity: IslandActivity,
    redactSensitiveContent: Boolean
): Pair<String, String> = when (activity) {
    is IslandActivity.MediaPlayback -> activity.title to activity.artist
    is IslandActivity.NotificationAlert -> {
        val title = if (redactSensitiveContent) activity.appName else activity.title
        val sub = if (redactSensitiveContent) "Protected notification" else activity.text
        title to sub
    }
    is IslandActivity.CallStatus -> activity.callerName to activity.callStateLabel
    is IslandActivity.TimerActivity -> activity.label to if (activity.isRunning) "Timer running" else "Timer paused"
    is IslandActivity.StopwatchActivity -> activity.label to if (activity.isRunning) "Running" else "Paused"
    is IslandActivity.BatteryStatus -> "${activity.percentage}%" to if (activity.isCharging) "Charging" else activity.sourceLabel
    is IslandActivity.BluetoothDeviceActivity -> activity.deviceName to (activity.batteryPercent?.let { "Battery $it%" } ?: if (activity.isConnected) "Connected" else "Disconnected")
    is IslandActivity.VolumeStatus -> activity.streamLabel to if (activity.isMuted) "Muted" else "${activity.currentVolume}/${activity.maxVolume}"
    is IslandActivity.RingerStatus -> "Ringer" to activity.mode.label
    is IslandActivity.FlashlightStatus -> "Flashlight" to if (activity.isOn) "On" else "Off"
    is IslandActivity.LiveProgressActivity -> activity.title to activity.subtitle
    is IslandActivity.SmartDropActivity -> activity.displayTitle to activity.primaryValue
    is IslandActivity.AiAssistantActivity -> "Island AI" to activity.statusLabel.ifBlank { "Ready" }
    is IslandActivity.DeviceStatusActivity -> activity.title to activity.subtitle
}
