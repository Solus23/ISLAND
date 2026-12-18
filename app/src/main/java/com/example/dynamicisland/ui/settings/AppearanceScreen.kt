package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.GlassClarity
import com.example.dynamicisland.domain.model.GlassTone
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.roundToIntStep
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceScreen(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("appearance_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Appearance & Liquid Glass",
                subtitle = "Fine-tune AMOLED contrast, translucency, dimensions, and spring motion"
            )
        }

        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.style_preset_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        IslandStylePreset.AMOLED to stringResource(R.string.style_amoled),
                        IslandStylePreset.LIQUID_GLASS to stringResource(R.string.style_liquid_glass),
                        IslandStylePreset.ADAPTIVE to stringResource(R.string.style_adaptive)
                    ).forEach { (preset, label) ->
                        FilterChip(
                            selected = prefs.stylePreset == preset,
                            onClick = { onUpdatePrefs { it.copy(stylePreset = preset) } },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("style_chip_${preset.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.glass_clarity_label),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassClarity.entries.forEach { clarity ->
                        FilterChip(
                            selected = prefs.glassClarity == clarity,
                            onClick = { onUpdatePrefs { it.copy(glassClarity = clarity) } },
                            label = { Text(clarity.label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clarity_chip_${clarity.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.glass_tone_label),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassTone.entries.forEach { tone ->
                        FilterChip(
                            selected = prefs.glassTone == tone,
                            onClick = { onUpdatePrefs { it.copy(glassTone = tone) } },
                            label = { Text(tone.label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tone_chip_${tone.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.accent_color_label),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = prefs.accentPreset == preset
                        val swatchColor = Color(preset.colorHex)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (selected) swatchColor.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) swatchColor else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onUpdatePrefs { it.copy(accentPreset = preset) } }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("accent_chip_${preset.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(
                    title = "iOS 27 Visuals",
                    subtitle = "Detached twin-pill stacking, live equalizer bars, artwork tinting, and native blur"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.split_bubble_label),
                    subtitle = stringResource(R.string.split_bubble_desc),
                    icon = Icons.Rounded.BubbleChart,
                    checked = prefs.enableSplitBubble,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableSplitBubble = checked) } },
                    testTag = "switch_split_bubble",
                    accentColor = ElectricCyan
                )
                ToggleSettingRow(
                    title = stringResource(R.string.live_waveform_label),
                    subtitle = stringResource(R.string.live_waveform_desc),
                    icon = Icons.Rounded.GraphicEq,
                    checked = prefs.enableLiveWaveform,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableLiveWaveform = checked) } },
                    testTag = "switch_live_waveform",
                    accentColor = OriginViolet
                )
                ToggleSettingRow(
                    title = stringResource(R.string.artwork_tint_label),
                    subtitle = stringResource(R.string.artwork_tint_desc),
                    icon = Icons.Rounded.ColorLens,
                    checked = prefs.enableArtworkTint,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableArtworkTint = checked) } },
                    testTag = "switch_artwork_tint",
                    accentColor = OriginViolet
                )
                ToggleSettingRow(
                    title = stringResource(R.string.backdrop_blur_label),
                    subtitle = stringResource(R.string.backdrop_blur_desc),
                    icon = Icons.Rounded.BlurOn,
                    checked = prefs.enableBackdropBlur,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(enableBackdropBlur = checked) } },
                    testTag = "switch_backdrop_blur",
                    accentColor = ElectricCyan
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Dimensions & Placement")
                SliderSettingRow(
                    label = stringResource(R.string.pill_width_label),
                    value = prefs.compactWidthDp,
                    valueRange = 108f..220f,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(compactWidthDp = v) } },
                    testTag = "slider_compact_width"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_height_label),
                    value = prefs.compactHeightDp,
                    valueRange = 30f..48f,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(compactHeightDp = v) } },
                    testTag = "slider_compact_height"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_offset_y_label),
                    value = prefs.topMarginDp,
                    valueRange = 0f..48f,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(topMarginDp = v) } },
                    testTag = "slider_top_margin"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_offset_x_label),
                    value = prefs.horizontalOffsetDp,
                    valueRange = -80f..80f,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(horizontalOffsetDp = v) } },
                    testTag = "slider_horizontal_offset"
                )
                SliderSettingRow(
                    label = stringResource(R.string.corner_radius_label),
                    value = prefs.cornerRadiusDp,
                    valueRange = 16f..36f,
                    valueFormatter = { "${it.roundToIntStep()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(cornerRadiusDp = v) } },
                    testTag = "slider_corner_radius"
                )
            }
        }

        item {
            GlassDashboardCard {
                SectionHeader(title = "Glass & Motion")
                SliderSettingRow(
                    label = stringResource(R.string.glass_alpha_label),
                    value = prefs.glassOpacity,
                    valueRange = 0.32f..0.98f,
                    valueFormatter = { "${(it * 100).roundToIntStep()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(glassOpacity = v) } },
                    testTag = "slider_glass_opacity"
                )
                SliderSettingRow(
                    label = stringResource(R.string.glow_intensity_label),
                    value = prefs.glowIntensity,
                    valueRange = 0f..1f,
                    valueFormatter = { "${(it * 100).roundToIntStep()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(glowIntensity = v) } },
                    testTag = "slider_glow_intensity"
                )
                SliderSettingRow(
                    label = stringResource(R.string.anim_speed_label),
                    value = prefs.animationSpeed,
                    valueRange = 0.6f..1.6f,
                    valueFormatter = { String.format(Locale.US, "%.1fx", it) },
                    onValueChange = { v -> onUpdatePrefs { it.copy(animationSpeed = v) } },
                    testTag = "slider_animation_speed"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.reduced_motion_label),
                    subtitle = stringResource(R.string.reduced_motion_desc),
                    icon = Icons.Rounded.MotionPhotosOff,
                    checked = prefs.reducedMotion,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(reducedMotion = checked) } },
                    testTag = "switch_reduced_motion"
                )
            }
        }
    }
}
