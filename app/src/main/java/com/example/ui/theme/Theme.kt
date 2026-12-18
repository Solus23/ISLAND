package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DynamicIslandDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001E2B),
    primaryContainer = Color(0xFF0F2B3D),
    onPrimaryContainer = Color(0xFFBFE9FF),
    secondary = OriginViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF271D45),
    onSecondaryContainer = Color(0xFFE2D9FF),
    tertiary = EmeraldCharge,
    onTertiary = Color(0xFF002114),
    background = ObsidianBg,
    onBackground = CrystalWhite,
    surface = ObsidianSurface,
    onSurface = CrystalWhite,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = FrostMuted,
    outline = ObsidianStroke,
    error = CoralCall
)

private val DynamicIslandLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = MistBackground,
    onBackground = SlateInk,
    surface = MistSurface,
    onSurface = SlateInk,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = Color(0x220F172A),
    error = Color(0xFFDC2626)
)

val DynamicIslandShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun DynamicIslandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DynamicIslandDarkColorScheme
        else -> DynamicIslandLightColorScheme
    }

    val colorScheme = if (accentOverride != null) {
        baseScheme.copy(primary = accentOverride)
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DynamicIslandShapes,
        content = content
    )
}
