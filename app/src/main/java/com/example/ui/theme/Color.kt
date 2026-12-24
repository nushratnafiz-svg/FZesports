package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// FZ Esports Sharper Tactical Dark Palette
val Obsidian = Color(0xFF0A0D14)
val ObsidianDeep = Color(0xFF06080D)
val SlateSurface = Color(0xFF111622)
val SlateElevated = Color(0xFF182032)
val SlateBorder = Color(0xFF233048)
val SlateBorderBright = Color(0xFF334566)

val FlameOrange = Color(0xFFFF5E14)
val EmberRed = Color(0xFFD63010)
val MoltenGold = Color(0xFFFFB800)
val CreamWhite = Color(0xFFFFF6EB)
val MutedGray = Color(0xFF8C96AA)
val SubtleGray = Color(0xFF5A657A)

val LiveCyan = Color(0xFF00E5FF)
val EmeraldGreen = Color(0xFF00DC6A)
val AlertRed = Color(0xFFFF3B4E)
val VioletAccent = Color(0xFF9D4EDD)
val BkashPink = Color(0xFFE2136E)
val NagadOrange = Color(0xFFF6921E)
val RocketPurple = Color(0xFF8C3494)
val UpayBlue = Color(0xFF0088CE)

val FlameGradient = Brush.linearGradient(
    colors = listOf(FlameOrange, EmberRed)
)

val FlameHorizontalGradient = Brush.horizontalGradient(
    colors = listOf(FlameOrange, EmberRed)
)

val GoldFlameGradient = Brush.linearGradient(
    colors = listOf(MoltenGold, FlameOrange, EmberRed)
)

val WalletCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF2B1308), Color(0xFF1A1215), Color(0xFF12141E))
)

val CyanLiveGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF004855), Color(0xFF0E1B24))
)
