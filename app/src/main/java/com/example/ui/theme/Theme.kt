package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SketchLightColorScheme =
  lightColorScheme(
    primary = GraphiteBlack,
    onPrimary = PaperSurface,
    primaryContainer = PaperElevated,
    onPrimaryContainer = GraphiteBlack,
    secondary = GraphiteMedium,
    onSecondary = PaperSurface,
    secondaryContainer = PaperShaded,
    onSecondaryContainer = GraphiteBlack,
    tertiary = GraphiteBlack,
    onTertiary = PureWhite,
    tertiaryContainer = PaperShaded,
    onTertiaryContainer = GraphiteBlack,
    background = PaperBackground,
    onBackground = GraphiteBlack,
    surface = PaperSurface,
    onSurface = GraphiteBlack,
    surfaceVariant = PaperSurface,
    onSurfaceVariant = GraphiteMedium,
    surfaceContainerHigh = PaperShaded,
    outline = GraphiteBlack,
    outlineVariant = GraphiteFaint,
  )

val PulseGridShapes =
  Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
  )

@Composable
fun PulseGridTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SketchLightColorScheme,
    typography = PulseGridTypography,
    shapes = PulseGridShapes,
    content = content,
  )
}
