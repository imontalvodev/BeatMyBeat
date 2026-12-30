package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel

@Composable
internal fun AddToPlaylistScreen(state: PlayerUiState, actions: PlayerActions) {
    CaseteFullScreen(onDismiss = actions.addToPlaylist.close) {
        Column(
            Modifier.fillMaxSize().background(CaseteColors.BrownShelf).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AddHeader(state, actions)
            PlaylistChoices(state, actions, Modifier.weight(1f).widthIn(max = 620.dp))
            AddButtons(state, actions)
        }
    }
}

@Composable
private fun AddHeader(state: PlayerUiState, actions: PlayerActions) {
    val tracks = state.addToPlaylist.tracks
    YellowHeader {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CaseteIconButton(
                icon = CaseteIcons.Close,
                description = stringResource(R.string.common_cancel),
                onClick = actions.addToPlaylist.close,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.player_add_to_playlist_title),
                    style = CaseteTypography.headlineSmall,
                    color = CaseteColors.Brown,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    if (tracks.size == 1) {
                        tracks.first().title
                    } else {
                        stringResource(R.string.player_tracks_selected_count, tracks.size)
                    },
                    style = if (tracks.size == 1) HandTitle else CaseteTypography.titleMedium,
                    color = CaseteColors.Brown,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlaylistChoices(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val playlists = state.playlists.playlists
    val add = state.addToPlaylist
    val filtered = remember(playlists, add.searchQuery) {
        if (add.searchQuery.isBlank()) {
            playlists
        } else {
            playlists.filter { it.name.contains(add.searchQuery, ignoreCase = true) }
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (playlists.size > 6) {
            item(key = "search") {
                PaperField(
                    value = add.searchQuery,
                    onValueChange = actions.addToPlaylist.setSearchQuery,
                    label = stringResource(R.string.player_playlist_search_hint),
                )
            }
        }
        item(key = "create") { NewPlaylistCard(state, actions) }
        if (filtered.isNotEmpty()) {
            item(key = "hint") {
                Text(
                    stringResource(R.string.player_playlist_target),
                    style = CaseteTypography.titleMedium,
                    color = CaseteColors.Cream,
                )
            }
        } else if (add.searchQuery.isNotBlank()) {
            item(key = "none") {
                Text(
                    stringResource(R.string.player_playlist_search_empty),
                    style = CaseteTypography.bodyLarge,
                    color = CaseteColors.Cream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                )
            }
        }
        items(filtered, key = { it.id }) { playlist -> Choice(playlist, state, actions) }
    }
}

@Composable
private fun NewPlaylistCard(state: PlayerUiState, actions: PlayerActions) {
    val add = state.addToPlaylist
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(CaseteColors.Paper),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = add.creatingInline,
                    role = Role.Switch,
                    onValueChange = { actions.addToPlaylist.toggleCreatingInline() },
                )
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(CaseteIcons.Plus, contentDescription = null, tint = CaseteColors.Brown)
            Text(
                stringResource(R.string.player_create_new_playlist),
                style = CaseteTypography.titleMedium,
                color = CaseteColors.Brown,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (add.creatingInline) CaseteIcons.Up else CaseteIcons.Down,
                contentDescription = null,
                tint = CaseteColors.Brown,
            )
        }
        if (add.creatingInline) {
            Column(
                Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PaperField(
                    value = add.newName,
                    onValueChange = actions.addToPlaylist.setNewName,
                    label = stringResource(R.string.player_new_playlist_optional),
                    handwritten = true,
                    outlined = true,
                )
                Text(
                    stringResource(R.string.player_new_playlist_hint),
                    style = CaseteTypography.bodyMedium,
                    color = CaseteColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun Choice(playlist: PlayerViewModel.PlaylistEntity, state: PlayerUiState, actions: PlayerActions) {
    val selected = playlist.id in state.addToPlaylist.selectedIds
    val tracks = rememberCoverTracks(playlist.songIds, state.library.tracks)
    TapeRow(
        color = tapeColor(playlist.id),
        cover = {
            PlaylistArt(
                playlist.id,
                playlist.coverPath,
                tracks,
                Modifier.size(40.dp).clip(RoundedCornerShape(2.dp)),
            )
        },
        modifier = Modifier.toggleable(
            value = selected,
            role = Role.Checkbox,
            onValueChange = { actions.addToPlaylist.togglePlaylist(playlist.id) },
        ),
        trailing = {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) CaseteColors.Paper else CaseteColors.Black.copy(alpha = 0.35f))
                        .border(2.dp, CaseteColors.Paper, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            CaseteIcons.Check,
                            contentDescription = null,
                            tint = CaseteColors.Brown,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
    ) {
        Column {
            Text(playlist.name, style = HandTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                pluralStringResource(R.plurals.library_track_count, playlist.songIds.size, playlist.songIds.size),
                style = LabelSmallText,
            )
        }
    }
}

@Composable
private fun AddButtons(state: PlayerUiState, actions: PlayerActions) {
    val add = state.addToPlaylist
    val playlists = state.playlists.playlists
    val targets = add.selectedIds.count { id -> playlists.any { it.id == id } } +
        if (add.newName.isNotBlank()) 1 else 0
    Row(
        Modifier
            .fillMaxWidth()
            .background(CaseteColors.Brown)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        CaseteKey(
            label = stringResource(R.string.common_cancel),
            onClick = actions.addToPlaylist.close,
            height = 52.dp,
            labelSize = 17.sp,
            modifier = Modifier.weight(1f),
        )
        CaseteKey(
            label = if (targets > 1) {
                pluralStringResource(R.plurals.player_add_to_playlists_button, targets, targets)
            } else {
                stringResource(R.string.player_add_button)
            },
            onClick = actions.addToPlaylist.confirm,
            enabled = add.newName.isNotBlank() || add.selectedIds.isNotEmpty() || playlists.isEmpty(),
            color = KeyColor.Red,
            height = 52.dp,
            labelSize = 17.sp,
            modifier = Modifier.weight(1.6f),
        )
    }
}
