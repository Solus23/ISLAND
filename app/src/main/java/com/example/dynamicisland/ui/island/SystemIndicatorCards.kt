package com.example.dynamicisland.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
