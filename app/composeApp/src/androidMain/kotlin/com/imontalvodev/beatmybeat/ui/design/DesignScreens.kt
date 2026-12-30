package com.imontalvodev.beatmybeat.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.album.AlbumScreens
import com.imontalvodev.beatmybeat.ui.design.casete.CaseteScreens
import com.imontalvodev.beatmybeat.ui.design.portada.PortadaScreens
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState

/**
 * Contrato de dibujo de un diseño. Los controladores (estado y lógica) viven por encima: cambiar de
 * diseño no reinicia la reproducción ni pierde la navegación.
 *
 * Ningún método de dibujo debe leer `state.progress.value` fuera del composable más pequeño que lo
 * use. Los diálogos y pantallas superpuestas solo se llaman cuando su estado está abierto, salvo
 * [LibraryDialogs], que se llama siempre que haya canciones.
 */
internal interface DesignScreens {
    // ── Biblioteca ──────────────────────────────────────────────────────
    /**
     * Canciones, favoritas, playlists, detalle de playlist, selección múltiple y los estados sin
     * canciones (`state.library.isEmpty`): permiso, carga e invitación a descargar.
     */
    @Composable
    fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)

    /** `state.addToPlaylist.open`. */
    @Composable
    fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions)

    /** Confirmar borrado, duplicados, borrar y renombrar playlist: según `state.dialogs`. */
    @Composable
    fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions)

    /** `state.playlists.photoPicker != null`. */
    @Composable
    fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions)

    // ── Reproductor ─────────────────────────────────────────────────────
    /** `state.nowPlaying.expanded`. Se dibuja encima de [Library] y debe absorber los toques. */
    @Composable
    fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)

    /** Letra y karaoke en pantalla aparte: `state.lyrics.open`. Encima de [NowPlaying]. */
    @Composable
    fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)

    /** `state.queue.open`. */
    @Composable
    fun Queue(state: PlayerUiState, actions: PlayerActions)

    /** `state.sleepTimer.sheetOpen`. */
    @Composable
    fun SleepTimer(state: PlayerUiState, actions: PlayerActions)

    // ── Descargar y Ajustes ─────────────────────────────────────────────
    /** Modos URL, canción y letras, descarga en curso y en cola, y confirmación. */
    @Composable
    fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier)

    @Composable
    fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier)

    // ── Marco de la app ─────────────────────────────────────────────────
    /** Navegación, mini reproductor y barra global de descarga. */
    @Composable
    fun BottomBar(state: BarUiState, actions: BarActions)

    /** Franja tras la barra de estado; se dibuja encima del contenido. */
    @Composable
    fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier)

    /** Si es true, el contenido llega hasta arriba y el diseño gestiona el margen superior. */
    fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean

    fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle

    fun theme(input: DesignThemeInput): DesignTheme
}

internal fun screensFor(design: AppDesign): DesignScreens = when (design) {
    AppDesign.Portada -> PortadaScreens
    AppDesign.Casete -> CaseteScreens
    AppDesign.Album -> AlbumScreens
}

internal val LocalDesignScreens = staticCompositionLocalOf<DesignScreens> { PortadaScreens }
