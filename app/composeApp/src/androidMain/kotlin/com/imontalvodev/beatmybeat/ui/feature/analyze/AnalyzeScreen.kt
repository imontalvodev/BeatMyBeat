package com.imontalvodev.beatmybeat.ui.feature.analyze

import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.ui.network.SongSuggestion
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchClient
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource
import com.imontalvodev.beatmybeat.service.SongDownloadService
import com.imontalvodev.beatmybeat.ui.theme.AppText
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.Spacing
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.AppLogo
import com.imontalvodev.beatmybeat.ui.theme.ModeChip
import com.imontalvodev.beatmybeat.ui.theme.charcaFieldColors
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.IconButton
import com.imontalvodev.beatmybeat.ui.theme.ActiveDownloadRow
import com.imontalvodev.beatmybeat.ui.theme.CharcaColors
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.width
import com.imontalvodev.beatmybeat.ui.theme.PrimaryButton
import com.imontalvodev.beatmybeat.ui.theme.SuggestionListSkeleton
import com.imontalvodev.beatmybeat.ui.theme.ScreenHeader
import com.imontalvodev.beatmybeat.shared.youtube.InvalidReason
import com.imontalvodev.beatmybeat.shared.youtube.TrackIdentity
import com.imontalvodev.beatmybeat.shared.youtube.parseYouTubeVideoTitle
import com.imontalvodev.beatmybeat.service.QueuedTrack
import com.imontalvodev.beatmybeat.shared.youtube.ParsedYouTubeInput
import com.imontalvodev.beatmybeat.shared.youtube.parseYouTubeInput
import androidx.compose.material.icons.outlined.Download
import androidx.compose.ui.text.style.TextOverflow
import com.imontalvodev.beatmybeat.download.DownloadProgressBus
import com.imontalvodev.beatmybeat.download.LyricsLibraryStats
import com.imontalvodev.beatmybeat.download.LyricsLibraryStatsCalculator
import com.imontalvodev.beatmybeat.download.LyricsProgressBus
import com.imontalvodev.beatmybeat.service.LyricsBatchService
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import com.imontalvodev.beatmybeat.ui.theme.ActiveLyricsBatchProgressSection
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyzeScreen(
    modifier: Modifier = Modifier,
) {
    val palette = currentBeatMyBeatThemeProfile()
    val backgroundBrush = remember(palette.id) {
        Brush.verticalGradient(
            colors = listOf(palette.backgroundTop, palette.backgroundBottom),
        )
    }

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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
            verticalArrangement = Arrangement.Top,
        ) {
            ScreenHeader(
                title = stringResource(R.string.nav_download),
                subtitle = stringResource(R.string.analyze_subtitle),
                leading = { AppLogo(size = 48.dp) },
                actions = {
                    // Descarga en curso: insignia ámbar sobre el icono (lienzo «Charca»).
                    if (activeDownload != null) {
                        DownloadActivityBadge(
                            count = if (activeDownload?.isBatch == true) {
                                ((activeDownload?.batchTotal ?: 1) - (activeDownload?.batchDone ?: 0)).coerceAtLeast(1)
                            } else {
                                1
                            } + queuedDownloads,
                        )
                    }
                },
            )

            val tabUrl = stringResource(R.string.analyze_tab_url)
            val tabSong = stringResource(R.string.analyze_tab_song)
            val tabLyrics = stringResource(R.string.analyze_tab_lyrics)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                listOf("url" to tabUrl, "song" to tabSong, "lyrics" to tabLyrics).forEach { (id, label) ->
                    ModeChip(
                        text = label,
                        selected = mode == id,
                        onClick = { mode = id },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.lg),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                ) {

                    if (mode == "lyrics") {
                        when {
                            librarySyncing || lyricsStatsLoading -> {
                                Text(
                                    text = stringResource(R.string.analyze_lyrics_scanning),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                SuggestionListSkeleton()
                            }
                            deviceTracks.isEmpty() -> {
                                Text(
                                    text = stringResource(R.string.analyze_lyrics_no_tracks),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                )
                            }
                            else -> {
                                val stats = lyricsStats
                                if (stats != null) {
                                    Text(
                                        text = stringResource(
                                            R.string.analyze_lyrics_summary,
                                            stats.eligibleTracks,
                                            stats.cachedTracks,
                                            stats.pendingTracks,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    } else if (mode == "url") {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                urlInputError = null
                            },
                            label = { Text(stringResource(R.string.analyze_url_label)) },
                            placeholder = { Text(stringResource(R.string.analyze_url_placeholder)) },
                            isError = urlInputError != null,
                            supportingText = if (urlInputError != null) {
                                {
                                    Text(
                                        text = urlInputError!!,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            } else {
                                null
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Link, contentDescription = null)
                            },
                            trailingIcon = if (urlInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            urlInput = ""
                                            urlInputError = null
                                        },
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.analyze_clear_url_cd),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                    } else {
                        OutlinedTextField(
                            value = songTitle,
                            onValueChange = { songTitle = it },
                            placeholder = { Text(stringResource(R.string.analyze_song_title_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = songArtist,
                            onValueChange = { songArtist = it },
                            placeholder = { Text(stringResource(R.string.analyze_artist_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = songAlbum,
                            onValueChange = { songAlbum = it },
                            placeholder = { Text(stringResource(R.string.analyze_album_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                    }

                    if (mode != "lyrics") {
                        Spacer(modifier = Modifier.height(Spacing.lg))
                        Text(
                            text = stringResource(R.string.analyze_download_format),
                            style = AppText.sectionLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        // Se reparten en varias líneas: con scroll horizontal FLAC y WAV quedaban cortados.
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DownloadFormat.entries.forEach { format ->
                                ModeChip(
                                    text = format.label,
                                    selected = selectedFormat == format,
                                    onClick = { selectedFormat = format },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Spacing.xl))

                    if (mode == "lyrics") {
                        PrimaryButton(
                            text = if (lyricsBatchInProgress) {
                                stringResource(R.string.analyze_lyrics_fetching)
                            } else {
                                stringResource(R.string.analyze_lyrics_cta)
                            },
                            enabled = !lyricsBatchInProgress &&
                                !librarySyncing &&
                                !lyricsStatsLoading &&
                                (lyricsStats?.eligibleTracks ?: 0) > 0,
                            onClick = {
                                LyricsBatchService.enqueueBatch(context)
                                showSnack(resources.getString(R.string.lyrics_batch_started_background))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                    PrimaryButton(
                        text = when {
                            mode == "song" -> stringResource(R.string.analyze_cta_song)
                            urlResolving -> stringResource(R.string.analyze_url_resolving)
                            else -> stringResource(R.string.analyze_cta_url)
                        },
                        enabled = !urlResolving && !searchingSuggestions,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                    }

                    if (activeLyricsBatch != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ActiveLyricsBatchProgressSection(
                            batch = activeLyricsBatch!!,
                            onCancel = { LyricsBatchService.cancelBatch(context) },
                        )
                    }

                    if (mode == "url") {
                        Spacer(modifier = Modifier.height(12.dp))
                        when {
                            urlResolving -> {
                                SuggestionListSkeleton()
                            }
                            urlPreviewError != null -> {
                                Text(
                                    text = urlPreviewError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            urlPreviewTracks.isNotEmpty() -> {
                                UrlPreviewSection(
                                    title = urlPreviewTitle,
                                    tracks = urlPreviewTracks,
                                    onDownloadAll = {
                                        if (urlPreviewTracks.size == 1) {
                                            val t = urlPreviewTracks[0]
                                            SongDownloadService.enqueueDownload(
                                                context = context,
                                                title = t.title,
                                                artist = t.artist,
                                                album = t.album,
                                                videoId = t.videoId,
                                                thumbnailUrl = t.thumbnailUrl,
                                                format = selectedFormat,
                                            )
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
                                    onDownloadSingle = { track ->
                                        SongDownloadService.enqueueDownload(
                                            context = context,
                                            title = track.title,
                                            artist = track.artist,
                                            album = track.album,
                                            videoId = track.videoId,
                                            thumbnailUrl = track.thumbnailUrl,
                                            format = selectedFormat,
                                        )
                                        showSnack(resources.getString(R.string.download_started_background))
                                    },
                                )
                            }
                        }
                    }

                    if (mode == "song") {
                        Spacer(modifier = Modifier.height(12.dp))
                        when {
                            searchingSuggestions -> {
                                SuggestionListSkeleton()
                            }

                            suggestionError != null -> {
                                Text(
                                    text = suggestionError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            suggestions.isNotEmpty() -> {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.analyze_results_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    suggestions.forEach { suggestion ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedSuggestion = suggestion
                                                },
                                            shape = RoundedCornerShape(Radius.md),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                            ),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    SuggestionThumbnail(
                                                        url = suggestion.thumbnailUrl,
                                                        contentDescription = suggestion.title.ifBlank {
                                                            stringResource(R.string.analyze_song_title_placeholder)
                                                        },
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        Text(
                                                            text = suggestion.title.ifBlank {
                                                                stringResource(R.string.analyze_no_title)
                                                            },
                                                            style = AppText.trackTitle,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                        Text(
                                                            text = suggestion.artist.ifBlank {
                                                                stringResource(R.string.analyze_unknown_artist)
                                                            },
                                                            style = AppText.trackArtist,
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                        )
                                                        if (suggestion.durationText.isNotBlank()) {
                                                            Text(
                                                                text = suggestion.durationText,
                                                                style = AppText.meta,
                                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                                            )
                                                        }
                                                    }
                                                    SearchSourceBadge(source = suggestion.source)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // «En curso»: la descarga activa con su progreso, sin salir de la pantalla.
            activeDownload?.let { download ->
                Spacer(modifier = Modifier.height(Spacing.xl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.analyze_in_progress),
                        style = AppText.sectionHeader,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.sm))
                ActiveDownloadRow(
                    download = download,
                    onCancel = { SongDownloadService.cancelDownload(context) },
                )
            }
        }
    }

    if (selectedSuggestion != null) {
        val suggestion = selectedSuggestion!!
        AlertDialog(
            onDismissRequest = { selectedSuggestion = null },
            title = { Text(stringResource(R.string.analyze_download_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.analyze_download_dialog_message,
                        suggestion.title,
                        suggestion.artist,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        SongDownloadService.enqueueDownload(
                            context = context,
                            title = suggestion.title,
                            artist = suggestion.artist,
                            album = suggestion.album.ifBlank { songAlbum.trim() },
                            videoId = suggestion.videoId,
                            thumbnailUrl = suggestion.thumbnailUrl,
                            format = selectedFormat,
                        )
                        selectedSuggestion = null
                        showSnack(resources.getString(R.string.download_started_background))
                    },
                ) {
                    Text(stringResource(R.string.analyze_download_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSuggestion = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

internal data class PreviewTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val album: String = "",
)

@Composable
private fun UrlPreviewSection(
    title: String,
    tracks: List<PreviewTrack>,
    onDownloadAll: () -> Unit,
    onDownloadSingle: (PreviewTrack) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(modifier = Modifier.height(Spacing.sm))
        // Insignia «detectado» con el número de canciones (lienzo «Charca»).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(horizontal = Spacing.md, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.analyze_detected_badge),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Text(
                    text = title,
                    style = AppText.sectionHeader,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = pluralStringResource(R.plurals.analyze_url_preview_playlist, tracks.size, tracks.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
        }

        PrimaryButton(
            text = if (tracks.size == 1) {
                stringResource(R.string.analyze_url_download_single)
            } else {
                stringResource(R.string.analyze_url_download_all, tracks.size)
            },
            onClick = onDownloadAll,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(4.dp))

        tracks.forEach { track ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.md))
                    .clickable { onDownloadSingle(track) }
                    .padding(vertical = Spacing.sm, horizontal = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                SuggestionThumbnail(
                    url = track.thumbnailUrl,
                    contentDescription = track.title,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = AppText.trackTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = AppText.trackArtist,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SearchSourceBadge(source: YouTubeSearchSource) {
    val label = when (source) {
        YouTubeSearchSource.YOUTUBE_MUSIC -> stringResource(R.string.analyze_search_source_ytmusic)
        YouTubeSearchSource.YOUTUBE -> stringResource(R.string.analyze_search_source_youtube)
    }
    val (backgroundColor, textColor) = when (source) {
        YouTubeSearchSource.YOUTUBE_MUSIC ->
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) to MaterialTheme.colorScheme.primary
        YouTubeSearchSource.YOUTUBE ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f) to
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    }
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
    )
}

@Composable
private fun SuggestionThumbnail(url: String, contentDescription: String) {
    val context = LocalContext.current
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    val mod = Modifier
        .size(56.dp)
        .clip(RoundedCornerShape(Radius.sm))
        .background(placeholderColor)
    if (url.isBlank()) {
        Box(modifier = mod)
    } else {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = mod,
        )
    }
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


/** Botón de descargas con la insignia ámbar del número de descargas activas. */
@Composable
private fun DownloadActivityBadge(count: Int) {
    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = pluralStringResource(R.plurals.analyze_active_downloads_cd, count, count),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(18.dp)
                .clip(CircleShape)
                .background(CharcaColors.amber),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.coerceAtMost(99).toString(),
                style = MaterialTheme.typography.labelSmall,
                color = CharcaColors.onAmber,
            )
        }
    }
}
