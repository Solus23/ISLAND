package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Strict Opaque AMOLED Dark Palette — Zero Glass, Zero Blur, Zero Translucency
val AmoledBlack = Color(0xFF000000)
val CharcoalPanel = Color(0xFF12141A)
val CharcoalCard = Color(0xFF191D26)
val CharcoalCardHigh = Color(0xFF212633)
val CharcoalInset = Color(0xFF0D0F14)
val CharcoalBorder = Color(0xFF2A2F3D)
val CharcoalBorderSubtle = Color(0xFF1E222D)

// Refined Blue & Violet Accent Palette
val ElectricCyan = Color(0xFF38BDF8)
val OriginViolet = Color(0xFF8B5CF6)
val EmeraldCharge = Color(0xFF22C55E)
val AmberAlert = Color(0xFFF59E0B)
val CoralCall = Color(0xFFEF4444)
val RosePulse = Color(0xFFF43F5E)

// Typography Neutrals (High-contrast on opaque dark surfaces)
val CrystalWhite = Color(0xFFF3F4F6)
val FrostMuted = Color(0xFF9CA3AF)
val SlateDim = Color(0xFF6B7280)

// Legacy Compatibility Aliases (all mapped strictly to opaque dark tokens)
val ObsidianBg = AmoledBlack
val ObsidianSurface = CharcoalPanel
val ObsidianSurfaceHigh = CharcoalCard
val ObsidianCard = CharcoalCard
val ObsidianStroke = CharcoalBorder

val NeuLightBg = AmoledBlack
val NeuLightSurface = CharcoalPanel
val NeuLightInset = CharcoalInset
val NeuLightHighlight = CharcoalBorder
val NeuLightShadow = AmoledBlack
val NeuLightInk = CrystalWhite
val NeuLightMuted = FrostMuted
val NeuLightPrimary = ElectricCyan
val NeuLightSecondary = OriginViolet
val NeuLightSuccess = EmeraldCharge
val NeuLightWarning = AmberAlert
val NeuLightDanger = CoralCall

val NeuDarkBg = AmoledBlack
val NeuDarkSurface = CharcoalPanel
val NeuDarkInset = CharcoalInset
val NeuDarkHighlight = CharcoalBorder
val NeuDarkShadow = AmoledBlack
val NeuDarkInk = CrystalWhite
val NeuDarkMuted = FrostMuted

val MistBackground = AmoledBlack
val MistSurface = CharcoalPanel
val MistSurfaceVariant = CharcoalInset
val SlateInk = CrystalWhite
val SlateMuted = FrostMuted
