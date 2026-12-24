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

// Paleta institucional unificada COBAEM: rojo vino + blanco + hueso + carbón (100% opaca)
val CobaemWine = Color(0xFF6E222E)
val CobaemWineDark = Color(0xFF521720)

val CobaemCanvas = Color(0xFFF4F3EF)
val CobaemSurface = Color(0xFFFFFFFF)
val CobaemSurfaceSubtle = Color(0xFFECEAE4)
val CobaemBorder = Color(0xFFDDD9D0)
val CobaemDivider = Color(0xFFE6E3DC)

val CobaemTextPrimary = Color(0xFF1F1C1C)
val CobaemTextSecondary = Color(0xFF5A5656)
val CobaemTextMuted = Color(0xFF757270)

val CobaemOnWine = Color(0xFFFFFFFF)
val CobaemOnWineMuted = Color(0xFFE6D3D6)

// Neutrales oscuros opacos (sin azul pizarra, dorado ni tonos lila/rosa)
val CobaemCharcoal = Color(0xFF2B2627)
val CobaemCharcoalDark = Color(0xFF1F1C1C)
val CobaemCharcoalMuted = Color(0xFFCFCAC8)
val CobaemLockedSurface = Color(0xFF3D3938)

// Colores semánticos de calificaciones y estado (100% opacos sobre blanco)
val CobaemGradePass = Color(0xFF2E7D32)
val CobaemGradePassSoft = Color(0xFFE6F3E7)
val CobaemGradeYellow = Color(0xFFC28200)
val CobaemGradeYellowSoft = Color(0xFFFCF3DC)
val CobaemGradeFail = Color(0xFFC62828)
val CobaemGradeFailSoft = Color(0xFFFCE8E8)

// Superficies sólidas neutras para minijuegos
val CobaemGameSky = Color(0xFFFFFFFF)
val CobaemGameGround = Color(0xFFECEAE4)
val CobaemCactusDark = Color(0xFF163A2D)
val CobaemCactusMid = Color(0xFF2E6F4E)
val CobaemCactusEdge = Color(0xFF1F4E3D)

private val LightColors = lightColorScheme(
    primary = CobaemWine,
    onPrimary = CobaemOnWine,
    primaryContainer = CobaemSurfaceSubtle,
    onPrimaryContainer = CobaemWineDark,
    secondary = CobaemWineDark,
    onSecondary = CobaemOnWine,
    secondaryContainer = CobaemSurfaceSubtle,
    onSecondaryContainer = CobaemTextPrimary,
    tertiary = CobaemCharcoal,
    onTertiary = CobaemOnWine,
    tertiaryContainer = CobaemSurfaceSubtle,
    onTertiaryContainer = CobaemTextPrimary,
    error = CobaemGradeFail,
    onError = CobaemOnWine,
    errorContainer = CobaemGradeFailSoft,
    onErrorContainer = CobaemGradeFail,
    background = CobaemCanvas,
    onBackground = CobaemTextPrimary,
    surface = CobaemSurface,
    onSurface = CobaemTextPrimary,
    surfaceVariant = CobaemSurfaceSubtle,
    onSurfaceVariant = CobaemTextSecondary,
    surfaceTint = CobaemSurface,
    surfaceBright = CobaemSurface,
    surfaceDim = CobaemSurfaceSubtle,
    surfaceContainerLowest = CobaemSurface,
    surfaceContainerLow = CobaemSurface,
    surfaceContainer = CobaemSurface,
    surfaceContainerHigh = CobaemSurfaceSubtle,
    surfaceContainerHighest = CobaemSurfaceSubtle,
    outline = CobaemBorder,
    outlineVariant = CobaemDivider
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9E3A4A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2C2628),
    onPrimaryContainer = Color(0xFFF5F2F2),
    secondary = Color(0xFF7D2A38),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2C2628),
    onSecondaryContainer = Color(0xFFF5F2F2),
    tertiary = Color(0xFFB8B0B2),
    onTertiary = Color(0xFF1F1C1C),
    tertiaryContainer = Color(0xFF2C2628),
    onTertiaryContainer = Color(0xFFF5F2F2),
    error = Color(0xFFE57373),
    onError = Color(0xFF1F1C1C),
    errorContainer = Color(0xFF4A1B1B),
    onErrorContainer = Color(0xFFFCE8E8),
    background = Color(0xFF161314),
    onBackground = Color(0xFFF5F2F2),
    surface = Color(0xFF221D1F),
    onSurface = Color(0xFFF5F2F2),
    surfaceVariant = Color(0xFF2C2628),
    onSurfaceVariant = Color(0xFFB8B0B2),
    surfaceTint = Color(0xFF221D1F),
    surfaceBright = Color(0xFF2C2628),
    surfaceDim = Color(0xFF161314),
    surfaceContainerLowest = Color(0xFF161314),
    surfaceContainerLow = Color(0xFF1D191B),
    surfaceContainer = Color(0xFF221D1F),
    surfaceContainerHigh = Color(0xFF2C2628),
    surfaceContainerHighest = Color(0xFF342D30),
    outline = Color(0xFF42393C),
    outlineVariant = Color(0xFF342D30)
)

private val CobaemTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 36.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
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
