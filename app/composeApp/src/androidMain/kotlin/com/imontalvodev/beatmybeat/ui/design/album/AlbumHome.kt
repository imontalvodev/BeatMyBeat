package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption

internal val AlbumTitlePadding = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)

@Composable
internal fun AlbumHome(
    state: PlayerUiState,
    actions: PlayerActions,
    onOpenPlaylist: (Long) -> Unit,
    onShowAll: () -> Unit,
) {
    val favorites = state.library.section == PlayerSection.Favorites
    val query = state.library.query
    val tracks = state.library.visibleTracks
    val selecting = state.selection.active
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    val searching = searchOpen || query.isNotEmpty()
    val listState = if (favorites) state.library.favoritesListState else state.library.songsListState
    val showStrip = !searching && !selecting
    // Cabeceras antes de la primera canción: título, buscador o tira, y número de canciones.
    val headerCount = if (selecting) 0 else 2 + (if (searching) 1 else 0) + (if (showStrip) 1 else 0)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        if (selecting) AlbumSelectionBar(state, actions)
        AlbumTrackList(
            state = state,
            actions = actions,
            tracks = tracks,
            listState = listState,
            headerCount = headerCount,
            modifier = Modifier.weight(1f),
            emptyContent = {
                when {
                    query.isNotBlank() -> AlbumMessage(stringResource(R.string.player_search_no_results, query.trim()))
                    favorites -> AlbumMessage(
                        stringResource(R.string.player_favorites_empty),
                        stringResource(R.string.player_favorites_empty_body),
                    )
                }
            },
        ) {
            if (!selecting) {
                item(key = "title") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumScreenTitle(stringResource(R.string.nav_player), Modifier.weight(1f))
                        AlbumIconButton(
                            if (searching) Icons.Rounded.Close else Icons.Rounded.Search,
                            stringResource(if (searching) R.string.album_close else R.string.album_search),
                            onClick = {
                                if (searching) {
                                    actions.library.setQuery("")
                                    searchOpen = false
                                } else {
                                    searchOpen = true
                                }
                            },
                        )
                        AlbumIconButton(
                            Icons.AutoMirrored.Rounded.Sort,
                            stringResource(R.string.player_sort_cd),
                            onClick = { sortOpen = true },
                        )
                    }
                }
                if (searching) {
                    item(key = "search") {
                        AlbumSearchField(query, actions.library.setQuery, requestFocus = query.isEmpty())
                    }
                }
                if (showStrip) {
                    item(key = "strip") {
                        AlbumPlaylistStrip(state, actions, onOpen = onOpenPlaylist, onShowAll = onShowAll)
                    }
                }
                item(key = "songs") { AlbumSongsHeader(state, actions, favorites) }
            }
        }
    }

    if (sortOpen) {
        AlbumSheet(onDismiss = { sortOpen = false }, title = stringResource(R.string.player_sort_cd)) {
            listOf(
                SortOption.NAME_ASC to R.string.player_sort_name_asc,
                SortOption.NAME_DESC to R.string.player_sort_name_desc,
                SortOption.NEWEST_FIRST to R.string.player_sort_recent,
                SortOption.OLDEST_FIRST to R.string.player_sort_oldest,
            ).forEach { (option, label) ->
                AlbumOptionRow(
                    title = stringResource(label),
                    selected = option == state.library.sortOption,
                    onClick = {
                        actions.library.setSortOption(option)
                        sortOpen = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AlbumSongsHeader(state: PlayerUiState, actions: PlayerActions, favorites: Boolean) {
    val count = state.library.visibleTracks.size
    val countText = pluralStringResource(R.plurals.library_track_count, count, count)
    // Si el número y los botones no caben en una línea, los botones bajan.
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            if (favorites) {
                AlbumSectionTitle(stringResource(R.string.player_section_favorites))
                Text(countText, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Muted)
            } else {
                AlbumSectionTitle(countText)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AlbumIconButton(
                if (favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                stringResource(if (favorites) R.string.album_show_all_songs else R.string.album_show_favorites),
                onClick = {
                    actions.library.selectSection(if (favorites) PlayerSection.Songs else PlayerSection.Favorites)
                },
                tint = if (favorites) AlbumColors.Red else AlbumColors.Ink,
                modifier = Modifier.semantics { selected = favorites },
            )
            if (count > 0) {
                AlbumIconButton(
                    Icons.Rounded.Shuffle,
                    stringResource(R.string.player_shuffle_play),
                    onClick = { actions.library.playCollection(true) },
                )
                AlbumIconButton(
                    Icons.Rounded.PlayArrow,
                    stringResource(R.string.player_play),
                    onClick = { actions.library.playCollection(false) },
                    size = 52.dp,
                    iconSize = 32.dp,
                    container = AlbumColors.Red,
                    tint = AlbumColors.White,
                )
            }
        }
    }
}

@Composable
private fun AlbumSearchField(query: String, onChange: (String) -> Unit, requestFocus: Boolean) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { if (requestFocus) focus.requestFocus() }
    Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        TextField(
            value = query,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            singleLine = true,
            shape = AlbumCorner,
            colors = albumFieldColors(),
            placeholder = { Text(stringResource(R.string.player_search_placeholder), maxLines = 1) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    AlbumIconButton(
                        Icons.Rounded.Close,
                        stringResource(R.string.player_search_clear_cd),
                        onClick = { onChange("") },
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
    }
}

@Composable
internal fun albumFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = AlbumColors.Field,
    unfocusedContainerColor = AlbumColors.Field,
    errorContainerColor = AlbumColors.Field,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    cursorColor = AlbumColors.Red,
    focusedTextColor = AlbumColors.Ink,
    unfocusedTextColor = AlbumColors.Ink,
    focusedLabelColor = AlbumColors.Ink,
    unfocusedLabelColor = AlbumColors.Muted,
    focusedPlaceholderColor = AlbumColors.Muted,
    unfocusedPlaceholderColor = AlbumColors.Muted,
    focusedLeadingIconColor = AlbumColors.Ink,
    unfocusedLeadingIconColor = AlbumColors.Ink,
)
