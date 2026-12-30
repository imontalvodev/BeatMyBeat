package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.rememberSleepTimerRemainingMs
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.isLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PortadaSleepTimer(state: PlayerUiState, actions: PlayerActions) {
    val scheme = MaterialTheme.colorScheme
    val timer = state.sleepTimer.timer
    ModalBottomSheet(
        onDismissRequest = actions.sleepTimer.closeSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RectangleShape,
        containerColor = lerp(scheme.background, scheme.surface, 0.5f),
        contentColor = scheme.onSurface,
        scrimColor = if (currentBeatMyBeatThemeProfile().isLight) {
            Color.Black.copy(alpha = 0.4f)
        } else {
            scheme.background.copy(alpha = 0.6f)
        },
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.sleep_timer_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.semantics { heading() },
            )
            PortadaTimerStatus(timer)
            Column(Modifier.padding(top = 8.dp).selectableGroup()) {
                SleepTimer.PRESET_MINUTES.forEach { minutes ->
                    PortadaTimerOption(
                        label = pluralStringResource(R.plurals.sleep_timer_minutes, minutes, minutes),
                        selected = false,
                        onClick = { actions.sleepTimer.setMinutes(minutes) },
                    )
                }
                PortadaTimerOption(
                    label = stringResource(R.string.sleep_timer_end_of_track),
                    selected = timer == SleepTimer.EndOfTrack,
                    onClick = actions.sleepTimer.setEndOfTrack,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = actions.sleepTimer.closeSheet, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.common_cancel), color = scheme.onSurface)
                }
                if (timer != null) {
                    TextButton(onClick = actions.sleepTimer.cancel, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.sleep_timer_turn_off))
                    }
                }
            }
        }
    }
}

@Composable
private fun PortadaTimerStatus(timer: SleepTimer?) {
    val remaining = rememberSleepTimerRemainingMs(timer)
    val text = when {
        timer == SleepTimer.EndOfTrack -> stringResource(R.string.sleep_timer_status_end_of_track)
        remaining != null -> stringResource(R.string.sleep_timer_status_remaining, SleepTimer.formatRemaining(remaining))
        else -> return
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun PortadaTimerOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
