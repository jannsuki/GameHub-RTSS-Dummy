package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GameHubDarkColorScheme =
  darkColorScheme(
    primary = RtssOrange,
    onPrimary = Color(0xFF140900),
    primaryContainer = RtssOrangeDim,
    onPrimaryContainer = RtssOrangeBright,
    secondary = TelemetryCyan,
    onSecondary = Color(0xFF001F24),
    secondaryContainer = Color(0xFF082E36),
    onSecondaryContainer = TelemetryCyan,
    tertiary = TelemetryGreen,
    onTertiary = Color(0xFF0A1D00),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonElevated,
    surfaceContainerHigh = CarbonHighest,
    surfaceContainerHighest = Color(0xFF2B3245),
    outline = CarbonBorder,
    outlineVariant = Color(0xFF1F2533),
    error = TelemetryRed,
    onError = Color.White,
  )

val GameHubShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
  )

@Composable
fun GameHubRtssTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = GameHubDarkColorScheme,
    typography = Typography,
    shapes = GameHubShapes,
    content = content,
  )
}
