package com.imontalvodev.beatmybeat.ui.feature.analyze

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.LocalDesignScreens
import androidx.compose.material.icons.outlined.Download
@Composable
fun AnalyzeScreen(
    modifier: Modifier = Modifier,
) {
    val controller = rememberDownloadController()
    LocalDesignScreens.current.Download(controller.state, controller.actions, modifier)
}
