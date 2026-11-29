package com.imontalvodev.beatmybeat.playback

import org.json.JSONArray
import org.json.JSONObject

/**
 * Lectura (solo lectura) de favoritos y playlists con el MISMO formato que persiste
 * `PlayerViewModel` en las preferencias `beatmybeat_player_prefs`:
 * - `favorites_ids`: ids numéricos separados por comas.
 * - `playlists_json`: `{"playlists":[{"id","name","songIds":[...],"cover"?}]}`.
 * - `playlist_ids` (legado): ids separados por comas; el ViewModel los migra a una playlist
 *   "Mi Playlist" cuando no hay `playlists_json`. Aquí se replica esa lectura SIN escribir prefs.
 *
 * No toca la persistencia del ViewModel; si cambia allí, hay que reflejarlo aquí.
 */
object AutoPrefsParser {

    fun parseFavoriteIds(raw: String?): Set<Long> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    /**
     * Misma lógica que `PlayerViewModel.loadPlaylists`: sin JSON (nulo/en blanco) se intenta la
     * migración del formato legado [legacyRaw]; con JSON no válido, lista vacía.
     */
    fun parsePlaylists(raw: String?, legacyRaw: String? = null): List<AutoPlaylist> {
        if (raw.isNullOrBlank()) return legacyPlaylist(legacyRaw)
        return runCatching {
            val arr = JSONObject(raw).optJSONArray("playlists") ?: JSONArray()
            val list = mutableListOf<AutoPlaylist>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optLong("id", 0L)
                val name = obj.optString("name", "Playlist")
                val songIdsArr = obj.optJSONArray("songIds") ?: JSONArray()
                val songIds = mutableListOf<Long>()
                for (j in 0 until songIdsArr.length()) {
                    val v = songIdsArr.optLong(j, -1L)
                    if (v >= 0) songIds.add(v)
                }
                val cover = obj.optString("cover", "").takeIf { it.isNotBlank() }
                if (id > 0) list.add(AutoPlaylist(id = id, name = name, songIds = songIds, coverPath = cover))
            }
            list
        }.getOrDefault(emptyList())
    }

    /** Id sintético y estable para la playlist legada (el ViewModel usa la hora; aquí no se persiste). */
    const val LEGACY_PLAYLIST_ID = 1L
    const val LEGACY_PLAYLIST_NAME = "Mi Playlist"

    private fun legacyPlaylist(legacyRaw: String?): List<AutoPlaylist> {
        val ids = parseFavoriteIds(legacyRaw)
        if (ids.isEmpty()) return emptyList()
        return listOf(AutoPlaylist(LEGACY_PLAYLIST_ID, LEGACY_PLAYLIST_NAME, ids.toList()))
    }
}
