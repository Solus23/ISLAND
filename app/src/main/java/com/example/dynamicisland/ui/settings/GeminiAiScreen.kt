package com.example.dynamicisland.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.dynamicisland.ai.AiActionLogItem
import com.example.dynamicisland.ai.AiProvider
import com.example.dynamicisland.ai.AiProviderUtils
import com.example.dynamicisland.ai.DiscoveredAiModel
import com.example.dynamicisland.ai.GeminiAgentUiState
import com.example.dynamicisland.ai.GeminiRestClient
import com.example.dynamicisland.ai.ModelTestResult
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.neu

private enum class ModelFilter(val label: String) {
    ALL("All"),
    FREE("Free"),
    LIVE("Live"),
    TESTED_OK("Tested OK")
}

@Composable
fun GeminiAiScreen(
    prefs: IslandPreferences,
    activeProvider: AiProvider,
    configuredProviders: Set<AiProvider>,
    hasGeminiKey: Boolean,
    agentState: GeminiAgentUiState,
    hasSavedKey: Boolean,
    maskedKeySuffix: String,
    isValidatingKey: Boolean,
    keyValidationMessage: String?,
    discoveredModels: List<DiscoveredAiModel>,
    isLoadingModels: Boolean,
    modelsError: String?,
    modelTestResults: Map<String, ModelTestResult>,
    testingModelId: String?,
    wakeWordRunning: Boolean,
    onBack: () -> Unit,
    onSelectProvider: (AiProvider) -> Unit,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onRefreshModels: (String) -> Unit,
    onSelectModel: (AiProvider, String) -> Unit,
    onTestModel: (String, String, Boolean) -> Unit,
    onTestBatch: (List<String>, String) -> Unit,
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

    val providerModelsMap = remember(prefs.aiProviderModelsJson) {
        AiProviderUtils.decodeProviderModels(prefs.aiProviderModelsJson)
    }
    val selectedModel = remember(activeProvider, providerModelsMap, prefs.aiAgentModel) {
        providerModelsMap[activeProvider.id]?.takeIf { it.isNotBlank() }
            ?: if (activeProvider == AiProvider.GEMINI) prefs.aiAgentModel.ifBlank { activeProvider.defaultModel }
            else activeProvider.defaultModel
    }

    var keyInput by remember(activeProvider) { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var customUrlInput by remember(prefs.aiCustomBaseUrl) { mutableStateOf(prefs.aiCustomBaseUrl) }
    var promptInput by remember { mutableStateOf("") }
    var manualModelInput by remember(activeProvider, selectedModel) { mutableStateOf(selectedModel) }
    var liveModelInput by remember(prefs.aiLiveModel) { mutableStateOf(prefs.aiLiveModel) }
    var wakePhraseInput by remember(prefs.wakePhrase) { mutableStateOf(prefs.wakePhrase) }
    var modelSearchQuery by remember(activeProvider) { mutableStateOf("") }
    var modelFilter by remember(activeProvider) { mutableStateOf(ModelFilter.ALL) }
    var showAllModels by remember(activeProvider) { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeProvider, hasSavedKey) {
        if (hasSavedKey && discoveredModels.isEmpty() && !isLoadingModels && modelsError == null) {
            onRefreshModels("")
        }
    }

    val customUrlValidation = remember(activeProvider, customUrlInput) {
        if (activeProvider == AiProvider.CUSTOM && customUrlInput.isNotBlank()) {
            AiProviderUtils.validateAndNormalizeBaseUrl(AiProvider.CUSTOM, customUrlInput).exceptionOrNull()?.message
        } else {
            null
        }
    }

    val filteredModels = remember(discoveredModels, modelSearchQuery, modelFilter, modelTestResults) {
        val q = modelSearchQuery.trim().lowercase()
        discoveredModels.filter { m ->
            val matchesQuery = q.isEmpty() ||
                m.id.lowercase().contains(q) ||
                m.displayName.lowercase().contains(q) ||
                m.ownedBy.lowercase().contains(q)
            val matchesFilter = when (modelFilter) {
                ModelFilter.ALL -> true
                ModelFilter.FREE -> m.isFree
                ModelFilter.LIVE -> m.isLiveCapable
                ModelFilter.TESTED_OK -> modelTestResults[m.id]?.ok == true
            }
            matchesQuery && matchesFilter
        }
    }

    val visibleModels = remember(filteredModels, showAllModels) {
        if (showAllModels || filteredModels.size <= 16) filteredModels else filteredModels.take(16)
    }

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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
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
                        text = "AI Providers & Agent",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "${activeProvider.displayName} • ${configuredProviders.size} key${if (configuredProviders.size == 1) "" else "s"} saved",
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

        // Provider Selector Strip
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose AI Provider",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = neu.ink
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(AiProvider.entries, key = { it.id }) { provider ->
                            val isSelected = provider == activeProvider
                            val hasKey = configuredProviders.contains(provider)
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectProvider(provider) },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (hasKey) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(neu.success)
                                            )
                                        }
                                        Text(provider.shortLabel, maxLines = 1)
                                    }
                                },
                                modifier = Modifier.testTag("ai_provider_chip_${provider.id.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = "Active: ${activeProvider.displayName} (${activeProvider.keySourceHint})",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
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
                            text = "${activeProvider.displayName} API Key",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = neu.ink
                        )
                    }
                    Text(
                        text = "Encrypted on-device with Android Keystore AES-GCM and sent only over HTTPS to ${activeProvider.displayName}. Never exported in backups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                    if (activeProvider == AiProvider.CUSTOM) {
                        OutlinedTextField(
                            value = customUrlInput,
                            onValueChange = {
                                customUrlInput = it
                                onUpdatePrefs { p -> p.copy(aiCustomBaseUrl = it.trim()) }
                            },
                            label = { Text("Base URL (e.g. https://api.example.com/v1)") },
                            singleLine = true,
                            isError = customUrlValidation != null,
                            supportingText = customUrlValidation?.let { msg ->
                                { Text(msg, color = neu.danger) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_custom_base_url_input")
                        )
                    }
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = {
                            Text(
                                if (hasSavedKey) "Replace saved key ($maskedKeySuffix)"
                                else "Paste ${activeProvider.shortLabel} key (${activeProvider.keyHint})"
                            )
                        },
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
                        val isOk = keyValidationMessage.startsWith("Key valid") ||
                            keyValidationMessage.startsWith("Key encrypted")
                        Text(
                            text = keyValidationMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOk) neu.success else neu.danger
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (keyInput.isNotBlank()) {
                                    onSaveApiKey(keyInput)
                                    keyInput = ""
                                }
                            },
                            enabled = keyInput.isNotBlank() && customUrlValidation == null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_save_key_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save & Load", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onRefreshModels(keyInput) },
                            enabled = !isLoadingModels && customUrlValidation == null && (keyInput.isNotBlank() || hasSavedKey),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_load_models_btn")
                        ) {
                            if (isLoadingModels) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Models", maxLines = 1)
                            }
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
                    OutlinedButton(
                        onClick = { onTestModel(selectedModel, keyInput, false) },
                        enabled = !isValidatingKey && selectedModel.isNotBlank() && customUrlValidation == null && (keyInput.isNotBlank() || hasSavedKey),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_validate_key_btn")
                    ) {
                        if (isValidatingKey && testingModelId == selectedModel) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Testing $selectedModel…", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("One-Tap Test: ${selectedModel.ifBlank { "select model" }}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Dynamic Models Explorer Card (header + search + filters)
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Models for ${activeProvider.shortLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = neu.ink
                            )
                            Text(
                                text = when {
                                    isLoadingModels -> "Fetching available models from your API key…"
                                    discoveredModels.isNotEmpty() -> "${discoveredModels.size} models available • tap to select or test"
                                    hasSavedKey -> "Tap refresh to fetch models for this key"
                                    else -> "Add an API key above to load its real models"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = neu.mutedInk
                            )
                        }
                        IconButton(
                            onClick = { onRefreshModels(keyInput) },
                            enabled = !isLoadingModels && (keyInput.isNotBlank() || hasSavedKey),
                            modifier = Modifier.testTag("ai_refresh_models_icon_btn")
                        ) {
                            if (isLoadingModels) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh models", tint = primary)
                            }
                        }
                    }

                    if (!modelsError.isNullOrBlank()) {
                        Text(
                            text = modelsError,
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.danger
                        )
                    }

                    if (discoveredModels.isNotEmpty()) {
                        OutlinedTextField(
                            value = modelSearchQuery,
                            onValueChange = { modelSearchQuery = it },
                            placeholder = { Text("Search ${discoveredModels.size} models…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_model_search_input")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ModelFilter.entries) { filter ->
                                val showChip = when (filter) {
                                    ModelFilter.LIVE -> activeProvider == AiProvider.GEMINI
                                    ModelFilter.FREE -> discoveredModels.any { it.isFree } || modelFilter == ModelFilter.FREE
                                    else -> true
                                }
                                if (showChip) {
                                    FilterChip(
                                        selected = modelFilter == filter,
                                        onClick = { modelFilter = filter },
                                        label = { Text(filter.label, maxLines = 1) },
                                        modifier = Modifier.testTag("ai_model_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        val testableIds = remember(filteredModels) {
                            filteredModels.filter { it.supportsGenerate }.take(5).map { it.id }
                        }
                        if (testableIds.size > 1) {
                            val okCount = modelTestResults.values.count { it.ok }
                            val failCount = modelTestResults.values.count { !it.ok }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (modelTestResults.isEmpty()) "One-tap batch test:"
                                    else "Tested: $okCount OK • $failCount failed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neu.mutedInk
                                )
                                OutlinedButton(
                                    onClick = { onTestBatch(testableIds, keyInput) },
                                    enabled = !isValidatingKey,
                                    modifier = Modifier.testTag("ai_test_top_models_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Top ${testableIds.size}", maxLines = 1)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = manualModelInput,
                        onValueChange = {
                            manualModelInput = it
                            if (it.isNotBlank()) onSelectModel(activeProvider, it)
                        },
                        label = { Text("Selected / custom model ID") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_agent_model_input")
                    )

                    if (activeProvider == AiProvider.GEMINI) {
                        OutlinedTextField(
                            value = liveModelInput,
                            onValueChange = {
                                liveModelInput = it
                                onUpdatePrefs { p -> p.copy(aiLiveModel = it.ifBlank { GeminiRestClient.DEFAULT_LIVE_MODEL }) }
                            },
                            label = { Text("Gemini Live WebSocket model") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_live_model_input")
                        )
                    }
                }
            }
        }

        // Dynamic Model Rows (each with select + one-tap Test)
        if (visibleModels.isNotEmpty()) {
            items(visibleModels, key = { "${activeProvider.id}:${it.id}" }) { model ->
                ModelSelectionRow(
                    model = model,
                    isSelected = model.id == selectedModel,
                    isTesting = testingModelId == model.id,
                    testResult = modelTestResults[model.id],
                    onSelect = {
                        onSelectModel(activeProvider, model.id)
                        manualModelInput = model.id
                        if (activeProvider == AiProvider.GEMINI && model.isLiveCapable && !model.supportsGenerate) {
                            liveModelInput = model.id
                            onUpdatePrefs { p -> p.copy(aiLiveModel = model.id) }
                        }
                    },
                    onTest = {
                        onTestModel(model.id, keyInput, model.isLiveCapable && !model.supportsGenerate)
                    }
                )
            }
            if (filteredModels.size > 16) {
                item {
                    OutlinedButton(
                        onClick = { showAllModels = !showAllModels },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_toggle_all_models_btn")
                    ) {
                        Text(
                            if (showAllModels) "Show fewer models"
                            else "Show all ${filteredModels.size} matching models"
                        )
                    }
                }
            }
        }

        // Voice Agent, Text Prompt & Gemini Live Talking / Vision
        item {
            GlassDashboardCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary)
                        Text(
                            text = "Voice Tasks & Live Session",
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
                            enabled = hasGeminiKey,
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
                            enabled = hasGeminiKey,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_open_live_vision_btn")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Live Vision", maxLines = 1)
                        }
                    }
                    if (!hasGeminiKey) {
                        Text(
                            text = "Live Talk & Live Vision stream over Gemini WebSockets. Save a Google Gemini key to enable them. Push-to-Talk and text prompts work with ${activeProvider.shortLabel}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.mutedInk
                        )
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
                                agentState.isThinking -> "Running via ${activeProvider.shortLabel}…"
                                else -> "Push-to-Talk (${activeProvider.shortLabel})"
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
                        subtitle = "Read AI task confirmations aloud via TTS",
                        icon = Icons.Rounded.VolumeUp,
                        checked = prefs.aiSpeakReplies,
                        onCheckedChange = { v -> onUpdatePrefs { p -> p.copy(aiSpeakReplies = v) } },
                        testTag = "toggle_ai_speak_replies"
                    )
                    ToggleSettingRow(
                        title = "Notification Actions",
                        subtitle = "Allow the active AI model to read & reply to notifications",
                        icon = Icons.Rounded.AutoAwesome,
                        checked = prefs.aiAllowNotifActions,
                        onCheckedChange = { v -> onUpdatePrefs { p -> p.copy(aiAllowNotifActions = v) } },
                        testTag = "toggle_ai_notif_actions"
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
private fun ModelSelectionRow(
    model: DiscoveredAiModel,
    isSelected: Boolean,
    isTesting: Boolean,
    testResult: ModelTestResult?,
    onSelect: () -> Unit,
    onTest: () -> Unit
) {
    val neu = MaterialTheme.neu
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = when {
        isSelected -> primary
        testResult?.ok == true -> neu.success.copy(alpha = 0.5f)
        testResult?.ok == false -> neu.danger.copy(alpha = 0.5f)
        else -> neu.border
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(width = if (isSelected) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("ai_model_row_${model.id}"),
        color = if (isSelected) primary.copy(alpha = 0.08f) else neu.card,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected model",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = model.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = neu.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = model.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (model.isFree) {
                        ModelTag(label = "FREE", color = neu.success)
                    }
                    if (model.isLiveCapable) {
                        ModelTag(label = "LIVE", color = primary)
                    }
                    model.contextLength?.let { ctx ->
                        val label = if (ctx >= 1000) "${ctx / 1000}K" else "$ctx"
                        ModelTag(label = label, color = neu.mutedInk)
                    }
                    if (model.ownedBy.isNotBlank()) {
                        Text(
                            text = model.ownedBy,
                            style = MaterialTheme.typography.labelSmall,
                            color = neu.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (testResult != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (testResult.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (testResult.ok) neu.success else neu.danger,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = testResult.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (testResult.ok) neu.success else neu.danger,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onTest,
                enabled = !isTesting,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.testTag("ai_test_model_btn_${model.id}")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Test", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ModelTag(label: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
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
        if (entry.providerLabel.isNotBlank()) {
            Text(
                text = entry.providerLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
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
