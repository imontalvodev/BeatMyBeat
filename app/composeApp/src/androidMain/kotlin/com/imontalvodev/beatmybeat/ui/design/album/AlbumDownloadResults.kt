package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadResultStatus
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.downloadResultStatus
import com.imontalvodev.beatmybeat.ui.feature.analyze.songMatchKey
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource

private fun DownloadUiState.statusOf(
    videoId: String,
    title: String,
    artist: String,
    libraryKeys: Set<String>,
): DownloadResultStatus = downloadResultStatus(
    videoId,
    title,
    artist,
    activeDownload?.videoId,
    queuedDownloads,
    requestedVideoIds,
    libraryKeys,
)

private fun DownloadUiState.libraryKeys(): Set<String> =
    libraryTracks.mapTo(HashSet()) { songMatchKey(it.title, it.artist) }

internal fun LazyGridScope.albumSongResults(state: DownloadUiState, actions: DownloadActions) {
    val error = state.suggestionError
    when {
        state.searchingSuggestions -> albumSkeleton()
        error != null -> full("song-error") { AlbumErrorText(error) }
        state.suggestions.isNotEmpty() -> {
            val keys = state.libraryKeys()
            items(state.suggestions, key = { "song-${it.videoId}" }) { suggestion ->
                val source = stringResource(
                    when (suggestion.source) {
                        YouTubeSearchSource.YOUTUBE_MUSIC -> R.string.analyze_search_source_ytmusic
                        YouTubeSearchSource.YOUTUBE -> R.string.analyze_search_source_youtube
                    },
                )
                val artist = suggestion.artist.ifBlank { stringResource(R.string.analyze_unknown_artist) }
                AlbumResultTile(
                    title = suggestion.title.ifBlank { stringResource(R.string.analyze_no_title) },
                    detail = listOf(artist, suggestion.durationText).filter { it.isNotBlank() }.joinToString(", "),
                    thumbnailUrl = suggestion.thumbnailUrl,
                    source = source,
                    status = state.statusOf(suggestion.videoId, suggestion.title, suggestion.artist, keys),
                    fraction = state.activeDownload?.albumFraction(),
                    onClick = { actions.selectSuggestion(suggestion) },
                )
            }
        }
    }
}

internal fun LazyGridScope.albumUrlResults(state: DownloadUiState, actions: DownloadActions) {
    val error = state.urlPreviewError
    val tracks = state.urlPreviewTracks
    when {
        state.urlResolving -> albumSkeleton()
        error != null -> full("url-error") { AlbumErrorText(error) }
        tracks.isNotEmpty() -> {
            full("detected") {
                Column {
                    Text(
                        stringResource(R.string.analyze_detected_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = AlbumColors.RedDeep,
                    )
                    AlbumSectionTitle(state.urlPreviewTitle)
                    Text(
                        pluralStringResource(R.plurals.analyze_url_preview_playlist, tracks.size, tracks.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlbumColors.Muted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    AlbumPrimaryButton(
                        text = if (tracks.size == 1) {
                            stringResource(R.string.analyze_url_download_single)
                        } else {
                            stringResource(R.string.analyze_url_download_all, tracks.size)
                        },
                        onClick = actions.downloadAll,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            val keys = state.libraryKeys()
            items(tracks.distinctBy { it.videoId }, key = { "url-${it.videoId}" }) { track ->
                AlbumResultTile(
                    title = track.title,
                    detail = track.artist,
                    thumbnailUrl = track.thumbnailUrl,
                    source = null,
                    status = state.statusOf(track.videoId, track.title, track.artist, keys),
                    fraction = state.activeDownload?.albumFraction(),
                    onClick = { actions.downloadSingle(track) },
                )
            }
        }
    }
}

private fun LazyGridScope.albumSkeleton() {
    items(4) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(AlbumCorner).background(AlbumColors.Field))
    }
}

@Composable
private fun AlbumResultTile(
    title: String,
    detail: String,
    thumbnailUrl: String,
    source: String?,
    status: DownloadResultStatus,
    fraction: Float?,
    onClick: () -> Unit,
) {
    val statusText = when (status) {
        DownloadResultStatus.Available -> null
        DownloadResultStatus.Downloading -> stringResource(R.string.design_download_downloading)
        DownloadResultStatus.Queued -> stringResource(R.string.design_download_queued)
        DownloadResultStatus.InLibrary -> stringResource(R.string.design_download_in_library)
    }
    val downloadLabel = stringResource(R.string.album_download_song, title)
    val description = listOfNotNull(title, detail, source, statusText).joinToString(", ")
    Column(
        Modifier
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = downloadLabel) {
                    onClick()
                    true
                }
            },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(AlbumCorner)) {
            val seed = remember(title) { title.hashCode().toLong() }
            AlbumPlaceholder(seed, Modifier.fillMaxSize())
            if (thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (source != null) {
                Text(
                    source,
                    style = MaterialTheme.typography.labelSmall,
                    color = AlbumColors.Ink,
                    modifier = Modifier
                        .padding(8.dp)
                        .background(AlbumColors.White, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            val corner = Modifier.align(Alignment.BottomEnd).padding(10.dp)
            when (status) {
                DownloadResultStatus.Available ->
                    StatusCircle(Icons.Rounded.Download, AlbumColors.Red, AlbumColors.White, corner)
                DownloadResultStatus.Queued ->
                    StatusCircle(Icons.Rounded.Schedule, AlbumColors.White, AlbumColors.Ink, corner)
                DownloadResultStatus.InLibrary ->
                    StatusCircle(Icons.Rounded.Check, AlbumColors.Ink, AlbumColors.White, corner)
                DownloadResultStatus.Downloading -> Box(
                    Modifier
                        .fillMaxSize()
                        .background(AlbumColors.White.copy(alpha = 0.72f))
                        .drawBehind {
                            val h = 8.dp.toPx()
                            drawRect(AlbumColors.Red, Offset(0f, size.height - h), Size(size.width * (fraction ?: 0f), h))
                        },
                ) {
                    Text(
                        fraction?.let { "${(it * 100).toInt()} %" } ?: "…",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AlbumColors.Ink,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 16.dp),
                    )
                }
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = AlbumColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            statusText ?: detail,
            style = MaterialTheme.typography.bodyMedium,
            color = AlbumColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusCircle(icon: ImageVector, background: Color, tint: Color, modifier: Modifier) {
    Box(modifier.size(48.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint)
    }
}
