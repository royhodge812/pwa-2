package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = RadarCyanPrimary,
    secondary = RadarOrangeSecondary,
    tertiary = RadarGreenSafe,
    background = RadarDarkBackground,
    surface = RadarDarkCard,
    error = RadarCrimsonAlert,
    onPrimary = OnPrimaryPurple,
    onSecondary = SelectedNavText,
    onTertiary = Color.Black,
    onBackground = RadarTextPrimary,
    onSurface = RadarTextPrimary,
    onError = Color.White,
    outline = RadarNavyMuted
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force visual coherence regardless of system mode, matching a real HUD device!
    dynamicColor: Boolean = false, // Set to false to preserve the glowing cyber grid color theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
