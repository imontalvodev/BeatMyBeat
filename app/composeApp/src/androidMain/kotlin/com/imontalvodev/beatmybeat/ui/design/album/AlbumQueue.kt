package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumQueue(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.Queue(state, actions)
