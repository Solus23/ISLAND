package com.example.dynamicisland.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.dynamicisland.domain.model.AppFontPack
import com.example.dynamicisland.domain.model.AppIntroStyle
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.ui.components.GlassDashboardCard
import com.example.dynamicisland.ui.components.NeumorphicPillButton
import com.example.dynamicisland.ui.components.ToggleSettingRow
import com.example.ui.theme.displayFamily
import com.example.ui.theme.monoFamily
import com.example.ui.theme.neu
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Unskippable full-screen zero-blur 60fps movie-style app opening animation supporting 6 distinct
 * cinematic scenes: Cyber Slash, Neon Overdrive, Anime Burst, Mecha Boot, Hyper Warp, and Shadow Eclipse.
 * Blocks both touch pass-through and system Back presses until the full sequence completes.
 */
@Composable
fun AppIntroOverlay(
    style: AppIntroStyle,
    fontPack: AppFontPack,
    reducedMotion: Boolean,
    replayKey: Int,
    holdOnLastFrame: Boolean = false,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Non-skippable: absorb system Back button/gesture while the intro plays.
    BackHandler(enabled = true) {}

    val palette = remember(style) { paletteFor(style) }
    val timeline = remember(replayKey) { Animatable(0f) }

    LaunchedEffect(replayKey, reducedMotion, style, holdOnLastFrame) {
        if (holdOnLastFrame) {
            val animMs = if (reducedMotion) 1200 else 4600
            timeline.snapTo(0f)
            timeline.animateTo(
                targetValue = 0.78f,
                animationSpec = tween(durationMillis = animMs, easing = LinearEasing)
            )
            // Stop cleanly on the final climax frame before instant 0ms handoff to the loading screen.
            kotlinx.coroutines.delay(if (reducedMotion) 300L else 400L)
            onFinished()
        } else {
            val totalMs = if (reducedMotion) 1200 else 5000
            timeline.snapTo(0f)
            timeline.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = totalMs, easing = LinearEasing)
            )
            onFinished()
        }
    }

    val t = timeline.value
    val showVortexBackdrop = style == AppIntroStyle.CYBER_SLASH || style == AppIntroStyle.ANIME_BURST

    val heroArtAlpha = when {
        !showVortexBackdrop -> 0f
        reducedMotion -> smoothstep(0.0f, 0.25f, t) * (if (holdOnLastFrame) 1f else 1f - smoothstep(0.75f, 1.0f, t)) * 0.72f
        else -> smoothstep(0.18f, 0.36f, t) * (if (holdOnLastFrame) 1f else 1f - smoothstep(0.84f, 1.0f, t)) * 0.90f
    }
    val heroScale = if (reducedMotion) 1f else {
        0.74f + 0.34f * easeOutCubic(segment(t, 0.16f, 0.88f)) + (if (holdOnLastFrame) 0f else 0.08f * smoothstep(0.84f, 1.0f, t))
    }
    val heroRotation = if (reducedMotion) 0f else (-14f * (1f - easeOutCubic(segment(t, 0.16f, 0.64f))))

    val overlayExitAlpha = if (holdOnLastFrame) 1f else 1f - smoothstep(0.92f, 1.0f, t)
    val overlayExitScale = if (reducedMotion || holdOnLastFrame) 1f else 1f + 0.04f * smoothstep(0.92f, 1.0f, t)

    val shakeStrength = if (reducedMotion) 0f else when (style) {
        AppIntroStyle.CYBER_SLASH -> {
            val s = segment(t, 0.15f, 0.32f)
            if (s > 0f && s < 1f) (1f - s) * 14f else 0f
        }
        AppIntroStyle.ANIME_BURST -> {
            val s = segment(t, 0.24f, 0.44f)
            if (s > 0f && s < 1f) (1f - s) * 18f else 0f
        }
        AppIntroStyle.MECHA_BOOT -> {
            val s = segment(t, 0.24f, 0.36f)
            if (s > 0f && s < 1f) (1f - s) * 10f else 0f
        }
        else -> 0f
    }
    val shakeX = sin(t * 210f) * shakeStrength
    val shakeY = cos(t * 175f) * shakeStrength * 0.7f

    val impactFlashAlpha = if (reducedMotion) 0f else when (style) {
        AppIntroStyle.CYBER_SLASH -> {
            val f1 = (1f - abs(t - 0.19f) / 0.045f).coerceIn(0f, 1f)
            val f2 = (1f - abs(t - 0.45f) / 0.035f).coerceIn(0f, 1f) * 0.55f
            max(f1 * 0.58f, f2)
        }
        AppIntroStyle.ANIME_BURST -> (1f - abs(t - 0.25f) / 0.05f).coerceIn(0f, 1f) * 0.72f
        else -> 0f
    }

    val pillEnter = easeOutBack(segment(t, if (reducedMotion) 0.05f else 0.44f, if (reducedMotion) 0.45f else 0.66f))
    val pillLaunchUp = smoothstep(0.80f, 0.99f, t)
    val pillWidthDp = 56f + 224f * pillEnter.coerceIn(0f, 1.06f) - 110f * pillLaunchUp
    val pillHeightDp = 42f + 22f * pillEnter.coerceIn(0f, 1.04f) - 24f * pillLaunchUp
    val titleAlpha = smoothstep(if (reducedMotion) 0.12f else 0.50f, if (reducedMotion) 0.35f else 0.66f, t) *
        (if (holdOnLastFrame) 1f else 1f - smoothstep(0.85f, 0.98f, t))
    val glitchOffsetDp = if (reducedMotion) 0f else {
        val g = 1f - segment(t, 0.50f, 0.68f)
        if (g > 0.01f && (style == AppIntroStyle.CYBER_SLASH || style == AppIntroStyle.NEON_OVERDRIVE || style == AppIntroStyle.MECHA_BOOT)) {
            sin(t * 320f) * g * 6.5f
        } else 0f
    }
    val bootProgress = segment(t, 0.46f, if (holdOnLastFrame) 0.76f else 0.86f).coerceIn(0f, 1f)
    val percentText = (bootProgress * 100f).roundToInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayExitAlpha
                scaleX = overlayExitScale
                scaleY = overlayExitScale
                translationX = shakeX
                translationY = shakeY
            }
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // Non-skippable: swallow all taps
            )
            .testTag("app_intro_overlay")
    ) {
        if (heroArtAlpha > 0.01f) {
            Image(
                painter = painterResource(id = R.drawable.img_intro_hero_1797783577867),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = heroArtAlpha
                        scaleX = heroScale
                        scaleY = heroScale
                        rotationZ = heroRotation
                    }
            )
        }

        // Radial vignette keeping center emblem ultra crisp on AMOLED displays.
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.56f),
                        Color.Black.copy(alpha = 0.94f)
                    ),
                    center = center,
                    radius = size.maxDimension * 0.62f
                )
            )
        }

        // Distinct movie-style procedural scene renderer (zero blur).
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!reducedMotion) {
                when (style) {
                    AppIntroStyle.CYBER_SLASH -> drawCyberSlashScene(t, palette)
                    AppIntroStyle.NEON_OVERDRIVE -> drawNeonOverdriveScene(t, palette)
                    AppIntroStyle.ANIME_BURST -> drawAnimeBurstScene(t, palette)
                    AppIntroStyle.MECHA_BOOT -> drawMechaBootScene(t, palette)
                    AppIntroStyle.HYPER_WARP -> drawHyperWarpScene(t, palette)
                    AppIntroStyle.SHADOW_ECLIPSE -> drawShadowEclipseScene(t, palette)
                }
            }

            // Crisp outer rainbow rim frame
            val frameAlpha = smoothstep(0.32f, 0.50f, t) * (1f - smoothstep(0.84f, 0.99f, t)) * 0.62f
            if (frameAlpha > 0.01f && style != AppIntroStyle.MECHA_BOOT) {
                val inset = 22f
                drawRoundRect(
                    brush = Brush.sweepGradient(colors = palette.rainbow, center = center),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(42f, 42f),
                    style = Stroke(width = 3.2f),
                    alpha = frameAlpha
                )
            }

            if (impactFlashAlpha > 0.01f) {
                drawRect(color = palette.core.copy(alpha = impactFlashAlpha))
            }
        }

        // Centerpiece: Awakened rainbow-rimmed Dynamic Island pill + movie title reveal
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { translationY = -pillLaunchUp * 560f }
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(pillWidthDp.coerceAtLeast(48f).dp)
                    .height(pillHeightDp.coerceAtLeast(36f).dp)
                    .graphicsLayer {
                        alpha = smoothstep(if (reducedMotion) 0.0f else 0.42f, if (reducedMotion) 0.25f else 0.54f, t)
                    }
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF05060A))
                    .border(2.5.dp, Brush.linearGradient(palette.rainbow), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barCount = 9
                    val barSpacing = 14f
                    val startX = center.x - ((barCount - 1) * barSpacing) / 2f
                    val showBars = smoothstep(0.50f, 0.66f, t) * (1f - pillLaunchUp)
                    if (showBars > 0.01f) {
                        for (i in 0 until barCount) {
                            val wave = (0.28f + 0.72f * abs(sin(t * 18f + i * 0.85f))) * size.height * 0.46f * showBars
                            val barColor = palette.rainbow[i % (palette.rainbow.size - 1)]
                            drawLine(
                                color = barColor.copy(alpha = 0.92f),
                                start = Offset(startX + i * barSpacing, center.y - wave / 2f),
                                end = Offset(startX + i * barSpacing, center.y + wave / 2f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    val sweep = segment(t, 0.52f, 0.82f)
                    if (sweep > 0f && sweep < 1f) {
                        val sx = -size.width * 0.3f + size.width * 1.6f * sweep
                        drawLine(
                            color = Color.White.copy(alpha = 0.34f * sin(sweep * PI).toFloat()),
                            start = Offset(sx - 28f, 0f),
                            end = Offset(sx + 28f, size.height),
                            strokeWidth = 22f
                        )
                    }
                }
            }

            Box(modifier = Modifier.graphicsLayer { alpha = titleAlpha }, contentAlignment = Alignment.Center) {
                if (!reducedMotion && abs(glitchOffsetDp) > 0.4f) {
                    Text(
                        text = "OG ISLAND",
                        fontFamily = fontPack.displayFamily(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        color = palette.secondary.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { translationX = glitchOffsetDp * 2.2f }
                    )
                    Text(
                        text = "OG ISLAND",
                        fontFamily = fontPack.displayFamily(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        color = palette.primary.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer { translationX = -glitchOffsetDp * 2.2f }
                    )
                }
                Text(
                    text = "OG ISLAND",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = fontPack.displayFamily(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        brush = Brush.linearGradient(palette.rainbow)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.graphicsLayer { alpha = titleAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${palette.statusLabel}  $percentText%",
                        fontFamily = fontPack.monoFamily(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                        color = palette.core.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bootProgress)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(palette.rainbow))
                    )
                }
            }
        }
    }
}

/**
 * Settings card in AppearanceScreen letting users toggle the opening animation,
 * pick from 6 distinct movie-style sequences, and replay them anytime.
 */
@Composable
fun OpeningAnimationCard(
    prefs: IslandPreferences,
    onUpdatePrefs: ((IslandPreferences) -> IslandPreferences) -> Unit,
    onReplayIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neu = MaterialTheme.neu

    GlassDashboardCard(modifier = modifier.testTag("opening_animation_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.intro_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = neu.ink
                )
                Text(
                    text = stringResource(R.string.intro_card_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = neu.mutedInk
                )
            }
        }

        ToggleSettingRow(
            title = stringResource(R.string.intro_enable_label),
            subtitle = stringResource(R.string.intro_enable_desc),
            icon = Icons.Rounded.Bolt,
            checked = prefs.appIntroAnimationEnabled,
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(appIntroAnimationEnabled = enabled) }
            },
            testTag = "intro_toggle_enabled"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppIntroStyle.entries.forEach { style ->
                val selected = prefs.appIntroStyle == style
                val accent = paletteFor(style).primary
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) accent.copy(alpha = 0.20f) else neu.inset)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else neu.border,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(role = Role.RadioButton) {
                            onUpdatePrefs { it.copy(appIntroStyle = style) }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("intro_style_${style.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    } else {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(accent))
                    }
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) neu.ink else neu.mutedInk,
                        maxLines = 1
                    )
                }
            }
        }

        NeumorphicPillButton(
            text = stringResource(R.string.intro_replay_btn),
            icon = Icons.Rounded.PlayArrow,
            onClick = onReplayIntro,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("intro_replay_button")
        )
    }
}
