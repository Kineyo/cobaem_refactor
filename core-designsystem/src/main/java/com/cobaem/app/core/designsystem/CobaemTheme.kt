package com.cobaem.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta elegante 100% sólida: fondo crema + vinos de alto contraste

// Nivel 0 — Lienzo base crema
val CobaemCanvas = Color(0xFFF6EEE2)

// Nivel 1 — Contenedores estándar
val CobaemSurface = Color(0xFFFFFBF5)
val CobaemSurfaceSubtle = Color(0xFFEFE4D4)
val CobaemBorder = Color(0xFFDCCBB6)
val CobaemDivider = Color(0xFFE7D9C8)

// Nivel 2 — Superficies elevadas, héroes, KPIs y CTAs
val CobaemSurfaceElevated = Color(0xFFFFFFFF)
val CobaemBorderStrong = Color(0xFFC3A68D)
val CobaemWine = Color(0xFF6B1829)
val CobaemWineDark = Color(0xFF420B17)
val CobaemTerracotta = Color(0xFF9E4435)
val CobaemGold = Color(0xFF8C5A22)
val CobaemGoldSoft = Color(0xFFF7EBD8)
val CobaemOnGold = Color(0xFFFFFBF5)

// Nivel 3 — Overlays, diálogos, menús y dropdowns
val CobaemSurfaceOverlay = Color(0xFFFFFDF9)
val CobaemBorderAccent = Color(0xFF8F5A42)

// Placa sólida clara para escudos oficiales
val CobaemLogoPlate = Color(0xFFFFFBF5)

// Textos de alto contraste: negro total sobre beige/crema y beige sobre vino
val CobaemTextPrimary = Color(0xFF000000)
val CobaemTextSecondary = Color(0xFF1A1A1A)
val CobaemTextMuted = Color(0xFF333333)
val CobaemOnWine = Color(0xFFF5E7D0)
val CobaemOnWineMuted = Color(0xFFEAD7BC)

// Contrastes sólidos para minijuegos (ej. Jugador 2 en Reflejo 2P)
val CobaemCharcoal = Color(0xFF3D1A22)
val CobaemCharcoalDark = Color(0xFF260E14)
val CobaemCharcoalMuted = Color(0xFFF5E7D0)
val CobaemLockedSurface = Color(0xFF5A3B42)

// Semáforo de calificaciones 100% sólido (verde 8.0–10, amarillo 6.0–7.9, rojo <= 5.9)
val CobaemGradePass = Color(0xFF1B8A3C)
val CobaemGradePassSoft = Color(0xFFE7F6EC)
val CobaemGradePassBorder = Color(0xFF1B8A3C)

val CobaemGradeYellow = Color(0xFFD99A00)
val CobaemGradeYellowSoft = Color(0xFFFFF8DC)
val CobaemGradeYellowBorder = Color(0xFFD99A00)

val CobaemGradeFail = Color(0xFFC62828)
val CobaemGradeFailSoft = Color(0xFFFDECEC)
val CobaemGradeFailBorder = Color(0xFFC62828)

// Superficies sólidas para canvas de minijuegos
val CobaemGameSky = Color(0xFFFFFBF5)
val CobaemGameGround = Color(0xFFEFE4D4)
val CobaemCactusDark = Color(0xFF163A2D)
val CobaemCactusMid = Color(0xFF2E6F4E)
val CobaemCactusEdge = Color(0xFF1F4E3D)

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

private val SolidCreamWineColors = lightColorScheme(
    primary = CobaemWine,
    onPrimary = CobaemOnWine,
    primaryContainer = CobaemSurfaceSubtle,
    onPrimaryContainer = CobaemWineDark,
    secondary = CobaemGold,
    onSecondary = CobaemOnGold,
    secondaryContainer = CobaemGoldSoft,
    onSecondaryContainer = CobaemGold,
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
    surfaceBright = CobaemSurfaceElevated,
    surfaceDim = CobaemSurfaceSubtle,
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
        colorScheme = SolidCreamWineColors,
        typography = CobaemTypography,
        shapes = CobaemShapes,
        content = content
    )
}
