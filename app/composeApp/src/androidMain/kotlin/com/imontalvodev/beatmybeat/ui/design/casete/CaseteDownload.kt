package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

@Composable
internal fun CaseteDownload(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
    ClasicoScreens.Download(state, actions, modifier)
