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

@Immutable
data class UrlGuardExtendedColors(
  val warning: Color,
  val onWarning: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,
  val neutralBadge: Color,
  val onNeutralBadge: Color,
  val surfaceContainerLow: Color,
  val surfaceContainer: Color,
  val surfaceContainerHigh: Color,
)

private val DefaultExtendedColors =
  UrlGuardExtendedColors(
    warning = AmberWarning,
    onWarning = OnAmberWarning,
    warningContainer = AmberWarningContainer,
    onWarningContainer = OnAmberWarningContainer,
    neutralBadge = NeutralBadge,
    onNeutralBadge = OnNeutralBadge,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
  )

private val LocalUrlGuardColors = staticCompositionLocalOf { DefaultExtendedColors }

private val UrlGuardDarkColorScheme =
  darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = AmberWarning,
    onSecondary = OnAmberWarning,
    secondaryContainer = AmberWarningContainer,
    onSecondaryContainer = OnAmberWarningContainer,
    error = CrimsonDanger,
    onError = OnCrimsonDanger,
    errorContainer = CrimsonDangerContainer,
    onErrorContainer = OnCrimsonDangerContainer,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
  )

private val UrlGuardShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

object UrlGuardTheme {
  val extendedColors: UrlGuardExtendedColors
    @Composable get() = LocalUrlGuardColors.current
}

@Composable
fun UrlGuardTheme(content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalUrlGuardColors provides DefaultExtendedColors) {
    MaterialTheme(
      colorScheme = UrlGuardDarkColorScheme,
      typography = UrlGuardTypography,
      shapes = UrlGuardShapes,
      content = content,
    )
  }
}
