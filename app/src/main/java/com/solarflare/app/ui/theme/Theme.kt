package com.solarflare.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AuroraGreen = Color(0xFF4CE0B3)
private val DeepSpace = Color(0xFF0B1026)
private val SolarAmber = Color(0xFFFFB74D)

private val DarkColors = darkColorScheme(
    primary = AuroraGreen,
    secondary = SolarAmber,
    background = DeepSpace,
    surface = Color(0xFF161B33),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF00897B),
    secondary = Color(0xFFEF6C00),
    background = Color(0xFFF7F9FC),
    surface = Color.White,
)

@Composable
fun SolarFlareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
