package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.NowPlayingState
import com.imontalvodev.beatmybeat.ui.feature.player.PlaybackProgress
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.RepeatMode
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs

/** Barra de avance: arrastrar mueve la vista y al soltar salta. */
@Composable
internal fun AlbumSeekBar(progress: State<PlaybackProgress>, actions: PlayerActions) {
    val times by remember(progress) {
        derivedStateOf {
            val p = progress.value
            (p.fraction.coerceIn(0f, 1f) * p.durationMs).toLong() / 1000 to p.durationMs
        }
    }
    val position = formatMs((times.first * 1000).toInt())
    val duration = formatMs(times.second.toInt())
    val description = stringResource(R.string.album_seek)
    val state = stringResource(R.string.player_slider_a11y, position, duration)
    val playback by rememberUpdatedState(actions.playback)

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .semantics {
                    contentDescription = description
                    stateDescription = state
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.value.fraction, 0f..1f)
                    setProgress { target ->
                        playback.seekCommit(target.coerceIn(0f, 1f))
                        true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val target = (offset.x / size.width).coerceIn(0f, 1f)
                        playback.seekPreview(target)
                        playback.seekCommit(target)
                    }
                }
                .pointerInput(Unit) {
                    var last = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = { playback.seekCommit(last) },
                        onDragCancel = { playback.seekCommit(last) },
                    ) { change, _ ->
                        change.consume()
                        last = (change.position.x / size.width).coerceIn(0f, 1f)
                        playback.seekPreview(last)
                    }
                }
                .drawBehind {
                    val fraction = progress.value.fraction.coerceIn(0f, 1f)
                    val track = 8.dp.toPx()
                    val top = (size.height - track) / 2
                    val radius = CornerRadius(track / 2)
                    drawRoundRect(AlbumColors.Ink.copy(alpha = 0.2f), Offset(0f, top), Size(size.width, track), radius)
                    drawRoundRect(AlbumColors.Ink, Offset(0f, top), Size(size.width * fraction, track), radius)
                    drawCircle(AlbumColors.Red, 11.dp.toPx(), Offset(size.width * fraction, size.height / 2))
                },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(position, duration).forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = AlbumColors.MutedOnTint,
                )
            }
        }
    }
}

@Composable
internal fun AlbumTransport(state: NowPlayingState, actions: PlayerActions, compact: Boolean) {
    val side = if (compact) 48.dp else 52.dp
    val skip = if (compact) 52.dp else 60.dp
    val play = if (compact) 72.dp else 80.dp
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (compact) 8.dp else 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumToggle(Icons.Rounded.Shuffle, stringResource(R.string.player_cd_shuffle), state.shuffleOn, side, actions.playback.toggleShuffle)
        AlbumIconButton(
            Icons.Rounded.SkipPrevious,
            stringResource(R.string.player_prev_cd),
            actions.playback.previous,
            size = skip,
            iconSize = 40.dp,
        )
        AlbumIconButton(
            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            stringResource(R.string.player_cd_play_pause),
            actions.playback.togglePlay,
            size = play,
            iconSize = 46.dp,
            container = AlbumColors.Ink,
            tint = AlbumColors.White,
        )
        AlbumIconButton(
            Icons.Rounded.SkipNext,
            stringResource(R.string.player_next_cd),
            actions.playback.next,
            size = skip,
            iconSize = 40.dp,
        )
        AlbumToggle(
            if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            stringResource(
                if (state.repeatMode == RepeatMode.ONE) R.string.player_cd_repeat_one else R.string.player_cd_repeat,
            ),
            state.repeatMode != RepeatMode.OFF,
            side,
            actions.playback.cycleRepeat,
        )
    }
}

/** Activo: en rojo y con un punto debajo, para no depender solo del color. */
@Composable
private fun AlbumToggle(
    icon: ImageVector,
    description: String,
    on: Boolean,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        AlbumIconButton(
            icon,
            description,
            onClick,
            size = size,
            tint = if (on) AlbumColors.RedDeep else AlbumColors.Ink,
            modifier = Modifier.semantics { selected = on },
        )
        if (on) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(5.dp)
                    .background(AlbumColors.RedDeep, CircleShape),
            )
        }
    }
}

@Composable
internal fun AlbumPlayerShortcuts(state: PlayerUiState, actions: PlayerActions) {
    val timer = state.sleepTimer.timer
    val remaining = rememberSleepTimerRemainingMs(timer)
    val sleepLabel = when {
        remaining != null -> SleepTimer.formatRemaining(remaining)
        timer == SleepTimer.EndOfTrack -> stringResource(R.string.sleep_timer_end_of_track)
        else -> stringResource(R.string.album_sleep)
    }
    // Con letra grande en pantallas estrechas, cuatro en fila parten las palabras.
    val perRow = if (LocalConfiguration.current.screenWidthDp < 4 * 64 * LocalDensity.current.fontScale) 2 else 4
    val shortcuts: List<@Composable (Modifier) -> Unit> = listOf(
        { AlbumShortcut(Icons.AutoMirrored.Rounded.Subject, stringResource(R.string.album_lyrics), actions.lyrics.open, it) },
        {
            AlbumShortcut(Icons.Rounded.Mic, stringResource(R.string.album_karaoke), {
                if (state.lyrics.syncedLines.isNotEmpty()) actions.lyrics.setKaraokeMode(true)
                actions.lyrics.open()
            }, it)
        },
        {
            AlbumShortcut(
                if (timer != null) Icons.Rounded.Bedtime else Icons.Outlined.Bedtime,
                sleepLabel,
                actions.sleepTimer.openSheet,
                it,
                description = stringResource(R.string.sleep_timer_title),
                tint = if (timer != null) AlbumColors.RedDeep else AlbumColors.Ink,
                enabled = state.sleepTimer.available,
            )
        },
        { AlbumShortcut(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.album_queue), actions.queue.open, it) },
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        shortcuts.chunked(perRow).forEach { row ->
            Row(verticalAlignment = Alignment.Top) { row.forEach { it(Modifier.weight(1f)) } }
        }
    }
}

@Composable
private fun AlbumShortcut(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    description: String? = null,
    tint: androidx.compose.ui.graphics.Color = AlbumColors.Ink,
    enabled: Boolean = true,
) {
    Column(
        modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (description != null) contentDescription = description }
            .heightIn(min = 60.dp)
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
