package com.imontalvodev.beatmybeat.ui.design

import androidx.compose.runtime.Immutable
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState

@Immutable
internal data class BarUiState(
    /** Ruta de navegación actual: "analyze", "player", "profile" u otra secundaria. */
    val currentRoute: String?,
    /** Pestaña principal y reproductor sin abrir: toca mostrar la navegación. */
    val showNavigation: Boolean,
    /** Reproductor a pantalla completa. */
    val playerImmersive: Boolean,
    /** Descarga en curso, o null. */
    val activeDownload: ActiveDownloadUiState?,
    /** Última descarga vista: sirve para no vaciar la barra mientras se anima su salida. */
    val lastDownload: ActiveDownloadUiState?,
    val queuedDownloads: Int,
    /** Hay una canción cargada: toca ofrecer el mini reproductor. */
    val hasPlayback: Boolean,
)

internal class BarActions(
    /** Cambia de pestaña conservando el estado de las demás. */
    val navigate: (route: String) -> Unit,
    val cancelDownload: () -> Unit,
)

/** Rutas de las pestañas principales. */
internal object AppRoutes {
    const val DOWNLOAD = "analyze"
    const val LIBRARY = "player"
    const val SETTINGS = "profile"
    val TOP_LEVEL = setOf(LIBRARY, DOWNLOAD, SETTINGS)
}
