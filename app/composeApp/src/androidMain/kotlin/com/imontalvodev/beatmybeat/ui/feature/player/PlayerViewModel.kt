package com.imontalvodev.beatmybeat.ui.feature.player

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.imontalvodev.beatmybeat.service.PlaybackService
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.data.MediaStoreScanner
import org.json.JSONArray
import org.json.JSONObject

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val scanner = MediaStoreScanner(app)

    private val prefs = app.getSharedPreferences("beatmybeat_player_prefs", Context.MODE_PRIVATE)

    private val _tracks = MutableStateFlow<List<DeviceTrack>>(emptyList())
    val tracks: StateFlow<List<DeviceTrack>> = _tracks.asStateFlow()

    private val _librarySyncing = MutableStateFlow(true)
    val librarySyncing: StateFlow<Boolean> = _librarySyncing.asStateFlow()

    /** Evita re-restaurar la cola al reentrar en PlayerScreen (remember se reinicia; el servicio no). */
    private val _queueUiHydrated = MutableStateFlow(false)
    val queueUiHydrated: StateFlow<Boolean> = _queueUiHydrated.asStateFlow()

    fun setQueueUiHydrated(hydrated: Boolean) {
        _queueUiHydrated.value = hydrated
    }

    // ids de favoritos persistidos
    private val _favoriteIds = MutableStateFlow<Set<Long>>(loadIdSet(PREF_FAVORITES))
    val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    data class PlaylistEntity(
        val id: Long,
        val name: String,
        val songIds: List<Long>, // admite duplicados (si el usuario los permite)
        /** Ruta de la foto personalizada (en filesDir); null = portada por defecto. */
        val coverPath: String? = null,
    )

    private val _playlists = MutableStateFlow<List<PlaylistEntity>>(loadPlaylists())
    val playlists: StateFlow<List<PlaylistEntity>> = _playlists.asStateFlow()

    sealed interface AddToPlaylistResult {
        data object Added : AddToPlaylistResult
        data class AlreadyExists(val occurrences: Int) : AddToPlaylistResult
    }

    sealed interface CreatePlaylistResult {
        data class Created(val id: Long) : CreatePlaylistResult
        data class AlreadyExists(val id: Long) : CreatePlaylistResult
    }

    sealed interface RenamePlaylistResult {
        data object Renamed : RenamePlaylistResult
        data class AlreadyExists(val id: Long) : RenamePlaylistResult
    }

    private var syncJob: Job? = null

    fun syncLibrary(auto: Boolean) {
        // Cancelar un sync anterior en curso: sin esto, dos syncLibrary solapados (auto-sync
        // inicial + pull-to-refresh) escriben _tracks/playlists desde corrutinas independientes y
        // la que termine última "gana", pudiendo pisar un escaneo más reciente con datos viejos.
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _librarySyncing.value = true
            try {
                val scanned = withContext(Dispatchers.IO) { scanner.scanAudio() }
                _tracks.value = scanned

                // Mantener playlists coherentes con el contenido real del teléfono. Sin permiso (o
                // con un escaneo vacío) no se sabe qué hay: limpiar entonces borraba todas.
                if (scanned.isNotEmpty() && canReadLibrary()) {
                    cleanupPlaylists(scanned.map { it.id }.toSet())
                }
            } finally {
                _librarySyncing.value = false
            }
        }
    }

    fun isFavorite(track: DeviceTrack): Boolean =
        _favoriteIds.value.contains(track.id)

    fun toggleFavorite(track: DeviceTrack) {
        val current = _favoriteIds.value.toMutableSet()
        if (current.contains(track.id)) {
            current.remove(track.id)
        } else {
            current.add(track.id)
        }
        _favoriteIds.value = current.toSet()
        saveIdSet(PREF_FAVORITES, _favoriteIds.value)
    }

    /**
     * Crea una playlist con nombre proporcionado.
     * Si ya existe una playlist con ese mismo nombre (case-insensitive), no crea otra.
     */
    fun createPlaylist(name: String): CreatePlaylistResult {
        val safeName = name.trim().ifBlank { "Playlist" }
        val normalized = safeName.lowercase()

        val existing = _playlists.value.firstOrNull { it.name.lowercase() == normalized }
        if (existing != null) {
            return CreatePlaylistResult.AlreadyExists(existing.id)
        }

        val id = System.currentTimeMillis()
        val updated = _playlists.value.toMutableList().apply {
            add(PlaylistEntity(id = id, name = safeName, songIds = emptyList()))
        }
        _playlists.value = updated
        savePlaylists(updated)
        return CreatePlaylistResult.Created(id)
    }

    /**
     * Añade una pista a una playlist.
     * - Si `allowDuplicate=false` y la canción ya existe, no se añade y se devuelve `AlreadyExists`.
     * - Si `allowDuplicate=true`, se permite duplicado (se añade siempre).
     */
    fun addToPlaylist(
        track: DeviceTrack,
        playlistId: Long,
        allowDuplicate: Boolean,
    ): AddToPlaylistResult {
        val current = _playlists.value
        val idx = current.indexOfFirst { it.id == playlistId }
        if (idx < 0) return AddToPlaylistResult.Added // playlist no encontrada: comportamiento seguro

        val playlist = current[idx]
        val occurrences = playlist.songIds.count { it == track.id }

        if (occurrences > 0 && !allowDuplicate) {
            return AddToPlaylistResult.AlreadyExists(occurrences = occurrences)
        }

        val newSongIds = playlist.songIds + track.id
        val updatedPlaylist = playlist.copy(songIds = newSongIds)
        val updated = current.toMutableList().apply {
            this[idx] = updatedPlaylist
        }

        _playlists.value = updated
        savePlaylists(updated)
        return AddToPlaylistResult.Added
    }

    fun deletePlaylist(playlistId: Long): Boolean {
        val updated = _playlists.value.filterNot { it.id == playlistId }
        if (updated.size == _playlists.value.size) return false
        PlaylistCovers.delete(_playlists.value.firstOrNull { it.id == playlistId }?.coverPath)
        _playlists.value = updated
        savePlaylists(updated)
        return true
    }

    /** Pone (o quita con null) la foto de una playlist y borra el archivo anterior. */
    fun setPlaylistCover(playlistId: Long, coverPath: String?) {
        val current = _playlists.value
        val idx = current.indexOfFirst { it.id == playlistId }
        if (idx < 0) {
            PlaylistCovers.delete(coverPath)
            return
        }
        val old = current[idx].coverPath
        if (old != coverPath) PlaylistCovers.delete(old)
        val updated = current.toMutableList().also { it[idx] = it[idx].copy(coverPath = coverPath) }
        _playlists.value = updated
        savePlaylists(updated)
    }

    /** Reordena las playlists (orden que se ve en la lista y en «Añadir a playlist»). */
    fun movePlaylist(from: Int, to: Int) {
        val updated = _playlists.value.movedItem(from, to)
        if (updated === _playlists.value) return
        _playlists.value = updated
        savePlaylists(updated)
    }

    fun renamePlaylist(playlistId: Long, newName: String): RenamePlaylistResult {
        val safeName = newName.trim().ifBlank { "Playlist" }
        val normalized = safeName.lowercase()

        // Evitar duplicados por nombre (case-insensitive)
        val existing = _playlists.value.firstOrNull {
            it.id != playlistId && it.name.lowercase() == normalized
        }
        if (existing != null) {
            return RenamePlaylistResult.AlreadyExists(existing.id)
        }

        val idx = _playlists.value.indexOfFirst { it.id == playlistId }
        if (idx < 0) return RenamePlaylistResult.Renamed

        val updated = _playlists.value.toMutableList().apply {
            this[idx] = this[idx].copy(name = safeName)
        }
        _playlists.value = updated
        savePlaylists(updated)
        return RenamePlaylistResult.Renamed
    }

    /**
     * Quita una canción de una playlist (no borra el archivo del teléfono).
     * @param removeAllOccurrences Si true elimina todas las apariciones; si false elimina una.
     */
    fun removeSongFromPlaylist(
        trackId: Long,
        playlistId: Long,
        removeAllOccurrences: Boolean = true,
    ): Boolean {
        val current = _playlists.value
        val idx = current.indexOfFirst { it.id == playlistId }
        if (idx < 0) return false

        val playlist = current[idx]
        val occurrences = playlist.songIds.filter { it == trackId }
        if (occurrences.isEmpty()) return false

        val newSongIds = if (removeAllOccurrences) {
            playlist.songIds.filterNot { it == trackId }
        } else {
            // Eliminar una sola aparición manteniendo el orden
            val out = mutableListOf<Long>()
            var removedOnce = false
            playlist.songIds.forEach { id ->
                if (!removedOnce && id == trackId) {
                    removedOnce = true
                } else {
                    out.add(id)
                }
            }
            out
        }

        val updatedPlaylist = playlist.copy(songIds = newSongIds)
        val updated = current.toMutableList().also { it[idx] = updatedPlaylist }
        _playlists.value = updated
        savePlaylists(updated)
        return true
    }

    /** El servicio de descargas también escribe playlists: sin esto se pisaban al guardar aquí. */
    private val playlistsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PREF_PLAYLISTS_JSON) _playlists.value = loadPlaylists()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(playlistsListener)
    }

    override fun onCleared() {
        prefs.unregisterOnSharedPreferenceChangeListener(playlistsListener)
    }

    private fun canReadLibrary(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            // API 24-28: la app pide WRITE, que incluye la lectura.
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        return permissions.any {
            ContextCompat.checkSelfPermission(getApplication(), it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun cleanupPlaylists(validTrackIds: Set<Long>) {
        val current = _playlists.value
        var changed = false
        val cleaned = current.map { p ->
            val filtered = p.songIds.filter { it in validTrackIds }
            if (filtered.size != p.songIds.size) changed = true
            p.copy(songIds = filtered)
        }
        if (changed) {
            _playlists.value = cleaned
            savePlaylists(cleaned)
        }
    }

    private fun loadIdSet(key: String): Set<Long> {
        val raw = prefs.getString(key, "") ?: ""
        if (raw.isBlank()) return emptySet()
        return raw.split(",")
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }

    private fun saveIdSet(key: String, values: Set<Long>) {
        val asString = values.joinToString(",")
        prefs.edit().putString(key, asString).apply()
    }

    private fun loadPlaylists(): List<PlaylistEntity> {
        val raw = prefs.getString(PREF_PLAYLISTS_JSON, null) ?: return migrateLegacyIfNeeded()
        if (raw.isBlank()) return migrateLegacyIfNeeded()

        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("playlists") ?: JSONArray()
            val list = mutableListOf<PlaylistEntity>()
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
                if (id > 0) list.add(PlaylistEntity(id = id, name = name, songIds = songIds, coverPath = cover))
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun migrateLegacyIfNeeded(): List<PlaylistEntity> {
        // Compatibilidad: antiguamente existía `playlist_ids` como set (sin duplicados).
        // Si no hay JSON nuevo, convertimos a una playlist única.
        val legacy = loadIdSet(PREF_PLAYLIST)
        if (legacy.isEmpty()) return emptyList()

        val id = System.currentTimeMillis()
        return listOf(PlaylistEntity(id = id, name = "Mi Playlist", songIds = legacy.toList()))
            .also { savePlaylists(it) }
    }

    private fun savePlaylists(playlists: List<PlaylistEntity>) {
        val root = JSONObject()
        val arr = JSONArray()
        playlists.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            val songIdsArr = JSONArray()
            p.songIds.forEach { songIdsArr.put(it) }
            obj.put("songIds", songIdsArr)
            p.coverPath?.let { obj.put("cover", it) }
            arr.put(obj)
        }
        root.put("playlists", arr)
        prefs.edit().putString(PREF_PLAYLISTS_JSON, root.toString()).apply()
    }

    // ── Persistencia de sección y ordenación del reproductor ───────────────
    fun saveSection(section: String) {
        prefs.edit().putString(PREF_SECTION, section).apply()
    }

    fun loadSection(): String = prefs.getString(PREF_SECTION, "songs") ?: "songs"

    fun saveSortOption(sort: String) {
        prefs.edit().putString(PREF_SORT, sort).apply()
    }

    fun loadSortOption(): String = prefs.getString(PREF_SORT, "name_asc") ?: "name_asc"

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    fun setShuffleEnabled(enabled: Boolean) {
        _shuffleEnabled.value = enabled
    }

    /**
     * Modo karaoke del reproductor expandido. Persiste entre canciones dentro de la sesión
     * (sobrevive a plegar el overlay y a cambios de configuración), pero no se guarda en
     * preferencias: al reabrir la app se vuelve al modo de escucha normal. La UI lo desactiva
     * sola si la pista actual no tiene letra sincronizada — ver ExpandedPlayerOverlay.
     */
    private val _karaokeMode = MutableStateFlow(false)
    val karaokeMode: StateFlow<Boolean> = _karaokeMode.asStateFlow()

    fun setKaraokeMode(enabled: Boolean) {
        _karaokeMode.value = enabled
    }

    /**
     * Ajuste de tono (semitonos) y velocidad del Modo Karaoke. Mismo ciclo de vida que
     * [karaokeMode]. Los valores se conservan al salir del modo — la UI aplica 1.0/1.0 al
     * player mientras el karaoke está apagado, así que salir del modo devuelve el audio
     * original sin perder el ajuste que el usuario ya había encontrado.
     */
    private val _karaokePitchSemitones = MutableStateFlow(KaraokeTuning.NEUTRAL_SEMITONES)
    val karaokePitchSemitones: StateFlow<Float> = _karaokePitchSemitones.asStateFlow()

    private val _karaokeSpeed = MutableStateFlow(KaraokeTuning.NEUTRAL_SPEED)
    val karaokeSpeed: StateFlow<Float> = _karaokeSpeed.asStateFlow()

    fun setKaraokePitchSemitones(semitones: Float) {
        _karaokePitchSemitones.value =
            semitones.coerceIn(KaraokeTuning.MIN_SEMITONES, KaraokeTuning.MAX_SEMITONES)
    }

    fun setKaraokeSpeed(speed: Float) {
        _karaokeSpeed.value =
            speed.coerceIn(PlaybackService.MIN_PLAYBACK_SPEED, PlaybackService.MAX_PLAYBACK_SPEED)
    }

    fun resetKaraokeTuning() {
        _karaokePitchSemitones.value = KaraokeTuning.NEUTRAL_SEMITONES
        _karaokeSpeed.value = KaraokeTuning.NEUTRAL_SPEED
    }

    // ── Cola de reproducción unificada (JSON) ───────────────────────────────

    fun loadPlaybackQueueSnapshot(): PlaybackQueueSnapshot? {
        val raw = prefs.getString(PREF_PLAYBACK_QUEUE_JSON, null)
        if (!raw.isNullOrBlank()) {
            return PlaybackQueueSnapshot.fromJson(raw)
        }
        return migrateLegacyQueueSnapshot()
    }

    fun savePlaybackQueueSnapshot(snapshot: PlaybackQueueSnapshot) {
        if (snapshot.isEmpty) {
            clearPlaybackQueueSnapshot()
            return
        }
        prefs.edit()
            .putString(PREF_PLAYBACK_QUEUE_JSON, snapshot.toJson().toString())
            .apply()
        removeLegacyQueueKeys()
    }

    fun clearPlaybackQueueSnapshot() {
        prefs.edit().remove(PREF_PLAYBACK_QUEUE_JSON).apply()
        removeLegacyQueueKeys()
    }

    /** Migra claves antiguas (pending/manual/shuffle) al modelo unificado si existían. */
    private fun migrateLegacyQueueSnapshot(): PlaybackQueueSnapshot? {
        val shuffleUris = loadUriListFromPrefs(PREF_SHUFFLE_ORDER_JSON)
        val shuffleIdx = prefs.getInt(PREF_SHUFFLE_INDEX, 0)
        val shuffleOn = prefs.getBoolean(PREF_SHUFFLE_ON, false)
        val pending = loadUriListFromPrefs(PREF_LAST_PENDING_QUEUE_URIS_JSON)
            .ifEmpty { loadUriListFromPrefs(PREF_MANUAL_QUEUE_URIS_JSON) }

        val orderUris = when {
            shuffleUris.isNotEmpty() -> shuffleUris
            pending.isNotEmpty() -> pending
            else -> return null
        }
        return PlaybackQueueSnapshot(
            orderUris = orderUris,
            currentIndex = if (shuffleUris.isNotEmpty()) shuffleIdx else 0,
            positionMs = 0L,
            shuffleOn = shuffleOn && shuffleUris.isNotEmpty(),
        ).also { savePlaybackQueueSnapshot(it) }
    }

    private fun removeLegacyQueueKeys() {
        prefs.edit()
            .remove(PREF_SHUFFLE_ON)
            .remove(PREF_SHUFFLE_ORDER_JSON)
            .remove(PREF_SHUFFLE_INDEX)
            .remove(PREF_MANUAL_QUEUE_URIS_JSON)
            .remove(PREF_LAST_PENDING_QUEUE_URIS_JSON)
            .apply()
    }

    private fun loadUriListFromPrefs(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREF_FAVORITES = "favorites_ids"
        // Legacy (migración)
        private const val PREF_PLAYLIST = "playlist_ids"
        private const val PREF_PLAYLISTS_JSON = "playlists_json"
        private const val PREF_SECTION = "player_section"
        private const val PREF_SORT = "player_sort"
        private const val PREF_PLAYBACK_QUEUE_JSON = "player_playback_queue_json"
        // Legacy (migración)
        private const val PREF_SHUFFLE_ON = "player_shuffle_on"
        private const val PREF_SHUFFLE_ORDER_JSON = "player_shuffle_order_uris"
        private const val PREF_SHUFFLE_INDEX = "player_shuffle_index"
        private const val PREF_MANUAL_QUEUE_URIS_JSON = "player_manual_queue_uris"
        private const val PREF_LAST_PENDING_QUEUE_URIS_JSON = "player_last_pending_queue_uris"
    }
}

