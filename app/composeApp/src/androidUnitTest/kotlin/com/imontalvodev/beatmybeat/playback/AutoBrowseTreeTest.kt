package com.imontalvodev.beatmybeat.playback

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoBrowseTreeTest {

    private val labels = AutoLabels(
        "Canciones", "Favoritos", "Playlists", "Recientes",
        "Biblioteca", "Álbumes", "Artistas", "Aleatorio",
    )

    private fun track(
        id: Long,
        title: String,
        added: Long = 0L,
        artist: String = "Artista $id",
        album: String? = "Album",
    ) = DeviceTrack(
        id = id,
        uri = "content://media/$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = 60_000L,
        dateAddedMs = added,
    )

    /** Hijos sin el elemento "Aleatorio". */
    private fun AutoBrowseTree.songsOf(parent: String): List<AutoNode> =
        assertNotNull(children(parent)).filter { it.kind != AutoNodeKind.SHUFFLE }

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
    fun rootHasFourTabs() {
        val children = assertNotNull(tree().children("root"))
        assertEquals(
            listOf("recent", "favorites", "playlists", "library"),
            children.map { it.mediaId },
        )
        assertEquals(
            listOf("Recientes", "Favoritos", "Playlists", "Biblioteca"),
            children.map { it.title },
        )
        assertTrue(children.all { it.isFolder && it.kind == AutoNodeKind.TAB && it.art is AutoArt.Icon })
        assertEquals(
            listOf(AutoIcon.RECENT, AutoIcon.FAVORITES, AutoIcon.PLAYLISTS, AutoIcon.LIBRARY),
            children.map { (it.art as AutoArt.Icon).icon },
        )
    }

    @Test
    fun libraryHasThreeCategoriesInCategoryListStyle() {
        val t = tree()
        val library = assertNotNull(t.node("library"))
        assertEquals(AutoListStyle.CATEGORY_LIST, library.childBrowsableStyle)
        val children = assertNotNull(t.children("library"))
        assertEquals(listOf("songs", "albums", "artists"), children.map { it.mediaId })
        assertEquals(listOf("Canciones", "Álbumes", "Artistas"), children.map { it.title })
        assertTrue(children.all { it.art is AutoArt.Icon })
        assertEquals(AutoListStyle.GRID, t.node("albums")?.childBrowsableStyle)
        assertEquals(AutoListStyle.GRID, t.node("playlists")?.childBrowsableStyle)
        assertEquals(AutoListStyle.LIST, t.node("artists")?.childBrowsableStyle)
    }

    @Test
    fun songsSortedByTitleIgnoringCase() {
        val children = tree().songsOf("songs")
        assertEquals(listOf("Alpha", "bravo", "charlie", "Delta"), children.map { it.title })
        assertTrue(children.none { it.isFolder })
        assertEquals("track|songs|2|0", children.first().mediaId)
        assertEquals("Artista 2", children.first().subtitle)
    }

    @Test
    fun favoritesFiltered() {
        val children = tree().songsOf("favorites")
        assertEquals(listOf("bravo", "charlie"), children.map { it.title })
        assertEquals("track|favorites|3|0", children.first().mediaId)
    }

    @Test
    fun recentByDateDescendingSkippingUnknownDate() {
        val children = tree().songsOf("recent")
        assertEquals(listOf("Alpha", "bravo", "charlie"), children.map { it.title })
    }

    @Test
    fun recentIsCapped() {
        val many = (1L..120L).map { track(it, "t$it", added = it) }
        val children = tree(library = many).songsOf("recent")
        assertEquals(AutoBrowseTree.RECENT_LIMIT, children.size)
        assertEquals("track|recent|120|0", children.first().mediaId)
    }

    @Test
    fun playlistsListedAndTheirTracksKeepOrderAndDuplicatesButSkipMissing() {
        val playlists = assertNotNull(tree().children("playlists"))
        assertEquals(listOf("playlist:100", "playlist:200"), playlists.map { it.mediaId })
        assertTrue(playlists.all { it.isFolder })

        val rock = tree().songsOf("playlist:100")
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
        assertEquals(emptyList(), empty.children("albums"))
        assertEquals(emptyList(), empty.children("artists"))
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
        // Sin distinguir acentos: "ALFÁ" no coincide con "Alpha", pero "álpha" sí.
        assertEquals(listOf(2L), assertNotNull(tree().search("ÁLPHA")).tracks.map { it.id })
        assertEquals(4, assertNotNull(tree().search("  ")).tracks.size)
        assertNull(tree().search("zzz"))
    }

    // --- ids nuevos ---

    @Test
    fun newIdsRoundTrip() {
        assertEquals(AutoMediaId.Album("abc123"), AutoMediaIds.parse(AutoMediaIds.album("abc123")))
        assertEquals(AutoMediaId.Artist("abc123"), AutoMediaIds.parse(AutoMediaIds.artist("abc123")))
        assertEquals(AutoMediaId.Shuffle("favorites"), AutoMediaIds.parse(AutoMediaIds.shuffle("favorites")))
        assertEquals(AutoMediaId.Category("library"), AutoMediaIds.parse("library"))
        assertEquals(AutoMediaId.Category("albums"), AutoMediaIds.parse("albums"))
        assertNull(AutoMediaIds.parse("album:"))
        assertNull(AutoMediaIds.parse("album:a|b"))
        assertNull(AutoMediaIds.parse("shuffle|"))
        assertNull(AutoMediaIds.parse("shuffle|a|b"))
    }

    // --- Aleatorio ---

    @Test
    fun listsStartWithShuffleOnlyWhenMoreThanOneTrack() {
        val t = tree()
        for (parent in listOf("songs", "favorites", "recent", "playlist:100")) {
            val first = assertNotNull(t.children(parent)).first()
            assertEquals("shuffle|$parent", first.mediaId, parent)
            assertEquals("Aleatorio", first.title)
            assertTrue(!first.isFolder)
            assertEquals(AutoArt.Icon(AutoIcon.SHUFFLE), first.art)
        }
        // Playlist vacía y lista de una sola pista: sin "Aleatorio".
        assertEquals(emptyList(), t.children("playlist:200"))
        val single = tree(library = listOf(track(1, "solo")), favorites = setOf(1))
        assertEquals(listOf("track|favorites|1|0"), single.children("favorites")?.map { it.mediaId })
    }

    @Test
    fun shuffleResolvesToShuffledQueueOfThatList() {
        val t = tree()
        val playback = assertNotNull(t.resolvePlayback("shuffle|songs", Random(42)))
        assertEquals(0, playback.startIndex)
        assertEquals(setOf(1L, 2L, 3L, 4L), playback.tracks.map { it.id }.toSet())
        assertEquals(4, playback.tracks.size)
        // Con otra semilla el orden puede cambiar, pero siempre son las mismas pistas.
        val other = assertNotNull(t.resolvePlayback("shuffle|favorites", Random(1)))
        assertEquals(setOf(1L, 3L), other.tracks.map { it.id }.toSet())
        assertNull(t.resolvePlayback("shuffle|playlist:200"))
        assertNull(t.resolvePlayback("shuffle|playlists"))
        assertNull(t.resolvePlayback("shuffle|nope"))
        assertEquals("shuffle|songs", t.node("shuffle|songs")?.mediaId)
        assertNull(t.node("shuffle|playlists"))
    }

    // --- Canciones por inicial ---

    @Test
    fun songsAreGroupedByInitialInContiguousBlocks() {
        val library = listOf(
            track(1, "Árbol"), track(2, "zeta"), track(3, "alfa"), track(4, "123 contigo"),
            track(5, "(intro)"), track(6, "Beta"), track(7, "~final"),
        )
        val children = tree(library = library).songsOf("songs")
        // Primero números y símbolos (#), después A..Z; "Árbol" cae en la A (sin acento).
        assertEquals(listOf("#", "#", "#", "A", "A", "B", "Z"), children.map { it.groupTitle })
        assertEquals(listOf("(intro)", "123 contigo", "~final"), children.take(3).map { it.title })
        assertEquals("alfa", children[3].title)
        assertEquals("Árbol", children[4].title)
        // Los grupos son contiguos: cada valor aparece en un único bloque.
        val groups = children.map { it.groupTitle }
        assertEquals(groups.distinct(), groups.fold(mutableListOf<String?>()) { acc, g ->
            if (acc.lastOrNull() != g) acc.add(g)
            acc
        })
        // Solo "Canciones" lleva grupos.
        assertTrue(tree().songsOf("favorites").all { it.groupTitle == null })
        assertEquals("N", AutoBrowseTree.groupLetter("Ñandú"))
        assertEquals("#", AutoBrowseTree.groupLetter("  "))
    }

    // --- álbumes y artistas ---

    private val libraryWithAlbums = listOf(
        track(1, "Uno", artist = "Ana", album = "Primero"),
        track(2, "Dos", artist = "Ana", album = "Primero"),
        track(3, "Tres", artist = "Beto", album = "Primero"), // mismo nombre, otro artista: otro álbum
        track(4, "Cuatro", artist = "Ana", album = "Segundo"),
        track(5, "Cinco", artist = "Ana", album = null),
        track(6, "Seis", artist = "ana ", album = "primero"), // misma clave normalizada que Ana/Primero
    )

    @Test
    fun albumsAreKeyedByNameAndArtistAndSorted() {
        val t = tree(library = libraryWithAlbums)
        val albums = assertNotNull(t.children("albums"))
        assertEquals(listOf("Primero", "Primero", "Segundo"), albums.map { it.title })
        assertEquals(listOf("Ana", "Beto", "Ana"), albums.map { it.subtitle })
        assertTrue(albums.all { it.isFolder && it.kind == AutoNodeKind.ALBUM && it.art is AutoArt.Album })
        assertTrue(albums.all { it.mediaId.startsWith("album:") })
        assertEquals(3, albums.map { it.mediaId }.toSet().size)

        val first = albums.first()
        assertEquals(listOf("Dos", "Seis", "Uno"), t.songsOf(first.mediaId).map { it.title })
        assertEquals("shuffle|${first.mediaId}", assertNotNull(t.children(first.mediaId)).first().mediaId)
        assertEquals(first.title, t.node(first.mediaId)?.title)
        assertEquals(3, assertNotNull(t.resolvePlayback(first.mediaId)).tracks.size)
        assertNull(t.children("album:deadbeef"))
    }

    @Test
    fun artistsAreGroupedIgnoringCaseAndAccents() {
        val t = tree(library = libraryWithAlbums)
        val artists = assertNotNull(t.children("artists"))
        assertEquals(listOf("Ana", "Beto"), artists.map { it.title })
        assertTrue(artists.all { it.kind == AutoNodeKind.ARTIST && it.art is AutoArt.Artist })
        val ana = artists.first()
        assertEquals(5, t.songsOf(ana.mediaId).size)
        assertEquals(listOf("Tres"), t.songsOf(artists[1].mediaId).map { it.title })
        // Pulsar una canción de un artista reproduce la lista del artista desde ella.
        val song = t.songsOf(ana.mediaId)[1]
        val playback = assertNotNull(t.resolvePlayback(song.mediaId))
        assertEquals(5, playback.tracks.size)
        assertEquals(1, playback.startIndex)
    }

    // --- búsqueda agrupada ---

    @Test
    fun searchGroupsAreOrderedAndTitled() {
        val t = AutoBrowseTree(
            labels,
            libraryWithAlbums,
            emptySet(),
            listOf(AutoPlaylist(7, "Mix de Ana", listOf(1, 2))),
        )
        val results = t.searchGroups("ANA")
        assertEquals(listOf("Canciones"), results.songs.map { it.groupTitle }.distinct())
        assertEquals(setOf("Uno", "Dos", "Cuatro", "Cinco", "Seis"), results.songs.map { it.title }.toSet())
        assertEquals(listOf("Álbumes"), results.albums.map { it.groupTitle }.distinct())
        assertEquals(listOf("Primero", "Segundo"), results.albums.map { it.title })
        assertEquals(listOf("Artistas"), results.artists.map { it.groupTitle }.distinct())
        assertEquals(listOf("Ana"), results.artists.map { it.title })
        assertEquals(listOf("Playlists"), results.playlists.map { it.groupTitle }.distinct())
        assertEquals(listOf("playlist:7"), results.playlists.map { it.mediaId })
        assertEquals(results.songs + results.albums + results.artists + results.playlists, results.flatten())
        // Las canciones de búsqueda no tienen lista padre: suena solo la elegida.
        val song = results.songs.first()
        assertTrue(song.mediaId.startsWith("track|search|"))
        val playback = assertNotNull(t.resolvePlayback(song.mediaId))
        assertEquals(1, playback.tracks.size)
        // Sin acentos ni mayúsculas, y "Aleatorio" nunca aparece.
        assertEquals(1, t.searchGroups("áNa ").artists.size)
        assertTrue(results.flatten().none { it.kind == AutoNodeKind.SHUFFLE })
        assertTrue(t.searchGroups("zzz").flatten().isEmpty())
        assertTrue(t.searchGroups("  ").flatten().isEmpty())
    }

    @Test
    fun searchGroupsPrefersTitlesStartingWithQuery() {
        val t = tree(library = listOf(track(1, "Ahora no", artist = "Zeta"), track(2, "Bailar ahora", artist = "Y")))
        assertEquals(listOf("Ahora no", "Bailar ahora"), t.searchGroups("ahora").songs.map { it.title })
        val t2 = tree(library = listOf(track(1, "Bailar ahora", artist = "Y"), track(2, "Ahora no", artist = "Z")))
        assertEquals("Ahora no", t2.searchGroups("ahora").songs.first().title)
    }

    // --- carátulas ---

    @Test
    fun artSourcesResolveOnlyKnownItems() {
        val t = AutoBrowseTree(
            labels,
            libraryWithAlbums,
            emptySet(),
            listOf(
                AutoPlaylist(7, "Con foto", listOf(4, 99, 1), coverPath = "/data/cover.jpg"),
                AutoPlaylist(8, "Sin foto", listOf(2)),
            ),
        )
        val trackPath = AutoArtworkIds.trackPath("content://media/1")
        assertEquals(AutoArtSource(null, listOf("content://media/1")), t.artSource(trackPath))
        assertNull(t.artSource("t/0000000000000000"))
        assertEquals(
            AutoArtSource("/data/cover.jpg", listOf("content://media/4", "content://media/1")),
            t.artSource("p/7"),
        )
        assertEquals(AutoArtSource(null, listOf("content://media/2")), t.artSource("p/8"))
        assertNull(t.artSource("p/999"))
        assertNull(t.artSource("p/x"))
        val albumKey = (assertNotNull(t.children("albums")).first().art as AutoArt.Album).key
        assertTrue(assertNotNull(t.artSource("a/$albumKey")).trackUris.isNotEmpty())
        val artistKey = (assertNotNull(t.children("artists")).first().art as AutoArt.Artist).key
        assertTrue(assertNotNull(t.artSource("r/$artistKey")).trackUris.isNotEmpty())
        // Rutas con forma rara o con intentos de salirse nunca resuelven.
        for (bad in listOf("", "t", "t/", "x/1", "t/../../etc", "a/$albumKey/extra", "/t/$albumKey")) {
            assertNull(t.artSource(bad), bad)
        }
        // El nodo de pista referencia la misma ruta que calcula parseQueue (hash de la URI).
        assertEquals(trackPath, AutoArtworkIds.pathOf(AutoArt.Track("content://media/1")))
        assertNull(AutoArtworkIds.pathOf(AutoArt.Icon(AutoIcon.SHUFFLE)))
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
        // Descartado y sin ningún elemento posterior que produzca salida: -1 (el llamador decide).
        assertEquals(-1, AutoBrowseTree.mapStartIndex(listOf(1, 0), 1))
        assertEquals(-1, AutoBrowseTree.mapStartIndex(listOf(1, 0, 0), 1))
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
            listOf(AutoPlaylist(5, "A", listOf(1, 2, 2), "/x.jpg"), AutoPlaylist(6, "Playlist", emptyList())),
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
