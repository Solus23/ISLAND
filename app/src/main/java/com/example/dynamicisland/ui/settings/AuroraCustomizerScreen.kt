package com.example.dynamicisland.ui.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.dynamicisland.domain.model.AuroraColorCodec
import com.example.dynamicisland.domain.model.AuroraPalettePreset
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.HeavyColorPickerDialog
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.SliderSettingRow
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.dynamicisland.ui.components.neuInset
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.island.DefaultAuroraColors
import com.example.dynamicisland.ui.island.MusicAuroraUnderglow
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.SpaceMonoFamily
import com.example.ui.theme.neu
import kotlin.math.roundToInt

private val AuroraDefaultNewStopPool = listOf(
    "#22D3EE",
    "#A855F7",
    "#F43F5E",
    "#FACC15",
    "#34D399",
    "#3B82F6"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuroraCustomizerScreen(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu
    var darkPreviewBackdrop by remember { mutableStateOf(true) }
    var editingStopIndex by remember { mutableStateOf<Int?>(null) }

    val resolvedHexStops = remember(prefs.auroraPreset, prefs.auroraCustomColorsJson) {
        AuroraColorCodec.resolveHexList(prefs.auroraPreset, prefs.auroraCustomColorsJson)
    }
    val resolvedColors = remember(resolvedHexStops) {
        val parsed = resolvedHexStops.mapNotNull(LiquidGlassEngine::parseHexColor)
        if (parsed.size >= AuroraColorCodec.MIN_STOPS) parsed else DefaultAuroraColors
    }

    fun saveCustomStops(newStops: List<String>) {
        val sanitized = newStops
            .mapNotNull(AuroraColorCodec::normalizeHex)
            .take(AuroraColorCodec.MAX_STOPS)
        if (sanitized.size < AuroraColorCodec.MIN_STOPS) return
        val encoded = AuroraColorCodec.encodeHexList(sanitized)
        onUpdatePrefs {
            it.copy(
                auroraPreset = AuroraPalettePreset.CUSTOM,
                auroraCustomColorsJson = encoded
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(neu.base)
            .testTag("aurora_customizer_screen")
    ) {
        // Pinned Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .neuRaised(cornerRadius = 24.dp, elevation = 6.dp, offset = 3.dp)
                    .testTag("aurora_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = neu.ink
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aurora Underglow",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Custom multi-color music pill gradients",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = {
                    onUpdatePrefs {
                        it.copy(
                            auroraEnabled = true,
                            auroraPreset = AuroraPalettePreset.CLASSIC_APPLE,
                            auroraCustomColorsJson = "",
                            auroraIntensity = 0.85f,
                            auroraSpeedMultiplier = 1.0f,
                            auroraSpreadDp = 24f
                        )
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .neuRaised(cornerRadius = 24.dp, elevation = 6.dp, offset = 3.dp)
                    .testTag("aurora_reset_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset Aurora defaults",
                    tint = neu.ink
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("aurora_customizer_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

        // Live Compact Music Pill Preview Stage
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = neu.ink
                        )
                        Text(
                            text = "${prefs.auroraPreset.label} • ${resolvedColors.size} stops",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.mutedInk
                        )
                    }

                    IconButton(
                        onClick = { darkPreviewBackdrop = !darkPreviewBackdrop },
                        modifier = Modifier
                            .size(48.dp)
                            .neuInset(cornerRadius = 18.dp, depth = 3.dp)
                            .testTag("aurora_preview_backdrop_toggle")
                    ) {
                        Icon(
                            imageVector = if (darkPreviewBackdrop) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = if (darkPreviewBackdrop) {
                                "Switch preview to light backdrop"
                            } else {
                                "Switch preview to dark backdrop"
                            },
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AuroraPreviewStage(
                    colors = resolvedColors,
                    enabled = prefs.auroraEnabled,
                    glowIntensity = (prefs.glowIntensity * prefs.auroraIntensity).coerceIn(0f, 1f),
                    reducedMotion = prefs.reducedMotion,
                    speedMultiplier = (prefs.animationSpeed * prefs.auroraSpeedMultiplier).coerceIn(0.4f, 2.5f),
                    spreadDp = prefs.auroraSpreadDp.coerceIn(14f, 40f),
                    darkBackdrop = darkPreviewBackdrop
                )

                Text(
                    text = "Rendered strictly beneath the compact pill while music is playing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        // Master Enable Toggle
        item {
            GlassDashboardCard {
                ToggleSettingRow(
                    title = "Enable Aurora Underglow",
                    subtitle = "Animated multi-color sweep under the compact music pill",
                    icon = Icons.Rounded.AutoAwesome,
                    checked = prefs.auroraEnabled,
                    onCheckedChange = { enabled ->
                        onUpdatePrefs { it.copy(auroraEnabled = enabled) }
                    },
                    testTag = "aurora_enable_toggle"
                )
            }
        }

        // Curated Palette Presets
        item {
            GlassDashboardCard {
                Text(
                    text = "Palette Presets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = "Pick a curated gradient or tap Custom to keep your own stops.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuroraPalettePreset.entries.forEach { preset ->
                        val selected = prefs.auroraPreset == preset
                        val previewHexes = if (preset == AuroraPalettePreset.CUSTOM) {
                            AuroraColorCodec.resolveHexList(AuroraPalettePreset.CUSTOM, prefs.auroraCustomColorsJson)
                        } else {
                            preset.hexColors
                        }
                        val swatchColors = remember(previewHexes) {
                            val parsed = previewHexes.mapNotNull(LiquidGlassEngine::parseHexColor)
                            if (parsed.size >= AuroraColorCodec.MIN_STOPS) parsed else DefaultAuroraColors
                        }
                        val tag = "aurora_preset_${preset.name.lowercase()}"

                        Column(
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (selected) {
                                        Modifier
                                            .neuInset(cornerRadius = 16.dp, depth = 3.dp)
                                            .border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                    } else {
                                        Modifier.neuRaised(cornerRadius = 16.dp, elevation = 5.dp, offset = 2.dp)
                                    }
                                )
                                .clickable(role = Role.Button) {
                                    if (preset == AuroraPalettePreset.CUSTOM) {
                                        val existing = AuroraColorCodec.decodeHexList(prefs.auroraCustomColorsJson)
                                        val seeded = if (existing.size >= AuroraColorCodec.MIN_STOPS) {
                                            existing
                                        } else {
                                            resolvedHexStops
                                        }
                                        val encoded = AuroraColorCodec.encodeHexList(seeded)
                                        onUpdatePrefs {
                                            it.copy(
                                                auroraPreset = AuroraPalettePreset.CUSTOM,
                                                auroraCustomColorsJson = encoded
                                            )
                                        }
                                    } else {
                                        onUpdatePrefs { it.copy(auroraPreset = preset) }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag(tag),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(swatchColors))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else neu.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Gradient Stops Editor
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Gradient Stops",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "${resolvedHexStops.size}/${AuroraColorCodec.MAX_STOPS}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = SpaceMonoFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Full-width gradient bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.horizontalGradient(resolvedColors))
                        .border(1.dp, neu.border, RoundedCornerShape(13.dp))
                        .semantics { contentDescription = "Active Aurora gradient preview bar" }
                )

                Text(
                    text = "Tap any color stop to customize it. Editing saves automatically as Custom.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    resolvedHexStops.forEachIndexed { index, hex ->
                        val stopColor = LiquidGlassEngine.parseHexColor(hex) ?: DefaultAuroraColors[index % DefaultAuroraColors.size]
                        val canRemove = resolvedHexStops.size > AuroraColorCodec.MIN_STOPS

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .neuRaised(cornerRadius = 16.dp, elevation = 4.dp, offset = 2.dp)
                                .clickable(role = Role.Button) { editingStopIndex = index }
                                .padding(start = 12.dp, end = if (canRemove) 4.dp else 12.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("aurora_stop_chip_$index"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(stopColor)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Stop ${index + 1}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = neu.ink
                                )
                                Text(
                                    text = hex,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = SpaceMonoFamily,
                                    color = neu.mutedInk
                                )
                            }

                            if (canRemove) {
                                IconButton(
                                    onClick = {
                                        if (resolvedHexStops.size > AuroraColorCodec.MIN_STOPS) {
                                            val updated = resolvedHexStops.toMutableList().apply { removeAt(index) }
                                            saveCustomStops(updated)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .testTag("aurora_stop_remove_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove stop ${index + 1}",
                                        tint = neu.mutedInk,
                                        modifier = Modifier.size(18.dp)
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
                        text = "Add Stop",
                        icon = Icons.Rounded.Add,
                        enabled = resolvedHexStops.size < AuroraColorCodec.MAX_STOPS,
                        emphasized = resolvedHexStops.size < AuroraColorCodec.MAX_STOPS,
                        onClick = {
                            if (resolvedHexStops.size < AuroraColorCodec.MAX_STOPS) {
                                val nextColor = AuroraDefaultNewStopPool
                                    .firstOrNull { candidate -> resolvedHexStops.none { it.equals(candidate, ignoreCase = true) } }
                                    ?: AuroraDefaultNewStopPool[resolvedHexStops.size % AuroraDefaultNewStopPool.size]
                                saveCustomStops(resolvedHexStops + nextColor)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("aurora_add_stop_btn")
                    )

                    NeumorphicPillButton(
                        text = "Reverse",
                        icon = Icons.Rounded.SwapHoriz,
                        onClick = { saveCustomStops(resolvedHexStops.reversed()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("aurora_reverse_btn")
                    )
                }
            }
        }

        // Glow & Motion Tuning
        item {
            GlassDashboardCard {
                Text(
                    text = "Glow & Motion Tuning",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )

                SliderSettingRow(
                    label = "Glow Intensity",
                    value = prefs.auroraIntensity,
                    valueRange = 0.2f..1.0f,
                    valueFormatter = { "${(it * 100f).roundToInt()}%" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(auroraIntensity = v.coerceIn(0.2f, 1.0f)) } },
                    testTag = "aurora_intensity_slider"
                )

                SliderSettingRow(
                    label = "Sweep Speed",
                    value = prefs.auroraSpeedMultiplier,
                    valueRange = 0.5f..2.0f,
                    valueFormatter = { String.format(java.util.Locale.US, "%.1fx", it) },
                    onValueChange = { v -> onUpdatePrefs { it.copy(auroraSpeedMultiplier = v.coerceIn(0.5f, 2.0f)) } },
                    testTag = "aurora_speed_slider"
                )

                SliderSettingRow(
                    label = "Underglow Spread",
                    value = prefs.auroraSpreadDp,
                    valueRange = 14f..40f,
                    valueFormatter = { "${it.roundToInt()} dp" },
                    onValueChange = { v -> onUpdatePrefs { it.copy(auroraSpreadDp = v.coerceIn(14f, 40f)) } },
                    testTag = "aurora_spread_slider"
                )
            }
        }
        }
    }

    editingStopIndex?.let { index ->
        val safeIndex = index.coerceIn(0, resolvedHexStops.lastIndex)
        val currentHex = resolvedHexStops[safeIndex]
        val fallbackColor = DefaultAuroraColors[safeIndex % DefaultAuroraColors.size]
        val neighborHex = resolvedHexStops.getOrNull(if (safeIndex + 1 < resolvedHexStops.size) safeIndex + 1 else safeIndex - 1)
        val neighborColor = neighborHex?.let(LiquidGlassEngine::parseHexColor)

        HeavyColorPickerDialog(
            title = "Aurora Stop ${safeIndex + 1}",
            initialHex = currentHex,
            fallbackColor = fallbackColor,
            previewBorderWidthPx = 4f,
            secondaryGradientColor = neighborColor,
            onColorSelected = { selectedHex ->
                val normalized = AuroraColorCodec.normalizeHex(selectedHex)
                if (normalized != null) {
                    val updated = resolvedHexStops.toMutableList().apply { set(safeIndex, normalized) }
                    saveCustomStops(updated)
                }
                editingStopIndex = null
            },
            onResetToAuto = {
                val defaultHex = AuroraPalettePreset.CLASSIC_APPLE.hexColors[
                    safeIndex.coerceAtMost(AuroraPalettePreset.CLASSIC_APPLE.hexColors.lastIndex)
                ]
                val updated = resolvedHexStops.toMutableList().apply { set(safeIndex, defaultHex) }
                saveCustomStops(updated)
                editingStopIndex = null
            },
            onDismiss = { editingStopIndex = null }
        )
    }
}

@Composable
private fun AuroraPreviewStage(
    colors: List<Color>,
    enabled: Boolean,
    glowIntensity: Float,
    reducedMotion: Boolean,
    speedMultiplier: Float,
    spreadDp: Float,
    darkBackdrop: Boolean
) {
    val backdropColor = if (darkBackdrop) Color(0xFF07080D) else Color(0xFFE7EDF6)
    val labelColor = if (darkBackdrop) Color(0xFFE2E8F0) else Color(0xFF1E293B)

    val eqPhase = if (enabled && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "aurora_preview_eq")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_preview_eq_phase"
        )
        p
    } else {
        0.55f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(backdropColor)
            .border(1.dp, if (darkBackdrop) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .testTag("aurora_preview_stage"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.padding(bottom = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            // Underglow strictly positioned beneath the compact pill
            if (enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (spreadDp * 0.72f).dp)
                        .width(236.dp)
                        .height(spreadDp.dp)
                        .zIndex(0f)
                ) {
                    MusicAuroraUnderglow(
                        visible = true,
                        glowIntensity = glowIntensity,
                        reducedMotion = reducedMotion,
                        speedMultiplier = speedMultiplier,
                        colors = colors
                    )
                }
            }

            // Compact black playing pill
            Row(
                modifier = Modifier
                    .width(224.dp)
                    .height(38.dp)
                    .zIndex(1f)
                    .clip(CircleShape)
                    .background(AmoledBlack)
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(colors.take(2))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Music playing",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "Midnight Pulse",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Minimal animated equalizer bars
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val heights = listOf(
                        6f + eqPhase * 9f,
                        14f - eqPhase * 7f,
                        8f + (1f - eqPhase) * 6f
                    )
                    heights.forEachIndexed { i, barH ->
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(barH.dp)
                                .clip(CircleShape)
                                .background(colors[i % colors.size])
                        )
                    }
                }
            }
        }

        if (!enabled) {
            Text(
                text = "Underglow disabled",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            )
        }
    }
}
