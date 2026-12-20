package com.example.dynamicisland.cursor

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.StatusBadgePill
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.neu
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CursorDesignStudioScreen(
    themes: List<CursorThemeConfig>,
    activeTheme: CursorThemeConfig,
    accessibilityReady: Boolean,
    onBack: () -> Unit,
    onSelectTheme: (CursorThemeConfig) -> Unit,
    onUpdateTheme: ((CursorThemeConfig) -> CursorThemeConfig) -> Unit,
    onToggleEffect: (Int) -> Unit,
    onSaveNewTheme: (String) -> Unit,
    onDuplicateTheme: () -> Unit,
    onDeleteTheme: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onExportThemeJson: () -> Unit,
    onProposeFromPrompt: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val neu = MaterialTheme.neu
    var previewMode by remember { mutableStateOf(CursorPreviewMode.MOVE) }
    var selectedGroup by remember { mutableStateOf(CursorEffectGroup.APPEARANCE) }
    var newThemeName by remember { mutableStateOf("") }
    var nlPrompt by remember { mutableStateOf("") }

    val primaryColor = remember(activeTheme.primaryColorHex) {
        LiquidGlassEngine.parseHexColor(activeTheme.primaryColorHex) ?: Color(0xFF38BDF8)
    }
    val secondaryColor = remember(activeTheme.secondaryColorHex) {
        LiquidGlassEngine.parseHexColor(activeTheme.secondaryColorHex) ?: Color(0xFF8B5CF6)
    }

    val groupEffects = remember(selectedGroup) {
        CursorCatalog.allEffects.filter { it.group == selectedGroup }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(neu.base)
            .testTag("cursor_design_studio_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("cursor_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = neu.ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Air Mouse & Cursor Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.ink
                    )
                    Text(
                        text = "All 50 cursor effects (251–300) & custom themes",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.mutedInk
                    )
                }
                StatusBadgePill(
                    label = if (accessibilityReady) "Gesture Ready" else "Preview Only",
                    isActive = accessibilityReady,
                    activeColor = neu.success,
                    inactiveColor = neu.warning
                )
            }
        }

        // Honest hardware/model limitation card
        item {
            GlassDashboardCard {
                Text(
                    text = "Hand-Tracking Engine Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = neu.ink
                )
                Text(
                    text = "Cross-app Accessibility gesture dispatch (tap, drag, Back, Home, Recents) is built in. Live front-camera hand tracking requires an on-device MediaPipe Hand Landmarker model (.task asset), which is not bundled in this build; all 50 cursor visuals and simulated preview modes run live below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        // Live opaque AMOLED simulated cursor preview stage
        item {
            CursorLivePreviewStage(
                theme = activeTheme,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                previewMode = previewMode
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CursorPreviewMode.entries.forEach { mode ->
                    FilterChip(
                        selected = previewMode == mode,
                        onClick = { previewMode = mode },
                        label = { Text(mode.label, maxLines = 1) },
                        modifier = Modifier.testTag("cursor_preview_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Starter & Custom Themes
        item {
            GlassDashboardCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cursor Themes (${themes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                    OutlinedButton(onClick = onExportThemeJson) { Text("Copy JSON", maxLines = 1) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themes.forEach { t ->
                        FilterChip(
                            selected = activeTheme.id == t.id,
                            onClick = { onSelectTheme(t) },
                            label = { Text(t.name, maxLines = 1) },
                            modifier = Modifier.testTag("cursor_theme_${t.id}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newThemeName,
                        onValueChange = { newThemeName = it },
                        placeholder = { Text("Save as custom theme name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (newThemeName.isNotBlank()) {
                            onSaveNewTheme(newThemeName)
                            newThemeName = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save theme", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDuplicateTheme) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate theme", tint = neu.ink)
                    }
                    if (themes.size > 1) {
                        IconButton(onClick = { onDeleteTheme(activeTheme.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete theme", tint = neu.danger)
                        }
                    }
                }
            }
        }

        // AI Natural-Language Cursor Styling
        item {
            GlassDashboardCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Style by Description", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = neu.ink)
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nlPrompt,
                        onValueChange = { nlPrompt = it },
                        placeholder = { Text("e.g. neon blue particle trail ripple") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (nlPrompt.isNotBlank()) {
                                onProposeFromPrompt(nlPrompt)
                                nlPrompt = ""
                            }
                        },
                        enabled = nlPrompt.isNotBlank()
                    ) {
                        Text("Apply", maxLines = 1)
                    }
                }
            }
        }

        // Size, Opacity, Glow, Smoothing, Sensitivity
        item {
            GlassDashboardCard {
                Text("Cursor Physics & Geometry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                Text("Size: ${activeTheme.sizeDp.toInt()} dp  •  Outline: ${"%.1f".format(activeTheme.outlineWidthDp)} dp", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                Slider(
                    value = activeTheme.sizeDp,
                    onValueChange = { v -> onUpdateTheme { it.copy(sizeDp = v) } },
                    valueRange = 14f..48f
                )
                Text("Glow: ${(activeTheme.glowIntensity * 100).toInt()}%  •  Opacity: ${(activeTheme.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                Slider(
                    value = activeTheme.glowIntensity,
                    onValueChange = { v -> onUpdateTheme { it.copy(glowIntensity = v) } },
                    valueRange = 0f..1f
                )
                Text("Smoothing: ${(activeTheme.smoothing * 100).toInt()}%  •  Sensitivity: ${"%.2f".format(activeTheme.sensitivity)}x", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                Slider(
                    value = activeTheme.smoothing,
                    onValueChange = { v -> onUpdateTheme { it.copy(smoothing = v) } },
                    valueRange = 0.1f..0.95f
                )
                Slider(
                    value = activeTheme.sensitivity,
                    onValueChange = { v -> onUpdateTheme { it.copy(sensitivity = v) } },
                    valueRange = 0.5f..2.2f
                )
                Text("Trail Length: ${activeTheme.trailLength}  •  Particles: ${activeTheme.particleCount}", style = MaterialTheme.typography.labelSmall, color = neu.ink)
                Slider(
                    value = activeTheme.trailLength.toFloat(),
                    onValueChange = { v -> onUpdateTheme { it.copy(trailLength = v.toInt()) } },
                    valueRange = 0f..20f
                )
            }
        }

        // All 50 Effects Selector (251–300)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CursorEffectGroup.entries.forEach { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(grp.label, maxLines = 1) },
                        modifier = Modifier.testTag("cursor_group_${grp.name.lowercase()}")
                    )
                }
            }
        }

        items(groupEffects, key = { it.code }) { fx ->
            val enabled = activeTheme.enabledEffects.contains(fx.code)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(neu.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("cursor_effect_${fx.code}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = enabled,
                    onCheckedChange = { onToggleEffect(fx.code) }
                )
                Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(fx.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = neu.ink)
                        Text("#${fx.code}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(fx.description, style = MaterialTheme.typography.bodySmall, color = neu.mutedInk)
                }
            }
        }

        // Gesture Mappings summary
        item {
            GlassDashboardCard {
                Text("Default Air Mouse Gesture Map", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = neu.ink)
                activeTheme.gestureMappings.forEach { (gesture, action) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(gesture.label, style = MaterialTheme.typography.bodySmall, color = neu.ink)
                        Text(action.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.fillMaxWidth().testTag("cursor_reset_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Cursor Defaults", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CursorLivePreviewStage(
    theme: CursorThemeConfig,
    primaryColor: Color,
    secondaryColor: Color,
    previewMode: CursorPreviewMode
) {
    val infinite = rememberInfiniteTransition(label = "cursor_stage")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (theme.reducedMotion) 2800 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cursor_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AmoledBlack)
            .border(1.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val angle = t * Math.PI * 2
            val cx = size.width / 2f + when (previewMode) {
                CursorPreviewMode.STATIC, CursorPreviewMode.HOVER, CursorPreviewMode.CLICK, CursorPreviewMode.DOUBLE_CLICK -> 0f
                CursorPreviewMode.SCROLL -> 0f
                else -> cos(angle).toFloat() * (size.width * 0.28f)
            }
            val cy = size.height / 2f + when (previewMode) {
                CursorPreviewMode.STATIC, CursorPreviewMode.HOVER, CursorPreviewMode.CLICK, CursorPreviewMode.DOUBLE_CLICK -> 0f
                CursorPreviewMode.SCROLL -> sin(angle).toFloat() * (size.height * 0.28f)
                else -> sin(angle * 2).toFloat() * (size.height * 0.20f)
            }

            // Motion trail / particle trail
            if (!theme.reducedMotion && (theme.enabledEffects.contains(264) || theme.enabledEffects.contains(265))) {
                val steps = theme.trailLength.coerceIn(0, 16)
                for (i in 1..steps) {
                    val back = angle - i * 0.08
                    val tx = size.width / 2f + cos(back).toFloat() * (size.width * 0.28f)
                    val ty = size.height / 2f + sin(back * 2).toFloat() * (size.height * 0.20f)
                    val alpha = ((1f - i.toFloat() / (steps + 1)) * 0.55f).coerceIn(0f, 0.55f)
                    drawCircle(
                        color = secondaryColor.copy(alpha = alpha),
                        radius = (theme.sizeDp * 0.16f).dp.toPx() * (1f - i.toFloat() / (steps + 2)),
                        center = Offset(tx, ty)
                    )
                }
            }

            // Click / double-click / gesture ring (zero blur, crisp vector strokes)
            if (previewMode == CursorPreviewMode.CLICK || previewMode == CursorPreviewMode.DOUBLE_CLICK || theme.enabledEffects.contains(271)) {
                val r = theme.sizeDp.dp.toPx() * (0.55f + t * 1.15f)
                drawCircle(
                    color = primaryColor.copy(alpha = (1f - t) * 0.7f * theme.glowIntensity),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            if (previewMode == CursorPreviewMode.DOUBLE_CLICK || theme.enabledEffects.contains(276)) {
                val t2 = (t + 0.5f) % 1f
                drawCircle(
                    color = secondaryColor.copy(alpha = (1f - t2) * 0.65f),
                    radius = theme.sizeDp.dp.toPx() * (0.45f + t2 * 1.1f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Galaxy orbital ring (#258) or loading orbit (#285)
            if (theme.appearanceCode == 258 || theme.enabledEffects.contains(285)) {
                val orbitR = theme.sizeDp.dp.toPx() * 0.9f
                val ox = cx + cos(angle * 2).toFloat() * orbitR
                val oy = cy + sin(angle * 2).toFloat() * orbitR
                drawCircle(primaryColor.copy(alpha = 0.35f), orbitR, Offset(cx, cy), style = Stroke(1.dp.toPx()))
                drawCircle(secondaryColor, 3.dp.toPx(), Offset(ox, oy))
            }

            // Cursor body based on selected appearance (251–260)
            val s = theme.sizeDp.dp.toPx()
            when (theme.appearanceCode) {
                259 -> {
                    drawCircle(primaryColor.copy(alpha = theme.opacity), s * 0.36f, Offset(cx, cy))
                    drawCircle(Color.White, s * 0.36f, Offset(cx, cy), style = Stroke(theme.outlineWidthDp.dp.toPx()))
                }
                254 -> {
                    drawRect(
                        color = primaryColor.copy(alpha = theme.opacity),
                        topLeft = Offset(cx - s * 0.25f, cy - s * 0.25f),
                        size = androidx.compose.ui.geometry.Size(s * 0.5f, s * 0.5f)
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(cx - s * 0.25f, cy - s * 0.25f),
                        size = androidx.compose.ui.geometry.Size(s * 0.5f, s * 0.5f),
                        style = Stroke(1.6.dp.toPx())
                    )
                }
                else -> {
                    val arrow = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx, cy + s * 0.85f)
                        lineTo(cx + s * 0.24f, cy + s * 0.62f)
                        lineTo(cx + s * 0.58f, cy + s * 0.58f)
                        close()
                    }
                    drawPath(arrow, color = primaryColor.copy(alpha = theme.opacity * 0.82f))
                    drawPath(
                        arrow,
                        color = if (theme.appearanceCode == 253) Color.White else secondaryColor,
                        style = Stroke(width = theme.outlineWidthDp.dp.toPx())
                    )
                }
            }
        }
        Text(
            text = "${previewMode.label} Preview • #${theme.appearanceCode}",
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
        )
    }
}
