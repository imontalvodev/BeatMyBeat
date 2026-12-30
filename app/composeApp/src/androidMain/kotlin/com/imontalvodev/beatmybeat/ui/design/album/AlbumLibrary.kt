package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumLibrary(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
    ClasicoScreens.Library(state, actions, modifier)
