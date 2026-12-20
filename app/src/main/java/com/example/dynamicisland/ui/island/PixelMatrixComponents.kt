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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalInset
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.SpaceMonoFamily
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
 * Sleek, compact, always-on Pixel Flow Ribbon + reactive Pixel Notch Pet rendered inside
 * the opaque #000000 pill. Zero blur, zero overlap:
 *  - Top rim lane carries a gentle flowing aurora pixel ribbon on both idle and active pills.
 *  - Bottom rim lane carries a mirrored ribbon ONLY when [hasBottomProgressRail] is false so
 *    it never collides with CompactWingProgressRail.
 *  - Camera cutout no-go zone is strictly skipped with a 2.dp safety cushion.
 *  - Center content & Notch Pet stay cleanly inside the reserved inner vertical band.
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
    hasBottomProgressRail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shouldShowPet = isIdleCollar && petStyle != NotchPetStyle.NONE
    val shouldDrawRibbon = pixelMatrixEnabled
    val petAlpha by animateFloatAsState(
        targetValue = if (shouldShowPet) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 80 else 220,
            easing = FastOutSlowInEasing
        ),
        label = "pixel_pet_alpha"
    )
    val shouldAnimatePet = shouldShowPet && !reducedMotion
    val needsWaveLoop = !reducedMotion && (shouldDrawRibbon || shouldAnimatePet)

    if (!shouldDrawRibbon && !shouldShowPet && petAlpha <= 0.01f) return

    val clampedSpeed = speedMultiplier.coerceIn(0.6f, 1.8f)
    val flowPhase: Float
    val pulsePhase: Float
    val patrolProgress: Float
    if (needsWaveLoop) {
        val infinite = rememberInfiniteTransition(label = "pixel_flow_ribbon_loop")
        val flow by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((if (isActiveAudio || isRinging) 1700 else 2900) / clampedSpeed).toInt().coerceAtLeast(900),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "pixel_flow_phase"
        )
        val pulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (2100 / clampedSpeed).toInt().coerceAtLeast(950),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "pixel_pulse_phase"
        )
        flowPhase = flow
        pulsePhase = pulse
    } else {
        flowPhase = 0.25f
        pulsePhase = 0f
    }

    var petFrameTick by remember { mutableIntStateOf(0) }
    val patrolTracker = remember { FloatArray(2) { i -> if (i == 0) 0.5f else 1f } }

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

    val dimAccentPoints = remember { ArrayList<Offset>(64) }
    val brightAccentPoints = remember { ArrayList<Offset>(32) }
    val violetTrailPoints = remember { ArrayList<Offset>(32) }
    val sparkleHeadPoints = remember { ArrayList<Offset>(16) }

    Canvas(modifier = modifier.fillMaxSize()) {
        dimAccentPoints.clear()
        brightAccentPoints.clear()
        violetTrailPoints.clear()
        sparkleHeadPoints.clear()

        val cutoutPx = cutoutExclusionWidthDp.dp.toPx()
        val cutoutPad = if (cutoutPx > 0f) 2.5.dp.toPx() else 0f
        val centerX = size.width / 2f
        val cutoutLeft = centerX - cutoutPx / 2f - cutoutPad
        val cutoutRight = centerX + cutoutPx / 2f + cutoutPad

        if (shouldDrawRibbon) {
            val edgePadX = 15.dp.toPx()
            val usableW = (size.width - edgePadX * 2f).coerceAtLeast(16.dp.toPx())
            val pitch = 5.6.dp.toPx()
            val pixelCount = (usableW / pitch).toInt().coerceIn(8, 36)
            val topY = 2.6.dp.toPx()
            val bottomY = (size.height - 2.6.dp.toPx()).coerceAtLeast(topY + 4.dp.toPx())
            val drawBottomRibbon = !hasBottomProgressRail
            val ringFactor = if (isRinging && !reducedMotion) (0.6f + 0.4f * sin(pulsePhase * 2.5f)) else 1f
            val packetA = flowPhase
            val packetB = (flowPhase + 0.52f) % 1f
            val idleDimScale = if (isIdleCollar) 0.72f else 1.0f

            for (i in 0..pixelCount) {
                val normX = i.toFloat() / pixelCount.coerceAtLeast(1)
                val x = edgePadX + normX * usableW
                // Strictly stay outside camera cutout no-go zone
                if (cutoutPx > 0f && x in cutoutLeft..cutoutRight) continue

                val distA = circularDist(normX, packetA)
                val distB = circularDist(normX, packetB)
                val reverseNormX = 1f - normX
                val revDistA = circularDist(reverseNormX, packetA)

                // Top rim packet flow (left -> right)
                val isProgressLit = transferFraction != null && normX <= transferFraction
                val waveLift = if (isActiveAudio && !reducedMotion) {
                    (sin(pulsePhase * 1.8f + normX * 9f) * 0.75.dp.toPx())
                } else 0f
                val ty = (topY + waveLift).coerceIn(1.8.dp.toPx(), 4.2.dp.toPx())

                when {
                    distA < 0.045f || (isActiveAudio && distB < 0.038f) -> sparkleHeadPoints.add(Offset(x, ty))
                    distA < 0.13f || isProgressLit -> brightAccentPoints.add(Offset(x, ty))
                    distB < 0.16f -> violetTrailPoints.add(Offset(x, ty))
                    else -> dimAccentPoints.add(Offset(x, ty))
                }

                // Bottom rim packet flow (right -> left) — only when no progress rail occupies bottom lane
                if (drawBottomRibbon) {
                    val by = (bottomY - waveLift).coerceIn((size.height - 4.2.dp.toPx()).coerceAtLeast(ty + 6.dp.toPx()), size.height - 1.8.dp.toPx())
                    when {
                        revDistA < 0.045f -> sparkleHeadPoints.add(Offset(x, by))
                        revDistA < 0.13f || isProgressLit -> brightAccentPoints.add(Offset(x, by))
                        circularDist(reverseNormX, packetB) < 0.16f -> violetTrailPoints.add(Offset(x, by))
                        else -> dimAccentPoints.add(Offset(x, by))
                    }
                }
            }

            val basePixel = if (isIdleCollar) 1.75.dp.toPx() else 2.0.dp.toPx()
            if (dimAccentPoints.isNotEmpty()) {
                drawPoints(
                    points = dimAccentPoints,
                    pointMode = PointMode.Points,
                    color = accentColor.copy(alpha = 0.22f * idleDimScale * ringFactor),
                    strokeWidth = basePixel,
                    cap = StrokeCap.Square
                )
            }
            if (violetTrailPoints.isNotEmpty()) {
                drawPoints(
                    points = violetTrailPoints,
                    pointMode = PointMode.Points,
                    color = OriginViolet.copy(alpha = (if (isIdleCollar) 0.56f else 0.78f) * ringFactor),
                    strokeWidth = basePixel * 1.15f,
                    cap = StrokeCap.Square
                )
            }
            if (brightAccentPoints.isNotEmpty()) {
                drawPoints(
                    points = brightAccentPoints,
                    pointMode = PointMode.Points,
                    color = accentColor.copy(alpha = (if (isIdleCollar) 0.74f else 0.96f) * ringFactor),
                    strokeWidth = basePixel * 1.25f,
                    cap = StrokeCap.Square
                )
            }
            if (sparkleHeadPoints.isNotEmpty()) {
                drawPoints(
                    points = sparkleHeadPoints,
                    pointMode = PointMode.Points,
                    color = accentColor.copy(alpha = 0.40f * ringFactor),
                    strokeWidth = basePixel * 2.15f,
                    cap = StrokeCap.Round
                )
                drawPoints(
                    points = sparkleHeadPoints,
                    pointMode = PointMode.Points,
                    color = Color.White.copy(alpha = 0.95f * ringFactor),
                    strokeWidth = basePixel * 1.15f,
                    cap = StrokeCap.Square
                )
            }
        }

        if (petStyle != NotchPetStyle.NONE && petAlpha > 0.01f) {
            if (shouldAnimatePet && abs(patrolProgress - patrolTracker[0]) > 0.0005f) {
                patrolTracker[1] = if (patrolProgress >= patrolTracker[0]) 1f else 0f
                patrolTracker[0] = patrolProgress
            }
            val facingRightNow = if (isPetSleeping) true else (patrolTracker[1] > 0.5f)
            val isJumping = !reducedMotion && (System.currentTimeMillis() - petJumpTick) < 420L
            val jumpOffset = if (isJumping) -1.8.dp.toPx() else 0f
            val gridW = PixelPetSprites.gridWidth(petStyle)
            val gridH = PixelPetSprites.gridHeight(petStyle)
            // Reserve clean vertical margin when Pixel Flow Ribbon is active so the pet never collides with top/bottom pixels
            val verticalClearance = if (shouldDrawRibbon) 10.dp.toPx() else 6.dp.toPx()
            val maxPetHeightPx = (size.height - verticalClearance).coerceAtLeast(14.dp.toPx())
            val availableWingW = if (cutoutPx > 0f) {
                (size.width - cutoutRight - 10.dp.toPx()).coerceAtLeast(18.dp.toPx())
            } else {
                (size.width - 24.dp.toPx()).coerceAtLeast(24.dp.toPx())
            }
            val pixelSizeByH = maxPetHeightPx / gridH.coerceAtLeast(1)
            val pixelSizeByW = availableWingW / gridW.coerceAtLeast(1)
            val pixelSizePx = minOf(pixelSizeByH, pixelSizeByW, 2.05.dp.toPx()).coerceAtLeast(1.0.dp.toPx())
            val spriteW = gridW * pixelSizePx
            val spriteH = gridH * pixelSizePx

            val safeMarginX = 9.dp.toPx()
            val (minX, maxX) = if (cutoutPx > 0f) {
                val wingStart = (cutoutRight + 3.dp.toPx()).coerceAtMost((size.width - spriteW - 4.dp.toPx()).coerceAtLeast(0f))
                val wingEnd = (size.width - safeMarginX - spriteW).coerceAtLeast(wingStart)
                wingStart to wingEnd
            } else {
                val m = safeMarginX.coerceAtMost(((size.width - spriteW) * 0.5f).coerceAtLeast(0f))
                m to (size.width - safeMarginX - spriteW).coerceAtLeast(m)
            }
            val floatBob = if (reducedMotion) 0f else {
                when (petStyle) {
                    NotchPetStyle.GHOST -> sin(pulsePhase * 1.15f) * 1.0.dp.toPx()
                    NotchPetStyle.CYBER_CAT -> if (isPetSleeping) 0f else sin(pulsePhase * 2.0f) * 0.35.dp.toPx()
                    NotchPetStyle.ORB -> sin(pulsePhase * 1.4f) * 0.85.dp.toPx()
                    NotchPetStyle.NONE -> 0f
                }
            }
            val minY = if (shouldDrawRibbon) 5.dp.toPx() else 2.dp.toPx()
            val maxY = (size.height - spriteH - minY).coerceAtLeast(minY)
            val baseX = minX + (maxX - minX) * patrolProgress
            val baseY = ((size.height - spriteH) * 0.5f + floatBob + jumpOffset).coerceIn(minY, maxY)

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

private fun circularDist(a: Float, b: Float): Float {
    val d = abs(a - b)
    return minOf(d, 1f - d)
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
            fontFamily = SpaceMonoFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = if (speedKbps > 0) "$speedKbps KB/s" else "LIVE",
            color = accentColor,
            fontSize = if (compact) 10.sp else 11.sp,
            fontFamily = SpaceMonoFamily,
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
                fontFamily = SpaceMonoFamily,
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
