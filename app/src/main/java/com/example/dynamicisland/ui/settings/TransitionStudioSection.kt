package com.example.dynamicisland.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicInsetPanel
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.displayFamily
import com.example.ui.theme.monoFamily
import com.example.ui.theme.neu
import kotlin.math.roundToInt

/**
 * Font Studio card allowing independent selection of cool, ghosty, cartoon, arcade, and cyber
 * fonts for both the companion app UI and the floating Dynamic Island pill activity text.
 */
@Composable
fun FontStudioCard(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu

    GlassDashboardCard(modifier = modifier.testTag("font_studio_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TextFields,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Font Studio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = "Cool, ghosty, cartoon & pixel fonts for app and pill activity",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        // App native UI font selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "App Native Font",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = neu.ink
            )
            FontPackStrip(
                selected = prefs.appFontPack,
                tagPrefix = "app_font",
                accent = MaterialTheme.colorScheme.primary,
                onSelect = { pack -> onUpdatePrefs { it.copy(appFontPack = pack) } }
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Pill activity font selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Pill Activity Font",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = neu.ink
            )
            FontPackStrip(
                selected = prefs.pillFontPack,
                tagPrefix = "pill_font",
                accent = MaterialTheme.colorScheme.primary,
                onSelect = { pack -> onUpdatePrefs { it.copy(pillFontPack = pack) } }
            )
        }

        NeumorphicInsetPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "OG Island • ${prefs.pillFontPack.label}",
                    fontFamily = prefs.pillFontPack.displayFamily(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "02:14  Now Playing • Rainbow Sync",
                    fontFamily = prefs.pillFontPack.monoFamily(),
                    fontSize = 11.sp,
                    color = neu.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FontPackStrip(
    selected: AppFontPack,
    tagPrefix: String,
    accent: Color,
    onSelect: (AppFontPack) -> Unit
) {
    val neu = MaterialTheme.neu
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppFontPack.entries.forEach { pack ->
            val isSelected = pack == selected
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) accent.copy(alpha = 0.16f) else neu.inset)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else neu.border,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(role = Role.RadioButton) { onSelect(pack) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("${tagPrefix}_${pack.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = pack.label,
                        fontFamily = pack.displayFamily(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) neu.ink else neu.mutedInk,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Independent settings & interactive preview controls for all four compact-to-expanded pill
 * transition features: 323 Progressive Typography, 326 Text Reflow, 341 Finger-Tracking Expansion,
 * and 352 Single Surface Rendering. Drives the pinned live preview at the top of AppearanceScreen.
 */
@Composable
fun TransitionStudioSection(
    prefs: IslandPreferences,
    isAutoPreviewRunning: Boolean,
    manualPreviewProgress: Float?,
    onToggleAutoPreview: () -> Unit,
    onPreviewFeature: (String) -> Unit,
    onManualProgressChange: (Float?) -> Unit,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transition_studio_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master preview controls card linked to the pinned live stage above
        GlassDashboardCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pill Transition Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "Tune all four transitions independently and watch the pinned pill above",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                NeumorphicPillButton(
                    text = if (isAutoPreviewRunning) "Stop" else "Play",
                    icon = if (isAutoPreviewRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    emphasized = isAutoPreviewRunning,
                    onClick = onToggleAutoPreview,
                    modifier = Modifier.testTag("transition_auto_preview_btn")
                )
            }

            SliderSettingRow(
                label = "Interactive Morph Scrubber (341 / 352)",
                value = manualPreviewProgress ?: 0f,
                valueRange = 0f..1f,
                valueFormatter = { "${(it * 100).roundToInt()}%" },
                onValueChange = { v -> onManualProgressChange(v) },
                testTag = "slider_transition_preview_scrub"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (manualPreviewProgress != null) {
                    NeumorphicPillButton(
                        text = "Release Scrub",
                        onClick = { onManualProgressChange(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transition_release_scrub_btn")
                    )
                }
                NeumorphicPillButton(
                    text = "Reset All",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { onUpdatePrefs { it.resetAllPillTransitions() } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("transition_reset_all_btn")
                )
            }
        }

        // 323 — Progressive Typography Reveal
        TransitionFeatureCard(
            badge = "323",
            title = "Progressive Typography Reveal",
            subtitle = "Staggered opacity, slide & scale text reveal synced to pill expansion",
            icon = Icons.Rounded.TextFields,
            enabled = prefs.progressiveTypographyEnabled,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(progressiveTypographyEnabled = v) } },
            onPreview = { onPreviewFeature("323") },
            onReset = { onUpdatePrefs { it.resetProgressiveTypography() } },
            toggleTag = "transition_323_toggle",
            previewTag = "transition_323_preview",
            resetTag = "transition_323_reset"
        ) {
            SliderSettingRow(
                label = "Reveal Speed",
                value = prefs.progressiveTypographySpeed,
                valueRange = 0.5f..2.0f,
                valueFormatter = { String.format("%.2fx", it) },
                onValueChange = { v -> onUpdatePrefs { it.copy(progressiveTypographySpeed = v) } },
                testTag = "transition_323_speed"
            )
            SliderSettingRow(
                label = "Reveal Duration",
                value = prefs.progressiveTypographyDurationMs.toFloat(),
                valueRange = 120f..600f,
                valueFormatter = { "${it.roundToInt()} ms" },
                onValueChange = { v -> onUpdatePrefs { it.copy(progressiveTypographyDurationMs = v.roundToInt()) } },
                testTag = "transition_323_duration"
            )
            SliderSettingRow(
                label = "Stagger Timing Offset",
                value = prefs.progressiveTypographyRevealDelay,
                valueRange = 0.0f..0.40f,
                valueFormatter = { "${(it * 100).roundToInt()}%" },
                onValueChange = { v -> onUpdatePrefs { it.copy(progressiveTypographyRevealDelay = v) } },
                testTag = "transition_323_delay"
            )
        }

        // 326 — Text Reflow Transition
        TransitionFeatureCard(
            badge = "326",
            title = "Text Reflow Transition",
            subtitle = "Smooth gliding layout reflow & reverse reflow between compact and expanded",
            icon = Icons.Rounded.WrapText,
            enabled = prefs.textReflowEnabled,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(textReflowEnabled = v) } },
            onPreview = { onPreviewFeature("326") },
            onReset = { onUpdatePrefs { it.resetTextReflow() } },
            toggleTag = "transition_326_toggle",
            previewTag = "transition_326_preview",
            resetTag = "transition_326_reset"
        ) {
            SliderSettingRow(
                label = "Reflow Speed",
                value = prefs.textReflowSpeed,
                valueRange = 0.5f..2.0f,
                valueFormatter = { String.format("%.2fx", it) },
                onValueChange = { v -> onUpdatePrefs { it.copy(textReflowSpeed = v) } },
                testTag = "transition_326_speed"
            )
            SliderSettingRow(
                label = "Reflow Duration",
                value = prefs.textReflowDurationMs.toFloat(),
                valueRange = 120f..600f,
                valueFormatter = { "${it.roundToInt()} ms" },
                onValueChange = { v -> onUpdatePrefs { it.copy(textReflowDurationMs = v.roundToInt()) } },
                testTag = "transition_326_duration"
            )
        }

        // 341 — Finger-Tracking Expansion
        TransitionFeatureCard(
            badge = "341",
            title = "Finger-Tracking Expansion",
            subtitle = "Drag vertically on the pill to follow your finger with snap-point release",
            icon = Icons.Rounded.TouchApp,
            enabled = prefs.fingerTrackingExpansionEnabled,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(fingerTrackingExpansionEnabled = v) } },
            onPreview = { onPreviewFeature("341") },
            onReset = { onUpdatePrefs { it.resetFingerTrackingExpansion() } },
            toggleTag = "transition_341_toggle",
            previewTag = "transition_341_preview",
            resetTag = "transition_341_reset"
        ) {
            SliderSettingRow(
                label = "Tracking Sensitivity",
                value = prefs.fingerTrackingSensitivity,
                valueRange = 0.5f..2.0f,
                valueFormatter = { String.format("%.2fx", it) },
                onValueChange = { v -> onUpdatePrefs { it.copy(fingerTrackingSensitivity = v) } },
                testTag = "transition_341_sensitivity"
            )
            SliderSettingRow(
                label = "Release Snap Point",
                value = prefs.fingerTrackingSnapPoint,
                valueRange = 0.20f..0.80f,
                valueFormatter = { "${(it * 100).roundToInt()}%" },
                onValueChange = { v -> onUpdatePrefs { it.copy(fingerTrackingSnapPoint = v) } },
                testTag = "transition_341_snap_point"
            )
            SliderSettingRow(
                label = "Snap Release Speed",
                value = prefs.fingerTrackingSnapSpeed,
                valueRange = 0.5f..2.0f,
                valueFormatter = { String.format("%.2fx", it) },
                onValueChange = { v -> onUpdatePrefs { it.copy(fingerTrackingSnapSpeed = v) } },
                testTag = "transition_341_snap_speed"
            )
        }

        // 352 — Single Surface Rendering
        TransitionFeatureCard(
            badge = "352",
            title = "Single Surface Rendering",
            subtitle = "Continuous pill geometry, border & shadow morph with zero surface seams",
            icon = Icons.Rounded.Layers,
            enabled = prefs.singleSurfaceRenderingEnabled,
            onToggleEnabled = { v -> onUpdatePrefs { it.copy(singleSurfaceRenderingEnabled = v) } },
            onPreview = { onPreviewFeature("352") },
            onReset = { onUpdatePrefs { it.resetSingleSurfaceRendering() } },
            toggleTag = "transition_352_toggle",
            previewTag = "transition_352_preview",
            resetTag = "transition_352_reset"
        ) {
            SliderSettingRow(
                label = "Morph Duration",
                value = prefs.singleSurfaceDurationMs.toFloat(),
                valueRange = 140f..650f,
                valueFormatter = { "${it.roundToInt()} ms" },
                onValueChange = { v -> onUpdatePrefs { it.copy(singleSurfaceDurationMs = v.roundToInt()) } },
                testTag = "transition_352_duration"
            )
            SliderSettingRow(
                label = "Morph Speed",
                value = prefs.singleSurfaceSpeed,
                valueRange = 0.5f..2.0f,
                valueFormatter = { String.format("%.2fx", it) },
                onValueChange = { v -> onUpdatePrefs { it.copy(singleSurfaceSpeed = v) } },
                testTag = "transition_352_speed"
            )
        }
    }
}

@Composable
private fun TransitionFeatureCard(
    badge: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onReset: () -> Unit,
    toggleTag: String,
    previewTag: String,
    resetTag: String,
    slidersContent: @Composable () -> Unit
) {
    val neu = MaterialTheme.neu
    val accent = MaterialTheme.colorScheme.primary
    GlassDashboardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (enabled) 0.18f else 0.08f))
                    .border(1.dp, accent.copy(alpha = if (enabled) 0.55f else 0.22f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) accent else neu.mutedInk
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = neu.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        ToggleSettingRow(
            title = if (enabled) "Enabled" else "Disabled",
            subtitle = subtitle,
            icon = icon,
            checked = enabled,
            onCheckedChange = onToggleEnabled,
            testTag = toggleTag
        )

        if (enabled) {
            slidersContent()
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeumorphicPillButton(
                text = "Preview",
                icon = Icons.Rounded.AutoAwesome,
                emphasized = enabled,
                onClick = onPreview,
                modifier = Modifier
                    .weight(1f)
                    .testTag(previewTag)
            )
            NeumorphicPillButton(
                text = "Reset",
                icon = Icons.Rounded.RestartAlt,
                onClick = onReset,
                modifier = Modifier
                    .weight(1f)
                    .testTag(resetTag)
            )
        }
    }
}
