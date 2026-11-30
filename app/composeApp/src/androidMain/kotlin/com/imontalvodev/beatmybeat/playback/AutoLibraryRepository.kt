package com.imontalvodev.beatmybeat.playback

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.data.MediaStoreScanner
import com.imontalvodev.beatmybeat.ui.feature.player.PlaybackQueueSnapshot
import com.imontalvodev.beatmybeat.ui.feature.player.resolvePlaybackQueueSnapshot
import kotlinx.coroutines.runBlocking
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** Cola guardada por la UI ya resuelta contra la biblioteca actual. */
data class AutoSavedQueue(
    val tracks: List<DeviceTrack>,
    val startIndex: Int,
    val positionMs: Long,
)

/**
 * Acceso de solo lectura a la biblioteca para Android Auto (fuera del ViewModel).
 *
 * Usa [MediaStoreScanner] y lee favoritos/playlists/cola guardada de las mismas
 * preferencias que `PlayerViewModel`. [tree] y [savedQueue] son BLOQUEANTES: llamar siempre desde
 * un hilo de fondo.
 *
 * Cachés independientes:
 * - Escaneo de MediaStore: [SCAN_TTL_MS]; si sale vacío (sin permiso, biblioteca aún sin indexar)
 *   solo [EMPTY_SCAN_TTL_MS], para reintentar pronto. El escaneo (lento, E/S) se hace FUERA del
 *   cerrojo del árbol y serializado con [scanLock]; el resultado se publica como instantánea
 *   inmutable (`@Volatile`).
 * - Árbol: se construye una vez por combinación (escaneo, preferencias, idioma). Los cambios en
 *   favoritos/playlists se detectan con un `OnSharedPreferenceChangeListener` (sin tomar el cerrojo,
 *   porque llega por el hilo principal); [release] lo desregistra.
 * - [lastTree] es una lectura NO bloqueante del último árbol construido: la usan los hilos binder
 *   del proveedor de carátulas, que nunca deben esperar a un escaneo.
 */
class AutoLibraryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val scanner = MediaStoreScanner(appContext)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Resultado inmutable de un escaneo. */
    private class ScanSnapshot(val tracks: List<DeviceTrack>, val atElapsed: Long, val generation: Int)

    /** Protege solo la construcción/caché del árbol (en memoria, sin E/S). */
    private val lock = Any()

    /** Serializa los escaneos (un único escaneo a la vez); nunca se mantiene junto con [lock]. */
    private val scanLock = Any()

    @Volatile
    private var snapshot: ScanSnapshot? = null
    private val scanCounter = AtomicInteger(0)

    @Volatile
    private var latestTree: AutoBrowseTree? = null

    private var cachedTree: AutoBrowseTree? = null
    private var treeScanGeneration = -1
    private var treePrefsVersion = -1
    private var treeLocaleTag: String? = null

    /** Se incrementa en cada cambio de las claves observadas (lo escribe el hilo principal). */
    private val prefsVersion = AtomicInteger(0)

    /** Referencia fuerte: SharedPreferences solo guarda los listeners con referencia débil. */
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key in WATCHED_KEYS) prefsVersion.incrementAndGet()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    /** Libera el listener; llamar desde `onDestroy` del servicio. */
    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
    }

    fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** Fuerza un nuevo escaneo en la próxima petición. */
    fun invalidate() {
        snapshot = null
    }

    /** Último árbol construido (puede estar caducado) o `null` si aún no hay; NUNCA bloquea ni escanea. */
    fun lastTree(): AutoBrowseTree? = latestTree

    /**
     * Bloqueante (puede escanear). Sin permiso de audio la biblioteca queda vacía (y se registra).
     * El escaneo ocurre antes de tomar el cerrojo del árbol.
     */
    fun tree(): AutoBrowseTree {
        val scan = scanSnapshot()
        synchronized(lock) {
            val tracks = scan.tracks
            val scanGeneration = scan.generation
            val version = prefsVersion.get()
            val localeTag = Locale.getDefault().toLanguageTag()
            // Otro hilo ya construyó el árbol con un escaneo más reciente: no retroceder.
            cachedTree?.let { if (treeScanGeneration > scanGeneration) return it }
            cachedTree?.let {
                if (treeScanGeneration == scanGeneration &&
                    treePrefsVersion == version &&
                    treeLocaleTag == localeTag
                ) {
                    return it
                }
            }
            val built = AutoBrowseTree(
                labels = labels(),
                tracks = tracks,
                favoriteIds = AutoPrefsParser.parseFavoriteIds(prefs.getString(PREF_FAVORITES, null)),
                playlists = AutoPrefsParser.parsePlaylists(
                    raw = prefs.getString(PREF_PLAYLISTS_JSON, null),
                    legacyRaw = prefs.getString(PREF_LEGACY_PLAYLIST_IDS, null),
                ),
            )
            cachedTree = built
            latestTree = built
            treeScanGeneration = scanGeneration
            treePrefsVersion = version
            treeLocaleTag = localeTag
            return built
        }
    }

    /** Bloqueante. Cola guardada por la UI resuelta contra la biblioteca; `null` si no hay. */
    fun savedQueue(): AutoSavedQueue? {
        val tracks = scanSnapshot().tracks
        val raw = prefs.getString(PREF_PLAYBACK_QUEUE_JSON, null)
        if (raw.isNullOrBlank()) return null
        val snapshot = PlaybackQueueSnapshot.fromJson(raw) ?: return null
        val resolved = resolvePlaybackQueueSnapshot(snapshot, tracks.associateBy { it.uri })
            ?: return null
        return AutoSavedQueue(
            tracks = resolved.tracks,
            startIndex = resolved.currentIndex,
            positionMs = resolved.positionMs,
        )
    }

    /** Instantánea vigente; si caducó, escanea (fuera de [lock]) y publica una nueva. */
    private fun scanSnapshot(): ScanSnapshot {
        current(SystemClock.elapsedRealtime())?.let { return it }
        synchronized(scanLock) {
            // Otro hilo pudo escanear mientras esperábamos el cerrojo.
            val now = SystemClock.elapsedRealtime()
            current(now)?.let { return it }
            val fresh = ScanSnapshot(scan(), SystemClock.elapsedRealtime(), scanCounter.incrementAndGet())
            snapshot = fresh
            return fresh
        }
    }

    private fun current(now: Long): ScanSnapshot? {
        val snap = snapshot ?: return null
        val ttl = if (snap.tracks.isEmpty()) EMPTY_SCAN_TTL_MS else SCAN_TTL_MS
        return snap.takeIf { now - it.atElapsed < ttl }
    }

    private fun scan(): List<DeviceTrack> {
        if (!hasAudioPermission()) {
            Logger.w(TAG, "Sin permiso de audio: biblioteca vacía para Android Auto")
            return emptyList()
        }
        return runCatching { runBlocking { scanner.scanAudio() } }
            .onFailure { Logger.e(TAG, "Fallo al escanear la biblioteca", it) }
            .getOrDefault(emptyList())
    }

    private fun labels() = AutoLabels(
        songs = appContext.getString(R.string.auto_browse_songs),
        favorites = appContext.getString(R.string.auto_browse_favorites),
        playlists = appContext.getString(R.string.auto_browse_playlists),
        recent = appContext.getString(R.string.auto_browse_recent),
        library = appContext.getString(R.string.auto_browse_library),
        albums = appContext.getString(R.string.auto_browse_albums),
        artists = appContext.getString(R.string.auto_browse_artists),
        shuffle = appContext.getString(R.string.auto_browse_shuffle),
    )

    private companion object {
        const val TAG = "AutoLibraryRepository"
        const val SCAN_TTL_MS = 30_000L
        const val EMPTY_SCAN_TTL_MS = 5_000L

        // Mismas claves que PlayerViewModel.
        const val PREFS_NAME = "beatmybeat_player_prefs"
        const val PREF_FAVORITES = "favorites_ids"
        const val PREF_PLAYLISTS_JSON = "playlists_json"
        const val PREF_LEGACY_PLAYLIST_IDS = "playlist_ids"
        const val PREF_PLAYBACK_QUEUE_JSON = "player_playback_queue_json"

        val WATCHED_KEYS = setOf(PREF_FAVORITES, PREF_PLAYLISTS_JSON, PREF_LEGACY_PLAYLIST_IDS)
    }
}
