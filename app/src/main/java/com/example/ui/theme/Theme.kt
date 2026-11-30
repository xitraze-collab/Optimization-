package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OptimizColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = Color(0xFF001F24),
    primaryContainer = CyberCyanDark,
    onPrimaryContainer = CyberCyan,
    secondary = FreeFireOrange,
    onSecondary = Color(0xFF280D00),
    secondaryContainer = FreeFireOrangeDark,
    onSecondaryContainer = Color(0xFFFFB784),
    tertiary = EmeraldActive,
    onTertiary = Color(0xFF00210E),
    tertiaryContainer = EmeraldDark,
    onTertiaryContainer = EmeraldActive,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = CarbonSurfaceElevated,
    outline = CarbonBorder,
    error = DangerCrimson,
    onError = Color.White
)

private val OptimizShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun OptimizTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OptimizColorScheme,
        typography = OptimizTypography,
        shapes = OptimizShapes,
        content = content
    )
}
