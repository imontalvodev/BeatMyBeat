package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.AppRoutes
import com.imontalvodev.beatmybeat.ui.design.BarActions
import com.imontalvodev.beatmybeat.ui.design.BarUiState
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.SystemBarStyle

@Composable
internal fun PortadaBottomBar(state: BarUiState, actions: BarActions) =
    ClasicoScreens.BottomBar(state, actions)

@Composable
internal fun PortadaStatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) {
    if (!portadaDrawsBehindStatusBar(route, playerImmersive)) {
        ClasicoScreens.StatusBarBackground(route, playerImmersive, modifier)
    }
}

/** Biblioteca y reproductor pintan fotos bajo la barra de estado; cada pantalla añade su margen. */
internal fun portadaDrawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
    route == AppRoutes.LIBRARY

internal fun portadaSystemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
    ClasicoScreens.systemBars(theme, route, playerImmersive)
