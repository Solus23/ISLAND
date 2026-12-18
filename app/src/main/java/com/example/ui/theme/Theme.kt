package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NeumorphicColors(
    val isDark: Boolean,
    val base: Color,
    val inset: Color,
    val highlightShadow: Color,
    val castShadow: Color,
    val rimLight: Color,
    val rimDark: Color,
    val ink: Color,
    val mutedInk: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

val LightNeumorphicColors = NeumorphicColors(
    isDark = false,
    base = NeuLightBg,
    inset = NeuLightInset,
    highlightShadow = NeuLightHighlight.copy(alpha = 0.92f),
    castShadow = NeuLightShadow.copy(alpha = 0.78f),
    rimLight = Color.White.copy(alpha = 0.72f),
    rimDark = NeuLightShadow.copy(alpha = 0.34f),
    ink = NeuLightInk,
    mutedInk = NeuLightMuted,
    success = NeuLightSuccess,
    warning = NeuLightWarning,
    danger = NeuLightDanger
)

val DarkNeumorphicColors = NeumorphicColors(
    isDark = true,
    base = NeuDarkBg,
    inset = NeuDarkInset,
    highlightShadow = NeuDarkHighlight.copy(alpha = 0.88f),
    castShadow = NeuDarkShadow.copy(alpha = 0.92f),
    rimLight = Color.White.copy(alpha = 0.08f),
    rimDark = Color.Black.copy(alpha = 0.40f),
    ink = NeuDarkInk,
    mutedInk = NeuDarkMuted,
    success = EmeraldCharge,
    warning = AmberAlert,
    danger = CoralCall
)

val LocalNeumorphicColors = staticCompositionLocalOf { LightNeumorphicColors }

val MaterialTheme.neu: NeumorphicColors
    @Composable get() = LocalNeumorphicColors.current

private val DynamicIslandLightColorScheme = lightColorScheme(
    primary = NeuLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAF8),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = NeuLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5DDF9),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = NeuLightSuccess,
    onTertiary = Color.White,
    background = NeuLightBg,
    onBackground = NeuLightInk,
    surface = NeuLightSurface,
    onSurface = NeuLightInk,
    surfaceVariant = NeuLightInset,
    onSurfaceVariant = NeuLightMuted,
    outline = NeuLightShadow.copy(alpha = 0.55f),
    error = NeuLightDanger
)

private val DynamicIslandDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001E2B),
    primaryContainer = Color(0xFF1A2D3D),
    onPrimaryContainer = Color(0xFFBFE9FF),
    secondary = OriginViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF282040),
    onSecondaryContainer = Color(0xFFE2D9FF),
    tertiary = EmeraldCharge,
    onTertiary = Color(0xFF002114),
    background = NeuDarkBg,
    onBackground = NeuDarkInk,
    surface = NeuDarkSurface,
    onSurface = NeuDarkInk,
    surfaceVariant = NeuDarkInset,
    onSurfaceVariant = NeuDarkMuted,
    outline = Color.White.copy(alpha = 0.14f),
    error = CoralCall
)

val DynamicIslandShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun DynamicIslandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) DynamicIslandDarkColorScheme else DynamicIslandLightColorScheme
    val colorScheme = if (accentOverride != null) {
        val adaptedAccent = if (!darkTheme) darkenForLightNeumorphism(accentOverride) else accentOverride
        baseScheme.copy(primary = adaptedAccent)
    } else {
        baseScheme
    }
    val neuColors = if (darkTheme) DarkNeumorphicColors else LightNeumorphicColors

    CompositionLocalProvider(LocalNeumorphicColors provides neuColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = DynamicIslandShapes,
            content = content
        )
    }
}

private fun darkenForLightNeumorphism(color: Color): Color {
    return Color(
        red = (color.red * 0.72f).coerceIn(0f, 1f),
        green = (color.green * 0.72f).coerceIn(0f, 1f),
        blue = (color.blue * 0.78f).coerceIn(0f, 1f),
        alpha = 1f
    )
}
