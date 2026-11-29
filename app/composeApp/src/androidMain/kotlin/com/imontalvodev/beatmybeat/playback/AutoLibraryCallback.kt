package com.imontalvodev.beatmybeat.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import java.util.concurrent.Callable
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException

/**
 * Callback de la `MediaLibrarySession`: expone el árbol de navegación a Android Auto y
 * resuelve qué reproducir cuando Auto elige un elemento.
 *
 * Los callbacks llegan en el hilo principal; todo acceso a la biblioteca (escaneo de MediaStore,
 * preferencias) se ejecuta en [executor] y se devuelve como `ListenableFuture`.
 *
 * Convención de ids:
 * - Elementos de navegación: ver [AutoMediaIds] (`track|<padre>|<idCanción>` para canciones).
 * - Elementos que entran al reproductor: `mediaId` = URI de la pista, igual que `parseQueue`
 *   de PlaybackService (la UI compara `PlaybackService.state.currentMediaId` con `track.uri`).
 */
@OptIn(UnstableApi::class)
class AutoLibraryCallback(
    private val repository: AutoLibraryRepository,
    private val executor: Executor,
) : MediaLibrarySession.Callback {

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ConnectionResult {
        // Se aceptan TODOS los controladores a propósito: Android Auto, el Asistente y el sistema
        // (notificación multimedia, Bluetooth) deben poder conectarse y no se pueden enumerar.
        // Lo único que se restringe es el shuffle de Media3: lo resuelve la UI con una cola
        // preordenada, y que un controlador externo lo activase rompería next/prev.
        val playerCommands = ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
            .remove(Player.COMMAND_SET_SHUFFLE_MODE)
            .build()
        return ConnectionResult.AcceptedResultBuilder(session)
            .setAvailablePlayerCommands(playerCommands)
            .build()
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        // La raíz no depende de la biblioteca: se responde sin escanear (no bloquea el hilo principal).
        val root = toBrowseItem(
            AutoNode(mediaId = AutoMediaIds.ROOT, title = AutoBrowseTree.ROOT_TITLE, isFolder = true),
        )
        return Futures.immediateFuture(LibraryResult.ofItem(root, params))
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        Futures.submit(
            Callable {
                val children = repository.tree().children(parentId)
                if (children == null) {
                    LibraryResult.ofError<ImmutableList<MediaItem>>(SessionError.ERROR_BAD_VALUE, params)
                } else {
                    val items = AutoBrowseTree.paginate(children, page, pageSize).map(::toBrowseItem)
                    LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
                }
            },
            executor,
        )

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        Futures.submit(
            Callable {
                val node = repository.tree().node(mediaId)
                if (node == null) {
                    LibraryResult.ofError<MediaItem>(SessionError.ERROR_BAD_VALUE)
                } else {
                    LibraryResult.ofItem(toBrowseItem(node), null)
                }
            },
            executor,
        )

    override fun onSetMediaItems(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaItemsWithStartPosition> =
        Futures.submit(
            Callable {
                val tree = repository.tree()
                val requested = mediaItems.toList()

                // Un único elemento del árbol (canción/lista): reproducir toda la lista padre
                // empezando en él. Con varios elementos se resuelve cada uno por separado.
                val single = requested.singleOrNull()?.let { item ->
                    val query = item.requestMetadata.searchQuery
                    if (query != null && item.mediaId == MediaItem.DEFAULT_MEDIA_ID) {
                        tree.search(query) // búsqueda por voz (playFromSearch)
                    } else {
                        tree.resolvePlayback(item.mediaId)
                    }
                }
                if (single != null) {
                    return@Callable MediaItemsWithStartPosition(
                        ImmutableList.copyOf(single.tracks.map(::toPlayerItem)),
                        single.startIndex,
                        C.TIME_UNSET,
                    )
                }
                val perItem = resolveEach(tree, requested)
                val resolved = perItem.flatten()
                if (resolved.isEmpty()) {
                    Logger.w(TAG, "onSetMediaItems: ningún elemento reconocido (${requested.size})")
                }
                // Expandir/descartar elementos desplaza los índices: se traduce el de inicio.
                val mappedStart = if (startIndex == C.INDEX_UNSET) {
                    C.INDEX_UNSET
                } else {
                    AutoBrowseTree.mapStartIndex(perItem.map { it.size }, startIndex)
                        .takeIf { it >= 0 } ?: if (resolved.isEmpty()) C.INDEX_UNSET else 0
                }
                MediaItemsWithStartPosition(
                    ImmutableList.copyOf(resolved),
                    mappedStart,
                    startPositionMs,
                )
            },
            executor,
        )

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> =
        Futures.submit(
            Callable { resolveEach(repository.tree(), mediaItems.toList()).flatten().toMutableList() },
            executor,
        )

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean,
    ): ListenableFuture<MediaItemsWithStartPosition> {
        val future = SettableFuture.create<MediaItemsWithStartPosition>()
        try {
            executor.execute {
                try {
                    val saved = repository.savedQueue()
                    if (saved != null && saved.tracks.isNotEmpty()) {
                        future.set(
                            MediaItemsWithStartPosition(
                                ImmutableList.copyOf(saved.tracks.map(::toPlayerItem)),
                                saved.startIndex.coerceIn(0, saved.tracks.lastIndex),
                                saved.positionMs,
                            ),
                        )
                        return@execute
                    }
                    val all = repository.tree().allSongs()
                    if (all.isEmpty()) {
                        // Media3 trata un futuro fallido como "nada que reanudar".
                        Logger.w(TAG, "onPlaybackResumption: biblioteca vacía, nada que reanudar")
                        future.setException(UnsupportedOperationException("Sin canciones para reanudar"))
                    } else {
                        future.set(
                            MediaItemsWithStartPosition(
                                ImmutableList.copyOf(all.map(::toPlayerItem)),
                                0,
                                0L,
                            ),
                        )
                    }
                } catch (t: Throwable) {
                    Logger.e(TAG, "onPlaybackResumption falló", t)
                    future.setException(t)
                }
            }
        } catch (e: RejectedExecutionException) {
            future.setException(e)
        }
        return future
    }

    /**
     * Convierte cada elemento a uno reproducible. Los ids del árbol se resuelven a su pista;
     * los que ya traen URI (o son ids de reproducción) se dejan tal cual.
     */
    private fun resolveEach(tree: AutoBrowseTree, items: List<MediaItem>): List<List<MediaItem>> =
        items.map { item ->
            val parsed = AutoMediaIds.parse(item.mediaId)
            when {
                parsed is AutoMediaId.Track ->
                    tree.node(item.mediaId)?.track?.let { listOf(toPlayerItem(it)) } ?: emptyList()
                parsed != null ->
                    tree.resolvePlayback(item.mediaId)?.tracks?.map(::toPlayerItem) ?: emptyList()
                item.localConfiguration != null -> listOf(item)
                else -> emptyList()
            }
        }

    /** Elemento para listas de navegación (sin URI: se resuelve al reproducir). */
    private fun toBrowseItem(node: AutoNode): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(node.title)
            .setIsBrowsable(node.isFolder)
            .setIsPlayable(!node.isFolder)
        if (node.isFolder) {
            metadata.setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
        } else {
            metadata.setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setArtist(node.subtitle)
                .setAlbumTitle(node.album)
            if (node.durationMs > 0L) metadata.setDurationMs(node.durationMs)
        }
        return MediaItem.Builder()
            .setMediaId(node.mediaId)
            .setMediaMetadata(metadata.build())
            .build()
    }

    companion object {
        private const val TAG = "AutoLibraryCallback"

        /** Elemento que entra al ExoPlayer: `mediaId` = URI, como `PlaybackService.parseQueue`. */
        fun toPlayerItem(track: DeviceTrack): MediaItem {
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            if (track.durationMs > 0L) metadata.setDurationMs(track.durationMs)
            return MediaItem.Builder()
                .setMediaId(track.uri)
                .setUri(Uri.parse(track.uri))
                .setMediaMetadata(metadata.build())
                .build()
        }
    }
}
