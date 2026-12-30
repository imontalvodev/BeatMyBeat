package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun CaseteSleepTimer(state: PlayerUiState, actions: PlayerActions) =
    ClasicoScreens.SleepTimer(state, actions)
