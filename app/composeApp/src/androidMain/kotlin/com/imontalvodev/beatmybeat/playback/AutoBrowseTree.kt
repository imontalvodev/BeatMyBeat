package com.imontalvodev.beatmybeat.playback

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import java.util.Locale

/*
 * Lógica pura (sin dependencias de Android/Media3) del árbol de navegación para Android Auto.
 * La capa Media3 (AutoLibraryCallback) solo traduce estos nodos a MediaItem.
 */

/** Identificadores del árbol de navegación. */
object AutoMediaIds {
    const val ROOT = "root"
    const val SONGS = "songs"
    const val FAVORITES = "favorites"
    const val PLAYLISTS = "playlists"
    const val RECENT = "recent"

    private const val PLAYLIST_PREFIX = "playlist:"
    private const val TRACK_PREFIX = "track"
    private const val SEP = '|'

    fun playlist(playlistId: Long): String = "$PLAYLIST_PREFIX$playlistId"

    /**
     * `track|<parentId>|<songId>|<posición>`: identifica una canción dentro de la lista donde se
     * muestra. La posición (índice en la lista) distingue copias repetidas en una playlist.
     */
    fun track(parentId: String, songId: Long, index: Int): String =
        "$TRACK_PREFIX$SEP$parentId$SEP$songId$SEP$index"

    /** Decodifica un mediaId del árbol; `null` si no pertenece al árbol (p. ej. un id de reproducción). */
    fun parse(mediaId: String): AutoMediaId? {
        when (mediaId) {
            ROOT -> return AutoMediaId.Root
            SONGS, FAVORITES, PLAYLISTS, RECENT -> return AutoMediaId.Category(mediaId)
        }
        if (mediaId.startsWith(PLAYLIST_PREFIX)) {
            val id = mediaId.removePrefix(PLAYLIST_PREFIX).toLongOrNull() ?: return null
            return AutoMediaId.Playlist(id)
        }
        if (mediaId.startsWith("$TRACK_PREFIX$SEP")) {
            val parts = mediaId.split(SEP)
            if (parts.size != 4) return null
            val parent = parts[1]
            val songId = parts[2].toLongOrNull() ?: return null
            val index = parts[3].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            if (parent.isEmpty()) return null
            return AutoMediaId.Track(parentId = parent, songId = songId, index = index)
        }
        return null
    }
}

sealed interface AutoMediaId {
    data object Root : AutoMediaId
    data class Category(val id: String) : AutoMediaId
    data class Playlist(val playlistId: Long) : AutoMediaId
    data class Track(val parentId: String, val songId: Long, val index: Int) : AutoMediaId
}

/** Playlist leída de las preferencias (mismo formato que `PlayerViewModel.PlaylistEntity`). */
data class AutoPlaylist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
)

/** Textos localizados de las categorías (los resuelve la capa Android con `getString`). */
data class AutoLabels(
    val songs: String,
    val favorites: String,
    val playlists: String,
    val recent: String,
)

/** Nodo del árbol, independiente de Media3. */
data class AutoNode(
    val mediaId: String,
    val title: String,
    /** Artista (canciones) o texto auxiliar. */
    val subtitle: String? = null,
    val album: String? = null,
    val durationMs: Long = 0L,
    /** `true` = carpeta navegable; `false` = canción reproducible. */
    val isFolder: Boolean,
    /** Solo canciones: la pista subyacente. */
    val track: DeviceTrack? = null,
)

/** Cola que se debe reproducir al elegir un nodo desde Auto. */
data class AutoPlayback(
    val tracks: List<DeviceTrack>,
    val startIndex: Int,
)

/**
 * Árbol inmutable construido a partir de datos planos: biblioteca, favoritos y playlists.
 * Se reconstruye cuando cambian los datos (o caduca la caché del repositorio).
 */
class AutoBrowseTree(
    private val labels: AutoLabels,
    tracks: List<DeviceTrack>,
    favoriteIds: Set<Long>,
    private val playlists: List<AutoPlaylist>,
) {
    private val tracksById: Map<Long, DeviceTrack> = tracks.associateBy { it.id }

    private val songsSorted: List<DeviceTrack> =
        tracks.sortedBy { it.title.lowercase(Locale.ROOT) }

    private val favoriteTracks: List<DeviceTrack> =
        songsSorted.filter { it.id in favoriteIds }

    private val recentTracks: List<DeviceTrack> =
        tracks.filter { it.dateAddedMs > 0L }
            .sortedByDescending { it.dateAddedMs }
            .take(RECENT_LIMIT)

    private val playlistsById: Map<Long, AutoPlaylist> = playlists.associateBy { it.id }

    fun rootNode(): AutoNode = AutoNode(
        mediaId = AutoMediaIds.ROOT,
        title = ROOT_TITLE,
        isFolder = true,
    )

    /** Hijos de un nodo carpeta; `null` si el id no es una carpeta conocida. */
    fun children(parentId: String): List<AutoNode>? =
        when (val id = AutoMediaIds.parse(parentId)) {
            AutoMediaId.Root -> listOf(
                categoryNode(AutoMediaIds.SONGS),
                categoryNode(AutoMediaIds.FAVORITES),
                categoryNode(AutoMediaIds.PLAYLISTS),
                categoryNode(AutoMediaIds.RECENT),
            )
            is AutoMediaId.Category ->
                if (id.id == AutoMediaIds.PLAYLISTS) {
                    playlists.map { playlistNode(it) }
                } else {
                    tracksOf(parentId)?.mapIndexed { i, t -> trackNode(parentId, i, t) }
                }
            is AutoMediaId.Playlist ->
                if (playlistsById.containsKey(id.playlistId)) {
                    tracksOf(parentId)?.mapIndexed { i, t -> trackNode(parentId, i, t) }
                } else {
                    null
                }
            is AutoMediaId.Track, null -> null
        }

    /** Un único nodo por id (carpetas y canciones); `null` si no existe. */
    fun node(mediaId: String): AutoNode? =
        when (val id = AutoMediaIds.parse(mediaId)) {
            AutoMediaId.Root -> rootNode()
            is AutoMediaId.Category -> categoryNode(id.id)
            is AutoMediaId.Playlist -> playlistsById[id.playlistId]?.let { playlistNode(it) }
            is AutoMediaId.Track -> tracksById[id.songId]?.let { trackNode(id.parentId, id.index, it) }
            null -> null
        }

    /**
     * Pistas de una lista (categoría de canciones o playlist), en el orden que ve el usuario.
     * `null` si el id no es una lista de pistas (raíz, "Playlists", desconocido).
     */
    fun tracksOf(listId: String): List<DeviceTrack>? =
        when (val id = AutoMediaIds.parse(listId)) {
            is AutoMediaId.Category -> when (id.id) {
                AutoMediaIds.SONGS -> songsSorted
                AutoMediaIds.FAVORITES -> favoriteTracks
                AutoMediaIds.RECENT -> recentTracks
                else -> null
            }
            is AutoMediaId.Playlist ->
                playlistsById[id.playlistId]?.songIds?.mapNotNull { tracksById[it] }
            else -> null
        }

    /**
     * Qué reproducir al elegir [mediaId]:
     * - canción: toda su lista padre, empezando en esa canción;
     * - lista (categoría o playlist): sus pistas desde el principio.
     * `null` si no se reconoce o la lista queda vacía.
     */
    fun resolvePlayback(mediaId: String): AutoPlayback? {
        val id = AutoMediaIds.parse(mediaId) ?: return null
        return when (id) {
            is AutoMediaId.Track -> {
                val list = tracksOf(id.parentId)
                // Primero la posición exacta (copias repetidas); si la lista cambió, la primera aparición.
                val index = when {
                    list == null -> -1
                    list.getOrNull(id.index)?.id == id.songId -> id.index
                    else -> list.indexOfFirst { it.id == id.songId }
                }
                if (list != null && index >= 0) {
                    AutoPlayback(list, index)
                } else {
                    // La lista cambió (o el padre ya no existe): reproducir solo la canción pedida.
                    tracksById[id.songId]?.let { AutoPlayback(listOf(it), 0) }
                }
            }
            is AutoMediaId.Category, is AutoMediaId.Playlist ->
                tracksOf(mediaId)?.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
            AutoMediaId.Root -> songsSorted.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
        }
    }

    /**
     * Búsqueda por voz: pistas cuyo título, artista o álbum contienen [query] (sin distinguir
     * mayúsculas). Consulta vacía = toda la biblioteca. `null` si no hay coincidencias.
     */
    fun search(query: String): AutoPlayback? {
        val q = query.trim().lowercase(Locale.ROOT)
        val matches = if (q.isEmpty()) {
            songsSorted
        } else {
            songsSorted.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.artist.lowercase(Locale.ROOT).contains(q) ||
                    (it.album?.lowercase(Locale.ROOT)?.contains(q) ?: false)
            }
        }
        return matches.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
    }

    /** Todas las canciones ordenadas por título (cola de respaldo para reanudar). */
    fun allSongs(): List<DeviceTrack> = songsSorted

    private fun categoryNode(id: String): AutoNode = AutoNode(
        mediaId = id,
        title = when (id) {
            AutoMediaIds.SONGS -> labels.songs
            AutoMediaIds.FAVORITES -> labels.favorites
            AutoMediaIds.PLAYLISTS -> labels.playlists
            else -> labels.recent
        },
        isFolder = true,
    )

    private fun playlistNode(playlist: AutoPlaylist): AutoNode = AutoNode(
        mediaId = AutoMediaIds.playlist(playlist.id),
        title = playlist.name,
        isFolder = true,
    )

    private fun trackNode(parentId: String, index: Int, track: DeviceTrack): AutoNode = AutoNode(
        mediaId = AutoMediaIds.track(parentId, track.id, index),
        title = track.title,
        subtitle = track.artist,
        album = track.album,
        durationMs = track.durationMs,
        isFolder = false,
        track = track,
    )

    companion object {
        const val RECENT_LIMIT = 50

        /** Título interno de la raíz (no se muestra en Auto). */
        const val ROOT_TITLE = "BeatMyBeat"

        /**
         * Traduce el índice de inicio pedido sobre la lista de entrada al índice equivalente en la
         * lista de salida, cuando cada elemento de entrada produce [outputCounts] elementos
         * (0 = descartado, >1 = expandido). Si el elemento pedido se descartó, se usa el siguiente
         * que produzca salida. Devuelve -1 si no hay salida o [startIndex] es inválido.
         */
        fun mapStartIndex(outputCounts: List<Int>, startIndex: Int): Int {
            val total = outputCounts.sum()
            if (total == 0 || startIndex !in outputCounts.indices) return -1
            val offset = outputCounts.take(startIndex).sum()
            return offset.coerceAtMost(total - 1)
        }

        /**
         * Paginación de `onGetChildren`: [page] empieza en 0 y [pageSize] es > 0.
         * Fuera de rango devuelve lista vacía.
         */
        fun <T> paginate(items: List<T>, page: Int, pageSize: Int): List<T> {
            if (page < 0 || pageSize <= 0) return emptyList()
            val from = page.toLong() * pageSize
            if (from >= items.size) return emptyList()
            val to = minOf(from + pageSize, items.size.toLong())
            return items.subList(from.toInt(), to.toInt())
        }
    }
}
