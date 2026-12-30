package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState

@Composable
internal fun CaseteSettings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) =
    ClasicoScreens.Settings(state, actions, modifier)
