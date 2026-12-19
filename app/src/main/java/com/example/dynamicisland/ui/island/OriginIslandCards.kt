package com.example.dynamicisland.ui.island

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PinnedDropItem
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.dynamicisland.engine.SmartActionOption

/**
 * OriginOS Atomic / Origin Island Smart Drop & Intent Recognition card.
 */
@Composable
fun ExpandedSmartDropCard(
    drop: IslandActivity.SmartDropActivity,
    pinnedDrops: List<PinnedDropItem>,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accent = tokens.accentColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_smart_drop_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (drop.previewBitmap != null) {
                val img = remember(drop.previewBitmap) { drop.previewBitmap.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = drop.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForActivity(drop),
                        contentDescription = drop.kind.label,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${drop.sourceLabel} • ${drop.kind.label}",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = drop.displayTitle,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (drop.rawContent != drop.displayTitle && drop.imageUri == null) {
                    Text(
                        text = drop.rawContent,
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { callbacks.onDismiss(drop) },
                modifier = Modifier.testTag("smart_drop_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss smart drop",
                    tint = tokens.secondaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            drop.actions.forEachIndexed { index, action ->
                SmartActionChipButton(
                    action = action,
                    isPrimary = index == 0,
                    accent = accent,
                    tokens = tokens,
                    onClick = { callbacks.onSmartDropAction(action, drop) }
                )
            }
        }

        if (pinnedDrops.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Transfer Shelf (${pinnedDrops.size}/4)",
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pinnedDrops.forEach { pinned ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.chipContainerColor)
                                .clickable { callbacks.onReopenPinnedDrop(pinned) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = pinned.label,
                                color = tokens.primaryTextColor,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove pinned item",
                                tint = tokens.secondaryTextColor,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(16.dp)
                                    .clickable { callbacks.onRemovePinnedDrop(pinned.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartActionChipButton(
    action: SmartActionOption,
    isPrimary: Boolean,
    accent: Color,
    tokens: LiquidGlassTokens,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isPrimary) accent.copy(alpha = 0.26f) else tokens.chipContainerColor,
            contentColor = if (isPrimary && !tokens.isLightGlass) Color.White else tokens.primaryTextColor
        ),
        modifier = Modifier.testTag("smart_action_${action.type.name.lowercase()}")
    ) {
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

/**
 * OriginOS / iOS Live Activity journey & progress card (delivery, ride, flight, navigation, downloads).
 */
@Composable
fun ExpandedLiveProgressCard(
    live: IslandActivity.LiveProgressActivity,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    callbacks: IslandInteractionCallbacks
) {
    val accent = tokens.accentColor
    val animatedProgress by animateFloatAsState(
        targetValue = live.progress.coerceIn(0f, 1f),
        animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
        label = "live_journey_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_live_progress_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val subtitleKind = when {
            live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.DOWNLOAD && live.isUpload -> "Upload"
            live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.DOWNLOAD -> "Download"
            live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.VOICE_RECORDING -> "Voice Recording"
            live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.NAVIGATION && live.navigationDirection != null ->
                live.navigationDirection.label
            else -> live.journeyKind.label
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.NAVIGATION && live.navigationDirection != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = navigationIconFor(live.navigationDirection),
                        contentDescription = live.navigationDirection.label,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                BitmapOrIconBadge(
                    bitmap = live.appIcon,
                    fallbackIcon = iconForActivity(live),
                    tint = accent,
                    contentDescription = live.appName,
                    sizeDp = 42,
                    roundedSquare = true
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${live.appName} • $subtitleKind",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Text(
                    text = live.title,
                    color = tokens.primaryTextColor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = live.subtitle,
                    color = tokens.secondaryTextColor,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                val badgeText = live.distanceLabel?.takeIf {
                    live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.NAVIGATION
                } ?: live.etaLabel
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = accent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = { callbacks.onOpenSource(live) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open tracking app",
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.DOWNLOAD) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (live.isIndeterminate) {
                    androidx.compose.material3.LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = accent,
                        trackColor = tokens.insetColor
                    )
                } else {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = accent,
                        trackColor = tokens.insetColor
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (live.isUpload) "Uploading…" else "Downloading…",
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = if (live.isIndeterminate) "In progress" else "${(animatedProgress * 100).toInt()}%",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (live.journeyKind == com.example.dynamicisland.domain.model.JourneyKind.VOICE_RECORDING) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = tokens.insetColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recording active",
                        color = tokens.secondaryTextColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = live.etaLabel,
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            // OriginOS-style route track with moving marker dot & dashed remaining path
            val markerFraction = if (live.isIndeterminate) 0.5f else animatedProgress
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                    val cy = size.height / 2f
                    val pad = 12.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val endX = pad + usableW
                    val currentX = pad + usableW * markerFraction

                    // Remaining dashed path
                    drawLine(
                        color = tokens.insetColor,
                        start = Offset(currentX, cy),
                        end = Offset(endX, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                    // Completed glowing solid path
                    drawLine(
                        color = accent,
                        start = Offset(pad, cy),
                        end = Offset(currentX, cy),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Origin dot
                    drawCircle(
                        color = accent,
                        radius = 4.dp.toPx(),
                        center = Offset(pad, cy)
                    )
                    // Destination dot
                    drawCircle(
                        color = tokens.primaryTextColor.copy(alpha = 0.35f),
                        radius = 4.dp.toPx(),
                        center = Offset(endX, cy)
                    )
                    // Moving glowing capsule halo
                    drawCircle(
                        color = accent.copy(alpha = 0.30f),
                        radius = 11.dp.toPx(),
                        center = Offset(currentX, cy)
                    )
                    drawCircle(
                        color = accent,
                        radius = 6.dp.toPx(),
                        center = Offset(currentX, cy)
                    )
                }
            }
        }

        // Exposed live-activity app controls (Pause, Resume, Cancel, Stop Recording, etc.) + Open / Dismiss
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            live.actions.take(4).forEach { action ->
                FilledTonalButton(
                    onClick = { callbacks.onTriggerNotificationAction(action.pendingIntent) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = accent.copy(alpha = 0.22f),
                        contentColor = tokens.primaryTextColor
                    ),
                    modifier = Modifier.testTag("live_progress_action_btn")
                ) {
                    Text(action.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            FilledTonalButton(
                onClick = { callbacks.onOpenSource(live) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.chipContainerColor,
                    contentColor = tokens.primaryTextColor
                ),
                modifier = Modifier.testTag("live_progress_open_btn")
            ) {
                Text("Open", maxLines = 1)
            }
            FilledTonalButton(
                onClick = { callbacks.onDismiss(live) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.insetColor,
                    contentColor = tokens.secondaryTextColor
                ),
                modifier = Modifier.testTag("live_progress_dismiss_btn")
            ) {
                Text("Dismiss", maxLines = 1)
            }
        }
    }
}

/**
 * Glowing docking target shown when dragging text, links, or images across apps onto Origin Island.
 */
@Composable
fun DragDropTargetContent(
    isHovered: Boolean,
    tokens: LiquidGlassTokens
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FIXED_EXPANDED_HEIGHT_DP)
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag("drag_drop_target_zone"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tokens.accentColor.copy(alpha = if (isHovered) 0.36f else 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MoveToInbox,
                contentDescription = "Drop into Origin Island",
                tint = tokens.accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = if (isHovered) "Release to Drop Here" else "Drop to Origin Island",
                color = tokens.primaryTextColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Auto-detects links, OTPs, addresses, phones & images",
                color = tokens.secondaryTextColor,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
