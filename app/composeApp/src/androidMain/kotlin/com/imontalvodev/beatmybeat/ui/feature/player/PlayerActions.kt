package com.imontalvodev.beatmybeat.ui.feature.player

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack

/** Todo lo que el usuario puede pedir desde el dibujo. Lo construye [rememberPlayerController]. */
internal class PlayerActions(
    val library: LibraryActions,
    val selection: SelectionActions,
    val playlists: PlaylistActions,
    val playback: PlaybackActions,
    val lyrics: LyricsActions,
    val queue: QueueActions,
    val addToPlaylist: AddToPlaylistActions,
    val dialogs: LibraryDialogActions,
    val sleepTimer: SleepTimerActions,
)

internal class LibraryActions(
    val requestAudioPermission: () -> Unit,
    val openDownloader: () -> Unit,
    val setQuery: (String) -> Unit,
    val selectSection: (PlayerSection) -> Unit,
    val setSortOption: (SortOption) -> Unit,
    /** Toca una fila: reproduce desde la lista visible. */
    val playTrack: (DeviceTrack) -> Unit,
    /** Botones «Reproducir» (false) y «Aleatorio» (true) sobre la lista visible. */
    val playCollection: (shuffled: Boolean) -> Unit,
    val queueTrack: (DeviceTrack) -> Unit,
    val playNext: (DeviceTrack) -> Unit,
    val toggleFavorite: (DeviceTrack) -> Unit,
    val addToPlaylist: (DeviceTrack) -> Unit,
    val removeFromSelectedPlaylist: (DeviceTrack) -> Unit,
    /** Pide confirmación antes de borrar. */
    val deleteFromDevice: (DeviceTrack) -> Unit,
)

internal class SelectionActions(
    /** Pulsación larga en una canción. */
    val enter: (trackUri: String) -> Unit,
    val toggle: (trackUri: String) -> Unit,
    val selectAll: () -> Unit,
    val clear: () -> Unit,
    val queue: () -> Unit,
    val playNext: () -> Unit,
    val toggleFavorite: () -> Unit,
    val addToPlaylist: () -> Unit,
    val deleteFromDevice: () -> Unit,
    val removeFromPlaylist: () -> Unit,
)

internal class PlaylistActions(
    /** Abre el detalle de la playlist. */
    val open: (Long) -> Unit,
    val closeDetail: () -> Unit,
    /** Crea una playlist vacía y abre el diálogo para ponerle nombre. */
    val createEmpty: () -> Unit,
    val requestRename: (Long) -> Unit,
    val requestDelete: (Long) -> Unit,
    /** Elegir foto de la galería. */
    val changeCover: (Long) -> Unit,
    val removeCover: (Long) -> Unit,
    /** Abre el selector de foto (galería, portada de una canción o quitar). */
    val openPhotoPicker: (Long) -> Unit,
    val closePhotoPicker: () -> Unit,
    val useSongCover: (playlistId: Long, track: DeviceTrack) -> Unit,
    val move: (from: Int, to: Int) -> Unit,
)

internal class PlaybackActions(
    val expand: () -> Unit,
    val collapse: () -> Unit,
    val togglePlay: () -> Unit,
    val previous: () -> Unit,
    val next: () -> Unit,
    /** Arrastre de la barra (0..1): solo mueve la vista. */
    val seekPreview: (Float) -> Unit,
    /** Al soltar la barra: salta de verdad. */
    val seekCommit: (Float) -> Unit,
    val toggleShuffle: () -> Unit,
    val cycleRepeat: () -> Unit,
    val toggleFavorite: () -> Unit,
)

internal class LyricsActions(
    /** Tocar una línea sincronizada. */
    val seekTo: (positionMs: Long) -> Unit,
    /** Buscar de nuevo la letra de la canción actual. */
    val refresh: () -> Unit,
    val delete: () -> Unit,
    val open: () -> Unit,
    val close: () -> Unit,
    val setKaraokeMode: (Boolean) -> Unit,
    val setKaraokePitch: (Float) -> Unit,
    val setKaraokeSpeed: (Float) -> Unit,
    val resetKaraokeTuning: () -> Unit,
)

internal class QueueActions(
    val open: () -> Unit,
    val close: () -> Unit,
    val clear: () -> Unit,
    val playItem: (index: Int, track: DeviceTrack) -> Unit,
    val removeItem: (index: Int) -> Unit,
    /** Reordena mientras se arrastra; al soltar hay que llamar a [moveFinished]. */
    val moveItem: (from: Int, to: Int) -> Unit,
    val moveFinished: () -> Unit,
)

internal class AddToPlaylistActions(
    val close: () -> Unit,
    val setSearchQuery: (String) -> Unit,
    val toggleCreatingInline: () -> Unit,
    val setNewName: (String) -> Unit,
    val togglePlaylist: (Long) -> Unit,
    val confirm: () -> Unit,
)

internal class LibraryDialogActions(
    val confirmDeleteTracks: () -> Unit,
    val dismissDeleteTracks: () -> Unit,
    val addDuplicates: () -> Unit,
    val skipDuplicates: () -> Unit,
    /** Tocar fuera del diálogo de duplicados. */
    val dismissDuplicates: () -> Unit,
    val confirmDeletePlaylist: () -> Unit,
    val dismissDeletePlaylist: () -> Unit,
    val setRenameText: (String) -> Unit,
    val confirmRename: () -> Unit,
    val dismissRename: () -> Unit,
)

internal class SleepTimerActions(
    val openSheet: () -> Unit,
    val closeSheet: () -> Unit,
    val setMinutes: (Int) -> Unit,
    val setEndOfTrack: () -> Unit,
    val cancel: () -> Unit,
)

/**
 * Acciones de una biblioteca sin canciones: solo se puede pedir el permiso o ir a descargar, y el
 * resto de controles no llega a pintarse.
 */
internal fun emptyLibraryActions(
    requestAudioPermission: () -> Unit,
    openDownloader: () -> Unit,
): PlayerActions = PlayerActions(
    library = LibraryActions(
        requestAudioPermission = requestAudioPermission,
        openDownloader = openDownloader,
        setQuery = {},
        selectSection = {},
        setSortOption = {},
        playTrack = {},
        playCollection = {},
        queueTrack = {},
        playNext = {},
        toggleFavorite = {},
        addToPlaylist = {},
        removeFromSelectedPlaylist = {},
        deleteFromDevice = {},
    ),
    selection = SelectionActions(
        enter = {},
        toggle = {},
        selectAll = {},
        clear = {},
        queue = {},
        playNext = {},
        toggleFavorite = {},
        addToPlaylist = {},
        deleteFromDevice = {},
        removeFromPlaylist = {},
    ),
    playlists = PlaylistActions(
        open = {},
        closeDetail = {},
        createEmpty = {},
        requestRename = {},
        requestDelete = {},
        changeCover = {},
        removeCover = {},
        openPhotoPicker = {},
        closePhotoPicker = {},
        useSongCover = { _, _ -> },
        move = { _, _ -> },
    ),
    playback = PlaybackActions(
        expand = {},
        collapse = {},
        togglePlay = {},
        previous = {},
        next = {},
        seekPreview = {},
        seekCommit = {},
        toggleShuffle = {},
        cycleRepeat = {},
        toggleFavorite = {},
    ),
    lyrics = LyricsActions(
        seekTo = {},
        refresh = {},
        delete = {},
        open = {},
        close = {},
        setKaraokeMode = {},
        setKaraokePitch = {},
        setKaraokeSpeed = {},
        resetKaraokeTuning = {},
    ),
    queue = QueueActions(
        open = {},
        close = {},
        clear = {},
        playItem = { _, _ -> },
        removeItem = {},
        moveItem = { _, _ -> },
        moveFinished = {},
    ),
    addToPlaylist = AddToPlaylistActions(
        close = {},
        setSearchQuery = {},
        toggleCreatingInline = {},
        setNewName = {},
        togglePlaylist = {},
        confirm = {},
    ),
    dialogs = LibraryDialogActions(
        confirmDeleteTracks = {},
        dismissDeleteTracks = {},
        addDuplicates = {},
        skipDuplicates = {},
        dismissDuplicates = {},
        confirmDeletePlaylist = {},
        dismissDeletePlaylist = {},
        setRenameText = {},
        confirmRename = {},
        dismissRename = {},
    ),
    sleepTimer = SleepTimerActions(
        openSheet = {},
        closeSheet = {},
        setMinutes = {},
        setEndOfTrack = {},
        cancel = {},
    ),
)
