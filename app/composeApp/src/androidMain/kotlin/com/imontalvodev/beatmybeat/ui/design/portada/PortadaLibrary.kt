package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.design.occurrenceKeys
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption
import com.imontalvodev.beatmybeat.ui.feature.player.buildAlphabetIndex
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import kotlinx.coroutines.launch

/** Elementos de la lista que van antes de la primera canción: cabecera, título y pestañas. */
private const val HEADER_ITEMS = 3

@Composable
internal fun PortadaLibrary(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val palette = currentBeatMyBeatThemeProfile()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))),
    ) {
        if (state.library.isEmpty) {
            PortadaBibLibraryPlaceholder(state, actions)
        } else {
            PortadaBibLibraryContent(state, actions)
        }
    }
}

@Composable
private fun PortadaBibLibraryContent(state: PlayerUiState, actions: PlayerActions) {
    var searchRequested by rememberSaveable { mutableStateOf(false) }
    val selecting = state.selection.active
    val searching = searchRequested || state.library.query.isNotEmpty()
    fun closeSearch() {
        searchRequested = false
        actions.library.setQuery("")
    }
    BackHandler(
        enabled = searching && !selecting && !state.nowPlaying.expanded &&
            state.playlists.photoPicker == null,
    ) { closeSearch() }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selecting) {
            PortadaBibSelectionBar(state, actions, Modifier.statusBarsPadding())
        } else if (searching) {
            PortadaBibSearchField(
                query = state.library.query,
                onQuery = actions.library.setQuery,
                onClose = ::closeSearch,
                autoFocus = searchRequested,
                modifier = Modifier.statusBarsPadding(),
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            val section = state.library.section
            val detail = section == PlayerSection.Playlist && state.playlists.detailOpen
            if (section == PlayerSection.Playlist && !detail) {
                PortadaBibPlaylistsScreen(
                    state = state,
                    actions = actions,
                    pinnedAbove = searching,
                    onSearch = { searchRequested = true },
                )
            } else {
                val listState = when (section) {
                    PlayerSection.Songs -> state.library.songsListState
                    PlayerSection.Favorites -> state.library.favoritesListState
                    PlayerSection.Playlist -> state.library.playlistListState
                }
                key(section) {
                    PortadaBibSongList(
                        state = state,
                        actions = actions,
                        listState = listState,
                        compactTop = searching || selecting,
                        onSearch = { searchRequested = true },
                    )
                }
            }
        }
        if (state.nowPlaying.track != null) {
            PortadaBibLibraryMiniPlayer(state, actions)
        }
    }
}

@Composable
private fun PortadaBibLibraryMiniPlayer(state: PlayerUiState, actions: PlayerActions) {
    val track = state.nowPlaying.track
    PortadaBibMiniPlayer(
        title = track?.title,
        artist = track?.artist.orEmpty(),
        isPlaying = state.nowPlaying.isPlaying,
        progress = { state.progress.value.fraction },
        progressDescription = null,
        onTogglePlay = actions.playback.togglePlay,
        onNext = actions.playback.next,
        onOpen = actions.playback.expand,
    )
}

@Composable
private fun PortadaBibSongList(
    state: PlayerUiState,
    actions: PlayerActions,
    listState: LazyListState,
    /** Hay una barra fija arriba (búsqueda o selección): sin mosaico ni título. */
    compactTop: Boolean,
    onSearch: () -> Unit,
) {
    val library = state.library
    val section = library.section
    val tracks = library.visibleTracks
    val trackKeys = remember(tracks) { occurrenceKeys(tracks.map { it.uri }) }
    val selecting = state.selection.active
    val playlist = if (section == PlayerSection.Playlist) {
        state.playlists.playlists.firstOrNull { it.id == state.playlists.selectedPlaylistId }
    } else {
        null
    }
    var menuTrack by remember { mutableStateOf<DeviceTrack?>(null) }
    val byName = library.sortOption == SortOption.NAME_ASC || library.sortOption == SortOption.NAME_DESC
    val letters = remember(tracks, byName) {
        if (byName) buildAlphabetIndex(tracks.map { it.title }) else emptyMap()
    }
    val showRail = letters.size >= 2 && !selecting

    val mosaicSource = remember(section, library.tracks, library.favoriteIds) {
        when (section) {
            PlayerSection.Favorites -> library.tracks.filter { it.id in library.favoriteIds }
            PlayerSection.Songs -> library.tracks
            PlayerSection.Playlist -> emptyList()
        }
    }
    val mosaic = rememberPortadaBibMosaic(mosaicSource)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item(key = "top", contentType = "top") {
                when {
                    compactTop -> Spacer(Modifier.height(0.dp))
                    playlist != null -> PortadaBibPlaylistHeader(playlist, library.tracks, actions)
                    mosaic.isEmpty() -> Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                    else -> PortadaBibSongMosaic(mosaic, actions.library.playTrack)
                }
            }
            item(key = "title", contentType = "title") {
                if (!compactTop) {
                    PortadaBibTitleRow(state, actions, playlist?.name)
                }
            }
            item(key = "tabs", contentType = "tabs") {
                if (!selecting) {
                    PortadaBibTabsRow(section, actions.library.selectSection, onSearch.takeUnless { compactTop })
                }
            }
            if (tracks.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    PortadaBibListEmpty(section, library.query)
                }
            }
            itemsIndexed(tracks, key = { i, _ -> trackKeys[i] }, contentType = { _, _ -> "song" }) { _, track ->
                PortadaBibSongRow(
                    track = track,
                    isCurrent = state.nowPlaying.track?.id == track.id,
                    isPlaying = state.nowPlaying.isPlaying,
                    isFavorite = track.id in library.favoriteIds,
                    isSelected = track.uri in state.selection.selectedUris,
                    selectionMode = selecting,
                    endPadding = if (showRail) 24.dp else 0.dp,
                    onClick = {
                        if (selecting) actions.selection.toggle(track.uri)
                        else actions.library.playTrack(track)
                    },
                    onLongClick = {
                        if (selecting) actions.selection.toggle(track.uri)
                        else actions.selection.enter(track.uri)
                    },
                    onMore = { menuTrack = track },
                )
            }
        }

        if (showRail) {
            PortadaBibRail(listState, letters, maxHeight, Modifier.align(Alignment.TopEnd))
        }
        PortadaBibStatusScrim(listState, compactTop)
    }

    menuTrack?.let { track ->
        PortadaBibSongMenu(
            track = track,
            isFavorite = track.id in library.favoriteIds,
            canRemoveFromPlaylist = playlist?.songIds?.contains(track.id) == true,
            actions = actions,
            onDismiss = { menuTrack = null },
        )
    }
}

/** El índice ocupa el hueco que dejan las canciones: desde la primera fila hasta abajo. */
@Composable
private fun PortadaBibRail(
    listState: LazyListState,
    letters: Map<Char, Int>,
    height: Dp,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val top by remember(listState, statusBar, density) {
        derivedStateOf {
            val info = listState.layoutInfo
            val first = info.visibleItemsInfo.firstOrNull { it.index >= HEADER_ITEMS }
            val offset = if (first == null || first.index > HEADER_ITEMS) 0 else first.offset
            with(density) { offset.toDp() }.coerceAtLeast(statusBar)
        }
    }
    val available = height - top
    if (available < 96.dp) return
    val scope = rememberCoroutineScope()
    PortadaBibScroller(
        letters = letters.keys.toList(),
        onLetter = { letter ->
            letters[letter]?.let { scope.launch { listState.scrollToItem(it + HEADER_ITEMS) } }
        },
        modifier = modifier
            .offset { IntOffset(0, top.roundToPx()) }
            .height(minOf(available, 24.dp * letters.size)),
    )
}

/** Velo tras la barra de estado: degradado sobre las portadas y opaco en cuanto se desplaza. */
@Composable
private fun PortadaBibStatusScrim(listState: LazyListState, compactTop: Boolean) {
    if (compactTop) return
    val color = currentBeatMyBeatThemeProfile().backgroundTop
    val atTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    Spacer(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .drawBehind {
                if (atTop) {
                    val height = size.height * 1.5f
                    drawRect(
                        Brush.verticalGradient(
                            listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0f)),
                            endY = height,
                        ),
                        size = Size(size.width, height),
                    )
                } else {
                    drawRect(color)
                }
            },
    )
}
