package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.dynamicisland.domain.model.AppFontPack

/**
 * Bundled local static Google Fonts (zero network calls, instant offline rendering).
 */
val SyneDisplayFamily = FontFamily(
    Font(R.font.syne, FontWeight.Normal),
    Font(R.font.syne, FontWeight.Medium),
    Font(R.font.syne, FontWeight.SemiBold),
    Font(R.font.syne, FontWeight.Bold),
    Font(R.font.syne, FontWeight.ExtraBold)
)

val SoraBodyFamily = FontFamily(
    Font(R.font.sora, FontWeight.Normal),
    Font(R.font.sora, FontWeight.Medium),
    Font(R.font.sora, FontWeight.SemiBold),
    Font(R.font.sora, FontWeight.Bold)
)

val SpaceMonoFamily = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono, FontWeight.Medium),
    Font(R.font.space_mono, FontWeight.SemiBold),
    Font(R.font.space_mono, FontWeight.Bold)
)

// New Ghosty, Cartoon, Retro Pixel & Sci-Fi bundled fonts
val CreepsterGhostFamily = FontFamily(Font(R.font.creepster, FontWeight.Normal))
val NosiferHauntFamily = FontFamily(Font(R.font.nosifer, FontWeight.Normal))
val FredokaCartoonFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Normal),
    Font(R.font.fredoka, FontWeight.Medium),
    Font(R.font.fredoka, FontWeight.SemiBold),
    Font(R.font.fredoka, FontWeight.Bold)
)
val BungeeArcadeFamily = FontFamily(Font(R.font.bungee, FontWeight.Normal))
val RighteousPopFamily = FontFamily(Font(R.font.righteous, FontWeight.Normal))
val PermanentMarkerFamily = FontFamily(Font(R.font.permanent_marker, FontWeight.Normal))
val SilkscreenPixelFamily = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal),
    Font(R.font.silkscreen, FontWeight.Bold)
)
val OrbitronScifiFamily = FontFamily(
    Font(R.font.orbitron, FontWeight.Normal),
    Font(R.font.orbitron, FontWeight.Medium),
    Font(R.font.orbitron, FontWeight.SemiBold),
    Font(R.font.orbitron, FontWeight.Bold)
)
val AudiowideWaveFamily = FontFamily(Font(R.font.audiowide, FontWeight.Normal))
val NunitoRoundedFamily = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.Medium),
    Font(R.font.nunito, FontWeight.SemiBold),
    Font(R.font.nunito, FontWeight.Bold)
)

// Shared compatibility aliases
val PlusJakartaSansFamily = SoraBodyFamily
val JetBrainsMonoFamily = SpaceMonoFamily
val DisplayFontFamily = SyneDisplayFamily
val MonoFontFamily = SpaceMonoFamily

fun AppFontPack.displayFamily(): FontFamily = when (this) {
    AppFontPack.SYNE_CYBER -> SyneDisplayFamily
    AppFontPack.FREDOKA_CARTOON -> FredokaCartoonFamily
    AppFontPack.CREEPSTER_GHOST -> CreepsterGhostFamily
    AppFontPack.NOSIFER_HAUNT -> NosiferHauntFamily
    AppFontPack.BUNGEE_ARCADE -> BungeeArcadeFamily
    AppFontPack.RIGHTEOUS_POP -> RighteousPopFamily
    AppFontPack.MARKER_STREET -> PermanentMarkerFamily
    AppFontPack.SILKSCREEN_PIXEL -> SilkscreenPixelFamily
    AppFontPack.ORBITRON_SCIFI -> OrbitronScifiFamily
    AppFontPack.AUDIOWIDE_WAVE -> AudiowideWaveFamily
}

fun AppFontPack.bodyFamily(): FontFamily = when (this) {
    AppFontPack.FREDOKA_CARTOON,
    AppFontPack.CREEPSTER_GHOST,
    AppFontPack.NOSIFER_HAUNT,
    AppFontPack.BUNGEE_ARCADE,
    AppFontPack.RIGHTEOUS_POP,
    AppFontPack.MARKER_STREET -> NunitoRoundedFamily
    AppFontPack.SILKSCREEN_PIXEL -> SpaceMonoFamily
    AppFontPack.ORBITRON_SCIFI,
    AppFontPack.AUDIOWIDE_WAVE,
    AppFontPack.SYNE_CYBER -> SoraBodyFamily
}

fun AppFontPack.monoFamily(): FontFamily = when (this) {
    AppFontPack.SILKSCREEN_PIXEL -> SilkscreenPixelFamily
    else -> SpaceMonoFamily
}

fun buildAppTypography(fontPack: AppFontPack): Typography {
    val display = fontPack.displayFamily()
    val body = fontPack.bodyFamily()
    val mono = fontPack.monoFamily()
    // Slight letter-spacing relaxation for bold/spooky display faces so glyphs never crowd.
    val headlineTracking = when (fontPack) {
        AppFontPack.CREEPSTER_GHOST, AppFontPack.NOSIFER_HAUNT -> 0.5.sp
        AppFontPack.BUNGEE_ARCADE, AppFontPack.SILKSCREEN_PIXEL -> 0.25.sp
        else -> (-0.35).sp
    }
    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = 48.sp,
            letterSpacing = headlineTracking
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = headlineTracking
        ),
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = headlineTracking
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = 31.sp,
            letterSpacing = headlineTracking
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = headlineTracking
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            letterSpacing = headlineTracking
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 18.5.sp,
            lineHeight = 24.sp,
            letterSpacing = headlineTracking
        ),
        titleMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            lineHeight = 21.sp,
            letterSpacing = if (fontPack == AppFontPack.CREEPSTER_GHOST || fontPack == AppFontPack.NOSIFER_HAUNT) 0.4.sp else 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.05.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            letterSpacing = 0.05.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.15.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            letterSpacing = 0.15.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.25.sp
        ),
        labelSmall = TextStyle(
            fontFamily = mono,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.35.sp
        )
    )
}

val Typography: Typography = buildAppTypography(AppFontPack.FREDOKA_CARTOON)
