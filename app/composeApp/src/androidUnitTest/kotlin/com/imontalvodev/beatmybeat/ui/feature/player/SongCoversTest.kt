package com.imontalvodev.beatmybeat.ui.feature.player

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SongCoversTest {
    private fun track(id: Long) = DeviceTrack(id, "uri$id", "t$id", "a", null, 1_000L)

    @Test
    fun `respeta el orden de la playlist sin repetir ni incluir borradas`() {
        val tracks = listOf(track(1), track(2), track(3))
        assertEquals(
            listOf(3L, 1L),
            playlistTracksForCovers(listOf(3L, 9L, 1L, 3L), tracks).map { it.id },
        )
    }

    @Test
    fun `las canciones sin carátula no se ofrecen`() {
        val collector = SongCoverCollector()
        assertFalse(collector.add(track(1), null))
        assertFalse(collector.add(track(2), ByteArray(0)))
        assertEquals(emptyList(), collector.covers)
    }

    @Test
    fun `una carátula repetida se ofrece una sola vez`() {
        val collector = SongCoverCollector()
        assertTrue(collector.add(track(1), byteArrayOf(1, 2, 3)))
        assertFalse(collector.add(track(2), byteArrayOf(1, 2, 3)))
        assertTrue(collector.add(track(3), byteArrayOf(3, 2, 1)))
        assertEquals(listOf(1L, 3L), collector.covers.map { it.id })
    }
}
