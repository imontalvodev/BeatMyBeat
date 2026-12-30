package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.BarActions
import com.imontalvodev.beatmybeat.ui.design.BarUiState
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.SystemBarStyle

@Composable
internal fun AlbumBottomBar(state: BarUiState, actions: BarActions) =
    ClasicoScreens.BottomBar(state, actions)

@Composable
internal fun AlbumStatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) =
    ClasicoScreens.StatusBarBackground(route, playerImmersive, modifier)

internal fun albumDrawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
    ClasicoScreens.drawsBehindStatusBar(route, playerImmersive)

internal fun albumSystemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
    ClasicoScreens.systemBars(theme, route, playerImmersive)
