package com.example.dynamicisland.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, opaque-AMOLED, zero-blur visual effect overlay driven by [AnimationEventManager.activeQueue].
 * Renders the highest-priority active Animation Studio rule directly around/inside the real Dynamic Island pill
 * (supporting effects 43–49, 67–70, and 107–123) while strictly honoring reduced-motion & performance scaling.
 */
@Composable
fun StudioEffectOverlay(
    activeQueue: List<QueuedAnimationPlayback>,
    accentColor: Color,
    reducedMotion: Boolean,
    cutoutExclusionWidthDp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val active = activeQueue.firstOrNull() ?: return
    val progress = remember(active.queuedAtMs, active.ruleId) { Animatable(0f) }

    LaunchedEffect(active.queuedAtMs, active.ruleId, active.effectiveDurationMs, reducedMotion) {
        progress.snapTo(0f)
        val duration = if (reducedMotion) 180 else active.effectiveDurationMs.coerceIn(180, 2400)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing)
        )
    }

    val p = progress.value
    if (p >= 1f) return

    val fade = (1f - p).coerceIn(0f, 1f) * active.intensity.coerceIn(0.15f, 1f)
    val effectColor = when (active.effectId) {
        "charging_pulse", "liquid_battery_fill", "energy_cable_flow", "energy_charging", "full_battery_celebration", "battery_number_flip", "charging_time_reveal" -> Color(0xFF22C55E)
        "bluetooth_connection", "device_pairing", "earbuds_battery", "network_connection" -> Color(0xFF38BDF8)
        "alarm_wakeup" -> Color(0xFFF59E0B)
        "focus_mode_transition" -> Color(0xFFA78BFA)
        "recording_state" -> Color(0xFFEF4444)
        "hotspot_sharing" -> Color(0xFFFB923C)
        "location_activity" -> Color(0xFF10B981)
        "app_installation" -> Color(0xFF60A5FA)
        else -> accentColor
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val corner = (h / 2f).coerceAtMost(32.dp.toPx())
        val strokePx = (1.5.dp.toPx() * active.scale.coerceIn(0.7f, 1.8f))

        when {
            reducedMotion || active.isReducedFallback -> {
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.7f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokePx)
                )
            }
            active.effectId == "liquid_battery_fill" || active.effectId == "fullscreen_journey" -> {
                val fillW = w * p.coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            effectColor.copy(alpha = fade * 0.34f),
                            effectColor.copy(alpha = fade * 0.14f)
                        ),
                        startX = (fillW - w * 0.45f).coerceAtLeast(0f),
                        endX = fillW
                    ),
                    size = Size(fillW, h)
                )
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.65f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokePx)
                )
            }
            active.effectId == "energy_cable_flow" || active.effectId == "digital_teleport" -> {
                val dots = 6
                val travel = if (active.direction == AnimationDirection.RIGHT_TO_LEFT) 1f - p else p
                for (i in 0 until dots) {
                    val frac = ((i.toFloat() / dots) + travel) % 1f
                    val x = frac * w
                    drawCircle(
                        color = effectColor.copy(alpha = fade * 0.85f),
                        radius = 2.4.dp.toPx(),
                        center = Offset(x, h - 4.dp.toPx())
                    )
                }
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.45f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokePx)
                )
            }
            active.effectId == "full_battery_celebration" -> {
                val cx = w / 2f
                val cy = h / 2f
                val radius = (h * 0.4f) + (w * 0.42f * p)
                for (i in 0 until 8) {
                    val angle = (i * (PI / 4.0)) + (p * PI * 0.5)
                    val px = cx + (cos(angle) * radius).toFloat()
                    val py = cy + (sin(angle) * (radius * 0.36f)).toFloat()
                    drawCircle(
                        color = effectColor.copy(alpha = fade * 0.9f),
                        radius = 2.6.dp.toPx() * (1f - p * 0.5f),
                        center = Offset(px.coerceIn(0f, w), py.coerceIn(0f, h))
                    )
                }
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.85f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokePx * 1.25f)
                )
            }
            active.effectId == "bluetooth_connection" || active.effectId == "hotspot_sharing" || active.effectId == "device_pairing" -> {
                val cx = w / 2f
                val cy = h / 2f
                val r1 = (h * 0.35f) + (w * 0.32f * p)
                val r2 = ((h * 0.35f) + (w * 0.22f * ((p + 0.35f) % 1f)))
                drawCircle(
                    color = effectColor.copy(alpha = fade * 0.65f),
                    radius = r1,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx)
                )
                drawCircle(
                    color = effectColor.copy(alpha = fade * 0.40f),
                    radius = r2,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx * 0.8f)
                )
            }
            active.effectId == "rotation_morph" || active.effectId == "card_folding" || active.effectId == "liquid_blob" -> {
                val sweep = 120f + 220f * p
                drawArc(
                    color = effectColor.copy(alpha = fade * 0.85f),
                    startAngle = p * 360f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size((w - 4.dp.toPx()).coerceAtLeast(1f), (h - 4.dp.toPx()).coerceAtLeast(1f)),
                    style = Stroke(width = strokePx * 1.1f)
                )
            }
            active.effectId == "network_connection" || active.effectId == "app_installation" || active.effectId == "location_activity" || active.effectId == "edge_slide" -> {
                val bandW = w * 0.3f
                val startX = -bandW + ((w + bandW * 2f) * p)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, effectColor.copy(alpha = fade * 0.36f), Color.Transparent),
                        startX = startX,
                        endX = startX + bandW
                    ),
                    size = Size(w, h)
                )
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.6f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = strokePx)
                )
            }
            else -> {
                // Charging Pulse, Ambient Pulse, Alarm Wake-up, Focus Mode, Recording State, Touch/Energy
                val pulseWidth = strokePx * (1f + sin(p * PI).toFloat() * 0.9f)
                drawRoundRect(
                    color = effectColor.copy(alpha = fade * 0.9f),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = pulseWidth)
                )
            }
        }
        // Keep the physical camera cutout no-go zone completely clear of overlays
        val cutoutPx = cutoutExclusionWidthDp.dp.toPx()
        if (cutoutPx > 0f) {
            val left = (w - cutoutPx) / 2f
            drawRect(
                color = Color.Black,
                topLeft = Offset(left, 0f),
                size = Size(cutoutPx, h)
            )
        }
    }
}
