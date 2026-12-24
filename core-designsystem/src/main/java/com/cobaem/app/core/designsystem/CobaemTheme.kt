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

// Paleta institucional: fondo rojo profundo + recuadros beige de alto contraste
val CobaemRedBackground = Color(0xFF8B1A1A)
val CobaemRedTopBar = Color(0xFF661010)
val CobaemRedPrimary = Color(0xFF9E1B1B)
val CobaemRedSoftContainer = Color(0xFFECD5CE)
val CobaemOnRedContainer = Color(0xFF6B0F0F)
val CobaemBeigeCard = Color(0xFFF5EBD8)
val CobaemBeigeElevated = Color(0xFFEADBC2)
val CobaemBeigeBorder = Color(0xFFD2B995)
val CobaemTextOnBeige = Color(0xFF1F1412)
val CobaemTextMutedOnBeige = Color(0xFF5C4740)
val CobaemTextOnRed = Color(0xFFFFF8EE)

// Aliases semánticos calibrados para legibilidad sobre beige
val CobaemSlate = Color(0xFF334155)
val CobaemAmber = Color(0xFF9A3412)
val CobaemAmberContainer = Color(0xFFF6E0C5)
val CobaemGreen = Color(0xFF14532D)
val CobaemGreenContainer = Color(0xFFD6EBD9)
val CobaemRedGrade = Color(0xFF991B1B)
val CobaemRedContainer = CobaemRedSoftContainer

private val LightColors = lightColorScheme(
    primary = CobaemRedPrimary,
    onPrimary = CobaemTextOnRed,
    primaryContainer = CobaemRedSoftContainer,
    onPrimaryContainer = CobaemOnRedContainer,
    secondary = CobaemSlate,
    onSecondary = CobaemTextOnRed,
    secondaryContainer = CobaemBeigeElevated,
    onSecondaryContainer = CobaemTextOnBeige,
    tertiary = CobaemAmber,
    onTertiary = CobaemTextOnRed,
    tertiaryContainer = CobaemAmberContainer,
    onTertiaryContainer = CobaemAmber,
    background = CobaemRedBackground,
    onBackground = CobaemTextOnRed,
    surface = CobaemBeigeCard,
    onSurface = CobaemTextOnBeige,
    surfaceVariant = CobaemBeigeElevated,
    onSurfaceVariant = CobaemTextMutedOnBeige,
    outline = CobaemBeigeBorder
)

private val DarkColors = darkColorScheme(
    primary = CobaemRedPrimary,
    onPrimary = CobaemTextOnRed,
    primaryContainer = CobaemRedSoftContainer,
    onPrimaryContainer = CobaemOnRedContainer,
    secondary = Color(0xFF475569),
    onSecondary = CobaemTextOnRed,
    tertiary = CobaemAmber,
    background = Color(0xFF5B1111),
    onBackground = CobaemTextOnRed,
    surface = Color(0xFFEDE0C8),
    onSurface = CobaemTextOnBeige,
    surfaceVariant = Color(0xFFDFCEB0),
    onSurfaceVariant = CobaemTextMutedOnBeige,
    outline = Color(0xFFC4A77D)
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
