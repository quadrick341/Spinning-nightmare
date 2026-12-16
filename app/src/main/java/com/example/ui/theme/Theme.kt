package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val DimensionZeroDarkScheme = darkColorScheme(
  primary = CrimsonPrimary,
  onPrimary = VoidBlack,
  primaryContainer = CrimsonContainer,
  onPrimaryContainer = TextPrimary,
  secondary = CyanSaviour,
  onSecondary = VoidBlack,
  secondaryContainer = CyanContainer,
  onSecondaryContainer = CyanSaviour,
  tertiary = AmberChaos,
  onTertiary = VoidBlack,
  tertiaryContainer = AmberContainer,
  onTertiaryContainer = AmberChaos,
  background = VoidBlack,
  onBackground = TextPrimary,
  surface = ObsidianSurface,
  onSurface = TextPrimary,
  surfaceVariant = ObsidianElevated,
  onSurfaceVariant = TextMuted,
  outline = ObsidianBorder,
  error = CrimsonPrimary,
  onError = VoidBlack,
)

private val DimensionZeroShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
)

@Composable
fun DimensionZeroTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = DimensionZeroDarkScheme,
    typography = DimensionZeroTypography,
    shapes = DimensionZeroShapes,
    content = content,
  )
}
