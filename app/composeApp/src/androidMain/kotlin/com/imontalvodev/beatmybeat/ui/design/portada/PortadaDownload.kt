package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.ClasicoScreens
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

@Composable
internal fun PortadaDownload(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
    ClasicoScreens.Download(state, actions, modifier)
