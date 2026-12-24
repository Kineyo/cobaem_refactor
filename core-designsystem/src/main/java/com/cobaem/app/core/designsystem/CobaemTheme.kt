package com.cobaem.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CobaemPrimary = Color(0xFF6B1D2F)
val CobaemSecondary = Color(0xFF2E6F4E)
val CobaemAccent = Color(0xFFC59B27)
val CobaemBackground = Color(0xFFF7F7F5)
val CobaemSurface = Color(0xFFFFFFFF)

private val LightColors = lightColorScheme(
    primary = CobaemPrimary,
    onPrimary = Color.White,
    secondary = CobaemSecondary,
    onSecondary = Color.White,
    tertiary = CobaemAccent,
    background = CobaemBackground,
    surface = CobaemSurface,
    onSurface = Color(0xFF1F2421)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD9788C),
    onPrimary = Color(0xFF3E0A17),
    secondary = Color(0xFF7BC49D),
    tertiary = CobaemAccent,
    background = Color(0xFF121413),
    surface = Color(0xFF1C1F1D)
)

@Composable
fun CobaemTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
