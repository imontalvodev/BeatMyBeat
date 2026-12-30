package com.imontalvodev.beatmybeat.ui.feature.player

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.content.ContextCompat
import com.imontalvodev.beatmybeat.ui.design.LocalDesignScreens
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

    val design = LocalDesignScreens.current

    Box(modifier = modifier.fillMaxSize()) {
        // Lo que queda tapado por otra pantalla no debe seguir en el recorrido de TalkBack.
        val covered = state.nowPlaying.expanded || state.queue.open
        val playerCovered = state.lyrics.open || state.queue.open
        design.Library(state, actions, Modifier.fillMaxSize().hiddenFromTalkBack(covered))
        if (state.library.isEmpty) return@Box
        if (state.nowPlaying.expanded) design.NowPlaying(state, actions, Modifier.fillMaxSize().hiddenFromTalkBack(playerCovered))
        if (state.lyrics.open) design.Lyrics(state, actions, Modifier.fillMaxSize())
        if (state.queue.open) design.Queue(state, actions)
        if (state.sleepTimer.sheetOpen) design.SleepTimer(state, actions)
        if (state.playlists.photoPicker != null) design.PlaylistPhotoPicker(state, actions)
        if (state.addToPlaylist.open) design.AddToPlaylist(state, actions)
        design.LibraryDialogs(state, actions)
    }
}

private fun Modifier.hiddenFromTalkBack(hidden: Boolean): Modifier =
    if (hidden) clearAndSetSemantics {} else this
