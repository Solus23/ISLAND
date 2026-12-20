package com.example.dynamicisland.ui.preview

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.ui.components.FxEnergyBeam
import com.example.dynamicisland.ui.components.MagicalParticleCanvas
import com.example.dynamicisland.ui.components.animatedFxBorder
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalInset
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.neu

@Composable
fun IslandPreviewStage(
    uiState: IslandUiState,
    prefs: IslandPreferences,
    callbacks: IslandInteractionCallbacks,
    onTapToggleExpand: () -> Unit,
    onLongPressContextMenu: () -> Unit,
    onSwipeSwitchActivity: (Int) -> Unit,
    onSwipeDismiss: () -> Unit,
    onCollapseOutside: () -> Unit,
    compactHeight: Boolean = false,
    accessibilityActionsAvailable: Boolean = false,
    onToggleIdleHub: (Boolean) -> Unit = {},
    onAutoCollapseInteraction: (Boolean) -> Unit = {},
    expansionProgressOverride: Float? = null,
    modifier: Modifier = Modifier
) {
    var brightWallpaper by remember { mutableStateOf(false) }
    val isExpanded = if (expansionProgressOverride != null) {
        expansionProgressOverride > 0.25f
    } else {
        (uiState.displayState == IslandDisplayState.EXPANDED && uiState.primaryActivity != null) ||
            (uiState.isIdleHubOpen && uiState.primaryActivity == null)
    }

    val statusColor = if (brightWallpaper) Color(0xFF111827) else CrystalWhite
    val hintColor = if (brightWallpaper) Color(0xFF374151) else FrostMuted
    val targetStageHeight = if (compactHeight) {
        if (isExpanded) 236.dp else 132.dp
    } else {
        280.dp
    }
    val stageHeight by animateDpAsState(
        targetValue = targetStageHeight,
        animationSpec = AnimationEngine.dpMorphSpec(
            reducedMotion = prefs.reducedMotion,
            speedMultiplier = prefs.animationSpeed,
            dampingRatio = prefs.animationFeel.damping,
            baseStiffness = prefs.animationFeel.stiffness
        ),
        label = "preview_stage_height"
    )

    val neu = MaterialTheme.neu
    val accentColor = remember(prefs.customAccentColorHex, prefs.accentPreset) {
        prefs.customAccentColorHex?.let(LiquidGlassEngine::parseHexColor) ?: Color(prefs.accentPreset.colorHex)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(
                cornerRadius = 28.dp,
                elevation = 10.dp,
                offset = 5.dp,
                baseColor = neu.panel
            )
            .animatedFxBorder(
                cornerRadius = 28.dp,
                fxMode = prefs.fxMode,
                accentColor = accentColor,
                baseBorderColor = neu.border,
                strokeWidth = 1.5.dp,
                intensity = (0.45f + prefs.glowIntensity * 0.55f).coerceIn(0f, 1f),
                reducedMotion = prefs.reducedMotion,
                speedMultiplier = prefs.animationSpeed
            )
            .padding(8.dp)
            .testTag("island_preview_stage")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    if (brightWallpaper) {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFE5EAF3), Color(0xFFD1DBE9))
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                CharcoalInset,
                                Color(0xFF0E1320),
                                AmoledBlack
                            )
                        )
                    }
                )
                .border(1.dp, if (brightWallpaper) Color(0xFFBCC7D8) else CharcoalBorder, RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (prefs.tapOutsideToCollapse) {
                            if (uiState.displayState == IslandDisplayState.EXPANDED || uiState.isIdleHubOpen) {
                                onCollapseOutside()
                            }
                        }
                    }
                )
        ) {
            if (!brightWallpaper) {
                // Lightweight opaque-safe starlight / anime / gaming RGB / bubbly particle backdrop
                MagicalParticleCanvas(
                    fxMode = prefs.fxMode,
                    accentColor = accentColor,
                    reducedMotion = prefs.reducedMotion,
                    speedMultiplier = prefs.animationSpeed,
                    modifier = Modifier.fillMaxSize()
                )
                // Animated energy beam along the preview stage floor (zero blur, zero glass)
                FxEnergyBeam(
                    fxMode = prefs.fxMode,
                    accentColor = accentColor,
                    reducedMotion = prefs.reducedMotion,
                    speedMultiplier = prefs.animationSpeed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter)
                )
            }

            // Minimal status bar markers flanking the live pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "9:41",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.28f))
                )
            }

            // Live Dynamic Island anchored near the top edge (with simulated Infinity-V safe area)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = prefs.topMarginDp.coerceIn(4f, 24f).dp,
                        start = 10.dp,
                        end = 10.dp
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                val previewCutout = remember(prefs.cutoutProfile) {
                    when (prefs.cutoutProfile) {
                        com.example.dynamicisland.domain.model.CutoutProfile.GALAXY_A14_5G ->
                            com.example.dynamicisland.utils.CutoutHelper.galaxyA145gPreset()
                        com.example.dynamicisland.domain.model.CutoutProfile.CENTER_PUNCH_HOLE ->
                            com.example.dynamicisland.utils.CutoutHelper.centerPunchHolePreset()
                        else -> null
                    }
                }
                DynamicIslandView(
                    uiState = uiState,
                    prefs = prefs,
                    callbacks = callbacks,
                    onTapToggleExpand = onTapToggleExpand,
                    onLongPressContextMenu = onLongPressContextMenu,
                    onSwipeSwitchActivity = onSwipeSwitchActivity,
                    onSwipeDismiss = onSwipeDismiss,
                    systemDarkTheme = true,
                    accessibilityActionsAvailable = accessibilityActionsAvailable,
                    onToggleIdleHub = onToggleIdleHub,
                    onAutoCollapseInteraction = onAutoCollapseInteraction,
                    cutoutCalibration = previewCutout,
                    expansionProgressOverride = expansionProgressOverride
                )
            }

            if (compactHeight) {
                IconButton(
                    onClick = { brightWallpaper = !brightWallpaper },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .testTag("toggle_stage_wallpaper_btn")
                ) {
                    Icon(
                        imageVector = if (brightWallpaper) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = if (brightWallpaper) "Switch preview backdrop to dark" else "Switch preview backdrop to light contrast test",
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.live_preview_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = statusColor
                        )
                        Text(
                            text = stringResource(R.string.live_preview_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = hintColor
                        )
                    }

                    IconButton(
                        onClick = { brightWallpaper = !brightWallpaper },
                        modifier = Modifier.testTag("toggle_stage_wallpaper_btn")
                    ) {
                        Icon(
                            imageVector = if (brightWallpaper) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = if (brightWallpaper) "Switch preview backdrop to dark" else "Switch preview backdrop to light contrast test",
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
