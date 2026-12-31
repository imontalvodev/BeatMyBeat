package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.design.occurrenceKeys
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption
import com.imontalvodev.beatmybeat.ui.feature.player.buildAlphabetIndex
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import kotlinx.coroutines.launch

/** Balda con las cintas de la pestaña o playlist visible, y el índice alfabético. */
@Composable
internal fun TrackShelf(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val library = state.library
    val tracks = library.visibleTracks
    if (tracks.isEmpty()) {
        ShelfEmpty(state, modifier)
        return
    }
    val trackKeys = remember(tracks) { occurrenceKeys(tracks.map { it.uri }) }
    val listState = when (library.section) {
        PlayerSection.Songs -> library.songsListState
        PlayerSection.Favorites -> library.favoritesListState
        PlayerSection.Playlist -> library.playlistListState
    }
    // Solo tiene sentido con la lista ordenada por nombre: si no, las iniciales no van seguidas.
    val index = remember(tracks, library.sortOption) {
        if (library.sortOption == SortOption.NAME_ASC || library.sortOption == SortOption.NAME_DESC) {
            buildAlphabetIndex(tracks.map { it.title })
        } else {
            emptyMap()
        }
    }
    val rail = index.size >= 2 && tracks.size > 8
    val scope = rememberCoroutineScope()
    val playlist = state.playlists.playlists.firstOrNull { it.id == state.playlists.selectedPlaylistId }
    val inPlaylist = library.section == PlayerSection.Playlist

    Row(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 14.dp, end = if (rail) 0.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            itemsIndexed(tracks, key = { i, _ -> trackKeys[i] }) { _, track ->
                TrackTape(
                    track = track,
                    state = state,
                    actions = actions,
                    removable = inPlaylist && playlist?.songIds?.contains(track.id) == true,
                )
            }
        }
        if (rail) {
            AlphabetRail(index.keys.toList()) { letter ->
                index[letter]?.let { scope.launch { listState.scrollToItem(it) } }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackTape(track: DeviceTrack, state: PlayerUiState, actions: PlayerActions, removable: Boolean) {
    val selecting = state.selection.active
    val selected = track.uri in state.selection.selectedUris
    val current = state.nowPlaying.track?.id == track.id
    val favorite = track.id in state.library.favoriteIds
    val playingText = stringResource(R.string.casete_playing)
    val selectedText = stringResource(R.string.casete_selected_state)

    TapeRow(
        color = tapeColor(track.id),
        cover = { TapeCover(track.uri, track.id, 40.dp) },
        lifted = selected,
        modifier = Modifier
            .padding(start = if (current || selected) 0.dp else 16.dp)
            .combinedClickable(
                onClick = {
                    if (selecting) actions.selection.toggle(track.uri) else actions.library.playTrack(track)
                },
                onLongClick = { if (!selecting) actions.selection.enter(track.uri) },
            )
            .semantics {
                if (selecting) this.selected = selected
                stateDescription = listOfNotNull(
                    playingText.takeIf { current },
                    selectedText.takeIf { selected },
                ).joinToString()
            },
        trailing = {
            if (selecting) SelectionMark(selected) else TrackMenu(track, state, actions, removable)
        },
    ) {
        TapeLabel(track.title, track.artist) {
            if (current) {
                Text(playingText, style = LabelSmallText.copy(color = CaseteColors.RedDeep), maxLines = 1)
            }
            if (favorite) {
                Icon(
                    CaseteIcons.HeartFilled,
                    contentDescription = stringResource(R.string.player_action_favorite),
                    tint = CaseteColors.RedDeep,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(formatMs(track.durationMs.toInt()), style = LabelSmallText, maxLines = 1)
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean) {
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (selected) CaseteColors.Paper else CaseteColors.Black.copy(alpha = 0.35f))
                .border(2.dp, CaseteColors.Paper, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(CaseteIcons.Check, contentDescription = null, tint = CaseteColors.Brown, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Iniciales a la derecha: tocar o arrastrar; la letra sale de la altura del dedo. */
@Composable
private fun AlphabetRail(letters: List<Char>, onLetter: (Char) -> Unit) {
    val currentLetters by rememberUpdatedState(letters)
    val select by rememberUpdatedState(onLetter)
    var active by remember { mutableStateOf<Char?>(null) }

    fun letterAt(y: Float, height: Int): Char =
        currentLetters[(y / height * currentLetters.size).toInt().coerceIn(0, currentLetters.lastIndex)]

    Column(
        modifier = Modifier
            .width(32.dp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                ) { change, _ ->
                    val letter = letterAt(change.position.y, size.height)
                    if (letter != active) {
                        active = letter
                        select(letter)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { select(letterAt(it.y, size.height)) }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            Text(
                letter.toString(),
                style = CaseteTypography.labelSmall,
                color = if (letter == active) CaseteColors.YellowLight else CaseteColors.Cream,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** Lista visible sin canciones: sin resultados, sin favoritas o playlist vacía. */
@Composable
private fun ShelfEmpty(state: PlayerUiState, modifier: Modifier) {
    val query = state.library.query
    val (title, body) = when {
        query.isNotBlank() -> stringResource(R.string.player_search_no_results, query) to null
        state.library.section == PlayerSection.Favorites ->
            stringResource(R.string.player_favorites_empty) to stringResource(R.string.player_favorites_empty_body)
        state.library.section == PlayerSection.Playlist ->
            stringResource(R.string.player_playlist_empty) to stringResource(R.string.player_playlist_empty_body)
        else -> stringResource(R.string.player_empty_library_title) to null
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ShelfCard(title = title, body = body, color = Color.Unspecified)
    }
}
