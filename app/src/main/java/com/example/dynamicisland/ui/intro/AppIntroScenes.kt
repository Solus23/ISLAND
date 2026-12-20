package com.example.dynamicisland.ui.intro

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class IntroPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val core: Color,
    val rainbow: List<Color>,
    val statusLabel: String
)

internal fun paletteFor(style: com.example.dynamicisland.domain.model.AppIntroStyle): IntroPalette = when (style) {
    com.example.dynamicisland.domain.model.AppIntroStyle.CYBER_SLASH -> IntroPalette(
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
    com.example.dynamicisland.domain.model.AppIntroStyle.NEON_OVERDRIVE -> IntroPalette(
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
    com.example.dynamicisland.domain.model.AppIntroStyle.ANIME_BURST -> IntroPalette(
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
    com.example.dynamicisland.domain.model.AppIntroStyle.MECHA_BOOT -> IntroPalette(
        primary = Color(0xFFFFB703),
        secondary = Color(0xFF00E5FF),
        tertiary = Color(0xFFFF595E),
        core = Color(0xFFFFF7DC),
        rainbow = listOf(
            Color(0xFFFFB703),
            Color(0xFFFF8800),
            Color(0xFF00E5FF),
            Color(0xFF4ADE80),
            Color(0xFFFFB703)
        ),
        statusLabel = "UNIT-01 • COCKPIT ONLINE"
    )
    com.example.dynamicisland.domain.model.AppIntroStyle.HYPER_WARP -> IntroPalette(
        primary = Color(0xFF60EFFF),
        secondary = Color(0xFF3B82F6),
        tertiary = Color(0xFFA855F7),
        core = Color(0xFFF0F9FF),
        rainbow = listOf(
            Color(0xFF60EFFF),
            Color(0xFF3B82F6),
            Color(0xFF818CF8),
            Color(0xFFC084FC),
            Color(0xFF60EFFF)
        ),
        statusLabel = "WARP DRIVE • JUMP COMPLETE"
    )
    com.example.dynamicisland.domain.model.AppIntroStyle.SHADOW_ECLIPSE -> IntroPalette(
        primary = Color(0xFFC084FC),
        secondary = Color(0xFFFF2E63),
        tertiary = Color(0xFF4F46E5),
        core = Color(0xFFFAF5FF),
        rainbow = listOf(
            Color(0xFF4F46E5),
            Color(0xFFC084FC),
            Color(0xFFFF2E63),
            Color(0xFF7C3AED),
            Color(0xFF4F46E5)
        ),
        statusLabel = "ECLIPSE • AWAKENED"
    )
}

internal fun DrawScope.drawCinemaLetterbox(openFraction: Float) {
    val barHeight = size.height * 0.12f * (1f - openFraction.coerceIn(0f, 1f))
    if (barHeight <= 1f) return
    drawRect(color = Color.Black, topLeft = Offset.Zero, size = Size(size.width, barHeight))
    drawRect(color = Color.Black, topLeft = Offset(0f, size.height - barHeight), size = Size(size.width, barHeight))
    // Crisp cinema-edge accent line
    drawLine(
        color = Color.White.copy(alpha = 0.16f * (1f - openFraction)),
        start = Offset(0f, barHeight),
        end = Offset(size.width, barHeight),
        strokeWidth = 1.5f
    )
    drawLine(
        color = Color.White.copy(alpha = 0.16f * (1f - openFraction)),
        start = Offset(0f, size.height - barHeight),
        end = Offset(size.width, size.height - barHeight),
        strokeWidth = 1.5f
    )
}

internal fun DrawScope.drawCyberSlashScene(t: Float, palette: IntroPalette) {
    val maxDim = size.maxDimension
    val speedAlpha = smoothstep(0.14f, 0.28f, t) * (1f - smoothstep(0.76f, 0.96f, t))
    if (speedAlpha > 0.01f) {
        drawAnimeSpeedLines(center, maxDim * 0.75f, t, palette, speedAlpha)
    }
    drawShockwaveRing(center, segment(t, 0.18f, 0.52f), maxDim * 0.56f, palette.primary, 9f)
    drawShockwaveRing(center, segment(t, 0.24f, 0.60f), maxDim * 0.64f, palette.secondary, 6f)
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
    val hudAlpha = smoothstep(0.22f, 0.40f, t) * (1f - smoothstep(0.80f, 0.94f, t))
    if (hudAlpha > 0.01f) {
        drawCyberReticle(
            center = center,
            radius = size.minDimension * (0.40f - 0.08f * easeOutCubic(segment(t, 0.22f, 0.62f))),
            progress = t,
            palette = palette,
            alpha = hudAlpha
        )
    }
    val sparksAlpha = smoothstep(0.16f, 0.26f, t) * (1f - smoothstep(0.78f, 0.96f, t))
    if (sparksAlpha > 0.01f) {
        drawEnergySparks(center, maxDim * 0.52f, segment(t, 0.16f, 0.90f), palette, sparksAlpha)
    }
}

/**
 * Movie-style Neon Overdrive: 3D synthwave highway warp tunnel, dual rising EQ tower bars,
 * pulsing retro sun horizon disc, and sweeping horizontal laser scanner.
 */
internal fun DrawScope.drawNeonOverdriveScene(t: Float, palette: IntroPalette) {
    val horizonY = size.height * 0.50f
    val enter = smoothstep(0.0f, 0.22f, t)
    val fade = 1f - smoothstep(0.82f, 1.0f, t)
    val alpha = enter * fade

    // Retro synthwave sun disc sliced horizontally
    val sunR = size.minDimension * (0.28f + 0.06f * easeOutCubic(segment(t, 0.05f, 0.55f)))
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(palette.primary.copy(alpha = 0.55f * alpha), palette.tertiary.copy(alpha = 0.35f * alpha)),
            startY = horizonY - sunR,
            endY = horizonY + sunR
        ),
        radius = sunR,
        center = Offset(center.x, horizonY)
    )
    for (i in 0 until 7) {
        val sliceY = horizonY + sunR * (0.08f + i * 0.13f)
        val sliceH = 3f + i * 2.4f
        drawRect(
            color = Color.Black.copy(alpha = 0.92f * alpha),
            topLeft = Offset(center.x - sunR - 4f, sliceY),
            size = Size((sunR + 4f) * 2f, sliceH)
        )
    }

    // 3D perspective floor + ceiling warp grid
    val hLines = 10
    val shift = (t * 6.5f) % 1f
    for (i in 0 until hLines) {
        val p = ((i + shift) / hLines).coerceIn(0f, 1f)
        val bottomY = horizonY + (size.height - horizonY) * p * p
        val topY = horizonY - horizonY * p * p
        drawLine(palette.primary.copy(alpha = alpha * p * 0.72f), Offset(0f, bottomY), Offset(size.width, bottomY), 2f)
        drawLine(palette.secondary.copy(alpha = alpha * p * 0.45f), Offset(0f, topY), Offset(size.width, topY), 1.6f)
    }
    val vLines = 10
    for (i in -vLines / 2..vLines / 2) {
        val endX = center.x + i * (size.width / 4f)
        drawLine(palette.primary.copy(alpha = alpha * 0.55f), Offset(center.x, horizonY), Offset(endX, size.height), 1.8f)
        drawLine(palette.secondary.copy(alpha = alpha * 0.35f), Offset(center.x, horizonY), Offset(endX, 0f), 1.4f)
    }

    // Dual flanking equalizer energy towers
    val towerCount = 14
    for (i in 0 until towerCount) {
        val yFrac = (i + 0.5f) / towerCount
        val y = size.height * (0.14f + 0.72f * yFrac)
        val wave = 0.25f + 0.75f * abs(sin(t * 22f + i * 0.6f))
        val barLen = (size.width * 0.16f) * wave * alpha
        val c = palette.rainbow[i % (palette.rainbow.size - 1)]
        drawLine(c.copy(alpha = alpha * 0.85f), Offset(0f, y), Offset(barLen, y), 7f, StrokeCap.Round)
        drawLine(c.copy(alpha = alpha * 0.85f), Offset(size.width, y), Offset(size.width - barLen, y), 7f, StrokeCap.Round)
    }

    // Sweeping horizontal laser scanline
    val scanY = size.height * ((t * 2.2f) % 1f)
    drawLine(palette.core.copy(alpha = 0.65f * alpha), Offset(0f, scanY), Offset(size.width, scanY), 3f)
    drawLine(palette.primary.copy(alpha = 0.25f * alpha), Offset(0f, scanY), Offset(size.width, scanY), 18f)
    drawCinemaLetterbox(openFraction = smoothstep(0.76f, 0.98f, t))
}

/**
 * Movie-style Anime Burst: energy core implosion charge, violent golden-crimson star-shard
 * detonation, soaring fiery embers, and anamorphic horizontal flare bar.
 */
internal fun DrawScope.drawAnimeBurstScene(t: Float, palette: IntroPalette) {
    val maxDim = size.maxDimension
    val fade = 1f - smoothstep(0.84f, 1.0f, t)

    if (t < 0.26f) {
        // Implosion charge sucking particles inward
        val charge = segment(t, 0f, 0.24f)
        val coreR = 14f + 46f * (1f - charge * 0.55f)
        for (i in 0 until 18) {
            val a = (i * 20.0 + t * 240.0) * PI / 180.0
            val dist = (maxDim * 0.42f) * (1f - charge)
            drawLine(
                color = palette.secondary.copy(alpha = 0.72f),
                start = Offset(center.x + (cos(a) * dist).toFloat(), center.y + (sin(a) * dist).toFloat()),
                end = Offset(center.x + (cos(a) * (dist + 34f)).toFloat(), center.y + (sin(a) * (dist + 34f)).toFloat()),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(palette.primary.copy(alpha = 0.40f), coreR * 2.2f, center)
        drawCircle(palette.secondary.copy(alpha = 0.70f), coreR * 1.3f, center)
        drawCircle(palette.core, coreR * 0.6f, center)
    } else {
        // Explosive manga star-shards radiating outward
        val burstP = segment(t, 0.24f, 0.88f)
        val shardCount = 24
        for (i in 0 until shardCount) {
            val a = (i * (360f / shardCount) + burstP * 28f) * PI / 180.0
            val rInner = maxDim * (0.10f + 0.22f * easeOutCubic(burstP))
            val len = maxDim * (0.28f + 0.20f * ((i * 5) % 3) / 2f) * (1f - burstP * 0.35f)
            val width = 0.045
            val tip = Offset(center.x + (cos(a) * (rInner + len)).toFloat(), center.y + (sin(a) * (rInner + len)).toFloat())
            val b1 = Offset(center.x + (cos(a - width) * rInner).toFloat(), center.y + (sin(a - width) * rInner).toFloat())
            val b2 = Offset(center.x + (cos(a + width) * rInner).toFloat(), center.y + (sin(a + width) * rInner).toFloat())
            val path = Path().apply {
                moveTo(b1.x, b1.y); lineTo(tip.x, tip.y); lineTo(b2.x, b2.y); close()
            }
            val color = if (i % 2 == 0) palette.primary else palette.secondary
            drawPath(path, color = color.copy(alpha = 0.65f * fade))
        }
        // Double shockwave + embers
        drawShockwaveRing(center, segment(t, 0.24f, 0.64f), maxDim * 0.66f, palette.secondary, 12f)
        drawShockwaveRing(center, segment(t, 0.30f, 0.72f), maxDim * 0.54f, palette.primary, 7f)
        drawEnergySparks(center, maxDim * 0.58f, burstP, palette, fade)
    }

    // Horizontal anamorphic flare bar at detonation peak
    val flareAlpha = (1f - abs(t - 0.30f) / 0.16f).coerceIn(0f, 1f)
    if (flareAlpha > 0.01f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, palette.core.copy(alpha = 0.75f * flareAlpha), Color.Transparent),
                startY = center.y - 48f,
                endY = center.y + 48f
            ),
            topLeft = Offset(0f, center.y - 48f),
            size = Size(size.width, 96f)
        )
    }
    drawCinemaLetterbox(openFraction = smoothstep(0.78f, 0.99f, t))
}

/**
 * Movie-style Mecha Boot: giant armored blast doors parting open, spinning industrial gears,
 * amber/cyan hazard chevron shutters, twin locking brackets, and cockpit HUD telemetry.
 */
internal fun DrawScope.drawMechaBootScene(t: Float, palette: IntroPalette) {
    val doorOpen = easeOutCubic(segment(t, 0.24f, 0.68f))
    val fade = 1f - smoothstep(0.84f, 1.0f, t)

    // Rotating industrial iris rings behind blast doors
    val irisR = size.minDimension * 0.38f
    rotate(degrees = t * 88f, pivot = center) {
        drawCircle(
            color = palette.primary.copy(alpha = 0.58f * fade),
            radius = irisR,
            center = center,
            style = Stroke(width = 16f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 22f), 0f))
        )
    }
    rotate(degrees = -t * 115f, pivot = center) {
        drawCircle(
            color = palette.secondary.copy(alpha = 0.65f * fade),
            radius = irisR * 0.76f,
            center = center,
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(50f, 16f, 10f, 16f), 0f))
        )
    }

    // Twin armored blast doors sliding horizontally apart
    val halfW = size.width / 2f
    val slideOffset = halfW * doorOpen
    val doorColor = Color(0xFF101318)
    // Left door
    drawRect(color = doorColor, topLeft = Offset(-slideOffset, 0f), size = Size(halfW, size.height))
    // Right door
    drawRect(color = doorColor, topLeft = Offset(halfW + slideOffset, 0f), size = Size(halfW, size.height))

    // Diagonal hazard chevron stripes along door seams
    val stripeCount = 18
    val stripeH = size.height / stripeCount
    for (i in 0 until stripeCount) {
        val y = i * stripeH
        val c = if (i % 2 == 0) palette.primary else Color(0xFF1F242D)
        drawRect(
            color = c.copy(alpha = 0.85f * (1f - doorOpen * 0.6f)),
            topLeft = Offset(halfW - slideOffset - 18f, y),
            size = Size(18f, stripeH)
        )
        drawRect(
            color = c.copy(alpha = 0.85f * (1f - doorOpen * 0.6f)),
            topLeft = Offset(halfW + slideOffset, y),
            size = Size(18f, stripeH)
        )
    }

    // Heavy glowing seam seal flash before doors unlock
    if (doorOpen < 0.15f) {
        val seamAlpha = smoothstep(0.06f, 0.24f, t)
        drawLine(palette.core.copy(alpha = seamAlpha), Offset(halfW, 0f), Offset(halfW, size.height), 5f)
        drawLine(palette.primary.copy(alpha = seamAlpha * 0.4f), Offset(halfW, 0f), Offset(halfW, size.height), 26f)
    }

    // Corner targeting brackets snapping inward
    val snap = easeOutCubic(segment(t, 0.30f, 0.62f))
    val pad = 42f + (1f - snap) * 60f
    val bLen = 46f
    val bColor = palette.secondary.copy(alpha = fade * snap)
    val corners = listOf(
        Triple(Offset(pad, pad), Offset(pad + bLen, pad), Offset(pad, pad + bLen)),
        Triple(Offset(size.width - pad, pad), Offset(size.width - pad - bLen, pad), Offset(size.width - pad, pad + bLen)),
        Triple(Offset(pad, size.height - pad), Offset(pad + bLen, size.height - pad), Offset(pad, size.height - pad - bLen)),
        Triple(Offset(size.width - pad, size.height - pad), Offset(size.width - pad - bLen, size.height - pad), Offset(size.width - pad, size.height - pad - bLen))
    )
    corners.forEach { (origin, hx, vy) ->
        drawLine(bColor, origin, hx, 5f, StrokeCap.Square)
        drawLine(bColor, origin, vy, 5f, StrokeCap.Square)
    }
    drawCinemaLetterbox(openFraction = smoothstep(0.68f, 0.96f, t))
}

/**
 * Movie-style Hyper Warp: sci-fi starfield hyperspace jump with accelerating light streaks
 * zooming past the viewer, collapsing warp rings, and blue-shift horizon flash.
 */
internal fun DrawScope.drawHyperWarpScene(t: Float, palette: IntroPalette) {
    val maxDim = size.maxDimension
    val fade = 1f - smoothstep(0.84f, 1.0f, t)
    val starCount = 72
    val speedBoost = 1f + easeOutCubic(segment(t, 0.15f, 0.65f)) * 4.5f

    for (i in 0 until starCount) {
        val seedAngle = ((i * 137.508) % 360.0) * PI / 180.0
        val seedOffset = (i * 0.618033f) % 1f
        val p = ((t * (0.45f + (i % 5) * 0.15f) * speedBoost + seedOffset) % 1f)
        val depth = p * p
        val rStart = 12f + depth * maxDim * 0.58f
        val streakLen = (14f + depth * 160f) * (if (t < 0.72f) 1f else (1f - (t - 0.72f) / 0.28f).coerceAtLeast(0.1f))
        val start = Offset(
            center.x + (cos(seedAngle) * rStart).toFloat(),
            center.y + (sin(seedAngle) * rStart).toFloat()
        )
        val end = Offset(
            center.x + (cos(seedAngle) * (rStart + streakLen)).toFloat(),
            center.y + (sin(seedAngle) * (rStart + streakLen)).toFloat()
        )
        val starColor = when (i % 4) {
            0 -> palette.core
            1 -> palette.primary
            2 -> palette.secondary
            else -> palette.tertiary
        }
        drawLine(
            color = starColor.copy(alpha = fade * (0.25f + 0.75f * p)),
            start = start,
            end = end,
            strokeWidth = 1.6f + depth * 4.2f,
            cap = StrokeCap.Round
        )
    }

    // Concentric warp tunnel rings rushing past
    for (r in 0 until 4) {
        val rp = ((t * 2.4f + r * 0.25f) % 1f)
        drawCircle(
            color = palette.primary.copy(alpha = fade * (1f - rp) * 0.45f),
            radius = 24f + maxDim * 0.55f * rp * rp,
            center = center,
            style = Stroke(width = 3f + (1f - rp) * 6f)
        )
    }

    // Blue-shift warp arrival flash
    val flash = (1f - abs(t - 0.62f) / 0.14f).coerceIn(0f, 1f)
    if (flash > 0.01f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette.core.copy(alpha = 0.85f * flash), palette.primary.copy(alpha = 0.35f * flash), Color.Transparent),
                center = center,
                radius = maxDim * 0.65f
            )
        )
    }
    drawCinemaLetterbox(openFraction = smoothstep(0.68f, 0.96f, t))
}

/**
 * Movie-style Shadow Eclipse: blazing violet-crimson solar eclipse corona, pitch-black shadow disc
 * gliding into alignment, branching procedural lightning arcs, and drifting dark ash embers.
 */
internal fun DrawScope.drawShadowEclipseScene(t: Float, palette: IntroPalette) {
    val fade = 1f - smoothstep(0.84f, 1.0f, t)
    val discR = size.minDimension * 0.27f

    // Radiant corona rings behind eclipse
    val coronaPulse = 1f + 0.08f * sin(t * 14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.88f * fade),
                palette.secondary.copy(alpha = 0.45f * fade),
                palette.tertiary.copy(alpha = 0.18f * fade),
                Color.Transparent
            ),
            center = center,
            radius = discR * 2.1f * coronaPulse
        ),
        radius = discR * 2.1f * coronaPulse,
        center = center
    )

    // Sweeping diamond-ring arc highlight
    rotate(degrees = t * 90f, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(palette.rainbow, center),
            radius = discR + 4f,
            center = center,
            style = Stroke(width = 7f),
            alpha = 0.9f * fade
        )
    }

    // Branching lightning bolts bursting outward around the eclipse rim
    val boltCount = 8
    for (i in 0 until boltCount) {
        val baseAngle = (i * (360f / boltCount) + sin(t * 18f + i) * 14f) * PI / 180.0
        val boltVisible = sin(t * 36f + i * 2.3f) > -0.1f
        if (boltVisible) {
            val path = Path()
            val startR = discR + 6f
            val sx = center.x + (cos(baseAngle) * startR).toFloat()
            val sy = center.y + (sin(baseAngle) * startR).toFloat()
            path.moveTo(sx, sy)
            val segments = 5
            for (s in 1..segments) {
                val r = startR + s * (size.minDimension * 0.075f)
                val jitter = sin(t * 95f + i * 7f + s * 3.1f) * 0.16
                val px = center.x + (cos(baseAngle + jitter) * r).toFloat()
                val py = center.y + (sin(baseAngle + jitter) * r).toFloat()
                path.lineTo(px, py)
            }
            val color = if (i % 2 == 0) palette.core else palette.secondary
            drawPath(path, color.copy(alpha = 0.72f * fade), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
        }
    }

    // Pitch-black shadow moon gliding cleanly over the corona into totality
    val align = easeOutCubic(segment(t, 0.0f, 0.44f))
    val offsetX = (1f - align) * size.width * 0.34f
    val offsetY = -(1f - align) * size.height * 0.08f
    drawCircle(
        color = Color.Black,
        radius = discR * 0.985f,
        center = Offset(center.x + offsetX, center.y + offsetY)
    )

    // Drifting dark ember / violet ash sparks rising gently
    for (i in 0 until 24) {
        val x = ((i * 73) % 100) / 100f * size.width + sin(t * 5f + i) * 18f
        val y = size.height - (((t * (0.28f + (i % 4) * 0.08f) + (i * 0.19f)) % 1f) * size.height)
        drawCircle(
            color = (if (i % 2 == 0) palette.primary else palette.secondary).copy(alpha = 0.6f * fade),
            radius = 2.5f + (i % 3) * 1.6f,
            center = Offset(x, y)
        )
    }

    // Ominous wide cinema letterbox bars opening as title locks in
    drawCinemaLetterbox(openFraction = smoothstep(0.72f, 0.98f, t))
}

internal fun DrawScope.drawAnimeSpeedLines(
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
        val start = Offset(center.x + (cos(angle) * innerR).toFloat(), center.y + (sin(angle) * innerR).toFloat())
        val end = Offset(center.x + (cos(angle) * outerR).toFloat(), center.y + (sin(angle) * outerR).toFloat())
        val color = when (i % 3) {
            0 -> palette.core
            1 -> palette.primary
            else -> palette.secondary
        }
        drawLine(color.copy(alpha = alpha * (0.22f + 0.48f * pulse)), start, end, if (i % 4 == 0) 4.5f else 2.2f, StrokeCap.Round)
    }
}

internal fun DrawScope.drawShockwaveRing(
    center: Offset,
    progress: Float,
    maxRadius: Float,
    color: Color,
    baseWidth: Float
) {
    if (progress <= 0f || progress >= 1f) return
    val radius = 16f + maxRadius * easeOutCubic(progress)
    val alpha = (1f - progress) * 0.85f
    val width = (baseWidth * (1f - progress * 0.65f)).coerceAtLeast(1.5f)
    drawCircle(color.copy(alpha = alpha * 0.28f), radius, center, style = Stroke(width = width * 2.8f))
    drawCircle(color.copy(alpha = alpha), radius, center, style = Stroke(width = width))
}

internal fun DrawScope.drawKatanaSlash(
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
    drawLine(glowColor.copy(alpha = fade * 0.34f), p0, p1, thickness * 2.8f, StrokeCap.Round)
    drawLine(glowColor.copy(alpha = fade * 0.78f), p0, p1, thickness * 1.3f, StrokeCap.Round)
    drawLine(coreColor.copy(alpha = fade), p0, p1, thickness * 0.42f, StrokeCap.Round)
}

internal fun DrawScope.drawCyberReticle(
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
            style = Stroke(width = 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(34f, 18f, 12f, 18f), 0f))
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
        drawPath(hexPath, palette.secondary.copy(alpha = alpha * 0.42f), style = Stroke(width = 2f))
    }
}

internal fun DrawScope.drawEnergySparks(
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
        drawLine(color.copy(alpha = sparkAlpha), Offset(px, py), Offset(endX, endY), 3.2f, StrokeCap.Round)
    }
}

internal fun segment(value: Float, start: Float, end: Float): Float {
    if (end <= start) return 0f
    return ((value - start) / (end - start)).coerceIn(0f, 1f)
}

internal fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = segment(x, edge0, edge1)
    return t * t * (3f - 2f * t)
}

internal fun easeOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c) * (1f - c)
}

internal fun easeOutBack(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val m = c - 1f
    return 1f + c3 * m * m * m + c1 * m * m
}
