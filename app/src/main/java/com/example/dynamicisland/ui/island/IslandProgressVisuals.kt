package com.example.dynamicisland.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.engine.AnimationEngine
import androidx.compose.animation.core.Animatable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fluid, liquid, and luminous opaque-AMOLED zero-blur progressing animations for the Dynamic Island.
 * Uses multi-layer radial/linear alpha halos, undulating dual sine-wave liquid currents, drifting
 * micro-bubbles, and crisp top specular highlights — zero blur/glass APIs, full 60/90Hz smoothness.
 * All infinite loops shut off automatically when inactive or when reducedMotion=true.
 */
@Composable
fun GlowingProgressBar(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    isActive: Boolean = true,
    isIndeterminate: Boolean = false,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f,
    milestoneCount: Int = 0
) {
    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion, clampedSpeed),
        label = "glow_progress_fill"
    )
    val shouldAnimate = !reducedMotion && (isActive || isIndeterminate)
    val wavePhase: Float
    val sweep: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "fluid_bar_loop")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1850 / clampedSpeed).toInt().coerceAtLeast(950),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "fluid_wave_phase"
        )
        val s by infinite.animateFloat(
            initialValue = -0.30f,
            targetValue = 1.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((if (isIndeterminate) 1350 else 2200) / clampedSpeed).toInt().coerceAtLeast(850),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "fluid_sweep_phase"
        )
        wavePhase = p
        sweep = s
    } else {
        wavePhase = 0.6f
        sweep = -1f
    }

    val barClipPath = remember { Path() }
    val wavePathA = remember { Path() }
    val wavePathB = remember { Path() }
    val tipLuminous = remember(accentColor) { blendTowardWhite(accentColor, 0.58f) }
    val deepAccent = remember(accentColor) { darkenColor(accentColor, 0.62f) }

    // Reserve gentle vertical margin above & below the tube so the soft outer glow halo never clips.
    val haloBleed = 5.dp
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + haloBleed * 2)
    ) {
        val w = size.width
        val tubeH = height.toPx().coerceAtLeast(4.dp.toPx())
        val topY = (size.height - tubeH) / 2f
        val r = tubeH / 2f
        val corner = CornerRadius(r, r)

        // Subtle recessed track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topY),
            size = Size(w, tubeH),
            cornerRadius = corner
        )

        if (isIndeterminate) {
            val segW = w * 0.34f
            val startX = if (shouldAnimate) (sweep * w - segW * 0.5f) else w * 0.14f
            val left = startX.coerceIn(0f, w)
            val right = (startX + segW).coerceIn(0f, w)
            val segLen = (right - left).coerceAtLeast(0f)
            if (segLen > 1f) {
                // Multi-layer outer neon halo
                drawGlowBarHalo(left, topY, segLen, tubeH, r, accentColor, alphaScale = 0.9f)

                barClipPath.reset()
                barClipPath.addRoundRect(RoundRect(left, topY, right, topY + tubeH, corner))
                clipPath(barClipPath) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(deepAccent, accentColor, tipLuminous, accentColor, deepAccent),
                            startX = left,
                            endX = right
                        ),
                        topLeft = Offset(left, topY),
                        size = Size(segLen, tubeH)
                    )
                    drawLiquidWaveCurrents(
                        wavePathA = wavePathA,
                        wavePathB = wavePathB,
                        startX = left,
                        fillW = segLen,
                        topY = topY,
                        tubeH = tubeH,
                        phase = wavePhase,
                        highlightColor = tipLuminous
                    )
                    drawTubeSpecularHighlight(left, topY, segLen, tubeH)
                }
            }
        } else {
            val fillW = (w * animatedFill).coerceIn(0f, w)
            if (fillW > 1f) {
                // 1. Soft zero-blur outer glow halo around the active liquid column
                drawGlowBarHalo(
                    left = 0f,
                    topY = topY,
                    width = fillW,
                    tubeH = tubeH,
                    radius = r,
                    accentColor = accentColor,
                    alphaScale = if (isActive) 1.0f else 0.55f
                )

                // 2. Clipped fluid liquid body + undulating dual wave currents + micro-bubbles + glossy rim
                barClipPath.reset()
                barClipPath.addRoundRect(RoundRect(0f, topY, fillW, topY + tubeH, corner))
                clipPath(barClipPath) {
                    val shift = if (shouldAnimate) (0.5f + 0.5f * sin(wavePhase)) else 0.5f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                deepAccent,
                                accentColor,
                                blendTowardWhite(accentColor, 0.22f + shift * 0.20f),
                                tipLuminous
                            ),
                            startX = 0f,
                            endX = fillW.coerceAtLeast(1f)
                        ),
                        topLeft = Offset(0f, topY),
                        size = Size(fillW, tubeH)
                    )

                    drawLiquidWaveCurrents(
                        wavePathA = wavePathA,
                        wavePathB = wavePathB,
                        startX = 0f,
                        fillW = fillW,
                        topY = topY,
                        tubeH = tubeH,
                        phase = wavePhase,
                        highlightColor = tipLuminous
                    )

                    // Drifting translucent micro-bubbles inside the liquid column
                    if (shouldAnimate && fillW > tubeH * 2.2f) {
                        val bubbleCount = 5
                        for (i in 0 until bubbleCount) {
                            val norm = ((wavePhase / (2f * PI.toFloat())) + i * 0.21f) % 1f
                            val bx = norm * fillW
                            val bob = sin(wavePhase * 1.5f + i * 2.1f) * (tubeH * 0.22f)
                            val by = topY + tubeH * 0.5f + bob
                            val br = (tubeH * (0.14f + (i % 2) * 0.06f)).coerceAtLeast(1.1.dp.toPx())
                            val fade = sin(norm * PI.toFloat()).coerceIn(0f, 1f)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.42f * fade),
                                radius = br,
                                center = Offset(bx, by)
                            )
                        }
                    }

                    // Smooth flowing specular shimmer sweep
                    if (shouldAnimate && fillW > tubeH * 1.8f) {
                        val shimmerW = (fillW * 0.36f).coerceAtLeast(22.dp.toPx())
                        val sx = sweep * (fillW + shimmerW) - shimmerW
                        val left = sx.coerceIn(0f, fillW)
                        val right = (sx + shimmerW).coerceIn(0f, fillW)
                        if (right > left + 1f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.52f),
                                        Color.Transparent
                                    ),
                                    startX = left,
                                    endX = right
                                ),
                                topLeft = Offset(left, topY),
                                size = Size(right - left, tubeH)
                            )
                        }
                    }

                    // Upper glossy glass-liquid rim highlight
                    drawTubeSpecularHighlight(0f, topY, fillW, tubeH)
                }

                // 3. Radiant leading-edge meniscus orb (soft radial bloom + crisp bright white core)
                val tipX = (fillW - r * 0.4f).coerceIn(r, (w - r * 0.4f).coerceAtLeast(r))
                val tipY = topY + tubeH / 2f
                val pulse = if (shouldAnimate) (0.85f + 0.15f * sin(wavePhase * 2f)) else 0.9f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tipLuminous.copy(alpha = 0.65f * pulse),
                            accentColor.copy(alpha = 0.25f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(tipX, tipY),
                        radius = tubeH * 1.45f
                    ),
                    radius = tubeH * 1.45f,
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.96f),
                    radius = (tubeH * 0.36f).coerceAtLeast(1.7.dp.toPx()),
                    center = Offset(tipX, tipY)
                )
            }
        }

        // Optional journey milestone ticks
        if (milestoneCount >= 2) {
            for (i in 1 until milestoneCount) {
                val tx = w * (i.toFloat() / milestoneCount.toFloat())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.52f),
                    radius = (tubeH * 0.22f).coerceAtLeast(1.2.dp.toPx()),
                    center = Offset(tx, topY + tubeH / 2f)
                )
            }
        }
    }
}

/**
 * Fluid plasma energy bar for active charging inside the expanded battery card.
 */
@Composable
fun ChargingEnergyFlowBar(
    progress: Float,
    isCharging: Boolean,
    accentColor: Color,
    trackColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val fill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion),
        label = "charging_bar_fill"
    )
    val shouldFlow = isCharging && !reducedMotion
    val phase = if (shouldFlow) {
        val infinite = rememberInfiniteTransition(label = "charging_liquid_flow")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1450, easing = LinearEasing), RepeatMode.Restart),
            label = "charging_liquid_phase"
        )
        p
    } else 0f

    val barClipPath = remember { Path() }
    val wavePathA = remember { Path() }
    val wavePathB = remember { Path() }
    val brightCore = remember(accentColor) { blendTowardWhite(accentColor, 0.62f) }
    val deepCore = remember(accentColor) { darkenColor(accentColor, 0.58f) }

    val haloBleed = 5.dp
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + haloBleed * 2)
    ) {
        val w = size.width
        val tubeH = height.toPx().coerceAtLeast(5.dp.toPx())
        val topY = (size.height - tubeH) / 2f
        val r = tubeH / 2f
        val corner = CornerRadius(r, r)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topY),
            size = Size(w, tubeH),
            cornerRadius = corner
        )

        val fillW = (w * fill).coerceIn(0f, w)
        if (fillW > 1f) {
            drawGlowBarHalo(0f, topY, fillW, tubeH, r, accentColor, alphaScale = if (isCharging) 1.15f else 0.55f)

            barClipPath.reset()
            barClipPath.addRoundRect(RoundRect(0f, topY, fillW, topY + tubeH, corner))
            clipPath(barClipPath) {
                val waveRad = phase * 2f * PI.toFloat()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(deepCore, accentColor, brightCore),
                        startX = 0f,
                        endX = fillW.coerceAtLeast(1f)
                    ),
                    topLeft = Offset(0f, topY),
                    size = Size(fillW, tubeH)
                )
                drawLiquidWaveCurrents(
                    wavePathA = wavePathA,
                    wavePathB = wavePathB,
                    startX = 0f,
                    fillW = fillW,
                    topY = topY,
                    tubeH = tubeH,
                    phase = waveRad,
                    highlightColor = brightCore
                )
                if (shouldFlow && fillW > 14.dp.toPx()) {
                    val pulseCount = 4
                    for (i in 0 until pulseCount) {
                        val frac = ((i.toFloat() / pulseCount) + phase) % 1f
                        val px = frac * fillW
                        val py = topY + tubeH * 0.5f + sin(waveRad + i * 1.7f) * (tubeH * 0.16f)
                        val edgeFade = (1f - abs(frac - 0.5f) * 1.3f).coerceIn(0.25f, 1f)
                        // Soft trailing energy droplet halo + bright core
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f * edgeFade),
                                    brightCore.copy(alpha = 0.35f * edgeFade),
                                    Color.Transparent
                                ),
                                center = Offset(px, py),
                                radius = tubeH * 0.95f
                            ),
                            radius = tubeH * 0.95f,
                            center = Offset(px, py)
                        )
                    }
                }
                drawTubeSpecularHighlight(0f, topY, fillW, tubeH)
            }

            // Radiant charging meniscus tip
            val tipX = (fillW - r * 0.35f).coerceIn(r, (w - r * 0.35f).coerceAtLeast(r))
            val tipY = topY + tubeH / 2f
            val tipPulse = if (shouldFlow) (0.85f + 0.15f * sin(phase * 4f * PI.toFloat())) else 0.9f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        brightCore.copy(alpha = 0.72f * tipPulse),
                        accentColor.copy(alpha = 0.25f * tipPulse),
                        Color.Transparent
                    ),
                    center = Offset(tipX, tipY),
                    radius = tubeH * 1.55f
                ),
                radius = tubeH * 1.55f,
                center = Offset(tipX, tipY)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.96f),
                radius = (tubeH * 0.34f).coerceAtLeast(1.8.dp.toPx()),
                center = Offset(tipX, tipY)
            )
        }
    }
}

/**
 * Luminous fluid circular progress ring with soft zero-blur glow layers,
 * flowing highlight sweep, and radiant pulsing head orb.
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
    val shouldPulse = isActive && !reducedMotion
    val pulse: Float = if (shouldPulse) {
        val infinite = rememberInfiniteTransition(label = "ring_liquid_pulse")
        val a by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "ring_pulse_phase"
        )
        a
    } else 0.7f
    val headAlpha = 0.65f + pulse * 0.35f
    val tipBright = remember(accentColor) { blendTowardWhite(accentColor, 0.55f) }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = (strokePx * 1.2f).coerceAtLeast(3.dp.toPx())
            val arcSize = Size(
                (this.size.width - inset * 2f).coerceAtLeast(1f),
                (this.size.height - inset * 2f).coerceAtLeast(1f)
            )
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
                // Multi-layer soft neon glow halo around the active arc
                drawArc(
                    color = accentColor.copy(alpha = 0.16f + pulse * 0.10f),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.32f + pulse * 0.12f),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.65f, cap = StrokeCap.Round)
                )
                // Main vibrant fluid arc
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to darkenColor(accentColor, 0.72f),
                        0.5f to accentColor,
                        0.85f to tipBright,
                        1f to accentColor
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Radiant leading head orb
                val endRad = Math.toRadians((-90f + sweepAngle).toDouble())
                val radius = arcSize.width / 2f
                val cx = this.size.width / 2f + (cos(endRad) * radius).toFloat()
                val cy = this.size.height / 2f + (sin(endRad) * radius).toFloat()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tipBright.copy(alpha = 0.75f * headAlpha),
                            accentColor.copy(alpha = 0.25f * headAlpha),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = strokePx * 2.1f
                    ),
                    radius = strokePx * 2.1f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = headAlpha),
                    radius = (strokePx * 0.50f).coerceAtLeast(1.8.dp.toPx()),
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
            targetValue = 2.0f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
            label = "live_dot_scale"
        )
        val a by infinite.animateFloat(
            initialValue = 0.72f,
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
            brush = Brush.radialGradient(
                colors = listOf(blendTowardWhite(color, 0.55f), color),
                center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                radius = r * 1.2f
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }
}

/**
 * True animated wavy (squiggly) progress bar for the expanded media scrubber and live progress.
 * Uses multi-layer zero-blur neon stroke halos, a flowing sine wave path with drifting sparkle beads,
 * and a radiant leading meniscus orb. Smoothly flattens its wave when paused or reducedMotion=true.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    strokeWidth: Dp = 3.2.dp,
    isActive: Boolean = true,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f,
    showThumb: Boolean = true
) {
    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion, clampedSpeed),
        label = "wavy_progress_fill"
    )
    val amplitudeFactor by animateFloatAsState(
        targetValue = if (isActive && !reducedMotion) 1f else 0.16f,
        animationSpec = tween(durationMillis = if (reducedMotion) 80 else 280),
        label = "wavy_amplitude_factor"
    )
    val shouldAnimate = isActive && !reducedMotion
    val wavePhase: Float
    val shimmerNorm: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "wavy_bar_loop")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1150 / clampedSpeed).toInt().coerceAtLeast(650),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavy_phase"
        )
        val s by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (2050 / clampedSpeed).toInt().coerceAtLeast(1000),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavy_shimmer"
        )
        wavePhase = p
        shimmerNorm = s
    } else {
        wavePhase = 0.4f
        shimmerNorm = -1f
    }

    val wavePath = remember { Path() }
    val tipLuminous = remember(accentColor) { blendTowardWhite(accentColor, 0.62f) }
    val deepAccent = remember(accentColor) { darkenColor(accentColor, 0.68f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height + 6.dp)
    ) {
        val w = size.width
        val midY = size.height / 2f
        val strokePx = strokeWidth.toPx().coerceAtLeast(2.2.dp.toPx())
        val padX = strokePx * 1.4f
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val fillW = (usableW * animatedFill).coerceIn(0f, usableW)
        val endX = padX + fillW

        // Inactive recessed straight track beyond thumb
        val trackStartX = if (fillW > 2f) (endX + 4.dp.toPx()).coerceAtMost(padX + usableW) else padX
        if (trackStartX < padX + usableW) {
            drawLine(
                color = trackColor.copy(alpha = 0.85f),
                start = Offset(trackStartX, midY),
                end = Offset(padX + usableW, midY),
                strokeWidth = strokePx * 0.82f,
                cap = StrokeCap.Round
            )
        }

        if (fillW > 1f) {
            val wavelength = 24.dp.toPx().coerceAtLeast(14.dp.toPx())
            val maxAmp = ((height.toPx() * 0.36f)).coerceIn(2.6.dp.toPx(), 5.8.dp.toPx())
            val amp = maxAmp * amplitudeFactor
            val steps = ((fillW / 2.2.dp.toPx()).toInt()).coerceIn(12, 110)

            wavePath.reset()
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val x = padX + fillW * t
                // Taper smoothly at the start and right behind the thumb orb so the joins feel fluid
                val edgeTaper = (sin(t * PI.toFloat()).coerceIn(0f, 1f)).let { s ->
                    when {
                        t < 0.08f -> (t / 0.08f)
                        t > 0.92f -> ((1f - t) / 0.08f)
                        else -> 0.85f + 0.15f * s
                    }
                }.coerceIn(0.18f, 1f)
                val y = midY + sin((x / wavelength) * (2f * PI.toFloat()) - wavePhase) * amp * edgeTaper
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }

            val glowScale = if (isActive) 1f else 0.45f
            // Multi-layer zero-blur outer neon glow along the sine wave
            drawPath(
                path = wavePath,
                color = accentColor.copy(alpha = 0.15f * glowScale),
                style = Stroke(width = strokePx * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePath,
                color = accentColor.copy(alpha = 0.28f * glowScale),
                style = Stroke(width = strokePx * 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Main iridescent wave stroke
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(deepAccent, accentColor, tipLuminous),
                    startX = padX,
                    endX = endX.coerceAtLeast(padX + 1f)
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Thin white inner specular filament cresting the wave
            drawPath(
                path = wavePath,
                color = Color.White.copy(alpha = 0.44f * glowScale),
                style = Stroke(width = strokePx * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Flowing luminous pearl riding the wave
            if (shouldAnimate && shimmerNorm >= 0f && fillW > 20.dp.toPx()) {
                for (k in 0 until 2) {
                    val frac = (shimmerNorm + k * 0.5f) % 1f
                    val px = padX + fillW * frac
                    val py = midY + sin((px / wavelength) * (2f * PI.toFloat()) - wavePhase) * amp * 0.88f
                    val fade = sin(frac * PI.toFloat()).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.9f * fade),
                                tipLuminous.copy(alpha = 0.35f * fade),
                                Color.Transparent
                            ),
                            center = Offset(px, py),
                            radius = strokePx * 1.9f
                        ),
                        radius = strokePx * 1.9f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        if (showThumb) {
            val thumbX = endX.coerceIn(padX, padX + usableW)
            val pulse = if (shouldAnimate) (0.88f + 0.12f * sin(wavePhase * 1.5f)) else 0.88f
            val haloR = strokePx * 2.7f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tipLuminous.copy(alpha = if (isActive) 0.72f else 0.38f),
                        accentColor.copy(alpha = if (isActive) 0.28f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(thumbX, midY),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(thumbX, midY)
            )
            drawCircle(
                color = accentColor,
                radius = (strokePx * 1.18f).coerceAtLeast(3.8.dp.toPx()),
                center = Offset(thumbX, midY)
            )
            drawCircle(
                color = Color.White,
                radius = (strokePx * 0.62f).coerceAtLeast(2.dp.toPx()),
                center = Offset(thumbX, midY)
            )
        }
    }
}

/**
 * Premium zero-blur glowing, animated control icon button with >= 48.dp touch target,
 * translucent rim border, press-scale spring, and optional breathing active aura.
 */
@Composable
fun GlowingControlIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    accentColor: Color = tint,
    isActive: Boolean = false,
    reducedMotion: Boolean = false,
    visualSize: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    showBadgeDot: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.86f else 1f,
        animationSpec = AnimationEngine.iosPressScaleSpec(reducedMotion),
        label = "glow_ctrl_scale"
    )
    val glowPulse: Float = if (isActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "glow_ctrl_pulse")
        val p by infinite.animateFloat(
            initialValue = 0.68f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "glow_ctrl_alpha"
        )
        p
    } else if (isActive) {
        0.82f
    } else {
        0f
    }

    val containerBg = when {
        isActive -> accentColor.copy(alpha = 0.22f)
        pressed -> accentColor.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val rimColor = when {
        isActive -> accentColor.copy(alpha = 0.62f * glowPulse)
        pressed -> accentColor.copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize.coerceAtLeast(48.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize + 8.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center
        ) {
            // Soft zero-blur radial bloom behind active/pressed controls
            if (isActive || pressed) {
                val bloomAlpha = if (pressed) 0.44f else 0.34f * glowPulse
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = bloomAlpha),
                                accentColor.copy(alpha = bloomAlpha * 0.32f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        ),
                        radius = size.minDimension / 2f,
                        center = center
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(visualSize)
                    .clip(CircleShape)
                    .background(containerBg)
                    .border(BorderStroke(1.dp, rimColor), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isActive) blendTowardWhite(accentColor, 0.28f) else tint,
                    modifier = Modifier.size(iconSize)
                )
            }
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

/**
 * Slim glowing liquid progress rail along the flat bottom edge of the compact pill.
 * Strictly inset inside the rounded capsule corners and cleanly clipped per wing so zero pixels
 * ever spill onto the curved corner clip or into the center camera no-go zone.
 */
@Composable
fun CompactWingProgressRail(
    progress: Float?,
    accentColor: Color,
    cutoutExclusionWidthDp: Float,
    isActive: Boolean,
    reducedMotion: Boolean,
    progressKey: String? = null,
    modifier: Modifier = Modifier
) {
    val targetProgress = (progress ?: 0f).coerceIn(0f, 1f)
    val smoothProgress = remember { Animatable(targetProgress) }
    LaunchedEffect(progressKey) {
        if (progress != null) {
            smoothProgress.snapTo(targetProgress)
        }
    }
    LaunchedEffect(targetProgress, progressKey, reducedMotion) {
        if (progress == null) return@LaunchedEffect
        // Snap immediately on large seeks or resets (>20% jump) to avoid backwards rewind glitches
        if (reducedMotion || abs(targetProgress - smoothProgress.value) > 0.20f) {
            smoothProgress.snapTo(targetProgress)
        } else {
            smoothProgress.animateTo(
                targetValue = targetProgress,
                animationSpec = AnimationEngine.floatProgressSpec(reducedMotion = false)
            )
        }
    }

    if (progress == null) return

    val shimmer = if (isActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "compact_rail_liquid")
        val s by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1750, easing = LinearEasing), RepeatMode.Restart),
            label = "compact_rail_phase"
        )
        s
    } else -1f
    val tipBright = remember(accentColor) { blendTowardWhite(accentColor, 0.58f) }
    val deepAccent = remember(accentColor) { darkenColor(accentColor, 0.68f) }
    val wingClipPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w < 24.dp.toPx() || h < 18.dp.toPx()) return@Canvas
        val railH = 2.6.dp.toPx()
        // Sit slightly above the bottom edge and well inside the flat section of the rounded pill corners.
        val y = h - railH - 2.6.dp.toPx()
        val horizPad = (h * 0.56f).coerceIn(18.dp.toPx(), 26.dp.toPx())
        val usableLeft = horizPad
        val usableRight = (w - horizPad).coerceAtLeast(usableLeft)
        val cutoutPx = if (cutoutExclusionWidthDp > 0f) (cutoutExclusionWidthDp + 6f).dp.toPx() else 0f
        val cx = w / 2f
        val animated = smoothProgress.value.coerceIn(0f, 1f)

        fun drawClippedWing(left: Float, wingLen: Float, fillLen: Float, activeGlow: Boolean) {
            if (wingLen <= 4.dp.toPx()) return
            val cr = CornerRadius(railH / 2f, railH / 2f)
            // Always draw subtle base track strictly inside the rounded wing
            drawRoundRect(
                color = accentColor.copy(alpha = 0.16f),
                topLeft = Offset(left, y),
                size = Size(wingLen, railH),
                cornerRadius = cr
            )
            if (fillLen <= 1f) return
            wingClipPath.reset()
            wingClipPath.addRoundRect(RoundRect(left, y, left + wingLen, y + railH, cr))
            clipPath(wingClipPath) {
                val waveShift = if (shimmer >= 0f) (0.5f + 0.5f * sin(shimmer * 2f * PI.toFloat())) else 0.5f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            deepAccent,
                            accentColor,
                            blendTowardWhite(accentColor, 0.25f + waveShift * 0.20f),
                            tipBright
                        ),
                        startX = left,
                        endX = left + fillLen
                    ),
                    topLeft = Offset(left, y),
                    size = Size(fillLen, railH)
                )
                if (activeGlow && shimmer >= 0f && fillLen > 6.dp.toPx()) {
                    val shimmerW = (fillLen * 0.42f).coerceAtLeast(8.dp.toPx())
                    val sx = left + shimmer * (fillLen + shimmerW) - shimmerW
                    val sLeft = sx.coerceIn(left, left + fillLen)
                    val sRight = (sx + shimmerW).coerceIn(left, left + fillLen)
                    if (sRight > sLeft + 1f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.72f),
                                    Color.Transparent
                                ),
                                startX = sLeft,
                                endX = sRight
                            ),
                            topLeft = Offset(sLeft, y),
                            size = Size(sRight - sLeft, railH)
                        )
                    }
                }
            }
            // Crisp tiny leading bead anchored inside the wing fill (never outside curved corners!)
            if (activeGlow && fillLen > railH * 1.4f && fillLen < wingLen - 1.dp.toPx()) {
                val beadX = (left + fillLen - railH * 0.4f).coerceIn(left + railH, left + wingLen - railH)
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = railH * 0.48f,
                    center = Offset(beadX, y + railH / 2f)
                )
            }
        }

        if (cutoutPx > 0f) {
            val leftEnd = (cx - cutoutPx / 2f).coerceAtLeast(usableLeft)
            val rightStart = (cx + cutoutPx / 2f).coerceAtMost(usableRight)
            val leftLen = (leftEnd - usableLeft).coerceAtLeast(0f)
            val rightLen = (usableRight - rightStart).coerceAtLeast(0f)
            val totalLen = (leftLen + rightLen).coerceAtLeast(1f)
            val filledTotal = animated * totalLen
            val leftFill = filledTotal.coerceIn(0f, leftLen)
            val rightFill = (filledTotal - leftLen).coerceIn(0f, rightLen)
            drawClippedWing(usableLeft, leftLen, leftFill, activeGlow = isActive && leftFill > 1f)
            drawClippedWing(rightStart, rightLen, rightFill, activeGlow = isActive && rightFill > 1f)
        } else {
            val totalLen = (usableRight - usableLeft).coerceAtLeast(1f)
            val fillW = (totalLen * animated).coerceIn(0f, totalLen)
            drawClippedWing(usableLeft, totalLen, fillW, activeGlow = isActive && fillW > 1f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlowBarHalo(
    left: Float,
    topY: Float,
    width: Float,
    tubeH: Float,
    radius: Float,
    accentColor: Color,
    alphaScale: Float
) {
    val bleedOuter = 4.5.dp.toPx()
    val bleedMid = 2.4.dp.toPx()
    val bleedInner = 1.1.dp.toPx()
    drawRoundRect(
        color = accentColor.copy(alpha = (0.12f * alphaScale).coerceIn(0f, 0.35f)),
        topLeft = Offset(left - bleedOuter * 0.45f, topY - bleedOuter),
        size = Size(width + bleedOuter * 0.9f, tubeH + bleedOuter * 2f),
        cornerRadius = CornerRadius(radius + bleedOuter, radius + bleedOuter)
    )
    drawRoundRect(
        color = accentColor.copy(alpha = (0.22f * alphaScale).coerceIn(0f, 0.48f)),
        topLeft = Offset(left - bleedMid * 0.35f, topY - bleedMid),
        size = Size(width + bleedMid * 0.7f, tubeH + bleedMid * 2f),
        cornerRadius = CornerRadius(radius + bleedMid, radius + bleedMid)
    )
    drawRoundRect(
        color = accentColor.copy(alpha = (0.34f * alphaScale).coerceIn(0f, 0.6f)),
        topLeft = Offset(left - bleedInner * 0.25f, topY - bleedInner),
        size = Size(width + bleedInner * 0.5f, tubeH + bleedInner * 2f),
        cornerRadius = CornerRadius(radius + bleedInner, radius + bleedInner)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidWaveCurrents(
    wavePathA: Path,
    wavePathB: Path,
    startX: Float,
    fillW: Float,
    topY: Float,
    tubeH: Float,
    phase: Float,
    highlightColor: Color
) {
    if (fillW < 8f) return
    val steps = 16
    val dx = fillW / steps
    val midY = topY + tubeH * 0.54f
    val ampA = tubeH * 0.22f
    val ampB = tubeH * 0.16f

    wavePathA.reset()
    wavePathB.reset()
    wavePathA.moveTo(startX, topY + tubeH)
    wavePathB.moveTo(startX, topY + tubeH)

    for (i in 0..steps) {
        val norm = i.toFloat() / steps
        val x = startX + i * dx
        val yA = midY + sin(phase * 1.4f + norm * 7.2f) * ampA
        val yB = (midY + tubeH * 0.14f) + cos(phase * 1.9f - norm * 5.6f) * ampB
        wavePathA.lineTo(x, yA)
        wavePathB.lineTo(x, yB)
    }
    wavePathA.lineTo(startX + fillW, topY + tubeH)
    wavePathA.close()
    wavePathB.lineTo(startX + fillW, topY + tubeH)
    wavePathB.close()

    drawPath(path = wavePathA, color = highlightColor.copy(alpha = 0.24f))
    drawPath(path = wavePathB, color = Color.White.copy(alpha = 0.16f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTubeSpecularHighlight(
    left: Float,
    topY: Float,
    width: Float,
    tubeH: Float
) {
    if (width < 4f) return
    val rimH = (tubeH * 0.28f).coerceAtLeast(1.2.dp.toPx())
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.44f), Color.Transparent),
            startY = topY,
            endY = topY + rimH
        ),
        topLeft = Offset(left + 1.dp.toPx(), topY + 0.5.dp.toPx()),
        size = Size((width - 2.dp.toPx()).coerceAtLeast(1f), rimH),
        cornerRadius = CornerRadius(rimH / 2f, rimH / 2f)
    )
}

private fun blendTowardWhite(color: Color, factor: Float): Color {
    val t = factor.coerceIn(0f, 1f)
    return Color(
        red = color.red + (1f - color.red) * t,
        green = color.green + (1f - color.green) * t,
        blue = color.blue + (1f - color.blue) * t,
        alpha = color.alpha
    )
}

private fun darkenColor(color: Color, factor: Float): Color {
    val t = factor.coerceIn(0f, 1f)
    return Color(
        red = color.red * t,
        green = color.green * t,
        blue = color.blue * t,
        alpha = color.alpha
    )
}
