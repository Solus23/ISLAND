package com.example.dynamicisland.ui.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet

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

/**
 * iOS 27 Liquid Glass & AMOLED surface supporting Clear/Balanced/Tinted clarity,
 * dynamic Light/Dark tone, multi-stop Fresnel chromatic rim refraction,
 * inner diagonal specular sheen, and hardware-accelerated outer glow (API 31+).
 */
@Composable
fun DarkGlassSurface(
    shape: Shape,
    tokens: LiquidGlassTokens,
    cornerRadiusForGlow: Dp,
    glowIntensity: Float,
    showGlow: Boolean,
    isDragHighlighted: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isAmoled = tokens.isTrueAmoled && !isDragHighlighted
    val isLight = tokens.isLightGlass
    val accent = if (isDragHighlighted) ElectricCyan else tokens.accentColor
    val effectiveGlow = if (isDragHighlighted) 0.92f else glowIntensity
    val effectiveShowGlow = showGlow || isDragHighlighted

    Box(modifier = modifier) {
        if (effectiveShowGlow && (!isAmoled || isDragHighlighted)) {
            DynamicGlow(
                accentColor = accent,
                intensity = effectiveGlow * tokens.refractionIntensity.coerceAtLeast(0.6f),
                active = true,
                cornerRadius = cornerRadiusForGlow,
                modifier = Modifier.matchParentSize()
            )
        }

        Box(
            modifier = Modifier
                .glassShadow(
                    shape = shape,
                    accentColor = accent,
                    glowIntensity = if (effectiveShowGlow) effectiveGlow else 0f,
                    isLightGlass = isLight
                )
                .clip(shape)
                .then(
                    if (isAmoled) {
                        Modifier.background(AmoledBlack)
                    } else {
                        Modifier.background(
                            brush = Brush.verticalGradient(
                                colors = listOf(tokens.surfaceTopColor, tokens.surfaceBottomColor)
                            )
                        )
                    }
                )
                .then(
                    if (!isAmoled) {
                        Modifier
                            .dynamicGlowLayer(
                                accentColor = accent,
                                glowIntensity = effectiveGlow,
                                active = effectiveShowGlow,
                                isLightGlass = isLight
                            )
                            .liquidRefractionSheen(
                                isLightGlass = isLight,
                                intensity = tokens.refractionIntensity
                            )
                    } else {
                        Modifier
                    }
                )
                .glassBorder(
                    shape = shape,
                    accentColor = accent,
                    isTrueAmoled = isAmoled,
                    isLightGlass = isLight,
                    glowIntensity = effectiveGlow,
                    showGlow = effectiveShowGlow,
                    refractionIntensity = tokens.refractionIntensity
                )
        ) {
            if (!isAmoled) {
                GlassHighlight(
                    alpha = tokens.highlightAlpha,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
                // Subtle lower bounce specular edge characteristic of Liquid Glass lenses
                GlassHighlight(
                    alpha = tokens.highlightAlpha * 0.42f,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.72f)
                )
            }
            content()
        }
    }
}

fun Modifier.glassShadow(
    shape: Shape,
    accentColor: Color,
    glowIntensity: Float,
    isLightGlass: Boolean = false
): Modifier = this.shadow(
    elevation = if (glowIntensity > 0.05f) 20.dp else 10.dp,
    shape = shape,
    ambientColor = accentColor.copy(alpha = (if (isLightGlass) 0.25f else 0.45f) * glowIntensity.coerceIn(0f, 1f)),
    spotColor = Color.Black.copy(alpha = if (isLightGlass) 0.28f else 0.85f)
)

/**
 * Multi-stop Fresnel chromatic rim border mimicking iOS 27 Liquid Glass edge dispersion.
 */
fun Modifier.glassBorder(
    shape: Shape,
    accentColor: Color,
    isTrueAmoled: Boolean,
    isLightGlass: Boolean,
    glowIntensity: Float,
    showGlow: Boolean,
    refractionIntensity: Float
): Modifier {
    val whiteEdge = when {
        isTrueAmoled -> 0.16f
        isLightGlass -> (0.72f * refractionIntensity).coerceIn(0.4f, 0.88f)
        else -> (0.42f * refractionIntensity).coerceIn(0.22f, 0.62f)
    }
    val accentAlpha = if (showGlow) {
        (0.30f + 0.40f * glowIntensity).coerceIn(0.18f, 0.72f)
    } else {
        0.12f
    }
    val chromaticAlpha = if (isTrueAmoled) 0.04f else (0.28f * refractionIntensity).coerceIn(0.12f, 0.38f)

    return this.border(
        width = if (isTrueAmoled) 0.8.dp else 1.15.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = whiteEdge),
                ElectricCyan.copy(alpha = chromaticAlpha),
                accentColor.copy(alpha = accentAlpha),
                OriginViolet.copy(alpha = chromaticAlpha * 0.85f),
                Color.White.copy(alpha = whiteEdge * 0.45f)
            )
        ),
        shape = shape
    )
}

fun Modifier.dynamicGlowLayer(
    accentColor: Color,
    glowIntensity: Float,
    active: Boolean,
    isLightGlass: Boolean
): Modifier = this.drawBehind {
    if (!active || glowIntensity <= 0.02f) return@drawBehind
    val alpha = ((if (isLightGlass) 0.16f else 0.24f) * glowIntensity).coerceIn(0f, 0.34f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = alpha),
                Color.Transparent
            ),
            center = Offset(size.width * 0.18f, size.height * 0.12f),
            radius = size.maxDimension * 0.9f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = alpha * 0.45f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.86f, size.height * 0.88f),
            radius = size.maxDimension * 0.65f
        )
    )
}

/**
 * Diagonal optical lens refraction sweep across the glass surface.
 */
fun Modifier.liquidRefractionSheen(
    isLightGlass: Boolean,
    intensity: Float
): Modifier = this.drawBehind {
    val peak = (if (isLightGlass) 0.28f else 0.10f) * intensity.coerceIn(0.2f, 1.0f)
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = peak * 0.8f),
                0.28f to Color.Transparent,
                0.52f to Color.White.copy(alpha = peak),
                0.68f to Color.Transparent,
                1.0f to Color.White.copy(alpha = peak * 0.35f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
    )
}

@Composable
fun GlassHighlight(
    alpha: Float = 0.28f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(1.5.dp)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha * 0.7f),
                        Color.White.copy(alpha = alpha),
                        Color.White.copy(alpha = alpha * 0.45f),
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
                .createBlurEffect(22f, 22f, Shader.TileMode.DECAL)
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
                    color = accentColor.copy(alpha = (0.44f * intensity).coerceIn(0f, 0.58f)),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = 3.5.dp.toPx())
                )
            }
    )
}

/**
 * Peeking translucent glass layer tucked slightly underneath an expanded island
 * when 2+ live activities are stacked (iOS 27 / OriginOS 6 depth stacking).
 */
@Composable
fun StackedGlassPeek(
    cornerRadius: Dp,
    isLightGlass: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(
        bottomStart = cornerRadius,
        bottomEnd = cornerRadius,
        topStart = 8.dp,
        topEnd = 8.dp
    )
    Box(
        modifier = modifier
            .fillMaxWidth(0.90f)
            .height(9.dp)
            .clip(shape)
            .background(
                if (isLightGlass) Color(0xFFEAF0FA).copy(alpha = 0.55f)
                else Color(0xFF0E1320).copy(alpha = 0.62f)
            )
            .border(
                width = 0.8.dp,
                color = accentColor.copy(alpha = 0.25f),
                shape = shape
            )
    )
}

@Composable
fun ActivityGlassCard(
    accentColor: Color,
    isLightGlass: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (isLightGlass) {
                        listOf(
                            Color.White.copy(alpha = 0.58f),
                            Color.White.copy(alpha = 0.34f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    }
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isLightGlass) 0.7f else 0.18f),
                        accentColor.copy(alpha = 0.28f)
                    )
                ),
                shape = cardShape
            )
            .padding(12.dp),
        content = content
    )
}
