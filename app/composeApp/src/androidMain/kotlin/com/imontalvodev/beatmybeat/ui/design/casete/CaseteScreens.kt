package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.BarActions
import com.imontalvodev.beatmybeat.ui.design.BarUiState
import com.imontalvodev.beatmybeat.ui.design.DesignScreens
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.DesignThemeInput
import com.imontalvodev.beatmybeat.ui.design.SystemBarStyle
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState

/**
 * Diseño Casete: solo reparte cada parte del contrato a su archivo. No hace falta editarlo para
 * implementar pantallas.
 */
internal object CaseteScreens : DesignScreens {
    @Composable
    override fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        CaseteLibrary(state, actions, modifier)

    @Composable
    override fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
        CaseteAddToPlaylist(state, actions)

    @Composable
    override fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
        CaseteLibraryDialogs(state, actions)

    @Composable
    override fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
        CasetePlaylistPhotoPicker(state, actions)

    @Composable
    override fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        CaseteNowPlaying(state, actions, modifier)

    @Composable
    override fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        CaseteLyrics(state, actions, modifier)

    @Composable
    override fun Queue(state: PlayerUiState, actions: PlayerActions) = CaseteQueue(state, actions)

    @Composable
    override fun SleepTimer(state: PlayerUiState, actions: PlayerActions) =
        CaseteSleepTimer(state, actions)

    @Composable
    override fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
        CaseteDownload(state, actions, modifier)

    @Composable
    override fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) =
        CaseteSettings(state, actions, modifier)

    @Composable
    override fun BottomBar(state: BarUiState, actions: BarActions) = CaseteBottomBar(state, actions)

    @Composable
    override fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) =
        CaseteStatusBarBackground(route, playerImmersive, modifier)

    override fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
        caseteDrawsBehindStatusBar(route, playerImmersive)

    override fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
        caseteSystemBars(theme, route, playerImmersive)

    override fun theme(input: DesignThemeInput): DesignTheme = caseteTheme(input)
}
