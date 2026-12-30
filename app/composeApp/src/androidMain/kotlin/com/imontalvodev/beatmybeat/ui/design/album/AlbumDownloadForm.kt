package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

@Composable
internal fun AlbumCountBadge(count: Int, description: String) {
    Box(
        Modifier
            .size(40.dp)
            .background(AlbumColors.Red, CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            count.coerceAtMost(99).toString(),
            style = MaterialTheme.typography.labelLarge,
            color = AlbumColors.White,
        )
    }
}

@Composable
internal fun AlbumModeSelector(mode: String, onSelect: (String) -> Unit) {
    val modes = listOf(
        "url" to R.string.analyze_tab_url,
        "song" to R.string.analyze_tab_song,
        "lyrics" to R.string.analyze_tab_lyrics,
    )
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modes.forEach { (id, label) ->
            val selected = mode == id
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(if (selected) AlbumColors.Ink else AlbumColors.Field)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(id) })
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) AlbumColors.White else AlbumColors.Ink,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun AlbumDownloadForm(state: DownloadUiState, actions: DownloadActions) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        actions.submit()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.mode == "url") {
            val error = state.urlInputError
            AlbumInput(
                value = state.urlInput,
                onChange = actions.setUrl,
                placeholder = stringResource(R.string.analyze_url_label),
                onSubmit = submit,
                isError = error != null,
                keyboardType = KeyboardType.Uri,
                leading = { Icon(Icons.Rounded.Link, contentDescription = null) },
                onClear = actions.clearUrl,
                clearLabel = stringResource(R.string.analyze_clear_url_cd),
            )
            if (error != null) AlbumErrorText(error)
        } else {
            AlbumInput(
                value = state.songTitle,
                onChange = actions.setSongTitle,
                placeholder = stringResource(R.string.analyze_song_title_placeholder),
                onSubmit = submit,
                leading = { Icon(Icons.Rounded.Search, contentDescription = null) },
                onClear = { actions.setSongTitle("") },
                clearLabel = stringResource(R.string.player_search_clear_cd),
            )
            AlbumInput(state.songArtist, actions.setSongArtist, stringResource(R.string.analyze_artist_placeholder), submit)
            AlbumInput(state.songAlbum, actions.setSongAlbum, stringResource(R.string.analyze_album_placeholder), submit)
        }
        AlbumPrimaryButton(
            text = stringResource(
                when {
                    state.mode == "song" -> R.string.analyze_cta_song
                    state.urlResolving -> R.string.analyze_url_resolving
                    else -> R.string.analyze_cta_url
                },
            ),
            onClick = submit,
            enabled = !state.urlResolving && !state.searchingSuggestions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun AlbumErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = AlbumColors.RedDeep)
}

@Composable
private fun AlbumInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    leading: (@Composable () -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    clearLabel: String = "",
) {
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        singleLine = true,
        isError = isError,
        shape = AlbumCorner,
        colors = albumFieldColors(),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = leading,
        trailingIcon = if (onClear != null && value.isNotEmpty()) {
            { AlbumIconButton(Icons.Rounded.Close, clearLabel, onClear) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = keyboardType),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
    )
}

/** Formato de audio: texto con raya roja bajo el elegido. */
@Composable
internal fun AlbumFormatTabs(selected: DownloadFormat, onSelect: (DownloadFormat) -> Unit) {
    val label = stringResource(R.string.analyze_download_format)
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .semantics { contentDescription = label },
    ) {
        DownloadFormat.entries.forEach { format ->
            val isSelected = format == selected
            Box(
                Modifier
                    .widthIn(min = 56.dp)
                    .heightIn(min = 48.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(format) })
                    .drawBehind {
                        if (isSelected) {
                            val h = 4.dp.toPx()
                            drawRect(AlbumColors.Red, Offset(4.dp.toPx(), size.height - h), Size(size.width - 8.dp.toPx(), h))
                        }
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    format.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) AlbumColors.Ink else AlbumColors.Muted,
                )
            }
        }
    }
}
