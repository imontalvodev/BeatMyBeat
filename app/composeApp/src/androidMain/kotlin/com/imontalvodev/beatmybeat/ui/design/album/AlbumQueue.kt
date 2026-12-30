package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
internal fun AlbumQueue(state: PlayerUiState, actions: PlayerActions) {
    AlbumFullScreen(onDismiss = actions.queue.close) { AlbumQueueContent(state, actions) }
}

@Composable
private fun AlbumQueueContent(state: PlayerUiState, actions: PlayerActions) {
    val queue = state.queue
    val canReorder = !queue.shuffleOn
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    // La misma canción puede estar dos veces: clave por uri y número de aparición.
    val keys = buildList {
        val seen = HashMap<String, Int>()
        queue.upNext.forEach { track ->
            val n = seen.getOrDefault(track.uri, 0)
            seen[track.uri] = n + 1
            add("${track.uri}#$n")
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
    val reorderLabel = stringResource(R.string.player_reorder_cd)

    Column(Modifier.fillMaxSize().background(AlbumColors.White).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.album_back), actions.queue.close)
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                AlbumSectionTitle(stringResource(R.string.player_queue_title))
                Text(
                    pluralStringResource(R.plurals.library_track_count, queue.totalCount, queue.totalCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlbumColors.Muted,
                )
            }
            if (queue.totalCount > 0) {
                TextButton(onClick = actions.queue.clear) {
                    Text(stringResource(R.string.player_clear_queue), color = AlbumColors.RedDeep)
                }
            }
        }

        if (queue.currentTrack == null && queue.upNext.isEmpty()) {
            AlbumMessage(stringResource(R.string.player_queue_empty_hint))
            return@Column
        }

        LazyColumn(state = listState, modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
            queue.currentTrack?.let { track ->
                item(key = "now-title") { QueueHeading(stringResource(R.string.player_now_playing)) }
                item(key = "now") { QueueRow(track, Modifier, highlighted = true, onClick = null) }
            }
            if (queue.upNext.isNotEmpty()) {
                item(key = "next-title") {
                    Column {
                        QueueHeading(stringResource(R.string.player_queue_up_next, queue.upNext.size))
                        if (queue.shuffleOn) {
                            Text(
                                stringResource(R.string.player_shuffle_suffix),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AlbumColors.Muted,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }
            itemsIndexed(queue.upNext, key = { index, _ -> keys[index] }) { index, track ->
                ReorderableItem(reorderState, key = keys[index], enabled = canReorder) { dragging ->
                    val rowModifier = Modifier
                        .shadow(if (dragging) 8.dp else 0.dp)
                        .semantics {
                            if (canReorder) {
                                customActions = listOfNotNull(
                                    if (index > 0) {
                                        CustomAccessibilityAction("$reorderLabel ↑") {
                                            actions.queue.moveItem(index, index - 1)
                                            actions.queue.moveFinished()
                                            true
                                        }
                                    } else {
                                        null
                                    },
                                    if (index < queue.upNext.lastIndex) {
                                        CustomAccessibilityAction("$reorderLabel ↓") {
                                            actions.queue.moveItem(index, index + 1)
                                            actions.queue.moveFinished()
                                            true
                                        }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    QueueRow(track, rowModifier, highlighted = false, onClick = { actions.queue.playItem(index, track) }) {
                        if (canReorder) {
                            AlbumIconButton(
                                Icons.Rounded.Close,
                                stringResource(R.string.player_remove_from_queue_cd),
                                onClick = { actions.queue.removeItem(index) },
                                tint = AlbumColors.Muted,
                            )
                            Box(
                                Modifier.size(48.dp).draggableHandle(
                                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                                    onDragStopped = { actions.queue.moveFinished() },
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.DragHandle, contentDescription = reorderLabel, tint = AlbumColors.Muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = AlbumColors.Ink,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun QueueRow(
    track: DeviceTrack,
    modifier: Modifier,
    highlighted: Boolean,
    onClick: (() -> Unit)?,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(if (highlighted) AlbumColors.Field else AlbumColors.White)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 68.dp)
            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArtwork(track, 160, Modifier.size(52.dp).clip(AlbumCorner))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlighted) AlbumColors.RedDeep else AlbumColors.Ink,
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
        trailing()
    }
}
