package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

/** Caja de cinta: lomo de color, foto y ficha de papel. */
@Composable
internal fun TapeBox(
    playlistId: Long,
    name: String,
    count: Int,
    art: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val color = tapeColor(playlistId)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .shadow(5.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(CaseteColors.Paper),
    ) {
        Box(Modifier.width(20.dp).fillMaxHeight().background(color))
        Column(Modifier.weight(1f)) {
            art(Modifier.fillMaxWidth().height(152.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).background(color))
            Row(Modifier.fillMaxWidth().heightIn(min = 84.dp)) {
                Column(Modifier.weight(1f).padding(start = 10.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(
                        name,
                        style = HandTitle.copy(fontSize = 19.sp, lineHeight = 21.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        pluralStringResource(R.plurals.library_track_count, count, count),
                        style = LabelSmallText.copy(fontSize = 15.sp),
                    )
                }
                trailing?.let { Box(Modifier.align(Alignment.Bottom)) { it() } }
            }
        }
    }
}

@Composable
internal fun PlaylistShelf(state: PlayerUiState, actions: PlayerActions) {
    val playlists = state.playlists.playlists
    if (playlists.isEmpty()) {
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            ShelfCard(
                title = stringResource(R.string.player_playlists_empty),
                body = stringResource(R.string.player_playlists_empty_body),
                action = stringResource(R.string.player_playlists_create_first),
                onAction = actions.playlists.createEmpty,
            )
        }
        return
    }
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val ids by rememberUpdatedState(playlists.map { it.id })
    val reorder = rememberReorderableLazyGridState(gridState) { from, to ->
        val fromIndex = ids.indexOf(from.key)
        val toIndex = ids.indexOf(to.key)
        if (fromIndex >= 0 && toIndex >= 0) {
            actions.playlists.move(fromIndex, toIndex)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(140.dp),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { index, playlist ->
            ReorderableItem(reorder, key = playlist.id) { dragging ->
                val tracks = rememberCoverTracks(playlist.songIds, state.library.tracks)
                TapeBox(
                    playlistId = playlist.id,
                    name = playlist.name,
                    count = playlist.songIds.size,
                    art = { PlaylistArt(playlist.id, playlist.coverPath, tracks, it) },
                    modifier = Modifier
                        .shadow(if (dragging) 16.dp else 0.dp, RoundedCornerShape(5.dp))
                        .longPressDraggableHandle(
                            onDragStarted = {
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            },
                        )
                        .clickable(role = Role.Button) { actions.playlists.open(playlist.id) },
                    trailing = {
                        PlaylistMenu(
                            playlist = playlist,
                            actions = actions,
                            onMoveEarlier = if (index > 0) {
                                { actions.playlists.move(index, index - 1) }
                            } else {
                                null
                            },
                            onMoveLater = if (index < playlists.lastIndex) {
                                { actions.playlists.move(index, index + 1) }
                            } else {
                                null
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaylistMenu(
    playlist: PlayerViewModel.PlaylistEntity,
    actions: PlayerActions,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    size: Dp = 20.dp,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        CaseteIconButton(
            icon = CaseteIcons.More,
            description = stringResource(R.string.casete_row_options, playlist.name),
            onClick = { open = true },
            iconSize = size,
        )
        CaseteMenu(open, { open = false }) {
            fun run(action: () -> Unit): () -> Unit = {
                open = false
                action()
            }
            CaseteMenuItem(
                stringResource(R.string.player_edit_playlist_menu),
                run { actions.playlists.requestRename(playlist.id) },
            )
            CaseteMenuItem(
                stringResource(R.string.player_playlist_change_photo),
                run { actions.playlists.openPhotoPicker(playlist.id) },
            )
            if (playlist.coverPath != null) {
                CaseteMenuItem(
                    stringResource(R.string.player_playlist_remove_photo),
                    run { actions.playlists.removeCover(playlist.id) },
                )
            }
            onMoveEarlier?.let { CaseteMenuItem(stringResource(R.string.casete_move_earlier), run(it)) }
            onMoveLater?.let { CaseteMenuItem(stringResource(R.string.casete_move_later), run(it)) }
            CaseteMenuItem(
                stringResource(R.string.player_delete_playlist_menu),
                run { actions.playlists.requestDelete(playlist.id) },
                destructive = true,
            )
        }
    }
}

@Composable
internal fun PlaylistDetailHeader(
    playlist: PlayerViewModel.PlaylistEntity,
    state: PlayerUiState,
    actions: PlayerActions,
) {
    val tracks = rememberCoverTracks(playlist.songIds, state.library.tracks)
    val changePhoto = stringResource(R.string.player_playlist_change_photo)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaseteIconButton(
            icon = CaseteIcons.Back,
            description = stringResource(R.string.casete_back),
            onClick = actions.playlists.closeDetail,
        )
        Box(Modifier.weight(1f))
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
        PlaylistMenu(playlist, actions, size = 24.dp)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val side = if (isShortScreen()) 56.dp else 96.dp
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .clickable(onClickLabel = changePhoto, role = Role.Button) {
                    actions.playlists.openPhotoPicker(playlist.id)
                }
                .semantics { contentDescription = changePhoto }
                .height(side),
        ) {
            Box(Modifier.width(10.dp).fillMaxHeight().background(tapeColor(playlist.id)))
            PlaylistArt(playlist.id, playlist.coverPath, tracks, Modifier.width(side).fillMaxHeight())
        }
        Column(Modifier.weight(1f)) {
            Text(
                playlist.name,
                style = HandTitle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.library_track_count, playlist.songIds.size, playlist.songIds.size),
                style = CaseteTypography.titleMedium,
                color = CaseteColors.Brown,
            )
        }
    }
}
