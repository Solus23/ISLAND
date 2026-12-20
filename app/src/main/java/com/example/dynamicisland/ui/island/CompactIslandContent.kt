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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.roundToInt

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
    modifier: Modifier = Modifier
) {
    val accentColor = tokens.accentColor
    val textColor = tokens.primaryTextColor
    val showPrivacyDots = prefs.enablePrivacyDots && privacyDots.anyActive
    val useSplitWings = cutoutNoGoWidthDp > 0f && prefs.pillAlignment == PillAlignment.CENTER

    if (primaryActivity == null) {
        val idleWidthDp = if (useSplitWings) {
            maxOf(prefs.compactWidthDp, cutoutNoGoWidthDp + 44f).coerceAtMost(176f)
        } else {
            prefs.compactWidthDp.coerceIn(104f, 168f)
        }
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
                    horizontalArrangement = if (useSplitWings) Arrangement.End else Arrangement.Center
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

    if (useSplitWings) {
        // Strict split-wing layout: left wing holds icon/art, center camera zone stays 100% pure black,
        // right wing holds live visualizer/timer/badge — zero pixels behind the physical camera lens!
        Row(
            modifier = modifier
                .height(prefs.compactHeightDp.coerceAtLeast(32f).dp)
                .padding(horizontal = 9.dp)
                .testTag("compact_active_pill"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.widthIn(min = 26.dp, max = 44.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                CompactLeadingVisual(
                    activity = primaryActivity,
                    accentColor = accentColor,
                    prefs = prefs
                )
            }

            // Protected camera cutout no-go zone (100% pure black empty spacer)
            Spacer(
                modifier = Modifier
                    .width(cutoutNoGoWidthDp.dp)
                    .height(prefs.compactHeightDp.coerceAtLeast(32f).dp)
                    .background(Color.Black)
                    .testTag("camera_cutout_nogo_zone")
            )

            Box(
                modifier = Modifier.widthIn(min = 28.dp, max = 66.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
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
        return
    }

    Row(
        modifier = modifier
            .height(prefs.compactHeightDp.coerceAtLeast(32f).dp)
            .padding(horizontal = 10.dp)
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
                Box(
                    modifier = Modifier
                        .size((badgeSizeDp + 2).dp)
                        .clip(RoundedCornerShape(((badgeSizeDp + 2) * 0.28f).dp))
                        .border(
                            width = 1.dp,
                            color = accentColor.copy(alpha = if (activity.isPlaying) 0.55f else 0.22f),
                            shape = RoundedCornerShape(((badgeSizeDp + 2) * 0.28f).dp)
                        )
                        .testTag("compact_media_cover_art"),
                    contentAlignment = Alignment.Center
                ) {
                    BitmapOrIconBadge(
                        bitmap = activity.artwork,
                        fallbackIcon = Icons.Rounded.MusicNote,
                        tint = accentColor,
                        contentDescription = "${activity.title} cover art",
                        sizeDp = badgeSizeDp,
                        roundedSquare = true
                    )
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
 * 5-bar iOS-style live audio visualizer. Stops running its infinite transition immediately
 * when paused, disabled, or reduced motion is enabled to stay battery-friendly.
 */
@Composable
private fun CompactAudioBars(
    isPlaying: Boolean,
    animate: Boolean,
    accentColor: Color
) {
    val heightsDp: List<Float> = if (animate) {
        val transition = rememberInfiniteTransition(label = "media_waveform")
        val b1 by transition.animateFloat(
            initialValue = 4f,
            targetValue = 13f,
            animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar1"
        )
        val b2 by transition.animateFloat(
            initialValue = 14f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar2"
        )
        val b3 by transition.animateFloat(
            initialValue = 6f,
            targetValue = 15f,
            animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar3"
        )
        val b4 by transition.animateFloat(
            initialValue = 12f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar4"
        )
        val b5 by transition.animateFloat(
            initialValue = 5f,
            targetValue = 10f,
            animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar5"
        )
        listOf(b1, b2, b3, b4, b5)
    } else if (isPlaying) {
        listOf(6f, 12f, 9f, 14f, 7f)
    } else {
        listOf(3.5f, 3.5f, 3.5f, 3.5f, 3.5f)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(16.dp)
            .testTag("compact_audio_waveform")
    ) {
        heightsDp.forEachIndexed { idx, h ->
            val alpha = if (isPlaying) (0.78f + (idx % 2) * 0.22f) else 0.45f
            Box(
                modifier = Modifier
                    .width(2.2.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = alpha))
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
