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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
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
import com.example.ui.theme.NeumorphicColors
import com.example.ui.theme.neu

/**
 * Draws a tactile dual-shadow raised soft-neumorphic surface behind the composable.
 * Apply BEFORE any [clip] modifier and leave outer padding so soft shadows are not clipped.
 */
@Composable
fun Modifier.neuRaised(
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 10.dp,
    offset: Dp = 5.dp,
    baseColor: Color = MaterialTheme.neu.base,
    strokeWidth: Dp = 0.85.dp,
    accentRim: Color? = null,
    neu: NeumorphicColors = MaterialTheme.neu
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val blurPx = elevation.toPx().coerceAtLeast(0.5f)
    val offPx = offset.toPx()
    val strokePx = strokeWidth.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val baseArgb = baseColor.toArgb()
    val lightArgb = neu.highlightShadow.toArgb()
    val darkArgb = neu.castShadow.toArgb()

    val rimBrush = if (accentRim != null) {
        Brush.linearGradient(
            colors = listOf(accentRim.copy(alpha = 0.55f), accentRim.copy(alpha = 0.14f), neu.rimDark),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(neu.rimLight, Color.Transparent, neu.rimDark),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    }

    val shadowPaint = Paint().apply {
        asFrameworkPaint().isAntiAlias = true
    }

    onDrawBehind {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            drawIntoCanvas { canvas ->
                val fw = shadowPaint.asFrameworkPaint()
                fw.color = baseArgb
                fw.setShadowLayer(blurPx, -offPx, -offPx, lightArgb)
                canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, shadowPaint)

                fw.setShadowLayer(blurPx, offPx, offPx, darkArgb)
                canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, shadowPaint)

                fw.clearShadowLayer()
                canvas.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, shadowPaint)
            }
        } else {
            // Smooth multi-pass layered shadow fallback for API 26-27
            val steps = 3
            for (i in steps downTo 1) {
                val frac = i / steps.toFloat()
                val alphaScale = (1f - frac * 0.65f) * 0.36f
                val spread = offPx * frac
                drawRoundRect(
                    color = neu.highlightShadow.copy(alpha = neu.highlightShadow.alpha * alphaScale),
                    topLeft = Offset(-spread, -spread),
                    size = size,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = neu.castShadow.copy(alpha = neu.castShadow.alpha * alphaScale),
                    topLeft = Offset(spread, spread),
                    size = size,
                    cornerRadius = corner
                )
            }
            drawRoundRect(color = baseColor, cornerRadius = corner)
        }

        if (strokePx > 0f) {
            val half = strokePx / 2f
            drawRoundRect(
                brush = rimBrush,
                topLeft = Offset(half, half),
                size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((radiusPx - half).coerceAtLeast(0f)),
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Draws a softly recessed/pressed soft-neumorphic surface behind the composable using
 * hardware-accelerated directional inner gradients (no software layer required).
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
    val depthPx = depth.toPx().coerceAtLeast(2f)
    val strokePx = strokeWidth.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val clipRoundPath = Path().apply {
        addRoundRect(RoundRect(Rect(Offset.Zero, size), corner))
    }

    val topShadow = Brush.verticalGradient(
        colors = listOf(neu.castShadow.copy(alpha = if (neu.isDark) 0.62f else 0.46f), Color.Transparent),
        startY = 0f,
        endY = depthPx * 1.9f
    )
    val leftShadow = Brush.horizontalGradient(
        colors = listOf(neu.castShadow.copy(alpha = if (neu.isDark) 0.50f else 0.36f), Color.Transparent),
        startX = 0f,
        endX = depthPx * 1.8f
    )
    val bottomLight = Brush.verticalGradient(
        colors = listOf(Color.Transparent, neu.highlightShadow.copy(alpha = if (neu.isDark) 0.42f else 0.68f)),
        startY = (size.height - depthPx * 1.7f).coerceAtLeast(0f),
        endY = size.height
    )
    val rightLight = Brush.horizontalGradient(
        colors = listOf(Color.Transparent, neu.highlightShadow.copy(alpha = if (neu.isDark) 0.34f else 0.56f)),
        startX = (size.width - depthPx * 1.6f).coerceAtLeast(0f),
        endX = size.width
    )
    val innerRim = Brush.linearGradient(
        colors = listOf(neu.rimDark, Color.Transparent, neu.rimLight),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )

    onDrawBehind {
        drawRoundRect(color = fillColor, cornerRadius = corner)
        clipPath(clipRoundPath) {
            drawRect(brush = topShadow, size = Size(size.width, depthPx * 1.9f))
            drawRect(brush = leftShadow, size = Size(depthPx * 1.8f, size.height))
            drawRect(
                brush = bottomLight,
                topLeft = Offset(0f, (size.height - depthPx * 1.7f).coerceAtLeast(0f)),
                size = Size(size.width, depthPx * 1.7f)
            )
            drawRect(
                brush = rightLight,
                topLeft = Offset((size.width - depthPx * 1.6f).coerceAtLeast(0f), 0f),
                size = Size(depthPx * 1.6f, size.height)
            )
        }
        val half = strokePx / 2f
        drawRoundRect(
            brush = innerRim,
            topLeft = Offset(half, half),
            size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((radiusPx - half).coerceAtLeast(0f)),
            style = Stroke(width = strokePx)
        )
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
    val trackColor by animateColorAsState(
        targetValue = if (checked && enabled) accentColor.copy(alpha = if (neu.isDark) 0.30f else 0.22f) else neu.inset,
        animationSpec = tween(200),
        label = "neu_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = tween(200),
        label = "neu_switch_thumb"
    )
    val ledColor by animateColorAsState(
        targetValue = if (checked) accentColor else neu.mutedInk.copy(alpha = 0.35f),
        animationSpec = tween(200),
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val containerColor = if (emphasized && enabled) {
        if (neu.isDark) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.14f)
    } else {
        neu.base
    }
    val contentColor = if (emphasized || tint != MaterialTheme.colorScheme.primary) tint else neu.ink
    val depthModifier = if (pressed && enabled) {
        Modifier.neuInset(cornerRadius = 24.dp, fillColor = neu.inset, depth = 4.dp)
    } else {
        Modifier.neuRaised(
            cornerRadius = 24.dp,
            elevation = if (emphasized) 8.dp else 6.dp,
            offset = if (emphasized) 4.dp else 3.dp,
            baseColor = containerColor,
            accentRim = if (emphasized && enabled) tint else null
        )
    }

    Row(
        modifier = modifier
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
                animationSpec = tween(180),
                label = "segment_text"
            )
            val pillModifier = if (isSelected) {
                Modifier.neuRaised(
                    cornerRadius = 15.dp,
                    elevation = 5.dp,
                    offset = 2.5.dp,
                    accentRim = primary.copy(alpha = 0.7f)
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .weight(1f)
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
    val activeAccent = when {
        isEnabled && isActiveRunning -> neu.success
        isEnabled -> MaterialTheme.colorScheme.primary
        else -> neu.mutedInk
    }
    val glowColor by animateColorAsState(
        targetValue = activeAccent,
        animationSpec = tween(260),
        label = "power_glow"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 26.dp, elevation = 11.dp, offset = 5.dp)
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
                .size(100.dp)
                .neuInset(cornerRadius = 50.dp, depth = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isEnabled) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    drawCircle(
                        color = glowColor.copy(alpha = 0.42f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(if (pressed) 72.dp else 76.dp)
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tileModifier = if (pressed) {
        Modifier.neuInset(cornerRadius = 22.dp, depth = 5.dp)
    } else {
        Modifier.neuRaised(cornerRadius = 22.dp, elevation = 8.dp, offset = 4.dp)
    }

    Column(
        modifier = modifier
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
        NeumorphicIconWell(
            icon = icon,
            contentDescription = label,
            tint = tint,
            size = 40.dp,
            iconSize = 20.dp,
            inset = true
        )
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
    val clamped = percent.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = tween(550),
        label = "score_ring_sweep"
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
                sweepAngle = animatedSweep.coerceAtLeast(8f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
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
                .neuRaised(cornerRadius = 32.dp, elevation = 14.dp, offset = 6.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.routeKey == selectedRouteKey
                val tint by animateColorAsState(
                    targetValue = if (selected) primary else neu.mutedInk,
                    animationSpec = tween(180),
                    label = "dock_tint"
                )
                val itemModifier = if (selected) {
                    Modifier.neuInset(cornerRadius = 24.dp, depth = 4.dp)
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
                        modifier = Modifier.size(21.dp)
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

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 24.dp, bottom = 24.dp, end = 8.dp)
            .width(84.dp)
            .neuRaised(cornerRadius = 32.dp, elevation = 12.dp, offset = 5.dp)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items.forEach { item ->
            val selected = item.routeKey == selectedRouteKey
            val tint by animateColorAsState(
                targetValue = if (selected) primary else neu.mutedInk,
                animationSpec = tween(180),
                label = "rail_tint"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .then(if (selected) Modifier.neuInset(cornerRadius = 20.dp, depth = 4.dp) else Modifier)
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
                    modifier = Modifier.size(22.dp)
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
