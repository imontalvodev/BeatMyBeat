package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun CaseteAddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.AddToPlaylist(state, actions)

@Composable
internal fun CaseteLibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.LibraryDialogs(state, actions)

@Composable
internal fun CasetePlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.PlaylistPhotoPicker(state, actions)
