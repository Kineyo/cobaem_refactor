package com.cobaem.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta institucional roja sobria y escolar
val CobaemRedPrimary = Color(0xFF9B1C1C)
val CobaemRedDark = Color(0xFF7F1D1D)
val CobaemRedContainer = Color(0xFFFCE8E8)
val CobaemOnRedContainer = Color(0xFF4A0A0A)
val CobaemSlate = Color(0xFF334155)
val CobaemAmber = Color(0xFFB45309)
val CobaemAmberContainer = Color(0xFFFEF3C7)
val CobaemGreen = Color(0xFF166534)
val CobaemGreenContainer = Color(0xFFDCFCE7)
val CobaemBackground = Color(0xFFFAF8F6)
val CobaemSurface = Color(0xFFFFFFFF)
val CobaemSurfaceVariant = Color(0xFFF3ECEA)
val CobaemOutline = Color(0xFFD6CCC9)
val CobaemTextPrimary = Color(0xFF1C1917)
val CobaemTextSecondary = Color(0xFF57534E)

private val LightColors = lightColorScheme(
    primary = CobaemRedPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaemRedContainer,
    onPrimaryContainer = CobaemOnRedContainer,
    secondary = CobaemSlate,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = CobaemAmber,
    onTertiary = Color.White,
    tertiaryContainer = CobaemAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = CobaemBackground,
    onBackground = CobaemTextPrimary,
    surface = CobaemSurface,
    onSurface = CobaemTextPrimary,
    surfaceVariant = CobaemSurfaceVariant,
    onSurfaceVariant = CobaemTextSecondary,
    outline = CobaemOutline
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFEF6C6C),
    onPrimary = Color(0xFF450A0A),
    primaryContainer = Color(0xFF7F1D1D),
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF141111),
    onBackground = Color(0xFFF5F2F0),
    surface = Color(0xFF1E1919),
    onSurface = Color(0xFFF5F2F0),
    surfaceVariant = Color(0xFF2C2524),
    onSurfaceVariant = Color(0xFFD6CCC9),
    outline = Color(0xFF4A403E)
)

private val CobaemTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun CobaemTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = CobaemTypography,
        content = content
    )
}
