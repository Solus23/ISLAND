package com.example.dynamicisland.ui.intro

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

private data class IntroPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val core: Color,
    val rainbow: List<Color>,
    val statusLabel: String
)

private fun paletteFor(style: AppIntroStyle): IntroPalette = when (style) {
    AppIntroStyle.CYBER_SLASH -> IntroPalette(
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFFFF2EC7),
        tertiary = Color(0xFF7B4DFF),
        core = Color(0xFFE8FFFF),
        rainbow = listOf(
            Color(0xFFFF2E63),
            Color(0xFFFFB703),
            Color(0xFF4ADE80),
            Color(0xFF00F0FF),
            Color(0xFF7B4DFF),
            Color(0xFFFF2EC7),
            Color(0xFFFF2E63)
        ),
        statusLabel = "CYBER SLASH • SYSTEM ONLINE"
    )
    AppIntroStyle.NEON_OVERDRIVE -> IntroPalette(
        primary = Color(0xFF39FF88),
        secondary = Color(0xFF00D4FF),
        tertiary = Color(0xFFFF00A0),
        core = Color(0xFFECFFF3),
        rainbow = listOf(
            Color(0xFF39FF88),
            Color(0xFF00D4FF),
            Color(0xFF8B5CF6),
            Color(0xFFFF00A0),
            Color(0xFFFFDD00),
            Color(0xFF39FF88)
        ),
        statusLabel = "OVERDRIVE • 120HZ LOCKED"
    )
    AppIntroStyle.ANIME_BURST -> IntroPalette(
        primary = Color(0xFFFF3864),
        secondary = Color(0xFFFFC837),
        tertiary = Color(0xFF9B5DE5),
        core = Color(0xFFFFF5E1),
        rainbow = listOf(
            Color(0xFFFF3864),
            Color(0xFFFF9F1C),
            Color(0xFFFFE66D),
            Color(0xFF9B5DE5),
            Color(0xFF00F0FF),
            Color(0xFFFF3864)
        ),
        statusLabel = "LIMIT BREAK • ISLAND READY"
    )
}

/**
 * Full-screen zero-blur 60fps gaming/anime app opening animation.
 * Combines our bundled dark cyber-anime crest artwork with procedural diagonal katana energy
 * slashes, radial shonen speed lines, expanding shockwave rings, spinning HUD reticles,
 * flying sparks, chromatic RGB glitch title reveal, and a glowing Dynamic Island pill lock-in.
 */
@Composable
fun AppIntroOverlay(
    style: AppIntroStyle,
    fontPack: AppFontPack,
    reducedMotion: Boolean,
    replayKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = remember(style) { paletteFor(style) }
    val timeline = remember(replayKey) { Animatable(0f) }

    LaunchedEffect(replayKey, reducedMotion, style) {
        val totalMs = if (reducedMotion) 950 else 2650
        timeline.snapTo(0f)
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = totalMs, easing = LinearEasing)
        )
        onFinished()
    }

    val t = timeline.value

    // Smooth phase curves (0..1)
    val heroArtAlpha = when {
        reducedMotion -> smoothstep(0.0f, 0.25f, t) * (1f - smoothstep(0.75f, 1.0f, t)) * 0.72f
        else -> smoothstep(0.18f, 0.36f, t) * (1f - smoothstep(0.84f, 1.0f, t)) * 0.92f
    }
    val heroScale = if (reducedMotion) {
        1f
    } else {
        0.74f + 0.34f * easeOutCubic(segment(t, 0.16f, 0.88f)) + 0.08f * smoothstep(0.84f, 1.0f, t)
    }
    val heroRotation = if (reducedMotion) 0f else (-14f * (1f - easeOutCubic(segment(t, 0.16f, 0.64f))))

    val overlayExitAlpha = 1f - smoothstep(0.84f, 1.0f, t)
    val overlayExitScale = if (reducedMotion) 1f else 1f + 0.08f * smoothstep(0.85f, 1.0f, t)

    // Brief anime screen-shake right at the katana slash impact (t = 0.16..0.30).
    val shakeStrength = if (reducedMotion) 0f else {
        val s = segment(t, 0.15f, 0.32f)
        if (s > 0f && s < 1f) (1f - s) * 14f else 0f
    }
    val shakeX = sin(t * 210f) * shakeStrength
    val shakeY = cos(t * 175f) * shakeStrength * 0.7f

    // White-cyan impact flash frame (disabled under reducedMotion to prevent strobing).
    val impactFlashAlpha = if (reducedMotion) 0f else {
        val f1 = (1f - abs(t - 0.19f) / 0.045f).coerceIn(0f, 1f)
        val f2 = (1f - abs(t - 0.45f) / 0.035f).coerceIn(0f, 1f) * 0.55f
        max(f1 * 0.58f, f2)
    }

    // Center Dynamic Island pill awakening & launch upward toward camera edge.
    val pillEnter = easeOutBack(segment(t, if (reducedMotion) 0.05f else 0.44f, if (reducedMotion) 0.45f else 0.66f))
    val pillLaunchUp = smoothstep(0.80f, 0.99f, t)
    val pillWidthDp = 56f + 224f * pillEnter.coerceIn(0f, 1.06f) - 110f * pillLaunchUp
    val pillHeightDp = 42f + 22f * pillEnter.coerceIn(0f, 1.04f) - 24f * pillLaunchUp
    val titleAlpha = smoothstep(if (reducedMotion) 0.12f else 0.50f, if (reducedMotion) 0.35f else 0.66f, t) *
        (1f - smoothstep(0.85f, 0.98f, t))
    val glitchOffsetDp = if (reducedMotion) 0f else {
        val g = 1f - segment(t, 0.50f, 0.68f)
        if (g > 0.01f) sin(t * 320f) * g * 6.5f else 0f
    }
    val bootProgress = segment(t, 0.48f, 0.84f).coerceIn(0f, 1f)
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
                onClick = {} // Swallow taps underneath while intro plays
            )
            .testTag("app_intro_overlay")
    ) {
        // 1. Custom cyber-anime vortex hero artwork (pure black base blends cleanly).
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

        // 2. Dark radial vignette to keep center crystal sharp & AMOLED rich.
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.25f),
                        Color.Black.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = 0.94f)
                    ),
                    center = center,
                    radius = size.maxDimension * 0.62f
                )
            )
        }

        // 3. Procedural 60fps Anime / Gaming FX Layer (zero blur).
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxDim = size.maxDimension

            if (!reducedMotion) {
                // Shonen radial anime speed lines
                val speedAlpha = smoothstep(0.14f, 0.28f, t) * (1f - smoothstep(0.76f, 0.96f, t))
                if (speedAlpha > 0.01f) {
                    drawAnimeSpeedLines(
                        center = Offset(cx, cy),
                        maxRadius = maxDim * 0.75f,
                        progress = t,
                        palette = palette,
                        alpha = speedAlpha
                    )
                }

                // Neon cyber grid floor/horizon pulse (extra prominent in NEON_OVERDRIVE)
                val gridAlpha = (if (style == AppIntroStyle.NEON_OVERDRIVE) 0.42f else 0.18f) *
                    smoothstep(0.28f, 0.46f, t) * (1f - smoothstep(0.80f, 0.98f, t))
                if (gridAlpha > 0.01f) {
                    drawCyberGrid(progress = t, color = palette.primary, alpha = gridAlpha)
                }

                // Expanding concentric shockwave rings
                drawShockwaveRing(
                    center = Offset(cx, cy),
                    progress = segment(t, 0.18f, 0.52f),
                    maxRadius = maxDim * 0.56f,
                    color = palette.primary,
                    baseWidth = 9f
                )
                drawShockwaveRing(
                    center = Offset(cx, cy),
                    progress = segment(t, 0.24f, 0.60f),
                    maxRadius = maxDim * 0.64f,
                    color = palette.secondary,
                    baseWidth = 6f
                )
                drawShockwaveRing(
                    center = Offset(cx, cy),
                    progress = segment(t, 0.44f, 0.76f),
                    maxRadius = maxDim * 0.50f,
                    color = palette.tertiary,
                    baseWidth = 5f
                )

                // Katana / Energy slash cuts across the screen
                drawKatanaSlash(
                    progress = segment(t, 0.11f, 0.34f),
                    start = Offset(-size.width * 0.12f, size.height * 0.80f),
                    end = Offset(size.width * 1.12f, size.height * 0.20f),
                    coreColor = palette.core,
                    glowColor = palette.primary,
                    thickness = 22f
                )
                drawKatanaSlash(
                    progress = segment(t, 0.16f, 0.39f),
                    start = Offset(size.width * 1.12f, size.height * 0.78f),
                    end = Offset(-size.width * 0.12f, size.height * 0.22f),
                    coreColor = palette.core,
                    glowColor = palette.secondary,
                    thickness = 16f
                )

                // Spinning cyber HUD lock-on reticle
                val hudAlpha = smoothstep(0.22f, 0.40f, t) * (1f - smoothstep(0.80f, 0.94f, t))
                if (hudAlpha > 0.01f) {
                    drawCyberReticle(
                        center = Offset(cx, cy),
                        radius = size.minDimension * (0.40f - 0.08f * easeOutCubic(segment(t, 0.22f, 0.62f))),
                        progress = t,
                        palette = palette,
                        alpha = hudAlpha
                    )
                }

                // Flying anime energy sparks radiating outward
                val sparksAlpha = smoothstep(0.16f, 0.26f, t) * (1f - smoothstep(0.78f, 0.96f, t))
                if (sparksAlpha > 0.01f) {
                    drawEnergySparks(
                        center = Offset(cx, cy),
                        maxRadius = size.maxDimension * 0.52f,
                        progress = segment(t, 0.16f, 0.90f),
                        palette = palette,
                        alpha = sparksAlpha
                    )
                }

                // Opening charge dot before slash impact
                if (t < 0.20f) {
                    val chargeP = segment(t, 0.0f, 0.18f)
                    val dotRadius = 4f + 22f * chargeP
                    drawCircle(
                        color = palette.primary.copy(alpha = 0.28f * (1f - chargeP * 0.4f)),
                        radius = dotRadius * 2.4f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = palette.secondary.copy(alpha = 0.45f),
                        radius = dotRadius * 1.4f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = palette.core,
                        radius = dotRadius * 0.55f,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Sweeping rainbow border frame
            val frameAlpha = smoothstep(0.32f, 0.50f, t) * (1f - smoothstep(0.84f, 0.99f, t)) * 0.7f
            if (frameAlpha > 0.01f) {
                val inset = 22f
                drawRoundRect(
                    brush = Brush.sweepGradient(colors = palette.rainbow, center = Offset(cx, cy)),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(42f, 42f),
                    style = Stroke(width = 3.5f),
                    alpha = frameAlpha
                )
            }

            // Crisp impact flash frame (zero blur)
            if (impactFlashAlpha > 0.01f) {
                drawRect(color = palette.core.copy(alpha = impactFlashAlpha))
            }
        }

        // 4. Centerpiece: Awakened Dynamic Island Pill + Chromatic Glitch "OG ISLAND" Title
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    translationY = -pillLaunchUp * 560f
                }
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Glowing rainbow-rimmed Dynamic Island pill emblem
            Box(
                modifier = Modifier
                    .width(pillWidthDp.coerceAtLeast(48f).dp)
                    .height(pillHeightDp.coerceAtLeast(36f).dp)
                    .graphicsLayer {
                        alpha = smoothstep(if (reducedMotion) 0.0f else 0.42f, if (reducedMotion) 0.25f else 0.54f, t)
                    }
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF05060A))
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(palette.rainbow),
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Live animated waveform bars inside the awakened pill
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barCount = 9
                    val barSpacing = 14f
                    val totalW = (barCount - 1) * barSpacing
                    val startX = center.x - totalW / 2f
                    val showBars = smoothstep(0.50f, 0.66f, t) * (1f - pillLaunchUp)
                    if (showBars > 0.01f) {
                        for (i in 0 until barCount) {
                            val phase = t * 18f + i * 0.85f
                            val wave = (0.28f + 0.72f * abs(sin(phase))) * size.height * 0.46f * showBars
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

                    // Diagonal holographic scan shimmer sweep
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

            // Chromatic RGB glitch split title reveal
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = titleAlpha },
                contentAlignment = Alignment.Center
            ) {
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

            // Gaming HUD status subtitle & boot progress bar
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

        // 5. Accessible Skip Button (safe-area aware, >= 48dp touch target)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(
                        width = 1.dp,
                        color = palette.primary.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(role = Role.Button, onClick = onFinished)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("intro_skip_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.intro_skip_btn),
                    fontFamily = fontPack.monoFamily(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.core
                )
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.intro_skip_btn),
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Settings card in AppearanceScreen letting users toggle the opening animation,
 * pick their favorite gaming/anime style, and replay it anytime.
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
                        .background(
                            if (selected) accent.copy(alpha = 0.20f) else neu.inset
                        )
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
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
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

private fun DrawScope.drawAnimeSpeedLines(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    palette: IntroPalette,
    alpha: Float
) {
    val count = 34
    val baseSpin = progress * 0.45f
    for (i in 0 until count) {
        val angle = (i * (2.0 * PI / count)) + baseSpin + sin(i * 1.9) * 0.04
        val pulse = 0.55f + 0.45f * sin(progress * 26f + i * 1.7f)
        val innerR = maxRadius * (0.28f + 0.14f * ((i * 7) % 5) / 4f - pulse * 0.05f)
        val outerR = maxRadius * (0.72f + 0.28f * ((i * 13) % 4) / 3f)
        val start = Offset(
            center.x + (cos(angle) * innerR).toFloat(),
            center.y + (sin(angle) * innerR).toFloat()
        )
        val end = Offset(
            center.x + (cos(angle) * outerR).toFloat(),
            center.y + (sin(angle) * outerR).toFloat()
        )
        val color = when (i % 3) {
            0 -> palette.core
            1 -> palette.primary
            else -> palette.secondary
        }
        drawLine(
            color = color.copy(alpha = alpha * (0.22f + 0.48f * pulse)),
            start = start,
            end = end,
            strokeWidth = if (i % 4 == 0) 4.5f else 2.2f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCyberGrid(progress: Float, color: Color, alpha: Float) {
    val horizonY = size.height * 0.52f
    val bottomY = size.height
    val hLines = 8
    val shift = (progress * 4f) % 1f
    for (i in 0 until hLines) {
        val p = ((i + shift) / hLines).coerceIn(0f, 1f)
        val y = horizonY + (bottomY - horizonY) * p * p
        drawLine(
            color = color.copy(alpha = alpha * p),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.6f
        )
    }
    val vLines = 9
    for (i in -vLines / 2..vLines / 2) {
        val endX = size.width / 2f + i * (size.width / 4.2f)
        drawLine(
            color = color.copy(alpha = alpha * 0.65f),
            start = Offset(size.width / 2f, horizonY),
            end = Offset(endX, bottomY),
            strokeWidth = 1.4f
        )
    }
}

private fun DrawScope.drawShockwaveRing(
    center: Offset,
    progress: Float,
    maxRadius: Float,
    color: Color,
    baseWidth: Float
) {
    if (progress <= 0f || progress >= 1f) return
    val eased = easeOutCubic(progress)
    val radius = 16f + maxRadius * eased
    val alpha = (1f - progress) * 0.85f
    val width = (baseWidth * (1f - progress * 0.65f)).coerceAtLeast(1.5f)
    drawCircle(
        color = color.copy(alpha = alpha * 0.28f),
        radius = radius,
        center = center,
        style = Stroke(width = width * 2.8f)
    )
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radius,
        center = center,
        style = Stroke(width = width)
    )
}

private fun DrawScope.drawKatanaSlash(
    progress: Float,
    start: Offset,
    end: Offset,
    coreColor: Color,
    glowColor: Color,
    thickness: Float
) {
    if (progress <= 0f || progress >= 1f) return
    val head = easeOutCubic((progress * 1.6f).coerceIn(0f, 1f))
    val tail = smoothstep(0.28f, 0.96f, progress)
    if (head <= tail) return
    val p0 = Offset(start.x + (end.x - start.x) * tail, start.y + (end.y - start.y) * tail)
    val p1 = Offset(start.x + (end.x - start.x) * head, start.y + (end.y - start.y) * head)
    val fade = 1f - smoothstep(0.58f, 1.0f, progress)
    drawLine(
        color = glowColor.copy(alpha = fade * 0.34f),
        start = p0,
        end = p1,
        strokeWidth = thickness * 2.8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = glowColor.copy(alpha = fade * 0.78f),
        start = p0,
        end = p1,
        strokeWidth = thickness * 1.3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = coreColor.copy(alpha = fade),
        start = p0,
        end = p1,
        strokeWidth = thickness * 0.42f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCyberReticle(
    center: Offset,
    radius: Float,
    progress: Float,
    palette: IntroPalette,
    alpha: Float
) {
    rotate(degrees = progress * 110f, pivot = center) {
        drawCircle(
            color = palette.primary.copy(alpha = alpha * 0.55f),
            radius = radius,
            center = center,
            style = Stroke(
                width = 2.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 18f, 12f, 18f), 0f)
            )
        )
    }
    rotate(degrees = -progress * 145f, pivot = center) {
        val hexPath = Path()
        val hexR = radius * 0.80f
        for (i in 0 until 6) {
            val angle = i * (PI / 3.0)
            val x = center.x + (cos(angle) * hexR).toFloat()
            val y = center.y + (sin(angle) * hexR).toFloat()
            if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
        }
        hexPath.close()
        drawPath(
            path = hexPath,
            color = palette.secondary.copy(alpha = alpha * 0.42f),
            style = Stroke(width = 2f)
        )
    }
}

private fun DrawScope.drawEnergySparks(
    center: Offset,
    maxRadius: Float,
    progress: Float,
    palette: IntroPalette,
    alpha: Float
) {
    val count = 28
    for (i in 0 until count) {
        val seed = (i * 37 + 11) % 100 / 100f
        val angle = seed * 2f * PI.toFloat() + (i % 5) * 0.14f
        val speed = 0.55f + (i % 4) * 0.22f
        val p = ((progress * speed) % 1f)
        val dist = maxRadius * easeOutCubic(p)
        val px = center.x + cos(angle) * dist
        val py = center.y + sin(angle) * dist
        val len = 10f + 18f * (1f - p)
        val endX = px + cos(angle) * len
        val endY = py + sin(angle) * len
        val sparkAlpha = alpha * (1f - p) * sin(p * PI).toFloat().coerceAtLeast(0.2f)
        val color = palette.rainbow[i % (palette.rainbow.size - 1)]
        drawLine(
            color = color.copy(alpha = sparkAlpha),
            start = Offset(px, py),
            end = Offset(endX, endY),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }
}

private fun segment(value: Float, start: Float, end: Float): Float {
    if (end <= start) return 0f
    return ((value - start) / (end - start)).coerceIn(0f, 1f)
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = segment(x, edge0, edge1)
    return t * t * (3f - 2f * t)
}

private fun easeOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c) * (1f - c)
}

private fun easeOutBack(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val m = c - 1f
    return 1f + c3 * m * m * m + c1 * m * m
}
