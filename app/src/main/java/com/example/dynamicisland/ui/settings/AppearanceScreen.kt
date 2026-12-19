package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Workspaces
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.StyleProfile
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicSegmentBar
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.neuInset
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.preview.IslandPreviewStage
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.neu
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    prefs: IslandPreferences,
    uiState: IslandUiState,
    cutoutSummary: String,
    callbacks: IslandInteractionCallbacks,
    installedApps: List<InstalledAppInfo> = emptyList(),
    onApplyStyleProfile: (StyleProfile) -> Unit = {},
    onApplyCutoutProfile: (CutoutProfile) -> Unit = {},
    onOpenAutoHideApps: () -> Unit = {},
    onToggleHiddenPackage: (String) -> Unit = {},
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onAutoAlignCutout: () -> Unit,
    onTapToggleExpand: () -> Unit,
    onLongPressContextMenu: () -> Unit,
    onSwipeSwitchActivity: (Int) -> Unit,
    onSwipeDismiss: () -> Unit,
    onCollapseOutside: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    var showAutoHideDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("appearance_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Opaque AMOLED Studio",
                subtitle = "Pure black pill, solid charcoal panels, and cutout calibration"
            )
        }

        // Compact live preview updating immediately as sliders and presets change
        item {
            IslandPreviewStage(
                uiState = uiState,
                prefs = prefs,
                callbacks = callbacks,
                onTapToggleExpand = onTapToggleExpand,
                onLongPressContextMenu = onLongPressContextMenu,
                onSwipeSwitchActivity = onSwipeSwitchActivity,
                onSwipeDismiss = onSwipeDismiss,
                onCollapseOutside = onCollapseOutside,
                compactHeight = true
            )
        }

        // Opaque AMOLED Studio Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Surface & Style Presets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = "Strictly opaque AMOLED black & charcoal surfaces — zero blur, zero transparency.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.style_profiles_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.style_profiles_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StyleProfile.entries.forEach { profile ->
                        NeumorphicPillButton(
                            text = profile.label,
                            onClick = { onApplyStyleProfile(profile) },
                            modifier = Modifier.testTag("style_profile_${profile.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.style_preset_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = IslandStylePreset.entries,
                    selected = prefs.stylePreset,
                    labelProvider = { preset ->
                        when (preset) {
                            IslandStylePreset.AMOLED -> "AMOLED"
                            IslandStylePreset.LIQUID_GLASS -> "Charcoal"
                            IslandStylePreset.ADAPTIVE -> "Adaptive"
                        }
                    },
                    onSelect = { preset -> onUpdatePrefs { it.copy(stylePreset = preset) } },
                    testTagPrefix = "style_preset"
                )

                Text(
                    text = stringResource(R.string.accent_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = prefs.accentPreset == preset
                        val swatchColor = Color(preset.colorHex)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .then(
                                    if (selected) {
                                        Modifier.neuInset(cornerRadius = 21.dp, depth = 4.dp)
                                    } else {
                                        Modifier.neuRaised(cornerRadius = 21.dp, elevation = 6.dp, offset = 3.dp)
                                    }
                                )
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.RadioButton
                                ) { onUpdatePrefs { it.copy(accentPreset = preset) } }
                                .semantics { contentDescription = "${preset.label} accent color" }
                                .testTag("accent_${preset.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 24.dp else 22.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (preset == AccentPreset.ADAPTIVE) {
                                            Modifier.background(
                                                Brush.sweepGradient(
                                                    listOf(ElectricCyan, OriginViolet, Color(0xFFFB7185), ElectricCyan)
                                                )
                                            )
                                        } else {
                                            Modifier.background(swatchColor)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Camera Cutout & Geometry Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Camera Cutout & Geometry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                Text(
                    text = stringResource(R.string.cutout_profile_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CutoutProfile.entries.forEach { profile ->
                        NeumorphicPillButton(
                            text = profile.label,
                            onClick = { onApplyCutoutProfile(profile) },
                            emphasized = prefs.cutoutProfile == profile,
                            modifier = Modifier.testTag("cutout_profile_${profile.name.lowercase()}")
                        )
                    }
                }

                NeumorphicPillButton(
                    text = stringResource(R.string.auto_align_cutout_btn),
                    icon = Icons.Rounded.CenterFocusStrong,
                    onClick = onAutoAlignCutout,
                    emphasized = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_align_cutout_btn")
                )

                NeumorphicInsetPanel(contentPadding = 10.dp) {
                    Text(
                        text = cutoutSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk,
                        fontWeight = FontWeight.Medium
                    )
                }

                SliderSettingRow(
                    label = stringResource(R.string.pill_width_label),
                    value = prefs.compactWidthDp,
                    valueRange = 104f..220f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(compactWidthDp = v) } },
                    testTag = "slider_pill_width"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_height_label),
                    value = prefs.compactHeightDp,
                    valueRange = 28f..48f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(compactHeightDp = v) } },
                    testTag = "slider_pill_height"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_offset_y_label),
                    value = prefs.topMarginDp,
                    valueRange = 0f..48f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(topMarginDp = v) } },
                    testTag = "slider_top_margin"
                )
                SliderSettingRow(
                    label = stringResource(R.string.pill_offset_x_label),
                    value = prefs.horizontalOffsetDp,
                    valueRange = -80f..80f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(horizontalOffsetDp = v) } },
                    testTag = "slider_horizontal_offset"
                )
                SliderSettingRow(
                    label = stringResource(R.string.corner_radius_label),
                    value = prefs.cornerRadiusDp,
                    valueRange = 16f..38f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(cornerRadiusDp = v) } },
                    testTag = "slider_corner_radius"
                )
            }
        }

        // iOS 27 Effects & Motion Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Effects & Motion",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.animation_fx_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = prefs.fxMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationFxMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            AnimationFxMode.MAGICAL_SPARKLE -> Icons.Rounded.AutoAwesome
                            AnimationFxMode.NEON_GAMING -> Icons.Rounded.SportsEsports
                            AnimationFxMode.ANIME_ENERGY -> Icons.Rounded.Bolt
                            AnimationFxMode.BUBBLY_CLEAN -> Icons.Rounded.BubbleChart
                            AnimationFxMode.OFF -> null
                        }
                        NeumorphicPillButton(
                            text = mode.label,
                            icon = icon,
                            emphasized = prefs.fxMode == mode,
                            onClick = { onUpdatePrefs { it.copy(fxMode = mode) } },
                            modifier = Modifier.testTag("fx_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                ToggleSettingRow(
                    title = stringResource(R.string.split_bubble_label),
                    subtitle = stringResource(R.string.split_bubble_desc),
                    icon = Icons.Rounded.Workspaces,
                    checked = prefs.enableSplitBubble,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableSplitBubble = v) } },
                    testTag = "toggle_split_bubble"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.live_waveform_label),
                    subtitle = stringResource(R.string.live_waveform_desc),
                    icon = Icons.Rounded.GraphicEq,
                    checked = prefs.enableLiveWaveform,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableLiveWaveform = v) } },
                    testTag = "toggle_live_waveform"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.artwork_tint_label),
                    subtitle = stringResource(R.string.artwork_tint_desc),
                    icon = Icons.Rounded.Palette,
                    checked = prefs.enableArtworkTint,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(enableArtworkTint = v) } },
                    testTag = "toggle_artwork_tint"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.reduced_motion_label),
                    subtitle = stringResource(R.string.reduced_motion_desc),
                    icon = Icons.Rounded.SlowMotionVideo,
                    checked = prefs.reducedMotion,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(reducedMotion = v) } },
                    testTag = "toggle_reduced_motion"
                )

                SliderSettingRow(
                    label = stringResource(R.string.glow_intensity_label),
                    value = prefs.glowIntensity,
                    valueRange = 0f..1f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(glowIntensity = v) } },
                    testTag = "slider_glow_intensity"
                )
                SliderSettingRow(
                    label = stringResource(R.string.anim_speed_label),
                    value = prefs.animationSpeed,
                    valueRange = 0.6f..1.6f,
                    valueFormatter = { String.format("%.1fx", it) },
                    onValueChange = { v -> onUpdatePrefs { it.copy(animationSpeed = v) } },
                    testTag = "slider_anim_speed"
                )
            }
        }

        // Visibility & Context Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.visibility_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                ToggleSettingRow(
                    title = stringResource(R.string.hide_when_idle_label),
                    subtitle = stringResource(R.string.hide_when_idle_desc),
                    icon = Icons.Rounded.VisibilityOff,
                    checked = prefs.hideWhenIdle,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideWhenIdle = v) } },
                    testTag = "toggle_hide_when_idle"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.hide_in_landscape_label),
                    subtitle = stringResource(R.string.hide_in_landscape_desc),
                    icon = Icons.Rounded.ScreenRotation,
                    checked = prefs.hideInLandscape,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideInLandscape = v) } },
                    testTag = "toggle_hide_in_landscape"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_on_lock_screen_label),
                    subtitle = stringResource(R.string.show_on_lock_screen_desc),
                    icon = Icons.Rounded.ScreenLockPortrait,
                    checked = prefs.showOnLockScreen,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showOnLockScreen = v) } },
                    testTag = "toggle_show_on_lock_screen"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.hide_sensitive_lock_label),
                    subtitle = stringResource(R.string.hide_sensitive_lock_desc),
                    icon = Icons.Rounded.Lock,
                    checked = prefs.hideSensitiveOnLockScreen,
                    enabled = prefs.showOnLockScreen,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(hideSensitiveOnLockScreen = v) } },
                    testTag = "toggle_hide_sensitive_lock"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.auto_hide_apps_title),
                    subtitle = stringResource(R.string.auto_hide_apps_desc),
                    icon = Icons.Rounded.Apps,
                    checked = prefs.autoHideInAppsEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoHideInAppsEnabled = v) } },
                    testTag = "toggle_auto_hide_apps"
                )
                val hiddenLabel = if (prefs.hiddenInPackages.isEmpty()) {
                    stringResource(R.string.auto_hide_apps_btn)
                } else {
                    "${stringResource(R.string.auto_hide_apps_btn)} • ${prefs.hiddenInPackages.size}"
                }
                NeumorphicPillButton(
                    text = hiddenLabel,
                    icon = Icons.Rounded.Apps,
                    onClick = {
                        onOpenAutoHideApps()
                        showAutoHideDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_auto_hide_apps_btn")
                )
            }
        }
    }

    if (showAutoHideDialog) {
        AutoHideAppsDialog(
            enabled = prefs.autoHideInAppsEnabled,
            hiddenPackages = prefs.hiddenInPackages,
            installedApps = installedApps,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(autoHideInAppsEnabled = v) } },
            onTogglePackage = onToggleHiddenPackage,
            onDismiss = { showAutoHideDialog = false }
        )
    }
}
