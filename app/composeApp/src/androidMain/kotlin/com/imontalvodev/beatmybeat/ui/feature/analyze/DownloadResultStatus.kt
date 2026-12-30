package com.imontalvodev.beatmybeat.ui.feature.analyze

/** Situación de una canción encontrada, para pintarla en la lista de resultados. */
internal enum class DownloadResultStatus {
    Available,
    Downloading,
    Queued,
    InLibrary,
}

/** Clave para comparar canciones ignorando mayúsculas, puntuación y espacios. */
internal fun songMatchKey(title: String, artist: String): String {
    fun clean(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    return "${clean(title)}|${clean(artist)}"
}

/**
 * Aproximación hecha en la interfaz: el servicio solo publica el título de la descarga activa y
 * cuántas esperan, no cuáles. Por eso «en cola» son las pedidas desde esta pantalla que todavía no
 * están en la biblioteca mientras quede alguna petición en espera.
 */
internal fun downloadResultStatus(
    videoId: String,
    title: String,
    artist: String,
    activeTitle: String?,
    queuedDownloads: Int,
    requestedVideoIds: Set<String>,
    libraryKeys: Set<String>,
): DownloadResultStatus = when {
    songMatchKey(title, artist) in libraryKeys -> DownloadResultStatus.InLibrary
    activeTitle != null && activeTitle.equals(title, ignoreCase = true) -> DownloadResultStatus.Downloading
    queuedDownloads > 0 && videoId in requestedVideoIds -> DownloadResultStatus.Queued
    else -> DownloadResultStatus.Available
}
