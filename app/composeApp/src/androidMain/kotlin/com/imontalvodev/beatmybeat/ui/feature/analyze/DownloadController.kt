package com.imontalvodev.beatmybeat.ui.feature.analyze

import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.ui.network.SongSuggestion
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchClient
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource
import com.imontalvodev.beatmybeat.service.SongDownloadService
import com.imontalvodev.beatmybeat.shared.youtube.InvalidReason
import com.imontalvodev.beatmybeat.shared.youtube.TrackIdentity
import com.imontalvodev.beatmybeat.shared.youtube.parseYouTubeVideoTitle
import com.imontalvodev.beatmybeat.service.QueuedTrack
import com.imontalvodev.beatmybeat.shared.youtube.ParsedYouTubeInput
import com.imontalvodev.beatmybeat.shared.youtube.parseYouTubeInput
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState
import com.imontalvodev.beatmybeat.download.ActiveLyricsBatchUiState
import com.imontalvodev.beatmybeat.download.DownloadProgressBus
import com.imontalvodev.beatmybeat.download.LyricsLibraryStats
import com.imontalvodev.beatmybeat.download.LyricsLibraryStatsCalculator
import com.imontalvodev.beatmybeat.download.LyricsProgressBus
import com.imontalvodev.beatmybeat.service.LyricsBatchService
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import com.imontalvodev.beatmybeat.ui.network.fetchYouTubeSongMetadata
import android.content.res.Resources
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Immutable

internal data class PreviewTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val album: String = "",
)

/** Lote de letras de la biblioteca: se muestra en Descargar. */
@Immutable
internal data class LyricsBatchState(
    /** Lote en marcha, o null. */
    val activeBatch: ActiveLyricsBatchUiState?,
    val librarySyncing: Boolean,
    val statsLoading: Boolean,
    val stats: LyricsLibraryStats?,
    val hasTracks: Boolean,
) {
    val inProgress: Boolean get() = activeBatch != null

    val canStart: Boolean
        get() = !inProgress && !librarySyncing && !statsLoading && (stats?.eligibleTracks ?: 0) > 0
}

@Immutable
internal data class DownloadUiState(
    /** "url", "song" o "lyrics". */
    val mode: String,
    val urlInput: String,
    val urlInputError: String?,
    val urlResolving: Boolean,
    val urlPreviewTitle: String,
    val urlPreviewTracks: List<PreviewTrack>,
    val urlPreviewError: String?,
    val songTitle: String,
    val songArtist: String,
    val songAlbum: String,
    val searchingSuggestions: Boolean,
    val suggestionError: String?,
    val suggestions: List<SongSuggestion>,
    /** Resultado pendiente de confirmar su descarga (diálogo). */
    val selectedSuggestion: SongSuggestion?,
    val selectedFormat: DownloadFormat,
    val activeDownload: ActiveDownloadUiState?,
    /** Peticiones en cola detrás de la activa; el servicio solo publica cuántas son. */
    val queuedDownloads: Int,
    val lyricsBatch: LyricsBatchState,
)

internal class DownloadActions(
    val setMode: (String) -> Unit,
    val setUrl: (String) -> Unit,
    val clearUrl: () -> Unit,
    val setSongTitle: (String) -> Unit,
    val setSongArtist: (String) -> Unit,
    val setSongAlbum: (String) -> Unit,
    val setFormat: (DownloadFormat) -> Unit,
    /** Botón principal: busca en modo canción o resuelve el enlace en modo URL. */
    val submit: () -> Unit,
    val selectSuggestion: (SongSuggestion) -> Unit,
    val dismissSuggestion: () -> Unit,
    val confirmSuggestionDownload: () -> Unit,
    val downloadAll: () -> Unit,
    val downloadSingle: (PreviewTrack) -> Unit,
    val cancelDownload: () -> Unit,
    val startLyricsBatch: () -> Unit,
    val cancelLyricsBatch: () -> Unit,
)

internal class DownloadController(
    val state: DownloadUiState,
    val actions: DownloadActions,
)

/** Estado y lógica de Descargar. No pinta nada; debe llamarse por encima del cambio de diseño. */
@Composable
internal fun rememberDownloadController(): DownloadController {
    // En un ViewModel y no en remember: la navegación lo conserva al cambiar de pestaña, así
    // que el enlace, los resultados y la playlist analizada siguen ahí al volver.
    val form: AnalyzeFormState = viewModel()
    var mode by form.mode
    var urlInput by form.urlInput
    var songTitle by form.songTitle
    var songArtist by form.songArtist
    var songAlbum by form.songAlbum
    var searchingSuggestions by form.searchingSuggestions
    var suggestionError by form.suggestionError
    var suggestions by form.suggestions
    var selectedSuggestion by form.selectedSuggestion
    var urlInputError by form.urlInputError
    var selectedFormat by form.selectedFormat
    var urlResolving by form.urlResolving
    var urlPreviewTitle by form.urlPreviewTitle
    var urlPreviewTracks by form.urlPreviewTracks
    var urlPreviewError by form.urlPreviewError

    val activeDownload by DownloadProgressBus.state.collectAsState()
    val queuedDownloads by DownloadProgressBus.queued.collectAsState()
    val activeLyricsBatch by LyricsProgressBus.state.collectAsState()
    val lyricsBatchInProgress = activeLyricsBatch != null

    val playerViewModel: PlayerViewModel = viewModel()
    val deviceTracks by playerViewModel.tracks.collectAsState()
    val librarySyncing by playerViewModel.librarySyncing.collectAsState()
    var lyricsStats by remember { mutableStateOf<LyricsLibraryStats?>(null) }
    var lyricsStatsLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val resources = LocalResources.current
    fun showSnack(message: String) {
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(mode) {
        if (mode == "lyrics") {
            playerViewModel.syncLibrary(auto = true)
        }
    }

    LaunchedEffect(mode, deviceTracks, librarySyncing, activeLyricsBatch) {
        if (mode != "lyrics" || librarySyncing || activeLyricsBatch != null) return@LaunchedEffect
        lyricsStatsLoading = true
        lyricsStats = withContext(Dispatchers.IO) {
            LyricsLibraryStatsCalculator.compute(context.applicationContext, deviceTracks)
        }
        lyricsStatsLoading = false
    }

    fun startDownload(
        title: String,
        artist: String,
        album: String,
        videoId: String,
        thumbnailUrl: String,
    ) {
        SongDownloadService.enqueueDownload(
            context = context,
            title = title,
            artist = artist,
            album = album,
            videoId = videoId,
            thumbnailUrl = thumbnailUrl,
            format = selectedFormat,
        )
    }

    val state = DownloadUiState(
        mode = mode,
        urlInput = urlInput,
        urlInputError = urlInputError,
        urlResolving = urlResolving,
        urlPreviewTitle = urlPreviewTitle,
        urlPreviewTracks = urlPreviewTracks,
        urlPreviewError = urlPreviewError,
        songTitle = songTitle,
        songArtist = songArtist,
        songAlbum = songAlbum,
        searchingSuggestions = searchingSuggestions,
        suggestionError = suggestionError,
        suggestions = suggestions,
        selectedSuggestion = selectedSuggestion,
        selectedFormat = selectedFormat,
        activeDownload = activeDownload,
        queuedDownloads = queuedDownloads,
        lyricsBatch = LyricsBatchState(
            activeBatch = activeLyricsBatch,
            librarySyncing = librarySyncing,
            statsLoading = lyricsStatsLoading,
            stats = lyricsStats,
            hasTracks = deviceTracks.isNotEmpty(),
        ),
    )

    val actions = DownloadActions(
        setMode = { mode = it },
        setUrl = {
            urlInput = it
            urlInputError = null
        },
        clearUrl = {
            urlInput = ""
            urlInputError = null
        },
        setSongTitle = { songTitle = it },
        setSongArtist = { songArtist = it },
        setSongAlbum = { songAlbum = it },
        setFormat = { selectedFormat = it },
        submit = {
            if (mode == "song") {
                if (songTitle.isBlank() && songArtist.isBlank() && songAlbum.isBlank()) {
                    showSnack(resources.getString(R.string.analyze_song_input_required))
                } else {
                    form.searchSongs(resources)
                }
            } else {
                form.resolveUrl(resources)
            }
        },
        selectSuggestion = { selectedSuggestion = it },
        dismissSuggestion = { selectedSuggestion = null },
        confirmSuggestionDownload = confirm@{
            val suggestion = selectedSuggestion ?: return@confirm
            startDownload(
                title = suggestion.title,
                artist = suggestion.artist,
                album = suggestion.album.ifBlank { songAlbum.trim() },
                videoId = suggestion.videoId,
                thumbnailUrl = suggestion.thumbnailUrl,
            )
            selectedSuggestion = null
            showSnack(resources.getString(R.string.download_started_background))
        },
        downloadAll = downloadAll@{
            if (urlPreviewTracks.isEmpty()) return@downloadAll
            if (urlPreviewTracks.size == 1) {
                val t = urlPreviewTracks[0]
                startDownload(t.title, t.artist, t.album, t.videoId, t.thumbnailUrl)
            } else {
                SongDownloadService.enqueuePlaylistDownload(
                    context = context,
                    tracks = urlPreviewTracks.map {
                        QueuedTrack(it.videoId, it.title, it.artist, it.album, it.thumbnailUrl)
                    },
                    format = selectedFormat,
                    playlistName = urlPreviewTitle,
                )
            }
            showSnack(resources.getString(R.string.download_started_background))
        },
        downloadSingle = { track ->
            startDownload(track.title, track.artist, track.album, track.videoId, track.thumbnailUrl)
            showSnack(resources.getString(R.string.download_started_background))
        },
        cancelDownload = { SongDownloadService.cancelDownload(context) },
        startLyricsBatch = {
            LyricsBatchService.enqueueBatch(context)
            showSnack(resources.getString(R.string.lyrics_batch_started_background))
        },
        cancelLyricsBatch = { LyricsBatchService.cancelBatch(context) },
    )

    return DownloadController(state, actions)
}

/** Estado del formulario de Descargar que debe sobrevivir al cambio de pestaña. */
internal class AnalyzeFormState : ViewModel() {
    val mode = mutableStateOf("url")
    val urlInput = mutableStateOf("")
    val songTitle = mutableStateOf("")
    val songArtist = mutableStateOf("")
    val songAlbum = mutableStateOf("")
    val searchingSuggestions = mutableStateOf(false)
    val suggestionError = mutableStateOf<String?>(null)
    val suggestions = mutableStateOf<List<SongSuggestion>>(emptyList())
    val selectedSuggestion = mutableStateOf<SongSuggestion?>(null)
    val urlInputError = mutableStateOf<String?>(null)
    val selectedFormat = mutableStateOf(DownloadFormat.MP3)
    val urlResolving = mutableStateOf(false)
    val urlPreviewTitle = mutableStateOf("")
    val urlPreviewTracks = mutableStateOf<List<PreviewTrack>>(emptyList())
    val urlPreviewError = mutableStateOf<String?>(null)

    private var searchJob: Job? = null
    private var resolveJob: Job? = null

    /**
     * Las peticiones viven aquí y no en el scope de la pantalla: al cambiar de pestaña a media
     * búsqueda, ese scope se cancelaba y al volver aparecía un falso «Error de conexión».
     */
    fun searchSongs(resources: Resources) {
        val query = listOf(songTitle.value, songArtist.value, songAlbum.value)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            searchingSuggestions.value = true
            suggestionError.value = null
            suggestions.value = emptyList()
            try {
                val results = withContext(Dispatchers.IO) { YouTubeSearchClient.search(query, limit = 10) }
                suggestions.value = results.map { it.toSuggestion() }
                if (results.isEmpty()) suggestionError.value = resources.getString(R.string.analyze_no_results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w("AnalyzeScreen", "search failed: ${e.message}")
                suggestionError.value = resources.getString(R.string.analyze_connection_error)
            }
            searchingSuggestions.value = false
        }
    }

    fun resolveUrl(resources: Resources) {
        val input = urlInput.value.trim()
        if (input.isBlank()) {
            urlInputError.value = resources.getString(R.string.analyze_playlist_url_required)
            return
        }
        when (val parsed = parseYouTubeInput(input)) {
            is ParsedYouTubeInput.Invalid -> {
                urlInputError.value = resources.getString(
                    when (parsed.reason) {
                        InvalidReason.Format -> R.string.analyze_url_invalid_format
                        InvalidReason.HostNotAllowed -> R.string.analyze_url_host_not_allowed
                        InvalidReason.Unsupported -> R.string.analyze_url_invalid_generic
                    },
                )
            }
            is ParsedYouTubeInput.PlaylistOrAlbum -> loadPreview(
                errorText = resources.getString(R.string.analyze_playlist_resolve_failed),
                emptyText = resources.getString(R.string.analyze_playlist_resolve_empty),
            ) {
                val info = YouTubeSearchClient.fetchPlaylistInfo(parsed.listId, limit = 200)
                info.title.ifBlank { "Playlist" } to info.entries.map { e ->
                    PreviewTrack(e.videoId, e.title, e.artist, e.thumbnailUrl, e.album)
                }
            }
            is ParsedYouTubeInput.SingleSong -> loadPreview(
                errorText = resources.getString(R.string.analyze_connection_error),
                emptyText = resources.getString(R.string.analyze_connection_error),
            ) {
                val meta = fetchYouTubeSongMetadata(parsed.videoId)
                resources.getString(R.string.analyze_url_preview_single) to
                    listOf(PreviewTrack(parsed.videoId, meta.title, meta.artist, meta.thumbnailUrl))
            }
        }
    }

    private fun loadPreview(
        errorText: String,
        emptyText: String,
        load: () -> Pair<String, List<PreviewTrack>>,
    ) {
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch {
            urlResolving.value = true
            urlPreviewError.value = null
            urlPreviewTracks.value = emptyList()
            urlPreviewTitle.value = ""
            try {
                val (title, tracks) = withContext(Dispatchers.IO) { load() }
                urlPreviewTitle.value = title
                urlPreviewTracks.value = tracks
                if (tracks.isEmpty()) urlPreviewError.value = emptyText
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w("AnalyzeScreen", "resolve failed: ${e.message}")
                urlPreviewError.value = errorText
            }
            urlResolving.value = false
        }
    }
}

private fun YouTubeSearchResult.toSuggestion(): SongSuggestion {
    val identity = when (source) {
        YouTubeSearchSource.YOUTUBE_MUSIC -> TrackIdentity(title, channel, album)
        YouTubeSearchSource.YOUTUBE -> parseYouTubeVideoTitle(title, channel)
    }
    return SongSuggestion(
        title = identity.title,
        artist = identity.artist,
        album = identity.album,
        videoId = videoId,
        thumbnailUrl = thumbnailUrl,
        durationText = durationText,
        source = source,
    )
}
