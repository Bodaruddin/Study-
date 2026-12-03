package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Study Hub Brand Colors (matching reference dashboards)
val RoyalBlue = Color(0xFF1D4ED8)
val ElectricBlue = Color(0xFF2563EB)
val SkyBlue = Color(0xFF38BDF8)
val SoftSkyBlue = Color(0xFFBAE6FD)
val DeepPurple = Color(0xFF5B21B6)
val RoyalPurple = Color(0xFF6D28D9)
val VibrantViolet = Color(0xFF7C3AED)
val SoftLavender = Color(0xFFEDE9FE)
val LavenderSurface = Color(0xFFF3E8FF)

// Secondary & Accents
val CyanAccent = Color(0xFF06B6D4)
val EmeraldGreen = Color(0xFF16A34A)
val BrightGreen = Color(0xFF22C55E)
val SoftMint = Color(0xFFDCFCE7)
val WarmOrange = Color(0xFFEA580C)
val BrightAmber = Color(0xFFF59E0B)
val SoftAmber = Color(0xFFFEF3C7)
val VibrantPink = Color(0xFFEC4899)
val RosePink = Color(0xFFF43F5E)
val SoftPink = Color(0xFFFCE7F3)
val GoldAccent = Color(0xFFFBBF24)

// Surfaces & Text
val IceBackgroundTop = Color(0xFFF3F7FF)
val IceBackgroundBottom = Color(0xFFEAF1FF)
val PureWhite = Color(0xFFFFFFFF)
val CardBorderLight = Color(0xFFE2E8F0)
val DarkNavy = Color(0xFF0F172A)
val SlateText = Color(0xFF475569)
val MutedSlate = Color(0xFF64748B)
val StudentNavDark = Color(0xFF101935)
val StudentNavDarkEnd = Color(0xFF1B274B)
val DangerRed = Color(0xFFDC2626)

// Gradients
val HeroBannerGradient = Brush.linearGradient(
  colors = listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF7C3AED))
)

val BlueTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))
)

val GreenTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFF4ADE80), Color(0xFF16A34A))
)

val OrangeTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFFFBBF24), Color(0xFFEA580C))
)

val PurpleTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFFA855F7), Color(0xFF6D28D9))
)

val CyanTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFF22D3EE), Color(0xFF0284C7))
)

val PinkTileGradient = Brush.linearGradient(
  colors = listOf(Color(0xFFF472B6), Color(0xFFE11D48))
)

val StudentActiveNavPillGradient = Brush.linearGradient(
  colors = listOf(Color(0xFF8B5CF6), Color(0xFF5B21B6))
)

val AdminStatBlueGradient = Brush.verticalGradient(
  colors = listOf(Color(0xFFD6F0FF), Color(0xFF60B8FF))
)

val AdminStatGreenGradient = Brush.verticalGradient(
  colors = listOf(Color(0xFFD5F9D7), Color(0xFF4CE07A))
)

val AdminStatOrangeGradient = Brush.verticalGradient(
  colors = listOf(Color(0xFFFFF0B8), Color(0xFFFFA834))
)

val AdminStatPurpleGradient = Brush.verticalGradient(
  colors = listOf(Color(0xFFEFD9FF), Color(0xFFB36BFF))
)

val AppStatusMintGradient = Brush.horizontalGradient(
  colors = listOf(Color(0xFFD9FBE6), Color(0xFFDFF4FF))
)

fun subjectGradientForKey(colorKey: String): Brush =
  when (colorKey.lowercase()) {
    "blue" -> BlueTileGradient
    "green" -> GreenTileGradient
    "purple" -> PurpleTileGradient
    "orange" -> OrangeTileGradient
    "cyan" -> CyanTileGradient
    "pink" -> PinkTileGradient
    else -> BlueTileGradient
  }

fun subjectAccentColorForKey(colorKey: String): Color =
  when (colorKey.lowercase()) {
    "blue" -> ElectricBlue
    "green" -> EmeraldGreen
    "purple" -> RoyalPurple
    "orange" -> WarmOrange
    "cyan" -> CyanAccent
    "pink" -> VibrantPink
    else -> ElectricBlue
  }
