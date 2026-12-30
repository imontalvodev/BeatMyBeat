package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import com.imontalvodev.beatmybeat.ui.feature.player.toDisplayArtist
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

/** Fila de canción. Solo se tiñe cuando está seleccionada. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PortadaBibSongRow(
    track: DeviceTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    endPadding: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val title = track.title.toTitleCaseSimple()
    val cramped = portadaBibIsCramped()
    val largeText = LocalDensity.current.fontScale >= 1.3f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) scheme.primary.copy(alpha = 0.18f) else scheme.primary.copy(alpha = 0f))
            .heightIn(min = 62.dp)
            .padding(end = endPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .semantics { if (selectionMode) selected = isSelected }
                .padding(start = 20.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.size(50.dp)) {
                PortadaBibCover(track.uri, 50.dp, Modifier.fillMaxSize())
                if (selectionMode) PortadaBibSelectionMark(isSelected)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) scheme.primary else scheme.onSurface,
                    maxLines = if (largeText) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist.toDisplayArtist(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isFavorite) {
                val favorite = stringResource(R.string.portada_bib_is_favorite)
                Icon(
                    PortadaBibIcons.HeartFilled,
                    contentDescription = favorite,
                    tint = scheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (isCurrent) {
                PortadaBibPlayingBars(isPlaying)
            } else if (track.durationMs > 0 && !cramped) {
                Text(
                    formatMs(track.durationMs.toInt()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        if (selectionMode) {
            Box(Modifier.size(width = 20.dp, height = 48.dp))
        } else {
            PortadaBibIconButton(
                icon = PortadaBibIcons.More,
                description = stringResource(R.string.portada_bib_song_options, title),
                onClick = onMore,
                iconSize = 20.dp,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun PortadaBibSelectionMark(isSelected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(R.string.player_track_selected_cd)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.scrim.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(if (isSelected) scheme.primary else scheme.background, PortadaBibPill)
                .border(2.dp, scheme.primary, PortadaBibPill),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    PortadaBibIcons.Check,
                    contentDescription = description,
                    tint = portadaBibOnAccent(),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Tres barras en lugar de la duración: se mueven al sonar y quedan quietas en pausa. */
@Composable
private fun PortadaBibPlayingBars(isPlaying: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.player_now_playing)
    val animate = isPlaying && !rememberReducedMotionSetting()
    val phase: State<Float>? = if (animate) {
        rememberInfiniteTransition(label = "portada_bars").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
            label = "portada_bars_phase",
        )
    } else {
        null
    }
    Box(
        Modifier
            .size(18.dp)
            .semantics { contentDescription = description }
            .drawBehind {
                val t = phase?.value ?: if (isPlaying) 0.5f else 0f
                val heights = listOf(0.4f + 0.5f * t, 1f - 0.6f * t, 0.55f + 0.3f * t)
                val bar = size.width / 5f
                heights.forEachIndexed { i, h ->
                    drawRect(
                        accent,
                        topLeft = Offset(bar * i * 2, size.height * (1f - h)),
                        size = Size(bar, size.height * h),
                    )
                }
            },
    )
}

/** Menú de una canción. */
@Composable
internal fun PortadaBibSongMenu(
    track: DeviceTrack,
    isFavorite: Boolean,
    canRemoveFromPlaylist: Boolean,
    actions: PlayerActions,
    onDismiss: () -> Unit,
) {
    PortadaBibSheet(onDismiss) {
        PortadaBibSheetTitle(track.title.toTitleCaseSimple())
        fun run(action: (DeviceTrack) -> Unit) {
            onDismiss()
            action(track)
        }
        PortadaBibSheetRow(
            PortadaBibIcons.PlayNext,
            stringResource(R.string.player_action_play_next),
            { run(actions.library.playNext) },
        )
        PortadaBibSheetRow(
            PortadaBibIcons.Queue,
            stringResource(R.string.player_action_queue),
            { run(actions.library.queueTrack) },
        )
        PortadaBibSheetRow(
            if (isFavorite) PortadaBibIcons.HeartFilled else PortadaBibIcons.Heart,
            stringResource(
                if (isFavorite) R.string.player_action_favorite_remove
                else R.string.player_action_favorite_add,
            ),
            { run(actions.library.toggleFavorite) },
        )
        PortadaBibSheetRow(
            PortadaBibIcons.AddToList,
            stringResource(R.string.player_action_playlist),
            { run(actions.library.addToPlaylist) },
        )
        if (canRemoveFromPlaylist) {
            PortadaBibSheetRow(
                PortadaBibIcons.RemoveFromList,
                stringResource(R.string.player_action_remove_playlist),
                { run(actions.library.removeFromSelectedPlaylist) },
            )
        }
        PortadaBibSheetRow(
            PortadaBibIcons.Trash,
            stringResource(R.string.player_action_delete),
            { run(actions.library.deleteFromDevice) },
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

/** Cabecera fija mientras se seleccionan canciones. */
@Composable
internal fun PortadaBibSelectionBar(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    val count = state.selection.selectedTracks.size
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaBibIconButton(
            PortadaBibIcons.Close,
            stringResource(R.string.common_cancel),
            actions.selection.clear,
        )
        Text(
            pluralStringResource(R.plurals.portada_bib_selected, count, count),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        TextButton(
            onClick = actions.selection.selectAll,
            enabled = count < state.library.visibleTracks.size,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.portada_bib_select_all), style = MaterialTheme.typography.labelLarge)
        }
        PortadaBibIconButton(
            PortadaBibIcons.More,
            stringResource(R.string.player_selection_actions_cd),
            { menuOpen = true },
        )
    }
    if (menuOpen) {
        PortadaBibSheet({ menuOpen = false }) {
            PortadaBibSheetTitle(pluralStringResource(R.plurals.portada_bib_selected, count, count))
            fun run(action: () -> Unit) {
                menuOpen = false
                action()
            }
            val selection = actions.selection
            PortadaBibSheetRow(
                PortadaBibIcons.Queue,
                stringResource(R.string.player_bulk_action_queue),
                { run(selection.queue) },
            )
            PortadaBibSheetRow(
                PortadaBibIcons.PlayNext,
                stringResource(R.string.player_bulk_action_play_next),
                { run(selection.playNext) },
            )
            PortadaBibSheetRow(
                PortadaBibIcons.Heart,
                stringResource(R.string.player_bulk_action_favorite),
                { run(selection.toggleFavorite) },
            )
            PortadaBibSheetRow(
                PortadaBibIcons.AddToList,
                stringResource(R.string.player_bulk_action_playlist),
                { run(selection.addToPlaylist) },
            )
            if (state.selection.canRemoveFromPlaylist) {
                PortadaBibSheetRow(
                    PortadaBibIcons.RemoveFromList,
                    stringResource(R.string.player_bulk_action_remove_playlist),
                    { run(selection.removeFromPlaylist) },
                )
            }
            PortadaBibSheetRow(
                PortadaBibIcons.Trash,
                stringResource(R.string.player_bulk_action_delete),
                { run(selection.deleteFromDevice) },
                tint = scheme.error,
            )
        }
    }
}
