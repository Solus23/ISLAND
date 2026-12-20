package com.example.dynamicisland.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.ui.theme.monoFamily
import com.example.ui.theme.neu
import kotlin.math.roundToInt

/**
 * Full-screen 3-second animated shimmer skeleton loader displayed on every fresh app launch.
 * Uses a sweeping zero-blur linear gradient over placeholder cards matching the OG Island dashboard.
 * Non-skippable (swallows taps and back presses) until the 3s sequence completes.
 */
@Composable
fun AppSkeletonLoader(
    fontPack: AppFontPack,
    durationMs: Int = 3000,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Prevent skipping via system Back gesture during startup loading.
    BackHandler(enabled = true) {}

    val neu = MaterialTheme.neu
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(durationMs) {
        progressAnim.snapTo(0f)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        onFinished()
    }

    val p = progressAnim.value
    val fadeOutAlpha = if (p > 0.88f) 1f - ((p - 0.88f) / 0.12f).coerceIn(0f, 1f) else 1f
    val shimmerCycle = (p * 3.2f) % 1f
    val shimmerShift = -420f + shimmerCycle * 1480f

    val baseTone = neu.inset
    val highlightTone = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val midTone = neu.card.copy(alpha = 0.92f)
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseTone, midTone, highlightTone, midTone, baseTone),
        start = Offset(shimmerShift, 0f),
        end = Offset(shimmerShift + 420f, 360f)
    )
    val percent = (p * 100f).roundToInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOutAlpha }
            .background(neu.base)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("app_skeleton_loader")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top header skeleton
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(shimmerBrush, Modifier.width(156.dp).height(24.dp), RoundedCornerShape(8.dp))
                    SkeletonBlock(shimmerBrush, Modifier.width(210.dp).height(12.dp), RoundedCornerShape(6.dp))
                }
                SkeletonBlock(shimmerBrush, Modifier.size(44.dp), CircleShape)
            }

            // Pinned live Dynamic Island preview stage skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(neu.card)
                    .border(1.dp, neu.border, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                SkeletonBlock(
                    brush = shimmerBrush,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(172.dp)
                        .height(38.dp),
                    shape = RoundedCornerShape(50)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBlock(shimmerBrush, Modifier.width(116.dp).height(12.dp), RoundedCornerShape(6.dp))
                    SkeletonBlock(shimmerBrush, Modifier.width(64.dp).height(22.dp), RoundedCornerShape(50))
                }
            }

            // Quick action chips row skeleton
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    SkeletonBlock(
                        brush = shimmerBrush,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // Master status card skeleton
            SkeletonCard(shimmerBrush = shimmerBrush, cardColor = neu.card, borderColor = neu.border, heightDp = 96)

            // Stacked dashboard cards skeleton
            SkeletonCard(shimmerBrush = shimmerBrush, cardColor = neu.card, borderColor = neu.border, heightDp = 112)
            SkeletonCard(shimmerBrush = shimmerBrush, cardColor = neu.card, borderColor = neu.border, heightDp = 88)

            Spacer(modifier = Modifier.weight(1f))

            // Subtle loading status & progress bar at bottom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.skeleton_loading_status)} $percent%",
                    fontFamily = fontPack.monoFamily(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = neu.mutedInk
                )
                Box(
                    modifier = Modifier
                        .width(196.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(neu.inset)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(p)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard(
    shimmerBrush: Brush,
    cardColor: Color,
    borderColor: Color,
    heightDp: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(cardColor)
            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBlock(shimmerBrush, Modifier.size(34.dp), RoundedCornerShape(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SkeletonBlock(shimmerBrush, Modifier.fillMaxWidth(0.55f).height(14.dp), RoundedCornerShape(6.dp))
                SkeletonBlock(shimmerBrush, Modifier.fillMaxWidth(0.84f).height(10.dp), RoundedCornerShape(5.dp))
            }
            SkeletonBlock(shimmerBrush, Modifier.width(46.dp).height(26.dp), RoundedCornerShape(50))
        }
        SkeletonBlock(shimmerBrush, Modifier.fillMaxWidth(0.72f).height(10.dp), RoundedCornerShape(5.dp))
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
