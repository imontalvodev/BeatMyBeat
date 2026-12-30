package com.imontalvodev.beatmybeat.ui.feature.player

import com.imontalvodev.beatmybeat.ui.data.DeviceTrack

/** Canciones de una playlist, en su orden y sin repetir; ignora ids que ya no existen. */
internal fun playlistTracksForCovers(
    songIds: List<Long>,
    tracks: List<DeviceTrack>,
): List<DeviceTrack> {
    val byId = tracks.associateBy { it.id }
    return songIds.distinct().mapNotNull { byId[it] }
}

/**
 * Reúne las carátulas que se ofrecen como foto de playlist. Descarta las canciones sin carátula y
 * las repetidas: todas las de un mismo álbum suelen llevar la misma imagen.
 */
internal class SongCoverCollector {
    private val seen = HashSet<Pair<Int, Int>>()
    private val found = mutableListOf<DeviceTrack>()

    /** Canciones con carátula distinta, en el orden en que se añadieron. */
    val covers: List<DeviceTrack> get() = found.toList()

    /** Devuelve true si [artwork] aporta una carátula nueva. */
    fun add(track: DeviceTrack, artwork: ByteArray?): Boolean {
        if (artwork == null || artwork.isEmpty()) return false
        if (!seen.add(artwork.size to artwork.contentHashCode())) return false
        found += track
        return true
    }
}
