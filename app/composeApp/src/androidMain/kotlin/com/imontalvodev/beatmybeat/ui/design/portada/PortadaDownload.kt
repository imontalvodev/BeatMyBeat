package com.imontalvodev.beatmybeat.ui.design.portada

import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile

@Composable
internal fun PortadaDownload(state: DownloadUiState, actions: DownloadActions, modifier: Modifier) {
    var searched by rememberSaveable { mutableStateOf("") }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Marca como «En tu biblioteca» lo que ya se tiene, al entrar y al terminar cada descarga.
    LaunchedEffect(state.activeDownload?.title) { actions.refreshLibrary() }

    val onSubmit = {
        if (state.mode == "song") {
            searched = listOf(state.songTitle, state.songArtist, state.songAlbum)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }
        actions.submit()
    }

    PortadaDlKeyboardBox(modifier) {
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                PortadaDlResults(state, actions, searched, Modifier.weight(1f).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    PortadaDlDock(state, actions, onSubmit, Modifier)
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val dockMax = maxHeight
                Column(Modifier.fillMaxSize()) {
                    PortadaDlResults(state, actions, searched, Modifier.weight(1f).fillMaxWidth())
                    PortadaDlDock(state, actions, onSubmit, Modifier.heightIn(max = dockMax))
                }
            }
        }
    }

    state.selectedSuggestion?.let { suggestion ->
        AlertDialog(
            onDismissRequest = actions.dismissSuggestion,
            title = { Text(stringResource(R.string.analyze_download_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.analyze_download_dialog_message,
                        suggestion.title.ifBlank { stringResource(R.string.analyze_no_title) },
                        suggestion.artist.ifBlank { stringResource(R.string.analyze_unknown_artist) },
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

/**
 * El contenido ya viene recortado por la barra inferior sin consumir los márgenes del sistema, así
 * que `imePadding` contaría la barra dos veces: solo se añade lo que el teclado tapa de verdad.
 */
@Composable
private fun PortadaDlKeyboardBox(modifier: Modifier, content: @Composable () -> Unit) {
    val palette = currentBeatMyBeatThemeProfile()
    val density = LocalDensity.current
    val ime = WindowInsets.ime.getBottom(density)
    var spaceBelow by remember { mutableStateOf(0) }
    PortadaDlResizeWithKeyboard()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
            .onGloballyPositioned {
                val root = it.findRootCoordinates()
                spaceBelow = (root.size.height - (it.positionInRoot().y + it.size.height)).toInt()
                    .coerceAtLeast(0)
            },
    ) {
        Box(Modifier.fillMaxSize().padding(bottom = with(density) { (ime - spaceBelow).coerceAtLeast(0).toDp() })) {
            content()
        }
    }
}

/** Sin esto Android desplaza la ventana entera y los resultados se salen por arriba. */
@Composable
private fun PortadaDlResizeWithKeyboard() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val previous = window.attributes.softInputMode
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose { window.setSoftInputMode(previous) }
    }
}

@Composable
private fun PortadaDlResults(
    state: DownloadUiState,
    actions: DownloadActions,
    searched: String,
    modifier: Modifier,
) {
    val showingSearch = state.mode == "song" && searched.isNotBlank() &&
        (state.suggestions.isNotEmpty() || state.searchingSuggestions || state.suggestionError != null)
    val title = when {
        showingSearch -> stringResource(R.string.portada_des_results_for, searched)
        state.mode == "url" && state.urlPreviewTracks.isNotEmpty() -> state.urlPreviewTitle
        else -> stringResource(R.string.nav_download)
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    ) {
        item(key = "header") { PortadaDlHeader(title, state) }
        state.activeDownload?.let { download ->
            item(key = "active") { PortadaDlActive(download, state.queuedDownloads, actions.cancelDownload) }
        }
        when (state.mode) {
            "lyrics" -> item(key = "lyrics") { PortadaDlLyrics(state.lyricsBatch, actions.cancelLyricsBatch) }
            "song" -> portadaDlSongItems(state, actions)
            else -> portadaDlUrlItems(state, actions)
        }
    }
}

@Composable
private fun PortadaDlHeader(title: String, state: DownloadUiState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.02).em),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        state.activeDownload?.let { download ->
            val remaining = if (download.isBatch) {
                ((download.batchTotal ?: 1) - (download.batchDone ?: 0)).coerceAtLeast(1)
            } else {
                1
            }
            val count = remaining + state.queuedDownloads
            val description = pluralStringResource(R.plurals.analyze_active_downloads_cd, count, count)
            Row(
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Outlined.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}
