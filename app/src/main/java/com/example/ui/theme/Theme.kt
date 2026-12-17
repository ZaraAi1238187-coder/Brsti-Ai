package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ZaraDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianDeep,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = NeonCyanGlow,
    secondary = ElectricViolet,
    onSecondary = TextPrimary,
    secondaryContainer = ElectricVioletDim,
    onSecondaryContainer = ElectricVioletGlow,
    tertiary = SolarAmber,
    onTertiary = ObsidianDeep,
    tertiaryContainer = SolarAmberDim,
    onTertiaryContainer = SolarAmber,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = ObsidianNight,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianNight,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianBorder,
    outlineVariant = ObsidianSurfaceElevated,
    error = CrimsonAlert,
    onError = TextPrimary
)

@Composable
fun ZaraAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZaraDarkColorScheme,
        typography = ZaraTypography,
        content = content
    )
}
