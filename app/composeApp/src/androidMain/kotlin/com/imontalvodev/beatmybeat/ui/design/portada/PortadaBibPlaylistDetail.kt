package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import com.imontalvodev.beatmybeat.ui.feature.player.PlaylistCovers
import com.imontalvodev.beatmybeat.ui.feature.player.playlistTracksForCovers

/** Foto de la playlist o, sin ella, las carátulas de sus primeras canciones. */
@Composable
internal fun PortadaBibPlaylistCover(
    playlist: PlayerViewModel.PlaylistEntity,
    tracksById: Map<Long, DeviceTrack>,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val photo = remember(playlist.coverPath) { PlaylistCovers.file(playlist.coverPath) }
    if (photo != null) {
        AsyncImage(model = photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
        return
    }
    val first = remember(playlist.songIds, tracksById) {
        playlistTracksForCovers(playlist.songIds, tracksById.values.toList()).take(4)
    }
    when {
        first.isEmpty() -> PortadaBibPlaceholder(playlist.name, modifier, iconSize = 28.dp)
        first.size < 4 -> PortadaBibCover(first.first().uri, size, modifier, iconSize = 28.dp)
        else -> Column(modifier) {
            first.chunked(2).forEach { pair ->
                Row(Modifier.weight(1f)) {
                    pair.forEach {
                        PortadaBibCover(it.uri, size / 2, Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
        }
    }
}

/** Cabecera del detalle: la foto a lo ancho (tocar para cambiarla), volver y menú. */
@Composable
internal fun PortadaBibPlaylistHeader(
    playlist: PlayerViewModel.PlaylistEntity,
    tracks: List<DeviceTrack>,
    actions: PlayerActions,
) {
    val tracksById = remember(tracks) { tracks.associateBy { it.id } }
    val colors = portadaBibCoverColors()
    var menuOpen by remember { mutableStateOf(false) }
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth
        val height = minOf(width, screenHeight * 0.45f)
        Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
            PortadaBibPlaylistCover(
                playlist,
                tracksById,
                width,
                Modifier
                    .fillMaxSize()
                    .clickable(
                        onClickLabel = stringResource(R.string.player_playlist_change_photo),
                        role = Role.Button,
                    ) { actions.playlists.openPhotoPicker(playlist.id) },
            )
            PortadaBibIconButton(
                PortadaBibIcons.Back,
                stringResource(R.string.portada_bib_back),
                actions.playlists.closeDetail,
                tint = colors.text,
                background = colors.scrim.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
            )
            PortadaBibIconButton(
                PortadaBibIcons.More,
                stringResource(R.string.player_playlist_options_cd),
                { menuOpen = true },
                tint = colors.text,
                background = colors.scrim.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
            )
            PortadaBibIconButton(
                PortadaBibIcons.Photo,
                stringResource(R.string.player_playlist_change_photo),
                { actions.playlists.openPhotoPicker(playlist.id) },
                tint = colors.text,
                background = colors.scrim.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            )
        }
    }
    if (menuOpen) {
        PortadaBibPlaylistMenu(playlist, index = 0, count = 1, actions = actions) { menuOpen = false }
    }
}

/** Menú de una playlist. Mover solo se ofrece desde el mosaico, donde [count] es el total. */
@Composable
internal fun PortadaBibPlaylistMenu(
    playlist: PlayerViewModel.PlaylistEntity,
    index: Int,
    count: Int,
    actions: PlayerActions,
    onDismiss: () -> Unit,
) {
    PortadaBibSheet(onDismiss) {
        PortadaBibSheetTitle(playlist.name)
        fun run(action: () -> Unit) {
            onDismiss()
            action()
        }
        PortadaBibSheetRow(
            PortadaBibIcons.Edit,
            stringResource(R.string.player_edit_playlist_menu),
            { run { actions.playlists.requestRename(playlist.id) } },
        )
        PortadaBibSheetRow(
            PortadaBibIcons.Photo,
            stringResource(R.string.player_playlist_change_photo),
            { run { actions.playlists.openPhotoPicker(playlist.id) } },
        )
        if (playlist.coverPath != null) {
            PortadaBibSheetRow(
                PortadaBibIcons.Close,
                stringResource(R.string.player_playlist_remove_photo),
                { run { actions.playlists.removeCover(playlist.id) } },
            )
        }
        if (index > 0) {
            PortadaBibSheetRow(
                PortadaBibIcons.Up,
                stringResource(R.string.portada_bib_move_earlier),
                { run { actions.playlists.move(index, index - 1) } },
            )
        }
        if (index < count - 1) {
            PortadaBibSheetRow(
                PortadaBibIcons.Down,
                stringResource(R.string.portada_bib_move_later),
                { run { actions.playlists.move(index, index + 1) } },
            )
        }
        PortadaBibSheetRow(
            PortadaBibIcons.Trash,
            stringResource(R.string.player_delete_playlist_menu),
            { run { actions.playlists.requestDelete(playlist.id) } },
            tint = MaterialTheme.colorScheme.error,
        )
    }
}
