package com.imontalvodev.beatmybeat.ui.feature.player

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaybackSessionQueueHelpersTest {

    @Test
    fun appendTracksToSessionAddsAtEnd() {
        val state = SessionQueueState(listOf("a", "b", "c"), currentIndex = 1)
        val updated = appendTracksToSession(state, listOf("d", "e"))
        assertEquals(listOf("a", "b", "c", "d", "e"), updated.orderUris)
        assertEquals(1, updated.currentIndex)
        assertEquals(listOf("c", "d", "e"), pendingUrisFromSession(updated))
    }

    @Test
    fun insertTracksPlayNextInSessionInsertsAfterCurrent() {
        val state = SessionQueueState(listOf("a", "b", "c", "d"), currentIndex = 2)
        val updated = insertTracksPlayNextInSession(state, listOf("x", "y"))
        assertEquals(listOf("a", "b", "c", "x", "y", "d"), updated.orderUris)
        assertEquals(listOf("x", "y", "d"), pendingUrisFromSession(updated))
    }

    @Test
    fun insertTracksPlayNextRespectsPreviousBlockFifo() {
        val state = SessionQueueState(listOf("a", "b", "c", "d"), currentIndex = 0)
        val first = insertTracksPlayNextInSession(state, listOf("x"))
        val playNext = listOf("x")
        val offset = playNextBlockSize(pendingUrisFromSession(first), playNext)
        assertEquals(1, offset)
        val second = insertTracksPlayNextInSession(first, listOf("y"), blockOffset = offset)
        // x (primero en añadirse) suena antes que y; ambos antes de lo que ya había.
        assertEquals(listOf("a", "x", "y", "b", "c", "d"), second.orderUris)
    }

    @Test
    fun playNextBlockSizeShrinksWhenHeadWasConsumedOrReordered() {
        val playNext = listOf("x", "y")
        assertEquals(2, playNextBlockSize(listOf("x", "y", "b"), playNext))
        // x ya sonó: y sigue siendo el resto del bloque.
        assertEquals(1, playNextBlockSize(listOf("y", "b"), playNext))
        // Reordenado o quitado: la racha se corta.
        assertEquals(1, playNextBlockSize(listOf("x", "b", "y"), playNext))
        assertEquals(0, playNextBlockSize(listOf("b", "c"), playNext))
        assertEquals(0, playNextBlockSize(emptyList(), playNext))
        assertEquals(0, playNextBlockSize(listOf("x"), emptyList()))
    }

    @Test
    fun remainingPlayNextForgetsWhatAlreadyPlayed() {
        // Suena x: queda y.
        val afterX = remainingPlayNext(listOf("y", "b", "x"), listOf("x", "y"), "x")
        assertEquals(listOf("y"), afterX)
        // Suena y: no queda nada, y x al frente por su orden natural ya no cuenta como añadida.
        val afterY = remainingPlayNext(listOf("b", "x"), afterX, "y")
        assertEquals(emptyList(), afterY)
        assertEquals(0, playNextBlockSize(listOf("x", "c"), afterY))
    }

    @Test
    fun replacePendingInSessionKeepsPlayedAndCurrent() {
        val state = SessionQueueState(listOf("a", "b", "c", "d", "e"), currentIndex = 1)
        val updated = replacePendingInSession(state, listOf("e", "c"))
        assertEquals(listOf("a", "b", "e", "c"), updated.orderUris)
        assertEquals(1, updated.currentIndex)
        assertEquals(listOf("e", "c"), pendingUrisFromSession(updated))
    }

    @Test
    fun replacePendingInSessionWithEmptyLeavesOnlyHistory() {
        val state = SessionQueueState(listOf("a", "b", "c"), currentIndex = 0)
        assertEquals(listOf("a"), replacePendingInSession(state, emptyList()).orderUris)
    }

    @Test
    fun ensureSessionQueueBuildsFromCurrentAndPending() {
        val state = ensureSessionQueue(
            currentTrackUri = "b",
            pendingQueueUris = listOf("c", "d"),
            existing = null,
        )
        assertEquals(SessionQueueState(listOf("b", "c", "d"), 0), state)
    }

    @Test
    fun remainingPlayNextIgnoresNaturalCopyOfTheStartedTrack() {
        // x ya era la siguiente y se añadió otra vez: al sonar una, la otra no es parte del bloque.
        assertEquals(emptyList(), remainingPlayNext(listOf("x", "c"), listOf("x"), "x"))
    }

    @Test
    fun advanceSessionPrefersNextCopyOverEarlierOne() {
        val state = SessionQueueState(listOf("a", "b", "c", "a", "d"), currentIndex = 2)
        val updated = advanceSessionToTrack(state, "a")!!
        assertEquals(listOf("d"), pendingUrisFromSession(updated))
        // Repetir el aviso para la misma canción no mueve la posición.
        assertEquals(updated, advanceSessionToTrack(updated, "a"))
        // Hacia atrás sigue funcionando.
        assertEquals(2, advanceSessionToTrack(updated, "c")!!.currentIndex)
    }

    @Test
    fun advanceSessionToTrackUpdatesCurrentIndex() {
        val state = SessionQueueState(listOf("a", "b", "c", "d"), currentIndex = 0)
        val updated = advanceSessionToTrack(state, "c")
        assertEquals(2, updated?.currentIndex)
        // Pendientes = lo que viene después de la pista actual (no la incluye).
        assertEquals(listOf("d"), pendingUrisFromSession(updated!!))
    }

    @Test
    fun advanceSessionToLastTrackLeavesNothingPending() {
        val state = SessionQueueState(listOf("a", "b", "c"), currentIndex = 0)
        val updated = advanceSessionToTrack(state, "c")!!
        assertEquals(emptyList(), pendingUrisFromSession(updated))
    }

    @Test
    fun removeTrackFromSessionAdjustsCurrentIndex() {
        val state = SessionQueueState(listOf("a", "b", "c"), currentIndex = 2)
        val updated = removeTrackFromSession(state, "b")
        assertEquals(listOf("a", "c"), updated.orderUris)
        assertEquals(1, updated.currentIndex)
    }

    @Test
    fun removingCurrentTrackKeepsOnlyUnplayedPending() {
        val state = SessionQueueState(listOf("a", "b", "c", "d", "e"), currentIndex = 2)
        val updated = removeTrackFromSession(state, "c")
        assertEquals(listOf("d", "e"), pendingUrisFromSession(updated))
        // Borrado múltiple: la siguiente también desaparece.
        assertEquals(listOf("e"), pendingUrisFromSession(removeTrackFromSession(updated, "d")))
    }

    @Test
    fun removingFirstTrackWhileCurrentLeavesTheRestPending() {
        val updated = removeTrackFromSession(SessionQueueState(listOf("a", "b", "c"), 0), "a")
        assertEquals(listOf("b", "c"), pendingUrisFromSession(updated))
    }

    @Test
    fun ensureSessionQueueReturnsExistingWhenPresent() {
        val existing = SessionQueueState(listOf("a", "b"), 1)
        assertEquals(existing, ensureSessionQueue("z", listOf("q"), existing))
    }

    @Test
    fun ensureSessionQueueReturnsNullWithoutCurrentTrack() {
        assertNull(ensureSessionQueue(null, listOf("a"), null))
    }

    @Test
    fun naturalOrderKeepsSameSongsInListOrder() {
        fun track(uri: String) = DeviceTrack(uri.hashCode().toLong(), uri, uri, "", null, 0L)
        val (a, b, c, d) = listOf("a", "b", "c", "d").map(::track)
        val library = listOf(a, b, c, d)
        // La lista abierta contiene todo lo que sonaba: manda su orden.
        assertEquals(listOf(c, a), naturalOrderAfterShuffle(listOf(a, c, a), section = listOf(c, b, a), library = library))
        // Le falta alguna (p. ej. Favoritos abierto): orden de la biblioteca, sin adelantar b.
        assertEquals(listOf(a, b, c), naturalOrderAfterShuffle(listOf(c, a, b), section = listOf(b), library = library))
    }
}
