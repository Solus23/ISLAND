package com.example.dynamicisland.ui.glass

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.dynamicisland.ui.components.animatedFxBorder
import com.example.dynamicisland.ui.island.dualRgbCircularBorder
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet

@Composable
fun AdaptiveIslandShape(
    isExpanded: Boolean,
    expandedCornerRadius: Dp,
    compactCornerRadius: Dp = 28.dp,
    reducedMotion: Boolean = false,
    speedMultiplier: Float = 1.0f,
    dampingRatio: Float = 1.0f,
    baseStiffness: Float = 360f
): RoundedCornerShape {
    val targetRadius = if (isExpanded) expandedCornerRadius else compactCornerRadius
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = AnimationEngine.dpMorphSpec(
            reducedMotion = reducedMotion,
            speedMultiplier = speedMultiplier,
            dampingRatio = dampingRatio,
            baseStiffness = baseStiffness,
            isExpanding = isExpanded
        ),
        label = "island_corner_radius"
    )
    return RoundedCornerShape(animatedRadius)
}

/**
 * Strictly opaque AMOLED / solid charcoal Dynamic Island container.
 * Uses pure `#000000` for compact/idle pills, solid charcoal for expanded panels,
 * 1dp opaque hairline borders with subtle blue/violet accent highlights, and
 * carefully controlled elevation shadows — zero blur, zero translucency, zero glass.
 */
@Composable
fun DarkGlassSurface(
    shape: Shape,
    tokens: LiquidGlassTokens,
    cornerRadiusForGlow: Dp,
    glowIntensity: Float,
    showGlow: Boolean,
    isDragHighlighted: Boolean = false,
    accentFlashProgress: Float = 0f,
    reducedMotion: Boolean = false,
    fxMode: AnimationFxMode = AnimationFxMode.BUBBLY_CLEAN,
    speedMultiplier: Float = 1.0f,
    rgbCircularBorderEnabled: Boolean = false,
    borderWidthPx: Float = 2f,
    customBorderColor: Color? = null,
    customBorderSecondaryColor: Color? = null,
    borderGradientEnabled: Boolean = false,
    surfaceProgress: Float? = null,
    compactSurfaceColor: Color = AmoledBlack,
    expandedSurfaceColor: Color = CharcoalPanel,
    compactBorderColor: Color = CharcoalBorder,
    expandedBorderColor: Color = CharcoalBorder,
    compactElevationDp: Dp = 6.dp,
    expandedElevationDp: Dp = 14.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val isPureBlack = tokens.isTrueAmoled && !isDragHighlighted
    val baseAccent = if (isDragHighlighted) ElectricCyan else tokens.accentColor
    val animatedAccent by animateColorAsState(
        targetValue = baseAccent,
        animationSpec = AnimationEngine.accentColorSpec(reducedMotion),
        label = "island_accent_color"
    )
    val animatedSurface by animateColorAsState(
        targetValue = if (isPureBlack) AmoledBlack else tokens.surfaceTopColor,
        animationSpec = AnimationEngine.accentColorSpec(reducedMotion),
        label = "island_surface_color"
    )
    val resolvedSurfaceColor = if (surfaceProgress != null && !isDragHighlighted) {
        lerpOpaque(compactSurfaceColor, expandedSurfaceColor, surfaceProgress)
    } else {
        animatedSurface
    }
    val resolvedBorderBaseColor = if (surfaceProgress != null) {
        lerpOpaque(compactBorderColor, expandedBorderColor, surfaceProgress)
    } else {
        tokens.borderColor
    }

    val effectiveHighlight = if (showGlow || isDragHighlighted || accentFlashProgress > 0.02f) {
        (glowIntensity.coerceIn(0f, 1f) * 0.55f + accentFlashProgress.coerceIn(0f, 1f) * 0.45f)
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    val clampedBorderPx = borderWidthPx.coerceIn(0f, 10f)
    val borderWidthDp = with(density) { clampedBorderPx.toDp() }
    val hasVisibleBorder = clampedBorderPx > 0.05f || isDragHighlighted || accentFlashProgress > 0.1f

    val borderBrush = when {
        customBorderColor != null && borderGradientEnabled -> {
            val endColor = customBorderSecondaryColor ?: OriginViolet
            Brush.linearGradient(colors = listOf(customBorderColor, endColor, customBorderColor))
        }
        customBorderColor != null -> {
            val blended = if (isDragHighlighted) ElectricCyan else customBorderColor
            Brush.linearGradient(colors = listOf(blended, blended))
        }
        effectiveHighlight > 0.08f -> {
            val blend = if (isDragHighlighted) ElectricCyan else animatedAccent
            Brush.linearGradient(
                colors = listOf(
                    lerpOpaque(resolvedBorderBaseColor, blend, 0.35f + effectiveHighlight * 0.45f),
                    lerpOpaque(resolvedBorderBaseColor, OriginViolet, effectiveHighlight * 0.30f),
                    resolvedBorderBaseColor
                )
            )
        }
        else -> {
            Brush.linearGradient(colors = listOf(resolvedBorderBaseColor, resolvedBorderBaseColor))
        }
    }

    val effectiveStrokeWidth = when {
        isDragHighlighted || accentFlashProgress > 0.1f -> maxOf(borderWidthDp, 2.dp)
        else -> borderWidthDp
    }

    val animatedElevation by animateDpAsState(
        targetValue = if (isPureBlack) compactElevationDp else expandedElevationDp,
        animationSpec = AnimationEngine.dpMorphSpec(
            reducedMotion = reducedMotion,
            speedMultiplier = speedMultiplier,
            isExpanding = !isPureBlack
        ),
        label = "island_shadow_elevation"
    )
    val shadowElevation = if (surfaceProgress != null) {
        androidx.compose.ui.unit.lerp(compactElevationDp, expandedElevationDp, surfaceProgress.coerceIn(0f, 1f))
    } else {
        animatedElevation
    }

    val showFxBorder = customBorderColor == null &&
        clampedBorderPx > 0.05f &&
        fxMode != AnimationFxMode.OFF &&
        !reducedMotion &&
        (showGlow || isDragHighlighted || accentFlashProgress > 0.02f || !isPureBlack)

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = AmoledBlack,
                spotColor = AmoledBlack
            )
            .clip(shape)
            .background(resolvedSurfaceColor)
            .then(
                if (hasVisibleBorder) {
                    Modifier.border(
                        width = effectiveStrokeWidth,
                        brush = borderBrush,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (customBorderColor == null && rgbCircularBorderEnabled && clampedBorderPx > 0.05f && !reducedMotion) {
                    Modifier.dualRgbCircularBorder(
                        shape = shape,
                        enabled = true,
                        reducedMotion = false,
                        speedMultiplier = speedMultiplier,
                        strokeWidthPx = clampedBorderPx
                    )
                } else if (showFxBorder) {
                    Modifier.animatedFxBorder(
                        cornerRadius = cornerRadiusForGlow,
                        fxMode = fxMode,
                        accentColor = if (isDragHighlighted) ElectricCyan else animatedAccent,
                        baseBorderColor = tokens.borderColor,
                        strokeWidth = effectiveStrokeWidth,
                        intensity = if (isDragHighlighted) 1.0f else effectiveHighlight.coerceAtLeast(0.5f),
                        reducedMotion = reducedMotion,
                        speedMultiplier = speedMultiplier,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

/**
 * Solid opaque stacked depth layer peeking beneath an expanded island when 2+ live
 * activities are active. No translucency or blur.
 */
@Composable
fun StackedGlassPeek(
    cornerRadius: Dp,
    @Suppress("UNUSED_PARAMETER") isLightGlass: Boolean,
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
            .height(8.dp)
            .clip(shape)
            .background(CharcoalCard)
            .border(
                width = 1.dp,
                color = lerpOpaque(CharcoalBorder, accentColor, 0.32f),
                shape = shape
            )
    )
}

/**
 * Solid opaque dark inner card for contextual menus, grouped items, and secondary controls.
 */
@Composable
fun ActivityGlassCard(
    accentColor: Color,
    @Suppress("UNUSED_PARAMETER") isLightGlass: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(CharcoalCard)
            .border(
                width = 1.dp,
                color = lerpOpaque(CharcoalBorder, accentColor, 0.25f),
                shape = cardShape
            )
            .padding(12.dp),
        content = content
    )
}

private fun lerpOpaque(from: Color, to: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * t,
        green = from.green + (to.green - from.green) * t,
        blue = from.blue + (to.blue - from.blue) * t,
        alpha = 1f
    )
}
