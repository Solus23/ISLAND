package com.example.dynamicisland.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.dynamicisland.engine.LiquidGlassTokens

@Composable
fun ExpandedRingerCard(
    ringer: IslandActivity.RingerStatus,
    tokens: LiquidGlassTokens
) {
    val accent = tokens.accentColor
    val subtitle = when (ringer.mode) {
        RingerModeState.SILENT -> "Calls & alerts are muted"
        RingerModeState.VIBRATE -> "Haptic alerts active"
        RingerModeState.RING -> "Ringer sound enabled"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_ringer_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconForActivity(ringer),
                contentDescription = ringer.mode.label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sound Mode",
                color = accent,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = ringer.mode.label,
                color = tokens.primaryTextColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = tokens.secondaryTextColor,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ExpandedFlashlightCard(
    flashlight: IslandActivity.FlashlightStatus,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accent = tokens.accentColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_flashlight_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(flashlight),
                    contentDescription = "Flashlight active",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "Flashlight",
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Torch is currently on",
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        FilledTonalButton(
            onClick = callbacks::onTurnOffFlashlight,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = accent.copy(alpha = 0.26f),
                contentColor = tokens.primaryTextColor
            ),
            modifier = Modifier.testTag("flashlight_turn_off_btn")
        ) {
            Text("Turn Off", maxLines = 1)
        }
    }
}

@Composable
fun ExpandedDeviceStatusCard(
    status: IslandActivity.DeviceStatusActivity,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accent = tokens.accentColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_device_status_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tokens.insetColor)
                        .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForActivity(status),
                        contentDescription = status.title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Device Status",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = status.title,
                        color = tokens.primaryTextColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = status.subtitle,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.insetColor)
                        .border(BorderStroke(1.dp, accent.copy(alpha = 0.55f)), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (status.isActive) "Active" else "Off",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = { callbacks.onDismiss(status) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss device status",
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (status.isApiLimited) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.insetColor)
                    .border(BorderStroke(1.dp, tokens.borderColor), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "OS API limit: Android restricts full details for this indicator without system privileges.",
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
