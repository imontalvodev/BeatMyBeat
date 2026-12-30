package com.imontalvodev.beatmybeat.ui.feature.player

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.File
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import org.json.JSONObject

internal const val LIST_ARTWORK_MAX_PX = 160
internal const val PLAYER_ARTWORK_MAX_PX = 512

internal enum class RepeatMode { OFF, LIST, ONE }

internal enum class PlayerSection { Songs, Favorites, Playlist }

internal enum class SortOption {
    NAME_ASC,
    NAME_DESC,
    NEWEST_FIRST,
    OLDEST_FIRST,
}

internal fun resolveTrackFromPlaybackMediaId(
    mediaId: String,
    tracks: List<DeviceTrack>,
): DeviceTrack? {
    if (mediaId.isBlank()) return null
    return tracks.firstOrNull { it.uri == mediaId }
        ?: mediaId.toLongOrNull()?.let { id -> tracks.firstOrNull { it.id == id } }
}

internal fun buildVisibleTracksForSection(
    deviceTracks: List<DeviceTrack>,
    favoriteIds: Set<Long>,
    playlists: List<PlayerViewModel.PlaylistEntity>,
    selectedPlaylistId: Long?,
    query: String,
    section: PlayerSection,
    sortOption: SortOption,
): List<DeviceTrack> {
    val trackById = deviceTracks.associateBy { it.id }
    val base = when (section) {
        PlayerSection.Songs -> deviceTracks
        PlayerSection.Favorites -> deviceTracks.filter { favoriteIds.contains(it.id) }
        PlayerSection.Playlist -> {
            val playlist = playlists.firstOrNull { it.id == selectedPlaylistId }
            if (playlist == null) emptyList()
            else playlist.songIds.mapNotNull { trackById[it] }
        }
    }
    val filtered = if (query.isBlank()) {
        base
    } else {
        val q = query.trim().lowercase()
        base.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                (it.album ?: "").lowercase().contains(q)
        }
    }
    return when (sortOption) {
        SortOption.NAME_ASC -> filtered.sortedBy { it.title.lowercase() }
        SortOption.NAME_DESC -> filtered.sortedByDescending { it.title.lowercase() }
        SortOption.NEWEST_FIRST -> filtered.sortedByDescending { it.dateAddedMs }
        SortOption.OLDEST_FIRST -> filtered.sortedBy { it.dateAddedMs }
    }
}

internal sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Ready(
        val lyrics: String,
        /** LRC guardado para sincronización futura con la posición de reproducción. */
        val syncedLrc: String? = null,
    ) : LyricsUiState
    data class Empty(val message: String) : LyricsUiState
}

internal data class TrackLyricsMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
)

/**
 * Metadatos para búsqueda de letras (LRCLIB usa álbum y duración).
 */
internal fun resolveTrackMetadata(track: com.imontalvodev.beatmybeat.ui.data.DeviceTrack): TrackLyricsMetadata {
    runCatching {
        val uri = android.net.Uri.parse(track.uri)
        val path = uri.path ?: return@runCatching null
        val audioFile = java.io.File(path)
        val metaFile = java.io.File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.meta.json")
        if (!metaFile.exists()) return@runCatching null
        val json = org.json.JSONObject(metaFile.readText())
        val t = json.optString("title").takeIf { it.isNotBlank() } ?: track.title
        val rawArtist = json.optString("artist").takeIf {
            it.isNotBlank() && !it.equals("unknown artist", ignoreCase = true)
        } ?: track.artist
        val album = json.optString("album").takeIf { it.isNotBlank() }
            ?: track.album.orEmpty()
        val durationMs = json.optString("durationMs").toLongOrNull()
            ?: json.optLong("durationMs", 0L).takeIf { it > 0L }
            ?: track.durationMs
        TrackLyricsMetadata(
            title = t,
            artist = com.imontalvodev.beatmybeat.shared.lyrics.extractPrimaryArtistForLyrics(rawArtist),
            album = album,
            durationMs = durationMs,
        )
    }.getOrNull()?.let { return it }
    return TrackLyricsMetadata(
        title = track.title,
        artist = com.imontalvodev.beatmybeat.shared.lyrics.extractPrimaryArtistForLyrics(track.artist),
        album = track.album.orEmpty(),
        durationMs = track.durationMs,
    )
}

/** Devuelve (title, artist) para compatibilidad con llamadas existentes. */
internal fun resolveTrackMeta(track: com.imontalvodev.beatmybeat.ui.data.DeviceTrack): Pair<String, String> {
    val m = resolveTrackMetadata(track)
    return Pair(m.title, m.artist)
}

internal fun String.toDisplayArtist(): String =
    com.imontalvodev.beatmybeat.shared.lyrics.formatArtistForDisplay(this).toTitleCaseSimple()

/**
 * Solo normaliza textos mal formateados (TODO MAYÚSCULAS o todo minúsculas). Si ya hay mezcla
 * se respeta tal cual: "AC/DC", "MGMT", "The xx" o "Pharrell Williams y Nile Rodgers" no deben
 * reescribirse. Los conectores (y, feat., the…) quedan en minúscula salvo al inicio.
 */
internal fun String.toTitleCaseSimple(): String {
    val trimmed = trim()
    if (trimmed.isEmpty()) return trimmed
    val letters = trimmed.filter { it.isLetter() }
    val isMixedCase = letters.any { it.isUpperCase() } && letters.any { it.isLowerCase() }
    if (isMixedCase) return trimmed
    // Una sola palabra en mayúsculas suele ser sigla o nombre artístico (MGMT, ABBA, AC/DC).
    if (letters.none { it.isLowerCase() } && trimmed.none { it.isWhitespace() }) return trimmed
    return trimmed
        .split(Regex("\\s+"))
        .mapIndexed { index, word ->
            val lower = word.lowercase()
            if (index > 0 && lower in TITLE_CASE_MINOR_WORDS) {
                lower
            } else {
                lower.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
            }
        }
        .joinToString(" ")
}

private val TITLE_CASE_MINOR_WORDS = setOf(
    "y", "e", "o", "u", "de", "del", "la", "el", "los", "las", "en", "con",
    "and", "or", "of", "the", "a", "an", "in", "on", "to", "vs", "vs.", "feat.", "ft.", "feat", "ft", "x",
)

internal fun formatMs(ms: Int): String {
    if (ms <= 0) return "0:00"
    val totalSec = ms / 1000
    val minutes = totalSec / 60
    val seconds = totalSec % 60
    return "%d:%02d".format(minutes, seconds)
}

