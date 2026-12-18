package com.example.dynamicisland.ui.preview

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dynamicisland.domain.model.IslandDisplayState
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.IslandStylePreset
import com.example.dynamicisland.domain.model.IslandUiState
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.ui.components.neuInset
import com.example.dynamicisland.ui.components.neuRaised
import com.example.dynamicisland.ui.island.DynamicIslandView
import com.example.dynamicisland.ui.island.IslandInteractionCallbacks
import com.example.ui.theme.CrystalWhite
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted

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
    modifier: Modifier = Modifier
) {
    var brightWallpaper by remember { mutableStateOf(false) }
    val isExpanded = uiState.displayState == IslandDisplayState.EXPANDED && uiState.primaryActivity != null
    val shouldBlurBackdrop = isExpanded && prefs.enableBackdropBlur && prefs.stylePreset != IslandStylePreset.AMOLED

    val blurRadius by animateFloatAsState(
        targetValue = if (shouldBlurBackdrop) 22f else 0f,
        animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
        label = "stage_backdrop_blur"
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.5f) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect
                .createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    val statusColor = if (brightWallpaper) SlateInk else CrystalWhite
    val hintColor = if (brightWallpaper) SlateMuted else FrostMuted
    val stageHeight = if (compactHeight) {
        if (isExpanded) 232.dp else 156.dp
    } else {
        276.dp
    }

    // Raised outer tactile phone bezel framing a recessed viewport
    Box(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 32.dp, elevation = 13.dp, offset = 6.dp)
            .padding(8.dp)
            .testTag("island_preview_stage")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .neuInset(cornerRadius = 25.dp, depth = 5.dp)
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeight)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (brightWallpaper) Color(0xFFDCE8FA) else Color(0xFF06080F))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (uiState.displayState == IslandDisplayState.EXPANDED) {
                                onCollapseOutside()
                            }
                        }
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize().then(blurModifier)) {
                    if (brightWallpaper) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFC9E4FF),
                                            Color(0xFFE6DBFF),
                                            Color(0xFFFFDFEB),
                                            Color(0xFFD6F4F0)
                                        )
                                    )
                                )
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_liquid_glass),
                            contentDescription = stringResource(R.string.live_preview_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            alpha = 0.80f
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x88040508),
                                            Color(0x22040508),
                                            Color(0xCC040508)
                                        )
                                    )
                                )
                        )
                    }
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
                        color = statusColor.copy(alpha = 0.84f)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.24f))
                    )
                }

                // Live Dynamic Island anchored near the top edge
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
                    DynamicIslandView(
                        uiState = uiState,
                        prefs = prefs,
                        callbacks = callbacks,
                        onTapToggleExpand = onTapToggleExpand,
                        onLongPressContextMenu = onLongPressContextMenu,
                        onSwipeSwitchActivity = onSwipeSwitchActivity,
                        onSwipeDismiss = onSwipeDismiss,
                        systemDarkTheme = !brightWallpaper,
                        accessibilityActionsAvailable = accessibilityActionsAvailable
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
                            contentDescription = if (brightWallpaper) "Switch preview to dark wallpaper" else "Switch preview to bright wallpaper",
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, bottom = 8.dp),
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
                                contentDescription = if (brightWallpaper) "Switch preview to dark wallpaper" else "Switch preview to bright wallpaper",
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
