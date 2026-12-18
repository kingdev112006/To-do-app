package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AppLightColorScheme =
  lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = IndigoLight,
    onPrimaryContainer = IndigoDark,
    secondary = PurpleSecondary,
    onSecondary = SurfaceWhite,
    secondaryContainer = PurpleLight,
    onSecondaryContainer = IndigoDark,
    background = BackgroundCanvas,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = DangerRed,
    onError = SurfaceWhite,
    errorContainer = DangerRedContainer,
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = AppLightColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
