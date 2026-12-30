package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
internal fun PortadaKaraokeControls(
    state: PlayerUiState,
    actions: PlayerActions,
    stacked: Boolean,
    modifier: Modifier,
) {
    val pitch = state.lyrics.karaokePitchSemitones.roundToInt()
    val speed = state.lyrics.karaokeSpeed
    val pitchText = KaraokeTuning.semitoneLabel(pitch.toFloat())
    val speedText = String.format(LocalConfiguration.current.locales[0], "%.2f×", speed)
    // Se redondea al paso para que la suma de decimales no derive (1,0999999…).
    fun step(direction: Int) = ((speed / SPEED_STEP).roundToInt() + direction) * SPEED_STEP

    val pitchStepper = @Composable { itemModifier: Modifier ->
        PortadaStepper(
            label = stringResource(R.string.player_karaoke_pitch_label),
            value = pitchText,
            spoken = stringResource(R.string.player_karaoke_pitch_a11y, pitchText),
            lessDescription = stringResource(R.string.portada_rep_pitch_down),
            moreDescription = stringResource(R.string.portada_rep_pitch_up),
            canLess = pitch > KaraokeTuning.MIN_SEMITONES,
            canMore = pitch < KaraokeTuning.MAX_SEMITONES,
            onLess = { actions.lyrics.setKaraokePitch((pitch - 1).toFloat()) },
            onMore = { actions.lyrics.setKaraokePitch((pitch + 1).toFloat()) },
            modifier = itemModifier,
        )
    }
    val speedStepper = @Composable { itemModifier: Modifier ->
        PortadaStepper(
            label = stringResource(R.string.player_karaoke_speed_label),
            value = speedText,
            spoken = stringResource(R.string.player_karaoke_speed_a11y, speedText),
            lessDescription = stringResource(R.string.portada_rep_speed_down),
            moreDescription = stringResource(R.string.portada_rep_speed_up),
            canLess = speed > PlaybackService.MIN_PLAYBACK_SPEED + 0.001f,
            canMore = speed < PlaybackService.MAX_PLAYBACK_SPEED - 0.001f,
            onLess = { actions.lyrics.setKaraokeSpeed(step(-1)) },
            onMore = { actions.lyrics.setKaraokeSpeed(step(1)) },
            modifier = itemModifier,
        )
    }
    if (stacked) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            pitchStepper(Modifier)
            speedStepper(Modifier)
        }
    } else {
        Row(modifier) {
            pitchStepper(Modifier.weight(1f))
            speedStepper(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PortadaStepper(
    label: String,
    value: String,
    spoken: String,
    lessDescription: String,
    moreDescription: String,
    canLess: Boolean,
    canMore: Boolean,
    onLess: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            PortadaPlayerIconButton(
                icon = Icons.Filled.Remove,
                description = lessDescription,
                onClick = onLess,
                enabled = canLess,
                tint = if (canLess) ink else ink.copy(alpha = 0.38f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .widthIn(min = 58.dp)
                    .padding(horizontal = 2.dp)
                    .semantics {
                        contentDescription = spoken
                        liveRegion = LiveRegionMode.Polite
                    },
            )
            PortadaPlayerIconButton(
                icon = Icons.Filled.Add,
                description = moreDescription,
                onClick = onMore,
                enabled = canMore,
                tint = if (canMore) ink else ink.copy(alpha = 0.38f),
            )
        }
    }
}
