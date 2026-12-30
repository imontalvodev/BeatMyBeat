package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs

@Composable
internal fun AlbumSleepTimer(state: PlayerUiState, actions: PlayerActions) {
    val timer = state.sleepTimer.timer
    val remaining = rememberSleepTimerRemainingMs(timer)
    AlbumSheet(onDismiss = actions.sleepTimer.closeSheet, title = stringResource(R.string.sleep_timer_title)) {
        if (remaining != null) {
            Text(
                stringResource(R.string.sleep_timer_status_remaining, SleepTimer.formatRemaining(remaining)),
                style = MaterialTheme.typography.titleSmall,
                color = AlbumColors.RedDeep,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        SleepTimer.PRESET_MINUTES.forEach { minutes ->
            AlbumOptionRow(
                pluralStringResource(R.plurals.sleep_timer_minutes, minutes, minutes),
                selected = false,
                onClick = { actions.sleepTimer.setMinutes(minutes) },
            )
        }
        AlbumOptionRow(
            stringResource(R.string.sleep_timer_end_of_track),
            selected = timer == SleepTimer.EndOfTrack,
            onClick = actions.sleepTimer.setEndOfTrack,
        )
        if (timer != null) {
            AlbumOptionRow(
                stringResource(R.string.sleep_timer_turn_off),
                icon = Icons.Rounded.Close,
                tint = AlbumColors.RedDeep,
                onClick = actions.sleepTimer.cancel,
            )
        }
        AlbumOptionRow(stringResource(R.string.common_cancel), onClick = actions.sleepTimer.closeSheet)
    }
}
