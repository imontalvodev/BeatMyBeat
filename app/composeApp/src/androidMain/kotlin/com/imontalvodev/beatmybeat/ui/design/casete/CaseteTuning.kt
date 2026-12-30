package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.service.PlaybackService
import com.imontalvodev.beatmybeat.ui.feature.player.KaraokeTuning
import com.imontalvodev.beatmybeat.ui.feature.player.LyricsActions
import com.imontalvodev.beatmybeat.ui.feature.player.LyricsState
import kotlin.math.roundToInt

private const val SPEED_STEPS_PER_UNIT = 20f

/** Mandos de tono (-6 a +6) y velocidad del karaoke. */
@Composable
internal fun KaraokeFaders(lyrics: LyricsState, actions: LyricsActions, modifier: Modifier = Modifier) {
    val pitchRange = KaraokeTuning.MAX_SEMITONES - KaraokeTuning.MIN_SEMITONES
    val speedRange = PlaybackService.MAX_PLAYBACK_SPEED - PlaybackService.MIN_PLAYBACK_SPEED
    val pitch = KaraokeTuning.semitoneLabel(lyrics.karaokePitchSemitones)
    val speed = String.format(LocalConfiguration.current.locales[0], "%.2f×", lyrics.karaokeSpeed)
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Tuner(
                name = stringResource(R.string.player_karaoke_pitch_label),
                value = pitch,
                description = stringResource(R.string.player_karaoke_pitch_a11y, pitch),
                share = (lyrics.karaokePitchSemitones - KaraokeTuning.MIN_SEMITONES) / pitchRange,
                onShare = {
                    actions.setKaraokePitch((KaraokeTuning.MIN_SEMITONES + it * pitchRange).roundToInt().toFloat())
                },
                modifier = Modifier.weight(1f),
            )
            Tuner(
                name = stringResource(R.string.player_karaoke_speed_label),
                value = speed,
                description = stringResource(R.string.player_karaoke_speed_a11y, speed),
                share = (lyrics.karaokeSpeed - PlaybackService.MIN_PLAYBACK_SPEED) / speedRange,
                onShare = {
                    val raw = PlaybackService.MIN_PLAYBACK_SPEED + it * speedRange
                    actions.setKaraokeSpeed((raw * SPEED_STEPS_PER_UNIT).roundToInt() / SPEED_STEPS_PER_UNIT)
                },
                modifier = Modifier.weight(1f),
            )
        }
        if (!KaraokeTuning.isNeutral(lyrics.karaokePitchSemitones, lyrics.karaokeSpeed)) {
            TextButton(
                onClick = actions.resetKaraokeTuning,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(R.string.player_karaoke_tuning_reset),
                    style = CaseteTypography.titleMedium,
                    color = CaseteColors.YellowLight,
                )
            }
        }
    }
}

@Composable
private fun Tuner(
    name: String,
    value: String,
    description: String,
    share: Float,
    onShare: (Float) -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = CaseteTypography.titleMedium, color = CaseteColors.Cream, maxLines = 1)
            Text(value, style = CaseteTypography.titleMedium, color = CaseteColors.YellowLight, maxLines = 1)
        }
        CaseteFader(value = { share }, onChange = onShare, onFinish = {}, description = description)
    }
}
