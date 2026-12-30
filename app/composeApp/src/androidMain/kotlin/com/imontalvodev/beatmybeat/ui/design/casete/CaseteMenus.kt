package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun TrackMenu(track: DeviceTrack, state: PlayerUiState, actions: PlayerActions, removable: Boolean) {
    var open by remember { mutableStateOf(false) }
    val favorite = track.id in state.library.favoriteIds
    Box {
        CaseteIconButton(
            icon = CaseteIcons.More,
            description = stringResource(R.string.casete_row_options, track.title),
            onClick = { open = true },
            tint = Color.White,
            iconSize = androidx.compose.ui.unit.Dp(20f),
        )
        CaseteMenu(open, { open = false }) {
            fun run(action: (DeviceTrack) -> Unit): () -> Unit = {
                open = false
                action(track)
            }
            CaseteMenuItem(stringResource(R.string.player_action_play_next), run(actions.library.playNext))
            CaseteMenuItem(stringResource(R.string.player_action_queue), run(actions.library.queueTrack))
            CaseteMenuItem(
                stringResource(
                    if (favorite) R.string.player_action_favorite_remove else R.string.player_action_favorite_add,
                ),
                run(actions.library.toggleFavorite),
            )
            CaseteMenuItem(stringResource(R.string.player_action_playlist), run(actions.library.addToPlaylist))
            if (removable) {
                CaseteMenuItem(
                    stringResource(R.string.player_action_remove_playlist),
                    run(actions.library.removeFromSelectedPlaylist),
                )
            }
            CaseteMenuItem(
                stringResource(R.string.player_action_delete),
                run(actions.library.deleteFromDevice),
                destructive = true,
            )
        }
    }
}

@Composable
internal fun SelectionMenu(state: PlayerUiState, actions: PlayerActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        CaseteIconButton(
            icon = CaseteIcons.More,
            description = stringResource(R.string.player_selection_actions_cd),
            onClick = { open = true },
            enabled = state.selection.selectedTracks.isNotEmpty(),
        )
        CaseteMenu(open, { open = false }) {
            fun run(action: () -> Unit): () -> Unit = {
                open = false
                action()
            }
            CaseteMenuItem(stringResource(R.string.player_action_queue), run(actions.selection.queue))
            CaseteMenuItem(stringResource(R.string.player_action_play_next), run(actions.selection.playNext))
            CaseteMenuItem(stringResource(R.string.player_bulk_action_favorite), run(actions.selection.toggleFavorite))
            CaseteMenuItem(stringResource(R.string.player_action_playlist), run(actions.selection.addToPlaylist))
            if (state.selection.canRemoveFromPlaylist) {
                CaseteMenuItem(
                    stringResource(R.string.player_action_remove_playlist),
                    run(actions.selection.removeFromPlaylist),
                )
            }
            CaseteMenuItem(
                stringResource(R.string.player_action_delete),
                run(actions.selection.deleteFromDevice),
                destructive = true,
            )
        }
    }
}
