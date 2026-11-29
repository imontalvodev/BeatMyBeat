package com.imontalvodev.beatmybeat.playback

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoBrowseTreeTest {

    private val labels = AutoLabels("Canciones", "Favoritos", "Playlists", "Recientes")

    private fun track(id: Long, title: String, added: Long = 0L) = DeviceTrack(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = "Artista $id",
        album = "Album",
        durationMs = 60_000L,
        dateAddedMs = added,
    )

    private val tracks = listOf(
        track(1, "charlie", added = 10),
        track(2, "Alpha", added = 30),
        track(3, "bravo", added = 20),
        track(4, "Delta", added = 0),
    )

    private fun tree(
        favorites: Set<Long> = setOf(3, 1),
        playlists: List<AutoPlaylist> = listOf(
            AutoPlaylist(100, "Rock", listOf(4, 2, 99, 4)),
            AutoPlaylist(200, "Vacía", emptyList()),
        ),
        library: List<DeviceTrack> = tracks,
    ) = AutoBrowseTree(labels, library, favorites, playlists)

    // --- ids ---

    @Test
    fun trackIdRoundTrip() {
        val id = AutoMediaIds.track(AutoMediaIds.playlist(100), 42, 3)
        assertEquals("track|playlist:100|42|3", id)
        assertEquals(AutoMediaId.Track("playlist:100", 42, 3), AutoMediaIds.parse(id))
    }

    @Test
    fun parseKnownAndInvalidIds() {
        assertEquals(AutoMediaId.Root, AutoMediaIds.parse("root"))
        assertEquals(AutoMediaId.Category("songs"), AutoMediaIds.parse("songs"))
        assertEquals(AutoMediaId.Category("recent"), AutoMediaIds.parse("recent"))
        assertEquals(AutoMediaId.Playlist(7), AutoMediaIds.parse("playlist:7"))
        assertNull(AutoMediaIds.parse("playlist:x"))
        assertNull(AutoMediaIds.parse("track|songs"))
        assertNull(AutoMediaIds.parse("track|songs|5"))
        assertNull(AutoMediaIds.parse("track||5|0"))
        assertNull(AutoMediaIds.parse("track|songs|abc|0"))
        assertNull(AutoMediaIds.parse("track|songs|5|-1"))
        assertNull(AutoMediaIds.parse("track|songs|5|x"))
        // Un id de reproducción (URI) no pertenece al árbol.
        assertNull(AutoMediaIds.parse("content://media/1"))
        assertNull(AutoMediaIds.parse(""))
    }

    // --- árbol ---

    @Test
    fun rootHasFourCategories() {
        val children = assertNotNull(tree().children("root"))
        assertEquals(
            listOf("songs", "favorites", "playlists", "recent"),
            children.map { it.mediaId },
        )
        assertEquals(
            listOf("Canciones", "Favoritos", "Playlists", "Recientes"),
            children.map { it.title },
        )
        assertTrue(children.all { it.isFolder })
    }

    @Test
    fun songsSortedByTitleIgnoringCase() {
        val children = assertNotNull(tree().children("songs"))
        assertEquals(listOf("Alpha", "bravo", "charlie", "Delta"), children.map { it.title })
        assertTrue(children.none { it.isFolder })
        assertEquals("track|songs|2|0", children.first().mediaId)
        assertEquals("Artista 2", children.first().subtitle)
    }

    @Test
    fun favoritesFiltered() {
        val children = assertNotNull(tree().children("favorites"))
        assertEquals(listOf("bravo", "charlie"), children.map { it.title })
        assertEquals("track|favorites|3|0", children.first().mediaId)
    }

    @Test
    fun recentByDateDescendingSkippingUnknownDate() {
        val children = assertNotNull(tree().children("recent"))
        assertEquals(listOf("Alpha", "bravo", "charlie"), children.map { it.title })
    }

    @Test
    fun recentIsCapped() {
        val many = (1L..120L).map { track(it, "t$it", added = it) }
        val children = assertNotNull(tree(library = many).children("recent"))
        assertEquals(AutoBrowseTree.RECENT_LIMIT, children.size)
        assertEquals("track|recent|120|0", children.first().mediaId)
    }

    @Test
    fun playlistsListedAndTheirTracksKeepOrderAndDuplicatesButSkipMissing() {
        val playlists = assertNotNull(tree().children("playlists"))
        assertEquals(listOf("playlist:100", "playlist:200"), playlists.map { it.mediaId })
        assertTrue(playlists.all { it.isFolder })

        val rock = assertNotNull(tree().children("playlist:100"))
        assertEquals(listOf("Delta", "Alpha", "Delta"), rock.map { it.title })
        // Las copias repetidas tienen ids distintos (posición en la lista).
        assertEquals(
            listOf("track|playlist:100|4|0", "track|playlist:100|2|1", "track|playlist:100|4|2"),
            rock.map { it.mediaId },
        )
        assertEquals(emptyList(), assertNotNull(tree().children("playlist:200")))
    }

    @Test
    fun unknownParentsReturnNull() {
        assertNull(tree().children("playlist:999"))
        assertNull(tree().children("nope"))
        assertNull(tree().children("track|songs|1|0"))
    }

    @Test
    fun emptyLibraryStillHasRootAndEmptyChildren() {
        val empty = tree(library = emptyList())
        assertEquals(4, empty.children("root")?.size)
        assertEquals(emptyList(), empty.children("songs"))
        assertEquals(emptyList(), empty.children("favorites"))
    }

    @Test
    fun nodeLookup() {
        val t = tree()
        assertEquals("root", t.node("root")?.mediaId)
        assertEquals("Favoritos", t.node("favorites")?.title)
        assertEquals("Rock", t.node("playlist:100")?.title)
        assertNull(t.node("playlist:999"))
        val song = assertNotNull(t.node("track|songs|2|0"))
        assertEquals("Alpha", song.title)
        assertEquals("content://media/2", song.track?.uri)
        assertNull(t.node("track|songs|999|0"))
    }

    // --- reproducción ---

    @Test
    fun pickingTrackPlaysWholeParentListFromThatTrack() {
        val playback = assertNotNull(tree().resolvePlayback("track|songs|3|1"))
        assertEquals(listOf(2L, 3L, 1L, 4L), playback.tracks.map { it.id })
        assertEquals(1, playback.startIndex)
    }

    @Test
    fun pickingTrackInPlaylistUsesPlaylistOrder() {
        val playback = assertNotNull(tree().resolvePlayback("track|playlist:100|2|1"))
        assertEquals(listOf(4L, 2L, 4L), playback.tracks.map { it.id })
        assertEquals(1, playback.startIndex)
    }

    @Test
    fun pickingSecondCopyOfDuplicateStartsAtSecondCopy() {
        val first = assertNotNull(tree().resolvePlayback("track|playlist:100|4|0"))
        assertEquals(0, first.startIndex)
        val second = assertNotNull(tree().resolvePlayback("track|playlist:100|4|2"))
        assertEquals(2, second.startIndex)
    }

    @Test
    fun staleIndexFallsBackToFirstOccurrence() {
        // La posición 5 ya no existe: se usa la primera aparición de la canción.
        val playback = assertNotNull(tree().resolvePlayback("track|playlist:100|4|5"))
        assertEquals(0, playback.startIndex)
        // Posición que ahora apunta a otra canción: idem.
        val moved = assertNotNull(tree().resolvePlayback("track|playlist:100|2|0"))
        assertEquals(1, moved.startIndex)
    }

    @Test
    fun pickingTrackWhoseParentChangedFallsBackToSingleTrack() {
        // 4 ya no es favorito: la lista padre no lo contiene.
        val playback = assertNotNull(tree().resolvePlayback("track|favorites|4|0"))
        assertEquals(listOf(4L), playback.tracks.map { it.id })
        assertEquals(0, playback.startIndex)
        assertNull(tree().resolvePlayback("track|favorites|999|0"))
    }

    @Test
    fun pickingFolderPlaysItsTracksFromStart() {
        val fav = assertNotNull(tree().resolvePlayback("favorites"))
        assertEquals(listOf(3L, 1L), fav.tracks.map { it.id })
        assertEquals(0, fav.startIndex)
        assertNotNull(tree().resolvePlayback("playlist:100"))
        assertNull(tree().resolvePlayback("playlist:200"))
        assertNull(tree().resolvePlayback("playlists"))
        assertNull(tree().resolvePlayback("content://media/1"))
    }

    @Test
    fun searchMatchesTitleArtistAlbumIgnoringCase() {
        val byTitle = assertNotNull(tree().search("ALP"))
        assertEquals(listOf(2L), byTitle.tracks.map { it.id })
        val byArtist = assertNotNull(tree().search("artista 3"))
        assertEquals(listOf(3L), byArtist.tracks.map { it.id })
        val byAlbum = assertNotNull(tree().search("album"))
        assertEquals(4, byAlbum.tracks.size)
        assertEquals(4, assertNotNull(tree().search("  ")).tracks.size)
        assertNull(tree().search("zzz"))
    }

    // --- índice de inicio ---

    @Test
    fun mapStartIndexAccountsForDroppedAndExpandedItems() {
        // [trackA, desconocido, trackC], inicio 2 -> trackC queda en la posición 1.
        assertEquals(1, AutoBrowseTree.mapStartIndex(listOf(1, 0, 1), 2))
        // [lista de 3, trackB], inicio 1 -> trackB queda en la posición 3.
        assertEquals(3, AutoBrowseTree.mapStartIndex(listOf(3, 1), 1))
        assertEquals(0, AutoBrowseTree.mapStartIndex(listOf(1, 1), 0))
    }

    @Test
    fun mapStartIndexOfDroppedItemUsesNextAndHandlesInvalid() {
        // El elemento pedido se descartó: se usa el siguiente con salida.
        assertEquals(1, AutoBrowseTree.mapStartIndex(listOf(1, 0, 1), 1))
        // Descartado y último: se ajusta al último elemento disponible.
        assertEquals(0, AutoBrowseTree.mapStartIndex(listOf(1, 0), 1))
        assertEquals(-1, AutoBrowseTree.mapStartIndex(listOf(0, 0), 0))
        assertEquals(-1, AutoBrowseTree.mapStartIndex(listOf(1, 1), 5))
        assertEquals(-1, AutoBrowseTree.mapStartIndex(listOf(1, 1), -1))
        assertEquals(-1, AutoBrowseTree.mapStartIndex(emptyList(), 0))
    }

    // --- paginación ---

    @Test
    fun paginate() {
        val items = (1..10).toList()
        assertEquals(listOf(1, 2, 3, 4), AutoBrowseTree.paginate(items, 0, 4))
        assertEquals(listOf(5, 6, 7, 8), AutoBrowseTree.paginate(items, 1, 4))
        assertEquals(listOf(9, 10), AutoBrowseTree.paginate(items, 2, 4))
        assertEquals(emptyList(), AutoBrowseTree.paginate(items, 3, 4))
        assertEquals(items, AutoBrowseTree.paginate(items, 0, 100))
        assertEquals(emptyList(), AutoBrowseTree.paginate(items, -1, 4))
        assertEquals(emptyList(), AutoBrowseTree.paginate(items, 0, 0))
        assertEquals(emptyList(), AutoBrowseTree.paginate(items, Int.MAX_VALUE, Int.MAX_VALUE))
    }

    // --- parseo de preferencias ---

    @Test
    fun parseFavoriteIds() {
        assertEquals(setOf(1L, 2L, 3L), AutoPrefsParser.parseFavoriteIds("1,2,x,3,2"))
        assertEquals(emptySet(), AutoPrefsParser.parseFavoriteIds(""))
        assertEquals(emptySet(), AutoPrefsParser.parseFavoriteIds(null))
    }

    @Test
    fun parsePlaylistsSameFormatAsViewModel() {
        val json = """{"playlists":[
            {"id":5,"name":"A","songIds":[1,2,2,-1],"cover":"/x.jpg"},
            {"id":0,"name":"sinid","songIds":[1]},
            {"id":6,"songIds":[]}
        ]}"""
        val parsed = AutoPrefsParser.parsePlaylists(json)
        assertEquals(
            listOf(AutoPlaylist(5, "A", listOf(1, 2, 2)), AutoPlaylist(6, "Playlist", emptyList())),
            parsed,
        )
        assertEquals(emptyList(), AutoPrefsParser.parsePlaylists("no es json"))
        assertEquals(emptyList(), AutoPrefsParser.parsePlaylists(null))
    }

    @Test
    fun legacyPlaylistIdsMigratedReadOnlyWhenNoJson() {
        val expected = listOf(
            AutoPlaylist(AutoPrefsParser.LEGACY_PLAYLIST_ID, AutoPrefsParser.LEGACY_PLAYLIST_NAME, listOf(3, 1, 2)),
        )
        assertEquals(expected, AutoPrefsParser.parsePlaylists(null, "3,1,x,2"))
        assertEquals(expected, AutoPrefsParser.parsePlaylists("  ", "3,1,2"))
        assertEquals(emptyList(), AutoPrefsParser.parsePlaylists(null, ""))
        assertEquals(emptyList(), AutoPrefsParser.parsePlaylists(null, null))
        // Con JSON presente el formato legado se ignora (igual que el ViewModel).
        val json = """{"playlists":[{"id":5,"name":"A","songIds":[1]}]}"""
        assertEquals(listOf(AutoPlaylist(5, "A", listOf(1))), AutoPrefsParser.parsePlaylists(json, "9,8"))
        // JSON inválido no migra: lista vacía (igual que el ViewModel).
        assertEquals(emptyList(), AutoPrefsParser.parsePlaylists("no es json", "9,8"))
    }
}
