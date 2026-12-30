package com.imontalvodev.beatmybeat.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.feature.analyze.ClasicoDownload
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.player.ClasicoAddToPlaylist
import com.imontalvodev.beatmybeat.ui.feature.player.ClasicoLibrary
import com.imontalvodev.beatmybeat.ui.feature.player.ClasicoLibraryDialogs
import com.imontalvodev.beatmybeat.ui.feature.player.ClasicoNowPlaying
import com.imontalvodev.beatmybeat.ui.feature.player.ClasicoQueue
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SleepTimerDialog
import com.imontalvodev.beatmybeat.ui.feature.profile.ClasicoSettings
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState
import com.imontalvodev.beatmybeat.ui.theme.Typography
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.isLight

/** El diseño de siempre. Los demás delegan en él mientras no tengan pantalla propia. */
internal object ClasicoScreens : DesignScreens {
    @Composable
    override fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        ClasicoLibrary(state, actions, modifier)

    @Composable
    override fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
        ClasicoAddToPlaylist(state, actions)

    @Composable
    override fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
        ClasicoLibraryDialogs(state, actions)

    /** El diseño clásico no ofrece este selector: su menú abre directamente la galería. */
    @Composable
    override fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) = Unit

    @Composable
    override fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        ClasicoNowPlaying(state, actions, modifier)

    /** En el clásico la letra va dentro del reproductor, así que no hay pantalla aparte. */
    @Composable
    override fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        ClasicoNowPlaying(state, actions, modifier)

    @Composable
    override fun Queue(state: PlayerUiState, actions: PlayerActions) = ClasicoQueue(state, actions)

    @Composable
    override fun SleepTimer(state: PlayerUiState, actions: PlayerActions) {
        SleepTimerDialog(
            current = state.sleepTimer.timer,
            onSelectMinutes = actions.sleepTimer.setMinutes,
            onSelectEndOfTrack = actions.sleepTimer.setEndOfTrack,
            onCancelTimer = actions.sleepTimer.cancel,
            onDismiss = actions.sleepTimer.closeSheet,
        )
    }

    @Composable
    override fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
        ClasicoDownload(state, actions, modifier)

    @Composable
    override fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) =
        ClasicoSettings(state, actions, modifier)

    @Composable
    override fun BottomBar(state: BarUiState, actions: BarActions) = ClasicoBottomBar(state, actions)

    /**
     * Franja con el tope del degradado de las pantallas (el Scaffold pinta ahí el color del extremo
     * opuesto y se vería un corte).
     */
    @Composable
    override fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) {
        Box(modifier = modifier.background(currentBeatMyBeatThemeProfile().backgroundTop))
    }

    override fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean = false

    override fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
        SystemBarStyle(theme.profile.isLight, theme.profile.isLight)

    override fun theme(input: DesignThemeInput): DesignTheme = DesignTheme(input.userProfile, Typography)
}
