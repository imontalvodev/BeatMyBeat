package com.imontalvodev.beatmybeat.ui.design.casete

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.LyricsBatchState

@Composable
private fun DownloadInsert(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(CaseteColors.Paper)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun InsertText(text: String, muted: Boolean = false) {
    Text(
        text,
        style = if (muted) CaseteTypography.bodyMedium else CaseteTypography.bodyLarge,
        color = if (muted) CaseteColors.Muted else CaseteColors.Brown,
    )
}

@Composable
private fun RedKey(label: String, onClick: () -> Unit, enabled: Boolean = true, description: String? = null) {
    CaseteKey(
        label = label,
        onClick = onClick,
        enabled = enabled,
        description = description,
        color = KeyColor.Red,
        height = 52.dp,
        travel = 4.dp,
        shadow = CaseteColors.Brown.copy(alpha = 0.45f),
        labelSize = 17.sp,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Descarga en curso. Cancelar detiene todo, también lo que espera en cola, y lo dice. */
@Composable
internal fun ActiveCard(download: ActiveDownloadUiState, queued: Int, onCancel: () -> Unit) {
    DownloadInsert {
        Text(
            stringResource(R.string.analyze_in_progress),
            style = CaseteTypography.titleLarge,
            color = CaseteColors.RedDeep,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                download.title.ifBlank { stringResource(R.string.download_song_title) },
                style = HandTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            download.fileFraction?.let {
                Text("${(it * 100).toInt()} %", style = CaseteTypography.titleLarge, color = CaseteColors.Brown)
            }
        }
        CaseteProgressOnPaper(downloadFraction(download))
        InsertText(download.phase.ifBlank { stringResource(R.string.download_processing) }, muted = true)
        val total = download.batchTotal ?: 0
        if (download.isBatch && total > 0) {
            val number = ((download.batchDone ?: 0) + download.batchFailed + 1).coerceAtMost(total)
            InsertText(stringResource(R.string.casete_batch_count, number, total), muted = true)
        }
        if (queued > 0) InsertText(stringResource(R.string.casete_queued_more, queued), muted = true)
        val all = download.isBatch || queued > 0
        RedKey(
            label = stringResource(if (all) R.string.casete_cancel_all else R.string.download_cancel),
            onClick = onCancel,
            description = if (all) stringResource(R.string.casete_cancel_all_cd) else null,
        )
    }
}

@Composable
private fun CaseteProgressOnPaper(fraction: Float?) {
    val modifier = Modifier.fillMaxWidth()
    if (fraction == null) {
        LinearProgressIndicator(modifier = modifier, color = CaseteColors.Red, trackColor = CaseteColors.Ruled)
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = modifier,
            color = CaseteColors.Red,
            trackColor = CaseteColors.Ruled,
            drawStopIndicator = {},
        )
    }
}

/** Lote de letras de toda la biblioteca. */
@Composable
internal fun LyricsBatchCard(batch: LyricsBatchState, actions: DownloadActions) {
    val context = LocalContext.current
    DownloadInsert {
        val active = batch.activeBatch
        when {
            active != null -> {
                Text(
                    stringResource(R.string.lyrics_batch_title),
                    style = CaseteTypography.titleLarge,
                    color = CaseteColors.RedDeep,
                    modifier = Modifier.semantics { heading() },
                )
                InsertText(stringResource(R.string.lyrics_batch_progress_count, active.done, active.total))
                CaseteProgressOnPaper(if (active.total > 0) active.done.toFloat() / active.total else null)
                Text(active.currentTitle, style = HandTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                InsertText(active.phase, muted = true)
                InsertText(
                    stringResource(R.string.lyrics_batch_stats_line, active.found, active.notFound, active.skipped),
                    muted = true,
                )
                InsertText(stringResource(R.string.download_progress_background_hint), muted = true)
                RedKey(stringResource(R.string.common_cancel), actions.cancelLyricsBatch)
            }
            batch.librarySyncing || batch.statsLoading ->
                InsertText(stringResource(R.string.analyze_lyrics_scanning))
            !batch.hasTracks -> InsertText(stringResource(R.string.analyze_lyrics_no_tracks))
            else -> {
                batch.stats?.let {
                    InsertText(
                        stringResource(
                            R.string.analyze_lyrics_summary,
                            it.eligibleTracks,
                            it.cachedTracks,
                            it.pendingTracks,
                        ),
                    )
                }
                RedKey(
                    stringResource(R.string.analyze_lyrics_cta),
                    actions.startLyricsBatch,
                    enabled = batch.canStart,
                )
            }
        }
        val notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!notifications) {
            InsertText(stringResource(R.string.download_progress_no_notification_permission), muted = true)
        }
    }
}
