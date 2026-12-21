package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IdleTapAction
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.TapAction
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicIconWell
import com.example.dynamicisland.ui.components.NeumorphicSegmentBar
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.components.roundToIntStep
import com.example.ui.theme.neu

@Composable
fun GesturesScreen(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("gestures_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Gestures & Touch",
                subtitle = "Fine-tune how your pill responds to taps, holds, and swipes"
            )
        }

        // Visual 3-tile gesture map
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GestureMapTile(
                    gesture = "Tap",
                    summary = when (prefs.tapAction) {
                        TapAction.EXPAND_COLLAPSE -> "Expand"
                        TapAction.OPEN_APP -> "Open App"
                        TapAction.TOGGLE_PLAYBACK -> "Play / Pause"
                    },
                    icon = Icons.Rounded.TouchApp,
                    tint = primary,
                    modifier = Modifier.weight(1f)
                )
                GestureMapTile(
                    gesture = "Hold",
                    summary = when (prefs.longPressAction) {
                        LongPressAction.CONTEXT_MENU -> "Quick Menu"
                        LongPressAction.DISMISS_CURRENT -> "Dismiss"
                        LongPressAction.SWITCH_ACTIVITY -> "Next Pill"
                    },
                    icon = Icons.Rounded.TouchApp,
                    tint = secondary,
                    modifier = Modifier.weight(1f)
                )
                GestureMapTile(
                    gesture = "Swipe",
                    summary = when {
                        prefs.dragRepositionEnabled -> "Drag / Switch"
                        prefs.swipeHorizontalEnabled && prefs.swipeUpToDismissEnabled -> "Switch / Hide"
                        prefs.swipeHorizontalEnabled -> "Switch"
                        prefs.swipeUpToDismissEnabled -> "Dismiss Up"
                        else -> "Disabled"
                    },
                    icon = Icons.Rounded.SwapHoriz,
                    tint = neu.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Touch Actions
        item {
            GlassDashboardCard {
                Text(
                    text = "Touch Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                Text(
                    text = stringResource(R.string.tap_action_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = TapAction.entries,
                    selected = prefs.tapAction,
                    labelProvider = { action ->
                        when (action) {
                            TapAction.EXPAND_COLLAPSE -> "Expand"
                            TapAction.OPEN_APP -> "Open App"
                            TapAction.TOGGLE_PLAYBACK -> "Play / Pause"
                        }
                    },
                    onSelect = { action -> onUpdatePrefs { it.copy(tapAction = action) } },
                    testTagPrefix = "tap_action"
                )

                Text(
                    text = stringResource(R.string.long_press_action_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = LongPressAction.entries,
                    selected = prefs.longPressAction,
                    labelProvider = { action ->
                        when (action) {
                            LongPressAction.CONTEXT_MENU -> "Quick Menu"
                            LongPressAction.DISMISS_CURRENT -> "Dismiss"
                            LongPressAction.SWITCH_ACTIVITY -> "Cycle Next"
                        }
                    },
                    onSelect = { action -> onUpdatePrefs { it.copy(longPressAction = action) } },
                    testTagPrefix = "long_press_action"
                )

                Text(
                    text = stringResource(R.string.idle_tap_action_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = IdleTapAction.entries,
                    selected = prefs.idleTapAction,
                    labelProvider = { it.label },
                    onSelect = { action -> onUpdatePrefs { it.copy(idleTapAction = action) } },
                    testTagPrefix = "idle_tap_action"
                )
            }
        }

        // Swipe & Feedback
        item {
            GlassDashboardCard {
                Text(
                    text = "Swipe & Feedback",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                ToggleSettingRow(
                    title = stringResource(R.string.double_tap_open_app_label),
                    subtitle = stringResource(R.string.double_tap_open_app_desc),
                    icon = Icons.Rounded.OpenInNew,
                    checked = prefs.doubleTapOpensApp,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(doubleTapOpensApp = v) } },
                    testTag = "toggle_double_tap_open_app"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.drag_reposition_label),
                    subtitle = stringResource(R.string.drag_reposition_desc),
                    icon = Icons.Rounded.OpenWith,
                    checked = prefs.dragRepositionEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(dragRepositionEnabled = v) } },
                    testTag = "toggle_drag_reposition"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.swipe_horizontal_label),
                    subtitle = "Cycle between active media, timers, and notifications",
                    icon = Icons.Rounded.SwapHoriz,
                    checked = prefs.swipeHorizontalEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(swipeHorizontalEnabled = v) } },
                    testTag = "toggle_swipe_horizontal"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.swipe_up_dismiss_label),
                    subtitle = "Flick upward to dismiss clearable alerts or stop timers",
                    icon = Icons.Rounded.SwipeUp,
                    checked = prefs.swipeUpToDismissEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(swipeUpToDismissEnabled = v) } },
                    testTag = "toggle_swipe_up_dismiss"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.haptic_feedback_label),
                    subtitle = "Subtle tactile response on pill expansion and switches",
                    icon = Icons.Rounded.Vibration,
                    checked = prefs.hapticFeedback,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hapticFeedback = v) } },
                    testTag = "toggle_haptic_feedback"
                )

                ToggleSettingRow(
                    title = stringResource(R.string.tap_outside_collapse_label),
                    subtitle = stringResource(R.string.tap_outside_collapse_desc),
                    icon = Icons.Rounded.Close,
                    checked = prefs.tapOutsideToCollapse,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(tapOutsideToCollapse = v) } },
                    testTag = "toggle_tap_outside_collapse"
                )
                SliderSettingRow(
                    label = stringResource(R.string.gesture_sensitivity_label),
                    value = prefs.gestureSensitivity,
                    valueRange = 0.5f..2.0f,
                    valueFormatter = { String.format("%.1fx", it) },
                    onValueChange = { v -> onUpdatePrefs { it.copy(gestureSensitivity = v) } },
                    testTag = "slider_gesture_sensitivity"
                )
                SliderSettingRow(
                    label = stringResource(R.string.auto_hide_label),
                    value = prefs.autoHideDurationSec.toFloat(),
                    valueRange = 3f..15f,
                    steps = 11,
                    valueFormatter = { "${it.roundToIntStep()} sec" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(autoHideDurationSec = v.roundToIntStep()) } },
                    testTag = "slider_auto_hide"
                )
                SliderSettingRow(
                    label = stringResource(R.string.expanded_auto_collapse_label),
                    value = prefs.expandedAutoCollapseSec.toFloat(),
                    valueRange = 0f..20f,
                    steps = 19,
                    valueFormatter = {
                        val s = it.roundToIntStep()
                        if (s == 0) "Off" else "$s sec"
                    },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedAutoCollapseSec = v.roundToIntStep()) } },
                    testTag = "slider_expanded_auto_collapse"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_timeout_bar_label),
                    subtitle = stringResource(R.string.show_timeout_bar_desc),
                    icon = Icons.Rounded.Close,
                    checked = prefs.showAutoTimeoutBar,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showAutoTimeoutBar = v) } },
                    testTag = "gestures_toggle_timeout_bar"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.auto_expand_alert_label),
                    subtitle = stringResource(R.string.auto_expand_alert_desc),
                    icon = Icons.Rounded.TouchApp,
                    checked = prefs.autoExpandOnAlert,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoExpandOnAlert = v) } },
                    testTag = "gestures_toggle_auto_expand"
                )
                ToggleSettingRow(
                    title = "Finger-Tracking Expansion (341)",
                    subtitle = "Drag vertically to expand or collapse with snap-point release",
                    icon = Icons.Rounded.TouchApp,
                    checked = prefs.fingerTrackingExpansionEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(fingerTrackingExpansionEnabled = v) } },
                    testTag = "gestures_toggle_finger_tracking"
                )
                if (prefs.fingerTrackingExpansionEnabled) {
                    SliderSettingRow(
                        label = "Tracking Sensitivity",
                        value = prefs.fingerTrackingSensitivity,
                        valueRange = 0.5f..2.0f,
                        valueFormatter = { String.format("%.2fx", it) },
                        onValueChange = { v -> onUpdatePrefs { it.copy(fingerTrackingSensitivity = v) } },
                        testTag = "gestures_slider_finger_sensitivity"
                    )
                }
            }
        }
        item {
            HapticSyncSettingsCard(
                prefs = prefs,
                onUpdatePrefs = onUpdatePrefs
            )
        }
    }
}

@Composable
private fun GestureMapTile(
    gesture: String,
    summary: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    Column(
        modifier = modifier
            .neuRaised(cornerRadius = 22.dp, elevation = 9.dp, offset = 4.dp)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NeumorphicIconWell(
            icon = icon,
            contentDescription = "$gesture gesture",
            tint = tint,
            size = 40.dp,
            iconSize = 20.dp
        )
        Text(
            text = gesture,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = neu.ink
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
