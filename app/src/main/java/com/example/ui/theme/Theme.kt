package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FitTrackDarkColorScheme = darkColorScheme(
    primary = LabViolet,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF281D52),
    onPrimaryContainer = Color(0xFFDDD6FE),
    secondary = LabBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF12284E),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = LabIndigo,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = ObsidianBorder,
    error = RoseAlert,
    onError = ObsidianBg
)

private val FitTrackLightColorScheme = lightColorScheme(
    primary = LabVioletDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF4C1D95),
    secondary = Color(0xFF1D4ED8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    background = CrispBg,
    onBackground = LightTextPrimary,
    surface = CrispSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = CrispSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = CrispBorder,
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun FitTrackTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FitTrackDarkColorScheme else FitTrackLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FitTrackTypography,
        content = content
    )
}
