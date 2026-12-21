package com.example.dynamicisland.ui.island

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.data.CustomActivityIconRepository
import com.example.dynamicisland.domain.model.ActivityHistoryEntry
import com.example.dynamicisland.domain.model.ActivityHistoryStatus
import com.example.dynamicisland.domain.model.CustomIconAssignment
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.NotificationGroup
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalInset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class ResolvedCustomIcon(
    val vector: ImageVector? = null,
    val image: ImageBitmap? = null
)

val LocalCustomIconResolver = compositionLocalOf<(packageName: String?, activityTypeKey: String) -> ResolvedCustomIcon?> {
    { _, _ -> null }
}

val LocalCustomIconAssignments = compositionLocalOf<Map<String, CustomIconAssignment>> { emptyMap() }

val LocalActivityHistoryEntries = compositionLocalOf<List<ActivityHistoryEntry>> { emptyList() }

@Immutable
data class ActivityHistoryActions(
    val onRemoveEntry: (String) -> Unit = {},
    val onClearAll: () -> Unit = {}
)

val LocalActivityHistoryActions = compositionLocalOf { ActivityHistoryActions() }

@Immutable
data class HapticCallbackHolder(
    val onEvent: (com.example.dynamicisland.domain.model.HapticEvent) -> Unit = {}
)

val LocalHapticSync = compositionLocalOf { HapticCallbackHolder() }

/**
 * Renders a custom-assigned activity icon (imported PNG or built-in vector) if configured,
 * otherwise returns false so the caller draws the normal app icon/bitmap/vector.
 */
@Composable
fun CustomIconIfAssigned(
    packageName: String?,
    activityTypeKey: String,
    tint: Color,
    sizeDp: Dp,
    cornerRadiusDp: Dp = 8.dp,
    contentDescription: String? = null
): Boolean {
    val resolver = LocalCustomIconResolver.current
    val resolved = resolver(packageName, activityTypeKey) ?: return false
    val shape = RoundedCornerShape(cornerRadiusDp)
    when {
        resolved.image != null -> {
            Image(
                bitmap = resolved.image,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp)
                    .clip(shape)
                    .testTag("custom_activity_icon_image")
            )
            return true
        }
        resolved.vector != null -> {
            Box(
                modifier = Modifier
                    .size(sizeDp)
                    .clip(shape)
                    .background(tint.copy(alpha = 0.2f))
                    .testTag("custom_activity_icon_vector"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = resolved.vector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(sizeDp * 0.62f)
                )
            }
            return true
        }
        else -> return false
    }
}

/**
 * Subtle page indicator dots rendered inside the extended-pill header (Phase 3).
 */
@Composable
fun ExtendedPageIndicatorRow(
    pageCount: Int,
    currentPage: Int,
    accentColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    if (pageCount <= 1) return
    val visibleDots = pageCount.coerceAtMost(7)
    val activeDot = currentPage.coerceIn(0, visibleDots - 1)
    Row(
        modifier = modifier.testTag("extended_page_indicators"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until visibleDots) {
            val isActive = i == activeDot
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(if (isActive) 12.dp else 4.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accentColor else inactiveColor.copy(alpha = 0.35f))
            )
        }
    }
}

/**
 * Smart Activity History view inside the extended pill (Phase 6).
 */
@Composable
fun SmartActivityHistoryPanel(
    entries: List<ActivityHistoryEntry>,
    tokens: LiquidGlassTokens,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedApp by remember { mutableStateOf<String?>(null) }
    val appNames = remember(entries) {
        entries.map { it.appName.ifBlank { "System" } }.distinct().take(6)
    }
    val filtered = remember(entries, selectedApp) {
        if (selectedApp == null) entries else entries.filter { it.appName.ifBlank { "System" } == selectedApp }
    }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("smart_activity_history_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Activity History",
                    tint = tokens.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Recent Activity (${filtered.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.primaryTextColor
                )
            }
            if (entries.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.accentColor.copy(alpha = 0.16f))
                        .clickable { onClearAll() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("history_clear_all_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear activity history",
                            tint = tokens.accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Clear",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentColor
                        )
                    }
                }
            }
        }

        if (appNames.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterPillChip(
                    label = "All",
                    selected = selectedApp == null,
                    accent = tokens.accentColor,
                    onClick = { selectedApp = null }
                )
                appNames.forEach { app ->
                    FilterPillChip(
                        label = app,
                        selected = selectedApp == app,
                        accent = tokens.accentColor,
                        onClick = { selectedApp = if (selectedApp == app) null else app }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recent activity yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryTextColor,
                    modifier = Modifier.testTag("history_empty_state")
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filtered.take(20), key = { "${it.id}_${it.startTimeMs}" }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalCard)
                            .border(1.dp, CharcoalBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.appName} • ${item.status.label} • ${timeFormat.format(Date(item.endTimeMs ?: item.startTimeMs))}",
                                fontSize = 10.sp,
                                color = if (item.status == ActivityHistoryStatus.ACTIVE) tokens.accentColor else tokens.secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onRemove(item.id) },
                            modifier = Modifier.testTag("history_remove_item_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove history item",
                                tint = tokens.secondaryTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else CharcoalInset)
            .border(1.dp, if (selected) accent else CharcoalBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) accent else Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Expandable smart notification group card strip inside the extended pill (Phase 8).
 */
@Composable
fun SmartNotificationGroupStrip(
    groups: List<NotificationGroup>,
    activeAlertId: String,
    expandByDefault: Boolean,
    tokens: LiquidGlassTokens,
    onSelectNotification: (String) -> Unit,
    onDismissNotification: (IslandActivity.NotificationAlert) -> Unit,
    modifier: Modifier = Modifier
) {
    if (groups.isEmpty()) return
    var expandedKey by remember(expandByDefault) {
        mutableStateOf(if (expandByDefault) groups.firstOrNull()?.groupKey else null)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_notification_groups"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        groups.take(4).forEach { grp ->
            val isOpen = expandedKey == grp.groupKey
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CharcoalCard)
                    .border(
                        1.dp,
                        if (isOpen) tokens.accentColor.copy(alpha = 0.5f) else CharcoalBorder,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedKey = if (isOpen) null else grp.groupKey
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("notification_group_header"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val usedCustom = CustomIconIfAssigned(
                        packageName = grp.packageName,
                        activityTypeKey = "NOTIFICATION",
                        tint = tokens.accentColor,
                        sizeDp = 18.dp,
                        cornerRadiusDp = 5.dp,
                        contentDescription = grp.appName
                    )
                    if (!usedCustom) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(tokens.accentColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = grp.appName.take(1).uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentColor
                            )
                        }
                    }
                    Text(
                        text = grp.conversationTitle ?: grp.appName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.accentColor.copy(alpha = 0.22f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${grp.count}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentColor
                        )
                    }
                    Icon(
                        imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isOpen) "Collapse group" else "Expand group",
                        tint = tokens.secondaryTextColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                AnimatedVisibility(visible = isOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        grp.notifications.take(5).forEach { notif ->
                            val selected = notif.id == activeAlertId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) tokens.accentColor.copy(alpha = 0.14f) else CharcoalInset)
                                    .clickable { onSelectNotification(notif.id) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${notif.title}: ${notif.text}",
                                    fontSize = 10.sp,
                                    color = tokens.primaryTextColor.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (notif.isClearable) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onDismissNotification(notif) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss notification",
                                            tint = tokens.secondaryTextColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun buildCustomIconResolver(
    repository: CustomActivityIconRepository?,
    assignmentsJson: String
): (packageName: String?, activityTypeKey: String) -> ResolvedCustomIcon? {
    val map = CustomActivityIconRepository.decodeAssignments(assignmentsJson)
    if (map.isEmpty()) return { _, _ -> null }
    return { pkg, typeKey ->
        val assigned = CustomActivityIconRepository.resolveForActivity(map, pkg, typeKey)
        if (assigned == null) {
            null
        } else {
            ResolvedCustomIcon(
                vector = CustomActivityIconRepository.vectorForBuiltIn(assigned.builtInIconId),
                image = repository?.loadCachedImage(assigned.imageFileName)
            ).takeIf { it.vector != null || it.image != null }
        }
    }
}
