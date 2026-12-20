package com.example.dynamicisland.ui.island

import android.net.TrafficStats
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalInset
import com.example.ui.theme.CrystalWhite
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val RgbHaloColors = intArrayOf(
    Color(0xFFFF2A85).toArgb(),
    Color(0xFF8B5CF6).toArgb(),
    Color(0xFF06B6D4).toArgb(),
    Color(0xFF10B981).toArgb(),
    Color(0xFFF59E0B).toArgb(),
    Color(0xFFFF2A85).toArgb()
)

private val DefaultBeatBands = listOf(0.55f, 0.85f, 0.65f, 0.92f, 0.48f)

/**
 * Dual-layer 1px rotating circular RGB neon stroke tracing the exact pill or collar outline.
 * Uses a rotating SweepGradient shader matrix so the outline itself stays razor-sharp and stationary.
 */
fun Modifier.dualRgbCircularBorder(
    shape: Shape,
    enabled: Boolean,
    reducedMotion: Boolean,
    speedMultiplier: Float = 1.0f,
    strokeWidthPx: Float = 1.5f
): Modifier = composed {
    if (!enabled || reducedMotion || strokeWidthPx <= 0.05f) return@composed this

    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val duration = (2600 / clampedSpeed).toInt().coerceAtLeast(1100)
    val infinite = rememberInfiniteTransition(label = "rgb_halo_border")
    val rgbAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_halo_angle"
    )
    val rotateMatrix = remember { android.graphics.Matrix() }
    val clampedStroke = strokeWidthPx.coerceIn(0.5f, 10f)

    this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        rotateMatrix.setRotate(rgbAngle, center.x, center.y)
        val sweepBrush = object : ShaderBrush() {
            override fun createShader(size: Size): Shader {
                return android.graphics.SweepGradient(
                    size.width / 2f,
                    size.height / 2f,
                    RgbHaloColors,
                    null
                ).also { it.setLocalMatrix(rotateMatrix) }
            }
        }
        drawOutline(
            outline = outline,
            brush = sweepBrush,
            alpha = 0.34f,
            style = Stroke(width = clampedStroke + 1.5f)
        )
        drawOutline(
            outline = outline,
            brush = sweepBrush,
            alpha = 0.96f,
            style = Stroke(width = clampedStroke)
        )
    }
}

/**
 * Batched LED dot-matrix animation + reactive Pixel Notch Pet rendered inside the opaque #000000 pill.
 * Zero blur, zero glass — pure crisp drawPoints dots.
 */
@Composable
fun BatchedPixelMatrixCanvas(
    accentColor: Color,
    isIdleCollar: Boolean,
    petStyle: NotchPetStyle,
    isPetWearingHeadphones: Boolean,
    isPetSleeping: Boolean,
    petJumpTick: Long,
    isRinging: Boolean,
    isActiveAudio: Boolean,
    pixelMatrixEnabled: Boolean,
    reducedMotion: Boolean,
    speedMultiplier: Float = 1.0f,
    transferFraction: Float? = null,
    cutoutExclusionWidthDp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val shouldShowPet = isIdleCollar && petStyle != NotchPetStyle.NONE
    val shouldDrawMatrix = pixelMatrixEnabled && !isIdleCollar
    val petAlpha by animateFloatAsState(
        targetValue = if (shouldShowPet) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 80 else 220,
            easing = FastOutSlowInEasing
        ),
        label = "pixel_pet_alpha"
    )
    val shouldAnimatePet = shouldShowPet && !reducedMotion
    val needsWaveLoop = !reducedMotion && (shouldDrawMatrix || shouldAnimatePet)

    if (!shouldDrawMatrix && !shouldShowPet && petAlpha <= 0.01f) return

    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val wavePhase: Float
    val shimmerSweep: Float
    val patrolProgress: Float
    if (needsWaveLoop) {
        val infinite = rememberInfiniteTransition(label = "pixel_matrix_loop")
        val wave by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1350 / clampedSpeed).toInt().coerceAtLeast(700),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "pixel_wave_phase"
        )
        val shimmer by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (1900 / clampedSpeed).toInt().coerceAtLeast(900),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pixel_shimmer_sweep"
        )
        wavePhase = wave
        shimmerSweep = shimmer
    } else {
        wavePhase = 0f
        shimmerSweep = -1f
    }

    var petFrameTick by remember { mutableIntStateOf(0) }
    val patrolTracker = remember { FloatArray(2) { i -> if (i == 0) 0.5f else 1f } } // [0]=lastProgress, [1]=facingRight(1/0)

    LaunchedEffect(shouldAnimatePet, isPetSleeping, clampedSpeed) {
        if (!shouldAnimatePet) return@LaunchedEffect
        val frameDelayMs = if (isPetSleeping) 380L else (175f / clampedSpeed).toLong().coerceIn(95L, 280L)
        while (true) {
            delay(frameDelayMs)
            petFrameTick = (petFrameTick + 1) % 10_000
        }
    }

    if (shouldAnimatePet) {
        val patrolInfinite = rememberInfiniteTransition(label = "pixel_pet_patrol")
        val patrol by patrolInfinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (5600 / clampedSpeed).toInt().coerceAtLeast(3000),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pixel_pet_patrol_x"
        )
        patrolProgress = patrol
    } else {
        patrolProgress = 0.5f
    }

    val subtlePoints = remember { ArrayList<Offset>(96) }
    val brightPoints = remember { ArrayList<Offset>(64) }

    Canvas(modifier = modifier.fillMaxSize()) {
        subtlePoints.clear()
        brightPoints.clear()

        val dotDiameter = 2.4.dp.toPx()
        val cutoutPx = cutoutExclusionWidthDp.dp.toPx()
        val centerX = size.width / 2f
        val cutoutLeft = centerX - cutoutPx / 2f
        val cutoutRight = centerX + cutoutPx / 2f

        if (shouldDrawMatrix) {
            val cols = 26
            val rows = 7
            val stepX = size.width / (cols + 1)
            val stepY = size.height / (rows + 1)

            for (c in 1..cols) {
                val normX = c.toFloat() / cols
                val x = c * stepX
                // Never draw LED dots inside the camera cutout no-go zone
                if (cutoutPx > 0f && x >= cutoutLeft && x <= cutoutRight) continue
                val bandVal = DefaultBeatBands[c % DefaultBeatBands.size]
                val audioWave = if (isActiveAudio) {
                    (0.35f + 0.65f * bandVal * abs(sin(wavePhase + normX * 8f))).coerceIn(0.2f, 1f)
                } else {
                    0.25f + 0.25f * sin(wavePhase + normX * 5f)
                }
                for (r in 1..rows) {
                    val normY = r.toFloat() / rows
                    val y = r * stepY
                    val isBorderPixel = r == 1 || r == rows || c <= 2 || c >= cols - 1
                    val isProgressFill = transferFraction != null && normX <= transferFraction && r >= rows - 1
                    val isWavePixel = isActiveAudio && abs(normY - 0.5f) <= (audioWave * 0.44f) &&
                        (c <= 4 || c >= cols - 3)
                    if (!isBorderPixel && !isProgressFill && !isWavePixel) continue
                    val shimmerHit = abs(normX - shimmerSweep) < 0.16f
                    if (isProgressFill || isWavePixel || shimmerHit) {
                        brightPoints.add(Offset(x, y))
                    } else {
                        subtlePoints.add(Offset(x, y))
                    }
                }
            }
        }

        val pulseFactor = if (isRinging && !reducedMotion) (0.55f + 0.45f * sin(wavePhase * 2.2f)) else 1f
        if (subtlePoints.isNotEmpty()) {
            drawPoints(
                points = subtlePoints,
                pointMode = PointMode.Points,
                color = accentColor.copy(alpha = 0.24f * pulseFactor),
                strokeWidth = dotDiameter,
                cap = StrokeCap.Round
            )
        }
        if (brightPoints.isNotEmpty()) {
            drawPoints(
                points = brightPoints,
                pointMode = PointMode.Points,
                color = accentColor.copy(alpha = 0.86f * pulseFactor),
                strokeWidth = dotDiameter * 1.12f,
                cap = StrokeCap.Round
            )
        }

        if (petStyle != NotchPetStyle.NONE && petAlpha > 0.01f) {
            if (shouldAnimatePet && abs(patrolProgress - patrolTracker[0]) > 0.0005f) {
                patrolTracker[1] = if (patrolProgress >= patrolTracker[0]) 1f else 0f
                patrolTracker[0] = patrolProgress
            }
            val facingRightNow = if (isPetSleeping) true else (patrolTracker[1] > 0.5f)
            val isJumping = !reducedMotion && (System.currentTimeMillis() - petJumpTick) < 420L
            val jumpOffset = if (isJumping) -2.4.dp.toPx() else 0f
            val gridW = PixelPetSprites.gridWidth(petStyle)
            val gridH = PixelPetSprites.gridHeight(petStyle)
            val maxPetHeightPx = (size.height - 6.dp.toPx()).coerceAtLeast(16.dp.toPx())
            val availableWingW = if (cutoutPx > 0f) {
                (size.width - cutoutRight - 10.dp.toPx()).coerceAtLeast(18.dp.toPx())
            } else {
                (size.width - 20.dp.toPx()).coerceAtLeast(24.dp.toPx())
            }
            val pixelSizeByH = maxPetHeightPx / gridH.coerceAtLeast(1)
            val pixelSizeByW = availableWingW / gridW.coerceAtLeast(1)
            val pixelSizePx = minOf(pixelSizeByH, pixelSizeByW, 2.2.dp.toPx()).coerceAtLeast(1.1.dp.toPx())
            val spriteW = gridW * pixelSizePx
            val spriteH = gridH * pixelSizePx

            val safeMarginX = 8.dp.toPx()
            val (minX, maxX) = if (cutoutPx > 0f) {
                // Keep Notch Pet strictly in the safe right wing outside the physical camera lens
                val wingStart = (cutoutRight + 3.dp.toPx()).coerceAtMost((size.width - spriteW - 4.dp.toPx()).coerceAtLeast(0f))
                val wingEnd = (size.width - safeMarginX - spriteW).coerceAtLeast(wingStart)
                wingStart to wingEnd
            } else {
                val m = safeMarginX.coerceAtMost(((size.width - spriteW) * 0.5f).coerceAtLeast(0f))
                m to (size.width - safeMarginX - spriteW).coerceAtLeast(m)
            }
            val floatBob = if (reducedMotion) 0f else {
                when (petStyle) {
                    NotchPetStyle.GHOST -> sin(wavePhase * 1.15f) * 1.4.dp.toPx()
                    NotchPetStyle.CYBER_CAT -> if (isPetSleeping) 0f else sin(wavePhase * 2.0f) * 0.45.dp.toPx()
                    NotchPetStyle.ORB -> sin(wavePhase * 1.4f) * 1.1.dp.toPx()
                    NotchPetStyle.NONE -> 0f
                }
            }
            val baseX = minX + (maxX - minX) * patrolProgress
            val baseY = ((size.height - spriteH) * 0.5f + floatBob + jumpOffset)
                .coerceIn(1.dp.toPx(), (size.height - spriteH - 1.dp.toPx()).coerceAtLeast(1.dp.toPx()))

            with(PixelPetSprites) {
                drawPetSprite(
                    petStyle = petStyle,
                    topLeftPx = Offset(baseX, baseY),
                    pixelSizePx = pixelSizePx,
                    frameIndex = if (reducedMotion) 0 else petFrameTick,
                    facingRight = facingRightNow,
                    isSleeping = isPetSleeping,
                    isJumping = isJumping,
                    wearingHeadphones = isPetWearingHeadphones,
                    accentColor = accentColor,
                    alpha = petAlpha
                )
            }
        }
    }
}

/**
 * Crisp 5-bar retro pixel audio visualizer adapted from DYNAMIC_ISLAND.
 */
@Composable
fun PixelEqualizerBars(
    accentColor: Color,
    isPlaying: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val wavePhase = if (animate && isPlaying) {
        val infinite = rememberInfiniteTransition(label = "pixel_eq")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pixel_eq_phase"
        )
        p
    } else {
        0.9f
    }

    Canvas(
        modifier = modifier
            .size(width = 22.dp, height = 14.dp)
            .testTag("compact_audio_waveform")
    ) {
        val barCount = 5
        val barW = size.width / (barCount * 2f)
        for (i in 0 until barCount) {
            val band = DefaultBeatBands[i]
            val amp = if (isPlaying) {
                (0.24f + 0.76f * band * abs(sin(wavePhase + i * 1.15f))).coerceIn(0.22f, 1f)
            } else {
                0.22f
            }
            val barH = size.height * amp
            val left = i * barW * 2f + barW * 0.5f
            val top = (size.height - barH) / 2f
            drawLine(
                color = accentColor,
                start = Offset(left, top + barH),
                end = Offset(left, top),
                strokeWidth = barW,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Live monospace Flip Clock + real TrafficStats KB/s speed glance pill chip.
 */
@Composable
fun FlipClockGlanceChip(
    accentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var timeLabel by remember { mutableStateOf(formatClockNow()) }
    var speedKbps by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var lastBytes = readTotalTrafficBytes()
        while (true) {
            delay(1000L)
            timeLabel = formatClockNow()
            val curBytes = readTotalTrafficBytes()
            if (curBytes >= lastBytes && lastBytes > 0L) {
                speedKbps = ((curBytes - lastBytes) / 1024L).toInt().coerceAtLeast(0)
            }
            lastBytes = curBytes
        }
    }

    Row(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalInset)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 4.dp else 6.dp)
            .testTag("flip_clock_glance_chip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.spacedBy(6.dp) else Arrangement.SpaceBetween
    ) {
        Text(
            text = timeLabel,
            color = CrystalWhite,
            fontSize = if (compact) 11.sp else 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = if (speedKbps > 0) "$speedKbps KB/s" else "LIVE",
            color = accentColor,
            fontSize = if (compact) 10.sp else 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

private fun formatClockNow(): String =
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

private fun readTotalTrafficBytes(): Long {
    val rx = TrafficStats.getTotalRxBytes()
    val tx = TrafficStats.getTotalTxBytes()
    return if (rx >= 0L && tx >= 0L) rx + tx else 0L
}

/**
 * Compact opaque-dark inline calculator bar adapted from DYNAMIC_ISLAND's Quick Hub.
 */
@Composable
fun QuickCalcBar(
    accentColor: Color,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expr by remember { mutableStateOf("") }
    val result = remember(expr) { evalSimpleMath(expr) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CharcoalInset)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("quick_calc_bar"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = expr.ifEmpty { "Quick Calc: 499*2" },
                color = CrystalWhite,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            if (result.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.25f))
                        .clickable { onCopyResult(result) }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("quick_calc_copy_btn")
                ) {
                    Text(
                        text = "= $result (Copy)",
                        color = CrystalWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        val keys = listOf("7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-", "0", ".", "C", "+")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            keys.chunked(8).forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    rowKeys.forEach { k ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1F2430))
                                .clickable {
                                    expr = if (k == "C") "" else (expr + k).take(16)
                                }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = k,
                                color = CrystalWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun evalSimpleMath(input: String): String {
    if (input.isBlank()) return ""
    return try {
        val opIdx = input.indexOfAny(charArrayOf('+', '-', '*', '/'), startIndex = 1)
        if (opIdx <= 0 || opIdx >= input.lastIndex) return ""
        val a = input.substring(0, opIdx).toDouble()
        val b = input.substring(opIdx + 1).toDouble()
        val ans = when (input[opIdx]) {
            '+' -> a + b
            '-' -> a - b
            '*' -> a * b
            '/' -> if (b != 0.0) a / b else return "Err"
            else -> return ""
        }
        if (ans % 1.0 == 0.0) ans.toLong().toString() else String.format(Locale.US, "%.2f", ans)
    } catch (_: Exception) {
        ""
    }
}
