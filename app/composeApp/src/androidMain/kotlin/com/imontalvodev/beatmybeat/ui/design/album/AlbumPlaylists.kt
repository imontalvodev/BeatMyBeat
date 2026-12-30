package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumAddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.AddToPlaylist(state, actions)

@Composable
internal fun AlbumLibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.LibraryDialogs(state, actions)

@Composable
internal fun AlbumPlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.PlaylistPhotoPicker(state, actions)
