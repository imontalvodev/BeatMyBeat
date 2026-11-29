package com.imontalvodev.beatmybeat.playback

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import kotlin.random.Random

/*
 * Lógica pura (sin dependencias de Android/Media3) del árbol de navegación para Android Auto.
 * La capa Media3 (AutoLibraryCallback) solo traduce estos nodos a MediaItem.
 */

/** Identificadores del árbol de navegación. */
object AutoMediaIds {
    const val ROOT = "root"

    // Pestañas de la raíz (Auto muestra como máximo 4).
    const val RECENT = "recent"
    const val FAVORITES = "favorites"
    const val PLAYLISTS = "playlists"
    const val LIBRARY = "library"

    // Categorías dentro de "Biblioteca" (SONGS ya existía como pestaña: se conserva el id).
    const val SONGS = "songs"
    const val ALBUMS = "albums"
    const val ARTISTS = "artists"

    /** Listas de pistas que admiten reproducción (y "Aleatorio"). */
    private val PLAYABLE_CATEGORIES = setOf(SONGS, FAVORITES, RECENT)
    private val CATEGORIES = PLAYABLE_CATEGORIES + setOf(PLAYLISTS, LIBRARY, ALBUMS, ARTISTS)

    private const val PLAYLIST_PREFIX = "playlist:"
    private const val ALBUM_PREFIX = "album:"
    private const val ARTIST_PREFIX = "artist:"
    private const val TRACK_PREFIX = "track"
    private const val SHUFFLE_PREFIX = "shuffle"
    private const val SEP = '|'

    /** Padre "virtual" de las canciones de resultados de búsqueda: no es una lista, solo se reproduce la elegida. */
    const val SEARCH_PARENT = "search"

    fun playlist(playlistId: Long): String = "$PLAYLIST_PREFIX$playlistId"

    fun album(key: String): String = "$ALBUM_PREFIX$key"

    fun artist(key: String): String = "$ARTIST_PREFIX$key"

    /** `shuffle|<idLista>`: elemento reproducible "Aleatorio" de una lista de pistas. */
    fun shuffle(parentId: String): String = "$SHUFFLE_PREFIX$SEP$parentId"

    /**
     * `track|<parentId>|<songId>|<posición>`: identifica una canción dentro de la lista donde se
     * muestra. La posición (índice en la lista) distingue copias repetidas en una playlist.
     */
    fun track(parentId: String, songId: Long, index: Int): String =
        "$TRACK_PREFIX$SEP$parentId$SEP$songId$SEP$index"

    /** Decodifica un mediaId del árbol; `null` si no pertenece al árbol (p. ej. un id de reproducción). */
    fun parse(mediaId: String): AutoMediaId? {
        if (mediaId == ROOT) return AutoMediaId.Root
        if (mediaId in CATEGORIES) return AutoMediaId.Category(mediaId)
        if (mediaId.startsWith(PLAYLIST_PREFIX)) {
            val id = mediaId.removePrefix(PLAYLIST_PREFIX).toLongOrNull() ?: return null
            return AutoMediaId.Playlist(id)
        }
        if (mediaId.startsWith(ALBUM_PREFIX)) {
            val key = mediaId.removePrefix(ALBUM_PREFIX)
            return if (isValidKey(key)) AutoMediaId.Album(key) else null
        }
        if (mediaId.startsWith(ARTIST_PREFIX)) {
            val key = mediaId.removePrefix(ARTIST_PREFIX)
            return if (isValidKey(key)) AutoMediaId.Artist(key) else null
        }
        if (mediaId.startsWith("$SHUFFLE_PREFIX$SEP")) {
            val parts = mediaId.split(SEP)
            if (parts.size != 2 || parts[1].isEmpty()) return null
            return AutoMediaId.Shuffle(parentId = parts[1])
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

    /** Las claves son hash hexadecimales: nunca contienen el separador ni caracteres raros. */
    private fun isValidKey(key: String): Boolean =
        key.isNotEmpty() && key.length <= 64 && key.all { it.isLetterOrDigit() }
}

sealed interface AutoMediaId {
    data object Root : AutoMediaId
    data class Category(val id: String) : AutoMediaId
    data class Playlist(val playlistId: Long) : AutoMediaId
    data class Album(val key: String) : AutoMediaId
    data class Artist(val key: String) : AutoMediaId
    data class Shuffle(val parentId: String) : AutoMediaId
    data class Track(val parentId: String, val songId: Long, val index: Int) : AutoMediaId
}

/** Playlist leída de las preferencias (mismo formato que `PlayerViewModel.PlaylistEntity`). */
data class AutoPlaylist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
    /** Ruta absoluta de la foto personalizada (clave `cover`), si la tiene. */
    val coverPath: String? = null,
)

/** Textos localizados de las categorías (los resuelve la capa Android con `getString`). */
data class AutoLabels(
    val songs: String,
    val favorites: String,
    val playlists: String,
    val recent: String,
    val library: String,
    val albums: String,
    val artists: String,
    val shuffle: String,
)

/** Iconos monocromos de las pestañas y categorías (la capa Android los traduce a drawables). */
enum class AutoIcon { RECENT, FAVORITES, PLAYLISTS, LIBRARY, SONGS, ALBUMS, ARTISTS, SHUFFLE }

/** Carátula de un nodo; la capa Android la traduce a un `artworkUri`. */
sealed interface AutoArt {
    data class Icon(val icon: AutoIcon) : AutoArt
    data class Track(val uri: String) : AutoArt
    data class Album(val key: String) : AutoArt
    data class Artist(val key: String) : AutoArt
    data class Playlist(val id: Long) : AutoArt
}

/** Cómo debe pintar Auto los hijos de una carpeta (pista que se envía en los extras del elemento). */
enum class AutoListStyle { LIST, GRID, CATEGORY_LIST, CATEGORY_GRID }

enum class AutoNodeKind { ROOT, TAB, CATEGORY, PLAYLIST, ALBUM, ARTIST, TRACK, SHUFFLE }

/** Nodo del árbol, independiente de Media3. */
data class AutoNode(
    val mediaId: String,
    val title: String,
    /** Artista (canciones, álbumes) o texto auxiliar. */
    val subtitle: String? = null,
    val album: String? = null,
    val durationMs: Long = 0L,
    /** `true` = carpeta navegable; `false` = canción reproducible. */
    val isFolder: Boolean,
    /** Solo canciones: la pista subyacente. */
    val track: DeviceTrack? = null,
    val kind: AutoNodeKind = if (isFolder) AutoNodeKind.CATEGORY else AutoNodeKind.TRACK,
    val art: AutoArt? = null,
    /** Cabecera de grupo (p. ej. la inicial en "Canciones"); los grupos deben ser contiguos. */
    val groupTitle: String? = null,
    /** Estilo con que Auto pinta las carpetas hijas / las canciones hijas de esta carpeta. */
    val childBrowsableStyle: AutoListStyle? = null,
    val childPlayableStyle: AutoListStyle? = null,
)

/** Cola que se debe reproducir al elegir un nodo desde Auto. */
data class AutoPlayback(
    val tracks: List<DeviceTrack>,
    val startIndex: Int,
)

/** Resultados de búsqueda agrupados (cada grupo ya lleva su `groupTitle`). */
data class AutoSearchResults(
    val songs: List<AutoNode>,
    val albums: List<AutoNode>,
    val artists: List<AutoNode>,
    val playlists: List<AutoNode>,
) {
    /** Orden de presentación: canciones, álbumes, artistas, playlists. */
    fun flatten(): List<AutoNode> = songs + albums + artists + playlists
}

/** De dónde sacar la imagen de un elemento: foto propia y/o pistas candidatas (en orden). */
data class AutoArtSource(val coverPath: String?, val trackUris: List<String>)

/** Claves opacas y rutas del proveedor de carátulas (sin dependencias de Android). */
object AutoArtworkIds {
    const val TRACK = "t"
    const val ALBUM = "a"
    const val ARTIST = "r"
    const val PLAYLIST = "p"

    /** Hash hexadecimal corto y estable de [value] (SHA-1, 16 caracteres). */
    fun hash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        val out = CharArray(HASH_LENGTH)
        for (i in 0 until HASH_LENGTH / 2) {
            val b = digest[i].toInt() and 0xFF
            out[i * 2] = HEX[b ushr 4]
            out[i * 2 + 1] = HEX[b and 0x0F]
        }
        return String(out)
    }

    private const val HASH_LENGTH = 16
    private val HEX = "0123456789abcdef".toCharArray()

    /** Ruta (sin `/` inicial) de la carátula de una pista, a partir de su URI de reproducción. */
    fun trackPath(trackUri: String): String = "$TRACK/${hash(trackUri)}"

    fun pathOf(art: AutoArt): String? = when (art) {
        is AutoArt.Track -> trackPath(art.uri)
        is AutoArt.Album -> "$ALBUM/${art.key}"
        is AutoArt.Artist -> "$ARTIST/${art.key}"
        is AutoArt.Playlist -> "$PLAYLIST/${art.id}"
        is AutoArt.Icon -> null
    }
}

/**
 * Árbol inmutable construido a partir de datos planos: biblioteca, favoritos y playlists.
 * Se reconstruye cuando cambian los datos (o caduca la caché del repositorio).
 *
 * Forma:
 * ```
 * root
 * ├── Recientes   (recent)     [Aleatorio] + últimas 50 añadidas
 * ├── Favoritos   (favorites)  [Aleatorio] + favoritos A-Z
 * ├── Playlists   (playlists)  cuadrícula -> playlist:<id> -> [Aleatorio] + canciones
 * └── Biblioteca  (library)
 *     ├── Canciones (songs)    [Aleatorio] + A-Z agrupadas por inicial
 *     ├── Álbumes   (albums)   cuadrícula -> album:<clave> -> [Aleatorio] + canciones
 *     └── Artistas  (artists)  lista -> artist:<clave> -> [Aleatorio] + canciones
 * ```
 */
class AutoBrowseTree(
    private val labels: AutoLabels,
    tracks: List<DeviceTrack>,
    favoriteIds: Set<Long>,
    private val playlists: List<AutoPlaylist>,
) {
    private class Group(val key: String, val name: String, val artist: String?, val tracks: List<DeviceTrack>)

    private val tracksById: Map<Long, DeviceTrack> = tracks.associateBy { it.id }

    private val tracksByArtKey: Map<String, DeviceTrack> =
        tracks.associateBy { AutoArtworkIds.hash(it.uri) }

    /** Orden A-Z: la clave normalizada se calcula UNA vez por pista (no en cada comparación). */
    private val songsSorted: List<DeviceTrack> = tracks
        .map { sortKey(it.title) to it }
        .sortedBy { it.first }
        .map { it.second }

    /** Texto normalizado de título/artista/álbum por pista; solo se calcula al primer uso (búsqueda). */
    private class SearchEntry(val title: String, val artist: String, val album: String?)

    private val searchIndex: Map<Long, SearchEntry> by lazy {
        songsSorted.associate { it.id to SearchEntry(normalize(it.title), normalize(it.artist), it.album?.let(::normalize)) }
    }

    private val favoriteTracks: List<DeviceTrack> =
        songsSorted.filter { it.id in favoriteIds }

    private val recentTracks: List<DeviceTrack> =
        tracks.filter { it.dateAddedMs > 0L }
            .sortedByDescending { it.dateAddedMs }
            .take(RECENT_LIMIT)

    private val playlistsById: Map<Long, AutoPlaylist> = playlists.associateBy { it.id }

    /** Álbumes: nombre + artista (sin álbum no entran). Pistas ordenadas por título. */
    private val albums: List<Group> = songsSorted
        .filter { !it.album.isNullOrBlank() }
        .groupBy { normalize(it.album.orEmpty()) + SEP_KEY + normalize(it.artist) }
        .map { (k, list) ->
            Group(AutoArtworkIds.hash(k), list.first().album.orEmpty().trim(), list.first().artist, list)
        }
        .map { Triple(sortKey(it.name), normalize(it.artist.orEmpty()), it) }
        .sortedWith(compareBy({ it.first }, { it.second }))
        .map { it.third }

    private val albumsByKey: Map<String, Group> = albums.associateBy { it.key }

    private val artists: List<Group> = songsSorted
        .filter { it.artist.isNotBlank() }
        .groupBy { normalize(it.artist) }
        .map { (k, list) -> Group(AutoArtworkIds.hash(k), list.first().artist.trim(), null, list) }
        .map { sortKey(it.name) to it }
        .sortedBy { it.first }
        .map { it.second }

    private val artistsByKey: Map<String, Group> = artists.associateBy { it.key }

    fun rootNode(): AutoNode = AutoNode(
        mediaId = AutoMediaIds.ROOT,
        title = ROOT_TITLE,
        isFolder = true,
        kind = AutoNodeKind.ROOT,
    )

    /** Hijos de un nodo carpeta; `null` si el id no es una carpeta conocida. */
    fun children(parentId: String): List<AutoNode>? =
        when (val id = AutoMediaIds.parse(parentId)) {
            AutoMediaId.Root -> listOf(
                categoryNode(AutoMediaIds.RECENT),
                categoryNode(AutoMediaIds.FAVORITES),
                categoryNode(AutoMediaIds.PLAYLISTS),
                categoryNode(AutoMediaIds.LIBRARY),
            )
            is AutoMediaId.Category -> when (id.id) {
                AutoMediaIds.PLAYLISTS -> playlists.map { playlistNode(it) }
                AutoMediaIds.LIBRARY -> listOf(
                    categoryNode(AutoMediaIds.SONGS),
                    categoryNode(AutoMediaIds.ALBUMS),
                    categoryNode(AutoMediaIds.ARTISTS),
                )
                AutoMediaIds.ALBUMS -> albums.map { albumNode(it) }
                AutoMediaIds.ARTISTS -> artists.map { artistNode(it) }
                else -> trackChildren(parentId, withLetters = id.id == AutoMediaIds.SONGS)
            }
            is AutoMediaId.Playlist, is AutoMediaId.Album, is AutoMediaId.Artist ->
                trackChildren(parentId, withLetters = false)
            is AutoMediaId.Shuffle, is AutoMediaId.Track, null -> null
        }

    /** Un único nodo por id (carpetas y canciones); `null` si no existe. */
    fun node(mediaId: String): AutoNode? =
        when (val id = AutoMediaIds.parse(mediaId)) {
            AutoMediaId.Root -> rootNode()
            is AutoMediaId.Category -> categoryNode(id.id)
            is AutoMediaId.Playlist -> playlistsById[id.playlistId]?.let { playlistNode(it) }
            is AutoMediaId.Album -> albumsByKey[id.key]?.let { albumNode(it) }
            is AutoMediaId.Artist -> artistsByKey[id.key]?.let { artistNode(it) }
            is AutoMediaId.Shuffle ->
                tracksOf(id.parentId)?.takeIf { it.isNotEmpty() }?.let { shuffleNode(id.parentId) }
            is AutoMediaId.Track -> tracksById[id.songId]?.let { trackNode(id.parentId, id.index, it) }
            null -> null
        }

    /**
     * Pistas de una lista (categoría de canciones, playlist, álbum o artista), en el orden que ve
     * el usuario. `null` si el id no es una lista de pistas (raíz, "Playlists", desconocido).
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
            is AutoMediaId.Album -> albumsByKey[id.key]?.tracks
            is AutoMediaId.Artist -> artistsByKey[id.key]?.tracks
            else -> null
        }

    /**
     * Qué reproducir al elegir [mediaId]:
     * - canción: toda su lista padre, empezando en esa canción;
     * - lista (categoría, playlist, álbum, artista): sus pistas desde el principio;
     * - "Aleatorio": las pistas de su lista barajadas con [random] (Media3 no baraja: la cola
     *   ya sale en el orden definitivo, igual que el shuffle de la UI).
     * `null` si no se reconoce o la lista queda vacía.
     */
    fun resolvePlayback(mediaId: String, random: Random = Random.Default): AutoPlayback? {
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
                    // La lista cambió (o el padre no es una lista, p. ej. búsqueda): solo la canción pedida.
                    tracksById[id.songId]?.let { AutoPlayback(listOf(it), 0) }
                }
            }
            is AutoMediaId.Shuffle ->
                tracksOf(id.parentId)?.takeIf { it.isNotEmpty() }
                    ?.let { AutoPlayback(it.shuffled(random), 0) }
            is AutoMediaId.Category, is AutoMediaId.Playlist, is AutoMediaId.Album, is AutoMediaId.Artist ->
                tracksOf(mediaId)?.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
            AutoMediaId.Root -> songsSorted.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
        }
    }

    /**
     * Búsqueda por voz: pistas cuyo título, artista o álbum contienen [query] (sin distinguir
     * mayúsculas ni acentos). Consulta vacía = toda la biblioteca. `null` si no hay coincidencias.
     */
    fun search(query: String): AutoPlayback? {
        val q = normalize(query)
        val matches = if (q.isEmpty()) songsSorted else songsSorted.filter { matchesTrack(it, q) }
        return matches.takeIf { it.isNotEmpty() }?.let { AutoPlayback(it, 0) }
    }

    /**
     * Búsqueda del botón de Auto: canciones, álbumes, artistas y playlists que coinciden con
     * [query] (sin mayúsculas ni acentos), cada grupo con su cabecera y limitado a [SEARCH_GROUP_LIMIT].
     * Las canciones usan el padre virtual `search`: al elegirlas suena solo esa canción.
     */
    fun searchGroups(query: String): AutoSearchResults {
        val q = normalize(query)
        if (q.isEmpty()) return AutoSearchResults(emptyList(), emptyList(), emptyList(), emptyList())
        // Primero las que empiezan por la consulta; el resto conserva el orden alfabético.
        val songs = songsSorted.filter { matchesTrack(it, q) }
            .sortedBy { if (searchIndex[it.id]?.title?.startsWith(q) == true) 0 else 1 }
            .take(SEARCH_GROUP_LIMIT)
            .mapIndexed { i, t ->
                trackNode(AutoMediaIds.SEARCH_PARENT, i, t).copy(groupTitle = labels.songs)
            }
        val albumNodes = albums
            .filter { normalize(it.name).contains(q) || normalize(it.artist.orEmpty()).contains(q) }
            .take(SEARCH_GROUP_LIMIT)
            .map { albumNode(it).copy(groupTitle = labels.albums) }
        val artistNodes = artists
            .filter { normalize(it.name).contains(q) }
            .take(SEARCH_GROUP_LIMIT)
            .map { artistNode(it).copy(groupTitle = labels.artists) }
        val playlistNodes = playlists
            .filter { normalize(it.name).contains(q) }
            .take(SEARCH_GROUP_LIMIT)
            .map { playlistNode(it).copy(groupTitle = labels.playlists) }
        return AutoSearchResults(songs, albumNodes, artistNodes, playlistNodes)
    }

    /** Todas las canciones ordenadas por título (cola de respaldo para reanudar). */
    fun allSongs(): List<DeviceTrack> = songsSorted

    /**
     * Fuente de imagen de una ruta del proveedor de carátulas (`t/<hash>`, `a/<clave>`,
     * `r/<clave>`, `p/<id>`). `null` si el elemento no existe en la biblioteca: así el proveedor
     * nunca sirve nada que no sea del árbol. Álbumes, artistas y playlists prueban solo las
     * primeras [ART_CANDIDATES] pistas para acotar el coste de leer etiquetas.
     */
    fun artSource(path: String): AutoArtSource? {
        val parts = path.split('/')
        if (parts.size != 2) return null
        val (kind, id) = parts
        return when (kind) {
            AutoArtworkIds.TRACK -> tracksByArtKey[id]?.let { AutoArtSource(null, listOf(it.uri)) }
            AutoArtworkIds.ALBUM -> albumsByKey[id]?.let { AutoArtSource(null, uris(it.tracks)) }
            AutoArtworkIds.ARTIST -> artistsByKey[id]?.let { AutoArtSource(null, uris(it.tracks)) }
            AutoArtworkIds.PLAYLIST -> id.toLongOrNull()?.let { playlistsById[it] }?.let { p ->
                AutoArtSource(p.coverPath, uris(p.songIds.mapNotNull { tracksById[it] }))
            }
            else -> null
        }
    }

    private fun uris(list: List<DeviceTrack>): List<String> =
        list.asSequence().map { it.uri }.distinct().take(ART_CANDIDATES).toList()

    /** "Aleatorio" (si hay más de una pista) seguido de las canciones de la lista. */
    private fun trackChildren(parentId: String, withLetters: Boolean): List<AutoNode>? {
        val list = tracksOf(parentId) ?: return null
        val nodes = list.mapIndexed { i, t ->
            val node = trackNode(parentId, i, t)
            if (withLetters) node.copy(groupTitle = groupLetter(t.title)) else node
        }
        return if (list.size > 1) listOf(shuffleNode(parentId)) + nodes else nodes
    }

    private fun matchesTrack(t: DeviceTrack, q: String): Boolean {
        val e = searchIndex[t.id] ?: return false
        return e.title.contains(q) || e.artist.contains(q) || (e.album?.contains(q) ?: false)
    }

    private fun categoryNode(id: String): AutoNode {
        val isTab = id == AutoMediaIds.RECENT || id == AutoMediaIds.FAVORITES ||
            id == AutoMediaIds.PLAYLISTS || id == AutoMediaIds.LIBRARY
        return AutoNode(
            mediaId = id,
            title = when (id) {
                AutoMediaIds.SONGS -> labels.songs
                AutoMediaIds.FAVORITES -> labels.favorites
                AutoMediaIds.PLAYLISTS -> labels.playlists
                AutoMediaIds.LIBRARY -> labels.library
                AutoMediaIds.ALBUMS -> labels.albums
                AutoMediaIds.ARTISTS -> labels.artists
                else -> labels.recent
            },
            isFolder = true,
            kind = if (isTab) AutoNodeKind.TAB else AutoNodeKind.CATEGORY,
            art = AutoArt.Icon(
                when (id) {
                    AutoMediaIds.SONGS -> AutoIcon.SONGS
                    AutoMediaIds.FAVORITES -> AutoIcon.FAVORITES
                    AutoMediaIds.PLAYLISTS -> AutoIcon.PLAYLISTS
                    AutoMediaIds.LIBRARY -> AutoIcon.LIBRARY
                    AutoMediaIds.ALBUMS -> AutoIcon.ALBUMS
                    AutoMediaIds.ARTISTS -> AutoIcon.ARTISTS
                    else -> AutoIcon.RECENT
                },
            ),
            // Las listas de pistas se ven en lista; las de carpetas con carátula, en cuadrícula
            // (o en lista para artistas y categorías de Biblioteca).
            childBrowsableStyle = when (id) {
                AutoMediaIds.PLAYLISTS, AutoMediaIds.ALBUMS -> AutoListStyle.GRID
                AutoMediaIds.ARTISTS -> AutoListStyle.LIST
                AutoMediaIds.LIBRARY -> AutoListStyle.CATEGORY_LIST
                else -> null
            },
            childPlayableStyle = AutoListStyle.LIST,
        )
    }

    private fun playlistNode(playlist: AutoPlaylist): AutoNode = AutoNode(
        mediaId = AutoMediaIds.playlist(playlist.id),
        title = playlist.name,
        isFolder = true,
        kind = AutoNodeKind.PLAYLIST,
        art = AutoArt.Playlist(playlist.id),
        childPlayableStyle = AutoListStyle.LIST,
    )

    private fun albumNode(album: Group): AutoNode = AutoNode(
        mediaId = AutoMediaIds.album(album.key),
        title = album.name,
        subtitle = album.artist,
        isFolder = true,
        kind = AutoNodeKind.ALBUM,
        art = AutoArt.Album(album.key),
        childPlayableStyle = AutoListStyle.LIST,
    )

    private fun artistNode(artist: Group): AutoNode = AutoNode(
        mediaId = AutoMediaIds.artist(artist.key),
        title = artist.name,
        isFolder = true,
        kind = AutoNodeKind.ARTIST,
        art = AutoArt.Artist(artist.key),
        childPlayableStyle = AutoListStyle.LIST,
    )

    private fun shuffleNode(parentId: String): AutoNode = AutoNode(
        mediaId = AutoMediaIds.shuffle(parentId),
        title = labels.shuffle,
        isFolder = false,
        kind = AutoNodeKind.SHUFFLE,
        art = AutoArt.Icon(AutoIcon.SHUFFLE),
    )

    private fun trackNode(parentId: String, index: Int, track: DeviceTrack): AutoNode = AutoNode(
        mediaId = AutoMediaIds.track(parentId, track.id, index),
        title = track.title,
        subtitle = track.artist,
        album = track.album,
        durationMs = track.durationMs,
        isFolder = false,
        track = track,
        kind = AutoNodeKind.TRACK,
        art = AutoArt.Track(track.uri),
    )

    companion object {
        const val RECENT_LIMIT = 50

        /** Máximo de resultados por grupo en la búsqueda de Auto. */
        const val SEARCH_GROUP_LIMIT = 30

        /** Pistas que se prueban para sacar la imagen de un álbum/artista/playlist. */
        const val ART_CANDIDATES = 6

        private const val SEP_KEY = '\u0000'

        /** Minúsculas sin acentos ni espacios extremos: base de búsquedas, claves y orden. */
        fun normalize(text: String): String =
            Normalizer.normalize(text, Normalizer.Form.NFD)
                .replace(DIACRITICS, "")
                .lowercase(Locale.ROOT)
                .trim()

        private val DIACRITICS = Regex("\\p{Mn}+")

        /** Inicial para agrupar: letra sin acento en mayúscula, o `#` para números y símbolos. */
        fun groupLetter(title: String): String {
            val first = normalize(title).firstOrNull() ?: return "#"
            return if (first.isLetter()) first.uppercaseChar().toString() else "#"
        }

        /** Clave de orden A-Z: los títulos que no empiezan por letra van primero (grupo `#`). */
        private fun sortKey(title: String): String {
            val n = normalize(title)
            return (if (n.firstOrNull()?.isLetter() == true) "1" else "0") + n
        }

        /** Título interno de la raíz (no se muestra en Auto). */
        const val ROOT_TITLE = "BeatMyBeat"

        /**
         * Traduce el índice de inicio pedido sobre la lista de entrada al índice equivalente en la
         * lista de salida, cuando cada elemento de entrada produce [outputCounts] elementos
         * (0 = descartado, >1 = expandido). Si el elemento pedido se descartó, se usa el siguiente
         * que produzca salida. Devuelve -1 si [startIndex] es inválido o ni él ni ningún elemento
         * posterior produce salida (el llamador decide el respaldo).
         */
        fun mapStartIndex(outputCounts: List<Int>, startIndex: Int): Int {
            if (startIndex !in outputCounts.indices) return -1
            if (outputCounts.drop(startIndex).sum() == 0) return -1
            return outputCounts.take(startIndex).sum()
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
