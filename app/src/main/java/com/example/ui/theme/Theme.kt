package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BoostProColorScheme = darkColorScheme(
    primary = NeonCrimson,
    onPrimary = Color.White,
    secondary = ElectricViolet,
    onSecondary = Color.White,
    tertiary = BrightGold,
    background = StudioBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioCard,
    onSurfaceVariant = TextMuted,
    outline = StudioCardBorder,
    error = NeonCrimson,
    onError = Color.White
)

@Composable
fun BoostProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BoostProColorScheme,
        typography = StudioTypography,
        content = content
    )
}
