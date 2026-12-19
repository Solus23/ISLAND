package com.example.dynamicisland.ui.island

import android.net.TrafficStats
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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

private val CatSprite = listOf(
    0 to -2, 3 to -2,
    0 to -1, 1 to -1, 2 to -1, 3 to -1,
    0 to 0, 3 to 0,
    1 to 1, 2 to 1
)

private val GhostSprite = listOf(
    1 to -2, 2 to -2,
    0 to -1, 1 to -1, 2 to -1, 3 to -1,
    0 to 0, 1 to 0, 2 to 0, 3 to 0,
    0 to 1, 2 to 1, 3 to 1
)

private val OrbSprite = listOf(
    1 to -1, 2 to -1,
    0 to 0, 1 to 0, 2 to 0, 3 to 0,
    1 to 1, 2 to 1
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
    speedMultiplier: Float = 1.0f
): Modifier = composed {
    if (!enabled || reducedMotion) return@composed this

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
            style = Stroke(width = 3f)
        )
        drawOutline(
            outline = outline,
            brush = sweepBrush,
            alpha = 0.96f,
            style = Stroke(width = 1.15f)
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
    modifier: Modifier = Modifier
) {
    if (!pixelMatrixEnabled && petStyle == NotchPetStyle.NONE) return

    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val wavePhase: Float
    val shimmerSweep: Float
    if (reducedMotion) {
        wavePhase = 0f
        shimmerSweep = -1f
    } else {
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
    }

    val subtlePoints = remember { ArrayList<Offset>(96) }
    val brightPoints = remember { ArrayList<Offset>(64) }

    Canvas(modifier = modifier.fillMaxSize()) {
        subtlePoints.clear()
        brightPoints.clear()

        val dotDiameter = 2.4.dp.toPx()
        if (pixelMatrixEnabled && !isIdleCollar) {
            val cols = 26
            val rows = 7
            val stepX = size.width / (cols + 1)
            val stepY = size.height / (rows + 1)

            for (c in 1..cols) {
                val normX = c.toFloat() / cols
                val x = c * stepX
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

        if (petStyle != NotchPetStyle.NONE) {
            val isJumping = !reducedMotion && (System.currentTimeMillis() - petJumpTick) < 420L
            val jumpOffset = if (isJumping) -2.8.dp.toPx() else 0f
            val bobY = if (reducedMotion) 0f else {
                sin(wavePhase * (if (isPetSleeping) 0.5f else 1.5f)) * 1.1.dp.toPx() + jumpOffset
            }
            val baseX = size.width * 0.72f
            val baseY = size.height * 0.60f + bobY
            val pStep = 2.0.dp.toPx()
            val sprite = when (petStyle) {
                NotchPetStyle.CYBER_CAT -> CatSprite
                NotchPetStyle.GHOST -> GhostSprite
                NotchPetStyle.ORB -> OrbSprite
                NotchPetStyle.NONE -> emptyList()
            }
            for ((dx, dy) in sprite) {
                brightPoints.add(Offset(baseX + dx * pStep, baseY + dy * pStep))
            }
            if (isPetWearingHeadphones && petStyle != NotchPetStyle.ORB) {
                brightPoints.add(Offset(baseX - pStep, baseY - pStep))
                brightPoints.add(Offset(baseX + 4 * pStep, baseY - pStep))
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
    modifier: Modifier = Modifier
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
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalInset)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("flip_clock_glance_chip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = timeLabel,
            color = CrystalWhite,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (speedKbps > 0) "$speedKbps KB/s" else "LIVE",
            color = accentColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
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
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalInset)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
            .padding(8.dp)
            .testTag("quick_calc_bar"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = expr.ifEmpty { "Quick Calc: 499*2" },
                color = CrystalWhite,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            if (result.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.25f))
                        .clickable { onCopyResult(result) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("quick_calc_copy_btn")
                ) {
                    Text(
                        text = "= $result (Copy)",
                        color = CrystalWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        val keys = listOf("7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-", "0", ".", "C", "+")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            keys.chunked(8).forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    rowKeys.forEach { k ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF1F2430))
                                .clickable {
                                    expr = if (k == "C") "" else (expr + k).take(16)
                                }
                                .padding(vertical = 5.dp),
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
