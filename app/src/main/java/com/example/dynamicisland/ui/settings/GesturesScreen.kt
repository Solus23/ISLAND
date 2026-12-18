package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.LongPressAction
import com.example.dynamicisland.domain.model.TapAction
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.roundToIntStep
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GesturesScreen(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("gestures_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Touch & Gestures",
                subtitle = "Configure tap actions, swipe thresholds, auto-collapse timing, and haptics"
            )
        }

        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.tap_action_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TapAction.entries.forEach { action ->
                            FilterChip(
                                selected = prefs.tapAction == action,
                                onClick = { onUpdatePrefs { it.copy(tapAction = action) } },
                                label = { Text(action.label) },
                                modifier = Modifier.testTag("tap_action_${action.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.long_press_action_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LongPressAction.entries.forEach { action ->
                            FilterChip(
                                selected = prefs.longPressAction == action,
                                onClick = { onUpdatePrefs { it.copy(longPressAction = action) } },
                                label = { Text(action.label) },
                                modifier = Modifier.testTag("long_press_${action.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Swipe & Feedback")
                ToggleSettingRow(
                    title = stringResource(R.string.swipe_horizontal_label),
                    subtitle = "Cycle between stacked live activities with a horizontal flick",
                    icon = Icons.Rounded.Swipe,
                    checked = prefs.swipeHorizontalEnabled,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(swipeHorizontalEnabled = checked) } },
                    testTag = "switch_swipe_horizontal"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.swipe_up_dismiss_label),
                    subtitle = "Dismiss the current alert or activity with an upward swipe",
                    icon = Icons.Rounded.SwipeUp,
                    checked = prefs.swipeUpToDismissEnabled,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(swipeUpToDismissEnabled = checked) } },
                    testTag = "switch_swipe_up_dismiss"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.haptic_feedback_label),
                    subtitle = "Subtle tactile pulse on expansion, switch, and dismissal",
                    icon = Icons.Rounded.Vibration,
                    checked = prefs.hapticFeedback,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(hapticFeedback = checked) } },
                    testTag = "switch_haptics"
                )
                SliderSettingRow(
                    label = stringResource(R.string.gesture_sensitivity_label),
                    value = prefs.gestureSensitivity,
                    valueRange = 0.6f..1.8f,
                    valueFormatter = { String.format(Locale.US, "%.1fx", it) },
                    onValueChange = { v -> onUpdatePrefs { it.copy(gestureSensitivity = v) } },
                    testTag = "slider_gesture_sensitivity"
                )
                SliderSettingRow(
                    label = stringResource(R.string.auto_hide_label),
                    value = prefs.autoHideDurationSec.toFloat(),
                    valueRange = 2f..15f,
                    steps = 12,
                    valueFormatter = { "${it.roundToIntStep()}s" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(autoHideDurationSec = v.roundToIntStep()) } },
                    testTag = "slider_auto_hide"
                )
            }
        }
    }
}
