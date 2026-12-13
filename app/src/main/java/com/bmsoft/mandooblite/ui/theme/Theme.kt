package com.bmsoft.mandooblite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.mandooblite.R
import com.bmsoft.mandooblite.data.AppAppearanceState
import com.bmsoft.mandooblite.data.AppColorPalette
import com.bmsoft.mandooblite.data.AppFontChoice
import com.bmsoft.mandooblite.data.AppThemeMode

val BrandBlue = Color(0xFF0A3B8A)
val BrandBlueDark = Color(0xFF062559)
val BrandGold = Color(0xFFD4AF37)
val BrandGreen = Color(0xFF00B06B)
val BrandGray = Color(0xFFF4F6FA)
val BrandRed = Color(0xFFD32F2F)
val BrandAmber = Color(0xFFF59E0B)
val BrandPurple = Color(0xFF6D28D9)
val BrandTeal = Color(0xFF0F766E)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

val IbmPlexFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

fun resolveFontFamily(choice: AppFontChoice): FontFamily = when (choice) {
    AppFontChoice.CAIRO -> CairoFontFamily
    AppFontChoice.TAJAWAL -> TajawalFontFamily
    AppFontChoice.IBM_PLEX -> IbmPlexFontFamily
    AppFontChoice.SYSTEM -> FontFamily.Default
}

private fun buildLightColorScheme(palette: AppColorPalette): ColorScheme {
    val (primary, secondary, tertiary, container) = when (palette) {
        AppColorPalette.ROYAL_NAVY -> listOf(BrandBlue, BrandGold, BrandGreen, Color(0xFFDCE6F9))
        AppColorPalette.EMERALD -> listOf(Color(0xFF047857), BrandGold, BrandBlue, Color(0xFFD1FAE5))
        AppColorPalette.INDIGO -> listOf(Color(0xFF3730A3), Color(0xFFF59E0B), BrandGreen, Color(0xFFE0E7FF))
        AppColorPalette.TEAL -> listOf(BrandTeal, BrandAmber, BrandBlue, Color(0xFFCCFBF1))
        AppColorPalette.CRIMSON -> listOf(Color(0xFF9F1239), BrandGold, BrandTeal, Color(0xFFFFE4E6))
        AppColorPalette.VIOLET -> listOf(BrandPurple, BrandGold, BrandGreen, Color(0xFFEDE9FE))
        AppColorPalette.OCEAN -> listOf(Color(0xFF0369A1), BrandAmber, BrandGreen, Color(0xFFE0F2FE))
        AppColorPalette.SLATE -> listOf(Color(0xFF334155), BrandGold, BrandTeal, Color(0xFFE2E8F0))
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = Color(0xFF0B1F44),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFF4D1),
        onSecondaryContainer = Color(0xFF5C4600),
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD8F7EA),
        onTertiaryContainer = Color(0xFF004D2E),
        background = BrandGray,
        onBackground = Color(0xFF141B29),
        surface = Color.White,
        onSurface = Color(0xFF141B29),
        surfaceVariant = Color(0xFFE8EDF5),
        onSurfaceVariant = Color(0xFF4A5568),
        error = BrandRed,
        onError = Color.White
    )
}

private fun buildDarkColorScheme(palette: AppColorPalette): ColorScheme {
    val (primary, secondary, tertiary, container) = when (palette) {
        AppColorPalette.ROYAL_NAVY -> listOf(Color(0xFF6BA3FF), BrandGold, Color(0xFF34D399), Color(0xFF163266))
        AppColorPalette.EMERALD -> listOf(Color(0xFF34D399), BrandGold, Color(0xFF60A5FA), Color(0xFF064E3B))
        AppColorPalette.INDIGO -> listOf(Color(0xFF818CF8), BrandAmber, Color(0xFF34D399), Color(0xFF312E81))
        AppColorPalette.TEAL -> listOf(Color(0xFF2DD4BF), BrandAmber, Color(0xFF60A5FA), Color(0xFF134E4A))
        AppColorPalette.CRIMSON -> listOf(Color(0xFFFB7185), BrandGold, Color(0xFF34D399), Color(0xFF4C0519))
        AppColorPalette.VIOLET -> listOf(Color(0xFFA78BFA), BrandGold, Color(0xFF34D399), Color(0xFF4C1D95))
        AppColorPalette.OCEAN -> listOf(Color(0xFF38BDF8), BrandAmber, Color(0xFF34D399), Color(0xFF0C4A6E))
        AppColorPalette.SLATE -> listOf(Color(0xFF94A3B8), BrandGold, Color(0xFF2DD4BF), Color(0xFF1E293B))
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF09152B),
        primaryContainer = container,
        onPrimaryContainer = Color(0xFFE6EEFF),
        secondary = secondary,
        onSecondary = Color(0xFF1F1600),
        secondaryContainer = Color(0xFF4A3800),
        onSecondaryContainer = Color(0xFFFFEBA8),
        tertiary = tertiary,
        onTertiary = Color(0xFF002918),
        tertiaryContainer = Color(0xFF004D2E),
        onTertiaryContainer = Color(0xFFA7F3D0),
        background = Color(0xFF0F172A),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF1E293B),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF2B394F),
        onSurfaceVariant = Color(0xFFCBD5E1),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )
}

fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

val MandoobShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MandoobTheme(
    appearance: AppAppearanceState = AppAppearanceState(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (appearance.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    val colors = if (darkTheme) {
        buildDarkColorScheme(appearance.colorPalette)
    } else {
        buildLightColorScheme(appearance.colorPalette)
    }
    val typography = buildTypography(resolveFontFamily(appearance.fontChoice))

    MaterialTheme(
        colorScheme = colors,
        typography = typography,
        shapes = MandoobShapes,
        content = content
    )
}
