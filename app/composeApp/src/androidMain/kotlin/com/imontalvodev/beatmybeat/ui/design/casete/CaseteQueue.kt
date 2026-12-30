package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
internal fun CaseteQueue(state: PlayerUiState, actions: PlayerActions) {
    CaseteFullScreen(onDismiss = actions.queue.close) {
        Column(
            Modifier.fillMaxSize().background(CaseteColors.BrownShelf),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            QueueHeader(state, actions)
            QueueList(state, actions)
        }
    }
}

@Composable
private fun QueueHeader(state: PlayerUiState, actions: PlayerActions) {
    val queue = state.queue
    YellowHeader {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CaseteIconButton(
                icon = CaseteIcons.Back,
                description = stringResource(R.string.casete_back),
                onClick = actions.queue.close,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.casete_queue_title),
                    style = CaseteTypography.headlineMedium,
                    color = CaseteColors.Brown,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    pluralStringResource(R.plurals.library_track_count, queue.totalCount, queue.totalCount),
                    style = CaseteTypography.titleMedium,
                    color = CaseteColors.Brown,
                )
            }
            if (queue.upNext.isNotEmpty()) {
                CaseteKey(
                    label = stringResource(R.string.player_clear_queue),
                    onClick = actions.queue.clear,
                    height = 48.dp,
                    travel = 4.dp,
                    shadow = CaseteColors.Brown.copy(alpha = 0.45f),
                    labelSize = 16.sp,
                    modifier = Modifier.widthIn(min = 88.dp, max = 140.dp),
                )
            }
        }
    }
}

@Composable
private fun QueueList(state: PlayerUiState, actions: PlayerActions) {
    val queue = state.queue
    val upNext = queue.upNext
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    // Claves estables aunque la misma canción esté dos veces: uri y número de aparición.
    val keys = remember(upNext) {
        val seen = HashMap<String, Int>()
        upNext.map { track ->
            val n = seen.getOrDefault(track.uri, 0)
            seen[track.uri] = n + 1
            "${track.uri}#$n"
        }
    }
    val currentKeys by rememberUpdatedState(keys)
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = currentKeys.indexOf(from.key)
        val toIndex = currentKeys.indexOf(to.key)
        if (fromIndex >= 0 && toIndex >= 0) {
            actions.queue.moveItem(fromIndex, toIndex)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    val dragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    val reorderLabel = stringResource(R.string.player_reorder_cd)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        state = listState,
        modifier = Modifier.widthIn(max = 620.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        queue.currentTrack?.let { current ->
            item(key = "now_label") { ShelfLabel(stringResource(R.string.player_now_playing)) }
            item(key = "now") { QueueTape(current, lifted = true) }
        }
        if (upNext.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.player_queue_empty_hint),
                    style = CaseteTypography.bodyLarge,
                    color = CaseteColors.Cream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                )
            }
        } else {
            item(key = "next_label") {
                Column {
                    ShelfLabel(stringResource(R.string.player_queue_up_next, upNext.size))
                    if (queue.shuffleOn) {
                        Text(
                            stringResource(R.string.casete_queue_shuffle_note),
                            style = CaseteTypography.bodyMedium,
                            color = CaseteColors.MutedOnDark,
                        )
                    }
                }
            }
        }
        itemsIndexed(upNext, key = { index, _ -> keys[index] }) { index, track ->
            ReorderableItem(reorder, key = keys[index], enabled = !queue.shuffleOn) { dragging ->
                val editable = !queue.shuffleOn
                QueueTape(
                    track = track,
                    lifted = dragging,
                    modifier = (
                        if (editable) {
                            Modifier.longPressDraggableHandle(
                                onDragStarted = { dragStarted() },
                                onDragStopped = actions.queue.moveFinished,
                            )
                        } else {
                            Modifier
                        }
                        ).clickable(role = Role.Button) { actions.queue.playItem(index, track) },
                    leading = if (editable) {
                        {
                            Box(
                                Modifier
                                    .size(width = 40.dp, height = 48.dp)
                                    .draggableHandle(
                                        onDragStarted = { dragStarted() },
                                        onDragStopped = actions.queue.moveFinished,
                                    )
                                    .semantics { contentDescription = reorderLabel },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(CaseteIcons.Drag, contentDescription = null, tint = Color.White)
                            }
                        }
                    } else {
                        null
                    },
                    trailing = if (editable) {
                        {
                            CaseteIconButton(
                                icon = CaseteIcons.Close,
                                description = stringResource(R.string.player_remove_from_queue_cd),
                                onClick = { actions.queue.removeItem(index) },
                                tint = Color.White,
                                iconSize = 20.dp,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun ShelfLabel(text: String) {
    Text(
        text,
        style = CaseteTypography.titleMedium,
        color = CaseteColors.Cream,
        modifier = Modifier.padding(top = 6.dp).semantics { heading() },
    )
}

@Composable
private fun QueueTape(
    track: DeviceTrack,
    lifted: Boolean,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    TapeRow(
        color = tapeColor(track.id),
        cover = { TapeCover(track.uri, track.id, 40.dp) },
        lifted = lifted,
        modifier = modifier,
        leading = leading,
        trailing = trailing,
    ) {
        TapeLabel(track.title, track.artist) {
            Text(formatMs(track.durationMs.toInt()), style = LabelSmallText, maxLines = 1)
        }
    }
}
