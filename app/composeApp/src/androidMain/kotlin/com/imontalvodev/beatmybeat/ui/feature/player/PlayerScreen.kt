package com.imontalvodev.beatmybeat.ui.feature.player

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.imontalvodev.beatmybeat.service.PlaybackService

internal fun Context.sendPlaybackForegroundAction(action: String) {
    val intent = PlaybackService.createActionIntent(this, action)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(this, intent)
    } else {
        startService(intent)
    }
}

@Composable
fun PlayerScreen(
    modifier: Modifier = Modifier,
    onNavigateToDownloader: () -> Unit = {},
    onImmersiveChange: (Boolean) -> Unit = {},
) {
    val controller = rememberPlayerController(onNavigateToDownloader, onImmersiveChange)
    val state = controller.state
    val actions = controller.actions

    Box(modifier = modifier.fillMaxSize()) {
        ClasicoLibrary(state, actions, Modifier.fillMaxSize())
        if (state.library.isEmpty) return@Box
        if (state.nowPlaying.expanded) ClasicoNowPlaying(state, actions, Modifier.fillMaxSize())
        if (state.queue.open) ClasicoQueue(state, actions)
        if (state.addToPlaylist.open) ClasicoAddToPlaylist(state, actions)
        ClasicoLibraryDialogs(state, actions)
    }
}
