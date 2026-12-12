package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = TextPrimary,
    primaryContainer = ElectricCoralContainer,
    onPrimaryContainer = TextPrimary,
    secondary = CyberMint,
    onSecondary = StudioObsidian,
    secondaryContainer = CyberMintContainer,
    onSecondaryContainer = CyberMint,
    tertiary = ViralAmber,
    onTertiary = StudioObsidian,
    tertiaryContainer = ViralAmberContainer,
    onTertiaryContainer = ViralAmber,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = StudioOutline,
    outlineVariant = StudioOutline.copy(alpha = 0.5f),
    error = ErrorRed,
    onError = StudioObsidian,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

val ClipForgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipForgeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = ClipForgeTypography,
        shapes = ClipForgeShapes,
        content = content
    )
}
