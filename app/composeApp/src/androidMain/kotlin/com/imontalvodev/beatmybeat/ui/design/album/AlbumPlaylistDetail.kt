package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumPlaylistDetail(state: PlayerUiState, actions: PlayerActions) {
    val playlist = state.playlists.playlists.firstOrNull { it.id == state.playlists.selectedPlaylistId } ?: return
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    val listState = state.library.playlistListState
    val tracks = state.library.visibleTracks
    val selecting = state.selection.active
    var menuOpen by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // En apaisado o pantallas bajas la foto no puede comerse toda la lista.
        val coverHeight = minOf(maxWidth, maxHeight * 0.52f)
        val statusHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Column(Modifier.fillMaxSize().then(if (selecting) Modifier.statusBarsPadding() else Modifier)) {
            if (selecting) AlbumSelectionBar(state, actions)
            AlbumTrackList(
                state = state,
                actions = actions,
                tracks = tracks,
                listState = listState,
                headerCount = if (selecting) 0 else 2,
                modifier = Modifier.weight(1f),
                emptyContent = {
                    AlbumMessage(
                        stringResource(R.string.player_playlist_empty),
                        stringResource(R.string.player_playlist_empty_body),
                    )
                },
            ) {
                if (!selecting) {
                    item(key = "cover") {
                        Box(Modifier.fillMaxWidth().height(coverHeight)) {
                            AlbumPlaylistCover(
                                playlist,
                                tracksById,
                                1024,
                                Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        onClickLabel = stringResource(R.string.player_playlist_change_photo),
                                        role = Role.Button,
                                    ) { actions.playlists.openPhotoPicker(playlist.id) },
                            )
                            AlbumStatusScrim()
                            Row(
                                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(AlbumColors.White)
                                        .clickable(role = Role.Button) { actions.playlists.openPhotoPicker(playlist.id) }
                                        .padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        stringResource(R.string.player_playlist_change_photo),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AlbumColors.Ink,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "title") {
                        FlowRow(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    playlist.name,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = AlbumColors.Ink,
                                    modifier = Modifier.semantics { heading() },
                                )
                                val minutes = (tracks.sumOf { it.durationMs } / 60_000).toInt()
                                val count = pluralStringResource(R.plurals.library_track_count, tracks.size, tracks.size)
                                val length = when {
                                    minutes >= 60 -> stringResource(R.string.album_hours_minutes, minutes / 60, minutes % 60)
                                    minutes > 0 -> stringResource(R.string.album_minutes, minutes)
                                    else -> null
                                }
                                Text(
                                    if (length == null) count else "$count, $length",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlbumColors.Muted,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AlbumIconButton(
                                    Icons.Rounded.MoreVert,
                                    stringResource(R.string.player_playlist_options_cd),
                                    onClick = { menuOpen = true },
                                )
                                if (tracks.isNotEmpty()) {
                                    AlbumIconButton(
                                        Icons.Rounded.Shuffle,
                                        stringResource(R.string.player_shuffle_play),
                                        onClick = { actions.library.playCollection(true) },
                                    )
                                    AlbumIconButton(
                                        Icons.Rounded.PlayArrow,
                                        stringResource(R.string.player_play),
                                        onClick = { actions.library.playCollection(false) },
                                        size = 60.dp,
                                        iconSize = 36.dp,
                                        container = AlbumColors.Red,
                                        tint = AlbumColors.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!selecting) {
            // Cuando la foto ya ha pasado, la barra de estado queda sobre blanco.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(statusHeight)
                    .drawBehind { if (listState.firstVisibleItemIndex > 0) drawRect(AlbumColors.White) },
            )
            AlbumIconButton(
                Icons.AutoMirrored.Rounded.ArrowBack,
                stringResource(R.string.album_back),
                onClick = actions.playlists.closeDetail,
                container = AlbumColors.White,
                modifier = Modifier.statusBarsPadding().padding(8.dp).shadow(2.dp, CircleShape),
            )
        }
    }

    if (menuOpen) AlbumPlaylistMenu(playlist, actions, onDismiss = { menuOpen = false })
}

/** Velo claro bajo la barra de estado: los iconos oscuros se leen sobre cualquier foto. */
@Composable
internal fun AlbumStatusScrim() {
    val statusHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(statusHeight).background(AlbumColors.White.copy(alpha = 0.72f)))
        Box(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(AlbumColors.White.copy(alpha = 0.72f), AlbumColors.White.copy(alpha = 0f)),
                    ),
                ),
        )
    }
}
