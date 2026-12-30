package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

/** Parte roja: modo, datos de búsqueda y formato. */
@Composable
internal fun DownloadHeader(state: DownloadUiState, actions: DownloadActions) {
    Column(
        Modifier.fillMaxWidth().background(CaseteColors.Red).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ScreenTitle(stringResource(R.string.nav_download), Modifier.weight(1f), Color.White)
                DownloadCount(state)
            }
            ModeKeys(state.mode, actions.setMode)
            if (state.mode != "lyrics") {
                SearchFields(state, actions)
                FormatKeys(state.selectedFormat, actions.setFormat)
            }
        }
    }
}

@Composable
private fun DownloadCount(state: DownloadUiState) {
    val download = state.activeDownload ?: return
    val batch = if (download.isBatch) {
        ((download.batchTotal ?: 1) - (download.batchDone ?: 0)).coerceAtLeast(1)
    } else {
        1
    }
    val count = batch + state.queuedDownloads
    val description = pluralStringResource(R.plurals.analyze_active_downloads_cd, count, count)
    Box(
        Modifier
            .heightIn(min = 36.dp)
            .widthIn(min = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CaseteColors.YellowLight)
            .padding(horizontal = 10.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(count.toString(), style = CaseteTypography.titleLarge, color = CaseteColors.Brown)
    }
}

@Composable
private fun ModeKeys(mode: String, setMode: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            "url" to R.string.analyze_tab_url,
            "song" to R.string.analyze_tab_song,
            "lyrics" to R.string.analyze_tab_lyrics,
        ).forEach { (id, label) ->
            CaseteKey(
                label = stringResource(label),
                onClick = { setMode(id) },
                selected = mode == id,
                height = 44.dp,
                travel = 4.dp,
                shadow = CaseteColors.RedShadow,
                labelSize = 17.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SearchFields(state: DownloadUiState, actions: DownloadActions) {
    val focus = LocalFocusManager.current
    val busy = state.urlResolving || state.searchingSuggestions
    val submit = {
        if (!busy) {
            focus.clearFocus()
            actions.submit()
        }
    }
    val keyboard = KeyboardOptions(imeAction = ImeAction.Search)
    val onSearch = KeyboardActions(onSearch = { submit() })

    if (state.mode == "url") {
        val error = state.urlInputError
        PaperField(
            value = state.urlInput,
            onValueChange = actions.setUrl,
            label = stringResource(R.string.analyze_url_label),
            error = error != null,
            modifier = if (error != null) Modifier.semantics { error(error) } else Modifier,
            keyboardOptions = keyboard.copy(keyboardType = KeyboardType.Uri),
            keyboardActions = onSearch,
            trailing = {
                if (state.urlInput.isNotEmpty()) {
                    CaseteIconButton(
                        CaseteIcons.Close,
                        stringResource(R.string.analyze_clear_url_cd),
                        actions.clearUrl,
                    )
                }
                SubmitButton(busy, stringResource(R.string.analyze_cta_url), submit)
            },
        )
        if (error != null) {
            Text(error, style = CaseteTypography.titleMedium, color = Color.White)
        }
    } else {
        PaperField(
            value = state.songTitle,
            onValueChange = actions.setSongTitle,
            label = stringResource(R.string.analyze_song_title_placeholder),
            handwritten = true,
            keyboardOptions = keyboard,
            keyboardActions = onSearch,
            trailing = { SubmitButton(busy, stringResource(R.string.analyze_cta_song), submit) },
        )
        PaperField(
            value = state.songArtist,
            onValueChange = actions.setSongArtist,
            label = stringResource(R.string.analyze_artist_placeholder),
            keyboardOptions = keyboard,
            keyboardActions = onSearch,
        )
        PaperField(
            value = state.songAlbum,
            onValueChange = actions.setSongAlbum,
            label = stringResource(R.string.analyze_album_placeholder),
            keyboardOptions = keyboard,
            keyboardActions = onSearch,
        )
    }
}

@Composable
private fun SubmitButton(busy: Boolean, description: String, onClick: () -> Unit) {
    if (busy) {
        Box(Modifier.padding(12.dp)) {
            CircularProgressIndicator(Modifier.padding(2.dp), color = CaseteColors.RedDeep, strokeWidth = 2.dp)
        }
    } else {
        CaseteIconButton(CaseteIcons.Search, description, onClick)
    }
}

@Composable
private fun FormatKeys(selected: DownloadFormat, setFormat: (DownloadFormat) -> Unit) {
    val description = stringResource(R.string.analyze_download_format)
    Row(
        Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DownloadFormat.entries.forEach { format ->
            CaseteKey(
                label = format.label,
                onClick = { setFormat(format) },
                selected = selected == format,
                height = 48.dp,
                travel = 4.dp,
                shadow = CaseteColors.RedShadow,
                labelSize = 17.sp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
