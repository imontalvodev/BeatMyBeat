package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.DesignThemeInput
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile

/** Colores de las láminas D (ciruela y melocotón). */
internal object PortadaColors {
    val Background = Color(0xFF2B1233)
    val Sheet = Color(0xFF3B1B46)
    val Surface = Color(0xFF4A2856)
    val SurfaceHigh = Color(0xFF5A3A62)
    val Text = Color(0xFFFFEFE6)
    val TextSoft = Color(0xFFEBD6E4)
    val Muted = Color(0xFFD9BFD2)
    val Accent = Color(0xFFFFA07A)
    val Plum = Color(0xFF5B2A6B)
    val OnAccent = Color(0xFF2B1233)
}

internal val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_400, FontWeight.Normal),
    Font(R.font.instrument_sans_500, FontWeight.Medium),
    Font(R.font.instrument_sans_600, FontWeight.SemiBold),
    Font(R.font.instrument_sans_700, FontWeight.Bold),
)

internal val PortadaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 46.sp,
        lineHeight = 48.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 38.sp,
        lineHeight = 40.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
)

internal val PortadaProfile = BeatMyBeatThemeProfile(
    id = "design-portada",
    name = "Portada",
    backgroundTop = PortadaColors.Background,
    backgroundBottom = PortadaColors.Background,
    primary = PortadaColors.Accent,
    primaryVariant = PortadaColors.Plum,
    secondary = PortadaColors.Accent,
    surface = PortadaColors.Surface,
    onSurface = PortadaColors.Text,
    onSurfaceMuted = PortadaColors.Muted,
)

/**
 * Portada respeta los temas de color del usuario: su paleta es la de por defecto y un tema elegido o
 * creado a propósito la sustituye. Las pantallas deben pintar con `MaterialTheme.colorScheme` y
 * `currentBeatMyBeatThemeProfile()`, no con [PortadaColors], para que la sustitución funcione.
 */
internal fun portadaThemeProfile(input: DesignThemeInput): BeatMyBeatThemeProfile =
    if (input.userChoseTheme) input.userProfile else PortadaProfile

/**
 * Tema activo del diseño. Mientras las pantallas deleguen en el clásico se usa su tema, para que la
 * app no cambie de aspecto. Para activar el propio, sustituir el cuerpo por:
 * `DesignTheme(portadaThemeProfile(input), PortadaTypography)`
 */
internal fun portadaTheme(input: DesignThemeInput): DesignTheme = ClasicoScreens.theme(input)
