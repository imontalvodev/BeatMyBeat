package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

/** Confirmaciones de borrado y duplicados, y renombrado de playlist. */
@Composable
internal fun LibraryDialogSheets(state: PlayerUiState, actions: PlayerActions) {
    val dialogs = state.dialogs
    val playlists = state.playlists.playlists

    dialogs.deleteTracks?.let { tracks ->
        CaseteDialog(
            title = stringResource(R.string.player_delete_confirm_title),
            onDismiss = actions.dialogs.dismissDeleteTracks,
            buttons = {
                DialogKey(stringResource(R.string.common_cancel), actions.dialogs.dismissDeleteTracks)
                DialogKey(
                    stringResource(R.string.player_delete_confirm_action),
                    actions.dialogs.confirmDeleteTracks,
                    KeyColor.Red,
                )
            },
        ) {
            DialogText(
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
        CaseteDialog(
            title = stringResource(R.string.player_duplicates_title),
            onDismiss = actions.dialogs.dismissDuplicates,
            buttons = {
                DialogKey(stringResource(R.string.player_skip_duplicates), actions.dialogs.skipDuplicates)
                DialogKey(stringResource(R.string.player_duplicate_action), actions.dialogs.addDuplicates, KeyColor.Red)
            },
        ) {
            DialogText(pluralStringResource(R.plurals.player_duplicates_message, count, count))
        }
    }

    dialogs.deletePlaylistId?.let { id ->
        val name = playlists.firstOrNull { it.id == id }?.name.orEmpty()
        CaseteDialog(
            title = stringResource(R.string.player_delete_playlist_title),
            onDismiss = actions.dialogs.dismissDeletePlaylist,
            buttons = {
                DialogKey(stringResource(R.string.common_cancel), actions.dialogs.dismissDeletePlaylist)
                DialogKey(stringResource(R.string.common_delete), actions.dialogs.confirmDeletePlaylist, KeyColor.Red)
            },
        ) {
            DialogText(stringResource(R.string.player_delete_playlist_message, name))
        }
    }

    if (dialogs.renamePlaylistId != null) {
        CaseteDialog(
            title = stringResource(R.string.player_edit_playlist_title),
            onDismiss = actions.dialogs.dismissRename,
            buttons = {
                DialogKey(stringResource(R.string.common_cancel), actions.dialogs.dismissRename)
                DialogKey(stringResource(R.string.player_save_button), actions.dialogs.confirmRename, KeyColor.Red)
            },
        ) {
            PaperField(
                value = dialogs.renameText,
                onValueChange = actions.dialogs.setRenameText,
                label = stringResource(R.string.player_edit_playlist_name),
                handwritten = true,
                outlined = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { actions.dialogs.confirmRename() }),
            )
        }
    }
}
