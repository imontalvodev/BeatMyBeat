package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption

@Composable
internal fun CaseteLibrary(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    if (state.library.isEmpty) {
        LibraryPlaceholder(state, actions, modifier)
        return
    }
    val section = state.library.section
    val detail = state.playlists.playlists
        .firstOrNull { it.id == state.playlists.selectedPlaylistId }
        ?.takeIf { section == PlayerSection.Playlist && state.playlists.detailOpen }
    val showShelf = section == PlayerSection.Playlist && detail == null

    Column(modifier.fillMaxSize().background(CaseteColors.BrownShelf)) {
        YellowHeader {
            when {
                state.selection.active -> SelectionHeader(state, actions)
                detail != null -> PlaylistDetailHeader(detail, state, actions)
                else -> LibraryHeader(state, actions)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (showShelf) {
                PlaylistShelf(state, actions)
            } else {
                TrackShelf(state, actions, Modifier.widthIn(max = 620.dp).fillMaxSize())
            }
        }
        LibraryMiniPlayer(state, actions)
    }
}

@Composable
private fun LibraryMiniPlayer(state: PlayerUiState, actions: PlayerActions) {
    val track = state.nowPlaying.track ?: return
    Box(
        modifier = Modifier.fillMaxWidth().background(CaseteColors.Brown),
        contentAlignment = Alignment.Center,
    ) {
        MiniDisplay(
            title = track.title,
            artist = track.artist,
            isPlaying = state.nowPlaying.isPlaying,
            progress = { state.progress.value.fraction },
            onOpen = actions.playback.expand,
            onTogglePlay = actions.playback.togglePlay,
            onNext = actions.playback.next,
            modifier = Modifier.widthIn(max = 620.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
        )
    }
}

@Composable
private fun LibraryHeader(state: PlayerUiState, actions: PlayerActions) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val section = state.library.section
    val playlists = section == PlayerSection.Playlist
    val showSearch = !playlists && (searching || state.library.query.isNotEmpty())
    val short = isShortScreen()

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showSearch) {
            SearchField(
                query = state.library.query,
                onQuery = actions.library.setQuery,
                onClose = {
                    actions.library.setQuery("")
                    searching = false
                },
                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                focus = searching,
            )
        } else {
            if (short) {
                Box(Modifier.weight(1f))
            } else {
                ScreenTitle(stringResource(R.string.casete_library_title), Modifier.weight(1f))
            }
            if (playlists) {
                CaseteIconButton(
                    icon = CaseteIcons.Plus,
                    description = stringResource(R.string.casete_create_playlist),
                    onClick = actions.playlists.createEmpty,
                    tint = androidx.compose.ui.graphics.Color.White,
                    background = CaseteColors.Brown,
                    modifier = Modifier.padding(end = 12.dp),
                )
            } else {
                CaseteIconButton(
                    icon = CaseteIcons.Search,
                    description = stringResource(R.string.casete_search_cd),
                    onClick = { searching = true },
                )
                CaseteIconButton(
                    icon = CaseteIcons.Play,
                    description = stringResource(R.string.player_play),
                    onClick = { actions.library.playCollection(false) },
                    enabled = state.library.visibleTracks.isNotEmpty(),
                )
                CaseteIconButton(
                    icon = CaseteIcons.Shuffle,
                    description = stringResource(R.string.player_cd_shuffle),
                    onClick = { actions.library.playCollection(true) },
                    enabled = state.library.visibleTracks.isNotEmpty(),
                )
            }
        }
    }
    if (!playlists && !short) {
        LibrarySortLine(state, actions, Modifier.padding(start = 16.dp, end = 16.dp))
    }
    val tabs = listOf(
        PlayerSection.Songs to stringResource(R.string.player_section_songs),
        PlayerSection.Favorites to stringResource(R.string.casete_tab_favorites),
        PlayerSection.Playlist to stringResource(R.string.casete_tab_playlists),
    )
    FolderTabs(
        options = tabs,
        selected = section,
        onSelect = actions.library.selectSection,
        modifier = Modifier.padding(top = if (playlists) 12.dp else 0.dp),
    )
}

@Composable
private fun LibrarySortLine(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val sort = state.library.sortOption
    val count = state.library.visibleTracks.size
    val order = stringResource(
        when (sort) {
            SortOption.NAME_ASC -> R.string.casete_order_az
            SortOption.NAME_DESC -> R.string.casete_order_za
            SortOption.NEWEST_FIRST -> R.string.casete_order_new
            SortOption.OLDEST_FIRST -> R.string.casete_order_old
        },
    )
    val choices = listOf(
        SortOption.NEWEST_FIRST to R.string.player_sort_recent,
        SortOption.OLDEST_FIRST to R.string.player_sort_oldest,
        SortOption.NAME_ASC to R.string.player_sort_name_asc,
        SortOption.NAME_DESC to R.string.player_sort_name_desc,
    )
    SortLine(
        text = stringResource(
            R.string.casete_subtitle,
            pluralStringResource(R.plurals.library_track_count, count, count),
            order,
        ),
        options = choices.map { stringResource(it.second) to (it.first == sort) },
        onSelect = { actions.library.setSortOption(choices[it].first) },
        modifier = modifier,
    )
}

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    focus: Boolean,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val requester = androidx.compose.runtime.remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (focus && query.isEmpty()) requester.requestFocus() }
    PaperField(
        value = query,
        onValueChange = onQuery,
        label = stringResource(R.string.player_search_placeholder),
        modifier = modifier.focusRequester(requester),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        trailing = {
            CaseteIconButton(
                icon = CaseteIcons.Close,
                description = stringResource(
                    if (query.isEmpty()) R.string.casete_search_close else R.string.player_search_clear_cd,
                ),
                onClick = { if (query.isEmpty()) onClose() else onQuery("") },
            )
        },
    )
}

@Composable
private fun SelectionHeader(state: PlayerUiState, actions: PlayerActions) {
    val selected = state.selection.selectedTracks.size
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaseteIconButton(
            icon = CaseteIcons.Close,
            description = stringResource(R.string.casete_selection_close),
            onClick = actions.selection.clear,
        )
        Text(
            stringResource(R.string.player_selection_count, selected),
            style = CaseteTypography.headlineSmall,
            color = CaseteColors.Brown,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).semantics { heading() },
        )
        SelectionMenu(state, actions)
    }
    DialogLikeRow {
        CaseteKey(
            label = stringResource(R.string.player_select_all),
            onClick = actions.selection.selectAll,
            enabled = selected < state.library.visibleTracks.size,
            height = 48.dp,
            travel = 4.dp,
            shadow = CaseteColors.Brown.copy(alpha = 0.45f),
            labelSize = 16.sp,
            modifier = Modifier.widthIn(min = 112.dp, max = 220.dp),
        )
        CaseteKey(
            label = stringResource(R.string.player_action_queue),
            onClick = actions.selection.queue,
            enabled = selected > 0,
            height = 48.dp,
            travel = 4.dp,
            shadow = CaseteColors.Brown.copy(alpha = 0.45f),
            labelSize = 16.sp,
            modifier = Modifier.widthIn(min = 112.dp, max = 220.dp),
        )
    }
}

@Composable
private fun DialogLikeRow(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}
