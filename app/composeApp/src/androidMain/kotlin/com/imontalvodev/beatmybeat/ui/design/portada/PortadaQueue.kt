package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Cola de reproducción. Solo se reordena y se quita sin aleatorio, donde se ve el orden real. */
@Composable
internal fun PortadaQueue(state: PlayerUiState, actions: PlayerActions) {
    BackHandler(onBack = actions.queue.close)
    val queue = state.queue
    val upNext = queue.upNext
    val canEdit = !queue.shuffleOn
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    // La misma canción puede estar dos veces: la clave añade el número de aparición.
    val keys = remember(upNext.map { it.uri }) {
        val seen = HashMap<String, Int>()
        upNext.map { track ->
            val n = seen.getOrDefault(track.uri, 0)
            seen[track.uri] = n + 1
            "${track.uri}#$n"
        }
    }
    val currentKeys by rememberUpdatedState(keys)
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = currentKeys.indexOf(from.key)
        val toIndex = currentKeys.indexOf(to.key)
        if (fromIndex >= 0 && toIndex >= 0) {
            actions.queue.moveItem(fromIndex, toIndex)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .portadaBlockTouches()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortadaPlayerIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = stringResource(R.string.portada_rep_back),
                onClick = actions.queue.close,
            )
            Text(
                text = pluralStringResource(R.plurals.library_track_count, queue.totalCount, queue.totalCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            if (upNext.isNotEmpty()) {
                TextButton(onClick = actions.queue.clear, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.player_clear_queue), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.player_queue_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
                )
            }
            queue.currentTrack?.let { current ->
                item(key = "now_label") { PortadaQueueHeader(stringResource(R.string.player_now_playing)) }
                item(key = "now") { PortadaQueueCurrentRow(current, state.nowPlaying.isPlaying) }
            }
            if (upNext.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.player_queue_empty_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 32.dp),
                    )
                }
            } else {
                item(key = "next_label") {
                    PortadaQueueHeader(
                        text = stringResource(R.string.player_queue_up_next, upNext.size),
                        detail = if (queue.shuffleOn) stringResource(R.string.portada_rep_queue_shuffled) else null,
                    )
                }
            }
            itemsIndexed(upNext, key = { index, _ -> keys[index] }) { index, track ->
                ReorderableItem(state = reorderState, key = keys[index], enabled = canEdit) { dragging ->
                    val dragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
                    val move = { to: Int ->
                        actions.queue.moveItem(index, to)
                        actions.queue.moveFinished()
                    }
                    PortadaQueueRow(
                        track = track,
                        dragging = dragging,
                        onClick = { actions.queue.playItem(index, track) },
                        onRemove = if (canEdit) ({ actions.queue.removeItem(index) }) else null,
                        onMoveUp = if (canEdit && index > 0) ({ move(index - 1) }) else null,
                        onMoveDown = if (canEdit && index < upNext.lastIndex) ({ move(index + 1) }) else null,
                        handleModifier = if (canEdit) {
                            Modifier.draggableHandle(
                                onDragStarted = { dragStarted() },
                                onDragStopped = actions.queue.moveFinished,
                            )
                        } else {
                            null
                        },
                        modifier = if (canEdit) {
                            Modifier.longPressDraggableHandle(
                                onDragStarted = { dragStarted() },
                                onDragStopped = actions.queue.moveFinished,
                            )
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PortadaQueueHeader(text: String, detail: String? = null) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
