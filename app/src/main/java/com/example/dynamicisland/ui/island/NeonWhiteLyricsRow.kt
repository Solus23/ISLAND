package com.example.dynamicisland.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPillFontPack
import com.example.ui.theme.bodyFamily
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class LyricParticle(
    val xFrac: Float,
    val yFrac: Float,
    val vx: Float,
    val vy: Float,
    val radiusDp: Float,
    val alphaBias: Float
)

/**
 * Line-by-line neon white glowy synced lyrics strip (ZERO blur APIs).
 *  - Pure `#FFFFFF` text with crisp layered white/ice drop shadow halo
 *  - Enter animation: upward glide + subtle scale settle + letter-spacing tighten + fade-in
 *  - Exit animation: Canvas particle dissolve dispersing glowing white micro-particles as the line leaves
 */
@Composable
fun NeonWhiteLyricsRow(
    currentLine: String,
    isSynced: Boolean,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    speedMultiplier: Float,
    modifier: Modifier = Modifier
) {
    val pillFontPack = LocalPillFontPack.current
    var exitingLine by remember { mutableStateOf<String?>(null) }
    var displayedLine by remember { mutableStateOf(currentLine) }
    val enterAnim = remember { Animatable(1f) }
    val exitAnim = remember { Animatable(1f) }

    val particles = remember(exitingLine) {
        val seed = (exitingLine?.hashCode() ?: 1).toLong()
        List(30) { idx ->
            val a = ((seed * 31L + idx * 173L) % 360).toFloat()
            val rad = (a * Math.PI / 180.0).toFloat()
            val speed = 0.45f + ((idx * 37) % 100) / 100f * 0.9f
            LyricParticle(
                xFrac = 0.06f + (idx.toFloat() / 29f) * 0.88f,
                yFrac = 0.35f + (((idx * 19) % 10) / 10f) * 0.32f,
                vx = cos(rad) * 18f * speed,
                vy = (-10f - kotlin.math.abs(sin(rad)) * 22f) * speed,
                radiusDp = 1.0f + ((idx * 13) % 10) / 10f * 1.4f,
                alphaBias = 0.65f + ((idx * 7) % 10) / 10f * 0.35f
            )
        }
    }

    LaunchedEffect(currentLine) {
        if (currentLine != displayedLine) {
            exitingLine = displayedLine
            displayedLine = currentLine
            if (reducedMotion) {
                enterAnim.snapTo(1f)
                exitAnim.snapTo(1f)
                exitingLine = null
            } else {
                val enterMs = (240 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt().coerceAtLeast(130)
                val exitMs = (360 / speedMultiplier.coerceIn(0.6f, 1.8f)).toInt().coerceAtLeast(190)
                enterAnim.snapTo(0f)
                exitAnim.snapTo(0f)
                launch {
                    exitAnim.animateTo(1f, tween(durationMillis = exitMs, easing = FastOutLinearInEasing))
                    exitingLine = null
                }
                enterAnim.animateTo(1f, tween(durationMillis = enterMs, easing = CubicBezierEasing(0.18f, 0.9f, 0.28f, 1f)))
            }
        }
    }

    val haloPulse: Float = if (isPlaying && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "neon_white_lyric_pulse")
        val p by inf.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
            label = "neon_white_alpha"
        )
        p
    } else {
        0.86f
    }

    val enterT = enterAnim.value
    val exitT = exitAnim.value

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.09f * haloPulse),
                        Color(0xFF0A0C12).copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.09f * haloPulse)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = if (isSynced) 1.15.dp else 0.9.dp,
                    color = Color.White.copy(alpha = if (isSynced) 0.56f * haloPulse else 0.30f)
                ),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag("media_lyrics_line"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isSynced) {
            LivePulseStatusDot(
                color = Color.White,
                isActive = isPlaying,
                reducedMotion = reducedMotion,
                dotSize = 4.5.dp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Exiting line fading swiftly into glowing white dissolving particles
            val oldLine = exitingLine
            if (!oldLine.isNullOrBlank() && exitT < 0.99f) {
                Text(
                    text = oldLine,
                    color = Color.White.copy(alpha = (1f - exitT * 1.45f).coerceIn(0f, 0.72f)),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = pillFontPack.bodyFamily(),
                        fontSize = 11.2.sp,
                        letterSpacing = (exitT * 1.6f).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = (1f - exitT * 1.3f).coerceIn(0f, 1f)
                        translationY = -exitT * 6.dp.toPx()
                        scaleX = 1f + exitT * 0.03f
                        scaleY = 1f - exitT * 0.06f
                    }
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val pAlphaGlobal = (1f - exitT).coerceIn(0f, 1f)
                    particles.forEach { pt ->
                        val px = pt.xFrac * w + pt.vx * exitT * density
                        val py = pt.yFrac * h + pt.vy * exitT * density
                        val r = pt.radiusDp.dp.toPx() * (1f - exitT * 0.55f).coerceAtLeast(0.4f)
                        val a = (pAlphaGlobal * pt.alphaBias).coerceIn(0f, 1f)
                        if (a > 0.02f) {
                            drawCircle(
                                color = Color(0xFFEAF4FF).copy(alpha = a * 0.42f),
                                radius = r * 1.9f,
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = a),
                                radius = r,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }

            // Active entering line: pure neon white glowy typography transform
            val letterSpacing = ((1f - enterT) * 1.4f).sp
            Text(
                text = displayedLine,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = pillFontPack.bodyFamily(),
                    fontSize = 11.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = letterSpacing,
                    shadow = Shadow(
                        color = Color.White.copy(alpha = 0.72f * haloPulse),
                        offset = Offset.Zero,
                        blurRadius = 1f // crisp single-pixel luminous rim without blur mask APIs
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    alpha = enterT
                    translationY = (1f - enterT) * 8.dp.toPx()
                    scaleX = 0.94f + 0.06f * enterT
                    scaleY = 0.94f + 0.06f * enterT
                }
            )
        }
    }
}
