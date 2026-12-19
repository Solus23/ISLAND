package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Centralized opaque AMOLED surface tokens shared across companion screens and dialogs.
 * Legacy property names are retained to preserve existing component signatures while
 * enforcing zero glass, zero blur, and zero light surfaces everywhere.
 */
@Immutable
data class NeumorphicColors(
    val isDark: Boolean,
    val base: Color,
    val panel: Color,
    val card: Color,
    val inset: Color,
    val border: Color,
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

val DarkNeumorphicColors = NeumorphicColors(
    isDark = true,
    base = AmoledBlack,
    panel = CharcoalPanel,
    card = CharcoalCard,
    inset = CharcoalInset,
    border = CharcoalBorder,
    highlightShadow = CharcoalBorder,
    castShadow = AmoledBlack,
    rimLight = CharcoalBorder,
    rimDark = CharcoalBorderSubtle,
    ink = CrystalWhite,
    mutedInk = FrostMuted,
    success = EmeraldCharge,
    warning = AmberAlert,
    danger = CoralCall
)

// Strictly mapped to opaque AMOLED dark — light mode is disabled project-wide.
val LightNeumorphicColors = DarkNeumorphicColors

val LocalNeumorphicColors = staticCompositionLocalOf { DarkNeumorphicColors }

val MaterialTheme.neu: NeumorphicColors
    @Composable get() = LocalNeumorphicColors.current

private val DynamicIslandAmoledColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF031722),
    primaryContainer = Color(0xFF132635),
    onPrimaryContainer = Color(0xFFBFE9FF),
    secondary = OriginViolet,
    onSecondary = CrystalWhite,
    secondaryContainer = Color(0xFF231B3B),
    onSecondaryContainer = Color(0xFFE2D9FF),
    tertiary = EmeraldCharge,
    onTertiary = Color(0xFF042112),
    background = AmoledBlack,
    onBackground = CrystalWhite,
    surface = CharcoalPanel,
    onSurface = CrystalWhite,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = FrostMuted,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorderSubtle,
    error = CoralCall,
    onError = CrystalWhite
)

val DynamicIslandShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DynamicIslandTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = if (accentOverride != null) {
        DynamicIslandAmoledColorScheme.copy(primary = accentOverride)
    } else {
        DynamicIslandAmoledColorScheme
    }

    CompositionLocalProvider(LocalNeumorphicColors provides DarkNeumorphicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = DynamicIslandShapes,
            content = content
        )
    }
}
