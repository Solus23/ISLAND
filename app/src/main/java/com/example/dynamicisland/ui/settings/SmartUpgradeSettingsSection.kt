package com.example.dynamicisland.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.data.CustomActivityIconRepository
import com.example.dynamicisland.domain.model.ActivityPriorityMode
import com.example.dynamicisland.domain.model.ActivityType
import com.example.dynamicisland.domain.model.BuiltInActivityIcon
import com.example.dynamicisland.domain.model.CustomIconAssignment
import com.example.dynamicisland.domain.model.ExtendedPanelPreset
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.NotificationGroupPriorityMode
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicSegmentBar
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.roundToIntStep
import com.example.ui.theme.neu

/**
 * Settings controls for Adaptive Extended-Pill Sizing, Swipeable Pages, Liquid Morph,
 * Context-Aware Priority, Smart Activity History, Haptic Sync, Notification Grouping,
 * and Custom Activity Icons (Phases 2–9 & 11).
 */
@Composable
fun AdaptiveExperienceSettingsCard(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit
) {
    val neu = MaterialTheme.neu
    GlassDashboardCard(modifier = Modifier.testTag("adaptive_experience_settings_card")) {
        Text(
            text = "Adaptive Pill & Motion",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        ToggleSettingRow(
            title = "Adaptive Extended-Pill Sizing",
            subtitle = "Size panels dynamically by activity, text length & font scale",
            icon = Icons.Rounded.OpenInFull,
            checked = prefs.adaptiveExpandedSizingEnabled,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(adaptiveExpandedSizingEnabled = v) } },
            testTag = "toggle_adaptive_sizing"
        )
        Text(
            text = "Preferred Panel Layout",
            style = MaterialTheme.typography.labelLarge,
            color = neu.mutedInk
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExtendedPanelPreset.entries.forEach { preset ->
                val selected = prefs.preferredPanelPreset == preset
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else neu.inset)
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else neu.border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onUpdatePrefs { it.copy(preferredPanelPreset = preset) } }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("panel_preset_${preset.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.primary else neu.ink
                    )
                }
            }
        }
        ToggleSettingRow(
            title = "Swipeable Activity Pages",
            subtitle = "Swipe horizontally inside the extended pill between activities",
            icon = Icons.Rounded.SwipeLeft,
            checked = prefs.swipeablePagesEnabled,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(swipeablePagesEnabled = v) } },
            testTag = "toggle_swipeable_pages"
        )
        ToggleSettingRow(
            title = "Show Page Indicators",
            subtitle = "Subtle dots in the extended header when multiple pages exist",
            icon = Icons.Rounded.Tune,
            checked = prefs.showPageIndicators,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(showPageIndicators = v) } },
            testTag = "toggle_page_indicators"
        )
        ToggleSettingRow(
            title = "Liquid Morph Transitions",
            subtitle = "Continuous spring-driven morph & content synchronization",
            icon = Icons.Rounded.AutoAwesome,
            checked = prefs.liquidMorphEnabled,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(liquidMorphEnabled = v) } },
            testTag = "toggle_liquid_morph"
        )
        if (prefs.liquidMorphEnabled) {
            SliderSettingRow(
                label = "Liquid Morph Intensity",
                value = prefs.liquidMorphIntensity,
                valueRange = 0.2f..1.0f,
                valueFormatter = { "${(it * 100).roundToIntStep()}%" },
                onValueChange = { v -> onUpdatePrefs { it.copy(liquidMorphIntensity = v) } },
                testTag = "slider_liquid_morph_intensity"
            )
        }
    }
}

@Composable
fun ActivityIntelligenceAndGroupingCard(
    prefs: IslandPreferences,
    historyCount: Int,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onClearActivityHistory: () -> Unit
) {
    val neu = MaterialTheme.neu
    GlassDashboardCard(modifier = Modifier.testTag("intelligence_grouping_settings_card")) {
        Text(
            text = "Intelligence, Grouping & History",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        ToggleSettingRow(
            title = "Context-Aware Presentation",
            subtitle = "Tailor pill layout and order to the active task",
            icon = Icons.Rounded.AutoAwesome,
            checked = prefs.contextAwareEnabled,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(contextAwareEnabled = v) } },
            testTag = "toggle_context_aware"
        )
        Text(
            text = "Activity Priority Mode",
            style = MaterialTheme.typography.labelLarge,
            color = neu.mutedInk
        )
        NeumorphicSegmentBar(
            options = ActivityPriorityMode.entries,
            selected = prefs.activityPriorityMode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdatePrefs { it.copy(activityPriorityMode = mode) } },
            testTagPrefix = "priority_mode"
        )
        ToggleSettingRow(
            title = "Smart Notification Grouping",
            subtitle = "Group messages by app & conversation with priority sorting",
            icon = Icons.Rounded.FolderCopy,
            checked = prefs.enableNotificationGrouping,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(enableNotificationGrouping = v) } },
            testTag = "toggle_notification_grouping"
        )
        if (prefs.enableNotificationGrouping) {
            NeumorphicSegmentBar(
                options = NotificationGroupPriorityMode.entries,
                selected = prefs.groupPriorityOrder,
                labelProvider = { it.label },
                onSelect = { mode -> onUpdatePrefs { it.copy(groupPriorityOrder = mode) } },
                testTagPrefix = "group_priority"
            )
            ToggleSettingRow(
                title = "Expand Groups by Default",
                subtitle = "Automatically reveal grouped items when viewing alerts",
                icon = Icons.Rounded.Tune,
                checked = prefs.groupExpandByDefault,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(groupExpandByDefault = v) } },
                testTag = "toggle_group_expand_default"
            )
        }
        ToggleSettingRow(
            title = "Smart Activity History",
            subtitle = "Keep recent completed activities inside the extended pill ($historyCount saved)",
            icon = Icons.Rounded.History,
            checked = prefs.enableActivityHistory,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(enableActivityHistory = v) } },
            testTag = "toggle_activity_history"
        )
        if (prefs.enableActivityHistory) {
            SliderSettingRow(
                label = "History Retention",
                value = prefs.activityHistoryRetentionDays.toFloat(),
                valueRange = 1f..30f,
                steps = 28,
                valueFormatter = { "${it.roundToIntStep()}d" },
                onValueChange = { v -> onUpdatePrefs { it.copy(activityHistoryRetentionDays = v.roundToIntStep()) } },
                testTag = "slider_history_retention"
            )
            SliderSettingRow(
                label = "Max Stored Entries",
                value = prefs.activityHistoryMaxItems.toFloat(),
                valueRange = 20f..200f,
                steps = 8,
                valueFormatter = { "${it.roundToIntStep()}" },
                onValueChange = { v -> onUpdatePrefs { it.copy(activityHistoryMaxItems = v.roundToIntStep()) } },
                testTag = "slider_history_max_items"
            )
            NeumorphicPillButton(
                text = "Clear Activity History",
                icon = Icons.Rounded.DeleteSweep,
                onClick = onClearActivityHistory,
                modifier = Modifier.testTag("settings_clear_activity_history_btn")
            )
        }
    }
}

@Composable
fun HapticSyncSettingsCard(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit
) {
    val neu = MaterialTheme.neu
    GlassDashboardCard(modifier = Modifier.testTag("haptic_sync_settings_card")) {
        Text(
            text = "Haptic Animation Sync",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        SliderSettingRow(
            label = "Haptic Intensity",
            value = prefs.hapticIntensity,
            valueRange = 0.1f..1.0f,
            valueFormatter = { "${(it * 100).roundToIntStep()}%" },
            onValueChange = { v -> onUpdatePrefs { it.copy(hapticIntensity = v) } },
            testTag = "slider_haptic_intensity"
        )
        ToggleSettingRow(
            title = "Pill Expansion",
            subtitle = "Pulse when expanding compact pill",
            icon = Icons.Rounded.Vibration,
            checked = prefs.hapticOnExpand,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticOnExpand = v) } },
            testTag = "toggle_haptic_expand"
        )
        ToggleSettingRow(
            title = "Pill Collapse",
            subtitle = "Light tap when collapsing to compact",
            icon = Icons.Rounded.Vibration,
            checked = prefs.hapticOnCollapse,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticOnCollapse = v) } },
            testTag = "toggle_haptic_collapse"
        )
        ToggleSettingRow(
            title = "Activity Page Switch",
            subtitle = "Tick when swiping to a new page",
            icon = Icons.Rounded.Vibration,
            checked = prefs.hapticOnPageSwitch,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticOnPageSwitch = v) } },
            testTag = "toggle_haptic_page"
        )
        ToggleSettingRow(
            title = "Notification Arrival",
            subtitle = "Gentle pulse on new notifications",
            icon = Icons.Rounded.Vibration,
            checked = prefs.hapticOnNotifArrival,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticOnNotifArrival = v) } },
            testTag = "toggle_haptic_arrival"
        )
        ToggleSettingRow(
            title = "Dismissal & Transitions",
            subtitle = "Confirm dismissals and major switches",
            icon = Icons.Rounded.Vibration,
            checked = prefs.hapticOnDismiss,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticOnDismiss = v, hapticOnTransitions = v) } },
            testTag = "toggle_haptic_dismiss"
        )
    }
}

@Composable
fun CustomActivityIconsSettingsCard(
    prefs: IslandPreferences,
    installedApps: List<InstalledAppInfo>,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onImportCustomIconUri: (targetKey: String, uri: Uri) -> Unit,
    onClearCustomIcon: (targetKey: String) -> Unit
) {
    val neu = MaterialTheme.neu
    val targets = remember(installedApps) {
        val typeTargets = listOf(
            "type:${ActivityType.MEDIA.name}" to "Media",
            "type:${ActivityType.NOTIFICATION.name}" to "Alerts",
            "type:${ActivityType.CALL.name}" to "Calls",
            "type:${ActivityType.TIMER.name}" to "Timer",
            "type:${ActivityType.BATTERY.name}" to "Battery",
            "type:${ActivityType.LIVE_PROGRESS.name}" to "Live Progress"
        )
        val appTargets = installedApps.take(8).map { it.packageName to it.appName }
        typeTargets + appTargets
    }
    var selectedTargetKey by remember { mutableStateOf(targets.first().first) }
    val assignments = remember(prefs.customIconAssignmentsJson) {
        CustomActivityIconRepository.decodeAssignments(prefs.customIconAssignmentsJson)
    }
    val currentAssignment = assignments[selectedTargetKey]

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportCustomIconUri(selectedTargetKey, uri)
        }
    }

    GlassDashboardCard(modifier = Modifier.testTag("custom_activity_icons_card")) {
        Text(
            text = "Custom Activity Icons",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        Text(
            text = "Assign built-in icons or import an image via Android Photo Picker (original app icons stay untouched).",
            style = MaterialTheme.typography.bodySmall,
            color = neu.mutedInk
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            targets.forEach { (key, label) ->
                val selected = selectedTargetKey == key
                val hasCustom = assignments.containsKey(key)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else neu.inset)
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else if (hasCustom) neu.success else neu.border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedTargetKey = key }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hasCustom) "$label •" else label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.primary else neu.ink
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuiltInActivityIcon.entries.forEach { iconEntry ->
                val vector = CustomActivityIconRepository.vectorForBuiltIn(iconEntry.id)
                val selected = currentAssignment?.builtInIconId == iconEntry.id
                if (vector != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else neu.inset)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else neu.border,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                val next = assignments.toMutableMap().apply {
                                    put(selectedTargetKey, CustomIconAssignment(selectedTargetKey, builtInIconId = iconEntry.id))
                                }
                                onUpdatePrefs {
                                    it.copy(customIconAssignmentsJson = CustomActivityIconRepository.encodeAssignments(next))
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("custom_icon_builtin_${iconEntry.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = vector,
                                contentDescription = iconEntry.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else neu.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = iconEntry.label,
                                fontSize = 9.sp,
                                color = neu.mutedInk
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeumorphicPillButton(
                text = "Import Image",
                icon = Icons.Rounded.Image,
                onClick = {
                    pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_icon_import_btn")
            )
            NeumorphicPillButton(
                text = "Restore Default",
                icon = Icons.Rounded.Restore,
                onClick = { onClearCustomIcon(selectedTargetKey) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_icon_restore_btn")
            )
        }
    }
}
