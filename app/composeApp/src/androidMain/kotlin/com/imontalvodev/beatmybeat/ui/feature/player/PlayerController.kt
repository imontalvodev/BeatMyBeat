package com.imontalvodev.beatmybeat.ui.feature.player

import android.graphics.Bitmap
import android.app.Activity
import android.app.RecoverableSecurityException
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import android.provider.MediaStore
import androidx.media3.common.Player
import java.io.File
import java.net.URLDecoder
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.shared.lyrics.LrcParser
import com.imontalvodev.beatmybeat.shared.lyrics.isLyricsNetworkFailure
import com.imontalvodev.beatmybeat.ui.network.LyricsCache
import com.imontalvodev.beatmybeat.ui.network.LyricsFetchCoordinator
import com.imontalvodev.beatmybeat.ui.network.LyricsFetcher
import com.imontalvodev.beatmybeat.ui.network.ArtworkCache
import com.imontalvodev.beatmybeat.ui.network.BitmapDecoding
import com.imontalvodev.beatmybeat.playback.LocalPlaybackService
import com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
import com.imontalvodev.beatmybeat.service.PlaybackService
import com.imontalvodev.beatmybeat.service.shouldShowPlaybackError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

internal class PlayerController(
    val state: PlayerUiState,
    val actions: PlayerActions,
)

/**
 * Estado y lógica de Biblioteca y del reproductor: cola, aleatorio, restauración, letras y
 * borrado. No pinta nada. Debe llamarse por encima del cambio de diseño.
 */
@Composable
internal fun rememberPlayerController(
    onNavigateToDownloader: () -> Unit,
    onImmersiveChange: (Boolean) -> Unit,
): PlayerController {
    val viewModel: PlayerViewModel = viewModel()
    val deviceTracks = viewModel.tracks.collectAsState().value
    val librarySyncing by viewModel.librarySyncing.collectAsState()
    val favoriteIds = viewModel.favoriteIds.collectAsState().value
    val playlists = viewModel.playlists.collectAsState().value
    val context = LocalContext.current
    val resources = LocalResources.current
    val uiScope = rememberCoroutineScope()
    fun showToast(message: String, long: Boolean = false) {
        Toast.makeText(
            context.applicationContext,
            message,
            if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
        ).show()
    }
    val audioPermission = remember {
        when {
            Build.VERSION.SDK_INT >= 33 -> Manifest.permission.READ_MEDIA_AUDIO
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> Manifest.permission.READ_EXTERNAL_STORAGE
            // API 24-28: las descargas se escriben como fichero en Music/BeatMyBeat/. WRITE incluye
            // READ (mismo grupo), así que un solo diálogo cubre biblioteca y descargas.
            else -> Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    // Audio y notificaciones van en una sola petición: Android descarta la segunda si se
    // lanzan dos a la vez ("Can request only one set of permissions at a time").
    val startupPermissions = remember {
        buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
    }
    val activity = LocalActivity.current
    fun canExplainAudioPermission(): Boolean =
        activity?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, audioPermission) } == true
    // Solo cuando lo pide el botón: si podía volver a preguntar antes de lanzarlo.
    var askedFromButton by rememberSaveable { mutableStateOf(false) }
    var couldExplainBefore by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { results ->
            val fromButton = askedFromButton
            askedFromButton = false
            val granted = results[audioPermission]
                ?: (ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
            hasAudioPermission = granted
            if (granted) {
                viewModel.syncLibrary(auto = true)
            } else if (fromButton && !couldExplainBefore && !canExplainAudioPermission()) {
                // Denegado para siempre: Android ya no muestra el diálogo. Solo queda Ajustes.
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            } else {
                showToast(
                    resources.getString(R.string.player_audio_permission_denied_snack),
                    long = true,
                )
                viewModel.syncLibrary(auto = true)
            }
        },
    )

    fun requestAudioPermission() {
        askedFromButton = true
        couldExplainBefore = canExplainAudioPermission()
        permissionLauncher.launch(arrayOf(audioPermission))
    }
    // Concedido desde Ajustes: al volver nadie avisa, hay que mirarlo.
    LifecycleResumeEffect(audioPermission) {
        if (!hasAudioPermission &&
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        ) {
            hasAudioPermission = true
            viewModel.syncLibrary(auto = true)
        }
        onPauseOrDispose {}
    }

    val queue = remember { mutableStateListOf<DeviceTrack>() }

    var currentTrack by remember { mutableStateOf<DeviceTrack?>(null) }
    var currentIndex by remember { mutableStateOf(-1) }

    // PlaybackService ligado en MainActivity: no se pierde al cambiar de pestaña ni en segundo plano.
    val boundService = LocalPlaybackService.current

    // Cola pendiente si el usuario pulsa play antes de que el servicio esté ligado.
    data class PendingPlay(
        val queueJson: String,
        val index: Int,
        val startPositionMs: Long = 0L,
        val autoPlay: Boolean = true,
        val shuffleEnabled: Boolean = false,
    )
    var pendingPlay by remember { mutableStateOf<PendingPlay?>(null) }

    data class PendingRestore(
        val queueJson: String,
        val startIndex: Int,
        val positionMs: Long,
        val shuffleOn: Boolean,
        val autoPlay: Boolean,
    )
    var pendingRestore by remember { mutableStateOf<PendingRestore?>(null) }

    LaunchedEffect(boundService, pendingPlay) {
        val svc = boundService ?: return@LaunchedEffect
        val pending = pendingPlay ?: return@LaunchedEffect
        svc.loadQueue(
            queueJson = pending.queueJson,
            startIndex = pending.index,
            startPositionMs = pending.startPositionMs,
            autoPlay = pending.autoPlay,
            shuffleEnabled = pending.shuffleEnabled,
        )
        pendingPlay = null
    }

    LaunchedEffect(boundService, pendingRestore) {
        val svc = boundService ?: return@LaunchedEffect
        val restore = pendingRestore ?: return@LaunchedEffect
        svc.loadQueue(
            queueJson = restore.queueJson,
            startIndex = restore.startIndex,
            startPositionMs = restore.positionMs,
            autoPlay = restore.autoPlay,
            shuffleEnabled = restore.shuffleOn,
        )
        pendingRestore = null
    }

    // ── Playback state: única fuente de verdad ──────────────────────────────
    // StateFlow del servicio: reactivo, sin polling, sin variables @Volatile.
    // La posición cambia varias veces por segundo: aquí no se lee nunca durante la composición,
    // solo dentro de lambdas y de `derivedStateOf`, para no recomponer la biblioteca en cada tick.
    val playbackStateState = PlaybackService.state.collectAsState()
    val isPlaying by remember { derivedStateOf { playbackStateState.value.isPlaying } }
    val playbackDurationMs by remember { derivedStateOf { playbackStateState.value.durationMs } }
    val playbackMediaId by remember { derivedStateOf { playbackStateState.value.currentMediaId } }
    val playbackTransitions by remember { derivedStateOf { playbackStateState.value.transitions } }

    // Errores de reproducción/cola del servicio: evento consumible (id único) para no repetir
    // el mismo toast en recomposiciones sucesivas.
    val playbackError by PlaybackService.playbackError.collectAsState()
    var lastShownErrorId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(playbackError) {
        val error = playbackError ?: return@LaunchedEffect
        if (!shouldShowPlaybackError(error.id, lastShownErrorId)) return@LaunchedEffect
        lastShownErrorId = error.id
        showToast(error.message, long = true)
    }

    // posición normalizada [0,1] que ve el Slider: mientras el usuario arrastra
    // usamos sliderDragPos; en cuanto suelta, el StateFlow vuelve a mandar.
    var sliderDragPos by remember { mutableStateOf<Float?>(null) }
    val progress = remember {
        derivedStateOf {
            val live = playbackStateState.value
            val drag = sliderDragPos
            PlaybackProgress(
                positionMs = live.positionMs,
                durationMs = live.durationMs,
                fraction = drag
                    ?: if (live.durationMs > 0) live.positionMs.toFloat() / live.durationMs else 0f,
                lyricsPositionMs = drag?.let { (it.coerceIn(0f, 1f) * live.durationMs).toLong() }
                    ?: live.positionMs,
            )
        }
    }

    var currentArtwork by remember { mutableStateOf<Bitmap?>(null) }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedSection by remember {
        mutableStateOf(
            when (viewModel.loadSection()) {
                "favorites" -> PlayerSection.Favorites
                "playlist"  -> PlayerSection.Playlist
                else        -> PlayerSection.Songs
            }
        )
    }
    // Guardado: girar el móvil recrea la actividad y no debe cerrar el reproductor, la letra ni la cola.
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    // Mini reproductor de otras pestañas: pide abrir el reproductor al llegar a Biblioteca.
    val expandRequested by PlayerExpandRequest.pending.collectAsState()
    LaunchedEffect(expandRequested, currentTrack) {
        if (expandRequested && currentTrack != null) {
            isExpanded = true
            PlayerExpandRequest.consume()
        }
    }
    var lyricsState by remember { mutableStateOf<LyricsUiState>(LyricsUiState.Idle) }
    // Mantener scroll independiente por pestaña para no perder posición al alternar.
    val songsListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val playlistListState = rememberLazyListState()

    val shuffleOn by viewModel.shuffleEnabled.collectAsState()
    val karaokeMode by viewModel.karaokeMode.collectAsState()
    val karaokePitchSemitones by viewModel.karaokePitchSemitones.collectAsState()
    val karaokeSpeed by viewModel.karaokeSpeed.collectAsState()
    var repeatMode by remember { mutableStateOf(RepeatMode.OFF) }
    var shuffleOrder by remember { mutableStateOf<List<DeviceTrack>>(emptyList()) }
    var shuffleIndex by remember { mutableStateOf(-1) }
    /** Cola de sesión: lista COMPLETA de la sesión y posición absoluta de la canción actual. */
    var sessionOrderUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var sessionOrderIndex by remember { mutableStateOf(0) }
    /** URIs añadidas con "Reproducir a continuación", en orden de inserción (cola FIFO). */
    var playNextUris by remember { mutableStateOf<List<String>>(emptyList()) }
    // Vive lo mismo que la cola de arriba. En el ViewModel sobrevivía a recrear la actividad: con la
    // música en pausa el servicio muere al girar, nadie recargaba la cola y se guardaba vacía.
    var queueSnapshotHydrated by remember { mutableStateOf(false) }

    fun currentSessionQueueState(): SessionQueueState? {
        if (sessionOrderUris.isEmpty()) return null
        return SessionQueueState(sessionOrderUris, sessionOrderIndex)
    }

    fun applySessionQueueState(state: SessionQueueState?) {
        if (state == null || state.orderUris.isEmpty()) {
            sessionOrderUris = emptyList()
            sessionOrderIndex = 0
            return
        }
        sessionOrderUris = state.orderUris
        sessionOrderIndex = state.currentIndex.coerceIn(-1, state.orderUris.lastIndex)
    }

    /** Refleja en la lista de sesión el orden actual de `queue` (tras reordenar o quitar). */
    fun syncSessionPendingFromQueue() {
        if (viewModel.shuffleEnabled.value) return
        val state = currentSessionQueueState() ?: return
        applySessionQueueState(replacePendingInSession(state, queue.map { it.uri }))
    }

    fun rebuildPendingQueueFromSession() {
        val state = currentSessionQueueState() ?: return
        val byUri = deviceTracks.associateBy { it.uri }
        queue.clear()
        resolvePendingTracks(pendingUrisFromSession(state), byUri).forEach { queue.add(it) }
    }

    fun ensureSessionQueueInitialized() {
        val ensured = ensureSessionQueue(
            currentTrackUri = currentTrack?.uri,
            pendingQueueUris = queue.map { it.uri },
            existing = currentSessionQueueState(),
        ) ?: return
        applySessionQueueState(ensured)
        rebuildPendingQueueFromSession()
    }

    fun syncQueueToServiceOnly() {
        val svc = boundService ?: return
        val shuffleActive = viewModel.shuffleEnabled.value
        val nextTracks = if (shuffleActive && shuffleOrder.isNotEmpty()) {
            shuffleOrder.drop((shuffleIndex + 1).coerceAtLeast(0))
        } else {
            queue.toList()
        }
        val arr = JSONArray()
        nextTracks.forEach { t ->
            val o = JSONObject()
            o.put("id", t.uri)
            o.put("uri", t.uri)
            o.put("title", t.title)
            o.put("artist", t.artist)
            arr.put(o)
        }
        svc.syncNextItems(arr.toString())
    }

    /** Borrado a la espera de que el usuario lo apruebe en el diálogo del sistema. */
    // URIs guardadas: la actividad puede recrearse con el diálogo de permiso del sistema abierto.
    var pendingDeleteUris by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    var retryDeleteUris by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    var approvedRetryTracks by remember { mutableStateOf<List<DeviceTrack>>(emptyList()) }
    var deleteConfirmTracks by remember { mutableStateOf<List<DeviceTrack>?>(null) }

    // Si el usuario está viendo el overlay expandido (letra),
    // el botón Atrás debe cerrar el overlay en vez de navegar fuera del player.
    BackHandler(enabled = isExpanded) {
        isExpanded = false
    }

    val currentOnImmersiveChange by rememberUpdatedState(onImmersiveChange)
    // Sin canciones no hay reproductor que mostrar: ocultar la barra dejaría la pantalla sin salida.
    val immersive = isExpanded && deviceTracks.isNotEmpty()
    LaunchedEffect(immersive) { currentOnImmersiveChange(immersive) }
    DisposableEffect(Unit) { onDispose { currentOnImmersiveChange(false) } }

    // Mantener el repeat del servicio (reproducción real) en sincronía con la UI.
    LaunchedEffect(boundService, repeatMode) {
        val player = boundService?.player ?: return@LaunchedEffect
        player.repeatMode = when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.LIST -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    /**
     * Aplica tono/velocidad al player. Fuera del Modo Karaoke se fuerzan los valores neutros:
     * el ajuste sigue guardado en el ViewModel, pero no debe teñir la escucha normal.
     * Depende de [boundService] para reaplicarse si el servicio muere y se vuelve a bindar.
     */
    LaunchedEffect(boundService, karaokeMode, karaokePitchSemitones, karaokeSpeed) {
        val svc = boundService ?: return@LaunchedEffect
        if (karaokeMode) {
            svc.setPlaybackTuning(
                speed = karaokeSpeed,
                pitch = KaraokeTuning.pitchRatio(karaokePitchSemitones),
            )
        } else {
            svc.setPlaybackTuning(
                speed = KaraokeTuning.NEUTRAL_SPEED,
                pitch = KaraokeTuning.NEUTRAL_PITCH,
            )
        }
    }

    var selectedPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var playlistDetailOpen by rememberSaveable { mutableStateOf(false) }
    var isSelectionModeActive by rememberSaveable { mutableStateOf(false) }
    /** URI (única por fichero); evita seleccionar dos filas con el mismo MediaStore id. */
    var selectedTrackUris by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    val selectionMode = isSelectionModeActive
    var sortOption by remember {
        mutableStateOf(
            when (viewModel.loadSortOption()) {
                "name_desc"    -> SortOption.NAME_DESC
                "newest_first" -> SortOption.NEWEST_FIRST
                "oldest_first" -> SortOption.OLDEST_FIRST
                else           -> SortOption.NAME_ASC
            }
        )
    }

    fun exitSelectionMode() {
        isSelectionModeActive = false
        selectedTrackUris = emptySet()
    }

    fun enterSelectionMode(trackUri: String) {
        isSelectionModeActive = true
        selectedTrackUris = setOf(trackUri)
    }

    fun toggleTrackSelection(trackUri: String) {
        if (!isSelectionModeActive) return
        selectedTrackUris = if (selectedTrackUris.contains(trackUri)) {
            selectedTrackUris - trackUri
        } else {
            selectedTrackUris + trackUri
        }
        if (selectedTrackUris.isEmpty()) {
            exitSelectionMode()
        }
    }

    fun clearTrackSelection() {
        exitSelectionMode()
    }

    LaunchedEffect(selectedTrackUris) {
        if (selectedTrackUris.isEmpty() && isSelectionModeActive) {
            isSelectionModeActive = false
        }
    }

    // Guardado: al girar, el efecto vuelve a lanzarse sin que el usuario haya cambiado de lista.
    val selectionScope = "$selectedSection|$selectedPlaylistId|$query"
    var lastSelectionScope by rememberSaveable { mutableStateOf(selectionScope) }
    LaunchedEffect(selectionScope) {
        if (lastSelectionScope != selectionScope) clearTrackSelection()
        lastSelectionScope = selectionScope
    }

    LaunchedEffect(selectedSection) {
        if (selectedSection != PlayerSection.Playlist) {
            playlistDetailOpen = false
        }
    }

    BackHandler(enabled = playlistDetailOpen && !isExpanded && !isSelectionModeActive) {
        playlistDetailOpen = false
    }

    BackHandler(enabled = isSelectionModeActive && !isExpanded) {
        clearTrackSelection()
    }

    LaunchedEffect(playlists) {
        if (playlists.isEmpty()) {
            selectedPlaylistId = null
            return@LaunchedEffect
        }
        val stillExists = selectedPlaylistId != null && playlists.any { it.id == selectedPlaylistId }
        if (!stillExists) {
            selectedPlaylistId = playlists.first().id
        }
    }

    // Persistir sección activa cada vez que cambia
    LaunchedEffect(selectedSection) {
        viewModel.saveSection(
            when (selectedSection) {
                PlayerSection.Songs     -> "songs"
                PlayerSection.Favorites -> "favorites"
                PlayerSection.Playlist  -> "playlist"
            }
        )
    }

    // Al reordenar la lista hay que volver arriba: LazyColumn mantiene anclado el primer elemento
    // visible por clave, y tras ordenar A-Z quedaba la lista desplazada con la primera fila oculta.
    var sortScrollSeen by remember { mutableStateOf(false) }
    LaunchedEffect(sortOption) {
        if (sortScrollSeen) {
            songsListState.scrollToItem(0)
            favoritesListState.scrollToItem(0)
            playlistListState.scrollToItem(0)
        }
        sortScrollSeen = true
    }

    // Persistir opción de ordenación cada vez que cambia
    LaunchedEffect(sortOption) {
        viewModel.saveSortOption(
            when (sortOption) {
                SortOption.NAME_ASC    -> "name_asc"
                SortOption.NAME_DESC   -> "name_desc"
                SortOption.NEWEST_FIRST -> "newest_first"
                SortOption.OLDEST_FIRST -> "oldest_first"
            }
        )
    }

    var queueSheetOpen by rememberSaveable { mutableStateOf(false) }
    var addToPlaylistDialogOpen by remember { mutableStateOf(false) }
    var addToPlaylistTracks by remember { mutableStateOf<List<DeviceTrack>>(emptyList()) }
    // Varias playlists a la vez: antes había que repetir el flujo una vez por playlist.
    var addToPlaylistSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var addToPlaylistNewName by remember { mutableStateOf("") }
    var addToPlaylistPickerExpanded by remember { mutableStateOf(false) }
    var addToPlaylistSearchQuery by remember { mutableStateOf("") }
    var creatingNewPlaylistInline by remember { mutableStateOf(false) }


    var playlistDeleteDialogId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Foto personalizada de playlist: el selector del sistema no pide permisos (Android 13+ lo da
    // el propio sistema; antes, un respaldo de Google Play services/GetContent).
    var coverTargetPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    val coverErrorText = stringResource(R.string.player_playlist_photo_error)
    val coverScope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val target = coverTargetPlaylistId
        coverTargetPlaylistId = null
        if (uri != null && target != null) {
            coverScope.launch {
                val path = PlaylistCovers.import(context, target, uri)
                if (path != null) viewModel.setPlaylistCover(target, path)
                else showToast(coverErrorText)
            }
        }
    }
    fun requestPlaylistCover(id: Long) {
        coverTargetPlaylistId = id
        photoPicker.launch(
            androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    // Selector de foto: galería, portada de una canción de la lista o quitar.
    var photoPickerPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var songCovers by remember { mutableStateOf<List<DeviceTrack>>(emptyList()) }
    var loadingSongCovers by remember { mutableStateOf(false) }
    fun closePhotoPicker() {
        photoPickerPlaylistId = null
    }

    var playlistRenameDialogId by rememberSaveable { mutableStateOf<Long?>(null) }
    var playlistRenameNewName by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = granted
        if (startupPermissions.isNotEmpty()) {
            permissionLauncher.launch(startupPermissions)
        } else {
            viewModel.syncLibrary(auto = true)
        }
    }

    val sleepTimer by PlaybackService.sleepTimer.collectAsState()

    // Sin canciones no se montan los efectos de reproducción, cola ni borrado.
    if (deviceTracks.isEmpty()) {
        return PlayerController(
            state = emptyLibraryState(
                hasAudioPermission = hasAudioPermission,
                syncing = librarySyncing,
                songsListState = songsListState,
                favoritesListState = favoritesListState,
                playlistListState = playlistListState,
                progress = progress,
            ),
            actions = emptyLibraryActions(
                requestAudioPermission = ::requestAudioPermission,
                openDownloader = onNavigateToDownloader,
            ),
        )
    }

    // Cargar carátula: primero tags embebidos, luego .meta.json con artworkBase64
    LaunchedEffect(currentTrack?.uri) {
        val track = currentTrack
        if (track == null) {
            currentArtwork = null
            return@LaunchedEffect
        }
        currentArtwork = null

        val cached = ArtworkCache.get(track.uri, PLAYER_ARTWORK_MAX_PX)
        if (cached != null && !cached.isRecycled) {
            currentArtwork = cached
            return@LaunchedEffect
        }

        val loaded = withContext(Dispatchers.IO) {
            val bytes = com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
                .resolveArtworkBytes(context, track.uri)
            if (bytes != null && bytes.isNotEmpty()) {
                return@withContext BitmapDecoding.decodeSampled(bytes, PLAYER_ARTWORK_MAX_PX)
            }
            null
        }

        if (currentTrack?.uri != track.uri) return@LaunchedEffect
        currentArtwork = loaded
        if (loaded != null) ArtworkCache.put(track.uri, PLAYER_ARTWORK_MAX_PX, loaded)
    }

    // Letras: solo caché local (offline-first). Se rellenan al descargar.
    /** URIs de pistas con descarga de letra en curso (independiente de la pista actual). */
    var lyricsDownloadingUris by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(currentTrack?.id, lyricsDownloadingUris) {
        val t = currentTrack ?: run {
            lyricsState = LyricsUiState.Empty(
                resources.getString(R.string.player_lyrics_select_song),
            )
            return@LaunchedEffect
        }

        // Leer título y artista reales desde .meta.json si existen
        val (title, artist) = withContext(Dispatchers.IO) {
            resolveTrackMeta(t)
        }

        fun isUnknown(s: String): Boolean =
            s.equals("unknown", ignoreCase = true) ||
                s.equals("unknown artist", ignoreCase = true) ||
                s.isBlank()

        if (isUnknown(title) || isUnknown(artist)) {
            lyricsState = LyricsUiState.Empty(
                resources.getString(R.string.player_lyrics_unavailable),
            )
            return@LaunchedEffect
        }

        val cachedEntry = withContext(Dispatchers.IO) {
            LyricsCache.getEntry(context, title, artist)
        }
        if (cachedEntry?.instrumental == true) {
            lyricsState = LyricsUiState.Empty(resources.getString(R.string.player_lyrics_instrumental))
            return@LaunchedEffect
        }
        if (cachedEntry != null && cachedEntry.hasAnyLyrics()) {
            lyricsState = LyricsUiState.Ready(
                lyrics = cachedEntry.displayPlain(),
                syncedLrc = cachedEntry.syncedLrc,
            )
            return@LaunchedEffect
        }
        lyricsState = if (t.uri in lyricsDownloadingUris) {
            LyricsUiState.Loading
        } else {
            LyricsUiState.Empty(
                resources.getString(R.string.player_lyrics_none_hint),
            )
        }
    }

    fun sanitizeTitle(input: String): String {
        return input
            .replace(Regex("\\s*[\\(\\[].*?[\\)\\]]\\s*"), " ")
            .replace(Regex("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b.*$"), " ")
            .replace(Regex("(?i)\\b(remastered|remaster|official|audio|video|videolyrics|lyrics|live|prod\\.?|produced)\\b"), " ")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun titleFromUri(uri: String): String {
        val rawName = runCatching {
            val parsed = Uri.parse(uri)
            val path = parsed.lastPathSegment ?: return@runCatching ""
            URLDecoder.decode(path, "UTF-8")
        }.getOrElse { "" }
        if (rawName.isBlank()) return ""
        return rawName
            .replace(Regex("\\.[A-Za-z0-9]{2,5}$"), "")
            .replace(Regex("_"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun isUnknown(s: String): Boolean =
        s.equals("unknown", ignoreCase = true) ||
            s.equals("unknown artist", ignoreCase = true) ||
            s.isBlank()

    fun lyricsSearchKeys(
        track: DeviceTrack,
        meta: TrackLyricsMetadata,
    ): Pair<List<String>, List<String>> {
        val uriTitle = titleFromUri(track.uri)
        val metaPair = resolveTrackMeta(track)
        val titles = listOf(
            meta.title.trim(),
            sanitizeTitle(meta.title),
            metaPair.first.trim(),
            uriTitle,
            sanitizeTitle(uriTitle),
            track.title.trim(),
        ).distinct().filter { it.isNotBlank() }
        val artists = com.imontalvodev.beatmybeat.shared.lyrics.buildLyricsArtistCandidates(
            meta.artist,
            listOf(track.artist.trim(), metaPair.second.trim()),
        )
        return titles to artists
    }

    suspend fun clearLyricsCacheForTrack(track: DeviceTrack) {
        val meta = resolveTrackMetadata(track)
        val (titles, artists) = lyricsSearchKeys(track, meta)
        LyricsCache.removeAll(context, titles, artists)
    }

    fun downloadLyricsIfNeeded(track: DeviceTrack, forceRefresh: Boolean = false) {
        if (track.uri in lyricsDownloadingUris) return

        lyricsDownloadingUris = lyricsDownloadingUris + track.uri
        if (currentTrack?.uri == track.uri) {
            lyricsState = LyricsUiState.Loading
        }

        uiScope.launch {
            try {
                val meta = withContext(Dispatchers.IO) { resolveTrackMetadata(track) }

                if (isUnknown(meta.title) || isUnknown(meta.artist)) {
                    if (currentTrack?.uri == track.uri) {
                        lyricsState = LyricsUiState.Empty(
                            resources.getString(R.string.player_lyrics_unavailable),
                        )
                    }
                    return@launch
                }

                val uriTitle = titleFromUri(track.uri)
                val titleCandidates = listOf(
                    meta.title.trim(),
                    sanitizeTitle(meta.title),
                    uriTitle,
                    sanitizeTitle(uriTitle),
                ).distinct().filter { it.isNotBlank() }
                val artistCandidates = listOf(
                    track.artist.trim(),
                    meta.artist.trim(),
                ).distinct().filter { it.isNotBlank() }

                val effectiveDurationMs = when {
                    meta.durationMs > 0L -> meta.durationMs
                    currentTrack?.uri == track.uri && playbackDurationMs > 0L -> playbackDurationMs
                    else -> 0L
                }

                if (forceRefresh) {
                    withContext(Dispatchers.IO) { clearLyricsCacheForTrack(track) }
                }
                val res = LyricsFetchCoordinator.fetch(
                    context,
                    LyricsFetcher.Request(
                        title = meta.title,
                        artist = meta.artist,
                        album = meta.album,
                        durationMs = effectiveDurationMs,
                        titleCandidates = titleCandidates,
                        artistCandidates = artistCandidates,
                    ),
                    skipCache = forceRefresh,
                )

                if (currentTrack?.uri == track.uri) {
                    if (res.success && res.lyrics.isNotBlank()) {
                        lyricsState = LyricsUiState.Ready(
                            lyrics = res.lyrics,
                            syncedLrc = res.syncedLrc,
                        )
                    } else {
                        // Un fallo de red no es lo mismo que "esta canción no tiene letra":
                        // en el primer caso reintentar sirve de algo, en el segundo no.
                        val message = when {
                            res.isInstrumental -> R.string.player_lyrics_instrumental
                            isLyricsNetworkFailure(res.error) -> R.string.player_lyrics_network_error
                            else -> R.string.player_lyrics_unavailable
                        }
                        lyricsState = LyricsUiState.Empty(resources.getString(message))
                    }
                }
            } finally {
                lyricsDownloadingUris = lyricsDownloadingUris - track.uri
            }
        }
    }

    fun deleteLyricsForTrack(track: DeviceTrack) {
        if (track.uri in lyricsDownloadingUris) return
        uiScope.launch {
            withContext(Dispatchers.IO) { clearLyricsCacheForTrack(track) }
            lyricsState = LyricsUiState.Empty(
                resources.getString(R.string.player_lyrics_none_hint),
            )
            showToast(resources.getString(R.string.player_lyrics_deleted))
        }
    }

    val cannotPlayFileText = stringResource(R.string.player_error_cannot_play_file)
    val songDeletedText = stringResource(R.string.player_song_deleted)
    val deleteCancelledText = stringResource(R.string.player_delete_cancelled)
    val queueAddedText = stringResource(R.string.player_added_to_queue_end)
    val playNextAddedText = stringResource(R.string.player_play_next_added)

    val visibleTracks = remember(
        deviceTracks,
        favoriteIds,
        playlists,
        selectedPlaylistId,
        query,
        selectedSection,
        sortOption,
    ) {
        buildVisibleTracksForSection(
            deviceTracks,
            favoriteIds,
            playlists,
            selectedPlaylistId,
            query,
            selectedSection,
            sortOption,
        )
    }

    /**
     * Pool de reproducción según el contexto actual: pestaña (canciones / favoritos / playlist),
     * búsqueda y ordenación. Una entrada por URI.
     */
    val playbackPoolTracks = remember(visibleTracks) {
        visibleTracks.distinctBy { it.uri }
    }

    /** Posición de [track] en [shuffleOrder], que puede tenerlo repetido; -1 si no está. */
    fun shufflePositionOf(track: DeviceTrack): Int =
        advanceSessionToTrack(SessionQueueState(shuffleOrder.map { it.uri }, shuffleIndex), track.uri)
            ?.currentIndex ?: -1

    fun playbackQueueTotalCount(): Int {
        if (shuffleOn && shuffleOrder.isNotEmpty()) {
            // Derivar la posición actual desde currentTrack para que el conteo sea siempre
            // reactivo: cuántas canciones quedan (incluyendo la actual) en el orden aleatorio.
            val ct = currentTrack
            val pos = if (ct != null) {
                shufflePositionOf(ct).takeIf { it >= 0 } ?: shuffleIndex
            } else shuffleIndex
            return (shuffleOrder.size - pos.coerceAtLeast(0)).coerceAtLeast(if (ct != null) 1 else 0)
        }
        return (if (currentTrack != null) 1 else 0) + queue.size
    }

    /**
     * Pool de shuffle = [playbackPoolTracks] (lista visible con filtros activos).
     * [shuffleOrder] es una permutación única de ese pool; [queue] espeja siempre
     * lo pendiente: shuffleOrder.drop(shuffleIndex + 1).
     */
    fun refreshShuffleQueueMirror() {
        if (!viewModel.shuffleEnabled.value || shuffleOrder.isEmpty()) return
        queue.clear()
        queue.addAll(shuffleOrder.drop((shuffleIndex + 1).coerceAtLeast(0)))
    }

    /**
     * Nueva permutación aleatoria del pool [playbackPoolTracks].
     * Si hay [playbackAnchor] o [currentTrack], se coloca en el índice 0 para que
     * ExoPlayer y la UI reciban TODAS las canciones pendientes (no solo las posteriores
     * a una posición aleatoria en el orden barajado).
     */
    fun rebuildShuffleOrderFromPool(
        playbackAnchor: DeviceTrack? = null,
        pool: List<DeviceTrack> = playbackPoolTracks,
    ) {
        if (!viewModel.shuffleEnabled.value) return
        val base = pool.toMutableList()
        val anchor = playbackAnchor ?: currentTrack
        anchor?.let { a ->
            if (base.none { it.uri == a.uri }) base.add(a)
        }
        if (base.isEmpty()) {
            shuffleOrder = emptyList()
            shuffleIndex = -1
            queue.clear()
            syncQueueToServiceOnly()
            return
        }
        var order = base.shuffled(Random(System.currentTimeMillis()))
        if (anchor != null) {
            val anchorIdx = order.indexOfFirst { it.uri == anchor.uri }
            if (anchorIdx > 0) {
                order = listOf(order[anchorIdx]) + order.drop(anchorIdx + 1) + order.take(anchorIdx)
            }
        }
        shuffleOrder = order
        shuffleIndex = if (shuffleOrder.isEmpty()) -1 else 0
        refreshShuffleQueueMirror()
        syncQueueToServiceOnly()
    }

    fun buildPlaybackSnapshot(positionMs: Long = playbackStateState.value.positionMs): PlaybackQueueSnapshot? {
        val shuffleActive = viewModel.shuffleEnabled.value
        val orderUris: List<String>
        val currentIndex: Int
        if (shuffleActive && shuffleOrder.isNotEmpty()) {
            orderUris = shuffleOrder.map { it.uri }
            currentIndex = shuffleIndex.coerceIn(0, shuffleOrder.lastIndex)
        } else if (sessionOrderUris.isNotEmpty()) {
            // Índice absoluto en la lista completa de sesión: al restaurar se reanuda
            // exactamente aquí y continúa hacia los siguientes (sessionOrderIndex+1, +2…).
            orderUris = sessionOrderUris
            currentIndex = sessionOrderIndex.coerceIn(0, sessionOrderUris.lastIndex)
        } else {
            val current = currentTrack
            if (current == null && queue.isEmpty()) return null
            orderUris = buildList {
                current?.let { add(it.uri) }
                addAll(queue.map { it.uri })
            }
            currentIndex = 0
        }
        if (orderUris.isEmpty()) return null
        return PlaybackQueueSnapshot(
            orderUris = orderUris,
            currentIndex = currentIndex,
            positionMs = positionMs.coerceAtLeast(0L),
            shuffleOn = shuffleActive,
        )
    }

    fun persistPlaybackSnapshot(positionMs: Long = playbackStateState.value.positionMs) {
        if (!queueSnapshotHydrated) return
        // Estado inconsistente (p. ej. remember recién reiniciado): no pisar el JSON completo.
        if (viewModel.shuffleEnabled.value && shuffleOrder.isEmpty() && queue.isEmpty()) return
        val snapshot = buildPlaybackSnapshot(positionMs)
        if (snapshot == null) {
            viewModel.clearPlaybackQueueSnapshot()
        } else {
            viewModel.savePlaybackQueueSnapshot(snapshot)
        }
    }

    fun syncQueueToService(persist: Boolean = true) {
        syncQueueToServiceOnly()
        if (persist) persistPlaybackSnapshot()
    }

    /**
     * Inserta tras la pista actual y tras lo ya añadido con "a continuación" (orden FIFO:
     * lo primero que se añade es lo primero que suena).
     * Con shuffle: muta [shuffleOrder]; si no: cabeza de [queue] (espejo de lo pendiente).
     */
    fun insertTracksPlayNext(tracks: List<DeviceTrack>) {
        if (tracks.isEmpty()) return
        val shuffleActive = viewModel.shuffleEnabled.value
        // `queue` espeja siempre los pendientes, así que sirve para medir el bloque previo.
        val pendingBefore = queue.map { it.uri }
        val blockOffset = playNextBlockSize(pendingBefore, playNextUris)
        if (shuffleActive && shuffleOrder.isNotEmpty() && shuffleIndex >= 0) {
            val mutable = shuffleOrder.toMutableList()
            var insertAt = (shuffleIndex + 1 + blockOffset).coerceAtMost(mutable.size)
            tracks.forEach { t ->
                mutable.add(insertAt, t)
                insertAt++
            }
            shuffleOrder = mutable
            refreshShuffleQueueMirror()
        } else if (currentTrack != null) {
            ensureSessionQueueInitialized()
            val updated = insertTracksPlayNextInSession(
                state = currentSessionQueueState() ?: return,
                trackUris = tracks.map { it.uri },
                blockOffset = blockOffset,
            )
            applySessionQueueState(updated)
            rebuildPendingQueueFromSession()
        } else {
            queue.addAll(blockOffset.coerceAtMost(queue.size), tracks)
        }
        playNextUris = pendingBefore.take(blockOffset) + tracks.map { it.uri }
        syncQueueToService()
    }

    fun appendTracksToQueue(tracks: List<DeviceTrack>) {
        if (tracks.isEmpty()) return
        val shuffleActive = viewModel.shuffleEnabled.value
        if (shuffleActive && shuffleOrder.isNotEmpty() && shuffleIndex >= 0) {
            shuffleOrder = shuffleOrder + tracks
            refreshShuffleQueueMirror()
        } else if (currentTrack != null) {
            ensureSessionQueueInitialized()
            val updated = appendTracksToSession(
                state = currentSessionQueueState() ?: return,
                trackUris = tracks.map { it.uri },
            )
            applySessionQueueState(updated)
            rebuildPendingQueueFromSession()
        } else {
            queue.addAll(tracks)
        }
        syncQueueToService()
    }

    fun applyResolvedPlaybackQueue(resolved: ResolvedPlaybackQueue) {
        viewModel.setShuffleEnabled(resolved.shuffleOn)
        if (resolved.shuffleOn) {
            shuffleOrder = resolved.tracks
            shuffleIndex = resolved.currentIndex
            sessionOrderUris = emptyList()
            sessionOrderIndex = 0
            refreshShuffleQueueMirror()
        } else {
            shuffleOrder = emptyList()
            shuffleIndex = -1
            // Restaurar la lista completa y el índice absoluto tal como se guardaron.
            sessionOrderUris = resolved.tracks.map { it.uri }
            sessionOrderIndex = resolved.currentIndex
            queue.clear()
            queue.addAll(resolved.tracks.drop(resolved.currentIndex + 1))
        }
        currentTrack = resolved.tracks.getOrNull(resolved.currentIndex)
        currentIndex = currentTrack?.let { t ->
            deviceTracks.indexOfFirst { it.uri == t.uri }.takeIf { it >= 0 }
                ?: deviceTracks.indexOfFirst { it.id == t.id }
        } ?: -1
    }

    fun clearPlaybackQueueState(keepCurrentInShuffle: Boolean = false) {
        if (keepCurrentInShuffle && shuffleOn && shuffleIndex in shuffleOrder.indices) {
            shuffleOrder = listOf(shuffleOrder[shuffleIndex])
            shuffleIndex = 0
            refreshShuffleQueueMirror()
        } else {
            queue.clear()
            shuffleOrder = emptyList()
            shuffleIndex = -1
        }
        sessionOrderUris = emptyList()
        sessionOrderIndex = 0
        playNextUris = emptyList()
        syncQueueToService(persist = false)
        persistPlaybackSnapshot()
    }

    // Ojo: una sola lambda. `rememberUpdatedState { { … } }` guardaba una lambda que devolvía
    // otra y `persistOnPause()` nunca llegaba a ejecutar el guardado.
    val persistOnPause by rememberUpdatedState<() -> Unit> {
        if (queueSnapshotHydrated) {
            persistPlaybackSnapshot(PlaybackService.state.value.positionMs)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                persistOnPause()
                // Al girar también se pausa, y ahí la selección se conserva.
                if (activity?.isChangingConfigurations != true) clearTrackSelection()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (activity?.isChangingConfigurations != true) clearTrackSelection()
        }
    }

    // Restaurar cola al reentrar en el reproductor sin interrumpir lo que ya suena en el servicio.
    LaunchedEffect(deviceTracks, librarySyncing, boundService) {
        val svc = boundService ?: return@LaunchedEffect
        if (deviceTracks.isEmpty()) return@LaunchedEffect

        val player = svc.player
        val serviceMediaId = player.currentMediaItem?.mediaId
            ?.takeIf { it.isNotBlank() }
            ?: PlaybackService.state.value.currentMediaId
        val serviceHasQueue = player.mediaItemCount > 0 && serviceMediaId.isNotBlank()
        val uiQueueEmpty = shuffleOrder.isEmpty() && queue.isEmpty()

        fun hydrateUiFromSnapshot(): Boolean {
            val snapshot = viewModel.loadPlaybackQueueSnapshot() ?: return false
            val resolved = resolvePlaybackQueueSnapshot(
                snapshot,
                deviceTracks.associateBy { it.uri },
            ) ?: return false
            applyResolvedPlaybackQueue(resolved)
            syncQueueToService(persist = false)
            return true
        }

        if (queueSnapshotHydrated) return@LaunchedEffect
        if (!uiQueueEmpty) {
            queueSnapshotHydrated = true
            return@LaunchedEffect
        }

        if (serviceHasQueue) {
            if (!hydrateUiFromSnapshot()) {
                resolveTrackFromPlaybackMediaId(serviceMediaId, deviceTracks)?.let { track ->
                    currentTrack = track
                    currentIndex = deviceTracks.indexOfFirst { it.uri == track.uri }.takeIf { it >= 0 }
                        ?: deviceTracks.indexOfFirst { it.id == track.id }
                }
            }
            queueSnapshotHydrated = true
            return@LaunchedEffect
        }

        val snapshot = viewModel.loadPlaybackQueueSnapshot()
        if (snapshot == null) {
            queueSnapshotHydrated = true
            return@LaunchedEffect
        }

        val resolved = resolvePlaybackQueueSnapshot(
            snapshot,
            deviceTracks.associateBy { it.uri },
        )
        if (resolved == null) {
            if (librarySyncing) return@LaunchedEffect
            viewModel.clearPlaybackQueueSnapshot()
            queueSnapshotHydrated = true
            return@LaunchedEffect
        }

        applyResolvedPlaybackQueue(resolved)
        syncQueueToService(persist = false)

        val current = resolved.tracks.getOrNull(resolved.currentIndex)
        if (current != null) {
            val shouldAutoPlay = player.playWhenReady || PlaybackService.state.value.isPlaying
            pendingRestore = PendingRestore(
                queueJson = resolved.tracks.toQueueJsonArray().toString(),
                startIndex = resolved.currentIndex,
                positionMs = resolved.positionMs,
                shuffleOn = resolved.shuffleOn,
                autoPlay = shouldAutoPlay,
            )
        }
        queueSnapshotHydrated = true
    }

    val playbackPersistenceKey = buildString {
        append(shuffleOn)
        append('|')
        if (shuffleOn && shuffleOrder.isNotEmpty()) {
            append(shuffleOrder.joinToString("\u0001") { it.uri })
            append('|')
            append(shuffleIndex)
        } else if (sessionOrderUris.isNotEmpty()) {
            // Sólo necesitamos que cambie cuando avanza la posición en la lista.
            append(sessionOrderIndex)
            append('|')
            append(sessionOrderUris.joinToString("\u0001"))
            append('|')
            append(currentTrack?.uri ?: "")
        } else {
            append(currentTrack?.uri ?: "")
            append('|')
            append(queue.joinToString("\u0001") { it.uri })
        }
    }
    LaunchedEffect(playbackPersistenceKey, queueSnapshotHydrated) {
        if (!queueSnapshotHydrated) return@LaunchedEffect
        // Posición real, no la de la composición: justo tras hidratar aún vale 0 y machacaba
        // la guardada, así que un segundo cierre del proceso perdía dónde iba la pista.
        val live = PlaybackService.state.value
        val positionMs = pendingRestore?.positionMs
            ?: if (live.currentMediaId == currentTrack?.uri) live.positionMs else 0L
        persistPlaybackSnapshot(positionMs)
    }

    fun onToggleShuffle() {
        val next = !viewModel.shuffleEnabled.value
        viewModel.setShuffleEnabled(next)
        viewModel.clearPlaybackQueueSnapshot()
        val shuffled = shuffleOrder
        val byUri = deviceTracks.associateBy { it.uri }
        val playing = resolvePendingTracks(sessionOrderUris, byUri)
            .ifEmpty { listOfNotNull(currentTrack) + queue }
            .distinctBy { it.uri }
        sessionOrderUris = emptyList()
        sessionOrderIndex = 0
        playNextUris = emptyList()
        if (next) {
            // Se mezcla lo que suena, no lo que se ve: con Favoritos o una búsqueda abiertos la cola
            // se quedaba solo con esas canciones.
            if (playing.size > 1) rebuildShuffleOrderFromPool(pool = playing) else rebuildShuffleOrderFromPool()
            syncQueueToService()
        } else {
            shuffleOrder = emptyList()
            shuffleIndex = -1
            queue.clear()
            // Sigue en el orden normal desde la canción actual, con las mismas canciones.
            // Sin la búsqueda: filtra lo que se ve, no lo que suena.
            fun ordered(section: PlayerSection) = buildVisibleTracksForSection(
                deviceTracks, favoriteIds, playlists, selectedPlaylistId, "", section, sortOption,
            )
            val natural = naturalOrderAfterShuffle(
                shuffled,
                section = ordered(selectedSection),
                library = ordered(PlayerSection.Songs),
            )
            val position = natural.indexOfFirst { it.uri == currentTrack?.uri }
            if (position >= 0) {
                sessionOrderUris = natural.map { it.uri }
                sessionOrderIndex = position
                queue.addAll(natural.drop(position + 1))
            }
            syncQueueToService()
        }
    }

    fun onCycleRepeatMode() {
        val next = when (repeatMode) {
            RepeatMode.OFF -> RepeatMode.LIST
            RepeatMode.LIST -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        repeatMode = next
    }

    // Cambio de sección/playlist: solo afecta la lista visible, no lo que ya suena.
    // Si hay reproducción activa, conservamos cola + snapshot; nueva cola al pulsar Play en otra sección.
    var previousSectionPlaylistKey by remember { mutableStateOf<Pair<PlayerSection, Long?>?>(null) }
    LaunchedEffect(selectedSection, selectedPlaylistId) {
        val key = selectedSection to selectedPlaylistId
        val prev = previousSectionPlaylistKey
        previousSectionPlaylistKey = key
        if (prev == null) return@LaunchedEffect
        if (prev == key) return@LaunchedEffect
        if (prev.first == PlayerSection.Playlist && key.first == PlayerSection.Playlist &&
            prev.second == null && key.second != null
        ) {
            return@LaunchedEffect
        }
        val playbackActive = currentTrack != null ||
            playbackStateState.value.currentMediaId.isNotBlank() ||
            (boundService?.player?.mediaItemCount ?: 0) > 0
        if (!playbackActive) {
            viewModel.clearPlaybackQueueSnapshot()
            queue.clear()
            sessionOrderUris = emptyList()
            sessionOrderIndex = 0
            playNextUris = emptyList()
            if (shuffleOn) rebuildShuffleOrderFromPool()
            else syncQueueToService()
        }
        clearTrackSelection()
    }

    // Sincronizar UI con ExoPlayer (notificación / lock screen): misma estructura shuffle o consumo de cola.
    var seenTransitions by remember { mutableStateOf(playbackTransitions) }
    LaunchedEffect(playbackMediaId, playbackTransitions, deviceTracks) {
        val track = resolveTrackFromPlaybackMediaId(playbackMediaId, deviceTracks) ?: return@LaunchedEffect
        val advancedInPlayer = playbackTransitions > seenTransitions
        seenTransitions = playbackTransitions
        // La misma canción dos veces seguidas: ha empezado la segunda copia.
        val nextCopy = currentTrack?.uri == track.uri && advancedInPlayer &&
            queue.firstOrNull()?.uri == track.uri
        val changed = currentTrack?.uri != track.uri || nextCopy
        if (changed) {
            if (shuffleOn && shuffleOrder.isNotEmpty()) {
                val idx = if (nextCopy) shuffleIndex + 1 else shufflePositionOf(track)
                if (idx >= 0) {
                    shuffleIndex = idx
                    refreshShuffleQueueMirror()
                    syncQueueToService()
                }
            } else {
                val sessionState = currentSessionQueueState()
                if (sessionState != null) {
                    val from = if (nextCopy) {
                        sessionState.copy(currentIndex = sessionState.currentIndex + 1)
                    } else {
                        sessionState
                    }
                    val advanced = advanceSessionToTrack(from, track.uri)
                    if (advanced != null) {
                        applySessionQueueState(advanced)
                        rebuildPendingQueueFromSession()
                    }
                } else if (queue.firstOrNull()?.uri == track.uri) {
                    queue.removeAt(0)
                }
            }
        }
        currentTrack = track
        currentIndex = deviceTracks.indexOfFirst { it.uri == track.uri }.takeIf { it >= 0 }
            ?: deviceTracks.indexOfFirst { it.id == track.id }
        playNextUris = remainingPlayNext(queue.map { it.uri }, playNextUris, track.uri.takeIf { changed })
    }

    fun playTrack(track: DeviceTrack, clearQueue: Boolean = false) {
        try {
            if (clearQueue) queue.clear()
            // Cargamos en el servicio SOLO [track actual] + [cola manual].
            // Antes cargábamos visibleTracks entero (hasta cientos de canciones),
            // lo que forzaba después un syncNextItems() con N removes sobre el hilo
            // principal → causa directa del ANR con listas grandes.
            fun DeviceTrack.toJsonObject() = JSONObject().also { o ->
                o.put("id", uri)
                o.put("uri", uri)
                o.put("title", title)
                o.put("artist", artist)
            }
            // Shuffle: reorganizamos shuffleOrder para que el track seleccionado quede en
            // la posición 0, garantizando así que ExoPlayer recibe TODAS las canciones.
            val nextItems: List<DeviceTrack>
            if (shuffleOn) {
                var idx = shuffleOrder.indexOfFirst { it.uri == track.uri }
                if (idx < 0) {
                    rebuildShuffleOrderFromPool(playbackAnchor = track)
                    idx = shuffleOrder.indexOfFirst { it.uri == track.uri }
                }
                if (idx > 0 && idx < shuffleOrder.size) {
                    // Rotar: poner el track en cabeza y conservar el orden del resto
                    shuffleOrder = listOf(shuffleOrder[idx]) +
                        shuffleOrder.drop(idx + 1) +
                        shuffleOrder.take(idx)
                    shuffleIndex = 0
                    refreshShuffleQueueMirror()
                }
                nextItems = if (shuffleOrder.isNotEmpty()) shuffleOrder.drop(1) else emptyList()
            } else {
                nextItems = queue.toList()
            }
            val arr = JSONArray()
            arr.put(track.toJsonObject())
            nextItems.forEach { t -> arr.put(t.toJsonObject()) }

            val queueJson = arr.toString()
            val svc = boundService
            if (svc != null) {
                svc.loadQueue(
                    queueJson = queueJson,
                    startIndex = 0,
                    shuffleEnabled = shuffleOn,
                )
            } else {
                androidx.core.content.ContextCompat.startForegroundService(
                    context, Intent(context, PlaybackService::class.java),
                )
                pendingPlay = PendingPlay(
                    queueJson = queueJson,
                    index = 0,
                    shuffleEnabled = shuffleOn,
                )
            }
            currentTrack = track
            currentIndex = deviceTracks.indexOfFirst { it.uri == track.uri }.takeIf { it >= 0 }
                ?: deviceTracks.indexOfFirst { it.id == track.id }

            if (shuffleOn && shuffleOrder.isNotEmpty()) {
                val si = shuffleOrder.indexOfFirst { it.uri == track.uri }
                if (si >= 0) {
                    shuffleIndex = si
                    refreshShuffleQueueMirror()
                }
            } else {
                val sessionState = currentSessionQueueState()
                if (sessionState != null) {
                    val advanced = advanceSessionToTrack(sessionState, track.uri)
                    if (advanced != null) {
                        applySessionQueueState(advanced)
                        rebuildPendingQueueFromSession()
                    }
                }
            }
            persistPlaybackSnapshot()
        } catch (e: Exception) {
            showToast(cannotPlayFileText)
        }
    }

    fun startPlaybackFromCollection(startTrack: DeviceTrack) {
        val pool = playbackPoolTracks
        if (pool.isEmpty()) return
        // Cola nueva: lo añadido "a continuación" pertenecía a la anterior.
        playNextUris = emptyList()
        if (shuffleOn) {
            // Colocamos startTrack en la posición 0 para garantizar que ExoPlayer
            // recibe TODAS las canciones del pool (no solo las posteriores al índice).
            val rest = pool.filterNot { it.uri == startTrack.uri }
                .shuffled(Random(System.currentTimeMillis()))
            shuffleOrder = listOf(startTrack) + rest
            shuffleIndex = 0
            refreshShuffleQueueMirror()
            syncQueueToService()
            playTrack(shuffleOrder[0], clearQueue = false)
            return
        }

        val startIndex = pool.indexOfFirst { it.uri == startTrack.uri }.coerceAtLeast(0)
        // Guardar la lista completa del pool y el índice absoluto de inicio.
        sessionOrderUris = pool.map { it.uri }
        sessionOrderIndex = startIndex
        queue.clear()
        queue.addAll(pool.drop(startIndex + 1))
        playTrack(pool[startIndex], clearQueue = false)
    }

    fun startCollectionNow(shuffled: Boolean) {
        val pool = playbackPoolTracks
        if (pool.isEmpty()) return
        startPlaybackFromCollection(if (shuffled) pool.random() else pool.first())
    }

    // "Reproducir" y "Aleatorio" fijan el modo aleatorio antes de arrancar. El cambio llega por el
    // StateFlow del ViewModel, así que el arranque espera a que shuffleOn refleje el modo pedido.
    var pendingCollectionShuffle by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(pendingCollectionShuffle, shuffleOn) {
        val wanted = pendingCollectionShuffle ?: return@LaunchedEffect
        if (shuffleOn != wanted) return@LaunchedEffect
        pendingCollectionShuffle = null
        startCollectionNow(wanted)
    }

    fun playCollection(shuffled: Boolean) {
        if (playbackPoolTracks.isEmpty()) return
        if (shuffleOn == shuffled) {
            startCollectionNow(shuffled)
        } else {
            pendingCollectionShuffle = shuffled
            onToggleShuffle()
        }
    }

    fun forgetDeletedTrack(track: DeviceTrack) {
        queue.removeAll { it.uri == track.uri }
        currentSessionQueueState()?.let { state ->
            applySessionQueueState(removeTrackFromSession(state, track.uri))
            rebuildPendingQueueFromSession()
        }
        if (shuffleOn) {
            val remaining = removeTrackFromSession(
                SessionQueueState(shuffleOrder.map { it.uri }, shuffleIndex),
                track.uri,
            )
            shuffleOrder = shuffleOrder.filter { it.uri != track.uri }
            shuffleIndex = remaining.currentIndex
            refreshShuffleQueueMirror()
        }
        syncQueueToService()
        if (currentTrack?.uri == track.uri) {
            currentTrack = null
            currentArtwork = null
            lyricsState = LyricsUiState.Empty(
                resources.getString(R.string.player_lyrics_select_song),
            )
        }
    }

    fun finishDeletion(tracks: List<DeviceTrack>) {
        if (tracks.isEmpty()) return
        val playingUri = currentTrack?.uri ?: playbackStateState.value.currentMediaId
        val currentDeleted = tracks.any { it.uri == playingUri }
        tracks.forEach { forgetDeletedTrack(it) }
        if (currentDeleted) {
            // Con todas ya quitadas de la cola: lo siguiente es una canción que sigue existiendo.
            context.sendPlaybackForegroundAction(
                if (queue.isNotEmpty()) PlaybackService.ACTION_NEXT else PlaybackService.ACTION_STOP,
            )
        }
        viewModel.syncLibrary(auto = true)
        showToast(
            if (tracks.size == 1) songDeletedText
            else resources.getString(R.string.player_bulk_deleted, tracks.size),
        )
    }

    val deletionApprovalLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
        onResult = { result ->
            val tracks = deviceTracks.filter { it.uri in pendingDeleteUris }
            pendingDeleteUris = emptySet()
            val retry = deviceTracks.filter { it.uri in retryDeleteUris }
            retryDeleteUris = emptySet()
            if (result.resultCode == Activity.RESULT_OK) {
                finishDeletion(tracks)
                approvedRetryTracks = retry
            }
            else showToast(deleteCancelledText)
        },
    )

    fun isSafUri(uri: Uri): Boolean {
        val auth = uri.authority ?: return false
        return auth.contains("externalstorage") ||
            auth.contains("downloads") ||
            auth.contains("document") ||
            uri.pathSegments.firstOrNull() == "tree" ||
            uri.pathSegments.firstOrNull() == "document"
    }

    fun requestDeleteFromDevice(tracks: List<DeviceTrack>) {
        if (tracks.isEmpty()) return
        deleteConfirmTracks = tracks
    }

    /**
     * Borra lo que la app puede borrar sola y pide aprobación al sistema, en un único diálogo, para
     * el resto. Solo se da por borrado lo que de verdad se ha borrado.
     */
    fun deleteTracksFromDevice(tracks: List<DeviceTrack>) {
        val deleted = mutableListOf<DeviceTrack>()
        val needApproval = mutableListOf<DeviceTrack>()
        var recoverable: RecoverableSecurityException? = null
        var failureText: Int? = null

        tracks.forEach { track ->
            val uri = track.uri.toUri()
            when {
                uri.scheme != "content" -> {
                    val path = uri.path
                    if (!path.isNullOrBlank() && File(path).delete()) deleted += track
                    else failureText = R.string.player_delete_failed
                }
                isSafUri(uri) -> {
                    // URI de carpeta SAF: borrar vía DocumentFile con el permiso de árbol concedido.
                    val ok = runCatching {
                        DocumentFile.fromSingleUri(context, uri)?.delete() == true
                    }.getOrDefault(false)
                    if (ok) deleted += track else failureText = R.string.player_delete_failed_saf
                }
                else -> {
                    // MediaStore: borrado directo; si el archivo no es de la app hace falta aprobación.
                    val result = runCatching { context.contentResolver.delete(uri, null, null) > 0 }
                    if (result.getOrDefault(false)) {
                        deleted += track
                    } else {
                        needApproval += track
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            (result.exceptionOrNull() as? RecoverableSecurityException)?.let { recoverable = it }
                        }
                    }
                }
            }
        }

        finishDeletion(deleted)
        failureText?.let { showToast(resources.getString(it)) }
        if (needApproval.isEmpty()) return

        val exception = recoverable
        try {
            val (sender, covered) = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val uris = needApproval.map { it.uri.toUri() }
                    MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender to needApproval
                }
                // Android 10 solo concede permiso de archivo en archivo, y no borra: tras aceptar
                // hay que repetir el borrado.
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && exception != null ->
                    exception.userAction.actionIntent.intentSender to emptyList<DeviceTrack>()
                else -> {
                    showToast(resources.getString(R.string.player_delete_failed))
                    return
                }
            }
            pendingDeleteUris = covered.mapTo(HashSet()) { it.uri }
            retryDeleteUris = if (covered.isEmpty()) needApproval.mapTo(HashSet()) { it.uri } else emptySet()
            deletionApprovalLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } catch (_: Exception) {
            showToast(resources.getString(R.string.player_delete_permission_error))
        }
    }

    // Android 10: aprobado el permiso de un archivo, se reintenta el borrado de los pendientes.
    LaunchedEffect(approvedRetryTracks) {
        if (approvedRetryTracks.isEmpty()) return@LaunchedEffect
        val tracks = approvedRetryTracks
        approvedRetryTracks = emptyList()
        deleteTracksFromDevice(tracks)
    }

    val selectedTracksOrdered = visibleTracks.filter { selectedTrackUris.contains(it.uri) }

    fun bulkQueue() {
        if (selectedTracksOrdered.isEmpty()) return
        appendTracksToQueue(selectedTracksOrdered)
        showToast(
            if (selectedTracksOrdered.size == 1) queueAddedText
            else resources.getString(R.string.player_bulk_queue_added, selectedTracksOrdered.size),
        )
        clearTrackSelection()
    }

    fun bulkPlayNext() {
        if (selectedTracksOrdered.isEmpty()) return
        insertTracksPlayNext(selectedTracksOrdered)
        showToast(
            if (selectedTracksOrdered.size == 1) playNextAddedText
            else resources.getString(R.string.player_bulk_play_next_added, selectedTracksOrdered.size),
        )
        clearTrackSelection()
    }

    fun bulkToggleFavorite() {
        if (selectedTracksOrdered.isEmpty()) return
        selectedTracksOrdered.forEach { viewModel.toggleFavorite(it) }
        clearTrackSelection()
    }

    fun bulkAddToPlaylist() {
        if (selectedTracksOrdered.isEmpty()) return
        addToPlaylistDialogOpen = true
        addToPlaylistTracks = selectedTracksOrdered
        addToPlaylistSelectedIds = setOfNotNull(selectedPlaylistId ?: playlists.firstOrNull()?.id)
        addToPlaylistNewName = ""
        addToPlaylistPickerExpanded = false
    }

    fun bulkDeleteFromDevice() {
        if (selectedTracksOrdered.isEmpty()) return
        requestDeleteFromDevice(selectedTracksOrdered)
    }

    fun bulkRemoveFromPlaylist() {
        val pid = selectedPlaylistId ?: return
        if (selectedTracksOrdered.isEmpty()) return
        selectedTracksOrdered.forEach { tr ->
            viewModel.removeSongFromPlaylist(
                trackId = tr.id,
                playlistId = pid,
                removeAllOccurrences = true,
            )
        }
        showToast(
            resources.getString(
                if (selectedTracksOrdered.size == 1) R.string.player_playlist_removed_one
                else R.string.player_playlist_removed_many,
            ),
        )
        clearTrackSelection()
    }

    val bulkRemoveAvailable = selectedSection == PlayerSection.Playlist && selectedPlaylistId != null

    fun requestRenamePlaylist(id: Long) {
        playlistRenameDialogId = id
        val currentName = playlists.firstOrNull { it.id == id }?.name ?: ""
        playlistRenameNewName = currentName
    }

    fun createEmptyPlaylist() {
        // Nombre libre ("Mi playlist", "Mi playlist 2"…): con el nombre fijo,
        // la segunda pulsación chocaba con la existente y no hacía nada.
        val base = resources.getString(R.string.player_default_playlist_name)
        val taken = playlists.map { it.name.lowercase() }.toSet()
        val name = generateSequence(1) { it + 1 }
            .map { n -> if (n == 1) base else "$base $n" }
            .first { it.lowercase() !in taken }
        val res = viewModel.createPlaylist(name)
        val id = when (res) {
            is PlayerViewModel.CreatePlaylistResult.Created -> res.id
            is PlayerViewModel.CreatePlaylistResult.AlreadyExists -> res.id
        }
        selectedPlaylistId = id
        // Pedir nombre justo después de crearla.
        playlistRenameDialogId = id
        playlistRenameNewName = name
    }

    fun closeAddToPlaylistSheet() {
        addToPlaylistDialogOpen = false
        addToPlaylistPickerExpanded = false
        addToPlaylistTracks = emptyList()
        addToPlaylistSearchQuery = ""
        creatingNewPlaylistInline = false
    }

    fun confirmAddToPlaylist() {
        val tracksToAdd = addToPlaylistTracks
        val newName = addToPlaylistNewName.trim()
        // Solo ids que sigan existiendo (una playlist pudo borrarse mientras tanto).
        val chosenIds = playlists.map { it.id }.filter { it in addToPlaylistSelectedIds }

        val createdPlaylistId: Long? = if (newName.isNotBlank()) {
            val res = viewModel.createPlaylist(newName)
            when (res) {
                is PlayerViewModel.CreatePlaylistResult.Created -> {
                    selectedPlaylistId = res.id
                    showToast(resources.getString(R.string.player_playlist_created, newName))
                    res.id
                }

                is PlayerViewModel.CreatePlaylistResult.AlreadyExists -> {
                    showToast(resources.getString(R.string.player_playlist_name_exists))
                    selectedPlaylistId = res.id
                    res.id
                }
            }
        } else if (chosenIds.isEmpty()) {
            // UX: si no hay playlist todavía, crear una por defecto y continuar.
            when (val created = viewModel.createPlaylist(
                resources.getString(R.string.player_default_playlist_name),
            )) {
                is PlayerViewModel.CreatePlaylistResult.Created -> {
                    selectedPlaylistId = created.id
                    showToast(resources.getString(R.string.player_playlist_default_created))
                    created.id
                }
                is PlayerViewModel.CreatePlaylistResult.AlreadyExists -> {
                    selectedPlaylistId = created.id
                    created.id
                }
            }
        } else {
            null
        }
        val targetPlaylistIds = (chosenIds + listOfNotNull(createdPlaylistId)).distinct()

        var anySkipped = false
        var anyAdded = false

        targetPlaylistIds.forEach { playlistId ->
            tracksToAdd.forEach { track ->
                when (viewModel.addToPlaylist(track, playlistId)) {
                    PlayerViewModel.AddToPlaylistResult.Added -> anyAdded = true
                    PlayerViewModel.AddToPlaylistResult.AlreadyExists -> anySkipped = true
                }
            }
        }

        selectedPlaylistId = createdPlaylistId ?: targetPlaylistIds.lastOrNull() ?: selectedPlaylistId
        addToPlaylistDialogOpen = false
        creatingNewPlaylistInline = false
        addToPlaylistTracks = emptyList()
        addToPlaylistSelectedIds = emptySet()

        if (anySkipped) {
            showToast(resources.getString(R.string.player_skip_duplicates_snack))
            clearTrackSelection()
        } else if (anyAdded) {
            showToast(
                when {
                    targetPlaylistIds.size > 1 -> resources.getQuantityString(
                        R.plurals.player_added_to_playlists,
                        targetPlaylistIds.size,
                        targetPlaylistIds.size,
                    )
                    tracksToAdd.size == 1 -> resources.getString(R.string.player_track_added_playlist)
                    else -> resources.getString(R.string.player_tracks_added_playlist)
                },
            )
            clearTrackSelection()
        }
    }

    fun togglePlay() {
        if (currentTrack == null) return
        context.sendPlaybackForegroundAction(
            if (isPlaying) PlaybackService.ACTION_PAUSE else PlaybackService.ACTION_PLAY,
        )
    }

    val lyricsLoadingForCurrent = currentTrack?.uri in lyricsDownloadingUris
    val canRefreshLyrics =
        !lyricsLoadingForCurrent &&
            currentTrack != null &&
            lyricsState !is LyricsUiState.Loading &&
            lyricsState !is LyricsUiState.Idle
    val canDeleteLyrics =
        !lyricsLoadingForCurrent && lyricsState is LyricsUiState.Ready

    // Carátulas para el selector de foto: se leen una a una y se publican según aparecen.
    val photoPickerPlaylist = playlists.firstOrNull { it.id == photoPickerPlaylistId }
    LaunchedEffect(photoPickerPlaylistId, photoPickerPlaylist?.songIds, deviceTracks) {
        songCovers = emptyList()
        val songIds = photoPickerPlaylist?.songIds ?: run {
            loadingSongCovers = false
            return@LaunchedEffect
        }
        loadingSongCovers = true
        val collector = SongCoverCollector()
        playlistTracksForCovers(songIds, deviceTracks).forEach { track ->
            val bytes = withContext(Dispatchers.IO) {
                PlaybackArtworkHelper.resolveArtworkBytes(context, track.uri)
            }
            if (collector.add(track, bytes)) songCovers = collector.covers
        }
        loadingSongCovers = false
    }
    BackHandler(enabled = photoPickerPlaylist != null) { closePhotoPicker() }

    fun useSongCover(playlistId: Long, track: DeviceTrack) {
        coverScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                PlaybackArtworkHelper.resolveArtworkBytes(context, track.uri)
            }
            val path = bytes?.takeIf { it.isNotEmpty() }
                ?.let { PlaylistCovers.importBytes(context, playlistId, it) }
            if (path != null) {
                viewModel.setPlaylistCover(playlistId, path)
                closePhotoPicker()
            } else {
                showToast(coverErrorText)
            }
        }
    }

    // Letra en pantalla aparte: solo existe con el reproductor abierto, y Atrás la cierra primero.
    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isExpanded) { if (!isExpanded) lyricsOpen = false }
    BackHandler(enabled = isExpanded && lyricsOpen) { lyricsOpen = false }

    val syncedLrc = (lyricsState as? LyricsUiState.Ready)?.syncedLrc
    val syncedLines = remember(syncedLrc) { syncedLrc?.let { LrcParser.parse(it) }.orEmpty() }
    val hasSyncedLyrics = syncedLines.isNotEmpty()
    val hasWordTimings = remember(syncedLines) { syncedLines.any { it.words.isNotEmpty() } }
    // El modo karaoke vive en el ViewModel y sobrevive al cambio de canción, pero no tiene sentido
    // sin letra sincronizada: en ese caso se apaga solo.
    LaunchedEffect(isExpanded, hasSyncedLyrics, karaokeMode) {
        if (isExpanded && karaokeMode && !hasSyncedLyrics) {
            // Margen para que la letra vuelva a cargarse tras girar el móvil antes de darla por ausente.
            delay(500)
            viewModel.setKaraokeMode(false)
        }
    }

    var sleepSheetOpen by rememberSaveable { mutableStateOf(false) }

    // displayQueue: en shuffle muestra el resto del orden aleatorio derivado de la
    // posición real de currentTrack (más reactivo que shuffleIndex). El reordenado
    // por arrastre solo tiene sentido fuera de shuffle: ahí displayQueue es
    // literalmente `queue`, así que el índice del item coincide con el de la cola real.
    val displayQueue = if (!queueSheetOpen) {
        emptyList()
    } else if (shuffleOn && shuffleOrder.isNotEmpty()) {
        val ct = currentTrack
        val pos = if (ct != null) {
            shufflePositionOf(ct)
                .takeIf { it >= 0 } ?: shuffleIndex
        } else shuffleIndex
        shuffleOrder.drop((pos + 1).coerceAtLeast(0))
    } else {
        queue.toList()
    }

    val state = PlayerUiState(
        library = LibraryState(
            hasAudioPermission = hasAudioPermission,
            syncing = librarySyncing,
            tracks = deviceTracks,
            favoriteIds = favoriteIds,
            query = query,
            section = selectedSection,
            sortOption = sortOption,
            visibleTracks = visibleTracks,
            songsListState = songsListState,
            favoritesListState = favoritesListState,
            playlistListState = playlistListState,
        ),
        selection = SelectionState(
            active = selectionMode,
            selectedUris = selectedTrackUris,
            selectedTracks = selectedTracksOrdered,
            canRemoveFromPlaylist = bulkRemoveAvailable,
        ),
        playlists = PlaylistsState(
            playlists = playlists,
            selectedPlaylistId = selectedPlaylistId,
            detailOpen = playlistDetailOpen,
            photoPicker = photoPickerPlaylist?.let { playlist ->
                PlaylistPhotoState(
                    playlistId = playlist.id,
                    playlistName = playlist.name,
                    coverPath = playlist.coverPath,
                    songCount = playlist.songIds.size,
                    songCovers = songCovers,
                    loadingCovers = loadingSongCovers,
                )
            },
        ),
        nowPlaying = NowPlayingState(
            track = currentTrack,
            artwork = currentArtwork,
            isPlaying = isPlaying,
            expanded = isExpanded,
            shuffleOn = shuffleOn,
            repeatMode = repeatMode,
            isFavorite = currentTrack?.let { favoriteIds.contains(it.id) } == true,
        ),
        lyrics = LyricsState(
            content = lyricsState,
            canRefresh = canRefreshLyrics,
            canDelete = canDeleteLyrics,
            karaokeMode = karaokeMode,
            karaokePitchSemitones = karaokePitchSemitones,
            karaokeSpeed = karaokeSpeed,
            syncedLines = syncedLines,
            hasWordTimings = hasWordTimings,
            open = isExpanded && lyricsOpen,
        ),
        queue = QueueState(
            open = queueSheetOpen,
            currentTrack = currentTrack,
            upNext = displayQueue,
            totalCount = if (queueSheetOpen) playbackQueueTotalCount() else 0,
            shuffleOn = shuffleOn,
        ),
        addToPlaylist = AddToPlaylistState(
            open = addToPlaylistDialogOpen && addToPlaylistTracks.isNotEmpty(),
            tracks = addToPlaylistTracks,
            selectedIds = addToPlaylistSelectedIds,
            newName = addToPlaylistNewName,
            searchQuery = addToPlaylistSearchQuery,
            creatingInline = creatingNewPlaylistInline,
        ),
        dialogs = LibraryDialogsState(
            deleteTracks = deleteConfirmTracks,
            deletePlaylistId = playlistDeleteDialogId,
            renamePlaylistId = playlistRenameDialogId,
            renameText = playlistRenameNewName,
        ),
        sleepTimer = SleepTimerState(
            timer = sleepTimer,
            available = boundService != null,
            sheetOpen = sleepSheetOpen,
        ),
        progress = progress,
    )

    val actions = PlayerActions(
        library = LibraryActions(
            requestAudioPermission = ::requestAudioPermission,
            openDownloader = onNavigateToDownloader,
            setQuery = { query = it },
            selectSection = { selectedSection = it },
            setSortOption = { sortOption = it },
            playTrack = { startPlaybackFromCollection(it) },
            playCollection = { playCollection(it) },
            queueTrack = { track ->
                appendTracksToQueue(listOf(track))
                showToast(queueAddedText)
            },
            playNext = { track ->
                insertTracksPlayNext(listOf(track))
                showToast(playNextAddedText)
            },
            toggleFavorite = { viewModel.toggleFavorite(it) },
            addToPlaylist = { track ->
                addToPlaylistDialogOpen = true
                addToPlaylistTracks = listOf(track)
                addToPlaylistSelectedIds = setOfNotNull(selectedPlaylistId ?: playlists.firstOrNull()?.id)
                addToPlaylistNewName = ""
            },
            removeFromSelectedPlaylist = { track ->
                selectedPlaylistId?.let { pid ->
                    viewModel.removeSongFromPlaylist(
                        trackId = track.id,
                        playlistId = pid,
                        removeAllOccurrences = true,
                    )
                }
            },
            deleteFromDevice = { requestDeleteFromDevice(listOf(it)) },
        ),
        selection = SelectionActions(
            enter = { enterSelectionMode(it) },
            toggle = { toggleTrackSelection(it) },
            selectAll = { selectedTrackUris = visibleTracks.map { it.uri }.toSet() },
            clear = { clearTrackSelection() },
            queue = ::bulkQueue,
            playNext = ::bulkPlayNext,
            toggleFavorite = ::bulkToggleFavorite,
            addToPlaylist = ::bulkAddToPlaylist,
            deleteFromDevice = ::bulkDeleteFromDevice,
            removeFromPlaylist = ::bulkRemoveFromPlaylist,
        ),
        playlists = PlaylistActions(
            open = { id ->
                selectedPlaylistId = id
                playlistDetailOpen = true
            },
            closeDetail = { playlistDetailOpen = false },
            createEmpty = ::createEmptyPlaylist,
            requestRename = ::requestRenamePlaylist,
            requestDelete = { id -> playlistDeleteDialogId = id },
            changeCover = { id ->
                closePhotoPicker()
                requestPlaylistCover(id)
            },
            removeCover = { id ->
                closePhotoPicker()
                viewModel.setPlaylistCover(id, null)
            },
            openPhotoPicker = { id -> photoPickerPlaylistId = id },
            closePhotoPicker = ::closePhotoPicker,
            useSongCover = ::useSongCover,
            move = { from, to -> viewModel.movePlaylist(from, to) },
        ),
        playback = PlaybackActions(
            expand = { isExpanded = true },
            collapse = { isExpanded = false },
            togglePlay = ::togglePlay,
            previous = { context.sendPlaybackForegroundAction(PlaybackService.ACTION_PREV) },
            next = { context.sendPlaybackForegroundAction(PlaybackService.ACTION_NEXT) },
            seekPreview = { newPos -> sliderDragPos = newPos },
            seekCommit = { finalPos ->
                if (playbackDurationMs > 0) {
                    boundService?.seekTo((playbackDurationMs * finalPos).toLong())
                }
                sliderDragPos = null
            },
            toggleShuffle = { onToggleShuffle() },
            cycleRepeat = { onCycleRepeatMode() },
            toggleFavorite = { currentTrack?.let { viewModel.toggleFavorite(it) } },
        ),
        lyrics = LyricsActions(
            seekTo = { ms ->
                boundService?.seekTo(ms)
                sliderDragPos = null
            },
            refresh = { currentTrack?.let { downloadLyricsIfNeeded(it, forceRefresh = true) } },
            delete = { currentTrack?.let { deleteLyricsForTrack(it) } },
            open = { lyricsOpen = true },
            close = { lyricsOpen = false },
            setKaraokeMode = { viewModel.setKaraokeMode(it) },
            setKaraokePitch = { viewModel.setKaraokePitchSemitones(it) },
            setKaraokeSpeed = { viewModel.setKaraokeSpeed(it) },
            resetKaraokeTuning = { viewModel.resetKaraokeTuning() },
        ),
        queue = QueueActions(
            open = { queueSheetOpen = true },
            close = { queueSheetOpen = false },
            clear = { clearPlaybackQueueState(keepCurrentInShuffle = shuffleOn) },
            playItem = { idx, t ->
                if (!shuffleOn) {
                    val remaining = queue.drop(idx + 1)
                    queue.clear()
                    queue.addAll(remaining)
                }
                playTrack(t, clearQueue = false)
            },
            removeItem = { idx ->
                if (idx in queue.indices) {
                    queue.removeAt(idx)
                    syncSessionPendingFromQueue()
                    syncQueueToService()
                }
            },
            moveItem = { from, to ->
                if (from in queue.indices && to in queue.indices) {
                    queue.add(to, queue.removeAt(from))
                }
            },
            moveFinished = {
                syncSessionPendingFromQueue()
                syncQueueToService()
            },
        ),
        addToPlaylist = AddToPlaylistActions(
            close = ::closeAddToPlaylistSheet,
            setSearchQuery = { addToPlaylistSearchQuery = it },
            toggleCreatingInline = { creatingNewPlaylistInline = !creatingNewPlaylistInline },
            setNewName = { addToPlaylistNewName = it },
            togglePlaylist = { id ->
                addToPlaylistSelectedIds = if (id in addToPlaylistSelectedIds) {
                    addToPlaylistSelectedIds - id
                } else {
                    addToPlaylistSelectedIds + id
                }
            },
            confirm = ::confirmAddToPlaylist,
        ),
        dialogs = LibraryDialogActions(
            confirmDeleteTracks = confirm@{
                val batch = deleteConfirmTracks ?: return@confirm
                deleteConfirmTracks = null
                deleteTracksFromDevice(batch)
                clearTrackSelection()
            },
            dismissDeleteTracks = { deleteConfirmTracks = null },
            confirmDeletePlaylist = confirm@{
                val id = playlistDeleteDialogId ?: return@confirm
                val ok = viewModel.deletePlaylist(id)
                playlistDeleteDialogId = null
                if (ok && id == selectedPlaylistId) {
                    playlistDetailOpen = false
                    selectedPlaylistId = playlists.firstOrNull { it.id != id }?.id
                }
                if (!ok) {
                    showToast(resources.getString(R.string.player_delete_playlist_failed))
                }
            },
            dismissDeletePlaylist = { playlistDeleteDialogId = null },
            setRenameText = { playlistRenameNewName = it },
            confirmRename = confirm@{
                val id = playlistRenameDialogId ?: return@confirm
                val newName = playlistRenameNewName.trim()
                if (newName.isBlank()) {
                    showToast(resources.getString(R.string.player_edit_playlist_invalid_name))
                    return@confirm
                }

                when (viewModel.renamePlaylist(id, newName)) {
                    is PlayerViewModel.RenamePlaylistResult.Renamed -> {
                        playlistRenameDialogId = null
                    }

                    is PlayerViewModel.RenamePlaylistResult.AlreadyExists -> {
                        showToast(resources.getString(R.string.player_playlist_name_exists))
                    }
                }
            },
            dismissRename = { playlistRenameDialogId = null },
        ),
        sleepTimer = SleepTimerActions(
            openSheet = { sleepSheetOpen = true },
            closeSheet = { sleepSheetOpen = false },
            setMinutes = {
                boundService?.setSleepTimer(it)
                sleepSheetOpen = false
            },
            setEndOfTrack = {
                boundService?.setSleepTimerEndOfTrack()
                sleepSheetOpen = false
            },
            cancel = {
                boundService?.cancelSleepTimer()
                sleepSheetOpen = false
            },
        ),
    )

    return PlayerController(state, actions)
}
