package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumTrackMenu(track: DeviceTrack, state: PlayerUiState, actions: PlayerActions, onDismiss: () -> Unit) {
    val favorite = track.id in state.library.favoriteIds
    val inPlaylist = state.library.section == PlayerSection.Playlist &&
        state.playlists.playlists.firstOrNull { it.id == state.playlists.selectedPlaylistId }
            ?.songIds?.contains(track.id) == true
    fun run(action: () -> Unit) {
        onDismiss()
        action()
    }
    AlbumSheet(onDismiss = onDismiss, title = track.title) {
        AlbumOptionRow(
            stringResource(R.string.player_action_play_next),
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            onClick = { run { actions.library.playNext(track) } },
        )
        AlbumOptionRow(
            stringResource(R.string.player_action_queue),
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            onClick = { run { actions.library.queueTrack(track) } },
        )
        AlbumOptionRow(
            stringResource(if (favorite) R.string.player_action_favorite_remove else R.string.player_action_favorite_add),
            icon = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            onClick = { run { actions.library.toggleFavorite(track) } },
        )
        AlbumOptionRow(
            stringResource(R.string.player_action_playlist),
            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
            onClick = { run { actions.library.addToPlaylist(track) } },
        )
        if (inPlaylist) {
            AlbumOptionRow(
                stringResource(R.string.player_action_remove_playlist),
                icon = Icons.Rounded.RemoveCircleOutline,
                onClick = { run { actions.library.removeFromSelectedPlaylist(track) } },
            )
        }
        AlbumOptionRow(
            stringResource(R.string.player_action_delete),
            icon = Icons.Rounded.DeleteOutline,
            tint = AlbumColors.RedDeep,
            onClick = { run { actions.library.deleteFromDevice(track) } },
        )
    }
}

@Composable
internal fun AlbumSelectionBar(state: PlayerUiState, actions: PlayerActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val count = state.selection.selectedTracks.size
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumIconButton(Icons.Rounded.Close, stringResource(R.string.common_cancel), actions.selection.clear)
        Text(
            stringResource(R.string.player_selection_count, count),
            style = MaterialTheme.typography.titleMedium,
            color = AlbumColors.Ink,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        TextButton(onClick = actions.selection.selectAll, enabled = count < state.library.visibleTracks.size) {
            Text(stringResource(R.string.player_select_all))
        }
        AlbumIconButton(
            Icons.Rounded.MoreVert,
            stringResource(R.string.player_selection_actions_cd),
            onClick = { menuOpen = true },
            enabled = count > 0,
        )
    }
    if (menuOpen) {
        fun run(action: () -> Unit) {
            menuOpen = false
            action()
        }
        AlbumSheet(onDismiss = { menuOpen = false }, title = stringResource(R.string.player_selection_count, count)) {
            AlbumOptionRow(
                stringResource(R.string.player_bulk_action_queue),
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                onClick = { run(actions.selection.queue) },
            )
            AlbumOptionRow(
                stringResource(R.string.player_bulk_action_play_next),
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                onClick = { run(actions.selection.playNext) },
            )
            AlbumOptionRow(
                stringResource(R.string.player_bulk_action_favorite),
                icon = Icons.Rounded.FavoriteBorder,
                onClick = { run(actions.selection.toggleFavorite) },
            )
            AlbumOptionRow(
                stringResource(R.string.player_bulk_action_playlist),
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = { run(actions.selection.addToPlaylist) },
            )
            if (state.selection.canRemoveFromPlaylist) {
                AlbumOptionRow(
                    stringResource(R.string.player_bulk_action_remove_playlist),
                    icon = Icons.Rounded.RemoveCircleOutline,
                    onClick = { run(actions.selection.removeFromPlaylist) },
                )
            }
            AlbumOptionRow(
                stringResource(R.string.player_bulk_action_delete),
                icon = Icons.Rounded.DeleteOutline,
                tint = AlbumColors.RedDeep,
                onClick = { run(actions.selection.deleteFromDevice) },
            )
        }
    }
}
