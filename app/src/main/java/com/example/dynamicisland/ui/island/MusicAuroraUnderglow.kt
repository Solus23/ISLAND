package com.example.dynamicisland.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Classic Apple Intelligence multi-color aurora palette (zero blur APIs).
private val AuroraCyan = Color(0xFF4CC9F0)
private val AuroraAzure = Color(0xFF3B82F6)
private val AuroraViolet = Color(0xFF8B5CF6)
private val AuroraMagenta = Color(0xFFEC4899)
private val AuroraCoral = Color(0xFFFB923C)

/**
 * Zero-blur, GPU-friendly Apple-inspired multi-color Aurora underglow rendered strictly beneath
 * the main compact pill while music is actively playing.
 *
 * Uses stacked feathered radial gradients and a luminous bottom hairline ribbon so no
 * offscreen blur or glassmorphism API is ever needed on mid-range hardware.
 */
@Composable
fun MusicAuroraUnderglow(
    visible: Boolean,
    glowIntensity: Float,
    reducedMotion: Boolean,
    speedMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val targetAlpha = if (visible) {
        (0.45f + 0.55f * glowIntensity.coerceIn(0f, 1f)).coerceIn(0.25f, 1f)
    } else {
        0f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else if (visible) 320 else 260),
        label = "music_aurora_alpha"
    )
    if (alpha <= 0.01f) return

    val phase: Float
    val breath: Float
    if (visible && !reducedMotion) {
        val cycleMs = (6200f / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt().coerceIn(3200, 9000)
        val infinite = rememberInfiniteTransition(label = "music_aurora_drift")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "music_aurora_phase"
        )
        val b by infinite.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "music_aurora_breath"
        )
        phase = p
        breath = b
    } else {
        phase = 0.4f
        breath = 0.92f
    }

    val effectiveAlpha = alpha * breath

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_aurora_underglow")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Anchor ribbons right beneath the pill's lower rim (top ~24% of this underglow canvas).
        val anchorY = h * 0.24f
        val driftAmpX = w * 0.14f
        val driftAmpY = h * 0.09f

        val lobes = listOf(
            Triple(AuroraCyan, 0.22f, 0f),
            Triple(AuroraAzure, 0.36f, 1.25f),
            Triple(AuroraViolet, 0.50f, 2.4f),
            Triple(AuroraMagenta, 0.64f, 3.65f),
            Triple(AuroraCoral, 0.78f, 4.9f)
        )

        // Wide feathered ambient under-plumes (elliptical radial gradients for buttery zero-blur falloff)
        lobes.forEachIndexed { idx, (color, baseFrac, offset) ->
            val cx = w * baseFrac + sin(phase + offset) * driftAmpX * if (idx % 2 == 0) 1f else -0.82f
            val cy = anchorY + cos(phase * 1.3f + offset) * driftAmpY + h * 0.12f
            val radius = w * 0.28f
            val plumeAlpha = (0.34f * effectiveAlpha).coerceIn(0f, 0.55f)
            scale(scaleX = 1.25f, scaleY = 0.62f, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = plumeAlpha),
                            color.copy(alpha = plumeAlpha * 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }
        }

        // Secondary tighter inner core ribbon directly kissing the underside of the compact pill
        val sweepOffset = sin(phase * 0.9f) * (w * 0.12f)
        val coreBrush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                AuroraCyan.copy(alpha = 0.58f * effectiveAlpha),
                AuroraAzure.copy(alpha = 0.62f * effectiveAlpha),
                AuroraViolet.copy(alpha = 0.64f * effectiveAlpha),
                AuroraMagenta.copy(alpha = 0.58f * effectiveAlpha),
                AuroraCoral.copy(alpha = 0.48f * effectiveAlpha),
                Color.Transparent
            ),
            start = Offset(sweepOffset - w * 0.08f, anchorY),
            end = Offset(w + sweepOffset + w * 0.08f, anchorY)
        )
        drawRoundRect(
            brush = coreBrush,
            topLeft = Offset(w * 0.08f, anchorY * 0.18f),
            size = Size(w * 0.84f, h * 0.28f),
            cornerRadius = CornerRadius(h * 0.18f, h * 0.18f)
        )

        // Crisp luminous hairline shimmer directly along the bottom lip
        val rimBrush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                AuroraCyan.copy(alpha = 0.72f * effectiveAlpha),
                AuroraViolet.copy(alpha = 0.78f * effectiveAlpha),
                AuroraMagenta.copy(alpha = 0.72f * effectiveAlpha),
                AuroraCoral.copy(alpha = 0.58f * effectiveAlpha),
                Color.Transparent
            ),
            startX = w * 0.06f,
            endX = w * 0.94f
        )
        drawRoundRect(
            brush = rimBrush,
            topLeft = Offset(w * 0.11f, anchorY * 0.04f),
            size = Size(w * 0.78f, (h * 0.10f).coerceAtLeast(2f)),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
