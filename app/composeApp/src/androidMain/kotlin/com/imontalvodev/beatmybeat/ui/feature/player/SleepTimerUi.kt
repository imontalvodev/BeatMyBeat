package com.imontalvodev.beatmybeat.ui.feature.player

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import kotlinx.coroutines.delay

/** Tiempo restante del temporizador, recalculado cada segundo; `null` si no hay cuenta atrás. */
@Composable
internal fun rememberSleepTimerRemainingMs(timer: SleepTimer?): Long? {
    val atTime = timer as? SleepTimer.AtTime ?: return null
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(atTime) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    return atTime.remainingMs(now)
}
