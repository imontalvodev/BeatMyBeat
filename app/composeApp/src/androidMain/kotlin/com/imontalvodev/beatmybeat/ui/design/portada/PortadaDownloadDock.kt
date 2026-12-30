package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadActions
import com.imontalvodev.beatmybeat.ui.feature.analyze.DownloadUiState

/** Modos, campos de búsqueda y formato: abajo, al alcance del pulgar. */
@Composable
internal fun PortadaDlDock(
    state: DownloadUiState,
    actions: DownloadActions,
    onSubmit: () -> Unit,
    modifier: Modifier,
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        if (!state.urlResolving && !state.searchingSuggestions) {
            focus.clearFocus()
            keyboard?.hide()
            onSubmit()
        }
    }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    // Sin sitio para el texto junto al formato, este sube a la fila de modos.
    val narrow = configuration.screenWidthDp < 360 * density.fontScale
    // Con el teclado abierto en una pantalla baja, los modos se apartan para no tapar los campos.
    val ime = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val cramped = ime > 0.dp && configuration.screenHeightDp.dp - ime < 460.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!cramped) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PortadaDlModes(state.mode, actions.setMode, Modifier.weight(1f))
                if (narrow && state.mode != "lyrics") PortadaDlFormat(state.selectedFormat, actions.setFormat)
            }
        }
        when (state.mode) {
            "lyrics" -> Button(
                onClick = actions.startLyricsBatch,
                enabled = state.lyricsBatch.canStart,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(
                    stringResource(
                        if (state.lyricsBatch.inProgress) {
                            R.string.analyze_lyrics_fetching
                        } else {
                            R.string.analyze_lyrics_cta
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
            "song" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PortadaDlSecondaryField(
                        state.songArtist,
                        actions.setSongArtist,
                        stringResource(R.string.analyze_artist_placeholder),
                        submit,
                        Modifier.weight(1f),
                    )
                    PortadaDlSecondaryField(
                        state.songAlbum,
                        actions.setSongAlbum,
                        stringResource(R.string.analyze_album_placeholder),
                        submit,
                        Modifier.weight(1f),
                    )
                }
                PortadaDlMainRow(
                    value = state.songTitle,
                    onValueChange = actions.setSongTitle,
                    onClear = { actions.setSongTitle("") },
                    placeholder = stringResource(R.string.analyze_song_title_placeholder),
                    icon = Icons.Outlined.Search,
                    submitLabel = stringResource(R.string.analyze_cta_song),
                    clearLabel = stringResource(R.string.player_search_clear_cd),
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Search,
                    onSubmit = submit,
                    format = state.selectedFormat.takeUnless { narrow },
                    onFormat = actions.setFormat,
                )
            }
            else -> {
                state.urlInputError?.let { PortadaDlFieldError(it) }
                PortadaDlMainRow(
                    value = state.urlInput,
                    onValueChange = actions.setUrl,
                    onClear = actions.clearUrl,
                    placeholder = stringResource(R.string.analyze_url_label),
                    icon = Icons.Outlined.Link,
                    submitLabel = stringResource(R.string.analyze_cta_url),
                    clearLabel = stringResource(R.string.analyze_clear_url_cd),
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    onSubmit = submit,
                    format = state.selectedFormat.takeUnless { narrow },
                    onFormat = actions.setFormat,
                )
            }
        }
    }
}

@Composable
private fun PortadaDlModes(mode: String, onSelect: (String) -> Unit, modifier: Modifier) {
    Row(modifier.selectableGroup()) {
        listOf(
            "url" to R.string.analyze_tab_url,
            "song" to R.string.analyze_tab_song,
            "lyrics" to R.string.analyze_tab_lyrics,
        ).forEach { (id, label) ->
            val selected = mode == id
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(id) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Box(
                    Modifier
                        .width(24.dp)
                        .height(3.dp)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun PortadaDlFieldError(message: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 8.dp)) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun PortadaDlMainRow(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    placeholder: String,
    icon: ImageVector,
    submitLabel: String,
    clearLabel: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onSubmit: () -> Unit,
    /** Null cuando el formato se elige en la fila de modos. */
    format: DownloadFormat?,
    onFormat: (DownloadFormat) -> Unit,
) {
    val fill = MaterialTheme.colorScheme.onSurface
    val ink = MaterialTheme.colorScheme.background
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }, onGo = { onSubmit() }),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Row(
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(fill)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onSubmit) { Icon(icon, submitLabel, tint = ink) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ink.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        field()
                    }
                    if (value.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Outlined.Close, clearLabel, tint = ink, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
        )
        if (format != null) PortadaDlFormat(format, onFormat)
    }
}

@Composable
private fun PortadaDlSecondaryField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleSmall.copy(color = ink, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(ink),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        modifier = modifier,
        decorationBox = { field ->
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun PortadaDlFormat(selected: DownloadFormat, onSelect: (DownloadFormat) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.portada_des_format_cd, selected.label)
    Box {
        Button(
            onClick = { open = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.heightIn(min = 56.dp).semantics { contentDescription = description },
        ) {
            Text(selected.label, style = MaterialTheme.typography.labelLarge)
            Icon(Icons.Outlined.ExpandMore, null, modifier = Modifier.padding(start = 6.dp).size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DownloadFormat.entries.forEach { format ->
                DropdownMenuItem(
                    text = { Text(format.label, style = MaterialTheme.typography.labelLarge) },
                    trailingIcon = {
                        if (format == selected) Icon(Icons.Outlined.Check, contentDescription = null)
                    },
                    onClick = {
                        onSelect(format)
                        open = false
                    },
                    modifier = Modifier.semantics { this.selected = format == selected },
                )
            }
        }
    }
}
