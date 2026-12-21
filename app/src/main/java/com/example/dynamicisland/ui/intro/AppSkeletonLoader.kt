package com.example.dynamicisland.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.ui.theme.displayFamily
import kotlin.math.PI
import kotlin.math.sin

private val LOADER_BG = Color(0xFF0A0B0E)
private val LOADER_CARD = Color(0xFF13151A)
private val LOADER_BLOCK = Color(0xFF1A1D24)
private val LOADER_SHIMMER = Color(0xFF282C36)
private val LOADER_HAIRLINE = Color(0xFF232730)
private val LOADER_TEXT_PRIMARY = Color(0xFFF2F3F5)
private val LOADER_TEXT_MUTED = Color(0xFF8C92A0)

/**
 * Handcrafted, understated 3-second skeleton loading screen matching the real home dashboard.
 * Uses calm matte graphite surfaces, neutral silver shimmer, a subtle breathing pill mark,
 * and a thin hairline progress indicator so the handoff from the intro feels natural and human-made.
 */
@Composable
fun AppSkeletonLoader(
    fontPack: AppFontPack,
    durationMs: Int = 3000,
    isActive: Boolean = true,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {}

    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(isActive, durationMs) {
        if (!isActive) {
            progressAnim.snapTo(0f)
            return@LaunchedEffect
        }
        progressAnim.snapTo(0f)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        onFinished()
    }

    val p = progressAnim.value
    val fadeOutAlpha = if (p > 0.88f) 1f - ((p - 0.88f) / 0.12f).coerceIn(0f, 1f) else 1f
    // Gentle non-linear visual fill so progress feels natural rather than mechanical.
    val visualFill = FastOutSlowInEasing.transform((p * 1.04f).coerceIn(0f, 1f))
    val shimmerCycle = (p * 2.15f) % 1f
    val shimmerShift = -320f + shimmerCycle * 1120f

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            LOADER_BLOCK,
            LOADER_BLOCK,
            LOADER_SHIMMER,
            Color(0xFF313642),
            LOADER_SHIMMER,
            LOADER_BLOCK,
            LOADER_BLOCK
        ),
        start = Offset(shimmerShift, 0f),
        end = Offset(shimmerShift + 340f, 220f)
    )

    val breath = 0.94f + 0.06f * sin(p * 2f * PI.toFloat() * 1.5f)
    val stageLabel = when {
        p < 0.35f -> "Loading"
        p < 0.72f -> "Syncing your apps"
        else -> "Almost ready"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOutAlpha }
            .background(LOADER_BG)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("app_skeleton_loader")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar matching the real home header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = breath
                                scaleY = breath
                            }
                            .width(34.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.72f))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "OG Island",
                            fontFamily = fontPack.displayFamily(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LOADER_TEXT_PRIMARY
                        )
                        SkeletonBlock(shimmerBrush, Modifier.width(116.dp).height(8.dp), RoundedCornerShape(4.dp))
                    }
                }
                SkeletonBlock(shimmerBrush, Modifier.size(36.dp), CircleShape)
            }

            // Quiet preview placeholder mirroring the pinned stage card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(LOADER_CARD)
                    .border(1.dp, LOADER_HAIRLINE, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { scaleX = 0.96f + 0.04f * sin(p * 2f * PI.toFloat()) }
                        .width(152.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF060709))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBlock(shimmerBrush, Modifier.size(16.dp), CircleShape)
                        SkeletonBlock(shimmerBrush, Modifier.width(74.dp).height(7.dp), RoundedCornerShape(4.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBlock(shimmerBrush, Modifier.width(104.dp).height(9.dp), RoundedCornerShape(4.dp))
                    SkeletonBlock(shimmerBrush, Modifier.width(58.dp).height(18.dp), RoundedCornerShape(50))
                }
            }

            // Quick toggle chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    SkeletonBlock(
                        brush = shimmerBrush,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // Neutral dashboard skeleton rows
            RealisticSkeletonRow(shimmerBrush = shimmerBrush, titleFraction = 0.46f, bodyFraction = 0.78f, heightDp = 78)
            RealisticSkeletonRow(shimmerBrush = shimmerBrush, titleFraction = 0.38f, bodyFraction = 0.66f, heightDp = 74)
            RealisticSkeletonRow(shimmerBrush = shimmerBrush, titleFraction = 0.54f, bodyFraction = 0.72f, heightDp = 74)

            Spacer(modifier = Modifier.weight(1f))

            // Minimal human bottom progress footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stageLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = LOADER_TEXT_MUTED
                    )
                    Text(
                        text = "On-device only",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = LOADER_TEXT_MUTED.copy(alpha = 0.72f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(visualFill.coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(LOADER_TEXT_PRIMARY.copy(alpha = 0.88f))
                    )
                }
            }
        }
    }
}

@Composable
private fun RealisticSkeletonRow(
    shimmerBrush: Brush,
    titleFraction: Float,
    bodyFraction: Float,
    heightDp: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LOADER_CARD)
            .border(1.dp, LOADER_HAIRLINE, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkeletonBlock(shimmerBrush, Modifier.size(34.dp), RoundedCornerShape(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            SkeletonBlock(shimmerBrush, Modifier.fillMaxWidth(titleFraction).height(10.dp), RoundedCornerShape(4.dp))
            SkeletonBlock(shimmerBrush, Modifier.fillMaxWidth(bodyFraction).height(8.dp), RoundedCornerShape(4.dp))
        }
        SkeletonBlock(shimmerBrush, Modifier.width(38.dp).height(20.dp), RoundedCornerShape(50))
    }
}

@Composable
private fun SkeletonBlock(
    brush: Brush,
    modifier: Modifier,
    shape: Shape
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}
