package com.example.dynamicisland.ui.settings

import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.AccentPreset
import com.example.dynamicisland.domain.model.AnimationFxMode
import com.example.dynamicisland.domain.model.AppThemeMode
import com.example.dynamicisland.domain.model.AuroraColorCodec
import com.example.dynamicisland.domain.model.CutoutProfile
import com.example.dynamicisland.domain.model.InstalledAppInfo
import com.example.dynamicisland.domain.model.IslandAnimationFeel
import com.example.dynamicisland.domain.model.IslandIdleStyle
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.domain.model.NotchPetStyle
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.domain.model.StyleProfile
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.HeavyColorPickerDialog
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.NeumorphicSegmentBar
import com.example.dynamicisland.ui.components.SectionHeader
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.neuInset
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.dynamicisland.ui.preview.IslandPreviewStage
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.neu
import kotlin.math.roundToInt

private enum class ColorPickerTarget { BORDER_PRIMARY, BORDER_SECONDARY, CUSTOM_ACCENT }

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
    onReplayIntro: () -> Unit = {},
    onImportCustomIconUri: (String, Uri) -> Unit = { _, _ -> },
    onClearCustomIcon: (String) -> Unit = {},
    onOpenAuroraCustomizer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    var showAutoHideDialog by remember { mutableStateOf(false) }
    var activeColorPicker by remember { mutableStateOf<ColorPickerTarget?>(null) }
    var isAutoPreviewRunning by remember { mutableStateOf(false) }
    var manualPreviewProgress by remember { mutableStateOf<Float?>(null) }
    var animatedPreviewProgress by remember { mutableStateOf<Float?>(null) }

    // Smooth auto-play cycle driving the pinned live preview when user taps Play or any Preview button.
    LaunchedEffect(
        isAutoPreviewRunning,
        prefs.singleSurfaceDurationMs,
        prefs.singleSurfaceSpeed,
        prefs.reducedMotion
    ) {
        if (!isAutoPreviewRunning) {
            animatedPreviewProgress = null
            return@LaunchedEffect
        }
        val anim = androidx.compose.animation.core.Animatable(0f)
        while (isAutoPreviewRunning) {
            val dur = com.example.dynamicisland.engine.TransitionMath.effectiveDurationMs(
                baseDurationMs = prefs.singleSurfaceDurationMs.coerceAtLeast(220),
                speedMultiplier = prefs.singleSurfaceSpeed,
                reducedMotion = prefs.reducedMotion
            )
            anim.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = dur,
                    easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                )
            ) {
                animatedPreviewProgress = value
            }
            kotlinx.coroutines.delay(520L)
            anim.animateTo(
                targetValue = 0f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = dur,
                    easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                )
            ) {
                animatedPreviewProgress = value
            }
            kotlinx.coroutines.delay(360L)
        }
        animatedPreviewProgress = null
    }

    val activePreviewOverride = manualPreviewProgress ?: animatedPreviewProgress

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("appearance_screen")
    ) {
        // Fixed pinned preview header — settings scroll smoothly underneath this container.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
                .background(neu.base)
                .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(
                title = "Theme & Pill Studio",
                subtitle = "Pinned live preview — scroll settings underneath"
            )
            Box(modifier = Modifier.testTag("pinned_preview_container")) {
                IslandPreviewStage(
                    uiState = uiState,
                    prefs = prefs,
                    callbacks = callbacks,
                    onTapToggleExpand = {
                        isAutoPreviewRunning = false
                        manualPreviewProgress = null
                        onTapToggleExpand()
                    },
                    onLongPressContextMenu = onLongPressContextMenu,
                    onSwipeSwitchActivity = onSwipeSwitchActivity,
                    onSwipeDismiss = onSwipeDismiss,
                    onCollapseOutside = {
                        isAutoPreviewRunning = false
                        manualPreviewProgress = null
                        onCollapseOutside()
                    },
                    compactHeight = true,
                    expansionProgressOverride = activePreviewOverride
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(neu.border.copy(alpha = 0.65f))
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .testTag("appearance_settings_list"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Gaming / Anime Opening Animation Card
            item {
                com.example.dynamicisland.ui.intro.OpeningAnimationCard(
                    prefs = prefs,
                    onUpdatePrefs = onUpdatePrefs,
                    onReplayIntro = onReplayIntro
                )
            }

            // Font Studio Card (cool, ghosty, cartoon & pixel fonts for app and pill)
            item {
                FontStudioCard(
                    prefs = prefs,
                    onUpdatePrefs = onUpdatePrefs
                )
            }

            // Advanced Pill Transitions Studio (323, 326, 341, 352)
            item {
                TransitionStudioSection(
                    prefs = prefs,
                    isAutoPreviewRunning = isAutoPreviewRunning,
                    manualPreviewProgress = manualPreviewProgress,
                    onToggleAutoPreview = {
                        manualPreviewProgress = null
                        isAutoPreviewRunning = !isAutoPreviewRunning
                    },
                    onPreviewFeature = {
                        manualPreviewProgress = null
                        isAutoPreviewRunning = true
                    },
                    onManualProgressChange = { value ->
                        isAutoPreviewRunning = false
                        manualPreviewProgress = value
                    },
                    onUpdatePrefs = onUpdatePrefs
                )
            }

        // Companion App Theme & Neumorphism Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.app_theme_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.app_theme_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = AppThemeMode.entries,
                    selected = prefs.appThemeMode,
                    labelProvider = { it.label },
                    onSelect = { mode -> onUpdatePrefs { it.copy(appThemeMode = mode) } },
                    testTagPrefix = "app_theme_mode"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.neumorphism_theme_label),
                    subtitle = stringResource(R.string.neumorphism_theme_desc),
                    icon = Icons.Rounded.Layers,
                    checked = prefs.useNeumorphism,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(useNeumorphism = v) } },
                    testTag = "toggle_neumorphism_theme"
                )
            }
        }

        // Pill Surface & Style Presets Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Pill Surface & Style Presets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = "Choose pill finish and accent glow while preserving your calibrated cutout offset.",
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

                NeumorphicPillButton(
                    text = prefs.customAccentColorHex?.let { "Custom Accent ($it)" }
                        ?: stringResource(R.string.pick_custom_accent_btn),
                    icon = Icons.Rounded.Palette,
                    emphasized = !prefs.customAccentColorHex.isNullOrBlank(),
                    onClick = { activeColorPicker = ColorPickerTarget.CUSTOM_ACCENT },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_custom_accent_picker_btn")
                )
            }
        }

        // Pill Border Size (0–10 px) & Heavy Color Customizer Card
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.border_customizer_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.border_customizer_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                SliderSettingRow(
                    label = stringResource(R.string.border_width_px_label),
                    value = prefs.borderWidthPx,
                    valueRange = 0f..10f,
                    valueFormatter = { "${it.roundToInt()} px" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(borderWidthPx = v.roundToInt().toFloat()) } },
                    testTag = "slider_border_width_px"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeumorphicPillButton(
                        text = prefs.customBorderColorHex ?: stringResource(R.string.pick_border_primary_btn),
                        icon = Icons.Rounded.Palette,
                        emphasized = !prefs.customBorderColorHex.isNullOrBlank(),
                        onClick = { activeColorPicker = ColorPickerTarget.BORDER_PRIMARY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_border_primary_picker_btn")
                    )
                    if (prefs.borderGradientEnabled) {
                        NeumorphicPillButton(
                            text = prefs.customBorderSecondaryHex ?: stringResource(R.string.pick_border_secondary_btn),
                            icon = Icons.Rounded.Palette,
                            emphasized = !prefs.customBorderSecondaryHex.isNullOrBlank(),
                            onClick = { activeColorPicker = ColorPickerTarget.BORDER_SECONDARY },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_border_secondary_picker_btn")
                        )
                    }
                }

                ToggleSettingRow(
                    title = stringResource(R.string.border_gradient_label),
                    subtitle = stringResource(R.string.border_gradient_desc),
                    icon = Icons.Rounded.BubbleChart,
                    checked = prefs.borderGradientEnabled,
                    onCheckedChange = { v ->
                        onUpdatePrefs {
                            it.copy(
                                borderGradientEnabled = v,
                                customBorderColorHex = if (v && it.customBorderColorHex == null) "#38BDF8" else it.customBorderColorHex,
                                customBorderSecondaryHex = if (v && it.customBorderSecondaryHex == null) "#8B5CF6" else it.customBorderSecondaryHex,
                                rgbCircularBorderEnabled = if (v) false else it.rgbCircularBorderEnabled
                            )
                        }
                    },
                    testTag = "toggle_border_gradient"
                )
            }
        }

        // Auto-Timer Out Pill (Default Timeout Settings & Auto-Extend)
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.auto_timer_out_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.auto_timer_out_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                SliderSettingRow(
                    label = stringResource(R.string.compact_auto_hide_label),
                    value = prefs.autoHideDurationSec.toFloat(),
                    valueRange = 3f..15f,
                    valueFormatter = { "${it.roundToInt()} sec" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(autoHideDurationSec = v.roundToInt().coerceIn(3, 15)) } },
                    testTag = "appearance_slider_auto_hide"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 8, 12, 15).forEach { sec ->
                        NeumorphicPillButton(
                            text = "${sec}s",
                            emphasized = prefs.autoHideDurationSec == sec,
                            onClick = { onUpdatePrefs { it.copy(autoHideDurationSec = sec) } },
                            modifier = Modifier.testTag("compact_timeout_chip_${sec}s")
                        )
                    }
                }

                SliderSettingRow(
                    label = stringResource(R.string.expanded_timeout_label),
                    value = prefs.expandedAutoCollapseSec.toFloat(),
                    valueRange = 0f..20f,
                    valueFormatter = {
                        val s = it.roundToInt()
                        if (s == 0) "Off" else "$s sec"
                    },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedAutoCollapseSec = v.roundToInt().coerceIn(0, 20)) } },
                    testTag = "appearance_slider_expanded_timeout"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 3, 5, 8, 12, 15, 20).forEach { sec ->
                        NeumorphicPillButton(
                            text = if (sec == 0) "Off" else "${sec}s",
                            emphasized = prefs.expandedAutoCollapseSec == sec,
                            onClick = { onUpdatePrefs { it.copy(expandedAutoCollapseSec = sec) } },
                            modifier = Modifier.testTag("expanded_timeout_chip_${sec}s")
                        )
                    }
                }

                ToggleSettingRow(
                    title = stringResource(R.string.show_timeout_bar_label),
                    subtitle = stringResource(R.string.show_timeout_bar_desc),
                    icon = Icons.Rounded.LinearScale,
                    checked = prefs.showAutoTimeoutBar,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showAutoTimeoutBar = v) } },
                    testTag = "toggle_show_timeout_bar"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.auto_expand_alert_label),
                    subtitle = stringResource(R.string.auto_expand_alert_desc),
                    icon = Icons.Rounded.OpenInFull,
                    checked = prefs.autoExpandOnAlert,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoExpandOnAlert = v) } },
                    testTag = "toggle_auto_expand_alert"
                )

                NeumorphicPillButton(
                    text = stringResource(R.string.reset_timeout_defaults_btn),
                    icon = Icons.Rounded.Schedule,
                    onClick = {
                        onUpdatePrefs {
                            it.copy(
                                autoHideDurationSec = 5,
                                expandedAutoCollapseSec = 5,
                                showAutoTimeoutBar = true,
                                autoExpandOnAlert = false
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_timeout_defaults_btn")
                )
            }
        }

        // Pill Size & Geometry Card
        item {
            GlassDashboardCard {
                Text(
                    text = "Pill Size & Geometry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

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
                SliderSettingRow(
                    label = stringResource(R.string.compact_icon_scale_label),
                    value = prefs.compactIconScale,
                    valueRange = 0.8f..1.3f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(compactIconScale = v) } },
                    testTag = "slider_compact_icon_scale"
                )
                SliderSettingRow(
                    label = stringResource(R.string.expanded_width_label),
                    value = prefs.expandedWidthPercent,
                    valueRange = 70f..98f,
                    valueFormatter = { "${it.roundToInt()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedWidthPercent = v) } },
                    testTag = "slider_expanded_width"
                )
                SliderSettingRow(
                    label = stringResource(R.string.expanded_padding_label),
                    value = prefs.expandedPaddingDp,
                    valueRange = 10f..24f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedPaddingDp = v) } },
                    testTag = "slider_expanded_padding"
                )
                SliderSettingRow(
                    label = stringResource(R.string.expanded_corner_radius_label),
                    value = prefs.expandedCornerRadiusDp,
                    valueRange = 16f..40f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedCornerRadiusDp = v) } },
                    testTag = "slider_expanded_corner_radius"
                )
                SliderSettingRow(
                    label = stringResource(R.string.expanded_top_offset_label),
                    value = prefs.expandedTopOffsetDp,
                    valueRange = 0f..36f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(expandedTopOffsetDp = v) } },
                    testTag = "slider_expanded_top_offset"
                )
                Text(
                    text = stringResource(R.string.pill_alignment_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = PillAlignment.entries,
                    selected = prefs.pillAlignment,
                    labelProvider = { it.label },
                    onSelect = { align -> onUpdatePrefs { it.copy(pillAlignment = align) } },
                    testTagPrefix = "pill_alignment"
                )
                Text(
                    text = stringResource(R.string.idle_shape_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = IslandIdleStyle.entries,
                    selected = prefs.idleStyle,
                    labelProvider = { it.label },
                    onSelect = { style -> onUpdatePrefs { it.copy(idleStyle = style) } },
                    testTagPrefix = "idle_style"
                )
                if (prefs.idleStyle == IslandIdleStyle.CAMERA_ATTACHED) {
                    SliderSettingRow(
                        label = stringResource(R.string.ear_curve_label),
                        value = prefs.earCurveRadiusDp,
                        valueRange = 6f..22f,
                        valueFormatter = { "${it.roundToInt()} dp" },
                        onValueChange = { v -> onUpdatePrefs { it.copy(earCurveRadiusDp = v) } },
                        testTag = "slider_ear_curve"
                    )
                }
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

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.notch_pet_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.notch_pet_subtitle),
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
                    NotchPetStyle.entries.forEach { pet ->
                        NeumorphicPillButton(
                            text = pet.label,
                            icon = if (pet != NotchPetStyle.NONE) Icons.Rounded.Pets else null,
                            emphasized = prefs.notchPetStyle == pet,
                            onClick = { onUpdatePrefs { it.copy(notchPetStyle = pet) } },
                            modifier = Modifier.testTag("notch_pet_${pet.name.lowercase()}")
                        )
                    }
                }
                if (prefs.notchPetStyle != NotchPetStyle.NONE) {
                    com.example.dynamicisland.ui.island.PixelPetShowcasePreview(
                        petStyle = prefs.notchPetStyle,
                        accentColor = com.example.ui.theme.ElectricCyan,
                        reducedMotion = prefs.reducedMotion
                    )
                }

                ToggleSettingRow(
                    title = stringResource(R.string.pixel_matrix_label),
                    subtitle = stringResource(R.string.pixel_matrix_desc),
                    icon = Icons.Rounded.GridOn,
                    checked = prefs.pixelMatrixEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(pixelMatrixEnabled = v) } },
                    testTag = "toggle_pixel_matrix"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.rgb_halo_border_label),
                    subtitle = stringResource(R.string.rgb_halo_border_desc),
                    icon = Icons.Rounded.AutoAwesome,
                    checked = prefs.rgbCircularBorderEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(rgbCircularBorderEnabled = v) } },
                    testTag = "toggle_rgb_halo_border"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.pixel_eq_label),
                    subtitle = stringResource(R.string.pixel_eq_desc),
                    icon = Icons.Rounded.Equalizer,
                    checked = prefs.showPixelEqualizer,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showPixelEqualizer = v) } },
                    testTag = "toggle_pixel_eq"
                )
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

                Text(
                    text = stringResource(R.string.animation_feel_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.mutedInk
                )
                NeumorphicSegmentBar(
                    options = IslandAnimationFeel.entries,
                    selected = prefs.animationFeel,
                    labelProvider = { it.label },
                    onSelect = { feel -> onUpdatePrefs { it.copy(animationFeel = feel) } },
                    testTagPrefix = "animation_feel"
                )

                ToggleSettingRow(
                    title = stringResource(R.string.notif_flash_label),
                    subtitle = stringResource(R.string.notif_flash_desc),
                    icon = Icons.Rounded.FlashOn,
                    checked = prefs.notificationFlashEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(notificationFlashEnabled = v) } },
                    testTag = "toggle_notif_flash"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.notif_stretch_label),
                    subtitle = stringResource(R.string.notif_stretch_desc),
                    icon = Icons.Rounded.OpenInFull,
                    checked = prefs.notificationStretchEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(notificationStretchEnabled = v) } },
                    testTag = "toggle_notif_stretch"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.charging_pulse_label),
                    subtitle = stringResource(R.string.charging_pulse_desc),
                    icon = Icons.Rounded.BatteryChargingFull,
                    checked = prefs.chargingPulseEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(chargingPulseEnabled = v) } },
                    testTag = "toggle_charging_pulse"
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

        // What Is Shown Card (Compact & Extended Pill Elements)
        item {
            GlassDashboardCard {
                Text(
                    text = stringResource(R.string.whats_shown_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.whats_shown_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                ToggleSettingRow(
                    title = stringResource(R.string.live_app_icon_badge_label),
                    subtitle = "Shows the active app icon inside the main pill corner only (never on mini pills).",
                    icon = Icons.Rounded.Apps,
                    checked = prefs.showLiveAppIconBadge,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showLiveAppIconBadge = v) } },
                    testTag = "toggle_live_app_icon_badge"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_idle_dot_label),
                    subtitle = stringResource(R.string.show_idle_dot_desc),
                    icon = Icons.Rounded.FiberManualRecord,
                    checked = prefs.showIdleIndicatorDot,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showIdleIndicatorDot = v) } },
                    testTag = "toggle_show_idle_dot"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_expanded_art_label),
                    subtitle = stringResource(R.string.show_expanded_art_desc),
                    icon = Icons.Rounded.Album,
                    checked = prefs.showExpandedArtwork,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showExpandedArtwork = v) } },
                    testTag = "toggle_show_expanded_art"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_expanded_media_backdrop_label),
                    subtitle = stringResource(R.string.show_expanded_media_backdrop_desc),
                    icon = Icons.Rounded.Album,
                    checked = prefs.showExpandedMediaBackdrop,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showExpandedMediaBackdrop = v) } },
                    testTag = "toggle_show_expanded_media_backdrop"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_media_scrubber_label),
                    subtitle = stringResource(R.string.show_media_scrubber_desc),
                    icon = Icons.Rounded.LinearScale,
                    checked = prefs.showMediaScrubber,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showMediaScrubber = v) } },
                    testTag = "toggle_show_media_scrubber"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_media_lyrics_label),
                    subtitle = stringResource(R.string.show_media_lyrics_desc),
                    icon = Icons.Rounded.Notes,
                    checked = prefs.showMediaLyrics,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showMediaLyrics = v) } },
                    testTag = "toggle_show_media_lyrics"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_audio_output_label),
                    subtitle = stringResource(R.string.show_audio_output_desc),
                    icon = Icons.Rounded.Headphones,
                    checked = prefs.showAudioOutputChip,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showAudioOutputChip = v) } },
                    testTag = "toggle_show_audio_output"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_notif_preview_label),
                    subtitle = stringResource(R.string.show_notif_preview_desc),
                    icon = Icons.Rounded.Subject,
                    checked = prefs.showNotificationPreview,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showNotificationPreview = v) } },
                    testTag = "toggle_show_notif_preview"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_hub_clock_label),
                    subtitle = stringResource(R.string.show_hub_clock_desc),
                    icon = Icons.Rounded.Schedule,
                    checked = prefs.showHubFlipClock,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showHubFlipClock = v) } },
                    testTag = "toggle_show_hub_clock"
                )
                ToggleSettingRow(
                    title = stringResource(R.string.show_hub_calc_label),
                    subtitle = stringResource(R.string.show_hub_calc_desc),
                    icon = Icons.Rounded.Calculate,
                    checked = prefs.showHubQuickCalc,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showHubQuickCalc = v) } },
                    testTag = "toggle_show_hub_calc"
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
        item {
            AuroraCustomizerEntryCard(
                prefs = prefs,
                onOpen = onOpenAuroraCustomizer
            )
        }
        item {
            AdaptiveExperienceSettingsCard(
                prefs = prefs,
                onUpdatePrefs = onUpdatePrefs
            )
        }
        item {
            CustomActivityIconsSettingsCard(
                prefs = prefs,
                installedApps = installedApps,
                onUpdatePrefs = onUpdatePrefs,
                onImportCustomIconUri = onImportCustomIconUri,
                onClearCustomIcon = onClearCustomIcon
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

    activeColorPicker?.let { target ->
        val (title, initialHex, fallback, secondaryGrad) = when (target) {
            ColorPickerTarget.BORDER_PRIMARY -> QuadPickerMeta(
                title = "Pill Border Color",
                initialHex = prefs.customBorderColorHex,
                fallback = ElectricCyan,
                secondary = if (prefs.borderGradientEnabled) {
                    prefs.customBorderSecondaryHex?.let(LiquidGlassEngine::parseHexColor) ?: OriginViolet
                } else null
            )
            ColorPickerTarget.BORDER_SECONDARY -> QuadPickerMeta(
                title = "Border Gradient End",
                initialHex = prefs.customBorderSecondaryHex,
                fallback = OriginViolet,
                secondary = prefs.customBorderColorHex?.let(LiquidGlassEngine::parseHexColor) ?: ElectricCyan
            )
            ColorPickerTarget.CUSTOM_ACCENT -> QuadPickerMeta(
                title = "Custom Accent Color",
                initialHex = prefs.customAccentColorHex,
                fallback = Color(prefs.accentPreset.colorHex),
                secondary = null
            )
        }
        HeavyColorPickerDialog(
            title = title,
            initialHex = initialHex,
            fallbackColor = fallback,
            previewBorderWidthPx = prefs.borderWidthPx,
            secondaryGradientColor = secondaryGrad,
            onColorSelected = { hex ->
                onUpdatePrefs {
                    when (target) {
                        ColorPickerTarget.BORDER_PRIMARY -> it.copy(
                            customBorderColorHex = hex,
                            rgbCircularBorderEnabled = false
                        )
                        ColorPickerTarget.BORDER_SECONDARY -> it.copy(
                            customBorderSecondaryHex = hex,
                            borderGradientEnabled = true,
                            rgbCircularBorderEnabled = false
                        )
                        ColorPickerTarget.CUSTOM_ACCENT -> it.copy(customAccentColorHex = hex)
                    }
                }
            },
            onResetToAuto = {
                onUpdatePrefs {
                    when (target) {
                        ColorPickerTarget.BORDER_PRIMARY -> it.copy(
                            customBorderColorHex = null,
                            borderGradientEnabled = false
                        )
                        ColorPickerTarget.BORDER_SECONDARY -> it.copy(
                            customBorderSecondaryHex = null,
                            borderGradientEnabled = false
                        )
                        ColorPickerTarget.CUSTOM_ACCENT -> it.copy(customAccentColorHex = null)
                    }
                }
            },
            onDismiss = { activeColorPicker = null }
        )
    }
}

private data class QuadPickerMeta(
    val title: String,
    val initialHex: String?,
    val fallback: Color,
    val secondary: Color?
)

@Composable
private fun AuroraCustomizerEntryCard(
    prefs: IslandPreferences,
    onOpen: () -> Unit
) {
    val neu = MaterialTheme.neu
    val hexStops = remember(prefs.auroraPreset, prefs.auroraCustomColorsJson) {
        AuroraColorCodec.resolveHexList(prefs.auroraPreset, prefs.auroraCustomColorsJson)
    }
    val previewColors = remember(hexStops) {
        val parsed = hexStops.mapNotNull(LiquidGlassEngine::parseHexColor)
        if (parsed.size >= AuroraColorCodec.MIN_STOPS) parsed else com.example.dynamicisland.ui.island.DefaultAuroraColors
    }

    GlassDashboardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aurora Underglow",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = if (prefs.auroraEnabled) {
                        "${prefs.auroraPreset.label} • ${previewColors.size} stops"
                    } else {
                        "Disabled • Tap to customize"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        if (prefs.auroraEnabled) previewColors
                        else previewColors.map { it.copy(alpha = 0.28f) }
                    )
                )
                .semantics { contentDescription = "Active Aurora gradient preview" }
        )

        NeumorphicPillButton(
            text = "Customize Aurora Underglow",
            icon = Icons.Rounded.AutoAwesome,
            emphasized = prefs.auroraEnabled,
            onClick = onOpen,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_aurora_customizer_btn")
        )
    }
}

