package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun PortadaLyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
    ClasicoScreens.Lyrics(state, actions, modifier)
