package com.example.dynamicisland.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.engine.AnimationEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared composition locals so companion UI controls (switches, buttons, power ring, dock)
 * automatically pick up the user's selected FX mode, speed, and reduced-motion preference
 * without cluttering every call site.
 */
val LocalAnimationFxMode = compositionLocalOf { AnimationFxMode.MAGICAL_SPARKLE }
val LocalReducedMotion = compositionLocalOf { false }
val LocalAnimationSpeed = compositionLocalOf { 1.0f }

private val NeonEmerald = Color(0xFF34D399)
private val NeonMagenta = Color(0xFFEC4899)
private val StarGold = Color(0xFFFDE68A)
private val AnimeCoral = Color(0xFFFB7185)
private val AnimeBlue = Color(0xFF60A5FA)

@Composable
fun rememberFxPhase(
    fxMode: AnimationFxMode,
    reducedMotion: Boolean,
    speedMultiplier: Float = 1.0f,
    cycleDurationMs: Int = 3600,
    label: String = "fx_phase"
): Float {
    if (reducedMotion || fxMode == AnimationFxMode.OFF) return 0f
    val transition = rememberInfiniteTransition(label = "${label}_transition")
    val scaledDuration = (cycleDurationMs / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt().coerceAtLeast(1000)
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = scaledDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = label
    )
    return phase
}

/**
 * Draws a strictly opaque-safe animated gradient border (zero blur, zero glass, zero translucency inside).
 * Keeps the rounded-rect outline stationary while rotating the sweep gradient shader around it.
 */
fun Modifier.animatedFxBorder(
    cornerRadius: Dp,
    fxMode: AnimationFxMode,
    accentColor: Color,
    baseBorderColor: Color,
    strokeWidth: Dp = 1.5.dp,
    intensity: Float = 0.75f,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f,
    shape: androidx.compose.ui.graphics.Shape? = null
): Modifier = composed {
    if (fxMode == AnimationFxMode.OFF || reducedMotion || intensity <= 0.02f) {
        return@composed this
    }
    val phase = rememberFxPhase(
        fxMode = fxMode,
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        cycleDurationMs = when (fxMode) {
            AnimationFxMode.NEON_GAMING -> 2600
            AnimationFxMode.ANIME_ENERGY -> 2200
            AnimationFxMode.MAGICAL_SPARKLE -> 3800
            AnimationFxMode.BUBBLY_CLEAN -> 4200
            AnimationFxMode.OFF -> 4000
        },
        label = "fx_border_phase"
    )

    val palette = remember(fxMode, accentColor, baseBorderColor) {
        fxPaletteFor(fxMode, accentColor, baseBorderColor)
    }
    val colorInts = remember(palette) {
        IntArray(palette.size) { palette[it].toArgb() }
    }
    val rotateMatrix = remember { android.graphics.Matrix() }

    this.drawWithContent {
        drawContent()
        val strokePx = strokeWidth.toPx()
        val half = strokePx / 2f
        val radiusPx = (cornerRadius.toPx() - half).coerceAtLeast(0f)
        val rectSize = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        )
        val topLeft = Offset(half, half)
        val angleDeg = phase * 360f
        val alpha = (0.48f + intensity.coerceIn(0f, 1f) * 0.52f).coerceIn(0.35f, 1f)

        rotateMatrix.setRotate(angleDeg, center.x, center.y)
        val rotatingBrush = object : ShaderBrush() {
            override fun createShader(size: Size): Shader {
                return android.graphics.SweepGradient(
                    size.width / 2f,
                    size.height / 2f,
                    colorInts,
                    null
                ).also { it.setLocalMatrix(rotateMatrix) }
            }
        }

        if (shape != null) {
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                brush = rotatingBrush,
                alpha = alpha,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = rotatingBrush,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                alpha = alpha,
                style = Stroke(width = strokePx)
            )
        }

        if (fxMode == AnimationFxMode.ANIME_ENERGY) {
            val shimmerX = size.width * ((phase * 1.5f) % 1.5f - 0.25f)
            val startX = (shimmerX - 20f).coerceIn(radiusPx, (size.width - radiusPx).coerceAtLeast(radiusPx))
            val endX = (shimmerX + 20f).coerceIn(radiusPx, (size.width - radiusPx).coerceAtLeast(radiusPx))
            if (endX > startX) {
                drawLine(
                    color = Color.White.copy(alpha = 0.42f * intensity.coerceIn(0f, 1f)),
                    start = Offset(startX, half),
                    end = Offset(endX, half),
                    strokeWidth = (strokePx * 1.3f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun fxPaletteFor(
    fxMode: AnimationFxMode,
    accentColor: Color,
    baseBorderColor: Color
): List<Color> = when (fxMode) {
    AnimationFxMode.NEON_GAMING -> listOf(
        ElectricCyan,
        OriginViolet,
        NeonMagenta,
        NeonEmerald,
        ElectricCyan
    )
    AnimationFxMode.ANIME_ENERGY -> listOf(
        baseBorderColor,
        AnimeBlue,
        ElectricCyan,
        Color.White,
        OriginViolet,
        AnimeCoral,
        baseBorderColor
    )
    AnimationFxMode.MAGICAL_SPARKLE -> listOf(
        baseBorderColor,
        StarGold,
        OriginViolet,
        ElectricCyan,
        NeonMagenta,
        baseBorderColor
    )
    AnimationFxMode.BUBBLY_CLEAN -> listOf(
        baseBorderColor,
        accentColor,
        baseBorderColor,
        OriginViolet,
        baseBorderColor
    )
    AnimationFxMode.OFF -> listOf(baseBorderColor, baseBorderColor)
}

private data class FxParticle(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val colorIndex: Int
)

private val StaticParticles = listOf(
    FxParticle(0.10f, 0.28f, 6.0f, 1.0f, 0.04f, 0),
    FxParticle(0.22f, 0.72f, 4.5f, 1.3f, 0.21f, 1),
    FxParticle(0.35f, 0.42f, 3.8f, 0.9f, 0.37f, 2),
    FxParticle(0.49f, 0.78f, 5.2f, 1.2f, 0.52f, 3),
    FxParticle(0.64f, 0.31f, 6.5f, 0.85f, 0.63f, 0),
    FxParticle(0.77f, 0.68f, 4.2f, 1.4f, 0.74f, 1),
    FxParticle(0.89f, 0.35f, 5.8f, 1.1f, 0.88f, 2),
    FxParticle(0.16f, 0.54f, 3.6f, 1.5f, 0.44f, 3),
    FxParticle(0.56f, 0.55f, 4.0f, 1.15f, 0.16f, 1),
    FxParticle(0.83f, 0.82f, 3.5f, 1.25f, 0.69f, 0),
    FxParticle(0.42f, 0.24f, 5.0f, 0.95f, 0.93f, 2),
    FxParticle(0.71f, 0.48f, 4.6f, 1.05f, 0.31f, 3)
)

/**
 * Lightweight GPU-friendly particle layer placed behind the live Dynamic Island preview pill
 * (strictly opaque-safe geometry: crisp 4-point stars, speed-lines, RGB micro-nodes, and ring bubbles).
 */
@Composable
fun MagicalParticleCanvas(
    fxMode: AnimationFxMode,
    accentColor: Color,
    reducedMotion: Boolean,
    speedMultiplier: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    if (fxMode == AnimationFxMode.OFF || reducedMotion) return

    val phase = rememberFxPhase(
        fxMode = fxMode,
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        cycleDurationMs = 4600,
        label = "magical_particles_phase"
    )
    val starPath = remember { Path() }
    val colors = remember(fxMode, accentColor) {
        when (fxMode) {
            AnimationFxMode.NEON_GAMING -> listOf(ElectricCyan, NeonEmerald, OriginViolet, NeonMagenta)
            AnimationFxMode.ANIME_ENERGY -> listOf(ElectricCyan, AnimeBlue, AnimeCoral, Color.White)
            AnimationFxMode.MAGICAL_SPARKLE -> listOf(StarGold, ElectricCyan, OriginViolet, NeonMagenta)
            AnimationFxMode.BUBBLY_CLEAN -> listOf(accentColor, ElectricCyan, OriginViolet, NeonEmerald)
            AnimationFxMode.OFF -> emptyList()
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val twoPi = (2.0 * PI).toFloat()

        when (fxMode) {
            AnimationFxMode.MAGICAL_SPARKLE -> {
                StaticParticles.forEach { p ->
                    val t = (phase * p.speedFactor + p.phaseOffset) % 1f
                    val twinkle = (0.5f + 0.5f * sin(t * twoPi * 2f)).coerceIn(0f, 1f)
                    val cx = p.xFrac * w + sin(t * twoPi) * 8.dp.toPx()
                    val cy = p.yFrac * h + cos(t * twoPi) * 6.dp.toPx()
                    val r = p.sizeDp.dp.toPx() * (0.45f + twinkle * 0.75f)
                    val c = colors[p.colorIndex % colors.size].copy(alpha = 0.25f + twinkle * 0.65f)
                    drawFourPointStar(starPath, Offset(cx, cy), r, c)
                }
            }

            AnimationFxMode.ANIME_ENERGY -> {
                // Expanding electric aura ring near the center-top pill anchor.
                val ringT = phase % 1f
                val ringRadius = (18f + ringT * 115f).dp.toPx()
                drawCircle(
                    color = ElectricCyan.copy(alpha = (1f - ringT) * 0.30f),
                    radius = ringRadius,
                    center = Offset(w * 0.5f, h * 0.18f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                val ringT2 = (phase + 0.5f) % 1f
                val ringRadius2 = (18f + ringT2 * 115f).dp.toPx()
                drawCircle(
                    color = OriginViolet.copy(alpha = (1f - ringT2) * 0.26f),
                    radius = ringRadius2,
                    center = Offset(w * 0.5f, h * 0.18f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                // Crisp diagonal speed-lines.
                for (i in 0 until 8) {
                    val p = StaticParticles[i]
                    val t = (phase * 1.8f + p.phaseOffset) % 1f
                    val sx = w * (1.15f - t * 1.35f)
                    val sy = p.yFrac * h
                    val len = (18f + p.sizeDp * 3.5f).dp.toPx()
                    val c = colors[p.colorIndex % colors.size].copy(alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.5f)
                    drawLine(
                        color = c,
                        start = Offset(sx, sy),
                        end = Offset(sx + len, sy - len * 0.22f),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            AnimationFxMode.NEON_GAMING -> {
                // Crisp gaming HUD corner accent brackets + floating RGB micro-nodes.
                val pulse = 0.5f + 0.5f * sin(phase * twoPi * 2f)
                val bLen = 18.dp.toPx()
                val pad = 12.dp.toPx()
                val stroke = 2.dp.toPx()
                val leftColor = lerpFx(ElectricCyan, NeonEmerald, pulse)
                val rightColor = lerpFx(OriginViolet, NeonMagenta, pulse)

                // Bottom-left bracket
                drawLine(leftColor, Offset(pad, h - pad), Offset(pad + bLen, h - pad), stroke, StrokeCap.Round)
                drawLine(leftColor, Offset(pad, h - pad), Offset(pad, h - pad - bLen), stroke, StrokeCap.Round)
                // Top-right bracket
                drawLine(rightColor, Offset(w - pad, pad), Offset(w - pad - bLen, pad), stroke, StrokeCap.Round)
                drawLine(rightColor, Offset(w - pad, pad), Offset(w - pad, pad + bLen), stroke, StrokeCap.Round)

                StaticParticles.forEach { p ->
                    val t = (phase * p.speedFactor + p.phaseOffset) % 1f
                    val cy = (1f - t) * h
                    val cx = p.xFrac * w
                    val sz = (p.sizeDp * 0.65f).dp.toPx()
                    val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.62f
                    val color = colors[p.colorIndex % colors.size].copy(alpha = alpha)
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - sz / 2f, cy - sz / 2f),
                        size = Size(sz, sz)
                    )
                }
            }

            AnimationFxMode.BUBBLY_CLEAN -> {
                // Gentle rising crisp opaque-ringed mini-bubbles (stroke rings only, zero blur).
                StaticParticles.forEach { p ->
                    val t = (phase * p.speedFactor + p.phaseOffset) % 1f
                    val cy = h * (1.05f - t * 1.15f)
                    val cx = p.xFrac * w + sin(t * twoPi * 2f) * 10.dp.toPx()
                    val r = (p.sizeDp * 0.95f).dp.toPx()
                    val fade = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                    val c = colors[p.colorIndex % colors.size].copy(alpha = fade * 0.55f)
                    drawCircle(
                        color = c,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    // Crisp inner highlight dot on bubble rim
                    drawCircle(
                        color = Color.White.copy(alpha = fade * 0.45f),
                        radius = (r * 0.22f).coerceAtLeast(1f),
                        center = Offset(cx - r * 0.32f, cy - r * 0.32f)
                    )
                }
            }

            AnimationFxMode.OFF -> Unit
        }
    }
}

/**
 * Smooth animated energy beam strip (used along the preview stage floor).
 */
@Composable
fun FxEnergyBeam(
    fxMode: AnimationFxMode,
    accentColor: Color,
    reducedMotion: Boolean,
    speedMultiplier: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val phase = rememberFxPhase(
        fxMode = fxMode,
        reducedMotion = reducedMotion,
        speedMultiplier = speedMultiplier,
        cycleDurationMs = 2800,
        label = "energy_beam_phase"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val beamColors = when (fxMode) {
            AnimationFxMode.NEON_GAMING -> listOf(Color.Transparent, ElectricCyan, NeonEmerald, NeonMagenta, Color.Transparent)
            AnimationFxMode.ANIME_ENERGY -> listOf(Color.Transparent, AnimeBlue, Color.White, AnimeCoral, Color.Transparent)
            AnimationFxMode.MAGICAL_SPARKLE -> listOf(Color.Transparent, StarGold, OriginViolet, ElectricCyan, Color.Transparent)
            AnimationFxMode.BUBBLY_CLEAN, AnimationFxMode.OFF -> listOf(Color.Transparent, accentColor, OriginViolet, Color.Transparent)
        }
        val offset = if (reducedMotion || fxMode == AnimationFxMode.OFF) 0f else (phase * 2f - 1f) * w * 0.45f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = beamColors,
                startX = offset,
                endX = w + offset
            )
        )
    }
}

/**
 * One-shot expanding star & ring burst when a key control (like Power or notification arrival) triggers.
 */
@Composable
fun TapBurstOverlay(
    triggerKey: Any?,
    fxMode: AnimationFxMode,
    accentColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (fxMode == AnimationFxMode.OFF || reducedMotion) return
    val progress = remember { Animatable(1f) }
    val starPath = remember { Path() }

    LaunchedEffect(triggerKey) {
        if (triggerKey != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 520))
        }
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier) {
        val fade = (1f - p).coerceIn(0f, 1f)
        val maxR = minOf(size.width, size.height) * 0.56f
        val r = maxR * (0.35f + p * 0.72f)
        drawCircle(
            color = accentColor.copy(alpha = fade * 0.7f),
            radius = r,
            center = center,
            style = Stroke(width = (3f * fade).dp.toPx())
        )
        val sparkCount = if (fxMode == AnimationFxMode.ANIME_ENERGY) 8 else 6
        for (i in 0 until sparkCount) {
            val angle = (i.toFloat() / sparkCount) * 2f * PI.toFloat() + p * 0.6f
            val dist = r * (0.85f + (i % 2) * 0.22f)
            val pos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist)
            val sparkColor = when (fxMode) {
                AnimationFxMode.NEON_GAMING -> if (i % 2 == 0) NeonEmerald else NeonMagenta
                AnimationFxMode.ANIME_ENERGY -> if (i % 2 == 0) Color.White else ElectricCyan
                AnimationFxMode.MAGICAL_SPARKLE -> if (i % 2 == 0) StarGold else OriginViolet
                else -> accentColor
            }.copy(alpha = fade * 0.92f)
            drawFourPointStar(starPath, pos, (5.5f * fade + 1.5f).dp.toPx(), sparkColor)
        }
    }
}

/**
 * Playful staggered bubbly pop-in wrapper for dashboard cards and hero tiles.
 */
@Composable
fun BubblyEntrance(
    delayMs: Int = 0,
    reducedMotion: Boolean = LocalReducedMotion.current,
    speedMultiplier: Float = LocalAnimationSpeed.current,
    content: @Composable () -> Unit
) {
    if (reducedMotion) {
        content()
        return
    }
    val scale = remember { Animatable(0.92f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
        alpha.animateTo(1f, tween(durationMillis = (180 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt()))
    }
    LaunchedEffect(Unit) {
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
        scale.animateTo(1f, AnimationEngine.bubblyScaleSpring(false, speedMultiplier))
    }

    Box(
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        }
    ) {
        content()
    }
}

private fun DrawScope.drawFourPointStar(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.28f
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + inner, center.y - inner)
    path.lineTo(center.x + radius, center.y)
    path.lineTo(center.x + inner, center.y + inner)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - inner, center.y + inner)
    path.lineTo(center.x - radius, center.y)
    path.lineTo(center.x - inner, center.y - inner)
    path.close()
    drawPath(path = path, color = color)
}

private fun lerpFx(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = 1f
    )
}
