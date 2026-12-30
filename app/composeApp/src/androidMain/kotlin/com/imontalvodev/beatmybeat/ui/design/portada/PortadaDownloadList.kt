package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadResultStatus
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.downloadResultStatus
import com.imontalvodev.beatmybeat.ui.feature.analyze.songMatchKey
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

internal fun LazyListScope.portadaDlSongItems(state: DownloadUiState, actions: DownloadActions) {
    val error = state.suggestionError
    when {
        state.searchingSuggestions -> item(key = "skeleton") {
            PortadaDlSkeleton(stringResource(R.string.analyze_cta_song))
        }
        error != null -> item(key = "error") { PortadaDlError(error) }
        state.suggestions.isEmpty() -> item(key = "hint") { PortadaDlHint() }
        else -> itemsIndexed(state.suggestions, key = { i, s -> "song-$i-${s.videoId}" }) { _, suggestion ->
            val title = suggestion.title.ifBlank { stringResource(R.string.analyze_no_title) }
            val status = rememberPortadaDlStatus(state, suggestion.videoId, suggestion.title, suggestion.artist)
            val source = stringResource(
                when (suggestion.source) {
                    YouTubeSearchSource.YOUTUBE_MUSIC -> R.string.analyze_search_source_ytmusic
                    YouTubeSearchSource.YOUTUBE -> R.string.analyze_search_source_youtube
                },
            )
            PortadaDlRow(
                title = title,
                subtitle = suggestion.artist.ifBlank { stringResource(R.string.analyze_unknown_artist) },
                detail = listOf(suggestion.durationText, source).filter { it.isNotBlank() }.joinToString(", "),
                thumbnailUrl = suggestion.thumbnailUrl,
                status = status,
                fraction = state.activeDownload?.fileFraction,
                // Tocar una fila en curso o en cola la pediría dos veces.
                onClick = { actions.selectSuggestion(suggestion) }.takeIf {
                    status == DownloadResultStatus.Available || status == DownloadResultStatus.InLibrary
                },
                onDownload = { actions.selectSuggestion(suggestion) },
            )
        }
    }
}

internal fun LazyListScope.portadaDlUrlItems(state: DownloadUiState, actions: DownloadActions) {
    val error = state.urlPreviewError
    val tracks = state.urlPreviewTracks
    when {
        state.urlResolving -> item(key = "skeleton") {
            PortadaDlSkeleton(stringResource(R.string.analyze_url_resolving))
        }
        error != null -> item(key = "error") { PortadaDlError(error) }
        tracks.isEmpty() -> item(key = "hint") { PortadaDlHint() }
        else -> {
            item(key = "summary") { PortadaDlSummary(tracks.size, actions.downloadAll) }
            itemsIndexed(tracks, key = { i, t -> "url-$i-${t.videoId}" }) { _, track ->
                val status = rememberPortadaDlStatus(state, track.videoId, track.title, track.artist)
                val download = { actions.downloadSingle(track) }
                PortadaDlRow(
                    title = track.title,
                    subtitle = track.artist,
                    detail = "",
                    thumbnailUrl = track.thumbnailUrl,
                    status = status,
                    fraction = state.activeDownload?.fileFraction,
                    onClick = download.takeIf { status == DownloadResultStatus.Available },
                    onDownload = download,
                )
            }
        }
    }
}

@Composable
private fun rememberPortadaDlStatus(
    state: DownloadUiState,
    videoId: String,
    title: String,
    artist: String,
): DownloadResultStatus {
    val libraryKeys = remember(state.libraryTracks) {
        state.libraryTracks.mapTo(HashSet()) { songMatchKey(it.title, it.artist) }
    }
    return downloadResultStatus(
        videoId = videoId,
        title = title,
        artist = artist,
        // El servicio solo publica el título: sin esto, otra versión de la canción parecería bajando.
        activeTitle = state.activeDownload?.title?.takeIf { videoId in state.requestedVideoIds },
        queuedDownloads = state.queuedDownloads,
        requestedVideoIds = state.requestedVideoIds,
        libraryKeys = libraryKeys,
    )
}

@Composable
private fun PortadaDlRow(
    title: String,
    subtitle: String,
    detail: String,
    thumbnailUrl: String,
    status: DownloadResultStatus,
    fraction: Float?,
    onClick: (() -> Unit)?,
    onDownload: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val downloading = status == DownloadResultStatus.Downloading
    val statusText = when (status) {
        DownloadResultStatus.Available -> null
        DownloadResultStatus.Downloading ->
            if (fraction != null) {
                stringResource(R.string.portada_des_downloading_percent, (fraction * 100).toInt().coerceIn(0, 100))
            } else {
                stringResource(R.string.design_download_downloading)
            }
        DownloadResultStatus.Queued -> stringResource(R.string.design_download_queued)
        DownloadResultStatus.InLibrary -> stringResource(R.string.design_download_in_library)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PortadaDlCover(thumbnailUrl, 76, veil = if (downloading) 1f - (fraction ?: 0f) else 0f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (statusText != null) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (downloading) accent else soft,
                )
            } else {
                listOf(subtitle, detail).filter { it.isNotBlank() }.forEach {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = soft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        when (status) {
            DownloadResultStatus.Available -> {
                val description = stringResource(R.string.portada_des_download_cd, title)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(onClick = onDownload)
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Download, null, tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            DownloadResultStatus.InLibrary -> Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, null, tint = accent, modifier = Modifier.size(26.dp))
            }
            else -> Unit
        }
    }
}

/** Miniatura del resultado; [veil] es la parte que aún falta por descargar, oscurecida desde arriba. */
@Composable
private fun PortadaDlCover(url: String, size: Int, veil: Float) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.MusicNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size.dp),
            )
        }
        if (veil > 0f) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(veil.coerceIn(0f, 1f))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
            )
        }
    }
}

/** La descarga en curso, se vea o no entre los resultados. El servicio solo sabe cancelarlo todo. */
@Composable
internal fun PortadaDlActive(download: ActiveDownloadUiState, queued: Int, onCancel: () -> Unit) {
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = download.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(download.phase, style = MaterialTheme.typography.bodyMedium, color = soft)
        val fraction = download.fileFraction
        val bar = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(3.dp)
        val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
        if (fraction != null) {
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = bar,
                trackColor = track,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        } else if (!rememberReducedMotionSetting()) {
            LinearProgressIndicator(modifier = bar, trackColor = track, gapSize = 0.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                val done = download.batchDone
                val total = download.batchTotal
                if (download.isBatch && done != null && total != null) {
                    Text(
                        stringResource(R.string.lyrics_batch_progress_count, done, total),
                        style = MaterialTheme.typography.bodyMedium,
                        color = soft,
                    )
                }
                if (queued > 0) {
                    Text(
                        stringResource(R.string.portada_des_queued_count, queued),
                        style = MaterialTheme.typography.bodyMedium,
                        color = soft,
                    )
                }
            }
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(
                        if (download.isBatch || queued > 0) {
                            R.string.portada_des_cancel_all
                        } else {
                            R.string.download_cancel
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun PortadaDlSummary(count: Int, onDownloadAll: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(
                    stringResource(R.string.analyze_detected_badge),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    pluralStringResource(R.plurals.analyze_url_preview_playlist, count, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onDownloadAll,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Text(
                if (count == 1) {
                    stringResource(R.string.analyze_url_download_single)
                } else {
                    stringResource(R.string.analyze_url_download_all, count)
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun PortadaDlHint() {
    Text(
        text = stringResource(R.string.analyze_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PortadaDlError(message: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
internal fun PortadaDlSkeleton(description: String) {
    val pulse = if (rememberReducedMotionSetting()) {
        remember { mutableStateOf(1f) }
    } else {
        rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = 1f,
            targetValue = 0.4f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "skeleton",
        )
    }
    val block = MaterialTheme.colorScheme.surface
    Column(
        Modifier
            .semantics { contentDescription = description }
            .graphicsLayer { alpha = pulse.value },
    ) {
        repeat(4) {
            Row(
                modifier = Modifier.height(88.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(76.dp).background(block, RoundedCornerShape(4.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(160.dp).height(16.dp).background(block, RoundedCornerShape(4.dp)))
                    Box(Modifier.width(96.dp).height(12.dp).background(block, RoundedCornerShape(4.dp)))
                }
            }
        }
    }
}
