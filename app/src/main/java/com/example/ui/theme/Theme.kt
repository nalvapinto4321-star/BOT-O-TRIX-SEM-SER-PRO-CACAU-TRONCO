package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrickSensiDarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = VoidObsidian,
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberCyan,
    secondary = PlasmaCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = PlasmaCrimsonContainer,
    onSecondaryContainer = PlasmaCrimson,
    tertiary = VoltLime,
    onTertiary = VoidObsidian,
    tertiaryContainer = VoltLimeContainer,
    onTertiaryContainer = VoltLime,
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = CarbonNavy,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DeepSpace,
    surfaceContainerLow = CarbonNavy,
    surfaceContainer = ElevatedNavy,
    surfaceContainerHigh = HighNavy,
    surfaceContainerHighest = HighNavy,
    outline = OutlineCyber,
    outlineVariant = OutlineCyber.copy(alpha = 0.6f),
    error = PlasmaCrimson,
    onError = TextPrimary,
    errorContainer = PlasmaCrimsonContainer,
    onErrorContainer = TextPrimary,
)

private val TrickSensiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TrickSensiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TrickSensiDarkColorScheme,
        typography = TrickSensiTypography,
        shapes = TrickSensiShapes,
        content = content,
    )
}
