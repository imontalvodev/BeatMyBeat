package com.imontalvodev.beatmybeat.ui.design.album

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
 * Diseño Album: solo reparte cada parte del contrato a su archivo. No hace falta editarlo para
 * implementar pantallas.
 */
internal object AlbumScreens : DesignScreens {
    @Composable
    override fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        AlbumLibrary(state, actions, modifier)

    @Composable
    override fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions) =
        AlbumAddToPlaylist(state, actions)

    @Composable
    override fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions) =
        AlbumLibraryDialogs(state, actions)

    @Composable
    override fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) =
        AlbumPlaylistPhotoPicker(state, actions)

    @Composable
    override fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        AlbumNowPlaying(state, actions, modifier)

    @Composable
    override fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) =
        AlbumLyrics(state, actions, modifier)

    @Composable
    override fun Queue(state: PlayerUiState, actions: PlayerActions) = AlbumQueue(state, actions)

    @Composable
    override fun SleepTimer(state: PlayerUiState, actions: PlayerActions) =
        AlbumSleepTimer(state, actions)

    @Composable
    override fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) =
        AlbumDownload(state, actions, modifier)

    @Composable
    override fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) =
        AlbumSettings(state, actions, modifier)

    @Composable
    override fun BottomBar(state: BarUiState, actions: BarActions) = AlbumBottomBar(state, actions)

    @Composable
    override fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) =
        AlbumStatusBarBackground(route, playerImmersive, modifier)

    override fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
        albumDrawsBehindStatusBar(route, playerImmersive)

    override fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
        albumSystemBars(theme, route, playerImmersive)

    override fun theme(input: DesignThemeInput): DesignTheme = albumTheme(input)
}
