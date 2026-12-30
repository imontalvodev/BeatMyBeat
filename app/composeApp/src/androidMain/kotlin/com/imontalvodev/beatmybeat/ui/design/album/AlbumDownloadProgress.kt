package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState
import com.imontalvodev.beatmybeat.notifications.BeatMyBeatNotification
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

/** Barra de avance; sin [fraction] queda indeterminada. */
@Composable
private fun AlbumProgressBar(fraction: Float?) {
    val modifier = Modifier.fillMaxWidth().height(8.dp)
    if (fraction == null) {
        LinearProgressIndicator(modifier = modifier, color = AlbumColors.Red, trackColor = AlbumColors.Divider)
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = modifier,
            color = AlbumColors.Red,
            trackColor = AlbumColors.Divider,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun AlbumCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(AlbumCorner).background(AlbumColors.Field).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
internal fun AlbumActiveDownload(download: ActiveDownloadUiState, queued: Int, onCancel: () -> Unit) {
    val fraction = download.albumFraction()
    AlbumCard {
        AlbumSectionTitle(stringResource(R.string.analyze_in_progress))
        Text(download.title, style = MaterialTheme.typography.titleMedium, color = AlbumColors.Ink)
        if (download.subtitle.isNotBlank()) {
            Text(download.subtitle, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Muted)
        }
        AlbumProgressBar(fraction)
        Text(
            listOfNotNull(download.phase, fraction?.let { "${(it * 100).toInt()} %" }).joinToString(", "),
            style = MaterialTheme.typography.bodyMedium,
            color = AlbumColors.Muted,
        )
        val total = download.batchTotal
        if (download.isBatch && total != null) {
            Text(
                stringResource(R.string.lyrics_batch_progress_count, download.batchDone ?: 0, total),
                style = MaterialTheme.typography.bodyMedium,
                color = AlbumColors.Muted,
            )
        }
        if (queued > 0) {
            Text(
                stringResource(R.string.album_queued_count, queued),
                style = MaterialTheme.typography.bodyMedium,
                color = AlbumColors.Muted,
            )
        }
        TextButton(onClick = onCancel) {
            Text(
                stringResource(
                    if (queued > 0 || download.isBatch) R.string.album_cancel_all else R.string.download_cancel,
                ),
                color = AlbumColors.RedDeep,
            )
        }
    }
}

@Composable
internal fun AlbumLyricsBatchSection(state: DownloadUiState, actions: DownloadActions) {
    val lyrics = state.lyricsBatch
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val stats = lyrics.stats
        val message = when {
            lyrics.librarySyncing || lyrics.statsLoading -> stringResource(R.string.analyze_lyrics_scanning)
            !lyrics.hasTracks -> stringResource(R.string.analyze_lyrics_no_tracks)
            stats != null -> stringResource(
                R.string.album_lyrics_summary,
                stats.eligibleTracks,
                stats.cachedTracks,
                stats.pendingTracks,
            )
            else -> null
        }
        if (message != null) {
            Text(message, style = MaterialTheme.typography.titleMedium, color = AlbumColors.Ink)
        }
        AlbumPrimaryButton(
            text = stringResource(
                if (lyrics.inProgress) R.string.analyze_lyrics_fetching else R.string.analyze_lyrics_cta,
            ),
            onClick = actions.startLyricsBatch,
            enabled = lyrics.canStart,
            modifier = Modifier.fillMaxWidth(),
        )
        lyrics.activeBatch?.let { batch ->
            AlbumCard {
                AlbumSectionTitle(stringResource(R.string.lyrics_batch_title))
                Text(
                    stringResource(R.string.lyrics_batch_progress_count, batch.done, batch.total),
                    style = MaterialTheme.typography.titleMedium,
                    color = AlbumColors.Ink,
                )
                AlbumProgressBar(if (batch.total > 0) batch.done.toFloat() / batch.total else null)
                Text(
                    stringResource(R.string.album_lyrics_found, batch.found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlbumColors.Muted,
                )
                if (batch.currentTitle.isNotBlank()) {
                    Text(batch.currentTitle, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Ink)
                }
                Text(batch.phase, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.Muted)
                TextButton(onClick = actions.cancelLyricsBatch) {
                    Text(stringResource(R.string.common_cancel), color = AlbumColors.RedDeep)
                }
                Text(
                    stringResource(R.string.album_lyrics_background),
                    style = MaterialTheme.typography.bodySmall,
                    color = AlbumColors.Muted,
                )
                if (!BeatMyBeatNotification.canPostNotifications(context)) {
                    Text(
                        stringResource(R.string.download_progress_no_notification_permission),
                        style = MaterialTheme.typography.bodySmall,
                        color = AlbumColors.Muted,
                    )
                }
            }
        }
    }
}
