package com.example.dynamicisland.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.engine.AnimationEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeumorphicColors
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.neu
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws either a soft dual-shadow raised Neumorphic surface (when [NeumorphicColors.useNeumorphism] is true)
 * or a crisp flat surface with a 1dp hairline border. Uses layered opaque/alpha round-rects with zero blur APIs.
 */
@Composable
fun Modifier.neuRaised(
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 10.dp,
    offset: Dp = 5.dp,
    baseColor: Color = MaterialTheme.neu.card,
    strokeWidth: Dp = 1.dp,
    accentRim: Color? = null,
    neu: NeumorphicColors = MaterialTheme.neu
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val strokePx = strokeWidth.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val borderColor = accentRim ?: neu.border
    val offsetPx = offset.toPx().coerceIn(1.5f, 8.dp.toPx())
    val spreadPx = (elevation.toPx() * 0.25f).coerceIn(1f, 3.5.dp.toPx())

    val neuFillBrush = Brush.linearGradient(
        colors = if (neu.isDark) {
            listOf(
                androidx.compose.ui.graphics.lerp(baseColor, Color.White, 0.045f),
                baseColor,
                androidx.compose.ui.graphics.lerp(baseColor, Color.Black, 0.09f)
            )
        } else {
            listOf(
                androidx.compose.ui.graphics.lerp(baseColor, Color.White, 0.35f),
                baseColor,
                androidx.compose.ui.graphics.lerp(baseColor, neu.castShadow, 0.14f)
            )
        },
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val rimBrush = if (accentRim != null) {
        null
    } else {
        Brush.linearGradient(
            colors = listOf(
                neu.rimLight.copy(alpha = if (neu.isDark) 0.55f else 0.90f),
                neu.border.copy(alpha = if (neu.isDark) 0.25f else 0.35f),
                neu.rimDark.copy(alpha = if (neu.isDark) 0.65f else 0.55f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    }

    onDrawBehind {
        if (neu.useNeumorphism) {
            // Soft outer dual shadows (top-left bright highlight + bottom-right cast shadow)
            val layers = 3
            for (i in layers downTo 1) {
                val frac = i / layers.toFloat()
                val shift = offsetPx * frac * 0.9f
                val grow = spreadPx * frac
                val alphaLight = (if (neu.isDark) 0.18f else 0.36f) * (1f - frac * 0.55f)
                val alphaDark = (if (neu.isDark) 0.28f else 0.22f) * (1f - frac * 0.52f)
                val layerCorner = CornerRadius(radiusPx + grow * 0.6f)
                drawRoundRect(
                    color = neu.highlightShadow.copy(alpha = alphaLight),
                    topLeft = Offset(-shift - grow * 0.3f, -shift - grow * 0.3f),
                    size = Size(size.width + grow * 0.6f, size.height + grow * 0.6f),
                    cornerRadius = layerCorner
                )
                drawRoundRect(
                    color = neu.castShadow.copy(alpha = alphaDark),
                    topLeft = Offset(shift - grow * 0.3f, shift - grow * 0.3f),
                    size = Size(size.width + grow * 0.6f, size.height + grow * 0.6f),
                    cornerRadius = layerCorner
                )
            }
            drawRoundRect(brush = neuFillBrush, cornerRadius = corner)
        } else {
            drawRoundRect(color = baseColor, cornerRadius = corner)
        }

        if (strokePx > 0f) {
            val half = strokePx / 2f
            val strokeRectSize = Size(
                (size.width - strokePx).coerceAtLeast(0f),
                (size.height - strokePx).coerceAtLeast(0f)
            )
            val strokeCorner = CornerRadius((radiusPx - half).coerceAtLeast(0f))
            if (neu.useNeumorphism && rimBrush != null) {
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = Offset(half, half),
                    size = strokeRectSize,
                    cornerRadius = strokeCorner,
                    style = Stroke(width = strokePx)
                )
            } else {
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(half, half),
                    size = strokeRectSize,
                    cornerRadius = strokeCorner,
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

/**
 * Draws either a recessed Neumorphic inset well (dark top-left bevel, bright bottom-right bevel)
 * or a crisp flat inset container with a subtle hairline border. Zero blur APIs.
 */
@Composable
fun Modifier.neuInset(
    cornerRadius: Dp = 18.dp,
    fillColor: Color = MaterialTheme.neu.inset,
    depth: Dp = 6.dp,
    strokeWidth: Dp = 1.dp,
    neu: NeumorphicColors = MaterialTheme.neu
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val strokePx = strokeWidth.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val bevelPx = (depth.toPx() * 0.35f).coerceIn(1.dp.toPx(), 2.5.dp.toPx())
    val insetFillBrush = Brush.linearGradient(
        colors = if (neu.isDark) {
            listOf(
                androidx.compose.ui.graphics.lerp(fillColor, Color.Black, 0.22f),
                fillColor,
                androidx.compose.ui.graphics.lerp(fillColor, Color.White, 0.04f)
            )
        } else {
            listOf(
                androidx.compose.ui.graphics.lerp(fillColor, neu.castShadow, 0.24f),
                fillColor,
                androidx.compose.ui.graphics.lerp(fillColor, Color.White, 0.32f)
            )
        },
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    val bevelBrush = Brush.linearGradient(
        colors = listOf(
            neu.castShadow.copy(alpha = if (neu.isDark) 0.58f else 0.44f),
            neu.border.copy(alpha = 0.20f),
            neu.rimLight.copy(alpha = if (neu.isDark) 0.42f else 0.85f)
        ),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )

    onDrawBehind {
        if (neu.useNeumorphism) {
            drawRoundRect(brush = insetFillBrush, cornerRadius = corner)
            val half = bevelPx / 2f
            drawRoundRect(
                brush = bevelBrush,
                topLeft = Offset(half, half),
                size = Size((size.width - bevelPx).coerceAtLeast(0f), (size.height - bevelPx).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((radiusPx - half).coerceAtLeast(0f)),
                style = Stroke(width = bevelPx)
            )
        } else {
            drawRoundRect(color = fillColor, cornerRadius = corner)
            if (strokePx > 0f) {
                val half = strokePx / 2f
                drawRoundRect(
                    color = neu.rimDark,
                    topLeft = Offset(half, half),
                    size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((radiusPx - half).coerceAtLeast(0f)),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    elevation: Dp = 11.dp,
    offset: Dp = 5.dp,
    contentPadding: Dp = 18.dp,
    verticalSpacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = cornerRadius, elevation = elevation, offset = offset)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

@Composable
fun NeumorphicInsetPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentPadding: Dp = 14.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = cornerRadius)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

@Composable
fun NeumorphicIconWell(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    inset: Boolean = true
) {
    val surfaceModifier = if (inset) {
        Modifier.neuInset(cornerRadius = size / 2, depth = 4.dp)
    } else {
        Modifier.neuRaised(cornerRadius = size / 2, elevation = 6.dp, offset = 3.dp)
    }
    Box(
        modifier = modifier
            .size(size)
            .then(surfaceModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun NeumorphicSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val neu = MaterialTheme.neu
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    val trackColor by animateColorAsState(
        targetValue = if (checked && enabled) androidx.compose.ui.graphics.lerp(neu.inset, accentColor, 0.30f) else neu.inset,
        animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
        label = "neu_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = AnimationEngine.bubblyDpSpring(reducedMotion, speed),
        label = "neu_switch_thumb"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 0.96f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "neu_switch_thumb_scale"
    )
    val ledScale by animateFloatAsState(
        targetValue = if (checked) 1.2f else 0.85f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "neu_switch_led_scale"
    )
    val ledColor by animateColorAsState(
        targetValue = if (checked) accentColor else neu.mutedInk.copy(alpha = 0.35f),
        animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
        label = "neu_switch_led"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.48f)
            .size(width = 54.dp, height = 30.dp)
            .neuInset(cornerRadius = 15.dp, fillColor = trackColor, depth = 4.dp)
            .clip(RoundedCornerShape(15.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .neuRaised(
                    cornerRadius = 12.dp,
                    elevation = 4.dp,
                    offset = 2.dp,
                    accentRim = if (checked) accentColor else null
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        scaleX = ledScale
                        scaleY = ledScale
                    }
                    .clip(CircleShape)
                    .background(ledColor)
            )
        }
    }
}

@Composable
fun NeumorphicPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val neu = MaterialTheme.neu
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "pill_btn_scale"
    )
    val containerColor = if (emphasized && enabled) {
        androidx.compose.ui.graphics.lerp(neu.card, tint, 0.22f)
    } else {
        neu.card
    }
    val contentColor = if (emphasized || tint != MaterialTheme.colorScheme.primary) tint else neu.ink
    val depthModifier = if (pressed && enabled) {
        Modifier.neuInset(cornerRadius = 24.dp, fillColor = neu.inset, depth = 4.dp)
    } else {
        Modifier
            .neuRaised(
                cornerRadius = 24.dp,
                elevation = if (emphasized) 8.dp else 6.dp,
                offset = if (emphasized) 4.dp else 3.dp,
                baseColor = containerColor,
                accentRim = if (emphasized && enabled) tint else null
            )
            .then(
                if (emphasized && enabled) {
                    Modifier.animatedFxBorder(
                        cornerRadius = 24.dp,
                        fxMode = fxMode,
                        accentColor = tint,
                        baseBorderColor = neu.border,
                        strokeWidth = 1.5.dp,
                        intensity = 0.85f,
                        reducedMotion = reducedMotion,
                        speedMultiplier = speed
                    )
                } else {
                    Modifier
                }
            )
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.48f)
            .then(depthModifier)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> NeumorphicSegmentBar(
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 20.dp, depth = 5.dp)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val textColor by animateColorAsState(
                targetValue = if (isSelected) primary else neu.mutedInk,
                animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
                label = "segment_text"
            )
            val tabScale by animateFloatAsState(
                targetValue = if (isSelected) 1.03f else 0.97f,
                animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
                label = "segment_scale"
            )
            val pillModifier = if (isSelected) {
                Modifier
                    .neuRaised(
                        cornerRadius = 15.dp,
                        elevation = 5.dp,
                        offset = 2.5.dp,
                        accentRim = primary.copy(alpha = 0.7f)
                    )
                    .animatedFxBorder(
                        cornerRadius = 15.dp,
                        fxMode = fxMode,
                        accentColor = primary,
                        baseBorderColor = neu.border,
                        strokeWidth = 1.25.dp,
                        intensity = 0.7f,
                        reducedMotion = reducedMotion,
                        speedMultiplier = speed
                    )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = tabScale
                        scaleY = tabScale
                    }
                    .heightIn(min = 48.dp)
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_${option}") else Modifier)
                    .then(pillModifier)
                    .clip(RoundedCornerShape(15.dp))
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(option) }
                    )
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 14.sp),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NeumorphicPowerButton(
    isEnabled: Boolean,
    isActiveRunning: Boolean,
    statusLabel: String,
    subtitle: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "master_island_switch"
) {
    val neu = MaterialTheme.neu
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    val activeAccent = when {
        isEnabled && isActiveRunning -> neu.success
        isEnabled -> MaterialTheme.colorScheme.primary
        else -> neu.mutedInk
    }
    val glowColor by animateColorAsState(
        targetValue = activeAccent,
        animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
        label = "power_glow"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.89f
            isEnabled -> 1.03f
            else -> 1f
        },
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "power_btn_scale"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "power_card_scale"
    )
    val orbitPhase = rememberFxPhase(
        fxMode = if (isEnabled) fxMode else AnimationFxMode.OFF,
        reducedMotion = reducedMotion,
        speedMultiplier = speed,
        cycleDurationMs = when (fxMode) {
            AnimationFxMode.NEON_GAMING -> 2200
            AnimationFxMode.ANIME_ENERGY -> 1800
            else -> 3200
        },
        label = "power_orbit"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .neuRaised(cornerRadius = 26.dp, elevation = 11.dp, offset = 5.dp)
            .then(
                if (isEnabled) {
                    Modifier.animatedFxBorder(
                        cornerRadius = 26.dp,
                        fxMode = fxMode,
                        accentColor = glowColor,
                        baseBorderColor = neu.border,
                        strokeWidth = 1.5.dp,
                        intensity = 0.85f,
                        reducedMotion = reducedMotion,
                        speedMultiplier = speed
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = onToggle
            )
            .semantics { contentDescription = "$statusLabel. $subtitle" }
            .testTag(testTag)
            .padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .neuInset(cornerRadius = 52.dp, depth = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            // One-shot burst sparks & ring whenever power state toggles
            TapBurstOverlay(
                triggerKey = isEnabled,
                fxMode = fxMode,
                accentColor = glowColor,
                reducedMotion = reducedMotion,
                modifier = Modifier.size(104.dp)
            )
            if (isEnabled) {
                Canvas(modifier = Modifier.size(94.dp)) {
                    drawCircle(
                        color = glowColor.copy(alpha = 0.25f),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    val angle = orbitPhase * 360f
                    val arcStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    val arcColor2 = when (fxMode) {
                        AnimationFxMode.NEON_GAMING -> Color(0xFFEC4899)
                        AnimationFxMode.ANIME_ENERGY -> ElectricCyan
                        AnimationFxMode.MAGICAL_SPARKLE -> Color(0xFFFDE68A)
                        else -> OriginViolet
                    }
                    // Dual counter-rotating energy arcs (anime/gaming/magical look)
                    drawArc(
                        color = glowColor,
                        startAngle = angle,
                        sweepAngle = 78f,
                        useCenter = false,
                        style = arcStroke
                    )
                    drawArc(
                        color = arcColor2,
                        startAngle = -angle + 180f,
                        sweepAngle = 62f,
                        useCenter = false,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = buttonScale
                        scaleY = buttonScale
                    }
                    .neuRaised(
                        cornerRadius = 38.dp,
                        elevation = if (pressed) 4.dp else 8.dp,
                        offset = if (pressed) 2.dp else 4.dp,
                        accentRim = if (isEnabled) glowColor else null
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = glowColor,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isEnabled) glowColor else neu.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = neu.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeumorphicActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "action_tile_scale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (pressed) 1.18f else 1f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "action_tile_icon_scale"
    )
    val iconTilt by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) -8f else 0f,
        animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
        label = "action_tile_icon_tilt"
    )
    val tileModifier = if (pressed) {
        Modifier
            .neuInset(cornerRadius = 22.dp, depth = 5.dp)
            .animatedFxBorder(
                cornerRadius = 22.dp,
                fxMode = fxMode,
                accentColor = tint,
                baseBorderColor = neu.border,
                strokeWidth = 1.5.dp,
                intensity = 0.9f,
                reducedMotion = reducedMotion,
                speedMultiplier = speed
            )
    } else {
        Modifier.neuRaised(
            cornerRadius = 22.dp,
            elevation = 8.dp,
            offset = 4.dp,
            accentRim = if (fxMode != AnimationFxMode.OFF) tint.copy(alpha = 0.28f) else null
        )
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .heightIn(min = 92.dp)
            .then(tileModifier)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
                rotationZ = iconTilt
            }
        ) {
            NeumorphicIconWell(
                icon = icon,
                contentDescription = label,
                tint = tint,
                size = 40.dp,
                iconSize = 20.dp,
                inset = true
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            fontWeight = FontWeight.SemiBold,
            color = neu.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeumorphicScoreRing(
    percent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 108.dp,
    caption: String = "READY"
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current
    val clamped = percent.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = if (reducedMotion) tween(140) else AnimationEngine.bubblyScaleSpring(false, speed * 0.55f),
        label = "score_ring_sweep"
    )
    val pulsePhase = rememberFxPhase(
        fxMode = fxMode,
        reducedMotion = reducedMotion,
        speedMultiplier = speed,
        cycleDurationMs = 3000,
        label = "score_ring_spark"
    )
    val ringColor = when {
        clamped >= 80 -> neu.success
        clamped >= 45 -> primary
        else -> neu.warning
    }

    Box(
        modifier = modifier
            .size(size)
            .neuInset(cornerRadius = size / 2, depth = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size - 16.dp)) {
            val stroke = 9.dp.toPx()
            val sweep = animatedSweep.coerceAtLeast(8f)
            drawArc(
                color = neu.rimDark.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(ringColor, secondary, ringColor)
                ),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (!reducedMotion && fxMode != AnimationFxMode.OFF) {
                val headAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
                val ringRadius = (this.size.minDimension - stroke) / 2f
                val headCenter = Offset(
                    x = center.x + cos(headAngleRad) * ringRadius,
                    y = center.y + sin(headAngleRad) * ringRadius
                )
                val dotPulse = 0.85f + 0.35f * sin(pulsePhase * 2f * PI.toFloat())
                drawCircle(
                    color = Color.White,
                    radius = (3.4.dp.toPx() * dotPulse),
                    center = headCenter
                )
            }
        }
        Column(
            modifier = Modifier
                .size(size - 38.dp)
                .neuRaised(cornerRadius = (size - 38.dp) / 2, elevation = 5.dp, offset = 2.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                color = neu.ink
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = ringColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

data class DockNavItem(
    val routeKey: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

@Composable
fun NeumorphicDock(
    items: List<DockNavItem>,
    selectedRouteKey: String,
    onSelect: (DockNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .neuRaised(cornerRadius = 32.dp, baseColor = neu.panel)
                .animatedFxBorder(
                    cornerRadius = 32.dp,
                    fxMode = fxMode,
                    accentColor = primary,
                    baseBorderColor = neu.border,
                    strokeWidth = 1.dp,
                    intensity = 0.45f,
                    reducedMotion = reducedMotion,
                    speedMultiplier = speed
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.routeKey == selectedRouteKey
                val tint by animateColorAsState(
                    targetValue = if (selected) primary else neu.mutedInk,
                    animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
                    label = "dock_tint"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.18f else 0.96f,
                    animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
                    label = "dock_icon_scale"
                )
                val liftDp by animateDpAsState(
                    targetValue = if (selected) (-1.5).dp else 0.dp,
                    animationSpec = AnimationEngine.bubblyDpSpring(reducedMotion, speed),
                    label = "dock_icon_lift"
                )
                val itemModifier = if (selected) {
                    Modifier
                        .neuInset(cornerRadius = 24.dp, depth = 4.dp)
                        .animatedFxBorder(
                            cornerRadius = 24.dp,
                            fxMode = fxMode,
                            accentColor = primary,
                            baseBorderColor = neu.border,
                            strokeWidth = 1.25.dp,
                            intensity = 0.65f,
                            reducedMotion = reducedMotion,
                            speedMultiplier = speed
                        )
                } else {
                    Modifier
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .then(itemModifier)
                        .clip(RoundedCornerShape(24.dp))
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(item) }
                        )
                        .testTag("nav_${item.routeKey}")
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier
                            .size(21.dp)
                            .offset(y = liftDp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun NeumorphicRail(
    items: List<DockNavItem>,
    selectedRouteKey: String,
    onSelect: (DockNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val fxMode = LocalAnimationFxMode.current
    val reducedMotion = LocalReducedMotion.current
    val speed = LocalAnimationSpeed.current

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 24.dp, bottom = 24.dp, end = 8.dp)
            .width(84.dp)
            .neuRaised(cornerRadius = 32.dp, baseColor = neu.panel)
            .animatedFxBorder(
                cornerRadius = 32.dp,
                fxMode = fxMode,
                accentColor = primary,
                baseBorderColor = neu.border,
                strokeWidth = 1.dp,
                intensity = 0.45f,
                reducedMotion = reducedMotion,
                speedMultiplier = speed
            )
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items.forEach { item ->
            val selected = item.routeKey == selectedRouteKey
            val tint by animateColorAsState(
                targetValue = if (selected) primary else neu.mutedInk,
                animationSpec = AnimationEngine.bubblyColorSpec(reducedMotion, speed),
                label = "rail_tint"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.18f else 0.96f,
                animationSpec = AnimationEngine.bubblyScaleSpring(reducedMotion, speed),
                label = "rail_icon_scale"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .neuInset(cornerRadius = 20.dp, depth = 4.dp)
                                .animatedFxBorder(
                                    cornerRadius = 20.dp,
                                    fxMode = fxMode,
                                    accentColor = primary,
                                    baseBorderColor = neu.border,
                                    strokeWidth = 1.25.dp,
                                    intensity = 0.65f,
                                    reducedMotion = reducedMotion,
                                    speedMultiplier = speed
                                )
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(item) }
                    )
                    .testTag("nav_${item.routeKey}")
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = if (selected) item.selectedIcon else item.icon,
                    contentDescription = item.label,
                    tint = tint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1
                )
            }
        }
    }
}
