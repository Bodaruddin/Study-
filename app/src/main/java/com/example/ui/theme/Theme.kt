package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudyHubLightColorScheme =
  lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SoftLavender,
    onPrimaryContainer = DeepPurple,
    secondary = RoyalPurple,
    onSecondary = PureWhite,
    secondaryContainer = SoftSkyBlue,
    onSecondaryContainer = DarkNavy,
    tertiary = CyanAccent,
    onTertiary = PureWhite,
    background = IceBackgroundTop,
    onBackground = DarkNavy,
    surface = PureWhite,
    onSurface = DarkNavy,
    surfaceVariant = ColorTokens.SurfaceTint,
    onSurfaceVariant = SlateText,
    outline = CardBorderLight,
    error = DangerRed,
    onError = PureWhite,
  )

private object ColorTokens {
  val SurfaceTint = androidx.compose.ui.graphics.Color(0xFFF1F5FD)
}

val StudyHubShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun StudyHubTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StudyHubLightColorScheme,
    typography = StudyHubTypography,
    shapes = StudyHubShapes,
    content = content,
  )
}
