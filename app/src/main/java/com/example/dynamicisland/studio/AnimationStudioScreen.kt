package com.example.dynamicisland.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.PerformanceMode
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.OriginViolet
import com.example.ui.theme.neu
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimationStudioScreen(
    prefs: IslandPreferences,
    rules: List<AnimationRuleConfig>,
    profiles: List<IslandProfileConfig>,
    activeQueue: List<QueuedAnimationPlayback>,
    eventLog: List<String>,
    onBack: () -> Unit,
    onSelectProfile: (String) -> Unit,
    onAddProfile: (String) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleEffectForEvent: (String, IslandEventType, String) -> Unit,
    onUpdateRule: (AnimationRuleConfig) -> Unit,
    onMoveRuleOrder: (String, Int) -> Unit,
    onDuplicateRule: (String) -> Unit,
    onRemoveRule: (String) -> Unit,
    onPreviewEvent: (IslandEventType) -> Unit,
    onResetDefaults: () -> Unit,
    onExportRules: () -> Unit
) {
    BackHandler(onBack = onBack)

    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary

    var selectedEvent by remember { mutableStateOf(IslandEventType.CHARGING_START) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<StudioEffectCategory?>(null) }
    var newProfileName by remember { mutableStateOf("") }
    var editingRuleId by remember { mutableStateOf<String?>(null) }

    val assignedRules = remember(rules, selectedEvent, prefs.activeProfileId) {
        rules
            .filter { it.eventType == selectedEvent && (it.profileId == prefs.activeProfileId || it.profileId == "everyday") }
            .sortedBy { it.playbackOrder }
    }
    val assignedEffectIds = remember(assignedRules) { assignedRules.map { it.effectId }.toSet() }

    val filteredEffects = remember(searchQuery, selectedCategory) {
        AnimationCatalog.allEffects.filter { def ->
            val catOk = selectedCategory == null || def.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val qOk = q.isEmpty() || def.name.lowercase().contains(q) || def.description.lowercase().contains(q)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(neu.base)
            .testTag("animation_studio_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = neu.ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Animation Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "Multi-animation event rules & priority queue",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                StatusBadgePill(
                    label = "${assignedRules.size} linked",
                    isActive = assignedRules.isNotEmpty(),
                    activeColor = neu.success,
                    inactiveColor = neu.mutedInk
                )
            }
        }

        // Live opaque AMOLED preview stage
        item {
            StudioLivePreviewCard(
                eventType = selectedEvent,
                activeQueue = activeQueue,
                reducedMotion = prefs.reducedMotion,
                performanceMode = prefs.performanceMode,
                onPreviewClick = { onPreviewEvent(selectedEvent) }
            )
        }

        // Profile selector & performance mode
        item {
            GlassDashboardCard {
                Text("Island Profile & Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profiles.forEach { profile ->
                        FilterChip(
                            selected = prefs.activeProfileId == profile.id,
                            onClick = { onSelectProfile(profile.id) },
                            label = { Text(profile.name, maxLines = 1) },
                            modifier = Modifier.testTag("studio_profile_${profile.id}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newProfileName,
                        onValueChange = { newProfileName = it },
                        placeholder = { Text("New custom profile") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("studio_new_profile_input")
                    )
                    IconButton(
                        onClick = {
                            if (newProfileName.isNotBlank()) {
                                onAddProfile(newProfileName)
                                newProfileName = ""
                            }
                        },
                        modifier = Modifier.testTag("studio_add_profile_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add profile", tint = primary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerformanceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.performanceMode == mode,
                            onClick = { onSelectPerformanceMode(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.testTag("studio_perf_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Event selector
        item {
            GlassDashboardCard {
                Text("Select Event to Map", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IslandEventType.entries.forEach { ev ->
                        FilterChip(
                            selected = selectedEvent == ev,
                            onClick = { selectedEvent = ev },
                            label = { Text(ev.label, maxLines = 1) },
                            modifier = Modifier.testTag("studio_event_${ev.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = if (selectedEvent.isRealOsEvent) {
                        "Real OS event: ${selectedEvent.description}"
                    } else {
                        "Preview / limited detection: ${selectedEvent.description}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedEvent.isRealOsEvent) neu.success else neu.warning
                )
            }
        }

        // Assigned playback order & config
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Playback Sequence (${assignedRules.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = neu.ink
                    )
                    OutlinedButton(onClick = onExportRules, modifier = Modifier.testTag("studio_export_rules_btn")) {
                        Text("Copy JSON", maxLines = 1)
                    }
                }
                if (assignedRules.isEmpty()) {
                    Text(
                        text = "No animations mapped to ${selectedEvent.label}. Check effects below to combine multiple animations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                } else {
                    assignedRules.forEachIndexed { idx, rule ->
                        val def = AnimationCatalog.effectById(rule.effectId)
                        val isEditing = editingRuleId == rule.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(neu.panel)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${def?.name ?: rule.effectId}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = neu.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { onMoveRuleOrder(rule.id, -1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = neu.ink)
                                }
                                IconButton(onClick = { onMoveRuleOrder(rule.id, 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = neu.ink)
                                }
                                IconButton(onClick = { onDuplicateRule(rule.id) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate rule", tint = primary)
                                }
                                IconButton(onClick = { onRemoveRule(rule.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove rule", tint = neu.danger)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Priority ${rule.priority} • ${rule.durationMs}ms • Delay ${rule.startDelayMs}ms • ${rule.repeatMode.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neu.mutedInk
                                )
                                OutlinedButton(onClick = { editingRuleId = if (isEditing) null else rule.id }) {
                                    Text(if (isEditing) "Done" else "Tune", maxLines = 1)
                                }
                            }
                            if (isEditing) {
                                Text("Priority: ${rule.priority}", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                                Slider(
                                    value = rule.priority.toFloat(),
                                    onValueChange = { onUpdateRule(rule.copy(priority = it.toInt())) },
                                    valueRange = 1f..100f
                                )
                                Text("Duration: ${rule.durationMs} ms", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                                Slider(
                                    value = rule.durationMs.toFloat(),
                                    onValueChange = { onUpdateRule(rule.copy(durationMs = it.toInt())) },
                                    valueRange = 150f..2500f
                                )
                                Text("Start Delay: ${rule.startDelayMs} ms", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                                Slider(
                                    value = rule.startDelayMs.toFloat(),
                                    onValueChange = { onUpdateRule(rule.copy(startDelayMs = it.toInt())) },
                                    valueRange = 0f..1500f
                                )
                                Text("Speed: ${"%.1f".format(rule.speed)}x • Intensity: ${(rule.intensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                                Slider(
                                    value = rule.speed,
                                    onValueChange = { onUpdateRule(rule.copy(speed = it)) },
                                    valueRange = 0.5f..2.0f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AnimationRepeatMode.entries.forEach { rep ->
                                        FilterChip(
                                            selected = rule.repeatMode == rep,
                                            onClick = { onUpdateRule(rule.copy(repeatMode = rep)) },
                                            label = { Text(rep.label) }
                                        )
                                    }
                                    AnimationDirection.entries.take(3).forEach { dir ->
                                        FilterChip(
                                            selected = rule.direction == dir,
                                            onClick = { onUpdateRule(rule.copy(direction = dir)) },
                                            label = { Text(dir.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Animation Library Search & Multi-select
        item {
            GlassDashboardCard {
                Text("Animation Library (${filteredEffects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search effects (pulse, liquid, galaxy…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("studio_search_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    StudioEffectCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        items(filteredEffects, key = { it.id }) { effect ->
            val checked = assignedEffectIds.contains(effect.id)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(neu.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("studio_effect_${effect.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleEffectForEvent(effect.id, selectedEvent, prefs.activeProfileId) }
                )
                Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(effect.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = neu.ink)
                        Text("#${effect.code}", style = MaterialTheme.typography.labelSmall, color = primary)
                    }
                    Text(effect.description, style = MaterialTheme.typography.bodySmall, color = neu.mutedInk, maxLines = 2)
                }
                if (checked) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Assigned", tint = neu.success)
                }
            }
        }

        // Event log & reset
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.weight(1f).testTag("studio_reset_defaults_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Defaults", maxLines = 1)
                }
            }
        }

        if (eventLog.isNotEmpty()) {
            item {
                GlassDashboardCard {
                    Text("Recent Event Dispatch Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = neu.ink)
                    eventLog.take(6).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = neu.mutedInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioLivePreviewCard(
    eventType: IslandEventType,
    activeQueue: List<QueuedAnimationPlayback>,
    reducedMotion: Boolean,
    performanceMode: PerformanceMode,
    onPreviewClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "studio_preview")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 2400 else 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studio_phase"
    )
    val accent = when (eventType) {
        IslandEventType.CHARGING_START, IslandEventType.BATTERY_FULL -> EmeraldCharge
        IslandEventType.BLUETOOTH_CONNECTED, IslandEventType.NETWORK_CHANGED -> ElectricCyan
        else -> OriginViolet
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AmoledBlack)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pillW = size.width * (0.58f + 0.08f * if (reducedMotion) 0f else sin(phase * Math.PI * 2).toFloat())
                val pillH = 44.dp.toPx()
                val left = (size.width - pillW) / 2f
                val top = (size.height - pillH) / 2f

                // Outer animated energy rim (strictly opaque vector stroke, zero blur)
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f + 0.45f * phase),
                    topLeft = Offset(left - 6f * phase, top - 6f * phase),
                    size = Size(pillW + 12f * phase, pillH + 12f * phase),
                    cornerRadius = CornerRadius(pillH, pillH),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF0B0E14),
                    topLeft = Offset(left, top),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(left, top),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Orbiting particle nodes respecting performance mode
                val nodeCount = (6 * performanceMode.particleScale).toInt().coerceAtLeast(1)
                if (!reducedMotion) {
                    for (i in 0 until nodeCount) {
                        val a = (phase + i.toFloat() / nodeCount) * Math.PI * 2
                        val px = size.width / 2f + cos(a).toFloat() * (pillW * 0.45f)
                        val py = size.height / 2f + sin(a).toFloat() * (pillH * 0.42f)
                        drawCircle(
                            color = accent.copy(alpha = 0.8f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
            Text(
                text = if (activeQueue.isNotEmpty()) activeQueue.first().effectName else eventType.label,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Button(
            onClick = onPreviewClick,
            modifier = Modifier.testTag("studio_preview_event_btn")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Simulate ${eventType.label}", maxLines = 1)
        }
    }
}
