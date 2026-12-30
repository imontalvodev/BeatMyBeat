package com.imontalvodev.beatmybeat.ui.design.portada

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
 * Diseño Portada: solo reparte cada parte del contrato a su archivo. No hace falta editarlo para
 * implementar pantallas.
 */
internal object PortadaScreens : DesignScreens {
    @Composable
    override fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        PortadaLibrary(state, actions, modifier)

    @Composable
    override fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
        PortadaAddToPlaylist(state, actions)

    @Composable
    override fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
        PortadaLibraryDialogs(state, actions)

    @Composable
    override fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
        PortadaPlaylistPhotoPicker(state, actions)

    @Composable
    override fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        PortadaNowPlaying(state, actions, modifier)

    @Composable
    override fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        PortadaLyrics(state, actions, modifier)

    @Composable
    override fun Queue(state: PlayerUiState, actions: PlayerActions) = PortadaQueue(state, actions)

    @Composable
    override fun SleepTimer(state: PlayerUiState, actions: PlayerActions) =
        PortadaSleepTimer(state, actions)

    @Composable
    override fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
        PortadaDownload(state, actions, modifier)

    @Composable
    override fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) =
        PortadaSettings(state, actions, modifier)

    @Composable
    override fun BottomBar(state: BarUiState, actions: BarActions) = PortadaBottomBar(state, actions)

    @Composable
    override fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) =
        PortadaStatusBarBackground(route, playerImmersive, modifier)

    override fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
        portadaDrawsBehindStatusBar(route, playerImmersive)

    override fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
        portadaSystemBars(theme, route, playerImmersive)

    override fun theme(input: DesignThemeInput): DesignTheme = portadaTheme(input)
}
