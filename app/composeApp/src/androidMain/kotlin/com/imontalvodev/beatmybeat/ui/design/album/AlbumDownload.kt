package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

@Composable
internal fun AlbumDownload(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) {
    // Al terminar una descarga hay que volver a escanear para marcarla como «En tu biblioteca».
    var wasDownloading by remember { mutableStateOf(false) }
    val downloading = state.activeDownload != null
    LaunchedEffect(downloading) {
        if (wasDownloading && !downloading) actions.refreshLibrary()
        wasDownloading = downloading
    }

    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        val columns = if (maxWidth < 600.dp) GridCells.Adaptive(135.dp) else GridCells.Adaptive(170.dp)
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            full("title") { DownloadTitle(state) }
            full("modes") { AlbumModeSelector(state.mode, actions.setMode) }
            if (state.mode == "lyrics") {
                full("lyrics") { AlbumLyricsBatchSection(state, actions) }
            } else {
                full("form") { AlbumDownloadForm(state, actions) }
                full("formats") { AlbumFormatTabs(state.selectedFormat, actions.setFormat) }
            }
            if (state.activeDownload != null) {
                full("active") { AlbumActiveDownload(state.activeDownload, state.queuedDownloads, actions.cancelDownload) }
            }
            when (state.mode) {
                "url" -> albumUrlResults(state, actions)
                "song" -> albumSongResults(state, actions)
            }
        }
    }

    state.selectedSuggestion?.let { suggestion ->
        AlbumDialog(
            title = stringResource(R.string.analyze_download_dialog_title),
            onDismiss = actions.dismissSuggestion,
            confirmText = stringResource(R.string.analyze_download_confirm),
            onConfirm = actions.confirmSuggestionDownload,
            dismissText = stringResource(R.string.common_cancel),
        ) {
            Text(
                stringResource(R.string.analyze_download_dialog_message, suggestion.title, suggestion.artist),
                style = MaterialTheme.typography.titleSmall,
                color = AlbumColors.Muted,
            )
        }
    }
}

internal fun LazyGridScope.full(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun DownloadTitle(state: DownloadUiState) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        AlbumScreenTitle(stringResource(R.string.nav_download), Modifier.weight(1f))
        val download = state.activeDownload
        if (download != null) {
            val active = if (download.isBatch) {
                ((download.batchTotal ?: 1) - (download.batchDone ?: 0)).coerceAtLeast(1)
            } else {
                1
            }
            val count = active + state.queuedDownloads
            AlbumCountBadge(count, pluralStringResource(R.plurals.analyze_active_downloads_cd, count, count))
        }
    }
}
