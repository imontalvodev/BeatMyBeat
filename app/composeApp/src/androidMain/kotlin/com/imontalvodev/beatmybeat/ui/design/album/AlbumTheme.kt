package com.imontalvodev.beatmybeat.ui.design.album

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

/** Colores de las láminas E (álbum claro: blanco, tinta y rojo). */
internal object AlbumColors {
    val White = Color(0xFFFFFFFF)
    val PaleBlue = Color(0xFFDFF1F4)
    val Field = Color(0xFFEAF0F3)
    val Divider = Color(0xFFDCE3E7)
    val Ink = Color(0xFF14212B)
    val Muted = Color(0xFF51626E)
    val Red = Color(0xFFD83A2B)
    val RedDeep = Color(0xFFB82A1D)
    val Track = Color(0xFFA9CDD5)
}

internal val FamiljenGrotesk = FontFamily(
    Font(R.font.familjen_grotesk_600, FontWeight.SemiBold),
    Font(R.font.familjen_grotesk_700, FontWeight.Bold),
)

internal val Figtree = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal),
    Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold),
    Font(R.font.figtree_700, FontWeight.Bold),
)

internal val AlbumTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 46.sp,
        lineHeight = 48.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 40.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 40.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FamiljenGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Figtree,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
)

internal val AlbumProfile = BeatMyBeatThemeProfile(
    id = "design-album",
    name = "Album",
    backgroundTop = AlbumColors.White,
    backgroundBottom = AlbumColors.White,
    primary = AlbumColors.Red,
    primaryVariant = AlbumColors.RedDeep,
    secondary = AlbumColors.Ink,
    surface = AlbumColors.White,
    onSurface = AlbumColors.Ink,
    onSurfaceMuted = AlbumColors.Muted,
)

/** Paleta fija: no depende de los temas del usuario. */
internal fun albumThemeProfile(): BeatMyBeatThemeProfile = AlbumProfile

/**
 * Tema activo del diseño. Mientras las pantallas deleguen en el clásico se usa su tema, para que la
 * app no cambie de aspecto. Para activar el propio, sustituir el cuerpo por:
 * `DesignTheme(albumThemeProfile(), AlbumTypography)`
 */
internal fun albumTheme(input: DesignThemeInput): DesignTheme = ClasicoScreens.theme(input)
