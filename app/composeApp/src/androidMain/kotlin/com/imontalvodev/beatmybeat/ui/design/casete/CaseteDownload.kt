package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.feature.analyze.songMatchKey

@Composable
internal fun CaseteDownload(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) {
    val idle = state.activeDownload == null
    // Al terminar una descarga se vuelve a escanear para marcar «En tu biblioteca».
    LaunchedEffect(idle) { if (idle && state.requestedVideoIds.isNotEmpty()) actions.refreshLibrary() }
    val libraryKeys = remember(state.libraryTracks) {
        state.libraryTracks.mapTo(HashSet()) { songMatchKey(it.title, it.artist) }
    }
    val row = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(horizontal = 12.dp)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(CaseteColors.BrownShelf),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") { DownloadHeader(state, actions) }
        state.activeDownload?.let { download ->
            item(key = "active") { Box(row) { ActiveCard(download, state.queuedDownloads, actions.cancelDownload) } }
        }
        when (state.mode) {
            "lyrics" -> item(key = "lyrics") { Box(row) { LyricsBatchCard(state.lyricsBatch, actions) } }
            "url" -> urlResults(state, actions, libraryKeys, row)
            else -> songResults(state, actions, libraryKeys, row)
        }
        val nothing = when (state.mode) {
            "url" -> !state.urlResolving && state.urlPreviewError == null && state.urlPreviewTracks.isEmpty()
            "song" -> !state.searchingSuggestions && state.suggestionError == null && state.suggestions.isEmpty()
            else -> false
        }
        if (nothing && state.activeDownload == null) {
            item(key = "hint") {
                Text(
                    stringResource(R.string.analyze_subtitle),
                    style = CaseteTypography.bodyLarge,
                    color = CaseteColors.Cream,
                    textAlign = TextAlign.Center,
                    modifier = row.padding(vertical = 24.dp, horizontal = 20.dp),
                )
            }
        }
        item(key = "end") { Box(Modifier.padding(bottom = 8.dp)) }
    }

    state.selectedSuggestion?.let { suggestion ->
        CaseteDialog(
            title = stringResource(R.string.analyze_download_dialog_title),
            onDismiss = actions.dismissSuggestion,
            buttons = {
                DialogKey(stringResource(R.string.common_cancel), actions.dismissSuggestion)
                DialogKey(
                    stringResource(R.string.analyze_download_confirm),
                    actions.confirmSuggestionDownload,
                    KeyColor.Red,
                )
            },
        ) {
            DialogText(
                stringResource(R.string.analyze_download_dialog_message, suggestion.title, suggestion.artist),
            )
        }
    }
}
