package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.RepeatMode
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs

@Composable
internal fun PortadaPlayerTopBar(state: PlayerUiState, actions: PlayerActions, modifier: Modifier = Modifier) {
    val chip = MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaPlayerIconButton(
            icon = Icons.Filled.KeyboardArrowDown,
            description = stringResource(R.string.player_cd_close),
            onClick = actions.playback.collapse,
            container = chip,
        )
        Text(
            text = stringResource(R.string.player_playing_from_library),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        PortadaTimerButton(state, actions)
    }
}

/** La luna; con un temporizador activo se convierte en una píldora que dice cuánto queda. */
@Composable
private fun PortadaTimerButton(state: PlayerUiState, actions: PlayerActions) {
    val timer = state.sleepTimer.timer
    val remaining = rememberSleepTimerRemainingMs(timer)
    val status = when {
        timer == SleepTimer.EndOfTrack -> stringResource(R.string.portada_rep_timer_end_short)
        remaining != null -> SleepTimer.formatRemaining(remaining)
        else -> null
    }
    val spoken = when {
        timer == SleepTimer.EndOfTrack -> stringResource(R.string.sleep_timer_status_end_of_track)
        remaining != null -> stringResource(R.string.sleep_timer_status_remaining, status.orEmpty())
        else -> null
    }
    val title = stringResource(R.string.sleep_timer_title)
    val container = if (status != null) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
    }
    val content = if (status != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(
                enabled = state.sleepTimer.available,
                role = Role.Button,
                onClick = actions.sleepTimer.openSheet,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = title
                spoken?.let { stateDescription = it }
            }
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (status != null) Icons.Filled.Bedtime else Icons.Outlined.Bedtime,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(24.dp),
        )
        if (status != null) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
internal fun PortadaFavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    PortadaPlayerIconButton(
        icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        description = stringResource(
            if (isFavorite) R.string.player_action_favorite_remove else R.string.player_action_favorite_add,
        ),
        onClick = onToggle,
        size = 52.dp,
        iconSize = 28.dp,
        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
internal fun PortadaPlayerTransport(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    PortadaTransportRow(modifier.fillMaxWidth()) {
        PortadaPlayerIconButton(
            icon = Icons.AutoMirrored.Filled.Notes,
            description = stringResource(R.string.portada_rep_lyrics),
            onClick = actions.lyrics.open,
            size = 52.dp,
        )
        PortadaPlayerIconButton(
            icon = Icons.Filled.SkipPrevious,
            description = stringResource(R.string.player_prev_cd),
            onClick = actions.playback.previous,
            size = 56.dp,
            iconSize = 40.dp,
        )
        PortadaPlayButton(
            isPlaying = state.nowPlaying.isPlaying,
            onClick = actions.playback.togglePlay,
            size = 80.dp,
            iconSize = 44.dp,
            ripples = true,
        )
        PortadaPlayerIconButton(
            icon = Icons.Filled.SkipNext,
            description = stringResource(R.string.player_next_cd),
            onClick = actions.playback.next,
            size = 56.dp,
            iconSize = 40.dp,
        )
        PortadaPlayerIconButton(
            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
            description = stringResource(R.string.player_cd_queue),
            onClick = actions.queue.open,
            size = 52.dp,
            iconSize = 28.dp,
        )
    }
}

/** Aleatorio y repetición. Activos se marcan con un círculo relleno, no solo con color. */
@Composable
internal fun PortadaPlayerModes(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val repeat = state.nowPlaying.repeatMode
    PortadaTransportRow(modifier.fillMaxWidth()) {
        PortadaModeButton(
            selected = state.nowPlaying.shuffleOn,
            description = stringResource(R.string.player_cd_shuffle),
            stateText = stringResource(
                if (state.nowPlaying.shuffleOn) R.string.portada_rep_on else R.string.portada_rep_off,
            ),
            icon = Icons.Filled.Shuffle,
            onClick = actions.playback.toggleShuffle,
        )
        PortadaModeButton(
            selected = repeat != RepeatMode.OFF,
            description = stringResource(R.string.player_cd_repeat),
            stateText = stringResource(
                when (repeat) {
                    RepeatMode.OFF -> R.string.portada_rep_off
                    RepeatMode.ONE -> R.string.player_cd_repeat_one
                    else -> R.string.portada_rep_repeat_all
                },
            ),
            icon = if (repeat == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            onClick = actions.playback.cycleRepeat,
        )
    }
}

@Composable
private fun PortadaModeButton(
    selected: Boolean,
    description: String,
    stateText: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    PortadaPlayerIconButton(
        icon = icon,
        description = description,
        onClick = onClick,
        modifier = Modifier.semantics { stateDescription = stateText },
        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        container = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
    )
}
