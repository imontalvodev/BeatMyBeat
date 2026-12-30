package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.RepeatMode
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs

@Composable
internal fun CaseteNowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(CaseteColors.Brown)
            // Se dibuja sobre la biblioteca: los toques no deben pasar.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize()) {
            PlayerHeader(state, actions)
            if (landscape) {
                Row(Modifier.weight(1f).navigationBarsPadding()) {
                    Box(Modifier.weight(1f).fillMaxHeight().padding(8.dp), contentAlignment = Alignment.Center) {
                        PlayerCassette(state, Modifier.widthIn(max = 420.dp))
                    }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PlayerControls(state, actions)
                    }
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                    // El alto sobrante se reparte entre el casete y las teclas; si falta, se desplaza.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        PlayerCassette(state, Modifier.padding(horizontal = 8.dp).widthIn(max = 420.dp))
                        PlayerControls(state, actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHeader(state: PlayerUiState, actions: PlayerActions) {
    val favorite = state.nowPlaying.isFavorite
    YellowHeader {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = if (isShortScreen()) 0.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CaseteIconButton(
                icon = CaseteIcons.Down,
                description = stringResource(R.string.player_cd_close),
                onClick = actions.playback.collapse,
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.casete_side_a),
                    style = CaseteTypography.titleMedium,
                    color = CaseteColors.Brown,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    sleepStatus(state) ?: stringResource(R.string.player_playing_from_library),
                    style = CaseteTypography.bodySmall,
                    color = CaseteColors.Brown,
                    textAlign = TextAlign.Center,
                )
            }
            CaseteIconButton(
                icon = if (favorite) CaseteIcons.HeartFilled else CaseteIcons.Heart,
                description = stringResource(
                    if (favorite) R.string.player_action_favorite_remove else R.string.player_action_favorite_add,
                ),
                onClick = actions.playback.toggleFavorite,
                tint = CaseteColors.RedDeep,
            )
        }
    }
}

@Composable
private fun sleepStatus(state: PlayerUiState): String? {
    val timer = state.sleepTimer.timer
    val remaining = rememberSleepTimerRemainingMs(timer)
    return when {
        timer == SleepTimer.EndOfTrack -> stringResource(R.string.sleep_timer_status_end_of_track)
        remaining != null ->
            stringResource(R.string.sleep_timer_status_remaining, SleepTimer.formatRemaining(remaining))
        else -> null
    }
}

@Composable
private fun PlayerCassette(state: PlayerUiState, modifier: Modifier) {
    val playing = state.nowPlaying
    val track = playing.track
    Cassette(
        trackId = track?.id ?: 0L,
        title = track?.title ?: stringResource(R.string.player_no_song),
        artist = track?.artist.orEmpty(),
        artwork = playing.artwork,
        spinning = playing.isPlaying,
        progress = { state.progress.value.fraction },
        modifier = modifier,
    )
}

@Composable
private fun PlayerControls(state: PlayerUiState, actions: PlayerActions) {
    Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            PlayerTimes(state)
            SeekBar(state, actions)
            if (state.lyrics.karaokeMode) {
                KaraokeFaders(state.lyrics, actions.lyrics)
            }
        }
        TransportKeys(state, actions)
        ToolRow(state, actions)
    }
}

@Composable
private fun PlayerTimes(state: PlayerUiState) {
    val progress = state.progress.value
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            formatMs(progress.positionMs.toInt()),
            style = CaseteTypography.displayMedium.copy(fontFeatureSettings = "tnum"),
            color = CaseteColors.YellowLight,
            maxLines = 1,
        )
        Text(
            stringResource(
                R.string.casete_remaining,
                formatMs((progress.durationMs - progress.positionMs).coerceAtLeast(0L).toInt()),
            ),
            style = CaseteTypography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = CaseteColors.YellowLight,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

@Composable
private fun SeekBar(state: PlayerUiState, actions: PlayerActions) {
    val progress = state.progress.value
    CaseteFader(
        value = { state.progress.value.fraction },
        onChange = actions.playback.seekPreview,
        onFinish = actions.playback.seekCommit,
        description = stringResource(
            R.string.player_slider_a11y,
            formatMs(progress.positionMs.toInt()),
            formatMs(progress.durationMs.toInt()),
        ),
        filled = true,
    )
}

@Composable
private fun TransportKeys(state: PlayerUiState, actions: PlayerActions) {
    val playing = state.nowPlaying.isPlaying
    val repeat = state.nowPlaying.repeatMode
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val height = if (isShortScreen()) 64.dp else 92.dp
        CaseteKey(
            label = stringResource(R.string.player_prev_cd),
            icon = CaseteIcons.Previous,
            onClick = actions.playback.previous,
            height = height,
            modifier = Modifier.weight(1f),
        )
        CaseteKey(
            label = stringResource(if (playing) R.string.casete_key_pause else R.string.player_play),
            icon = if (playing) CaseteIcons.Pause else CaseteIcons.Play,
            onClick = actions.playback.togglePlay,
            color = KeyColor.Red,
            height = height,
            modifier = Modifier.weight(1.2f),
        )
        CaseteKey(
            label = stringResource(R.string.player_next_cd),
            icon = CaseteIcons.Next,
            onClick = actions.playback.next,
            height = height,
            modifier = Modifier.weight(1f),
        )
        CaseteKey(
            label = stringResource(
                when (repeat) {
                    RepeatMode.OFF -> R.string.casete_key_repeat
                    RepeatMode.LIST -> R.string.casete_key_repeat_all
                    RepeatMode.ONE -> R.string.casete_key_repeat_one
                },
            ),
            icon = CaseteIcons.Repeat,
            onClick = actions.playback.cycleRepeat,
            latched = repeat != RepeatMode.OFF,
            color = if (repeat != RepeatMode.OFF) KeyColor.Latched else KeyColor.Cream,
            description = stringResource(R.string.player_cd_repeat),
            state = stringResource(
                when (repeat) {
                    RepeatMode.OFF -> R.string.casete_repeat_off
                    RepeatMode.LIST -> R.string.casete_repeat_list
                    RepeatMode.ONE -> R.string.casete_repeat_song
                },
            ),
            height = height,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToolRow(state: PlayerUiState, actions: PlayerActions) {
    val sleepAvailable = state.sleepTimer.available
    val karaoke = state.lyrics.karaokeMode
    val shuffle = state.nowPlaying.shuffleOn
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        Tool(
            CaseteIcons.Shuffle,
            stringResource(R.string.player_cd_shuffle),
            actions.playback.toggleShuffle,
            checked = shuffle,
        )
        Tool(CaseteIcons.Lyrics, stringResource(R.string.casete_key_lyrics), actions.lyrics.open)
        Tool(
            CaseteIcons.Mic,
            stringResource(R.string.casete_key_karaoke),
            {
                if (karaoke) {
                    actions.lyrics.setKaraokeMode(false)
                } else {
                    // Sin letra sincronizada no hay karaoke: la pantalla de letra lo explica.
                    if (state.lyrics.syncedLines.isNotEmpty()) actions.lyrics.setKaraokeMode(true)
                    actions.lyrics.open()
                }
            },
            checked = karaoke,
        )
        Tool(
            CaseteIcons.Sleep,
            stringResource(R.string.casete_key_sleep),
            actions.sleepTimer.openSheet,
            enabled = sleepAvailable,
            active = state.sleepTimer.timer != null,
        )
        Tool(CaseteIcons.Queue, stringResource(R.string.casete_key_queue), actions.queue.open)
    }
}

/** Función secundaria: icono y rótulo; encendida lleva fondo, no solo color. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.Tool(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    checked: Boolean? = null,
    enabled: Boolean = true,
    active: Boolean = checked == true,
) {
    val on = stringResource(if (active) R.string.casete_selected_state else R.string.casete_repeat_off)
    val ink = if (active) CaseteColors.Brown else CaseteColors.Cream
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) CaseteColors.YellowLight else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (checked != null) stateDescription = on }
            .heightIn(min = 60.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        KeyLabel(label, ink, 13.sp)
    }
}
