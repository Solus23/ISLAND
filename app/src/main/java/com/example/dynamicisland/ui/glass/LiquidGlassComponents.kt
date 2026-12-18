package com.example.dynamicisland.ui.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.engine.AnimationEngine
import com.example.ui.theme.AmoledBlack

@Composable
fun AdaptiveIslandShape(
    isExpanded: Boolean,
    expandedCornerRadius: Dp,
    compactCornerRadius: Dp = 50.dp,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f
): RoundedCornerShape {
    val targetRadius = if (isExpanded) expandedCornerRadius else compactCornerRadius
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = AnimationEngine.dpMorphSpec(reducedMotion, speedMultiplier),
        label = "island_corner_radius"
    )
    return RoundedCornerShape(animatedRadius)
}

@Composable
fun DarkGlassSurface(
    shape: Shape,
    isTrueAmoled: Boolean,
    surfaceAlpha: Float,
    accentColor: Color,
    glowIntensity: Float,
    showGlow: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseBg = if (isTrueAmoled) {
        AmoledBlack
    } else {
        Color(0xFF0A0D16).copy(alpha = surfaceAlpha.coerceIn(0.68f, 0.98f))
    }

    Box(
        modifier = modifier
            .glassShadow(shape = shape, accentColor = accentColor, glowIntensity = if (showGlow) glowIntensity else 0f)
            .clip(shape)
            .background(baseBg)
            .then(
                if (!isTrueAmoled) {
                    Modifier.dynamicGlowLayer(accentColor = accentColor, glowIntensity = glowIntensity, active = showGlow)
                } else {
                    Modifier
                }
            )
            .glassBorder(shape = shape, accentColor = accentColor, isTrueAmoled = isTrueAmoled, glowIntensity = glowIntensity, showGlow = showGlow)
    ) {
        if (!isTrueAmoled) {
            GlassHighlight(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            )
        }
        content()
    }
}

fun Modifier.glassShadow(
    shape: Shape,
    accentColor: Color,
    glowIntensity: Float
): Modifier = this.shadow(
    elevation = if (glowIntensity > 0.05f) 18.dp else 10.dp,
    shape = shape,
    ambientColor = accentColor.copy(alpha = 0.45f * glowIntensity.coerceIn(0f, 1f)),
    spotColor = Color.Black.copy(alpha = 0.85f)
)

fun Modifier.glassBorder(
    shape: Shape,
    accentColor: Color,
    isTrueAmoled: Boolean,
    glowIntensity: Float,
    showGlow: Boolean
): Modifier {
    val topAlpha = if (isTrueAmoled) 0.14f else 0.24f
    val accentAlpha = if (showGlow) (0.28f + 0.35f * glowIntensity).coerceIn(0f, 0.65f) else 0.10f
    return this.border(
        width = 0.9.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                accentColor.copy(alpha = accentAlpha),
                Color.White.copy(alpha = 0.06f)
            )
        ),
        shape = shape
    )
}

fun Modifier.dynamicGlowLayer(
    accentColor: Color,
    glowIntensity: Float,
    active: Boolean
): Modifier = this.drawBehind {
    if (!active || glowIntensity <= 0.02f) return@drawBehind
    val alpha = (0.18f * glowIntensity).coerceIn(0f, 0.30f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = alpha),
                Color.Transparent
            ),
            center = Offset(size.width * 0.22f, size.height * 0.15f),
            radius = size.maxDimension * 0.85f
        )
    )
}

@Composable
fun GlassHighlight(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(1.5.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                )
            )
    )
}

@Composable
fun DynamicGlow(
    accentColor: Color,
    intensity: Float,
    active: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    if (!active || intensity <= 0.02f) return
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect
                .createBlurEffect(18f, 18f, Shader.TileMode.DECAL)
                .asComposeRenderEffect()
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(blurModifier)
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                drawRoundRect(
                    color = accentColor.copy(alpha = (0.40f * intensity).coerceIn(0f, 0.55f)),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
    )
}

@Composable
fun ActivityGlassCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.03f)
                    )
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        accentColor.copy(alpha = 0.22f)
                    )
                ),
                shape = cardShape
            )
            .padding(12.dp),
        content = content
    )
}
