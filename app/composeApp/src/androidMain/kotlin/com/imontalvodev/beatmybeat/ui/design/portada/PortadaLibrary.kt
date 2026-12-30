package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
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
            items(tracks, key = { it.uri }, contentType = { "song" }) { track ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortadaBibTitleRow(state: PlayerUiState, actions: PlayerActions, playlistName: String?) {
    val scheme = MaterialTheme.colorScheme
    val tracks = state.library.visibleTracks
    var sortOpen by remember { mutableStateOf(false) }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)) {
            val title = playlistName ?: stringResource(
                if (state.library.section == PlayerSection.Favorites) R.string.portada_bib_favorites
                else R.string.portada_bib_title_all,
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.02).em),
                color = scheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.library_track_count, tracks.size, tracks.size),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        // Con peso, si salta de línea los botones siguen pegados a la derecha.
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortadaBibIconButton(
                PortadaBibIcons.Sort,
                stringResource(R.string.player_sort_cd),
                { sortOpen = true },
            )
            if (tracks.isNotEmpty()) {
                PortadaBibIconButton(
                    PortadaBibIcons.Shuffle,
                    stringResource(R.string.player_shuffle_play),
                    { actions.library.playCollection(true) },
                )
                PortadaBibIconButton(
                    PortadaBibIcons.Play,
                    stringResource(R.string.portada_bib_play_all),
                    { actions.library.playCollection(false) },
                    size = 52.dp,
                    iconSize = 28.dp,
                    tint = portadaBibOnAccent(),
                    background = scheme.primary,
                )
            }
        }
    }
    if (sortOpen) {
        PortadaBibSortSheet(state.library.sortOption, actions.library.setSortOption) { sortOpen = false }
    }
}

@Composable
private fun PortadaBibSortSheet(current: SortOption, onSelect: (SortOption) -> Unit, onDismiss: () -> Unit) {
    val options = listOf(
        SortOption.NAME_ASC to R.string.player_sort_name_asc,
        SortOption.NAME_DESC to R.string.player_sort_name_desc,
        SortOption.NEWEST_FIRST to R.string.player_sort_recent,
        SortOption.OLDEST_FIRST to R.string.player_sort_oldest,
    )
    PortadaBibSheet(onDismiss) {
        PortadaBibSheetTitle(stringResource(R.string.player_sort_cd))
        options.forEach { (option, label) ->
            val selected = option == current
            PortadaBibSheetRow(
                icon = if (option == SortOption.NEWEST_FIRST || option == SortOption.NAME_DESC) {
                    PortadaBibIcons.Down
                } else {
                    PortadaBibIcons.Up
                },
                label = stringResource(label),
                onClick = {
                    onSelect(option)
                    onDismiss()
                },
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                checked = selected,
                modifier = Modifier.semantics { this.selected = selected },
            )
        }
    }
}

/** Pestañas Canciones, Favoritas y Listas; la activa lleva además una raya. */
@Composable
internal fun PortadaBibTabsRow(
    current: PlayerSection,
    onSelect: (PlayerSection) -> Unit,
    onSearch: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val tabs = listOf(
        PlayerSection.Songs to R.string.player_section_songs,
        PlayerSection.Favorites to R.string.portada_bib_favorites,
        PlayerSection.Playlist to R.string.portada_bib_lists,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            tabs.forEach { (section, label) ->
                val selected = current == section
                val color = if (selected) scheme.primary else scheme.onSurfaceVariant
                val accent = scheme.primary
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(selected = selected, role = Role.Tab) { onSelect(section) }
                        .padding(horizontal = 11.dp)
                        .drawBehind {
                            if (selected) {
                                val h = 3.dp.toPx()
                                drawRect(
                                    accent,
                                    topLeft = Offset(0f, size.height - h * 2),
                                    size = Size(size.width, h),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
        }
        if (onSearch != null) {
            PortadaBibIconButton(
                PortadaBibIcons.Search,
                stringResource(R.string.player_search_placeholder),
                onSearch,
            )
        }
    }
}

@Composable
private fun PortadaBibSearchField(
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    autoFocus: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Solo al abrirlo: al volver a la biblioteca con una búsqueda hecha no salta el teclado.
    LaunchedEffect(Unit) { if (autoFocus && query.isEmpty()) focus.requestFocus() }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaBibIconButton(PortadaBibIcons.Back, stringResource(R.string.portada_bib_close_search), onClose)
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            placeholder = {
                Text(
                    stringResource(R.string.player_search_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = scheme.primary,
                unfocusedIndicatorColor = scheme.onSurfaceVariant,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        if (query.isNotEmpty()) {
            PortadaBibIconButton(
                PortadaBibIcons.Close,
                stringResource(R.string.player_search_clear_cd),
                { onQuery("") },
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun PortadaBibListEmpty(section: PlayerSection, query: String) {
    val (title, body) = when {
        query.isNotBlank() -> stringResource(R.string.player_search_no_results, query.trim()) to null
        section == PlayerSection.Favorites ->
            stringResource(R.string.player_favorites_empty) to
                stringResource(R.string.player_favorites_empty_body)
        else ->
            stringResource(R.string.player_playlist_empty) to
                stringResource(R.string.player_playlist_empty_body)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 32.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
