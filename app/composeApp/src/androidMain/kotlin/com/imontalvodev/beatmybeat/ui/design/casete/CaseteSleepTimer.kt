package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs

@Composable
internal fun CaseteSleepTimer(state: PlayerUiState, actions: PlayerActions) {
    val current = state.sleepTimer.timer
    val remaining = rememberSleepTimerRemainingMs(current)
    CaseteDialog(
        title = stringResource(R.string.sleep_timer_title),
        onDismiss = actions.sleepTimer.closeSheet,
        buttons = {
            if (current != null) {
                DialogKey(stringResource(R.string.sleep_timer_turn_off), actions.sleepTimer.cancel, KeyColor.Red)
            }
            DialogKey(stringResource(R.string.common_cancel), actions.sleepTimer.closeSheet)
        },
    ) {
        if (remaining != null) {
            Text(
                stringResource(R.string.sleep_timer_status_remaining, SleepTimer.formatRemaining(remaining)),
                style = CaseteTypography.titleLarge,
                color = CaseteColors.RedDeep,
            )
        }
        SleepTimer.PRESET_MINUTES.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { minutes ->
                    TimerKey(
                        label = pluralStringResource(R.plurals.sleep_timer_minutes, minutes, minutes),
                        onClick = { actions.sleepTimer.setMinutes(minutes) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        TimerKey(
            label = stringResource(R.string.sleep_timer_end_of_track),
            onClick = actions.sleepTimer.setEndOfTrack,
            latched = current == SleepTimer.EndOfTrack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TimerKey(label: String, onClick: () -> Unit, modifier: Modifier, latched: Boolean = false) {
    CaseteKey(
        label = label,
        onClick = onClick,
        selected = if (latched) true else null,
        height = 52.dp,
        travel = 4.dp,
        shadow = CaseteColors.Brown.copy(alpha = 0.45f),
        labelSize = 17.sp,
        modifier = modifier,
    )
}
