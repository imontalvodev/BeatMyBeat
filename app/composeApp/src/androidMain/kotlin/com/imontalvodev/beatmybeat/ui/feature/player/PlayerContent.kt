package com.imontalvodev.beatmybeat.ui.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import android.view.WindowManager
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.ScreenHeader
import com.imontalvodev.beatmybeat.ui.theme.Spacing
import androidx.compose.ui.res.pluralStringResource
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.TrackListSkeleton
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import kotlinx.coroutines.launch

@Composable
internal fun ClasicoLibrary(
    state: PlayerUiState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val palette = currentBeatMyBeatThemeProfile()
    val bgBrush = Brush.verticalGradient(colors = listOf(palette.backgroundTop, palette.backgroundBottom))
    val deviceTracks = state.library.tracks

    if (state.library.isEmpty) {
        ClasicoLibraryPlaceholder(state, actions, modifier)
        return
    }

    val uiScope = rememberCoroutineScope()
    val favoriteIds = state.library.favoriteIds
    val query = state.library.query
    val selectedSection = state.library.section
    val sortOption = state.library.sortOption
    val visibleTracks = state.library.visibleTracks
    val playlists = state.playlists.playlists
    val selectedPlaylistId = state.playlists.selectedPlaylistId
    val playlistDetailOpen = state.playlists.detailOpen
    val selectionMode = state.selection.active
    val selectedTrackUris = state.selection.selectedUris
    val selectedTracksOrdered = state.selection.selectedTracks
    val bulkRemoveAvailable = state.selection.canRemoveFromPlaylist
    val currentTrack = state.nowPlaying.track
    val isPlaying = state.nowPlaying.isPlaying

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
            ) {
                ScreenHeader(
                    title = stringResource(R.string.nav_player),
                    subtitle = pluralStringResource(
                        R.plurals.library_track_count,
                        deviceTracks.size,
                        deviceTracks.size,
                    ),
                    actions = {
                        LibrarySortMenu(
                            selectedSort = sortOption,
                            onSelectSort = actions.library.setSortOption,
                        )
                    },
                )

                LibrarySearchField(
                    query = query,
                    onQueryChange = actions.library.setQuery,
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                LibrarySectionChips(
                    selectedSection = selectedSection,
                    onSelectSection = actions.library.selectSection,
                )

                Spacer(modifier = Modifier.height(Spacing.md))

                if (selectedSection == PlayerSection.Playlist) {
                    if (playlistDetailOpen && selectedPlaylistId != null) {
                        val openPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
                        PlaylistDetailHeader(
                            playlistName = openPlaylist?.name ?: "",
                            trackCount = openPlaylist?.songIds?.size ?: 0,
                            onBack = actions.playlists.closeDetail,
                            onRequestRename = actions.playlists.requestRename,
                            onRequestDelete = actions.playlists.requestDelete,
                            playlistId = selectedPlaylistId!!,
                            coverPath = openPlaylist?.coverPath,
                            onRequestChangeCover = actions.playlists.changeCover,
                            onRequestRemoveCover = actions.playlists.removeCover,
                        )
                    } else {
                        PlaylistPickerBar(
                            modifier = Modifier.weight(1f),
                            onRequestChangeCover = actions.playlists.changeCover,
                            onRequestRemoveCover = actions.playlists.removeCover,
                            onMovePlaylist = actions.playlists.move,
                            playlists = playlists,
                            selectedPlaylistId = selectedPlaylistId,
                            onSelect = actions.playlists.open,
                            onCreateEmpty = actions.playlists.createEmpty,
                            onRequestDelete = actions.playlists.requestDelete,
                            onRequestRename = actions.playlists.requestRename,
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.sm))
                }

                val showTracksArea = selectedSection != PlayerSection.Playlist || playlistDetailOpen

                if (selectedSection == PlayerSection.Favorites && !selectionMode && visibleTracks.isNotEmpty()) {
                    FavoritesBanner(count = visibleTracks.size)
                    Spacer(modifier = Modifier.height(Spacing.sm))
                }
                if (showTracksArea) {
                    AnimatedContent(
                        targetState = selectionMode,
                        transitionSpec = {
                            fadeIn(tween(Motion.STANDARD)) togetherWith fadeOut(tween(Motion.QUICK))
                        },
                        label = "library_action_row",
                    ) { selecting ->
                        if (selecting) {
                            SelectionActionBar(
                                selectedCount = selectedTracksOrdered.size,
                                canSelectAll = visibleTracks.isNotEmpty() &&
                                    selectedTracksOrdered.size < visibleTracks.size,
                                onSelectAll = actions.selection.selectAll,
                                onClose = actions.selection.clear,
                                actions = {
                                    TrackSelectionOverflowMenu(
                                        selectedCount = selectedTracksOrdered.size,
                                        contentDescription = stringResource(R.string.player_selection_actions_cd),
                                        onQueue = actions.selection.queue,
                                        onPlayNext = actions.selection.playNext,
                                        onToggleFavorite = actions.selection.toggleFavorite,
                                        onAddToPlaylist = actions.selection.addToPlaylist,
                                        onDeleteFromDevice = actions.selection.deleteFromDevice,
                                        showRemoveFromPlaylist = bulkRemoveAvailable,
                                        onRemoveFromPlaylist = actions.selection.removeFromPlaylist,
                                    )
                                },
                            )
                        } else if (visibleTracks.isNotEmpty()) {
                            PlayShuffleRow(
                                onPlay = { actions.library.playCollection(false) },
                                onShuffle = { actions.library.playCollection(true) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(Spacing.sm))
                }

                if (showTracksArea) {
                AnimatedContent(
                    targetState = selectedSection,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(Motion.STANDARD)) + slideInHorizontally { it / 6 }) togetherWith
                            (fadeOut(animationSpec = tween(Motion.QUICK)) + slideOutHorizontally { -it / 6 })
                    },
                    label = "player_section_content",
                ) { section ->
                    val tracksInSection = remember(
                        deviceTracks,
                        favoriteIds,
                        playlists,
                        selectedPlaylistId,
                        query,
                        section,
                        sortOption,
                    ) {
                        buildVisibleTracksForSection(
                            deviceTracks,
                            favoriteIds,
                            playlists,
                            selectedPlaylistId,
                            query,
                            section,
                            sortOption,
                        )
                    }
                    val activeListState = when (section) {
                        PlayerSection.Songs -> state.library.songsListState
                        PlayerSection.Favorites -> state.library.favoritesListState
                        PlayerSection.Playlist -> state.library.playlistListState
                    }
                    // Rail A-Z (U3). Solo tiene sentido con la lista ordenada por nombre: con
                    // cualquier otro orden las iniciales no serian monotonas y saltar a una
                    // letra dejaria al usuario en un sitio arbitrario.
                    val alphabetIndex = remember(tracksInSection, sortOption) {
                        if (sortOption != SortOption.NAME_ASC && sortOption != SortOption.NAME_DESC) {
                            emptyMap()
                        } else {
                            buildAlphabetIndex(tracksInSection.map { it.title })
                        }
                    }
                    if (tracksInSection.isEmpty()) {
                        LibraryListEmptyHint(
                            section = section,
                            query = query,
                            modifier = Modifier.weight(1f),
                        )
                    } else
                    Row(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = activeListState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        contentPadding = PaddingValues(bottom = Spacing.sm),
                    ) {
                        items(
                            items = tracksInSection,
                            key = { it.uri },
                        ) { track ->
                        val currentPlaylist =
                            selectedPlaylistId?.let { pid -> playlists.firstOrNull { it.id == pid } }
                        val showRemoveFromPlaylist =
                            section == PlayerSection.Playlist &&
                                selectedPlaylistId != null &&
                                currentPlaylist?.songIds?.contains(track.id) == true
                        val isFavorite = favoriteIds.contains(track.id)
                        TrackRow(
                            track = track,
                            isPlaying = isPlaying,
                            isCurrent = currentTrack?.id == track.id,
                            isSelected = selectedTrackUris.contains(track.uri),
                            selectionMode = selectionMode,
                            showOverflowMenu = !selectionMode,
                            showSelectedActionsMenu = false,
                            onEnterSelectionMode = { actions.selection.enter(track.uri) },
                            onToggleSelection = { actions.selection.toggle(track.uri) },
                            onPlayTrack = { actions.library.playTrack(track) },
                            onQueue = { actions.library.queueTrack(track) },
                            onPlayNext = { actions.library.playNext(track) },
                            onToggleFavorite = { actions.library.toggleFavorite(track) },
                            onAddToPlaylist = { actions.library.addToPlaylist(track) },
                            onDeleteFromDevice = { actions.library.deleteFromDevice(track) },
                            onBulkQueue = actions.selection.queue,
                            onBulkPlayNext = actions.selection.playNext,
                            onBulkToggleFavorite = actions.selection.toggleFavorite,
                            onBulkAddToPlaylist = actions.selection.addToPlaylist,
                            onBulkDeleteFromDevice = actions.selection.deleteFromDevice,
                            bulkSelectionCount = selectedTracksOrdered.size,
                            showBulkRemoveFromPlaylist = bulkRemoveAvailable,
                            onBulkRemoveFromPlaylist = actions.selection.removeFromPlaylist,
                            isFavorite = isFavorite,
                            showRemoveFromPlaylist = showRemoveFromPlaylist,
                            onRemoveFromPlaylist = { actions.library.removeFromSelectedPlaylist(track) },
                        )
                    }
                }
                    if (alphabetIndex.size >= 2) {
                        AlphabetFastScroller(
                            letters = alphabetIndex.keys.toList(),
                            onLetterSelected = { letter ->
                                alphabetIndex[letter]?.let { target ->
                                    uiScope.launch { activeListState.scrollToItem(target) }
                                }
                            },
                        )
                    }
                }
                }
                }
            }

            AnimatedVisibility(
                visible = currentTrack != null,
                modifier = Modifier.fillMaxWidth(),
                enter = slideInVertically { it } + fadeIn(animationSpec = tween(Motion.STANDARD)),
                exit = slideOutVertically { it } + fadeOut(animationSpec = tween(Motion.QUICK)),
            ) {
                ClasicoLibraryMiniPlayer(state, actions)
            }
        }
    }
}

/** Biblioteca sin canciones: pedir permiso, esqueleto mientras escanea o invitación a descargar. */
@Composable
private fun ClasicoLibraryPlaceholder(
    state: PlayerUiState,
    actions: PlayerActions,
    modifier: Modifier,
) {
    val palette = currentBeatMyBeatThemeProfile()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.backgroundTop, palette.backgroundBottom),
                ),
            ),
    ) {
        when {
            !state.library.hasAudioPermission -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.player_audio_permission_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.player_audio_permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    TextButton(onClick = actions.library.requestAudioPermission) {
                        Text(stringResource(R.string.player_audio_permission_grant))
                    }
                }
            }

            state.library.syncing -> {
                TrackListSkeleton(modifier = Modifier.fillMaxSize())
            }

            else -> {
                LibraryEmptyState(
                    modifier = Modifier.fillMaxSize(),
                    onOpenDownloader = actions.library.openDownloader,
                )
            }
        }
    }
}

/** Mini reproductor propio de Biblioteca; aislado para que la posición solo lo recomponga a él. */
@Composable
private fun ClasicoLibraryMiniPlayer(
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val currentTrack = state.nowPlaying.track
    val progress = state.progress.value
    val miniDurationMs = progress.durationMs.toInt().takeIf { it > 0 } ?: 0
    val miniCurrentMs = (progress.fraction.coerceIn(0f, 1f) * miniDurationMs).toInt()
    val miniSliderA11y = stringResource(
        R.string.player_slider_a11y,
        formatMs(miniCurrentMs),
        formatMs(miniDurationMs),
    )
    MiniPlayerBar(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        title = currentTrack?.title,
        artist = currentTrack?.artist,
        isPlaying = state.nowPlaying.isPlaying,
        position = progress.fraction,
        artwork = state.nowPlaying.artwork,
        progressAccessibilityLabel = miniSliderA11y,
        onTogglePlay = actions.playback.togglePlay,
        onNext = actions.playback.next,
        onOpenExpanded = actions.playback.expand,
    )
}

@Composable
internal fun ClasicoNowPlaying(
    state: PlayerUiState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val nowPlaying = state.nowPlaying
    val lyrics = state.lyrics
    val progress = state.progress.value
    ExpandedPlayerOverlay(
        modifier = modifier,
        track = nowPlaying.track,
        artwork = nowPlaying.artwork,
        lyricsState = lyrics.content,
        lyricsPositionMs = progress.lyricsPositionMs,
        isPlaying = nowPlaying.isPlaying,
        position = progress.fraction,
        onClose = actions.playback.collapse,
        onTogglePlay = actions.playback.togglePlay,
        onPrev = actions.playback.previous,
        onNext = actions.playback.next,
        onSeekPreview = actions.playback.seekPreview,
        onSeekCommit = actions.playback.seekCommit,
        onSeekToLyricsPosition = actions.lyrics.seekTo,
        shuffleOn = nowPlaying.shuffleOn,
        repeatMode = nowPlaying.repeatMode,
        onToggleShuffle = actions.playback.toggleShuffle,
        onToggleRepeat = actions.playback.cycleRepeat,
        canRefreshLyrics = lyrics.canRefresh,
        canDeleteLyrics = lyrics.canDelete,
        onRefreshLyrics = actions.lyrics.refresh,
        onDeleteLyrics = actions.lyrics.delete,
        karaokeMode = lyrics.karaokeMode,
        onKaraokeModeChange = actions.lyrics.setKaraokeMode,
        karaokePitchSemitones = lyrics.karaokePitchSemitones,
        karaokeSpeed = lyrics.karaokeSpeed,
        onKaraokePitchChange = actions.lyrics.setKaraokePitch,
        onKaraokeSpeedChange = actions.lyrics.setKaraokeSpeed,
        onResetKaraokeTuning = actions.lyrics.resetKaraokeTuning,
        isFavorite = nowPlaying.isFavorite,
        onToggleFavorite = actions.playback.toggleFavorite,
        onOpenQueue = actions.queue.open,
    )
}

/** Cola a pantalla completa, en su propia ventana. */
@Composable
internal fun ClasicoQueue(
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val queue = state.queue
    Dialog(
        onDismissRequest = actions.queue.close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
    // usePlatformDefaultWidth = false solo quita el límite de ancho; la ventana
    // sigue midiéndose por su contenido a menos que se fuerce a ocupar la pantalla.
    val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
    SideEffect {
        dialogWindowProvider?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        )
    }
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
    ) {
    BackHandler { actions.queue.close() }

    PlayerQueueScreen(
        currentTrack = queue.currentTrack,
        upNext = queue.upNext,
        totalCount = queue.totalCount,
        shuffleOn = queue.shuffleOn,
        onClose = actions.queue.close,
        onClear = actions.queue.clear,
        onPlayItem = actions.queue.playItem,
        onRemoveItem = actions.queue.removeItem,
        onMoveItem = actions.queue.moveItem,
        onMoveFinished = actions.queue.moveFinished,
    )
    }
    }
}

/** Pantalla «Añadir a playlist»: elegir una o varias, o crear una nueva. */
@Composable
internal fun ClasicoAddToPlaylist(
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val deviceTracks = state.library.tracks
    val playlists = state.playlists.playlists
    val addToPlaylistTracks = state.addToPlaylist.tracks
    val addToPlaylistSelectedIds = state.addToPlaylist.selectedIds
    val addToPlaylistNewName = state.addToPlaylist.newName
    val addToPlaylistSearchQuery = state.addToPlaylist.searchQuery
    val creatingNewPlaylistInline = state.addToPlaylist.creatingInline
    Dialog(
        onDismissRequest = actions.addToPlaylist.close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
    val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
    SideEffect {
        dialogWindowProvider?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        )
    }
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
    ) {
    val tracksToAdd = addToPlaylistTracks
    val tracksById = remember(deviceTracks) { deviceTracks.associateBy { it.id } }
    val filteredPlaylists = remember(playlists, addToPlaylistSearchQuery) {
        if (addToPlaylistSearchQuery.isBlank()) {
            playlists
        } else {
            playlists.filter { it.name.contains(addToPlaylistSearchQuery, ignoreCase = true) }
        }
    }

    BackHandler { actions.addToPlaylist.close() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = actions.addToPlaylist.close) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.player_add_to_playlist_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (tracksToAdd.size == 1) {
                            tracksToAdd.first().title.toTitleCaseSimple()
                        } else {
                            stringResource(R.string.player_tracks_selected_count, tracksToAdd.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

            if (playlists.size > 6) {
                OutlinedTextField(
                    value = addToPlaylistSearchQuery,
                    onValueChange = actions.addToPlaylist.setSearchQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.player_playlist_search_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                )
            }

            // Crear nueva playlist: fila expandible, separada de la selección de una
            // existente para que las dos acciones no se confundan.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { actions.addToPlaylist.toggleCreatingInline() },
                shape = RoundedCornerShape(Radius.sm),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.player_create_new_playlist),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (creatingNewPlaylistInline) {
                                Icons.Filled.KeyboardArrowUp
                            } else {
                                Icons.Filled.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                    AnimatedVisibility(visible = creatingNewPlaylistInline) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = addToPlaylistNewName,
                                onValueChange = actions.addToPlaylist.setNewName,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.player_new_playlist_optional)) },
                                placeholder = { Text(stringResource(R.string.player_new_playlist_placeholder)) },
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.player_new_playlist_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            }

            if (filteredPlaylists.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.player_playlist_target),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredPlaylists, key = { it.id }) { p ->
                        val selected = p.id in addToPlaylistSelectedIds
                        val coverTracks = remember(p.songIds, tracksById) {
                            p.songIds.take(4).mapNotNull { tracksById[it] }
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { actions.addToPlaylist.togglePlaylist(p.id) },
                            shape = RoundedCornerShape(Radius.sm),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                            ),
                            border = if (selected) {
                                androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                )
                            } else {
                                null
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PlaylistCoverMosaic(tracks = coverTracks, sizeDp = 40)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.library_track_count,
                                            p.songIds.size,
                                            p.songIds.size,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    )
                                }
                                Icon(
                                    imageVector = if (selected) {
                                        Icons.Filled.CheckBox
                                    } else {
                                        Icons.Filled.CheckBoxOutlineBlank
                                    },
                                    contentDescription = if (selected) {
                                        stringResource(R.string.player_playlist_selected)
                                    } else {
                                        null
                                    },
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                    },
                                )
                            }
                        }
                    }
                }
            } else if (addToPlaylistSearchQuery.isNotBlank()) {
                Text(
                    text = stringResource(R.string.player_playlist_search_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = actions.addToPlaylist.close) {
                    Text(stringResource(R.string.common_cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = addToPlaylistNewName.isNotBlank() ||
                        addToPlaylistSelectedIds.isNotEmpty() ||
                        playlists.isEmpty(),
                    onClick = actions.addToPlaylist.confirm,
                ) {
                    val targetCount = addToPlaylistSelectedIds.count { id -> playlists.any { it.id == id } } +
                        if (addToPlaylistNewName.isNotBlank()) 1 else 0
                    Text(
                        if (targetCount > 1) {
                            pluralStringResource(R.plurals.player_add_to_playlists_button, targetCount, targetCount)
                        } else {
                            stringResource(R.string.player_add_button)
                        },
                    )
                }
            }
        }
    }
    }
    }
}

/** Confirmaciones de borrado, duplicados y renombrado de playlist. */
@Composable
internal fun ClasicoLibraryDialogs(
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val playlists = state.playlists.playlists
    // DIALOG: confirmar eliminación de canción(es) del dispositivo
    state.dialogs.deleteTracks?.let { tracksToDelete ->
        val count = tracksToDelete.size
        val firstTitle = tracksToDelete.first().title
        AlertDialog(
            onDismissRequest = actions.dialogs.dismissDeleteTracks,
            title = { Text(stringResource(R.string.player_delete_confirm_title)) },
            text = {
                Text(
                    if (count == 1) {
                        stringResource(R.string.player_delete_confirm_message, firstTitle)
                    } else {
                        stringResource(R.string.player_delete_confirm_message_plural, count)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = actions.dialogs.confirmDeleteTracks) {
                    Text(stringResource(R.string.player_delete_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.dialogs.dismissDeleteTracks) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    // DIALOG: confirmación duplicado en playlist
    val duplicateDialog = state.dialogs.duplicates
    if (duplicateDialog != null) {
        val d = duplicateDialog
        val count = d.tracksByPlaylist.values.flatten().distinct().size
        AlertDialog(
            onDismissRequest = actions.dialogs.dismissDuplicates,
            title = { Text(stringResource(R.string.player_duplicates_title)) },
            text = {
                Text(
                    pluralStringResource(R.plurals.player_duplicates_message, count, count)
                )
            },
            confirmButton = {
                TextButton(onClick = actions.dialogs.addDuplicates) {
                    Text(stringResource(R.string.player_duplicate_action))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.dialogs.skipDuplicates) {
                    Text(stringResource(R.string.player_skip_duplicates))
                }
            },
        )
    }

    // DIALOG: eliminar playlist
    val playlistDeleteDialogId = state.dialogs.deletePlaylistId
    if (playlistDeleteDialogId != null) {
        val id = playlistDeleteDialogId
        val name = playlists.firstOrNull { it.id == id }?.name ?: "Playlist"
        AlertDialog(
            onDismissRequest = actions.dialogs.dismissDeletePlaylist,
            title = { Text(stringResource(R.string.player_delete_playlist_title)) },
            text = { Text(stringResource(R.string.player_delete_playlist_message, name)) },
            confirmButton = {
                TextButton(onClick = actions.dialogs.confirmDeletePlaylist) {
                    Text(stringResource(R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.dialogs.dismissDeletePlaylist) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    // DIALOG: renombrar playlist
    if (state.dialogs.renamePlaylistId != null) {
        AlertDialog(
            onDismissRequest = actions.dialogs.dismissRename,
            title = { Text(stringResource(R.string.player_edit_playlist_title)) },
            text = {
                OutlinedTextField(
                    value = state.dialogs.renameText,
                    onValueChange = actions.dialogs.setRenameText,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.player_edit_playlist_name)) },
                )
            },
            confirmButton = {
                TextButton(onClick = actions.dialogs.confirmRename) {
                    Text(stringResource(R.string.player_save_button))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.dialogs.dismissRename) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}
