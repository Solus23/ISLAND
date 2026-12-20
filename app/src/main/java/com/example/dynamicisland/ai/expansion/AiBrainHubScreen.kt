package com.example.dynamicisland.ai.expansion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.integrations.ConnectedAudioDevice
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.neu

@Composable
fun AiBrainHubScreen(
    prefs: IslandPreferences,
    memories: List<AiMemoryEntry>,
    conversations: List<AiConversationRecord>,
    selectedAgentRole: SpecialistAgentRole?,
    activeAgentRole: SpecialistAgentRole,
    spatialHardwareAvailable: Boolean,
    pairingCode: String,
    crossDeviceStatus: String,
    onBack: () -> Unit,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onAddMemory: (MemoryCategory, String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearMemories: () -> Unit,
    onSelectAgentRole: (SpecialistAgentRole?) -> Unit,
    onPinConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onResumeConversation: (String) -> Unit,
    onTranslateText: (String) -> Unit,
    onOpenLiveVision: () -> Unit,
    onTestSpatialCue: () -> Unit,
    onRegeneratePairingCode: () -> Unit,
    audioDevices: List<ConnectedAudioDevice> = emptyList(),
    audioDeviceStatus: String = "",
    onRefreshAudioDevices: () -> Unit = {},
    onSelectAudioDevice: (Int) -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        onRefreshAudioDevices()
    }

    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary

    var memTitle by remember { mutableStateOf("") }
    var memContent by remember { mutableStateOf("") }
    var memCategory by remember { mutableStateOf(MemoryCategory.NOTE) }
    var memSearch by remember { mutableStateOf("") }
    var interpSource by remember { mutableStateOf("Auto-Detect") }
    var interpTarget by remember { mutableStateOf("English") }
    var interpInput by remember { mutableStateOf("") }
    var lrcSample by remember { mutableStateOf("[00:00.00] Paste timestamped LRC lyrics here\n[00:04.00] Or view lyrics provided by your player\n[00:08.50] Adjust offset below if out of sync") }
    var lrcOffsetMs by remember { mutableLongStateOf(0L) }

    val parsedLyrics = remember(lrcSample) { LyricsCompanion.parse(lrcSample) }
    val lyricSlice = remember(parsedLyrics, lrcOffsetMs) { LyricsCompanion.sliceAt(parsedLyrics, 4200L, lrcOffsetMs) }

    val filteredMemories = remember(memories, memSearch) {
        val q = memSearch.trim().lowercase()
        if (q.isEmpty()) memories else memories.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(neu.base)
            .testTag("ai_brain_hub_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_hub_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = neu.ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Island Brain",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "Agents, Memory, Interpreter, Lyrics & Sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
            }
        }

        // Feature 217 — Multi-Agent Orchestrator
        item {
            GlassDashboardCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = primary)
                    Text("Multi-Agent Orchestrator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
                Text(
                    text = "Routes prompts across 7 logical specialist roles using your active AI provider & model. Active: ${activeAgentRole.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedAgentRole == null,
                        onClick = { onSelectAgentRole(null) },
                        label = { Text("Auto Route") }
                    )
                    SpecialistAgentRole.entries.forEach { role ->
                        FilterChip(
                            selected = selectedAgentRole == role,
                            onClick = { onSelectAgentRole(role) },
                            label = { Text(role.label, maxLines = 1) },
                            modifier = Modifier.testTag("agent_role_${role.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Feature 214 — Live Conversation Interpreter
        item {
            GlassDashboardCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = primary)
                    Text("Conversation Interpreter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InterpreterConfig.supportedLanguages.take(6).forEach { lang ->
                        FilterChip(
                            selected = interpTarget == lang,
                            onClick = { interpTarget = lang },
                            label = { Text("→ $lang", maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = interpInput,
                    onValueChange = { interpInput = it },
                    placeholder = { Text("Phrase to translate ($interpSource → $interpTarget)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("interpreter_input")
                )
                Button(
                    onClick = {
                        if (interpInput.isNotBlank()) {
                            val cfg = InterpreterConfig(sourceLanguage = interpSource, targetLanguage = interpTarget)
                            onTranslateText(cfg.buildPrompt(interpInput))
                            interpInput = ""
                        }
                    },
                    enabled = interpInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("interpreter_send_btn")
                ) {
                    Text("Translate via Active AI", maxLines = 1)
                }
            }
        }

        // Feature 213 & 216 — Screen Understanding & Visual Object Tracker
        item {
            GlassDashboardCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ScreenShare, contentDescription = null, tint = primary)
                    Text("Vision & Screen Understanding", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
                Text(
                    text = "Live Vision streams foreground CameraX frames only while open. Screen Understanding requires explicit per-session Android MediaProjection consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                Button(
                    onClick = onOpenLiveVision,
                    modifier = Modifier.fillMaxWidth().testTag("hub_open_live_vision_btn")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Foreground Live Vision", maxLines = 1)
                }
            }
        }

        // Feature 215 — Personal Memory Manager
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Personal Memory (${memories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                    if (memories.isNotEmpty()) {
                        OutlinedButton(onClick = onClearMemories) { Text("Clear All", maxLines = 1) }
                    }
                }
                ToggleSettingRow(
                    title = "Enable AI Memory",
                    subtitle = "Attach only matching user-approved memories to Gemini prompts",
                    icon = Icons.Rounded.Psychology,
                    checked = prefs.aiMemoryEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(aiMemoryEnabled = v) } },
                    testTag = "toggle_ai_memory"
                )
                OutlinedTextField(
                    value = memSearch,
                    onValueChange = { memSearch = it },
                    placeholder = { Text("Search saved memories…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = memCategory == cat,
                            onClick = { memCategory = cat },
                            label = { Text(cat.label, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = memTitle,
                    onValueChange = { memTitle = it },
                    label = { Text("Memory title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
                )
                OutlinedTextField(
                    value = memContent,
                    onValueChange = { memContent = it },
                    label = { Text("Value to remember") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("memory_content_input")
                )
                Button(
                    onClick = {
                        if (memContent.isNotBlank() || memTitle.isNotBlank()) {
                            onAddMemory(memCategory, memTitle, memContent)
                            memTitle = ""
                            memContent = ""
                        }
                    },
                    enabled = memTitle.isNotBlank() || memContent.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("memory_save_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Memory", maxLines = 1)
                }
            }
        }

        items(filteredMemories.take(10), key = { it.id }) { mem ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(neu.card)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${mem.title} • ${mem.category.label}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = neu.ink)
                    Text(mem.content, style = MaterialTheme.typography.bodySmall, color = neu.mutedInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = neu.danger)
                }
            }
        }

        // Feature 218 — Conversation Continuity
        if (conversations.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = primary)
                    Text("Conversation History (${conversations.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
            }
            items(conversations.take(8), key = { it.id }) { conv ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(neu.card)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(conv.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = neu.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(conv.summary, style = MaterialTheme.typography.bodySmall, color = neu.mutedInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = { onResumeConversation(conv.id) }) { Text("Resume", maxLines = 1) }
                    IconButton(onClick = { onPinConversation(conv.id) }) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Pin conversation", tint = if (conv.pinned) primary else neu.mutedInk)
                    }
                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete conversation", tint = neu.danger)
                    }
                }
            }
        }

        // Feature 226 — Spatial Audio Feedback
        item {
            GlassDashboardCard {
                ToggleSettingRow(
                    title = "Spatial-Style Audio Feedback",
                    subtitle = if (spatialHardwareAvailable) {
                        "Device exposes Android Spatializer (honors silent mode & volume)"
                    } else {
                        "Stereo/mono cue fallback (no spatializer hardware reported)"
                    },
                    icon = Icons.Rounded.VolumeUp,
                    checked = prefs.spatialAudioEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(spatialAudioEnabled = v) } },
                    testTag = "toggle_spatial_audio"
                )
                Text("Cue Volume: ${(prefs.spatialAudioVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                Slider(
                    value = prefs.spatialAudioVolume,
                    onValueChange = { v -> onUpdatePrefs { p -> p.copy(spatialAudioVolume = v) } },
                    valueRange = 0.1f..1.0f
                )
                OutlinedButton(onClick = onTestSpatialCue, modifier = Modifier.fillMaxWidth()) {
                    Text("Test Audio Cue", maxLines = 1)
                }
            }
        }

        // Feature 176 — Audio Device Manager
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = primary)
                        Text(
                            text = "Audio Device Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRefreshAudioDevices,
                        modifier = Modifier.testTag("audio_devices_refresh_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh audio devices", tint = primary)
                    }
                }
                Text(
                    text = audioDeviceStatus.ifBlank { "Lists connected outputs and earbud battery only when exposed by Android. Call routing switches on Android 12+; media A2DP opens system Bluetooth settings." },
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                if (audioDevices.isEmpty()) {
                    Text(
                        text = "No audio output devices reported yet. Tap refresh to scan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        audioDevices.forEach { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(neu.card)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        device.isWireless -> Icons.Rounded.Bluetooth
                                        device.typeLabel.contains("Head", ignoreCase = true) -> Icons.Rounded.Headphones
                                        else -> Icons.Rounded.Speaker
                                    },
                                    contentDescription = null,
                                    tint = if (device.isActiveCommunication) primary else neu.mutedInk
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = neu.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val batteryText = device.batteryPercent?.let { " • $it%" } ?: ""
                                    Text(
                                        text = "${device.typeLabel}$batteryText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = neu.mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (device.isActiveCommunication) {
                                    StatusBadgePill(
                                        label = "Active",
                                        isActive = true,
                                        activeColor = neu.success,
                                        inactiveColor = neu.mutedInk
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { onSelectAudioDevice(device.id) },
                                        modifier = Modifier.testTag("audio_route_${device.id}")
                                    ) {
                                        Text("Route", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier.fillMaxWidth().testTag("audio_open_bt_settings_btn")
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Bluetooth Settings", maxLines = 1)
                }
            }
        }

        // Feature 232 — Lyrics Companion Sync Helper
        item {
            GlassDashboardCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = primary)
                    Text("Lyrics Companion (LRC Sync)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
                Text(
                    text = "Previous: ${lyricSlice.previous ?: "—"}  |  Now: ${lyricSlice.current ?: "—"}  |  Next: ${lyricSlice.upcoming ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.ink
                )
                Text("Manual Sync Offset: ${lrcOffsetMs} ms", style = MaterialTheme.typography.labelSmall, color = neu.mutedInk)
                Slider(
                    value = lrcOffsetMs.toFloat(),
                    onValueChange = { lrcOffsetMs = it.toLong() },
                    valueRange = -4000f..4000f
                )
                OutlinedTextField(
                    value = lrcSample,
                    onValueChange = { lrcSample = it },
                    label = { Text("LRC Timestamped Lyrics Test Buffer") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Feature 241 — Cross-Device Island
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = primary)
                        Text("Cross-Device Island", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                    }
                    StatusBadgePill(label = "Code $pairingCode", isActive = false, activeColor = neu.success, inactiveColor = neu.mutedInk)
                }
                Text(
                    text = "$crossDeviceStatus. Private notification bodies are NEVER synced by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
                OutlinedButton(onClick = onRegeneratePairingCode, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Regenerate Pairing Code", maxLines = 1)
                }
            }
        }
    }
}
