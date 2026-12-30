package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

/** Confirmaciones de borrado, duplicados y cambio de nombre de una playlist. */
@Composable
internal fun PortadaLibraryDialogs(state: PlayerUiState, actions: PlayerActions) {
    val dialogs = state.dialogs
    dialogs.deleteTracks?.let { tracks ->
        PortadaBibDialog(
            title = stringResource(R.string.player_delete_confirm_title),
            confirm = stringResource(R.string.player_delete_confirm_action),
            onConfirm = actions.dialogs.confirmDeleteTracks,
            dismiss = stringResource(R.string.common_cancel),
            onDismiss = actions.dialogs.dismissDeleteTracks,
        ) {
            Text(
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
        PortadaBibDialog(
            title = stringResource(R.string.player_duplicates_title),
            confirm = stringResource(R.string.player_duplicate_action),
            onConfirm = actions.dialogs.addDuplicates,
            dismiss = stringResource(R.string.player_skip_duplicates),
            onDismiss = actions.dialogs.skipDuplicates,
            onOutside = actions.dialogs.dismissDuplicates,
        ) {
            Text(pluralStringResource(R.plurals.player_duplicates_message, count, count))
        }
    }
    dialogs.deletePlaylistId?.let { id ->
        val name = state.playlists.playlists.firstOrNull { it.id == id }?.name.orEmpty()
        PortadaBibDialog(
            title = stringResource(R.string.player_delete_playlist_title),
            confirm = stringResource(R.string.common_delete),
            onConfirm = actions.dialogs.confirmDeletePlaylist,
            dismiss = stringResource(R.string.common_cancel),
            onDismiss = actions.dialogs.dismissDeletePlaylist,
        ) {
            Text(stringResource(R.string.player_delete_playlist_message, name))
        }
    }
    if (dialogs.renamePlaylistId != null) {
        PortadaBibDialog(
            title = stringResource(R.string.player_edit_playlist_title),
            confirm = stringResource(R.string.player_save_button),
            onConfirm = actions.dialogs.confirmRename,
            dismiss = stringResource(R.string.common_cancel),
            onDismiss = actions.dialogs.dismissRename,
        ) {
            OutlinedTextField(
                value = dialogs.renameText,
                onValueChange = actions.dialogs.setRenameText,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.player_edit_playlist_name)) },
            )
        }
    }
}

@Composable
private fun PortadaBibDialog(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit,
    onOutside: () -> Unit = onDismiss,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onOutside,
        containerColor = portadaBibSheetColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(4.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = content,
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismiss, style = MaterialTheme.typography.labelLarge) }
        },
    )
}
