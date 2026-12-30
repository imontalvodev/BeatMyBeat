package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.service.PlaybackService
import com.imontalvodev.beatmybeat.ui.feature.player.KaraokeTuning
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import kotlin.math.roundToInt

private const val SPEED_STEP = 0.05f

@Composable
internal fun AlbumLyricsPanel(state: PlayerUiState, actions: PlayerActions, karaoke: Boolean) {
    val lyrics = state.lyrics
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
        if (karaoke) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                val semitones = lyrics.karaokePitchSemitones.roundToInt()
                AlbumStepper(
                    label = stringResource(R.string.player_karaoke_pitch_label),
                    value = KaraokeTuning.semitoneLabel(lyrics.karaokePitchSemitones),
                    canLower = semitones > KaraokeTuning.MIN_SEMITONES,
                    canRaise = semitones < KaraokeTuning.MAX_SEMITONES,
                    onLower = { actions.lyrics.setKaraokePitch(semitones - 1f) },
                    onRaise = { actions.lyrics.setKaraokePitch(semitones + 1f) },
                    modifier = Modifier.weight(1f),
                )
                val speed = lyrics.karaokeSpeed
                // Se redondea al paso para que sumar y restar no acumule decimales.
                fun stepped(delta: Int) = ((speed / SPEED_STEP).roundToInt() + delta) * SPEED_STEP
                AlbumStepper(
                    label = stringResource(R.string.player_karaoke_speed_label),
                    value = "%.2f×".format(speed),
                    canLower = speed > PlaybackService.MIN_PLAYBACK_SPEED + 0.001f,
                    canRaise = speed < PlaybackService.MAX_PLAYBACK_SPEED - 0.001f,
                    onLower = { actions.lyrics.setKaraokeSpeed(stepped(-1)) },
                    onRaise = { actions.lyrics.setKaraokeSpeed(stepped(1)) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (!KaraokeTuning.isNeutral(lyrics.karaokePitchSemitones, lyrics.karaokeSpeed)) {
                TextButton(
                    onClick = actions.lyrics.resetKaraokeTuning,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(stringResource(R.string.player_karaoke_tuning_reset), color = AlbumColors.RedDeep)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { AlbumSeekBar(state.progress, actions) }
            AlbumIconButton(
                if (state.nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(R.string.player_cd_play_pause),
                actions.playback.togglePlay,
                size = 52.dp,
                iconSize = 30.dp,
                container = AlbumColors.Ink,
                tint = AlbumColors.White,
            )
        }
    }
}

@Composable
private fun AlbumStepper(
    label: String,
    value: String,
    canLower: Boolean,
    canRaise: Boolean,
    onLower: () -> Unit,
    onRaise: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Muted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            AlbumIconButton(Icons.Rounded.Remove, stringResource(R.string.album_decrease, label), onLower, enabled = canLower)
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                color = AlbumColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 48.dp),
                maxLines = 1,
            )
            AlbumIconButton(Icons.Rounded.Add, stringResource(R.string.album_increase, label), onRaise, enabled = canRaise)
        }
    }
}
