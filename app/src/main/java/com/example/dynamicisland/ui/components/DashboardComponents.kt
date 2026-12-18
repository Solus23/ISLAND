package com.example.dynamicisland.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralCall
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.neu
import kotlin.math.roundToInt

@Composable
fun GlassDashboardCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    NeumorphicCard(
        modifier = modifier,
        cornerRadius = 26.dp,
        elevation = 11.dp,
        offset = 5.dp,
        contentPadding = 18.dp,
        verticalSpacing = 12.dp,
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.mutedInk
            )
        }
    }
}

@Composable
fun ToggleSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.52f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeumorphicIconWell(
            icon = icon,
            contentDescription = title,
            tint = if (checked && enabled) accentColor else neu.mutedInk,
            size = 42.dp,
            iconSize = 20.dp,
            inset = true
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = neu.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.mutedInk
            )
        }

        NeumorphicSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            accentColor = accentColor,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun SliderSettingRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueFormatter: (Float) -> String,
    onValueChange: (Float) -> Unit,
    testTag: String,
    steps: Int = 0,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = neu.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .neuInset(cornerRadius = 12.dp, depth = 3.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = valueFormatter(value),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = neu.inset,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun StatusBadgePill(
    label: String,
    isActive: Boolean,
    activeColor: Color = EmeraldCharge,
    inactiveColor: Color = CoralCall,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val resolvedColor = if (isActive) {
        if (activeColor == EmeraldCharge) neu.success else activeColor
    } else {
        if (inactiveColor == CoralCall) neu.warning else inactiveColor
    }

    Row(
        modifier = modifier
            .neuInset(
                cornerRadius = 50.dp,
                fillColor = neu.inset,
                depth = 3.5.dp
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(resolvedColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = resolvedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PermissionRowCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    isOptional: Boolean = false,
    onGrantClick: () -> Unit,
    testTag: String,
    actionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val tint = if (isGranted) neu.success else MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 20.dp, depth = 4.5.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeumorphicIconWell(
            icon = icon,
            contentDescription = title,
            tint = tint,
            size = 42.dp,
            iconSize = 21.dp,
            inset = false
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = neu.ink
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.mutedInk
            )
        }

        Spacer(Modifier.width(4.dp))

        if (isGranted) {
            StatusBadgePill(
                label = "Active",
                isActive = true,
                activeColor = neu.success
            )
        } else {
            NeumorphicPillButton(
                text = actionLabel ?: if (isOptional) "Enable" else "Grant",
                onClick = onGrantClick,
                emphasized = !isOptional,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

fun Float.roundToIntStep(): Int = this.roundToInt()
