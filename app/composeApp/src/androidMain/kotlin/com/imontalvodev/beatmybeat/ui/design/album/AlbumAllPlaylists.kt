package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState

/** Todas las playlists en rejilla; se reordenan manteniendo pulsada una portada. */
@Composable
internal fun AlbumAllPlaylists(state: PlayerUiState, actions: PlayerActions, onOpen: (Long) -> Unit) {
    val playlists = state.playlists.playlists
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    var menuId by remember { mutableStateOf<Long?>(null) }
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val ids by rememberUpdatedState(playlists.map { it.id })
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        val fromIndex = ids.indexOf(from.key)
        val toIndex = ids.indexOf(to.key)
        if (fromIndex >= 0 && toIndex >= 0) {
            actions.playlists.move(fromIndex, toIndex)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumIconButton(
                Icons.AutoMirrored.Rounded.ArrowBack,
                stringResource(R.string.album_back),
                onClick = { actions.library.selectSection(PlayerSection.Songs) },
            )
            AlbumScreenTitle(stringResource(R.string.player_section_playlist), Modifier.weight(1f).padding(start = 4.dp))
            AlbumIconButton(Icons.Rounded.Add, stringResource(R.string.album_new_playlist), actions.playlists.createEmpty)
        }
        if (playlists.isEmpty()) {
            AlbumMessage(
                title = stringResource(R.string.player_playlists_empty),
                body = stringResource(R.string.player_playlists_empty_body),
                action = stringResource(R.string.player_playlists_create_first),
                onAction = actions.playlists.createEmpty,
            )
        } else {
            val moveUp = stringResource(R.string.player_playlist_reorder_cd)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    ReorderableItem(reorderState, key = playlist.id) { dragging ->
                        val index = playlists.indexOfFirst { it.id == playlist.id }
                        Column(
                            Modifier
                                .graphicsLayer {
                                    scaleX = if (dragging) 1.04f else 1f
                                    scaleY = if (dragging) 1.04f else 1f
                                }
                                .longPressDraggableHandle(
                                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                )
                                .clickable { onOpen(playlist.id) }
                                .semantics {
                                    customActions = listOfNotNull(
                                        if (index > 0) {
                                            CustomAccessibilityAction("$moveUp ↑") {
                                                actions.playlists.move(index, index - 1)
                                                true
                                            }
                                        } else {
                                            null
                                        },
                                        if (index < playlists.lastIndex) {
                                            CustomAccessibilityAction("$moveUp ↓") {
                                                actions.playlists.move(index, index + 1)
                                                true
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                },
                        ) {
                            Box {
                                AlbumPlaylistCover(
                                    playlist,
                                    tracksById,
                                    512,
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.75f)
                                        .shadow(if (dragging) 10.dp else 0.dp, AlbumCorner)
                                        .clip(AlbumCorner),
                                )
                                AlbumIconButton(
                                    Icons.Rounded.MoreVert,
                                    stringResource(R.string.album_playlist_options, playlist.name),
                                    onClick = { menuId = playlist.id },
                                    container = AlbumColors.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                )
                            }
                            AlbumPlaylistLabel(playlist)
                        }
                    }
                }
            }
        }
    }

    playlists.firstOrNull { it.id == menuId }?.let { playlist ->
        AlbumPlaylistMenu(playlist, actions, onDismiss = { menuId = null })
    }
}
