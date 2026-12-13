package com.example.weather.core

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1976D2), onPrimary = Color.White,
    secondary = Color(0xFF00ACC1), background = Color(0xFFF5F7FA),
    surface = Color.White, onBackground = Color(0xFF17212B), onSurface = Color(0xFF17212B)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF90CAF9), onPrimary = Color(0xFF08233F),
    secondary = Color(0xFF4DD0E1), background = Color(0xFF101820),
    surface = Color(0xFF1B2835), onBackground = Color(0xFFF1F5F9), onSurface = Color(0xFFF1F5F9)
)

@Composable
fun WeatherTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(), content = content)
}

