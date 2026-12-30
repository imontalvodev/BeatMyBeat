package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumPlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) {
    val picker = state.playlists.photoPicker ?: return
    val playlist = state.playlists.playlists.firstOrNull { it.id == picker.playlistId } ?: return
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    var allCovers by rememberSaveable { mutableStateOf(false) }
    val useCover: (DeviceTrack) -> Unit = { actions.playlists.useSongCover(picker.playlistId, it) }

    AlbumFullScreen(onDismiss = actions.playlists.closePhotoPicker) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            AlbumPlaylistCover(playlist, tracksById, 1024, Modifier.fillMaxWidth().height(maxHeight * 0.55f))
            Box(Modifier.fillMaxSize().background(AlbumColors.Ink.copy(alpha = 0.45f)))
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight - 112.dp)
                    .background(AlbumColors.White)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(top = 22.dp, bottom = 16.dp),
            ) {
                AlbumSectionTitle(
                    stringResource(R.string.design_photo_title, picker.playlistName),
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                )
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, bottom = 8.dp).height(166.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (picker.coverPath != null) {
                        val current = stringResource(R.string.album_current_photo)
                        Box(
                            Modifier
                                .size(166.dp)
                                .border(4.dp, AlbumColors.Red)
                                .padding(4.dp)
                                .semantics { contentDescription = current },
                        ) {
                            AlbumPlaylistCover(playlist, tracksById, 512, Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(32.dp)
                                    .background(AlbumColors.Red, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = AlbumColors.White)
                            }
                        }
                    }
                    if (picker.songCovers.isNotEmpty()) {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(picker.songCovers, key = { it.uri }) { track -> SongCover(track, useCover) }
                        }
                    } else {
                        Box(Modifier.weight(1f).height(166.dp), contentAlignment = Alignment.Center) {
                            if (picker.loadingCovers) {
                                CircularProgressIndicator(color = AlbumColors.Red)
                            } else {
                                Text(
                                    stringResource(R.string.design_photo_no_covers),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlbumColors.Muted,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }
                AlbumOptionRow(
                    stringResource(R.string.design_photo_gallery),
                    subtitle = stringResource(R.string.design_photo_gallery_hint),
                    icon = Icons.Rounded.FolderOpen,
                    onClick = { actions.playlists.changeCover(picker.playlistId) },
                )
                AlbumOptionRow(
                    stringResource(R.string.design_photo_from_song),
                    subtitle = pluralStringResource(R.plurals.library_track_count, picker.songCount, picker.songCount),
                    icon = Icons.Rounded.MusicNote,
                    trailing = if (allCovers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    enabled = picker.songCovers.isNotEmpty(),
                    onClick = { allCovers = !allCovers },
                )
                if (allCovers) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        picker.songCovers.forEach { track -> SongCover(track, useCover) }
                    }
                }
                if (picker.coverPath != null) {
                    AlbumOptionRow(
                        stringResource(R.string.design_photo_remove),
                        subtitle = stringResource(R.string.design_photo_remove_hint),
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = { actions.playlists.removeCover(picker.playlistId) },
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            AlbumIconButton(
                Icons.Rounded.Close,
                stringResource(R.string.album_close),
                onClick = actions.playlists.closePhotoPicker,
                container = AlbumColors.White,
                modifier = Modifier.statusBarsPadding().padding(8.dp),
            )
        }
    }
}

@Composable
private fun SongCover(track: DeviceTrack, onUse: (DeviceTrack) -> Unit) {
    val description = stringResource(R.string.album_use_this_cover, track.title)
    AlbumArtwork(
        track,
        256,
        Modifier
            .size(78.dp)
            .clickable(role = Role.Button) { onUse(track) }
            .semantics { contentDescription = description },
    )
}
