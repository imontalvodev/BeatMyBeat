package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumAddToPlaylist(state: PlayerUiState, actions: PlayerActions) {
    val add = state.addToPlaylist
    val playlists = state.playlists.playlists
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    val filtered = remember(playlists, add.searchQuery) {
        if (add.searchQuery.isBlank()) playlists else playlists.filter { it.name.contains(add.searchQuery, true) }
    }
    val targets = add.selectedIds.count { id -> playlists.any { it.id == id } } + if (add.newName.isNotBlank()) 1 else 0

    AlbumFullScreen(onDismiss = actions.addToPlaylist.close) {
        Column(
            Modifier.fillMaxSize().background(AlbumColors.White).statusBarsPadding().navigationBarsPadding().imePadding(),
        ) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                AlbumIconButton(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    stringResource(R.string.common_cancel),
                    actions.addToPlaylist.close,
                )
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    AlbumSectionTitle(stringResource(R.string.player_add_to_playlist_title))
                    Text(
                        if (add.tracks.size == 1) {
                            add.tracks.first().title
                        } else {
                            stringResource(R.string.player_tracks_selected_count, add.tracks.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlbumColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LazyColumn(Modifier.weight(1f)) {
                if (playlists.size > 6) {
                    item(key = "search") {
                        TextField(
                            value = add.searchQuery,
                            onValueChange = actions.addToPlaylist.setSearchQuery,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            singleLine = true,
                            shape = AlbumCorner,
                            colors = albumFieldColors(),
                            placeholder = { Text(stringResource(R.string.player_playlist_search_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                    }
                }
                item(key = "create") {
                    AlbumOptionRow(
                        stringResource(R.string.player_create_new_playlist),
                        icon = Icons.Rounded.Add,
                        trailing = if (add.creatingInline) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        onClick = actions.addToPlaylist.toggleCreatingInline,
                    )
                    if (add.creatingInline) {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                            TextField(
                                value = add.newName,
                                onValueChange = actions.addToPlaylist.setNewName,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = AlbumCorner,
                                colors = albumFieldColors(),
                                label = { Text(stringResource(R.string.player_new_playlist_optional)) },
                                placeholder = { Text(stringResource(R.string.player_new_playlist_placeholder)) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { actions.addToPlaylist.confirm() }),
                            )
                            Text(
                                stringResource(R.string.player_new_playlist_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = AlbumColors.Muted,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
                if (filtered.isEmpty() && add.searchQuery.isNotBlank()) {
                    item(key = "none") { AlbumMessage(stringResource(R.string.player_playlist_search_empty)) }
                }
                items(filtered, key = { it.id }) { playlist ->
                    val selected = playlist.id in add.selectedIds
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (selected) AlbumColors.Field else AlbumColors.White)
                            .toggleable(value = selected, role = Role.Checkbox) {
                                actions.addToPlaylist.togglePlaylist(playlist.id)
                            }
                            .heightIn(min = 76.dp)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AlbumPlaylistCover(playlist, tracksById, 180, Modifier.size(width = 45.dp, height = 60.dp).clip(AlbumCorner))
                        Column(Modifier.weight(1f)) {
                            Text(
                                playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = AlbumColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                pluralStringResource(R.plurals.library_track_count, playlist.songIds.size, playlist.songIds.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AlbumColors.Muted,
                            )
                        }
                        Icon(
                            if (selected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (selected) AlbumColors.Red else AlbumColors.Muted,
                        )
                    }
                }
            }

            HorizontalDivider(color = AlbumColors.Divider)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = actions.addToPlaylist.close) {
                    Text(stringResource(R.string.common_cancel), color = AlbumColors.Ink)
                }
                AlbumPrimaryButton(
                    text = if (targets > 1) {
                        pluralStringResource(R.plurals.player_add_to_playlists_button, targets, targets)
                    } else {
                        stringResource(R.string.player_add_button)
                    },
                    onClick = actions.addToPlaylist.confirm,
                    enabled = add.newName.isNotBlank() || add.selectedIds.isNotEmpty() || playlists.isEmpty(),
                )
            }
        }
    }
}
