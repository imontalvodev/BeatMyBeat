package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun PortadaAddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.AddToPlaylist(state, actions)

@Composable
internal fun PortadaLibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.LibraryDialogs(state, actions)

@Composable
internal fun PortadaPlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.PlaylistPhotoPicker(state, actions)
