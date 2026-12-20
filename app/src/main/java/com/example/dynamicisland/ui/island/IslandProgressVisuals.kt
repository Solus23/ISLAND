package com.example.dynamicisland.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.engine.AnimationEngine

/**
 * Sleek opaque-AMOLED zero-blur progressing animations for the Dynamic Island
 * (progress bars, shimmer sweep, charging energy flow, circular rings, live pulse dots).
 * All infinite loops shut off automatically when paused, indeterminate=false idle, or reducedMotion=true.
 */
@Composable
fun GlowingProgressBar(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    isActive: Boolean = true,
    isIndeterminate: Boolean = false,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f,
    milestoneCount: Int = 0
) {
    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion, speedMultiplier),
        label = "glow_progress_fill"
    )
    val shouldSweep = !reducedMotion && (isActive || isIndeterminate)
    val sweep: Float = if (shouldSweep) {
        val infinite = rememberInfiniteTransition(label = "glow_bar_sweep")
        val s by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((if (isIndeterminate) 1350 else 2100) / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt(),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "glow_bar_phase"
        )
        s
    } else {
        -1f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val r = h / 2f
        val corner = CornerRadius(r, r)

        // Track
        drawRoundRect(
            color = trackColor,
            size = Size(w, h),
            cornerRadius = corner
        )

        if (isIndeterminate) {
            val segW = w * 0.34f
            val startX = if (shouldSweep) (sweep * w - segW * 0.5f) else w * 0.1f
            val clampedLeft = startX.coerceIn(0f, w)
            val clampedRight = (startX + segW).coerceIn(0f, w)
            if (clampedRight > clampedLeft) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.25f),
                            accentColor,
                            Color.White.copy(alpha = 0.85f),
                            accentColor
                        ),
                        startX = clampedLeft,
                        endX = clampedRight
                    ),
                    topLeft = Offset(clampedLeft, 0f),
                    size = Size(clampedRight - clampedLeft, h),
                    cornerRadius = corner
                )
            }
        } else {
            val fillW = (w * animatedFill).coerceIn(0f, w)
            if (fillW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.72f), accentColor),
                        startX = 0f,
                        endX = fillW.coerceAtLeast(1f)
                    ),
                    size = Size(fillW, h),
                    cornerRadius = corner
                )
                // Travelling specular shimmer strictly inside the filled portion
                if (shouldSweep && fillW > h * 2f) {
                    val shimmerW = (fillW * 0.35f).coerceAtLeast(18.dp.toPx())
                    val sx = sweep * (fillW + shimmerW) - shimmerW
                    val left = sx.coerceIn(0f, fillW)
                    val right = (sx + shimmerW).coerceIn(0f, fillW)
                    if (right > left + 1f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                startX = left,
                                endX = right
                            ),
                            topLeft = Offset(left, 0f),
                            size = Size(right - left, h),
                            cornerRadius = corner
                        )
                    }
                }
                // Crisp tip highlight dot
                drawCircle(
                    color = Color.White.copy(alpha = 0.90f),
                    radius = (h * 0.36f).coerceAtLeast(1.5.dp.toPx()),
                    center = Offset((fillW - r).coerceIn(r, w - r), h / 2f)
                )
            }
        }

        // Optional journey milestone ticks
        if (milestoneCount >= 2) {
            for (i in 1 until milestoneCount) {
                val tx = w * (i.toFloat() / milestoneCount.toFloat())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = (h * 0.24f).coerceAtLeast(1.2.dp.toPx()),
                    center = Offset(tx, h / 2f)
                )
            }
        }
    }
}

/**
 * Animated energy pulse bar for active charging inside the expanded battery card.
 */
@Composable
fun ChargingEnergyFlowBar(
    progress: Float,
    isCharging: Boolean,
    accentColor: Color,
    trackColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val fill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion),
        label = "charging_bar_fill"
    )
    val phase = if (isCharging && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "charging_flow")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
            label = "charging_flow_phase"
        )
        p
    } else 0f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val corner = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(color = trackColor, size = Size(w, h), cornerRadius = corner)

        val fillW = (w * fill).coerceIn(0f, w)
        if (fillW > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.65f), accentColor),
                    startX = 0f,
                    endX = fillW.coerceAtLeast(1f)
                ),
                size = Size(fillW, h),
                cornerRadius = corner
            )
            if (isCharging && !reducedMotion && fillW > 12.dp.toPx()) {
                val pulseCount = 4
                for (i in 0 until pulseCount) {
                    val frac = ((i.toFloat() / pulseCount) + phase) % 1f
                    val px = frac * fillW
                    val edgeFade = (1f - kotlin.math.abs(frac - 0.5f) * 1.4f).coerceIn(0.2f, 1f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.78f * edgeFade),
                        radius = (h * 0.30f).coerceAtLeast(1.5.dp.toPx()),
                        center = Offset(px.coerceIn(h / 2f, fillW - h / 2f), h / 2f)
                    )
                }
            }
        }
    }
}

/**
 * Crisp animated circular progress ring with glowing head dot for timers, downloads, and battery.
 */
@Composable
fun AnimatedProgressRing(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    size: Dp = 44.dp,
    strokeWidth: Dp = 3.5.dp,
    isActive: Boolean = false,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion),
        label = "ring_progress_val"
    )
    val headAlpha = if (isActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "ring_head_pulse")
        val a by infinite.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "ring_head_alpha"
        )
        a
    } else 0.9f

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size((this.size.width - strokePx).coerceAtLeast(1f), (this.size.height - strokePx).coerceAtLeast(1f))
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animated > 0.01f) {
                val sweepAngle = 360f * animated
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                val endRad = Math.toRadians((-90f + sweepAngle).toDouble())
                val radius = arcSize.width / 2f
                val cx = this.size.width / 2f + (kotlin.math.cos(endRad) * radius).toFloat()
                val cy = this.size.height / 2f + (kotlin.math.sin(endRad) * radius).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = headAlpha),
                    radius = (strokePx * 0.48f).coerceAtLeast(1.8.dp.toPx()),
                    center = Offset(cx, cy)
                )
            }
        }
        content()
    }
}

/**
 * Tiny animated radar pulse dot for live calls, active recording, AI listening, and navigation.
 */
@Composable
fun LivePulseStatusDot(
    color: Color,
    isActive: Boolean = true,
    reducedMotion: Boolean = false,
    dotSize: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val ringScale: Float
    val ringAlpha: Float
    if (isActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "live_status_dot")
        val s by infinite.animateFloat(
            initialValue = 0.8f,
            targetValue = 1.9f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "live_dot_scale"
        )
        val a by infinite.animateFloat(
            initialValue = 0.7f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "live_dot_alpha"
        )
        ringScale = s
        ringAlpha = a
    } else {
        ringScale = 1f
        ringAlpha = 0f
    }
    Canvas(modifier = modifier.size(dotSize * 2f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = dotSize.toPx() / 2f
        if (ringAlpha > 0.02f) {
            drawCircle(
                color = color.copy(alpha = ringAlpha),
                radius = r * ringScale,
                center = Offset(cx, cy)
            )
        }
        drawCircle(
            color = color,
            radius = r,
            center = Offset(cx, cy)
        )
    }
}

/**
 * Slim bottom-edge progress rail inside the compact pill that strictly skips the center camera no-go zone.
 */
@Composable
fun CompactWingProgressRail(
    progress: Float?,
    accentColor: Color,
    cutoutExclusionWidthDp: Float,
    isActive: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (progress == null) return
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion),
        label = "compact_wing_progress"
    )
    val shimmer = if (isActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "compact_rail_shimmer")
        val s by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
            label = "compact_rail_phase"
        )
        s
    } else -1f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val railH = 2.dp.toPx()
        val y = h - railH - 1.dp.toPx()
        val horizPad = 14.dp.toPx()
        val usableLeft = horizPad
        val usableRight = (w - horizPad).coerceAtLeast(usableLeft)
        val cutoutPx = cutoutExclusionWidthDp.dp.toPx()
        val cx = w / 2f

        if (cutoutPx > 0f) {
            // Split rail strictly into safe left wing and right wing — zero pixels inside camera cutout!
            val leftEnd = (cx - cutoutPx / 2f).coerceAtLeast(usableLeft)
            val rightStart = (cx + cutoutPx / 2f).coerceAtMost(usableRight)
            val leftLen = (leftEnd - usableLeft).coerceAtLeast(0f)
            val rightLen = (usableRight - rightStart).coerceAtLeast(0f)
            val totalLen = (leftLen + rightLen).coerceAtLeast(1f)
            val filledTotal = animated * totalLen

            // Subtle tracks
            if (leftLen > 2f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.20f),
                    topLeft = Offset(usableLeft, y),
                    size = Size(leftLen, railH),
                    cornerRadius = CornerRadius(railH, railH)
                )
            }
            if (rightLen > 2f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.20f),
                    topLeft = Offset(rightStart, y),
                    size = Size(rightLen, railH),
                    cornerRadius = CornerRadius(railH, railH)
                )
            }
            // Filled left wing
            val leftFill = filledTotal.coerceIn(0f, leftLen)
            if (leftFill > 1f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.90f),
                    topLeft = Offset(usableLeft, y),
                    size = Size(leftFill, railH),
                    cornerRadius = CornerRadius(railH, railH)
                )
            }
            // Filled right wing
            val rightFill = (filledTotal - leftLen).coerceIn(0f, rightLen)
            if (rightFill > 1f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.90f),
                    topLeft = Offset(rightStart, y),
                    size = Size(rightFill, railH),
                    cornerRadius = CornerRadius(railH, railH)
                )
            }
        } else {
            val totalLen = (usableRight - usableLeft).coerceAtLeast(1f)
            drawRoundRect(
                color = accentColor.copy(alpha = 0.18f),
                topLeft = Offset(usableLeft, y),
                size = Size(totalLen, railH),
                cornerRadius = CornerRadius(railH, railH)
            )
            val fillW = (totalLen * animated).coerceIn(0f, totalLen)
            if (fillW > 1f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.90f),
                    topLeft = Offset(usableLeft, y),
                    size = Size(fillW, railH),
                    cornerRadius = CornerRadius(railH, railH)
                )
                if (shimmer >= 0f && fillW > 10.dp.toPx()) {
                    val bx = usableLeft + shimmer * fillW
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = 1.6.dp.toPx(),
                        center = Offset(bx.coerceIn(usableLeft, usableLeft + fillW), y + railH / 2f)
                    )
                }
            }
        }
    }
}
