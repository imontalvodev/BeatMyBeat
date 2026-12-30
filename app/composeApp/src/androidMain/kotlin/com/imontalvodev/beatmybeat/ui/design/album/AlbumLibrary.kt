package com.imontalvodev.beatmybeat.ui.design.album

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import com.imontalvodev.beatmybeat.ui.theme.TrackListSkeleton

@Composable
internal fun AlbumLibrary(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    if (state.library.isEmpty) {
        AlbumLibraryPlaceholder(state, actions, modifier)
        return
    }

    val inPlaylists = state.library.section == PlayerSection.Playlist
    val detailOpen = state.playlists.detailOpen && state.playlists.selectedPlaylistId != null
    // La tira de la portada abre una playlist sin pasar por «todas»: al cerrarla se vuelve a la portada.
    var fromAll by rememberSaveable { mutableStateOf(false) }
    var detailWasOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(inPlaylists, detailOpen) {
        if (inPlaylists && !detailOpen && detailWasOpen && !fromAll) {
            actions.library.selectSection(PlayerSection.Songs)
        }
        detailWasOpen = inPlaylists && detailOpen
    }

    val openFromStrip: (Long) -> Unit = { id ->
        fromAll = false
        actions.library.selectSection(PlayerSection.Playlist)
        actions.playlists.open(id)
    }
    val showAll: () -> Unit = {
        fromAll = true
        actions.library.selectSection(PlayerSection.Playlist)
    }

    Column(modifier.fillMaxSize().background(AlbumColors.White)) {
        Box(Modifier.weight(1f)) {
            when {
                inPlaylists && detailOpen -> AlbumPlaylistDetail(state, actions)
                inPlaylists -> {
                    BackHandler(enabled = !state.nowPlaying.expanded) {
                        actions.library.selectSection(PlayerSection.Songs)
                    }
                    AlbumAllPlaylists(state, actions, onOpen = { id ->
                        fromAll = true
                        actions.playlists.open(id)
                    })
                }
                else -> AlbumHome(state, actions, onOpenPlaylist = openFromStrip, onShowAll = showAll)
            }
        }
        AlbumLibraryMiniPlayer(state, actions)
    }
}

@Composable
private fun AlbumLibraryMiniPlayer(state: PlayerUiState, actions: PlayerActions) {
    val track = state.nowPlaying.track ?: return
    val second by remember(state.progress) {
        derivedStateOf {
            val p = state.progress.value
            (p.fraction * p.durationMs).toLong() / 1000 to p.durationMs
        }
    }
    AlbumMiniPlayer(
        title = track.title,
        artist = track.artist,
        isPlaying = state.nowPlaying.isPlaying,
        artwork = state.nowPlaying.artwork,
        progress = { state.progress.value.fraction },
        progressLabel = stringResource(
            R.string.player_slider_a11y,
            formatMs((second.first * 1000).toInt()),
            formatMs(second.second.toInt()),
        ),
        onTogglePlay = actions.playback.togglePlay,
        onNext = actions.playback.next,
        onOpen = actions.playback.expand,
    )
}

@Composable
private fun AlbumLibraryPlaceholder(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().background(AlbumColors.White).statusBarsPadding(),
    ) {
        AlbumScreenTitle(stringResource(R.string.nav_player), Modifier.then(AlbumTitlePadding))
        when {
            !state.library.hasAudioPermission -> AlbumCentered {
                AlbumMessage(
                    title = stringResource(R.string.player_audio_permission_title),
                    body = stringResource(R.string.player_audio_permission_body),
                    action = stringResource(R.string.player_audio_permission_grant),
                    onAction = actions.library.requestAudioPermission,
                )
            }
            state.library.syncing -> TrackListSkeleton(Modifier.fillMaxSize())
            else -> AlbumCentered {
                AlbumMessage(
                    title = stringResource(R.string.player_empty_library_title),
                    body = stringResource(R.string.player_empty_library_body),
                    action = stringResource(R.string.player_empty_library_cta),
                    onAction = actions.library.openDownloader,
                )
            }
        }
    }
}

@Composable
private fun AlbumCentered(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) { content() }
}
