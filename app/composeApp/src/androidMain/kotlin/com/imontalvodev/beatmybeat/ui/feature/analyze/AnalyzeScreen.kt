package com.imontalvodev.beatmybeat.ui.feature.analyze

import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.LocalDesignScreens
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.ui.text.style.TextOverflow
import com.imontalvodev.beatmybeat.ui.theme.ActiveLyricsBatchProgressSection
@Composable
fun AnalyzeScreen(
    modifier: Modifier = Modifier,
) {
    val controller = rememberDownloadController()
    LocalDesignScreens.current.Download(controller.state, controller.actions, modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClasicoDownload(
    state: DownloadUiState,
    actions: DownloadActions,
    modifier: Modifier = Modifier,
) {
    val palette = currentBeatMyBeatThemeProfile()
    val backgroundBrush = remember(palette.id) {
        Brush.verticalGradient(
            colors = listOf(palette.backgroundTop, palette.backgroundBottom),
        )
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val mode = state.mode
    val urlInput = state.urlInput
    val urlInputError = state.urlInputError
    val urlResolving = state.urlResolving
    val urlPreviewTitle = state.urlPreviewTitle
    val urlPreviewTracks = state.urlPreviewTracks
    val urlPreviewError = state.urlPreviewError
    val songTitle = state.songTitle
    val songArtist = state.songArtist
    val songAlbum = state.songAlbum
    val searchingSuggestions = state.searchingSuggestions
    val suggestionError = state.suggestionError
    val suggestions = state.suggestions
    val selectedFormat = state.selectedFormat
    val activeDownload = state.activeDownload
    val queuedDownloads = state.queuedDownloads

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
                        onClick = { actions.setMode(id) },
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
                            state.lyricsBatch.librarySyncing || state.lyricsBatch.statsLoading -> {
                                Text(
                                    text = stringResource(R.string.analyze_lyrics_scanning),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                SuggestionListSkeleton()
                            }
                            !state.lyricsBatch.hasTracks -> {
                                Text(
                                    text = stringResource(R.string.analyze_lyrics_no_tracks),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                )
                            }
                            else -> {
                                val stats = state.lyricsBatch.stats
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
                            onValueChange = actions.setUrl,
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
                                    IconButton(onClick = actions.clearUrl) {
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
                            onValueChange = actions.setSongTitle,
                            placeholder = { Text(stringResource(R.string.analyze_song_title_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = songArtist,
                            onValueChange = actions.setSongArtist,
                            placeholder = { Text(stringResource(R.string.analyze_artist_placeholder)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.lg),
                            colors = charcaFieldColors(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = songAlbum,
                            onValueChange = actions.setSongAlbum,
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
                                    onClick = { actions.setFormat(format) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(Spacing.xl))

                    if (mode == "lyrics") {
                        PrimaryButton(
                            text = if (state.lyricsBatch.inProgress) {
                                stringResource(R.string.analyze_lyrics_fetching)
                            } else {
                                stringResource(R.string.analyze_lyrics_cta)
                            },
                            enabled = state.lyricsBatch.canStart,
                            onClick = actions.startLyricsBatch,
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
                            actions.submit()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    }

                    state.lyricsBatch.activeBatch?.let { batch ->
                        Spacer(modifier = Modifier.height(12.dp))
                        ActiveLyricsBatchProgressSection(
                            batch = batch,
                            onCancel = actions.cancelLyricsBatch,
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
                                    onDownloadAll = actions.downloadAll,
                                    onDownloadSingle = actions.downloadSingle,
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
                                                    actions.selectSuggestion(suggestion)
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
                    onCancel = actions.cancelDownload,
                )
            }
        }
    }

    if (state.selectedSuggestion != null) {
        val suggestion = state.selectedSuggestion
        AlertDialog(
            onDismissRequest = actions.dismissSuggestion,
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
                TextButton(onClick = actions.confirmSuggestionDownload) {
                    Text(stringResource(R.string.analyze_download_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.dismissSuggestion) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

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
