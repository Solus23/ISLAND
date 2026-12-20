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

/**
 * Shared surface tokens supporting System Default, Light, and Dark modes,
 * with toggleable soft dual-shadow Neumorphism or crisp flat classic styling.
 * Floating Dynamic Island overlay pills keep their pure opaque AMOLED black styling.
 */
@Immutable
data class NeumorphicColors(
    val isDark: Boolean,
    val useNeumorphism: Boolean = true,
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
    useNeumorphism = true,
    base = NeuDarkBg,
    panel = NeuDarkSurface,
    card = NeuDarkCard,
    inset = NeuDarkInset,
    border = NeuDarkBorder,
    highlightShadow = NeuDarkHighlight,
    castShadow = NeuDarkShadow,
    rimLight = Color(0xFF333D52),
    rimDark = Color(0xFF0E1117),
    ink = NeuDarkInk,
    mutedInk = NeuDarkMuted,
    success = EmeraldCharge,
    warning = AmberAlert,
    danger = CoralCall
)

val LightNeumorphicColors = NeumorphicColors(
    isDark = false,
    useNeumorphism = true,
    base = NeuLightBg,
    panel = NeuLightSurface,
    card = NeuLightCard,
    inset = NeuLightInset,
    border = NeuLightBorder,
    highlightShadow = NeuLightHighlight,
    castShadow = NeuLightShadow,
    rimLight = Color(0xFFFFFFFF),
    rimDark = Color(0xFFC5D0E0),
    ink = NeuLightInk,
    mutedInk = NeuLightMuted,
    success = NeuLightSuccess,
    warning = NeuLightWarning,
    danger = NeuLightDanger
)

val DarkClassicColors = NeumorphicColors(
    isDark = true,
    useNeumorphism = false,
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

val LightClassicColors = NeumorphicColors(
    isDark = false,
    useNeumorphism = false,
    base = ClassicLightBg,
    panel = ClassicLightSurface,
    card = ClassicLightSurface,
    inset = ClassicLightInset,
    border = ClassicLightBorder,
    highlightShadow = Color.White,
    castShadow = ClassicLightBorder,
    rimLight = ClassicLightBorder,
    rimDark = ClassicLightBorder,
    ink = NeuLightInk,
    mutedInk = NeuLightMuted,
    success = NeuLightSuccess,
    warning = NeuLightWarning,
    danger = NeuLightDanger
)

val LocalNeumorphicColors = staticCompositionLocalOf { DarkNeumorphicColors }
val LocalNeumorphismEnabled = staticCompositionLocalOf { true }
val LocalAppFontPack = staticCompositionLocalOf { com.example.dynamicisland.domain.model.AppFontPack.FREDOKA_CARTOON }
val LocalPillFontPack = staticCompositionLocalOf { com.example.dynamicisland.domain.model.AppFontPack.RIGHTEOUS_POP }

val MaterialTheme.neu: NeumorphicColors
    @Composable get() = LocalNeumorphicColors.current

private val DynamicIslandDarkNeumorphicScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF031A1A),
    primaryContainer = Color(0xFF0D2E2E),
    onPrimaryContainer = Color(0xFFA7F3EC),
    secondary = OriginViolet,
    onSecondary = CrystalWhite,
    secondaryContainer = Color(0xFF241C44),
    onSecondaryContainer = Color(0xFFE0D4FF),
    tertiary = EmeraldCharge,
    onTertiary = Color(0xFF042112),
    background = NeuDarkBg,
    onBackground = NeuDarkInk,
    surface = NeuDarkSurface,
    onSurface = NeuDarkInk,
    surfaceVariant = NeuDarkCard,
    onSurfaceVariant = NeuDarkMuted,
    outline = NeuDarkBorder,
    outlineVariant = Color(0xFF242B3A),
    error = CoralCall,
    onError = CrystalWhite
)

private val DynamicIslandAmoledColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF031A1A),
    primaryContainer = Color(0xFF0B2828),
    onPrimaryContainer = Color(0xFFA7F3EC),
    secondary = OriginViolet,
    onSecondary = CrystalWhite,
    secondaryContainer = Color(0xFF21183D),
    onSecondaryContainer = Color(0xFFE0D4FF),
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

private val DynamicIslandLightScheme = lightColorScheme(
    primary = NeuLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F3D39),
    secondary = NeuLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = NeuLightSuccess,
    onTertiary = Color.White,
    background = NeuLightBg,
    onBackground = NeuLightInk,
    surface = NeuLightSurface,
    onSurface = NeuLightInk,
    surfaceVariant = NeuLightCard,
    onSurfaceVariant = NeuLightMuted,
    outline = NeuLightBorder,
    outlineVariant = Color(0xFFD8E0EC),
    error = NeuLightDanger,
    onError = Color.White
)

val DynamicIslandShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DynamicIslandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useNeumorphism: Boolean = true,
    accentOverride: Color? = null,
    appFontPack: com.example.dynamicisland.domain.model.AppFontPack = com.example.dynamicisland.domain.model.AppFontPack.FREDOKA_CARTOON,
    pillFontPack: com.example.dynamicisland.domain.model.AppFontPack = com.example.dynamicisland.domain.model.AppFontPack.RIGHTEOUS_POP,
    content: @Composable () -> Unit
) {
    val neuColors = when {
        darkTheme && useNeumorphism -> DarkNeumorphicColors
        !darkTheme && useNeumorphism -> LightNeumorphicColors
        darkTheme -> DarkClassicColors
        else -> LightClassicColors
    }
    val baseScheme = when {
        darkTheme && useNeumorphism -> DynamicIslandDarkNeumorphicScheme
        darkTheme -> DynamicIslandAmoledColorScheme
        useNeumorphism -> DynamicIslandLightScheme
        else -> DynamicIslandLightScheme.copy(
            background = ClassicLightBg,
            surface = ClassicLightSurface,
            surfaceVariant = ClassicLightSurface,
            outline = ClassicLightBorder
        )
    }
    val colorScheme = if (accentOverride != null) {
        baseScheme.copy(primary = accentOverride)
    } else {
        baseScheme
    }
    val appTypography = androidx.compose.runtime.remember(appFontPack) {
        buildAppTypography(appFontPack)
    }

    CompositionLocalProvider(
        LocalNeumorphicColors provides neuColors,
        LocalNeumorphismEnabled provides useNeumorphism,
        LocalAppFontPack provides appFontPack,
        LocalPillFontPack provides pillFontPack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            shapes = DynamicIslandShapes,
            content = content
        )
    }
}
