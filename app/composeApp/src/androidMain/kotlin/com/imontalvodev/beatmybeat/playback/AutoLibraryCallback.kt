package com.imontalvodev.beatmybeat.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.imontalvodev.beatmybeat.MainActivity
import com.imontalvodev.beatmybeat.R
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
 * Carátulas: los elementos de navegación llevan `artworkUri` (proveedor [AutoArtworkProvider] o
 * iconos `android.resource://`); el coche las descarga él mismo. Los elementos del reproductor
 * también, para pantalla de reproducción, bloqueo y controles del sistema.
 *
 * Convención de ids:
 * - Elementos de navegación: ver [AutoMediaIds] (`track|<padre>|<idCanción>` para canciones).
 * - Elementos que entran al reproductor: `mediaId` = URI de la pista, igual que `parseQueue`
 *   de PlaybackService (la UI compara `PlaybackService.state.currentMediaId` con `track.uri`).
 */
@OptIn(UnstableApi::class)
class AutoLibraryCallback(
    context: Context,
    private val repository: AutoLibraryRepository,
    private val executor: Executor,
) : MediaLibrarySession.Callback {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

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
        val sessionCommands = ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
            .add(CYCLE_REPEAT_COMMAND)
            .build()
        // El proveedor de carátulas no está exportado: el coche (u otro controlador) solo puede
        // bajar las imágenes con este permiso por URI, que se concede una vez por paquete.
        AutoArtworkProvider.grantTo(appContext, controller.packageName)
        return ConnectionResult.AcceptedResultBuilder(session)
            .setAvailablePlayerCommands(playerCommands)
            .setAvailableSessionCommands(sessionCommands)
            .build()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        if (customCommand.customAction == ACTION_CYCLE_REPEAT_COMMAND) {
            cycleRepeatMode(session.player)
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
        return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        // La raíz no depende de la biblioteca: se responde sin escanear (no bloquea el hilo principal).
        params?.extras?.getInt(MediaConstants.EXTRAS_KEY_MEDIA_ART_SIZE_PIXELS, 0)
            ?.let(AutoArtworkProvider::setHostArtSize)
        val root = toBrowseItem(
            AutoNode(
                mediaId = AutoMediaIds.ROOT,
                title = AutoBrowseTree.ROOT_TITLE,
                isFolder = true,
                kind = AutoNodeKind.ROOT,
            ),
        )
        // Estilos por defecto para todo el árbol: carpetas en cuadrícula y canciones en lista.
        // Cada carpeta puede sobrescribirlos con los extras de su propio elemento.
        val extras = Bundle().apply {
            putBoolean(CONTENT_STYLE_SUPPORTED, true)
            putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, styleValue(AutoListStyle.GRID))
            putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, styleValue(AutoListStyle.LIST))
        }
        return Futures.immediateFuture(
            LibraryResult.ofItem(root, LibraryParams.Builder().setExtras(extras).build()),
        )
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
                // Sin permiso la biblioteca sale vacía: se pide al usuario que lo conceda en el móvil.
                if (parentId != AutoMediaIds.ROOT && !repository.hasAudioPermission()) {
                    return@Callable permissionError<ImmutableList<MediaItem>>()
                }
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

    override fun onSearch(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> =
        Futures.submit(
            Callable {
                // Siempre hay que avisar (aunque sean 0): el navegador legado espera ese aviso para pedir los resultados.
                val count = runCatching {
                    if (repository.hasAudioPermission()) repository.tree().searchGroups(query).flatten().size else 0
                }.onFailure { Logger.e(TAG, "onSearch falló", it) }.getOrDefault(0)
                // notifySearchResultChanged debe llamarse desde el hilo de la aplicación.
                mainHandler.post { session.notifySearchResultChanged(browser, query, count, params) }
                LibraryResult.ofVoid()
            },
            executor,
        )

    override fun onGetSearchResult(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        Futures.submit(
            Callable {
                if (!repository.hasAudioPermission()) {
                    return@Callable permissionError<ImmutableList<MediaItem>>()
                }
                val nodes = repository.tree().searchGroups(query).flatten()
                val items = AutoBrowseTree.paginate(nodes, page, pageSize).map(::toBrowseItem)
                LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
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
                        ImmutableList.copyOf(single.tracks.map(::playerItem)),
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
                                ImmutableList.copyOf(saved.tracks.map(::playerItem)),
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
                                ImmutableList.copyOf(all.map(::playerItem)),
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
                    tree.node(item.mediaId)?.track?.let { listOf(playerItem(it)) } ?: emptyList()
                parsed != null ->
                    tree.resolvePlayback(item.mediaId)?.tracks?.map(::playerItem) ?: emptyList()
                item.localConfiguration != null -> listOf(item)
                else -> emptyList()
            }
        }

    private fun playerItem(track: DeviceTrack): MediaItem = toPlayerItem(appContext, track)

    /** Error con mensaje y botón "abrir en el móvil" que Auto muestra en lugar de la lista vacía. */
    private fun <T : Any> permissionError(): LibraryResult<T> {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            PERMISSION_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val extras = Bundle().apply {
            putString(
                MediaConstants.EXTRAS_KEY_ERROR_RESOLUTION_ACTION_LABEL_COMPAT,
                appContext.getString(R.string.auto_permission_action),
            )
            putParcelable(MediaConstants.EXTRAS_KEY_ERROR_RESOLUTION_ACTION_INTENT_COMPAT, pendingIntent)
        }
        // Auto solo muestra el error (mensaje + botón) si llega como "autenticación caducada".
        val error = SessionError(
            SessionError.ERROR_SESSION_AUTHENTICATION_EXPIRED,
            appContext.getString(R.string.auto_permission_message),
            extras,
        )
        return LibraryResult.ofError<T>(error, LibraryParams.Builder().setExtras(extras).build())
    }

    /** Elemento para listas de navegación (sin URI: se resuelve al reproducir). */
    private fun toBrowseItem(node: AutoNode): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(node.title)
            .setIsBrowsable(node.isFolder)
            .setIsPlayable(!node.isFolder)
        if (node.isFolder) {
            metadata.setMediaType(
                when (node.kind) {
                    AutoNodeKind.PLAYLIST -> MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
                    AutoNodeKind.ALBUM -> MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS
                    AutoNodeKind.ARTIST -> MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS
                    else -> MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
                },
            )
            // Auto muestra el artista como segunda línea (álbumes).
            node.subtitle?.let { metadata.setArtist(it) }
        } else {
            metadata.setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setArtist(node.subtitle)
                .setAlbumTitle(node.album)
            if (node.durationMs > 0L) metadata.setDurationMs(node.durationMs)
        }
        node.art?.let { art -> artworkUri(art)?.let(metadata::setArtworkUri) }
        val extras = Bundle()
        node.groupTitle?.let { extras.putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, it) }
        node.childBrowsableStyle?.let {
            extras.putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, styleValue(it))
        }
        node.childPlayableStyle?.let {
            extras.putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, styleValue(it))
        }
        if (!extras.isEmpty) metadata.setExtras(extras)
        return MediaItem.Builder()
            .setMediaId(node.mediaId)
            .setMediaMetadata(metadata.build())
            .build()
    }

    private fun artworkUri(art: AutoArt): Uri? = when (art) {
        is AutoArt.Icon -> iconUri(appContext, art.icon)
        else -> AutoArtworkIds.pathOf(art)?.let { AutoArtworkProvider.uriFor(appContext, it) }
    }

    companion object {
        private const val TAG = "AutoLibraryCallback"
        private const val PERMISSION_REQUEST_CODE = 1001

        /** Tamaño de las carátulas del reproductor (pantalla de reproducción / bloqueo). */
        const val PLAYER_ART_PX = 512

        /** Clave documentada de Auto: sin ella ignora los estilos de contenido de la raíz. */
        private const val CONTENT_STYLE_SUPPORTED = "android.media.browse.CONTENT_STYLE_SUPPORTED"

        /** Botón "repetir" de la pantalla de reproducción (comando propio de la sesión). */
        const val ACTION_CYCLE_REPEAT_COMMAND = "com.imontalvodev.beatmybeat.session.CYCLE_REPEAT"
        val CYCLE_REPEAT_COMMAND = SessionCommand(ACTION_CYCLE_REPEAT_COMMAND, Bundle.EMPTY)

        /** Mismo ciclo que la acción de la notificación: apagado -> todas -> una -> apagado. */
        fun nextRepeatMode(current: Int): Int = when (current) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }

        fun cycleRepeatMode(player: Player) {
            player.repeatMode = nextRepeatMode(player.repeatMode)
        }

        private fun styleValue(style: AutoListStyle): Int = when (style) {
            AutoListStyle.LIST -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            AutoListStyle.GRID -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM
            AutoListStyle.CATEGORY_LIST -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM
            AutoListStyle.CATEGORY_GRID -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_GRID_ITEM
        }

        /**
         * `android.resource://<paquete>/drawable/<nombre>`. Se parte del id `R.drawable` (no de un
         * literal) para que R8 no elimine los iconos por "no usados".
         */
        private fun iconUri(context: Context, icon: AutoIcon): Uri {
            val resId = when (icon) {
                AutoIcon.RECENT -> R.drawable.ic_auto_recent
                AutoIcon.FAVORITES -> R.drawable.ic_auto_favorites
                AutoIcon.PLAYLISTS -> R.drawable.ic_auto_playlists
                AutoIcon.LIBRARY -> R.drawable.ic_auto_library
                AutoIcon.SONGS -> R.drawable.ic_auto_songs
                AutoIcon.ALBUMS -> R.drawable.ic_auto_albums
                AutoIcon.ARTISTS -> R.drawable.ic_auto_artists
                AutoIcon.SHUFFLE -> R.drawable.ic_auto_shuffle
            }
            return Uri.Builder()
                .scheme("android.resource")
                .authority(context.packageName)
                .appendPath("drawable")
                .appendPath(context.resources.getResourceEntryName(resId))
                .build()
        }

        /**
         * Elemento que entra al ExoPlayer: `mediaId` = URI, como `PlaybackService.parseQueue`.
         * Lleva `artworkUri` (proveedor de carátulas) para que la sesión la cargue con su propio
         * BitmapLoader y se vea en Auto, el bloqueo y los controles del sistema.
         */
        fun toPlayerItem(context: Context, track: DeviceTrack): MediaItem {
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setArtworkUri(playerArtworkUri(context, track.uri))
            if (track.durationMs > 0L) metadata.setDurationMs(track.durationMs)
            return MediaItem.Builder()
                .setMediaId(track.uri)
                .setUri(Uri.parse(track.uri))
                .setMediaMetadata(metadata.build())
                .build()
        }

        /** Carátula de una pista a partir de su URI de reproducción (única clave que tiene `parseQueue`). */
        fun playerArtworkUri(context: Context, trackUri: String): Uri =
            AutoArtworkProvider.uriFor(context, AutoArtworkIds.trackPath(trackUri), PLAYER_ART_PX)
    }
}
