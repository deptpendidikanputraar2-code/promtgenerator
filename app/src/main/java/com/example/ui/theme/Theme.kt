package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PromptForgeDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = OnCyanDark,
    primaryContainer = CyanDeepContainer,
    onPrimaryContainer = CyanElectric,
    secondary = IndigoPulse,
    onSecondary = OnIndigoDark,
    secondaryContainer = IndigoDeepContainer,
    onSecondaryContainer = IndigoPulse,
    tertiary = AmberForge,
    onTertiary = OnAmberDark,
    tertiaryContainer = AmberDeepContainer,
    onTertiaryContainer = AmberForge,
    background = ObsidianCanvas,
    onBackground = InkPrimaryDark,
    surface = MidnightSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = SlateSurfaceContainer,
    onSurfaceVariant = InkSecondaryDark,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SlateSurfaceContainer,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = ElevatedSlate,
    outline = BorderHairline,
    outlineVariant = BorderHairline,
    error = CoralError,
    onError = OnCyanDark,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

private val PromptForgeLightColorScheme = lightColorScheme(
    primary = CyanPrimaryLight,
    onPrimary = WhiteSurfaceLight,
    primaryContainer = CyanContainerLight,
    onPrimaryContainer = OnCyanDark,
    secondary = IndigoSecondaryLight,
    onSecondary = WhiteSurfaceLight,
    secondaryContainer = IndigoContainerLight,
    onSecondaryContainer = OnIndigoDark,
    tertiary = AmberTertiaryLight,
    onTertiary = WhiteSurfaceLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberDark,
    background = PaperCanvasLight,
    onBackground = InkPrimaryLight,
    surface = WhiteSurfaceLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = SoftTintLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = BorderLight,
    outlineVariant = BorderLight
)

val PromptForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PromptForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PromptForgeDarkColorScheme else PromptForgeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PromptForgeShapes,
        content = content
    )
}
