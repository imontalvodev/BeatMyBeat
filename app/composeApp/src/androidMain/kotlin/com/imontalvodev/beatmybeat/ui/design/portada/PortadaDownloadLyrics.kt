package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveLyricsBatchUiState
import com.imontalvodev.beatmybeat.notifications.BeatMyBeatNotification
import com.imontalvodev.beatmybeat.ui.feature.analyze.LyricsBatchState

/** Recuento y progreso del lote de letras; lo usan Descargar y el diálogo de Ajustes. */
@Composable
internal fun PortadaDlLyrics(state: LyricsBatchState, onCancel: () -> Unit) {
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyLarge
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val batch = state.activeBatch
        when {
            batch != null -> PortadaDlBatch(batch, onCancel)
            state.librarySyncing || state.statsLoading -> {
                Text(stringResource(R.string.analyze_lyrics_scanning), style = body, color = soft)
                PortadaDlSkeleton(stringResource(R.string.analyze_lyrics_scanning))
            }
            !state.hasTracks -> Text(stringResource(R.string.analyze_lyrics_no_tracks), style = body, color = soft)
            else -> state.stats?.let { stats ->
                PortadaDlStat(stats.eligibleTracks, R.string.portada_des_stat_detected)
                PortadaDlStat(stats.cachedTracks, R.string.portada_des_stat_with)
                PortadaDlStat(stats.pendingTracks, R.string.portada_des_stat_pending)
            }
        }
    }
}

@Composable
private fun PortadaDlStat(value: Int, label: Int) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PortadaDlBatch(batch: ActiveLyricsBatchUiState, onCancel: () -> Unit) {
    val context = LocalContext.current
    val text = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodyMedium
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.lyrics_batch_progress_count, batch.done, batch.total),
            style = MaterialTheme.typography.headlineLarge,
            color = text,
        )
        LinearProgressIndicator(
            progress = { if (batch.total > 0) (batch.done.toFloat() / batch.total).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(3.dp),
            trackColor = text.copy(alpha = 0.18f),
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            stringResource(R.string.lyrics_batch_stats_line, batch.found, batch.notFound, batch.skipped),
            style = small,
            color = soft,
        )
        if (batch.currentTitle.isNotBlank()) {
            Text(batch.currentTitle, style = MaterialTheme.typography.titleMedium, color = text)
        }
        Text(batch.phase, style = small, color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.download_cancel))
        }
        Text(stringResource(R.string.download_progress_background_hint), style = small, color = soft)
        if (!BeatMyBeatNotification.canPostNotifications(context)) {
            Text(stringResource(R.string.download_progress_no_notification_permission), style = small, color = soft)
        }
    }
}
