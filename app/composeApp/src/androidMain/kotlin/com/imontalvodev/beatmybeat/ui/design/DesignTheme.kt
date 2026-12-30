package com.imontalvodev.beatmybeat.ui.design

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile

/** Lo que un diseño necesita para decidir su tema. */
@Immutable
internal data class DesignThemeInput(
    /** Perfil de color activo de los que guarda el usuario. */
    val userProfile: BeatMyBeatThemeProfile,
    /** El usuario eligió o creó ese perfil a propósito (no es el que viene por defecto). */
    val userChoseTheme: Boolean,
)

/** Colores y tipografía de un diseño; con ellos se monta el `MaterialTheme` de toda la app. */
@Immutable
internal data class DesignTheme(
    val profile: BeatMyBeatThemeProfile,
    val typography: Typography,
)

/** Iconos de las barras del sistema: oscuros sobre fondos claros. */
@Immutable
internal data class SystemBarStyle(
    val darkStatusIcons: Boolean,
    val darkNavigationIcons: Boolean,
)
