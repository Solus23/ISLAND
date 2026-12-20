package com.example.dynamicisland.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.dynamicisland.ai.AiActionLogItem
import com.example.dynamicisland.ai.GeminiAgentUiState
import com.example.dynamicisland.ai.GeminiRestClient
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.neu

@Composable
fun GeminiAiScreen(
    prefs: IslandPreferences,
    agentState: GeminiAgentUiState,
    hasSavedKey: Boolean,
    maskedKeySuffix: String,
    isValidatingKey: Boolean,
    keyValidationMessage: String?,
    wakeWordRunning: Boolean,
    onBack: () -> Unit,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onValidateApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onStartVoicePrompt: () -> Unit,
    onSubmitTextPrompt: (String) -> Unit,
    onOpenLiveVoice: () -> Unit,
    onOpenLiveVision: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary

    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var promptInput by remember { mutableStateOf("") }
    var agentModelInput by remember(prefs.aiAgentModel) { mutableStateOf(prefs.aiAgentModel) }
    var liveModelInput by remember(prefs.aiLiveModel) { mutableStateOf(prefs.aiLiveModel) }
    var wakePhraseInput by remember(prefs.wakePhrase) { mutableStateOf(prefs.wakePhrase) }

    var pendingAction by remember { mutableStateOf<String?>(null) }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            when (pendingAction) {
                "voice" -> onStartVoicePrompt()
                "live" -> onOpenLiveVoice()
                "wake" -> onToggleWakeWord(true)
            }
        }
        pendingAction = null
    }

    val visionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true
        val camOk = grants[Manifest.permission.CAMERA] == true
        if (micOk && camOk) {
            onOpenLiveVision()
        }
    }

    fun ensureAudioThen(actionTag: String, block: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            block()
        } else {
            pendingAction = actionTag
            audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun ensureVisionThenOpen() {
        val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val camOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (micOk && camOk) {
            onOpenLiveVision()
        } else {
            visionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(neu.base)
            .testTag("gemini_ai_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ai_screen_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = neu.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gemini AI Agent",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "Voice tasks, wake word & Live Vision",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                StatusBadgePill(
                    label = if (hasSavedKey) "Key $maskedKeySuffix" else "No Key",
                    isActive = hasSavedKey,
                    activeColor = neu.success,
                    inactiveColor = neu.danger
                )
            }
        }

        // Encrypted BYO API Key card
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = primary)
                        Text(
                            text = "Your Gemini API Key",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.ink
                        )
                    }
                    Text(
                        text = "Encrypted on-device with Android Keystore AES-GCM and sent directly only to Google's Gemini API. Never exported in backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text(if (hasSavedKey) "Replace saved key ($maskedKeySuffix)" else "Paste Gemini API key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showKey = !showKey },
                                modifier = Modifier.testTag("ai_key_visibility_btn")
                            ) {
                                Icon(
                                    imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKey) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_api_key_input")
                    )
                    if (!keyValidationMessage.isNullOrBlank()) {
                        Text(
                            text = keyValidationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (keyValidationMessage.startsWith("Key valid")) neu.success else neu.danger
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onValidateApiKey(keyInput) },
                            enabled = !isValidatingKey && (keyInput.isNotBlank() || hasSavedKey),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_validate_key_btn")
                        ) {
                            if (isValidatingKey) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Validate", maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                if (keyInput.isNotBlank()) {
                                    onSaveApiKey(keyInput)
                                    keyInput = ""
                                }
                            },
                            enabled = keyInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_save_key_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", maxLines = 1)
                        }
                        if (hasSavedKey) {
                            IconButton(
                                onClick = onClearApiKey,
                                modifier = Modifier.testTag("ai_clear_key_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear saved API key",
                                    tint = neu.danger
                                )
                            }
                        }
                    }
                }
            }
        }

        // Launch Gemini Live Talking & Vision
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary)
                        Text(
                            text = "Gemini Live & Voice Agent",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.ink
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ensureAudioThen("live", onOpenLiveVoice) },
                            enabled = hasSavedKey,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_open_live_voice_btn")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Talk", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { ensureVisionThenOpen() },
                            enabled = hasSavedKey,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_open_live_vision_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Vision", maxLines = 1)
                        }
                    }
                    FilledTonalButton(
                        onClick = { ensureAudioThen("voice", onStartVoicePrompt) },
                        enabled = hasSavedKey && !agentState.isListening && !agentState.isThinking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_push_to_talk_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                agentState.isListening -> "Listening…"
                                agentState.isThinking -> "Running task…"
                                else -> "Push-to-Talk Task"
                            },
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            placeholder = { Text("e.g. Set a 2 minute timer") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_text_prompt_input")
                        )
                        IconButton(
                            onClick = {
                                if (promptInput.isNotBlank()) {
                                    onSubmitTextPrompt(promptInput)
                                    promptInput = ""
                                }
                            },
                            enabled = hasSavedKey && promptInput.isNotBlank(),
                            modifier = Modifier.testTag("ai_send_prompt_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send prompt",
                                tint = primary
                            )
                        }
                    }
                    if (!agentState.lastError.isNullOrBlank()) {
                        Text(
                            text = agentState.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.danger
                        )
                    }
                }
            }
        }

        // Wake Word & Preferences
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleSettingRow(
                        title = "Wake Word Listener",
                        subtitle = if (wakeWordRunning) "Listening in foreground for \"${prefs.wakePhrase}\"" else "Optional foreground mic listener with persistent notification",
                        icon = Icons.Rounded.Mic,
                        checked = prefs.wakeWordEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                ensureAudioThen("wake") { onToggleWakeWord(true) }
                            } else {
                                onToggleWakeWord(false)
                            }
                        },
                        testTag = "toggle_ai_wake_word"
                    )
                    OutlinedTextField(
                        value = wakePhraseInput,
                        onValueChange = {
                            wakePhraseInput = it
                            onUpdatePrefs { p -> p.copy(wakePhrase = it.ifBlank { "Hey Island" }) }
                        },
                        label = { Text("Wake phrase") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_wake_phrase_input")
                    )
                    ToggleSettingRow(
                        title = "Speak Task Replies",
                        subtitle = "Read Gemini task confirmations aloud via TTS",
                        icon = Icons.Rounded.VolumeUp,
                        checked = prefs.aiSpeakReplies,
                        onCheckedChange = { v -> onUpdatePrefs { p -> p.copy(aiSpeakReplies = v) } },
                        testTag = "toggle_ai_speak_replies"
                    )
                    ToggleSettingRow(
                        title = "Notification Actions",
                        subtitle = "Allow Gemini to read & reply to active notifications",
                        icon = Icons.Rounded.AutoAwesome,
                        checked = prefs.aiAllowNotifActions,
                        onCheckedChange = { v -> onUpdatePrefs { p -> p.copy(aiAllowNotifActions = v) } },
                        testTag = "toggle_ai_notif_actions"
                    )
                }
            }
        }

        // Model selection card
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Gemini Models",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = neu.ink
                    )
                    OutlinedTextField(
                        value = agentModelInput,
                        onValueChange = {
                            agentModelInput = it
                            onUpdatePrefs { p -> p.copy(aiAgentModel = it.ifBlank { GeminiRestClient.DEFAULT_AGENT_MODEL }) }
                        },
                        label = { Text("Agent REST model") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_agent_model_input")
                    )
                    OutlinedTextField(
                        value = liveModelInput,
                        onValueChange = {
                            liveModelInput = it
                            onUpdatePrefs { p -> p.copy(aiLiveModel = it.ifBlank { GeminiRestClient.DEFAULT_LIVE_MODEL }) }
                        },
                        label = { Text("Live WebSocket model") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_live_model_input")
                    )
                }
            }
        }

        // Action log
        if (agentState.actionLog.isNotEmpty()) {
            item {
                Text(
                    text = "Recent AI Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = neu.ink
                )
            }
            items(agentState.actionLog) { entry ->
                AiLogCard(entry = entry)
            }
        }
    }
}

@Composable
private fun AiLogCard(entry: AiActionLogItem) {
    val neu = MaterialTheme.neu
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(neu.card)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = entry.prompt,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = neu.ink
        )
        Text(
            text = entry.reply,
            style = MaterialTheme.typography.bodySmall,
            color = if (entry.isError) neu.danger else neu.mutedInk
        )
        if (entry.tools.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Actions: ${entry.tools.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
