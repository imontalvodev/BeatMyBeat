package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadResultStatus
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.downloadResultStatus
import com.imontalvodev.beatmybeat.ui.network.YouTubeSearchSource

private fun DownloadUiState.statusOf(videoId: String, title: String, artist: String, libraryKeys: Set<String>) =
    downloadResultStatus(
        videoId = videoId,
        title = title,
        artist = artist,
        activeVideoId = activeDownload?.videoId,
        queuedDownloads = queuedDownloads,
        requestedVideoIds = requestedVideoIds,
        libraryKeys = libraryKeys,
    )

internal fun LazyListScope.songResults(
    state: DownloadUiState,
    actions: DownloadActions,
    libraryKeys: Set<String>,
    row: Modifier,
) {
    val error = state.suggestionError
    when {
        state.searchingSuggestions -> item(key = "searching") { TapeSkeleton() }
        error != null -> item(key = "song_error") { Box(row) { ErrorCard(error) } }
        else -> items(state.suggestions, key = { "s_${it.videoId}" }) { suggestion ->
            val title = suggestion.title.ifBlank { stringResource(R.string.analyze_no_title) }
            val source = stringResource(
                when (suggestion.source) {
                    YouTubeSearchSource.YOUTUBE_MUSIC -> R.string.analyze_search_source_ytmusic
                    YouTubeSearchSource.YOUTUBE -> R.string.analyze_search_source_youtube
                },
            )
            Box(row) {
                ResultTape(
                    videoId = suggestion.videoId,
                    title = title,
                    artist = suggestion.artist.ifBlank { stringResource(R.string.analyze_unknown_artist) },
                    thumbnail = suggestion.thumbnailUrl,
                    details = listOf(source, suggestion.durationText),
                    status = state.statusOf(suggestion.videoId, suggestion.title, suggestion.artist, libraryKeys),
                    fraction = state.activeDownload?.fileFraction,
                    onClick = { actions.selectSuggestion(suggestion) },
                )
            }
        }
    }
}

internal fun LazyListScope.urlResults(
    state: DownloadUiState,
    actions: DownloadActions,
    libraryKeys: Set<String>,
    row: Modifier,
) {
    val error = state.urlPreviewError
    val tracks = state.urlPreviewTracks
    when {
        state.urlResolving -> item(key = "resolving") {
            Column {
                Text(
                    stringResource(R.string.analyze_url_resolving),
                    style = CaseteTypography.titleMedium,
                    color = CaseteColors.Cream,
                    modifier = row.padding(top = 12.dp, start = 8.dp),
                )
                TapeSkeleton()
            }
        }
        error != null -> item(key = "url_error") { Box(row) { ErrorCard(error) } }
        tracks.isNotEmpty() -> {
            item(key = "preview") { Box(row) { PreviewCard(state.urlPreviewTitle, tracks.size, actions.downloadAll) } }
            items(tracks.distinctBy { it.videoId }, key = { "u_${it.videoId}" }) { track ->
                Box(row) {
                    ResultTape(
                        videoId = track.videoId,
                        title = track.title,
                        artist = track.artist,
                        thumbnail = track.thumbnailUrl,
                        details = emptyList(),
                        status = state.statusOf(track.videoId, track.title, track.artist, libraryKeys),
                        fraction = state.activeDownload?.fileFraction,
                        onClick = { actions.downloadSingle(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    ShelfCard(title = message, body = null, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun PreviewCard(title: String, count: Int, onDownloadAll: () -> Unit) {
    Column(
        Modifier
            .padding(top = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(CaseteColors.Paper)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(CaseteIcons.Check, contentDescription = null, tint = CaseteColors.RedDeep, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.analyze_detected_badge),
                style = CaseteTypography.labelMedium,
                color = CaseteColors.RedDeep,
            )
        }
        Text(title, style = HandTitle.copy(fontSize = 22.sp, lineHeight = 26.sp), modifier = Modifier.semantics { heading() })
        Text(
            pluralStringResource(R.plurals.analyze_url_preview_playlist, count, count),
            style = CaseteTypography.bodyMedium,
            color = CaseteColors.Muted,
        )
        CaseteKey(
            label = if (count == 1) {
                stringResource(R.string.analyze_url_download_single)
            } else {
                stringResource(R.string.analyze_url_download_all, count)
            },
            icon = null,
            onClick = onDownloadAll,
            color = KeyColor.Red,
            height = 52.dp,
            travel = 4.dp,
            shadow = CaseteColors.Brown.copy(alpha = 0.45f),
            labelSize = 17.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ResultTape(
    videoId: String,
    title: String,
    artist: String,
    thumbnail: String,
    details: List<String>,
    status: DownloadResultStatus,
    fraction: Float?,
    onClick: () -> Unit,
) {
    val seed = videoId.hashCode().toLong()
    TapeRow(
        color = tapeColor(seed),
        cover = { UrlCover(thumbnail, seed, 46.dp) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        trailing = { StatusMark(status, fraction, title) },
    ) {
        Column(Modifier.padding(vertical = 2.dp)) {
            Text(title, style = HandTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(artist, style = LabelSmallText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (details.any { it.isNotBlank() }) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    details.filter { it.isNotBlank() }.forEach {
                        Text(it, style = LabelSmallText.copy(fontSize = 13.sp), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMark(status: DownloadResultStatus, fraction: Float?, title: String) {
    val percent = ((fraction ?: 0f) * 100).toInt()
    val description = when (status) {
        DownloadResultStatus.Available -> stringResource(R.string.casete_download_of, title)
        DownloadResultStatus.Downloading -> stringResource(R.string.casete_status_percent, percent)
        DownloadResultStatus.Queued -> stringResource(R.string.design_download_queued)
        DownloadResultStatus.InLibrary -> stringResource(R.string.design_download_in_library)
    }
    Box(
        Modifier
            .widthIn(min = 48.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            DownloadResultStatus.Available -> Box(
                Modifier.size(width = 48.dp, height = 44.dp).clip(RoundedCornerShape(6.dp)).background(CaseteColors.Cream),
                contentAlignment = Alignment.Center,
            ) {
                Icon(CaseteIcons.Download, contentDescription = null, tint = CaseteColors.Brown)
            }
            DownloadResultStatus.Downloading -> Text(
                "$percent %",
                style = CaseteTypography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            DownloadResultStatus.Queued -> Icon(CaseteIcons.Clock, contentDescription = null, tint = Color.White)
            DownloadResultStatus.InLibrary -> Icon(CaseteIcons.Check, contentDescription = null, tint = Color.White)
        }
    }
}
