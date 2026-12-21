package com.example.dynamicisland.ui.island

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.BluetoothCategory
import com.example.dynamicisland.domain.model.DeviceStatusKind
import com.example.dynamicisland.domain.model.IslandActivity
import com.example.dynamicisland.domain.model.IslandPreferences
import com.example.dynamicisland.domain.model.JourneyKind
import com.example.dynamicisland.domain.model.NavigationDirection
import com.example.dynamicisland.domain.model.PillAlignment
import com.example.dynamicisland.domain.model.PrivacyDotState
import com.example.dynamicisland.domain.model.RingerModeState
import com.example.dynamicisland.engine.AnimationEngine
import com.example.dynamicisland.engine.LiquidGlassEngine
import com.example.dynamicisland.engine.LiquidGlassTokens
import com.example.dynamicisland.engine.SmartIntentKind
import com.example.dynamicisland.ui.glass.DarkGlassSurface
import com.example.dynamicisland.utils.TimeFormatter
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompactIslandContent(
    primaryActivity: IslandActivity?,
    secondaryActivity: IslandActivity?,
    prefs: IslandPreferences,
    tokens: LiquidGlassTokens,
    showInlineSecondaryBadge: Boolean,
    redactSensitiveContent: Boolean = false,
    privacyDots: PrivacyDotState = PrivacyDotState(),
    activityCount: Int = if (primaryActivity != null) 1 else 0,
    cutoutNoGoWidthDp: Float = 0f,
    hasPixelFlow: Boolean = false,
    hasBottomProgressRail: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accentColor = tokens.accentColor
    val textColor = tokens.primaryTextColor
    val showPrivacyDots = prefs.enablePrivacyDots && privacyDots.anyActive
    val useSplitWings = false
    val topLanePad = if (hasPixelFlow) 4.dp else 0.dp
    val bottomLanePad = when {
        hasBottomProgressRail -> 4.dp
        hasPixelFlow -> 3.dp
        else -> 0.dp
    }

    if (primaryActivity == null) {
        val idleWidthDp = prefs.compactWidthDp.coerceIn(104f, 168f)
        Box(
            modifier = modifier
                .width(idleWidthDp.dp)
                .height(prefs.compactHeightDp.dp)
                .testTag("compact_idle_pill"),
            contentAlignment = Alignment.Center
        ) {
            if (showPrivacyDots) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    PrivacyIndicatorDots(privacyDots = privacyDots, dotSizeDp = 7)
                }
            } else if (prefs.showIdleIndicatorDot) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(textColor.copy(alpha = 0.20f))
                    )
                }
            }
        }
        return
    }

    Row(
        modifier = modifier
            .height(prefs.compactHeightDp.coerceAtLeast(32f).dp)
            .padding(start = 11.dp, end = 11.dp, top = topLanePad, bottom = bottomLanePad)
            .testTag("compact_active_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        CompactLeadingVisual(
            activity = primaryActivity,
            accentColor = accentColor,
            prefs = prefs
        )

        CompactCenterSummary(
            activity = primaryActivity,
            textColor = textColor,
            redactSensitiveContent = redactSensitiveContent,
            modifier = Modifier
                .widthIn(max = 78.dp)
                .weight(1f, fill = false)
        )

        CompactTrailingIndicator(
            activity = primaryActivity,
            secondaryActivity = if (showInlineSecondaryBadge) secondaryActivity else null,
            accentColor = accentColor,
            textColor = textColor,
            insetColor = tokens.insetColor,
            prefs = prefs,
            redactSensitiveContent = redactSensitiveContent,
            privacyDots = if (showPrivacyDots) privacyDots else PrivacyDotState(),
            activityCount = activityCount
        )
    }
}

@Composable
private fun PrivacyIndicatorDots(
    privacyDots: PrivacyDotState,
    dotSizeDp: Int = 6
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (privacyDots.cameraActive) {
            Box(
                modifier = Modifier
                    .size(dotSizeDp.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF34D399))
                    .testTag("privacy_dot_camera")
            )
        }
        if (privacyDots.micActive) {
            Box(
                modifier = Modifier
                    .size(dotSizeDp.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFBBF24))
                    .testTag("privacy_dot_mic")
            )
        }
    }
}

/**
 * iOS-signature detached circular secondary activity bubble floating beside the main pill.
 */
@Composable
fun SecondaryActivityBubble(
    activity: IslandActivity,
    prefs: IslandPreferences,
    baseTokens: LiquidGlassTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = LiquidGlassEngine.activityTint(activity.type)
    val bubbleSize = prefs.compactHeightDp.coerceIn(32f, 44f).dp
    val bubbleTokens = baseTokens.copy(accentColor = tint)
    val spinPhase = if (!prefs.reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "mini_bubble_ring")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "mini_bubble_spin"
        )
        p
    } else {
        0f
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(bubbleSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("detached_secondary_bubble"),
        contentAlignment = Alignment.Center
    ) {
        DarkGlassSurface(
            shape = CircleShape,
            tokens = bubbleTokens,
            cornerRadiusForGlow = bubbleSize / 2,
            glowIntensity = prefs.glowIntensity * 0.7f,
            showGlow = prefs.glowIntensity > 0.08f,
            reducedMotion = prefs.reducedMotion,
            rgbCircularBorderEnabled = prefs.rgbCircularBorderEnabled,
            borderWidthPx = prefs.borderWidthPx,
            customBorderColor = prefs.customBorderColorHex?.let(LiquidGlassEngine::parseHexColor),
            customBorderSecondaryColor = prefs.customBorderSecondaryHex?.let(LiquidGlassEngine::parseHexColor),
            borderGradientEnabled = prefs.borderGradientEnabled
        ) {
            Box(
                modifier = Modifier.size(bubbleSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(bubbleSize - 4.dp)) {
                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    when (activity) {
                        is IslandActivity.BatteryStatus -> {
                            val frac = (activity.percentage / 100f).coerceIn(0.08f, 1f)
                            drawArc(
                                color = tint,
                                startAngle = -90f,
                                sweepAngle = 360f * frac,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        is IslandActivity.TimerActivity -> {
                            val frac = if (activity.totalDurationMs > 0L) {
                                (activity.remainingMs.toFloat() / activity.totalDurationMs.toFloat()).coerceIn(0.06f, 1f)
                            } else 0.5f
                            drawArc(
                                color = tint,
                                startAngle = -90f,
                                sweepAngle = 360f * frac,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        is IslandActivity.LiveProgressActivity -> {
                            if (!activity.isIndeterminate) {
                                drawArc(
                                    color = tint,
                                    startAngle = -90f,
                                    sweepAngle = 360f * activity.progress.coerceIn(0.06f, 1f),
                                    useCenter = false,
                                    style = stroke
                                )
                            } else {
                                drawArc(
                                    color = tint.copy(alpha = 0.85f),
                                    startAngle = spinPhase,
                                    sweepAngle = 115f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                        }
                        else -> {
                            drawArc(
                                color = tint.copy(alpha = 0.82f),
                                startAngle = spinPhase,
                                sweepAngle = 110f,
                                useCenter = false,
                                style = stroke
                            )
                        }
                    }
                }
                Icon(
                    imageVector = iconForActivity(activity),
                    contentDescription = "Switch to ${activity.type.name}",
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun LiveAppIconMiniPill(
    activity: IslandActivity,
    prefs: IslandPreferences,
    baseTokens: LiquidGlassTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // For active calls always show the crisp call icon; for music/apps show the real active app icon.
    val isCallActivity = activity is IslandActivity.CallStatus
    val appIconBitmap = when (activity) {
        is IslandActivity.MediaPlayback -> activity.appIcon
        is IslandActivity.NotificationAlert -> activity.appIcon
        is IslandActivity.LiveProgressActivity -> activity.appIcon
        is IslandActivity.CallStatus -> null
        else -> null
    }
    val tint = if (isCallActivity) {
        LiquidGlassEngine.resolveAccentColor(activity, prefs)
    } else {
        baseTokens.accentColor
    }
    val pillSize = (prefs.compactHeightDp * 0.68f).coerceIn(22f, 28f).dp
    val iconSizeDp = (prefs.compactHeightDp * 0.42f).coerceIn(13f, 16f).toInt()
    val pulseActive = !prefs.reducedMotion && (
        (activity as? IslandActivity.MediaPlayback)?.isPlaying == true ||
            isCallActivity ||
            (activity as? IslandActivity.LiveProgressActivity)?.journeyKind == JourneyKind.VOICE_RECORDING ||
            (activity as? IslandActivity.AiAssistantActivity)?.let { it.isListening || it.isLiveSession } == true
        )
    val pulseScale: Float
    val ringAngle: Float
    val rippleAlpha: Float
    if (pulseActive) {
        val infinite = rememberInfiniteTransition(label = "live_app_mini_fx")
        val p by infinite.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(if (isCallActivity) 650 else 1050, easing = LinearEasing), RepeatMode.Reverse),
            label = "live_app_mini_scale"
        )
        val a by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(if (isCallActivity) 1400 else 2400, easing = LinearEasing), RepeatMode.Restart),
            label = "live_app_mini_angle"
        )
        val r by infinite.animateFloat(
            initialValue = 0.18f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(if (isCallActivity) 650 else 1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "live_app_mini_ripple"
        )
        pulseScale = p
        ringAngle = a
        rippleAlpha = r
    } else {
        pulseScale = 1f
        ringAngle = 0f
        rippleAlpha = 0.25f
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(pillSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("live_app_icon_mini_pill"),
        contentAlignment = Alignment.Center
    ) {
        DarkGlassSurface(
            shape = CircleShape,
            tokens = baseTokens.copy(accentColor = tint),
            cornerRadiusForGlow = pillSize / 2,
            glowIntensity = if (pulseActive) (prefs.glowIntensity * 0.85f).coerceAtLeast(0.45f) else prefs.glowIntensity * 0.45f,
            showGlow = prefs.glowIntensity > 0.05f || pulseActive,
            reducedMotion = prefs.reducedMotion,
            rgbCircularBorderEnabled = prefs.rgbCircularBorderEnabled && !isCallActivity,
            borderWidthPx = prefs.borderWidthPx.coerceAtMost(2f),
            customBorderColor = prefs.customBorderColorHex?.let(LiquidGlassEngine::parseHexColor),
            customBorderSecondaryColor = prefs.customBorderSecondaryHex?.let(LiquidGlassEngine::parseHexColor),
            borderGradientEnabled = prefs.borderGradientEnabled
        ) {
            Box(
                modifier = Modifier.size(pillSize),
                contentAlignment = Alignment.Center
            ) {
                // Animated rotating halo ring around the mini icon
                Canvas(modifier = Modifier.size(pillSize - 1.5.dp)) {
                    val stroke = 1.6.dp.toPx()
                    drawArc(
                        color = tint.copy(alpha = rippleAlpha * 0.45f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    if (pulseActive) {
                        drawArc(
                            color = tint,
                            startAngle = ringAngle,
                            sweepAngle = if (isCallActivity) 150f else 120f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = tint.copy(alpha = 0.55f),
                            startAngle = ringAngle + 180f,
                            sweepAngle = 70f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Box(
                    modifier = Modifier.size((iconSizeDp * pulseScale).dp),
                    contentAlignment = Alignment.Center
                ) {
                    BitmapOrIconBadge(
                        bitmap = appIconBitmap,
                        fallbackIcon = iconForActivity(activity),
                        tint = tint,
                        contentDescription = if (isCallActivity) "Active call indicator" else "Active app indicator",
                        sizeDp = iconSizeDp,
                        roundedSquare = !isCallActivity && appIconBitmap != null
                    )
                }
            }
        }
    }
}

/**
 * Dedicated mini counter pill displaying the total number of pending/unread notifications
 * with a crisp zero-blur glowy white/accent number halo. Counts as 1 of the max-4 mini pill slots.
 */
@Composable
fun ActivityCountMiniPill(
    count: Int,
    prefs: IslandPreferences,
    baseTokens: LiquidGlassTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillSize = (prefs.compactHeightDp * 0.68f).coerceIn(22f, 28f).dp
    val accent = baseTokens.accentColor
    val label = if (count > 99) "99+" else count.toString()

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(pillSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("activity_count_mini_pill"),
        contentAlignment = Alignment.Center
    ) {
        DarkGlassSurface(
            shape = CircleShape,
            tokens = baseTokens.copy(accentColor = accent),
            cornerRadiusForGlow = pillSize / 2,
            glowIntensity = (prefs.glowIntensity * 0.9f).coerceAtLeast(0.5f),
            showGlow = true,
            reducedMotion = prefs.reducedMotion,
            rgbCircularBorderEnabled = false,
            borderWidthPx = 1.6f,
            customBorderColor = Color.White.copy(alpha = 0.72f),
            customBorderSecondaryColor = accent,
            borderGradientEnabled = true
        ) {
            Box(
                modifier = Modifier.size(pillSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(pillSize)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                accent.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.55f
                        )
                    )
                }
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        if (prefs.reducedMotion) {
                            fadeIn(tween(60)) togetherWith fadeOut(tween(60))
                        } else {
                            (fadeIn(tween(130)) + scaleIn(initialScale = 0.7f, animationSpec = tween(130))) togetherWith
                                (fadeOut(tween(90)) + scaleOut(targetScale = 0.8f, animationSpec = tween(90)))
                        }
                    },
                    label = "notif_count_badge_anim"
                ) { animatedLabel ->
                    Text(
                        text = animatedLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (animatedLabel.length >= 3) 8.sp else 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLeadingVisual(
    activity: IslandActivity,
    accentColor: Color,
    prefs: IslandPreferences
) {
    val iconScale = prefs.compactIconScale.coerceIn(0.8f, 1.3f)
    val badgeSizeDp = (22f * iconScale).roundToInt().coerceIn(18, 28)
    val innerIconDp = (14f * iconScale).dp
    val showCornerAppBadge = prefs.showLiveAppIconBadge && !prefs.liveAppIconInMiniPill

    Box(contentAlignment = Alignment.BottomEnd) {
        when (activity) {
            is IslandActivity.MediaPlayback -> {
                when (activity.shortVideoKind) {
                    IslandActivity.ShortVideoKind.INSTAGRAM_REELS -> {
                        AnimatedReelsIcon(
                            isPlaying = activity.isPlaying,
                            reducedMotion = prefs.reducedMotion,
                            iconSize = (badgeSizeDp + 3).dp,
                            modifier = Modifier.testTag("compact_animated_reels_icon")
                        )
                    }
                    IslandActivity.ShortVideoKind.YOUTUBE_SHORTS -> {
                        AnimatedShortsIcon(
                            isPlaying = activity.isPlaying,
                            reducedMotion = prefs.reducedMotion,
                            iconSize = (badgeSizeDp + 3).dp,
                            modifier = Modifier.testTag("compact_animated_shorts_icon")
                        )
                    }
                    IslandActivity.ShortVideoKind.NONE -> {
                        AnimatedTexturedMusicIcon(
                            accentColor = accentColor,
                            isPlaying = activity.isPlaying,
                            reducedMotion = prefs.reducedMotion,
                            iconSize = (badgeSizeDp + 3).dp,
                            modifier = Modifier.testTag("compact_animated_music_icon")
                        )
                    }
                }
            }
            is IslandActivity.NotificationAlert -> {
                BitmapOrIconBadge(
                    bitmap = activity.appIcon,
                    fallbackIcon = if (activity.otpCode != null) Icons.Rounded.Pin else Icons.Rounded.NotificationsActive,
                    tint = accentColor,
                    contentDescription = activity.appName,
                    sizeDp = badgeSizeDp
                )
            }
            is IslandActivity.SmartDropActivity -> {
                BitmapOrIconBadge(
                    bitmap = activity.previewBitmap,
                    fallbackIcon = iconForActivity(activity),
                    tint = accentColor,
                    contentDescription = activity.kind.label,
                    sizeDp = badgeSizeDp,
                    roundedSquare = activity.previewBitmap != null
                )
            }
            is IslandActivity.TimerActivity -> {
                val ratio = if (activity.totalDurationMs > 0L) {
                    (activity.remainingMs.toFloat() / activity.totalDurationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                CircularRingIconBadge(
                    progress = ratio,
                    icon = Icons.Rounded.Timer,
                    tint = accentColor,
                    contentDescription = activity.label,
                    reducedMotion = prefs.reducedMotion
                )
            }
            is IslandActivity.LiveProgressActivity -> {
                CircularRingIconBadge(
                    progress = activity.progress.coerceIn(0f, 1f),
                    icon = iconForActivity(activity),
                    tint = accentColor,
                    contentDescription = activity.journeyKind.label,
                    reducedMotion = prefs.reducedMotion
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(badgeSizeDp.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForActivity(activity),
                        contentDescription = activity.type.name,
                        tint = accentColor,
                        modifier = Modifier.size(innerIconDp)
                    )
                }
            }
        }

        if (showCornerAppBadge) {
            val miniIconBmp = when (activity) {
                is IslandActivity.MediaPlayback -> activity.appIcon
                is IslandActivity.LiveProgressActivity -> activity.appIcon
                is IslandActivity.CallStatus -> activity.appIcon
                else -> null
            }
            if (miniIconBmp != null) {
                val img = remember(miniIconBmp) { miniIconBmp.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = "Live app badge",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .testTag("compact_app_icon_badge")
                )
            }
        }
    }
}

/**
 * Richly textured, polished 2D animated music emblem for the compact pill (no cover thumbnail):
 *  - Brushed anodized metallic outer bezel with dual highlight arcs
 *  - Obsidian vinyl surface with concentric micro-grooves
 *  - Rotating anisotropic specular sheen wedges when playing
 *  - Vibrant radial-gradient inner disc label infused with accentColor + spindle ring + catchlight
 *  - Sculpted 2D beamed eighth-note silhouette gently bobbing on beat with metallic rim & sparkle glints
 * Zero blur APIs; all infinite animations halt automatically when paused or reducedMotion=true.
 */
@Composable
private fun AnimatedTexturedMusicIcon(
    accentColor: Color,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    iconSize: Dp = 25.dp,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = isPlaying && !reducedMotion
    val spinDeg: Float
    val beatPhase: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "textured_music_icon")
        val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
            label = "vinyl_spin_angle"
        )
        val beat by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(920, easing = LinearEasing), RepeatMode.Restart),
            label = "note_beat_phase"
        )
        spinDeg = angle
        beatPhase = beat
    } else {
        spinDeg = 28f
        beatPhase = 0f
    }

    val brightAccent = remember(accentColor) {
        Color(
            red = (accentColor.red + (1f - accentColor.red) * 0.56f).coerceIn(0f, 1f),
            green = (accentColor.green + (1f - accentColor.green) * 0.56f).coerceIn(0f, 1f),
            blue = (accentColor.blue + (1f - accentColor.blue) * 0.56f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val deepAccent = remember(accentColor) {
        Color(
            red = accentColor.red * 0.36f,
            green = accentColor.green * 0.36f,
            blue = accentColor.blue * 0.36f,
            alpha = 1f
        )
    }
    val beamPath = remember { Path() }

    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.49f

        // 1. Subtle ambient accent halo ring behind the disc (zero-blur radial gradient)
        if (isPlaying) {
            val haloPulse = 0.78f + 0.22f * sin(beatPhase)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.48f * haloPulse),
                        accentColor.copy(alpha = 0.16f * haloPulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.18f
                ),
                radius = outerR * 1.18f,
                center = Offset(cx, cy)
            )
        }

        // 2. Brushed anodized metallic outer bevel rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE6EDF8).copy(alpha = if (isPlaying) 0.78f else 0.42f),
                    Color(0xFF282E3E),
                    accentColor.copy(alpha = if (isPlaying) 0.72f else 0.32f),
                    Color(0xFF141822)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            radius = outerR,
            center = Offset(cx, cy)
        )

        // 3. Textured obsidian vinyl platter
        val discR = outerR * 0.89f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF242838),
                    Color(0xFF0E1018),
                    Color(0xFF07080D)
                ),
                center = Offset(cx - discR * 0.18f, cy - discR * 0.18f),
                radius = discR * 1.25f
            ),
            radius = discR,
            center = Offset(cx, cy)
        )

        // 4. Concentric micro-grooves catching iridescent light
        val grooveFractions = floatArrayOf(0.84f, 0.74f, 0.64f, 0.54f)
        grooveFractions.forEachIndexed { idx, frac ->
            val gAlpha = if (idx % 2 == 0) 0.22f else 0.11f
            drawCircle(
                color = if (idx == 1) brightAccent.copy(alpha = gAlpha) else Color.White.copy(alpha = gAlpha),
                radius = discR * frac,
                center = Offset(cx, cy),
                style = Stroke(width = 0.65.dp.toPx())
            )
        }

        // 5. Spinning anisotropic vinyl light sheen wedges
        rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
            drawArc(
                color = brightAccent.copy(alpha = if (isPlaying) 0.34f else 0.16f),
                startAngle = -55f,
                sweepAngle = 42f,
                useCenter = true,
                topLeft = Offset(cx - discR * 0.92f, cy - discR * 0.92f),
                size = androidx.compose.ui.geometry.Size(discR * 1.84f, discR * 1.84f)
            )
            drawArc(
                color = Color.White.copy(alpha = if (isPlaying) 0.24f else 0.10f),
                startAngle = 125f,
                sweepAngle = 36f,
                useCenter = true,
                topLeft = Offset(cx - discR * 0.92f, cy - discR * 0.92f),
                size = androidx.compose.ui.geometry.Size(discR * 1.84f, discR * 1.84f)
            )
        }

        // 6. Sculpted vibrant inner label dome + glossy rim catchlight
        val labelR = discR * 0.50f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    brightAccent.copy(alpha = if (isPlaying) 0.96f else 0.65f),
                    accentColor,
                    deepAccent
                ),
                center = Offset(cx - labelR * 0.28f, cy - labelR * 0.32f),
                radius = labelR * 1.45f
            ),
            radius = labelR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.38f),
            radius = labelR,
            center = Offset(cx, cy),
            style = Stroke(width = 0.6.dp.toPx())
        )

        // 7. Upper-left glass dome specular arc
        drawArc(
            color = Color.White.copy(alpha = if (isPlaying) 0.52f else 0.28f),
            startAngle = -148f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(cx - discR * 0.80f, cy - discR * 0.80f),
            size = androidx.compose.ui.geometry.Size(discR * 1.60f, discR * 1.60f),
            style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round)
        )

        // 8. Layered sculpted 2D beamed eighth-note (♫) gently bouncing & tilting on beat
        val bobY = if (shouldAnimate) sin(beatPhase) * (h * 0.055f) else 0f
        val tiltDeg = if (shouldAnimate) sin(beatPhase) * 9f else 0f
        val noteW = w * 0.42f
        val noteH = h * 0.42f

        rotate(degrees = tiltDeg, pivot = Offset(cx, cy + bobY)) {
            translate(left = cx - noteW * 0.48f, top = cy - noteH * 0.50f + bobY) {
                val headRx = noteW * 0.21f
                val headRy = noteH * 0.16f
                val stemW = (w * 0.072f).coerceAtLeast(1.3.dp.toPx())

                val leftHeadCx = noteW * 0.22f
                val leftHeadCy = noteH * 0.82f
                val rightHeadCx = noteW * 0.80f
                val rightHeadCy = noteH * 0.72f

                // Soft dark drop shadow beneath note for crisp 2D depth separation
                val shadowOffset = 0.75.dp.toPx()
                drawOval(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(leftHeadCx - headRx + shadowOffset, leftHeadCy - headRy + shadowOffset),
                    size = androidx.compose.ui.geometry.Size(headRx * 2f, headRy * 2f)
                )
                drawOval(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(rightHeadCx - headRx + shadowOffset, rightHeadCy - headRy + shadowOffset),
                    size = androidx.compose.ui.geometry.Size(headRx * 2f, headRy * 2f)
                )

                // Slanted top beam path connecting both stems
                val leftStemX = leftHeadCx + headRx * 0.62f
                val rightStemX = rightHeadCx + headRx * 0.62f
                val topLeftY = noteH * 0.20f
                val topRightY = noteH * 0.08f
                val beamThickness = (h * 0.095f).coerceAtLeast(1.8.dp.toPx())

                beamPath.reset()
                beamPath.moveTo(leftStemX - stemW * 0.5f, topLeftY)
                beamPath.lineTo(rightStemX + stemW * 0.5f, topRightY)
                beamPath.lineTo(rightStemX + stemW * 0.5f, topRightY + beamThickness)
                beamPath.lineTo(leftStemX - stemW * 0.5f, topLeftY + beamThickness)
                beamPath.close()

                val noteBrush = Brush.verticalGradient(
                    colors = listOf(Color.White, Color(0xFFEBF3FF), brightAccent)
                )

                // Stems
                drawLine(
                    brush = noteBrush,
                    start = Offset(leftStemX, leftHeadCy - headRy * 0.3f),
                    end = Offset(leftStemX, topLeftY + beamThickness * 0.4f),
                    strokeWidth = stemW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = noteBrush,
                    start = Offset(rightStemX, rightHeadCy - headRy * 0.3f),
                    end = Offset(rightStemX, topRightY + beamThickness * 0.4f),
                    strokeWidth = stemW,
                    cap = StrokeCap.Round
                )

                // Beam + metallic bevel highlight
                drawPath(path = beamPath, brush = noteBrush)
                drawLine(
                    color = Color.White.copy(alpha = 0.90f),
                    start = Offset(leftStemX - stemW * 0.2f, topLeftY + 0.5.dp.toPx()),
                    end = Offset(rightStemX + stemW * 0.2f, topRightY + 0.5.dp.toPx()),
                    strokeWidth = 0.7.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Tilted glossy note heads
                rotate(degrees = -18f, pivot = Offset(leftHeadCx, leftHeadCy)) {
                    drawOval(
                        brush = noteBrush,
                        topLeft = Offset(leftHeadCx - headRx, leftHeadCy - headRy),
                        size = androidx.compose.ui.geometry.Size(headRx * 2f, headRy * 2f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = headRy * 0.34f,
                        center = Offset(leftHeadCx - headRx * 0.32f, leftHeadCy - headRy * 0.28f)
                    )
                }
                rotate(degrees = -18f, pivot = Offset(rightHeadCx, rightHeadCy)) {
                    drawOval(
                        brush = noteBrush,
                        topLeft = Offset(rightHeadCx - headRx, rightHeadCy - headRy),
                        size = androidx.compose.ui.geometry.Size(headRx * 2f, headRy * 2f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = headRy * 0.34f,
                        center = Offset(rightHeadCx - headRx * 0.32f, rightHeadCy - headRy * 0.28f)
                    )
                }
            }
        }

        // 9. Orbiting micro-equalizer sparks around the outer bezel while playing
        if (shouldAnimate) {
            val spAlpha = (0.40f + 0.60f * kotlin.math.abs(sin(beatPhase * 1.1f))).coerceIn(0f, 1f)
            val orbitDeg = (spinDeg * 1.6f) % 360f
            rotate(degrees = orbitDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    color = Color.White.copy(alpha = 0.92f * spAlpha),
                    start = Offset(cx, cy - outerR * 0.98f),
                    end = Offset(cx, cy - outerR * 1.10f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = brightAccent.copy(alpha = 0.88f * spAlpha),
                    start = Offset(cx, cy + outerR * 0.98f),
                    end = Offset(cx, cy + outerR * 1.09f),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val sx1 = cx + outerR * 0.68f
            val sy1 = cy - outerR * 0.64f
            drawCircle(
                color = Color.White.copy(alpha = 0.95f * spAlpha),
                radius = 1.05.dp.toPx(),
                center = Offset(sx1, sy1)
            )
            val spAlpha2 = (0.30f + 0.70f * kotlin.math.abs(sin(beatPhase * 0.9f + 1.4f))).coerceIn(0f, 1f)
            drawCircle(
                color = brightAccent.copy(alpha = 0.92f * spAlpha2),
                radius = 0.9.dp.toPx(),
                center = Offset(cx - outerR * 0.72f, cy + outerR * 0.56f)
            )
        }
    }
}

/**
 * Custom animated Instagram Reels emblem rendered directly in the compact leading slot
 * (zero blur; smooth clapper-board open/close beat pulse + gradient border shimmer).
 */
@Composable
private fun AnimatedReelsIcon(
    isPlaying: Boolean,
    reducedMotion: Boolean,
    iconSize: Dp = 25.dp,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = isPlaying && !reducedMotion
    val phase: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "reels_icon_fx")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
            label = "reels_phase"
        )
        phase = p
    } else {
        phase = 0f
    }
    val clapperLift = if (shouldAnimate) kotlin.math.abs(sin(phase)) * 0.08f else 0f
    val glowPulse = if (shouldAnimate) 0.75f + 0.25f * sin(phase) else 0.65f
    val playPath = remember { Path() }

    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val corner = w * 0.28f
        val gradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFF833AB4),
                Color(0xFFFD1D1D),
                Color(0xFFFCB045)
            ),
            start = Offset(0f, h),
            end = Offset(w, 0f)
        )
        // Outer rounded-square frame
        drawRoundRect(
            brush = gradient,
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
            alpha = glowPulse
        )
        // Inner dark plate
        val inset = w * 0.12f
        drawRoundRect(
            color = Color(0xFF0E0B14),
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(w - inset * 2f, h - inset * 2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner * 0.72f, corner * 0.72f)
        )
        // Clapper bar with animated diagonal slashes
        val barY = h * (0.34f - clapperLift)
        drawLine(
            brush = gradient,
            start = Offset(inset + 1.dp.toPx(), barY),
            end = Offset(w - inset - 1.dp.toPx(), barY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        val slashShift = if (shouldAnimate) (sin(phase) * w * 0.04f) else 0f
        listOf(0.30f, 0.56f).forEach { frac ->
            val sx = w * frac + slashShift
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(sx, barY),
                end = Offset(sx - w * 0.09f, inset + 1.2.dp.toPx()),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Center pulsing play triangle
        val scale = if (shouldAnimate) 0.94f + 0.12f * kotlin.math.abs(sin(phase)) else 1f
        val triCx = w * 0.52f
        val triCy = h * 0.63f
        val r = w * 0.18f * scale
        playPath.reset()
        playPath.moveTo(triCx - r * 0.72f, triCy - r)
        playPath.lineTo(triCx + r * 0.95f, triCy)
        playPath.lineTo(triCx - r * 0.72f, triCy + r)
        playPath.close()
        drawPath(playPath, color = Color.White)
    }
}

/**
 * Custom animated YouTube Shorts emblem rendered directly in the compact leading slot
 * (zero blur; iconic twin-capsule lightning S-bolt pulsing on beat).
 */
@Composable
private fun AnimatedShortsIcon(
    isPlaying: Boolean,
    reducedMotion: Boolean,
    iconSize: Dp = 25.dp,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = isPlaying && !reducedMotion
    val phase: Float
    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "shorts_icon_fx")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "shorts_phase"
        )
        phase = p
    } else {
        phase = 0f
    }
    val bounce = if (shouldAnimate) 1f + 0.08f * sin(phase) else 1f
    val tilt = if (shouldAnimate) sin(phase) * 7f else 0f
    val playPath = remember { Path() }

    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Subtle red pulse ring behind emblem
        if (shouldAnimate) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF0033).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.54f
                ),
                radius = w * 0.54f,
                center = Offset(cx, cy)
            )
        }

        rotate(degrees = tilt, pivot = Offset(cx, cy)) {
            val bw = w * 0.52f * bounce
            val bh = h * 0.30f * bounce
            // Upper tilted crimson capsule
            rotate(degrees = -26f, pivot = Offset(cx, cy - h * 0.10f)) {
                drawRoundRect(
                    color = Color(0xFFFF0033),
                    topLeft = Offset(cx - bw / 2f, cy - h * 0.10f - bh / 2f),
                    size = androidx.compose.ui.geometry.Size(bw, bh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bh / 2f, bh / 2f)
                )
            }
            // Lower tilted crimson capsule
            rotate(degrees = -26f, pivot = Offset(cx, cy + h * 0.10f)) {
                drawRoundRect(
                    color = Color(0xFFFF2442),
                    topLeft = Offset(cx - bw / 2f, cy + h * 0.10f - bh / 2f),
                    size = androidx.compose.ui.geometry.Size(bw, bh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bh / 2f, bh / 2f)
                )
            }
            // Crisp white center play triangle
            val r = w * 0.145f * bounce
            playPath.reset()
            playPath.moveTo(cx - r * 0.65f, cy - r)
            playPath.lineTo(cx + r * 0.92f, cy)
            playPath.lineTo(cx - r * 0.65f, cy + r)
            playPath.close()
            drawPath(playPath, color = Color.White)
        }
    }
}

@Composable
private fun CircularRingIconBadge(
    progress: Float,
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    reducedMotion: Boolean
) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = AnimationEngine.floatProgressSpec(reducedMotion),
        label = "compact_ring_progress"
    )
    Box(
        modifier = Modifier.size(23.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(23.dp)) {
            val stroke = 2.dp.toPx()
            drawArc(
                color = tint.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = tint,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun CompactCenterSummary(
    activity: IslandActivity,
    textColor: Color,
    redactSensitiveContent: Boolean,
    modifier: Modifier = Modifier
) {
    val labelText = when (activity) {
        is IslandActivity.CallStatus -> activity.callerName
        is IslandActivity.SmartDropActivity -> if (redactSensitiveContent) "Origin Drop" else activity.displayTitle
        is IslandActivity.LiveProgressActivity -> activity.title
        is IslandActivity.TimerActivity -> activity.label
        is IslandActivity.StopwatchActivity -> activity.label
        is IslandActivity.FlashlightStatus -> "Flashlight"
        is IslandActivity.MediaPlayback -> activity.title
        is IslandActivity.NotificationAlert -> if (redactSensitiveContent) activity.appName else activity.title
        is IslandActivity.RingerStatus -> activity.mode.label
        is IslandActivity.BluetoothDeviceActivity -> activity.deviceName
        is IslandActivity.BatteryStatus -> activity.sourceLabel
        is IslandActivity.VolumeStatus -> activity.streamLabel
        is IslandActivity.DeviceStatusActivity -> activity.title
        is IslandActivity.AiAssistantActivity -> activity.statusLabel
    }

    Text(
        text = labelText,
        color = textColor,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun CompactTrailingIndicator(
    activity: IslandActivity,
    secondaryActivity: IslandActivity?,
    accentColor: Color,
    textColor: Color,
    insetColor: Color,
    prefs: IslandPreferences,
    redactSensitiveContent: Boolean,
    privacyDots: PrivacyDotState = PrivacyDotState(),
    activityCount: Int = 1
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (activity) {
            is IslandActivity.TimerActivity -> {
                Text(
                    text = TimeFormatter.formatDurationMs(activity.remainingMs),
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.StopwatchActivity -> {
                Text(
                    text = TimeFormatter.formatStopwatchMs(activity.elapsedMs),
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.LiveProgressActivity -> {
                Text(
                    text = activity.etaLabel,
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.SmartDropActivity -> {
                val badge = if (activity.kind == SmartIntentKind.OTP) "COPY" else activity.kind.label.substringBefore(" ")
                Text(
                    text = badge,
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.CallStatus -> {
                val elapsed = (SystemClock.elapsedRealtime() - activity.startedAtElapsedMs)
                    .coerceAtLeast(0L)
                Text(
                    text = if (activity.isOngoing) TimeFormatter.formatDurationMs(elapsed) else "Ring",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            is IslandActivity.BatteryStatus -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val watts = activity.chargingWatts
                    if (prefs.enableChargingTelemetry && watts != null && activity.isCharging) {
                        Text(
                            text = "${watts.roundToInt()}W",
                            color = accentColor.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                .testTag("compact_battery_watts")
                        )
                    }
                    Text(
                        text = "${activity.percentage}%",
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            is IslandActivity.BluetoothDeviceActivity -> {
                val bat = activity.batteryPercent
                Text(
                    text = if (bat != null) "$bat%" else "BT",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            is IslandActivity.VolumeStatus -> {
                val ratio = activity.currentVolume.toFloat() / activity.maxVolume.coerceAtLeast(1)
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio.coerceIn(0f, 1f),
                    animationSpec = AnimationEngine.floatProgressSpec(prefs.reducedMotion, prefs.animationSpeed),
                    label = "compact_volume_bar"
                )
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(insetColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedRatio)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                    )
                }
            }
            is IslandActivity.MediaPlayback -> {
                if (prefs.showPixelEqualizer) {
                    PixelEqualizerBars(
                        accentColor = accentColor,
                        isPlaying = activity.isPlaying,
                        animate = activity.isPlaying && prefs.enableLiveWaveform && !prefs.reducedMotion
                    )
                } else {
                    CompactAudioBars(
                        isPlaying = activity.isPlaying,
                        animate = activity.isPlaying && prefs.enableLiveWaveform && !prefs.reducedMotion,
                        accentColor = accentColor
                    )
                }
            }
            is IslandActivity.RingerStatus -> {
                Text(
                    text = if (activity.mode == RingerModeState.SILENT) "OFF" else "ON",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.FlashlightStatus -> {
                Text(
                    text = "ON",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.NotificationAlert -> {
                if (activity.otpCode != null && !redactSensitiveContent) {
                    Text(
                        text = activity.otpCode,
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }
            is IslandActivity.DeviceStatusActivity -> {
                Text(
                    text = if (activity.isActive) "ON" else "OFF",
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            is IslandActivity.AiAssistantActivity -> {
                if (activity.isListening || activity.isLiveSession || activity.isThinking) {
                    CompactAudioBars(
                        isPlaying = true,
                        animate = !prefs.reducedMotion,
                        accentColor = accentColor
                    )
                } else {
                    Text(
                        text = if (activity.executedTools.isNotEmpty()) "DONE" else "AI",
                        color = accentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (privacyDots.anyActive) {
            PrivacyIndicatorDots(privacyDots = privacyDots, dotSizeDp = 6)
        }

        if (secondaryActivity != null) {
            val secondaryTint = LiquidGlassEngine.activityTint(secondaryActivity.type)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(secondaryTint.copy(alpha = 0.24f))
                    .padding(horizontal = if (activityCount > 2) 5.dp else 3.5.dp, vertical = 3.dp)
                    .testTag("compact_secondary_indicator")
            ) {
                Icon(
                    imageVector = iconForActivity(secondaryActivity),
                    contentDescription = "Stacked activities: $activityCount",
                    tint = secondaryTint,
                    modifier = Modifier.size(11.dp)
                )
                if (activityCount > 2) {
                    Text(
                        text = "+${activityCount - 1}",
                        color = secondaryTint,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else if (activityCount > 2) {
            Text(
                text = "+${activityCount - 1}",
                color = accentColor,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                    .testTag("compact_stack_count_badge")
            )
        }
    }
}

/**
 * Flowing multi-harmonic 7-band wave visualizer for the compact pill.
 * Uses a single continuous phase driver with layered sine harmonics so motion feels
 * silky, liquid, and genuinely wavy while halting instantly when paused or reducedMotion=true.
 */
@Composable
private fun CompactAudioBars(
    isPlaying: Boolean,
    animate: Boolean,
    accentColor: Color
) {
    val phase: Float = if (animate) {
        val transition = rememberInfiniteTransition(label = "media_waveform")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
            label = "wave_phase"
        )
        p
    } else {
        0.9f
    }
    val brightTip = remember(accentColor) {
        Color(
            red = (accentColor.red + (1f - accentColor.red) * 0.55f).coerceIn(0f, 1f),
            green = (accentColor.green + (1f - accentColor.green) * 0.55f).coerceIn(0f, 1f),
            blue = (accentColor.blue + (1f - accentColor.blue) * 0.55f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val waveCount = 7
    Row(
        horizontalArrangement = Arrangement.spacedBy(1.7.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(17.dp)
            .testTag("compact_audio_waveform")
    ) {
        for (i in 0 until waveCount) {
            val h = when {
                animate -> {
                    val primary = sin(phase * 1.0f - i * 0.78f)
                    val harmonic = sin(phase * 2.0f + i * 1.15f)
                    val env = 0.68f + 0.32f * sin((i.toFloat() / (waveCount - 1)) * PI.toFloat())
                    val norm = ((0.52f + 0.34f * primary + 0.14f * harmonic) * env).coerceIn(0.18f, 1f)
                    3.6f + norm * 12.4f
                }
                isPlaying -> {
                    listOf(5.5f, 10.5f, 14f, 11.5f, 15f, 9.5f, 5.5f)[i]
                }
                else -> 3.4f
            }
            val barBrush = Brush.verticalGradient(
                colors = if (isPlaying) {
                    listOf(brightTip, accentColor, accentColor.copy(alpha = 0.78f))
                } else {
                    listOf(accentColor.copy(alpha = 0.45f), accentColor.copy(alpha = 0.32f))
                }
            )
            Box(
                modifier = Modifier
                    .width(2.0.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barBrush)
            )
        }
    }
}

@Composable
fun BitmapOrIconBadge(
    bitmap: Bitmap?,
    fallbackIcon: ImageVector,
    tint: Color,
    contentDescription: String,
    sizeDp: Int = 22,
    roundedSquare: Boolean = false
) {
    val badgeShape = if (roundedSquare) RoundedCornerShape((sizeDp * 0.28f).dp) else CircleShape
    AnimatedContent(
        targetState = bitmap,
        transitionSpec = { AnimationEngine.artworkTransition(reducedMotion = false) },
        label = "compact_artwork"
    ) { currentBitmap ->
        if (currentBitmap != null) {
            val imageBitmap = remember(currentBitmap) { currentBitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(badgeShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(sizeDp.dp)
                    .clip(badgeShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((sizeDp * 0.62f).dp)
                )
            }
        }
    }
}

fun iconForActivity(activity: IslandActivity): ImageVector {
    return when (activity) {
        is IslandActivity.CallStatus -> Icons.Rounded.Call
        is IslandActivity.SmartDropActivity -> when (activity.kind) {
            SmartIntentKind.OTP -> Icons.Rounded.Pin
            SmartIntentKind.URL -> Icons.Rounded.Link
            SmartIntentKind.PHONE -> Icons.Rounded.Call
            SmartIntentKind.EMAIL -> Icons.Rounded.Mail
            SmartIntentKind.ADDRESS -> Icons.Rounded.LocationOn
            SmartIntentKind.FLIGHT -> Icons.Rounded.Flight
            SmartIntentKind.IMAGE -> Icons.Rounded.Image
            SmartIntentKind.TEXT -> Icons.Rounded.AutoAwesome
        }
        is IslandActivity.LiveProgressActivity -> when (activity.journeyKind) {
            JourneyKind.DELIVERY -> Icons.Rounded.DeliveryDining
            JourneyKind.RIDE -> Icons.Rounded.LocalTaxi
            JourneyKind.FLIGHT -> Icons.Rounded.Flight
            JourneyKind.NAVIGATION -> navigationIconFor(activity.navigationDirection)
            JourneyKind.DOWNLOAD -> if (activity.isUpload) Icons.Rounded.Upload else Icons.Rounded.Download
            JourneyKind.VOICE_RECORDING -> Icons.Rounded.Mic
            JourneyKind.GENERIC -> Icons.Rounded.AutoAwesome
        }
        is IslandActivity.TimerActivity -> Icons.Rounded.Timer
        is IslandActivity.StopwatchActivity -> Icons.Rounded.AvTimer
        is IslandActivity.FlashlightStatus -> Icons.Rounded.FlashlightOn
        is IslandActivity.MediaPlayback -> Icons.Rounded.MusicNote
        is IslandActivity.NotificationAlert -> Icons.Rounded.NotificationsActive
        is IslandActivity.RingerStatus -> when (activity.mode) {
            RingerModeState.SILENT -> Icons.Rounded.NotificationsOff
            RingerModeState.VIBRATE -> Icons.Rounded.Vibration
            RingerModeState.RING -> Icons.Rounded.NotificationsActive
        }
        is IslandActivity.BluetoothDeviceActivity -> when (activity.category) {
            BluetoothCategory.HEADPHONES -> Icons.Rounded.Headphones
            BluetoothCategory.SPEAKER -> Icons.Rounded.Speaker
            BluetoothCategory.WATCH -> Icons.Rounded.Watch
            BluetoothCategory.CAR -> Icons.Rounded.DirectionsCar
            BluetoothCategory.GENERIC -> Icons.Rounded.BluetoothAudio
        }
        is IslandActivity.BatteryStatus -> when {
            activity.isLow -> Icons.Rounded.BatteryAlert
            activity.isFull -> Icons.Rounded.BatteryFull
            activity.isCharging -> Icons.Rounded.BatteryChargingFull
            else -> Icons.Rounded.BatteryFull
        }
        is IslandActivity.VolumeStatus -> if (activity.isMuted) {
            Icons.AutoMirrored.Rounded.VolumeOff
        } else {
            Icons.AutoMirrored.Rounded.VolumeUp
        }
        is IslandActivity.DeviceStatusActivity -> when (activity.kind) {
            DeviceStatusKind.WIFI -> Icons.Rounded.Wifi
            DeviceStatusKind.AIRPLANE -> Icons.Rounded.AirplanemodeActive
            DeviceStatusKind.DND -> Icons.Rounded.DoNotDisturbOn
            DeviceStatusKind.BATTERY_SAVER -> Icons.Rounded.BatterySaver
            DeviceStatusKind.ROTATION -> Icons.Rounded.ScreenLockRotation
            DeviceStatusKind.USB -> Icons.Rounded.Usb
            DeviceStatusKind.SCREEN_RECORDING -> Icons.Rounded.ScreenShare
        }
        is IslandActivity.AiAssistantActivity -> when {
            activity.isListening || activity.isLiveSession -> Icons.Rounded.Mic
            else -> Icons.Rounded.AutoAwesome
        }
    }
}

fun navigationIconFor(direction: NavigationDirection?): ImageVector = when (direction) {
    NavigationDirection.LEFT -> Icons.Rounded.TurnLeft
    NavigationDirection.RIGHT -> Icons.Rounded.TurnRight
    NavigationDirection.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    NavigationDirection.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    NavigationDirection.U_TURN -> Icons.Rounded.UTurnLeft
    NavigationDirection.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
    NavigationDirection.ARRIVE -> Icons.Rounded.Flag
    NavigationDirection.STRAIGHT -> Icons.Rounded.Straight
    null -> Icons.Rounded.Navigation
}
