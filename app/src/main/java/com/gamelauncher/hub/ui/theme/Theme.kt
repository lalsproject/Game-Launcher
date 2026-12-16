package com.gamelauncher.hub.ui.theme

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
import com.gamelauncher.hub.R

val ArcadeBg = Color(0xFF0B0D14)
val ArcadeSurface = Color(0xFF121622)
val ArcadeCard = Color(0xFF191F30)
val ArcadeCardElevated = Color(0xFF212940)
val ArcadeCyan = Color(0xFF38BDF8)
val ArcadeIndigo = Color(0xFF818CF8)
val ArcadeGold = Color(0xFFFBBF24)
val ArcadeEmerald = Color(0xFF34D399)
val ArcadeRose = Color(0xFFFB7185)
val ArcadeTextPrimary = Color(0xFFF8FAFC)
val ArcadeTextSecondary = Color(0xFF94A3B8)
val ArcadeBorder = Color(0xFF28314A)

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = ArcadeCyan,
    onPrimary = Color(0xFF041724),
    primaryContainer = Color(0xFF0E3A54),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = ArcadeIndigo,
    onSecondary = Color(0xFF0F1336),
    secondaryContainer = Color(0xFF262D59),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = ArcadeGold,
    onTertiary = Color(0xFF2A1D02),
    background = ArcadeBg,
    onBackground = ArcadeTextPrimary,
    surface = ArcadeSurface,
    onSurface = ArcadeTextPrimary,
    surfaceVariant = ArcadeCard,
    onSurfaceVariant = ArcadeTextSecondary,
    outline = ArcadeBorder,
    outlineVariant = Color(0xFF1E263B),
    error = ArcadeRose,
    onError = Color(0xFF2D060D)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val ArcadeTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp
    )
)

val ArcadeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GameLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = ArcadeTypography,
        shapes = ArcadeShapes,
        content = content
    )
}
