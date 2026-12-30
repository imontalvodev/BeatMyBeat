package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.SortOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortadaBibTitleRow(state: PlayerUiState, actions: PlayerActions, playlistName: String?) {
    val scheme = MaterialTheme.colorScheme
    val tracks = state.library.visibleTracks
    var sortOpen by remember { mutableStateOf(false) }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)) {
            val title = playlistName ?: stringResource(
                if (state.library.section == PlayerSection.Favorites) R.string.portada_bib_favorites
                else R.string.portada_bib_title_all,
            )
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.02).em),
                color = scheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.library_track_count, tracks.size, tracks.size),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        // Con peso, si salta de línea los botones siguen pegados a la derecha.
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortadaBibIconButton(
                PortadaBibIcons.Sort,
                stringResource(R.string.player_sort_cd),
                { sortOpen = true },
            )
            if (tracks.isNotEmpty()) {
                PortadaBibIconButton(
                    PortadaBibIcons.Shuffle,
                    stringResource(R.string.player_shuffle_play),
                    { actions.library.playCollection(true) },
                )
                PortadaBibIconButton(
                    PortadaBibIcons.Play,
                    stringResource(R.string.portada_bib_play_all),
                    { actions.library.playCollection(false) },
                    size = 52.dp,
                    iconSize = 28.dp,
                    tint = portadaBibOnAccent(),
                    background = scheme.primary,
                )
            }
        }
    }
    if (sortOpen) {
        PortadaBibSortSheet(state.library.sortOption, actions.library.setSortOption) { sortOpen = false }
    }
}

@Composable
private fun PortadaBibSortSheet(current: SortOption, onSelect: (SortOption) -> Unit, onDismiss: () -> Unit) {
    val options = listOf(
        SortOption.NAME_ASC to R.string.player_sort_name_asc,
        SortOption.NAME_DESC to R.string.player_sort_name_desc,
        SortOption.NEWEST_FIRST to R.string.player_sort_recent,
        SortOption.OLDEST_FIRST to R.string.player_sort_oldest,
    )
    PortadaBibSheet(onDismiss) {
        PortadaBibSheetTitle(stringResource(R.string.player_sort_cd))
        options.forEach { (option, label) ->
            val selected = option == current
            PortadaBibSheetRow(
                icon = if (option == SortOption.NEWEST_FIRST || option == SortOption.NAME_DESC) {
                    PortadaBibIcons.Down
                } else {
                    PortadaBibIcons.Up
                },
                label = stringResource(label),
                onClick = {
                    onSelect(option)
                    onDismiss()
                },
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                checked = selected,
                modifier = Modifier.semantics { this.selected = selected },
            )
        }
    }
}

/** Pestañas Canciones, Favoritas y Listas; la activa lleva además una raya. */
@Composable
internal fun PortadaBibTabsRow(
    current: PlayerSection,
    onSelect: (PlayerSection) -> Unit,
    onSearch: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val tabs = listOf(
        PlayerSection.Songs to R.string.player_section_songs,
        PlayerSection.Favorites to R.string.portada_bib_favorites,
        PlayerSection.Playlist to R.string.portada_bib_lists,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            tabs.forEach { (section, label) ->
                val selected = current == section
                val color = if (selected) scheme.primary else scheme.onSurfaceVariant
                val accent = scheme.primary
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(selected = selected, role = Role.Tab) { onSelect(section) }
                        .padding(horizontal = 11.dp)
                        .drawBehind {
                            if (selected) {
                                val h = 3.dp.toPx()
                                drawRect(
                                    accent,
                                    topLeft = Offset(0f, size.height - h * 2),
                                    size = Size(size.width, h),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
        }
        if (onSearch != null) {
            PortadaBibIconButton(
                PortadaBibIcons.Search,
                stringResource(R.string.player_search_placeholder),
                onSearch,
            )
        }
    }
}

@Composable
internal fun PortadaBibSearchField(
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    autoFocus: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Solo al abrirlo: al volver a la biblioteca con una búsqueda hecha no salta el teclado.
    LaunchedEffect(Unit) { if (autoFocus && query.isEmpty()) focus.requestFocus() }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaBibIconButton(PortadaBibIcons.Back, stringResource(R.string.portada_bib_close_search), onClose)
        TextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            placeholder = {
                Text(
                    stringResource(R.string.player_search_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = scheme.primary,
                unfocusedIndicatorColor = scheme.onSurfaceVariant,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        if (query.isNotEmpty()) {
            PortadaBibIconButton(
                PortadaBibIcons.Close,
                stringResource(R.string.player_search_clear_cd),
                { onQuery("") },
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
internal fun PortadaBibListEmpty(section: PlayerSection, query: String) {
    val (title, body) = when {
        query.isNotBlank() -> stringResource(R.string.player_search_no_results, query.trim()) to null
        section == PlayerSection.Favorites ->
            stringResource(R.string.player_favorites_empty) to
                stringResource(R.string.player_favorites_empty_body)
        else ->
            stringResource(R.string.player_playlist_empty) to
                stringResource(R.string.player_playlist_empty_body)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 32.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
