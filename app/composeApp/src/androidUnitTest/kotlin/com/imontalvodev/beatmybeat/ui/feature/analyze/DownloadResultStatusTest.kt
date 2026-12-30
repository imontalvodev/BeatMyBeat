package com.imontalvodev.beatmybeat.ui.feature.analyze

import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadResultStatusTest {
    private fun status(
        title: String = "Orilla",
        activeVideoId: String? = null,
        queued: Int = 0,
        requested: Set<String> = emptySet(),
        library: Set<String> = emptySet(),
    ) = downloadResultStatus("v1", title, "Marea Baja", activeVideoId, queued, requested, library)

    @Test
    fun `la clave ignora mayúsculas, puntuación y espacios`() {
        assertEquals(songMatchKey("Orilla (en directo)", "Marea Baja"), songMatchKey("orilla en directo", "MAREA  BAJA"))
    }

    @Test
    fun `la biblioteca manda sobre la descarga`() {
        assertEquals(
            DownloadResultStatus.InLibrary,
            status(activeVideoId = "v1", library = setOf(songMatchKey("Orilla", "Marea Baja"))),
        )
    }

    @Test
    fun `la descarga activa se reconoce por el vídeo y no por el título`() {
        assertEquals(DownloadResultStatus.Downloading, status(activeVideoId = "v1"))
        assertEquals(DownloadResultStatus.Queued, status(activeVideoId = "v2", queued = 1, requested = setOf("v1")))
    }

    @Test
    fun `en cola solo si se pidió y queda algo esperando`() {
        assertEquals(DownloadResultStatus.Queued, status(queued = 1, requested = setOf("v1")))
        assertEquals(DownloadResultStatus.Available, status(queued = 0, requested = setOf("v1")))
        assertEquals(DownloadResultStatus.Available, status(queued = 1))
    }
}
