package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.design.occurrenceKeys
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption
import com.imontalvodev.beatmybeat.ui.feature.player.buildAlphabetIndex
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import com.imontalvodev.beatmybeat.ui.theme.EqualizerBars
import kotlinx.coroutines.launch

/**
 * Lista de canciones de la portada y del detalle de playlist: las [headerCount] primeras entradas
 * las pone [header].
 */
@Composable
internal fun AlbumTrackList(
    state: PlayerUiState,
    actions: PlayerActions,
    tracks: List<DeviceTrack>,
    listState: LazyListState,
    headerCount: Int,
    modifier: Modifier = Modifier,
    emptyContent: @Composable () -> Unit,
    header: LazyListScope.() -> Unit,
) {
    var menuTrack by remember { mutableStateOf<DeviceTrack?>(null) }
    val scope = rememberCoroutineScope()
    val sort = state.library.sortOption
    val trackKeys = remember(tracks) { occurrenceKeys(tracks.map { it.uri }) }
    val alphabet = remember(tracks, sort) {
        if (sort == SortOption.NAME_ASC || sort == SortOption.NAME_DESC) {
            buildAlphabetIndex(tracks.map { it.title })
        } else {
            emptyMap()
        }
    }
    // El índice solo aparece dentro de la lista, para no tapar la cabecera ni las portadas.
    val scrolledIntoList by remember(listState, headerCount) {
        derivedStateOf { listState.firstVisibleItemIndex >= headerCount.coerceAtLeast(1) }
    }
    val showRail = scrolledIntoList && alphabet.size >= 2

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            header()
            if (tracks.isEmpty()) {
                item(key = "empty") { emptyContent() }
            } else {
                itemsIndexed(tracks, key = { i, _ -> trackKeys[i] }) { _, track ->
                    AlbumTrackRow(
                        track = track,
                        state = state,
                        actions = actions,
                        endInset = if (showRail) 20.dp else 0.dp,
                        onMenu = { menuTrack = track },
                    )
                }
            }
        }
        if (showRail) {
            AlbumAlphabetRail(
                letters = alphabet.keys.toList(),
                modifier = Modifier.align(Alignment.CenterEnd),
                onLetter = { letter ->
                    alphabet[letter]?.let { target -> scope.launch { listState.scrollToItem(target + headerCount) } }
                },
            )
        }
    }

    menuTrack?.let { track ->
        AlbumTrackMenu(track, state, actions, onDismiss = { menuTrack = null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTrackRow(
    track: DeviceTrack,
    state: PlayerUiState,
    actions: PlayerActions,
    endInset: androidx.compose.ui.unit.Dp,
    onMenu: () -> Unit,
) {
    val selecting = state.selection.active
    val selected = track.uri in state.selection.selectedUris
    val current = state.nowPlaying.track?.id == track.id
    val playing = current && state.nowPlaying.isPlaying
    val selectedLabel = stringResource(R.string.player_track_selected_cd)
    val playingLabel = stringResource(R.string.player_now_playing)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) AlbumColors.Field else AlbumColors.White)
            .combinedClickable(
                onClick = {
                    if (selecting) actions.selection.toggle(track.uri) else actions.library.playTrack(track)
                },
                onLongClick = {
                    if (selecting) actions.selection.toggle(track.uri) else actions.selection.enter(track.uri)
                },
            )
            .semantics {
                if (selecting) this.selected = selected
                if (selected) stateDescription = selectedLabel else if (current) stateDescription = playingLabel
            }
            .heightIn(min = 72.dp)
            .padding(start = 20.dp, end = if (selecting) 20.dp else 8.dp + endInset, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
            AlbumArtwork(track, 180, Modifier.fillMaxSize())
            if (selecting) {
                if (selected) {
                    Box(
                        Modifier.fillMaxSize().background(AlbumColors.Red.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = AlbumColors.White, modifier = Modifier.size(32.dp))
                    }
                }
            } else if (current) {
                Box(Modifier.fillMaxSize().background(AlbumColors.White.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
                    if (playing) {
                        EqualizerBars(color = AlbumColors.Red, height = 24.dp)
                    } else {
                        Box(Modifier.size(width = 24.dp, height = 4.dp).background(AlbumColors.Red))
                    }
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (current) AlbumColors.RedDeep else AlbumColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = AlbumColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (track.id in state.library.favoriteIds) {
            Icon(
                Icons.Rounded.Favorite,
                contentDescription = stringResource(R.string.player_section_favorites),
                tint = AlbumColors.Red,
                modifier = Modifier.padding(end = 8.dp).size(16.dp),
            )
        }
        if (track.durationMs > 0) {
            Text(formatMs(track.durationMs.toInt()), style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Muted)
        }
        if (!selecting) {
            Spacer(Modifier.width(4.dp))
            AlbumIconButton(
                Icons.Rounded.MoreVert,
                stringResource(R.string.album_track_options, track.title),
                onClick = onMenu,
                tint = AlbumColors.Muted,
            )
        }
    }
}

@Composable
private fun AlbumAlphabetRail(letters: List<Char>, onLetter: (Char) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(letters)
    val select by rememberUpdatedState(onLetter)
    var active by remember { mutableStateOf<Char?>(null) }
    BoxWithConstraints(modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        val height = (letters.size * 24).dp.coerceAtMost(maxHeight)
        Column(
            Modifier
                .width(28.dp)
                .size(width = 28.dp, height = height)
                .background(AlbumColors.White.copy(alpha = 0.92f))
                .pointerInput(Unit) {
                    fun pick(y: Float) {
                        val index = (y / size.height * current.size).toInt().coerceIn(0, current.lastIndex)
                        val letter = current[index]
                        if (letter != active) {
                            active = letter
                            select(letter)
                        }
                    }
                    detectVerticalDragGestures(onDragEnd = { active = null }, onDragCancel = { active = null }) { change, _ ->
                        pick(change.position.y)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val index = (offset.y / size.height * current.size).toInt().coerceIn(0, current.lastIndex)
                        select(current[index])
                    }
                }
                .clearAndSetSemantics {},
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { letter ->
                Text(
                    letter.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (letter == active) AlbumColors.Red else AlbumColors.Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
