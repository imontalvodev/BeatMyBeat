package com.imontalvodev.beatmybeat.ui.feature.player

import android.graphics.Bitmap
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import com.imontalvodev.beatmybeat.shared.lyrics.LrcLine
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack

/**
 * Todo lo que el dibujo de Biblioteca y del reproductor necesita saber. Lo produce
 * [rememberPlayerController]; los diseños solo lo leen.
 */
@Immutable
internal data class PlayerUiState(
    val library: LibraryState,
    val selection: SelectionState,
    val playlists: PlaylistsState,
    val nowPlaying: NowPlayingState,
    val lyrics: LyricsState,
    val queue: QueueState,
    val addToPlaylist: AddToPlaylistState,
    val dialogs: LibraryDialogsState,
    val sleepTimer: SleepTimerState,
    /**
     * Cambia varias veces por segundo, por eso va aparte en un [State]: leer `.value` solo en el
     * composable más pequeño que lo pinte, para no recomponer la biblioteca en cada tick.
     */
    val progress: State<PlaybackProgress>,
)

@Immutable
internal data class PlaybackProgress(
    val positionMs: Long,
    val durationMs: Long,
    /** Posición 0..1; mientras se arrastra la barra manda el dedo. */
    val fraction: Float,
    /** Posición a la que sincronizar la letra (respeta el arrastre en curso). */
    val lyricsPositionMs: Long,
)

@Immutable
internal data class LibraryState(
    val hasAudioPermission: Boolean,
    val syncing: Boolean,
    /** Todas las canciones del dispositivo. */
    val tracks: List<DeviceTrack>,
    val favoriteIds: Set<Long>,
    val query: String,
    val section: PlayerSection,
    val sortOption: SortOption,
    /** Lista visible según pestaña, búsqueda, orden y playlist elegida. */
    val visibleTracks: List<DeviceTrack>,
    val songsListState: LazyListState,
    val favoritesListState: LazyListState,
    val playlistListState: LazyListState,
) {
    /** Sin canciones: toca pintar permiso, esqueleto de carga o biblioteca vacía. */
    val isEmpty: Boolean get() = tracks.isEmpty()
}

@Immutable
internal data class SelectionState(
    val active: Boolean,
    val selectedUris: Set<String>,
    /** Seleccionadas, en el orden visible. */
    val selectedTracks: List<DeviceTrack>,
    val canRemoveFromPlaylist: Boolean,
)

@Immutable
internal data class PlaylistsState(
    val playlists: List<PlayerViewModel.PlaylistEntity>,
    val selectedPlaylistId: Long?,
    val detailOpen: Boolean,
    /** Selector de foto abierto, o null. */
    val photoPicker: PlaylistPhotoState?,
)

@Immutable
internal data class PlaylistPhotoState(
    val playlistId: Long,
    val playlistName: String,
    /** Foto actual, o null si usa la portada automática. */
    val coverPath: String?,
    val songCount: Int,
    /** Canciones de la lista con carátula propia (sin imágenes repetidas). */
    val songCovers: List<DeviceTrack>,
    val loadingCovers: Boolean,
)

@Immutable
internal data class NowPlayingState(
    val track: DeviceTrack?,
    val artwork: Bitmap?,
    val isPlaying: Boolean,
    val expanded: Boolean,
    val shuffleOn: Boolean,
    val repeatMode: RepeatMode,
    val isFavorite: Boolean,
)

@Immutable
internal data class LyricsState(
    val content: LyricsUiState,
    val canRefresh: Boolean,
    val canDelete: Boolean,
    val karaokeMode: Boolean,
    val karaokePitchSemitones: Float,
    val karaokeSpeed: Float,
    /** Líneas con marca de tiempo; vacía si la letra no está sincronizada (entonces no hay karaoke). */
    val syncedLines: List<LrcLine>,
    /** La fuente trae tiempos por palabra; si no, el resaltado avanza línea a línea. */
    val hasWordTimings: Boolean,
    /** Pantalla de letra abierta, para los diseños que la separan del reproductor. */
    val open: Boolean,
)

@Immutable
internal data class QueueState(
    val open: Boolean,
    val currentTrack: DeviceTrack?,
    val upNext: List<DeviceTrack>,
    val totalCount: Int,
    val shuffleOn: Boolean,
)

@Immutable
internal data class AddToPlaylistState(
    val open: Boolean,
    val tracks: List<DeviceTrack>,
    val selectedIds: Set<Long>,
    val newName: String,
    val searchQuery: String,
    val creatingInline: Boolean,
)

/** Pistas que ya estaban, agrupadas por playlist destino (playlistId → trackIds). */
@Immutable
internal data class DuplicateConfirmState(
    val tracksByPlaylist: Map<Long, List<Long>>,
)

@Immutable
internal data class LibraryDialogsState(
    /** Canciones pendientes de confirmar su borrado del dispositivo. */
    val deleteTracks: List<DeviceTrack>?,
    val duplicates: DuplicateConfirmState?,
    val deletePlaylistId: Long?,
    val renamePlaylistId: Long?,
    val renameText: String,
)

@Immutable
internal data class SleepTimerState(
    /** Temporizador activo; el tiempo restante se calcula con `rememberSleepTimerRemainingMs`. */
    val timer: SleepTimer?,
    val available: Boolean,
    val sheetOpen: Boolean,
)

/** Estado de una biblioteca sin canciones: solo cuentan el permiso y si se está escaneando. */
internal fun emptyLibraryState(
    hasAudioPermission: Boolean,
    syncing: Boolean,
    songsListState: LazyListState,
    favoritesListState: LazyListState,
    playlistListState: LazyListState,
    progress: State<PlaybackProgress>,
): PlayerUiState = PlayerUiState(
    library = LibraryState(
        hasAudioPermission = hasAudioPermission,
        syncing = syncing,
        tracks = emptyList(),
        favoriteIds = emptySet(),
        query = "",
        section = PlayerSection.Songs,
        sortOption = SortOption.NAME_ASC,
        visibleTracks = emptyList(),
        songsListState = songsListState,
        favoritesListState = favoritesListState,
        playlistListState = playlistListState,
    ),
    selection = SelectionState(false, emptySet(), emptyList(), false),
    playlists = PlaylistsState(emptyList(), null, false, null),
    nowPlaying = NowPlayingState(null, null, false, false, false, RepeatMode.OFF, false),
    lyrics = LyricsState(LyricsUiState.Idle, false, false, false, 0f, 1f, emptyList(), false, false),
    queue = QueueState(false, null, emptyList(), 0, false),
    addToPlaylist = AddToPlaylistState(false, emptyList(), emptySet(), "", "", false),
    dialogs = LibraryDialogsState(null, null, null, null, ""),
    sleepTimer = SleepTimerState(null, false, false),
    progress = progress,
)
