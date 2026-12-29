package com.cobaem.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta personalizada 100% sólida basada en: #3A0B14, #702130, #A64B3B, #D6A06A, #F5E7D0

// Nivel 0 — Lienzo base
val CobaemCanvas = Color(0xFF3A0B14)

// Nivel 1 — Contenedores estándar
val CobaemSurface = Color(0xFF4B121D)
val CobaemSurfaceSubtle = Color(0xFF5A1724)
val CobaemBorder = Color(0xFF702130)
val CobaemDivider = Color(0xFF5E1B28)

// Nivel 2 — Superficies elevadas, héroes, KPIs y CTAs
val CobaemSurfaceElevated = Color(0xFF5C1A26)
val CobaemBorderStrong = Color(0xFFA64B3B)
val CobaemWine = Color(0xFF702130)
val CobaemWineDark = Color(0xFF3A0B14)
val CobaemTerracotta = Color(0xFFA64B3B)
val CobaemGold = Color(0xFFD6A06A)
val CobaemGoldSoft = Color(0xFF4A251B)
val CobaemOnGold = Color(0xFF3A0B14)

// Nivel 3 — Overlays, diálogos, menús y dropdowns
val CobaemSurfaceOverlay = Color(0xFF681E2C)
val CobaemBorderAccent = Color(0xFFD6A06A)

// Placa sólida clara (crema #F5E7D0) para preservar legibilidad de escudos oficiales
val CobaemLogoPlate = Color(0xFFF5E7D0)

// Textos sólidos de alto contraste (WCAG AA/AAA)
val CobaemTextPrimary = Color(0xFFF5E7D0)
val CobaemTextSecondary = Color(0xFFE5CEB2)
val CobaemTextMuted = Color(0xFFC9A98D)
val CobaemOnWine = Color(0xFFF5E7D0)
val CobaemOnWineMuted = Color(0xFFE3C8B2)

// Neutrales sólidos para contrastes de minijuegos (ej. Jugador 2 en Reflejo 2P)
val CobaemCharcoal = Color(0xFFA64B3B)
val CobaemCharcoalDark = Color(0xFF7D3428)
val CobaemCharcoalMuted = Color(0xFFF5E7D0)
val CobaemLockedSurface = Color(0xFF4E231D)

// Estados semánticos 100% sólidos (armonizados con la paleta vino/terracota/crema)
val CobaemGradePass = Color(0xFF7AE5A7)
val CobaemGradePassSoft = Color(0xFF1D3829)
val CobaemGradePassBorder = Color(0xFF3B6E4E)

val CobaemGradeYellow = Color(0xFFF3C47A)
val CobaemGradeYellowSoft = Color(0xFF4A2B14)
val CobaemGradeYellowBorder = Color(0xFF8C5828)

val CobaemGradeFail = Color(0xFFF79D8E)
val CobaemGradeFailSoft = Color(0xFF4E1919)
val CobaemGradeFailBorder = Color(0xFFA64B3B)

// Superficies sólidas para canvas de minijuegos
val CobaemGameSky = Color(0xFF3A0B14)
val CobaemGameGround = Color(0xFF5C1A26)
val CobaemCactusDark = Color(0xFF1B4D36)
val CobaemCactusMid = Color(0xFF348C63)
val CobaemCactusEdge = Color(0xFF7AE5A7)

// Cuadrícula estricta de 8 puntos (Micro = 4.dp solo para micro-detalles)
object CobaemSpacing {
    val Micro = 4.dp
    val Xs = 8.dp
    val Sm = 16.dp
    val Md = 24.dp
    val Lg = 32.dp
    val Xl = 48.dp
    val TouchTarget = 48.dp
}

val CobaemShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private val SolidWineDarkColors = darkColorScheme(
    primary = CobaemWine,
    onPrimary = CobaemOnWine,
    primaryContainer = CobaemWineDark,
    onPrimaryContainer = CobaemOnWine,
    secondary = CobaemGold,
    onSecondary = CobaemOnGold,
    secondaryContainer = CobaemGoldSoft,
    onSecondaryContainer = CobaemGold,
    tertiary = CobaemCharcoal,
    onTertiary = CobaemTextPrimary,
    tertiaryContainer = CobaemSurfaceElevated,
    onTertiaryContainer = CobaemTextPrimary,
    error = CobaemGradeFail,
    onError = Color(0xFF2B0B0F),
    errorContainer = CobaemGradeFailSoft,
    onErrorContainer = CobaemGradeFail,
    background = CobaemCanvas,
    onBackground = CobaemTextPrimary,
    surface = CobaemSurface,
    onSurface = CobaemTextPrimary,
    surfaceVariant = CobaemSurfaceSubtle,
    onSurfaceVariant = CobaemTextSecondary,
    surfaceTint = CobaemSurface,
    surfaceBright = CobaemSurfaceOverlay,
    surfaceDim = CobaemCanvas,
    surfaceContainerLowest = CobaemCanvas,
    surfaceContainerLow = CobaemSurface,
    surfaceContainer = CobaemSurface,
    surfaceContainerHigh = CobaemSurfaceElevated,
    surfaceContainerHighest = CobaemSurfaceOverlay,
    outline = CobaemBorder,
    outlineVariant = CobaemDivider
)

val CobaemTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.75).sp
    ),
    displaySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun CobaemTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SolidWineDarkColors,
        typography = CobaemTypography,
        shapes = CobaemShapes,
        content = content
    )
}
