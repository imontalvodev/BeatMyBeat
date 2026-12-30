package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple

/** «Añadir a playlist»: elegir una o varias, o crear una nueva. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortadaAddToPlaylist(state: PlayerUiState, actions: PlayerActions) {
    val add = state.addToPlaylist
    val playlists = state.playlists.playlists
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    val filtered = if (add.searchQuery.isBlank()) {
        playlists
    } else {
        playlists.filter { it.name.contains(add.searchQuery, ignoreCase = true) }
    }
    PortadaBibFullScreenDialog(onDismiss = actions.addToPlaylist.close) {
        val scheme = MaterialTheme.colorScheme
        Column(
            Modifier
                .fillMaxSize()
                .background(scheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                item(key = "header") {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        PortadaBibIconButton(
                            PortadaBibIcons.Close,
                            stringResource(R.string.common_cancel),
                            actions.addToPlaylist.close,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            stringResource(R.string.player_add_to_playlist_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = scheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            add.tracks.singleOrNull()?.title?.toTitleCaseSimple()
                                ?: stringResource(R.string.player_tracks_selected_count, add.tracks.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (playlists.size > 6) {
                            OutlinedTextField(
                                value = add.searchQuery,
                                onValueChange = actions.addToPlaylist.setSearchQuery,
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.player_playlist_search_hint)) },
                                leadingIcon = { Icon(PortadaBibIcons.Search, contentDescription = null) },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            )
                        }
                        PortadaBibSheetRow(
                            PortadaBibIcons.Plus,
                            stringResource(R.string.player_create_new_playlist),
                            actions.addToPlaylist.toggleCreatingInline,
                            tint = scheme.primary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        if (add.creatingInline) {
                            OutlinedTextField(
                                value = add.newName,
                                onValueChange = actions.addToPlaylist.setNewName,
                                singleLine = true,
                                label = { Text(stringResource(R.string.player_new_playlist_optional)) },
                                placeholder = { Text(stringResource(R.string.player_new_playlist_placeholder)) },
                                supportingText = { Text(stringResource(R.string.player_new_playlist_hint)) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (filtered.isEmpty() && add.searchQuery.isNotBlank()) {
                            Text(
                                stringResource(R.string.player_playlist_search_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        } else if (filtered.isNotEmpty()) {
                            Text(
                                stringResource(R.string.player_playlist_target),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
                items(filtered, key = { it.id }) { playlist ->
                    val selected = playlist.id in add.selectedIds
                    val selectedText = stringResource(R.string.player_playlist_selected)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selected) scheme.primary.copy(alpha = 0.18f) else scheme.primary.copy(alpha = 0f),
                            )
                            .toggleable(value = selected, role = Role.Checkbox) {
                                actions.addToPlaylist.togglePlaylist(playlist.id)
                            }
                            .semantics { if (selected) stateDescription = selectedText }
                            .heightIn(min = 62.dp)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(50.dp).clipToBounds()) {
                            PortadaBibPlaylistCover(playlist, tracksById, 50.dp, Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val count = playlist.songIds.size
                            Text(
                                pluralStringResource(R.plurals.library_track_count, count, count),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(
                                    if (selected) scheme.primary else scheme.primary.copy(alpha = 0f),
                                    PortadaBibPill,
                                )
                                .border(2.dp, if (selected) scheme.primary else scheme.onSurfaceVariant, PortadaBibPill),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    PortadaBibIcons.Check,
                                    contentDescription = null,
                                    tint = portadaBibOnAccent(),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            val targets = add.selectedIds.count { id -> playlists.any { it.id == id } } +
                if (add.newName.isNotBlank()) 1 else 0
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = actions.addToPlaylist.close, modifier = Modifier.heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.common_cancel), style = MaterialTheme.typography.labelLarge)
                }
                PortadaBibPillButton(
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
