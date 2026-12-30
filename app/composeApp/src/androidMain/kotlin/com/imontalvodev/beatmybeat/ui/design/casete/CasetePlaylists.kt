package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun CaseteAddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
    AddToPlaylistScreen(state, actions)

@Composable
internal fun CaseteLibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
    LibraryDialogSheets(state, actions)

@Composable
internal fun CasetePlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
    PhotoPickerScreen(state, actions)
