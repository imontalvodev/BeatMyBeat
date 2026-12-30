package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.DesignThemeInput
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile

/** Colores de las láminas C (cinta: amarillo, marrón y teclas crema). */
internal object CaseteColors {
    val Yellow = Color(0xFFF2B632)
    val YellowDark = Color(0xFFD99A17)
    val YellowLight = Color(0xFFFFD98A)
    val Brown = Color(0xFF2A1D16)
    val BrownShelf = Color(0xFF4A3226)
    val Black = Color(0xFF0F0906)
    val Cream = Color(0xFFF4EEE2)
    val Paper = Color(0xFFFFFDF6)
    val Muted = Color(0xFF5E4C40)
    val MutedOnDark = Color(0xFFD9BE93)
    val Red = Color(0xFFC8402B)
    val TapeTeal = Color(0xFF1F7A6C)
    val TapeBlue = Color(0xFF2F4F9E)
    val TapeOrange = Color(0xFFD9722A)
    val TapePurple = Color(0xFF7B3F73)
    val TapeGreen = Color(0xFF5B7F34)
    val TapeSky = Color(0xFF4D8FB3)
    val TapePink = Color(0xFFD9688A)
    /** Rojo para texto e iconos sobre amarillo o papel (contraste suficiente). */
    val RedDeep = Color(0xFFA82A17)
    val RedShadow = Color(0xFF5E1A0F)
    val Track = Color(0xFF5A4032)
    val Ruled = Color(0xFFB9CBE0)
}

internal val ShantellSans = FontFamily(
    Font(R.font.shantell_sans_500, FontWeight.Medium),
    Font(R.font.shantell_sans_700, FontWeight.Bold),
)

internal val BarlowSemiCondensed = FontFamily(
    Font(R.font.barlow_semi_condensed_500, FontWeight.Medium),
    Font(R.font.barlow_semi_condensed_600, FontWeight.SemiBold),
    Font(R.font.barlow_semi_condensed_700, FontWeight.Bold),
)

internal val CaseteTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 46.sp,
        lineHeight = 48.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 52.sp,
        lineHeight = 52.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = BarlowSemiCondensed,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
)

/** Lo usan la bienvenida y la guía de Android Auto: el fondo es liso para que el texto se lea entero. */
internal val CaseteProfile = BeatMyBeatThemeProfile(
    id = "design-casete",
    name = "Casete",
    backgroundTop = CaseteColors.Yellow,
    backgroundBottom = CaseteColors.Yellow,
    primary = CaseteColors.RedDeep,
    primaryVariant = CaseteColors.YellowDark,
    secondary = CaseteColors.BrownShelf,
    surface = CaseteColors.Paper,
    onSurface = CaseteColors.Brown,
    onSurfaceMuted = CaseteColors.BrownShelf,
)

/** Paleta fija: no depende de los temas del usuario. [ShantellSans] es la letra «escrita a mano». */
internal fun caseteThemeProfile(): BeatMyBeatThemeProfile = CaseteProfile

internal fun caseteTheme(input: DesignThemeInput): DesignTheme =
    DesignTheme(caseteThemeProfile(), CaseteTypography)
