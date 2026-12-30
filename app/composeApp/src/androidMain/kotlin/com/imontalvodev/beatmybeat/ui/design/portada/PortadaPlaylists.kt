package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerSection
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel

/** Pestaña Listas: mosaico de fotos con Favoritas como una baldosa más. */
@Composable
internal fun PortadaBibPlaylistsScreen(
    state: PlayerUiState,
    actions: PlayerActions,
    /** Hay una barra fija arriba (búsqueda), que ya respeta la barra de estado. */
    pinnedAbove: Boolean,
    onSearch: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val query = state.library.query.trim()
    val all = state.playlists.playlists
    val playlists = if (query.isEmpty()) all else all.filter { it.name.contains(query, ignoreCase = true) }
    val favorites = state.library.favoriteIds.let { ids -> state.library.tracks.count { it.id in ids } }
    var menuId by remember { mutableStateOf<Long?>(null) }
    val scroll = rememberScrollState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewport = with(LocalDensity.current) { maxHeight.toPx() }
        Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (pinnedAbove) Modifier else Modifier.statusBarsPadding())
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.portada_bib_your_lists),
                    style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.02).em),
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                PortadaBibIconButton(
                    PortadaBibIcons.Plus,
                    stringResource(R.string.portada_bib_create_list),
                    actions.playlists.createEmpty,
                    tint = portadaBibOnAccent(),
                    background = scheme.primary,
                )
            }
            PortadaBibTabsRow(
                PlayerSection.Playlist,
                actions.library.selectSection,
                onSearch.takeUnless { pinnedAbove },
            )
            if (all.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        stringResource(R.string.player_playlists_empty),
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    Text(
                        stringResource(R.string.player_playlists_empty_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                    PortadaBibPillButton(
                        stringResource(R.string.player_playlists_create_first),
                        actions.playlists.createEmpty,
                    )
                }
            } else if (query.isNotEmpty() && playlists.isEmpty()) {
                Text(
                    stringResource(R.string.player_search_no_results, query),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(20.dp),
                )
            }
            PortadaBibPlaylistMosaic(
                playlists = playlists,
                tracks = state.library.tracks,
                favorites = favorites,
                actions = actions,
                reorderable = query.isEmpty(),
                scroll = scroll,
                viewport = viewport,
                onMenu = { menuId = it },
            )
            if (all.isNotEmpty()) {
                Text(
                    stringResource(R.string.portada_bib_lists_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 26.dp),
                )
            }
        }
    }

    all.firstOrNull { it.id == menuId }?.let { playlist ->
        PortadaBibPlaylistMenu(
            playlist = playlist,
            index = all.indexOf(playlist),
            count = all.size,
            actions = actions,
            onDismiss = { menuId = null },
        )
    }
}

private data class Slot(val x: Float, val y: Int, val width: Float, val height: Int)

/** Huecos para [count] baldosas: x y ancho en fracción, y y alto en dp de la lámina. */
private fun mosaicSlots(count: Int): List<Slot> {
    val slots = mutableListOf<Slot>()
    var top = 0
    var left = count
    while (left > 0) {
        val block = minOf(left, 6)
        val part = when (block) {
            1 -> listOf(Slot(0f, 0, 1f, 160))
            2 -> listOf(Slot(0f, 0, 0.5f, 240), Slot(0.5f, 0, 0.5f, 240))
            3 -> listOf(Slot(0f, 0, 0.6f, 300), Slot(0.6f, 0, 0.4f, 150), Slot(0.6f, 150, 0.4f, 150))
            4 -> listOf(
                Slot(0f, 0, 0.6f, 240),
                Slot(0.6f, 0, 0.4f, 240),
                Slot(0f, 240, 0.4f, 180),
                Slot(0.4f, 240, 0.6f, 180),
            )
            5 -> listOf(
                Slot(0f, 0, 0.6f, 300),
                Slot(0.6f, 0, 0.4f, 150),
                Slot(0.6f, 150, 0.4f, 150),
                Slot(0f, 300, 0.5f, 180),
                Slot(0.5f, 300, 0.5f, 180),
            )
            else -> listOf(
                Slot(0f, 0, 0.6f, 300),
                Slot(0.6f, 0, 0.4f, 190),
                Slot(0.6f, 190, 0.4f, 200),
                Slot(0f, 300, 0.3f, 206),
                Slot(0.3f, 300, 0.3f, 206),
                Slot(0.6f, 390, 0.4f, 116),
            )
        }
        slots += part.map { it.copy(y = it.y + top) }
        top += part.maxOf { it.y + it.height }
        left -= block
    }
    return slots
}

/**
 * Pulsación larga: arrastrar mueve la lista a la baldosa donde se suelte; soltar sin mover abre su
 * menú. Favoritas va siempre la última y no se mueve.
 */
@Composable
private fun PortadaBibPlaylistMosaic(
    playlists: List<PlayerViewModel.PlaylistEntity>,
    tracks: List<DeviceTrack>,
    favorites: Int,
    actions: PlayerActions,
    reorderable: Boolean,
    scroll: ScrollState,
    viewport: Float,
    onMenu: (Long) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tracksById = remember(tracks) { tracks.associateBy { it.id } }
    val bounds = remember { HashMap<Long, Rect>() }
    var mosaicTop by remember { mutableFloatStateOf(0f) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var targetId by remember { mutableStateOf<Long?>(null) }
    val current by rememberUpdatedState(playlists)

    fun retarget() {
        val over = current.firstOrNull { bounds[it.id]?.contains(pointer) == true }?.id
            ?.takeIf { it != draggedId }
        if (over != targetId) {
            targetId = over
            if (over != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    // Al arrastrar cerca de un borde, la pantalla se desplaza sola.
    LaunchedEffect(draggedId) {
        if (draggedId == null) return@LaunchedEffect
        val edge = viewport * 0.12f
        while (true) {
            withFrameNanos { }
            val y = pointer.y + mosaicTop - scroll.value
            val step = if (y < edge) -12f else if (y > viewport - edge) 12f else 0f
            if (step != 0f) {
                val moved = scroll.scrollBy(step)
                dragOffset += Offset(0f, moved)
                pointer += Offset(0f, moved)
                retarget()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { mosaicTop = it.boundsInParent().top },
    ) {
        val width = maxWidth
        // Con letra grande las baldosas crecen para que quepan nombre y número.
        val scale = (LocalDensity.current.fontScale * 0.85f).coerceAtLeast(1f)
        val slots = mosaicSlots(playlists.size + 1)
        Box(
            Modifier
                .fillMaxWidth()
                .height((slots.maxOf { it.y + it.height } * scale).dp),
        ) {
            slots.forEachIndexed { index, slot ->
                val playlist = playlists.getOrNull(index)
                val w = width * slot.width
                val h = (slot.height * scale).dp
                val place = Modifier
                    .offset(width * slot.x, (slot.y * scale).dp)
                    .width(w)
                    .height(h)
                if (playlist == null) {
                    PortadaBibFavoritesTile(favorites, place) {
                        actions.library.selectSection(PlayerSection.Favorites)
                    }
                } else {
                    key(playlist.id) {
                        val id = playlist.id
                        val dragging = draggedId == id
                        val moveUp = stringResource(R.string.portada_bib_move_earlier)
                        val moveDown = stringResource(R.string.portada_bib_move_later)
                        val options = stringResource(R.string.player_playlist_options_cd)
                        PortadaBibPlaylistTile(
                            playlist = playlist,
                            tracksById = tracksById,
                            size = maxOf(w, h),
                            modifier = place
                                .zIndex(if (dragging) 1f else 0f)
                                .onGloballyPositioned { bounds[id] = it.boundsInParent() }
                                .graphicsLayer {
                                    if (dragging) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        alpha = 0.85f
                                        shadowElevation = 12.dp.toPx()
                                    }
                                }
                                .border(
                                    3.dp,
                                    if (targetId == id) MaterialTheme.colorScheme.primary else Color.Transparent,
                                )
                                .semantics {
                                    onLongClick(options) {
                                        onMenu(id)
                                        true
                                    }
                                    customActions = buildList {
                                        if (reorderable && index > 0) {
                                            add(CustomAccessibilityAction(moveUp) {
                                                actions.playlists.move(index, index - 1)
                                                true
                                            })
                                        }
                                        if (reorderable && index < playlists.lastIndex) {
                                            add(CustomAccessibilityAction(moveDown) {
                                                actions.playlists.move(index, index + 1)
                                                true
                                            })
                                        }
                                    }
                                },
                            gesture = Modifier.pointerInput(id, reorderable) {
                                var travelled = 0f
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { start ->
                                        travelled = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragOffset = Offset.Zero
                                        pointer = (bounds[id]?.topLeft ?: Offset.Zero) + start
                                        draggedId = id
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        travelled += amount.getDistance()
                                        if (reorderable) {
                                            dragOffset += amount
                                            pointer += amount
                                            retarget()
                                        }
                                    },
                                    onDragEnd = {
                                        val from = current.indexOfFirst { it.id == id }
                                        val to = current.indexOfFirst { it.id == targetId }
                                        draggedId = null
                                        targetId = null
                                        if (to >= 0) actions.playlists.move(from, to)
                                        else if (travelled < viewConfiguration.touchSlop) onMenu(id)
                                    },
                                    onDragCancel = {
                                        draggedId = null
                                        targetId = null
                                    },
                                )
                            },
                            onClick = { actions.playlists.open(id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortadaBibPlaylistTile(
    playlist: PlayerViewModel.PlaylistEntity,
    tracksById: Map<Long, DeviceTrack>,
    size: Dp,
    modifier: Modifier,
    /** Va por dentro del clic para consumir antes el gesto: así una pulsación larga no abre la lista. */
    gesture: Modifier,
    onClick: () -> Unit,
) {
    val colors = portadaBibCoverColors()
    Box(
        modifier = modifier
            .clipToBounds()
            .clickable(role = Role.Button, onClick = onClick)
            .then(gesture)
            .semantics(mergeDescendants = true) {},
    ) {
        PortadaBibPlaylistCover(playlist, tracksById, size, Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(portadaBibScrimBrush(colors.scrim))
                .padding(start = 12.dp, end = 12.dp, top = 44.dp, bottom = 12.dp),
        ) {
            Text(
                playlist.name,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize * 0.84f,
                    lineHeight = MaterialTheme.typography.titleLarge.lineHeight * 0.84f,
                ),
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val count = playlist.songIds.size
            Text(
                pluralStringResource(R.plurals.library_track_count, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PortadaBibFavoritesTile(count: Int, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .background(scheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
    ) {
        Icon(
            PortadaBibIcons.HeartFilled,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Box(Modifier.weight(1f))
        Text(
            stringResource(R.string.portada_bib_favorites),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = MaterialTheme.typography.titleLarge.fontSize * 0.84f,
            ),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            pluralStringResource(R.plurals.library_track_count, count, count),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
