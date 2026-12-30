package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumLibraryDialogs(state: PlayerUiState, actions: PlayerActions) {
    val dialogs = state.dialogs
    val cancel = stringResource(R.string.common_cancel)

    dialogs.deleteTracks?.let { tracks ->
        AlbumDialog(
            title = stringResource(R.string.player_delete_confirm_title),
            onDismiss = actions.dialogs.dismissDeleteTracks,
            confirmText = stringResource(R.string.player_delete_confirm_action),
            onConfirm = actions.dialogs.confirmDeleteTracks,
            dismissText = cancel,
        ) {
            AlbumDialogText(
                if (tracks.size == 1) {
                    stringResource(R.string.player_delete_confirm_message, tracks.first().title)
                } else {
                    stringResource(R.string.player_delete_confirm_message_plural, tracks.size)
                },
            )
        }
    }

    dialogs.duplicates?.let { duplicates ->
        val count = duplicates.tracksByPlaylist.values.flatten().distinct().size
        AlbumDialog(
            title = stringResource(R.string.player_duplicates_title),
            onDismiss = actions.dialogs.dismissDuplicates,
            confirmText = stringResource(R.string.player_duplicate_action),
            onConfirm = actions.dialogs.addDuplicates,
            dismissText = stringResource(R.string.player_skip_duplicates),
            onDismissButton = actions.dialogs.skipDuplicates,
        ) {
            AlbumDialogText(pluralStringResource(R.plurals.player_duplicates_message, count, count))
        }
    }

    dialogs.deletePlaylistId?.let { id ->
        val name = state.playlists.playlists.firstOrNull { it.id == id }?.name.orEmpty()
        AlbumDialog(
            title = stringResource(R.string.player_delete_playlist_title),
            onDismiss = actions.dialogs.dismissDeletePlaylist,
            confirmText = stringResource(R.string.common_delete),
            onConfirm = actions.dialogs.confirmDeletePlaylist,
            dismissText = cancel,
        ) {
            AlbumDialogText(stringResource(R.string.player_delete_playlist_message, name))
        }
    }

    if (dialogs.renamePlaylistId != null) {
        AlbumDialog(
            title = stringResource(R.string.player_edit_playlist_title),
            onDismiss = actions.dialogs.dismissRename,
            confirmText = stringResource(R.string.player_save_button),
            onConfirm = actions.dialogs.confirmRename,
            dismissText = cancel,
        ) {
            TextField(
                value = dialogs.renameText,
                onValueChange = actions.dialogs.setRenameText,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = AlbumCorner,
                colors = albumFieldColors(),
                label = { Text(stringResource(R.string.player_edit_playlist_name)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { actions.dialogs.confirmRename() }),
            )
        }
    }
}

@Composable
private fun AlbumDialogText(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = AlbumColors.Muted)
}
