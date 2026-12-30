package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel

private val StripTileWidth = 138.dp

/** Las playlists como fotos verticales; pulsación larga para su menú. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AlbumPlaylistStrip(
    state: PlayerUiState,
    actions: PlayerActions,
    onOpen: (Long) -> Unit,
    onShowAll: () -> Unit,
) {
    var menuId by remember { mutableStateOf<Long?>(null) }
    val playlists = state.playlists.playlists
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    val rowState = rememberLazyListState()
    var knownCount by rememberSaveable { mutableIntStateOf(playlists.size) }
    // Al crear una playlist la fila se quedaría anclada en «Nueva» y la nueva quedaría fuera.
    LaunchedEffect(playlists.size) {
        if (playlists.size > knownCount) rowState.scrollToItem(playlists.lastIndex)
        knownCount = playlists.size
    }
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        items(playlists, key = { it.id }) { playlist ->
            Column(
                Modifier
                    .width(StripTileWidth)
                    .combinedClickable(
                        onClick = { onOpen(playlist.id) },
                        onLongClickLabel = stringResource(R.string.player_playlist_options_cd),
                        onLongClick = { menuId = playlist.id },
                    ),
            ) {
                AlbumPlaylistCover(playlist, tracksById, 512, Modifier.fillMaxWidth().aspectRatio(0.75f).clip(AlbumCorner))
                AlbumPlaylistLabel(playlist)
            }
        }
        item(key = "new") {
            AlbumActionTile(
                Icons.Rounded.Add,
                stringResource(if (playlists.isEmpty()) R.string.player_playlists_create_first else R.string.album_new_playlist),
                actions.playlists.createEmpty,
            )
        }
        if (playlists.isNotEmpty()) {
            item(key = "all") {
                AlbumActionTile(Icons.Rounded.GridView, stringResource(R.string.album_all_playlists), onShowAll)
            }
        } else {
            item(key = "hint") {
                Column(Modifier.width(180.dp).padding(top = 8.dp)) {
                    Text(
                        stringResource(R.string.player_playlists_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = AlbumColors.Ink,
                    )
                    Text(
                        stringResource(R.string.player_playlists_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlbumColors.Muted,
                    )
                }
            }
        }
    }

    playlists.firstOrNull { it.id == menuId }?.let { playlist ->
        AlbumPlaylistMenu(
            playlist,
            actions,
            onDismiss = { menuId = null },
            onReorder = onShowAll.takeIf { playlists.size > 1 },
        )
    }
}

@Composable
internal fun AlbumPlaylistLabel(playlist: PlayerViewModel.PlaylistEntity) {
    Text(
        playlist.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = AlbumColors.Ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 8.dp),
    )
    Text(
        pluralStringResource(R.plurals.library_track_count, playlist.songIds.size, playlist.songIds.size),
        style = MaterialTheme.typography.bodyMedium,
        color = AlbumColors.Muted,
    )
}

@Composable
private fun AlbumActionTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(StripTileWidth).clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.75f).clip(AlbumCorner).background(AlbumColors.Field),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = AlbumColors.Ink, modifier = Modifier.size(40.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = AlbumColors.Ink,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
internal fun AlbumPlaylistMenu(
    playlist: PlayerViewModel.PlaylistEntity,
    actions: PlayerActions,
    onDismiss: () -> Unit,
    onReorder: (() -> Unit)? = null,
) {
    fun run(action: () -> Unit) {
        onDismiss()
        action()
    }
    AlbumSheet(onDismiss = onDismiss, title = playlist.name) {
        AlbumOptionRow(
            stringResource(R.string.player_edit_playlist_menu),
            icon = Icons.Rounded.Edit,
            onClick = { run { actions.playlists.requestRename(playlist.id) } },
        )
        AlbumOptionRow(
            stringResource(R.string.player_playlist_change_photo),
            icon = Icons.Rounded.Image,
            onClick = { run { actions.playlists.openPhotoPicker(playlist.id) } },
        )
        if (playlist.coverPath != null) {
            AlbumOptionRow(
                stringResource(R.string.player_playlist_remove_photo),
                icon = Icons.Rounded.HideImage,
                onClick = { run { actions.playlists.removeCover(playlist.id) } },
            )
        }
        if (onReorder != null) {
            AlbumOptionRow(
                stringResource(R.string.player_playlist_reorder_cd),
                icon = Icons.Rounded.SwapVert,
                onClick = { run(onReorder) },
            )
        }
        AlbumOptionRow(
            stringResource(R.string.player_delete_playlist_menu),
            icon = Icons.Rounded.DeleteOutline,
            tint = AlbumColors.RedDeep,
            onClick = { run { actions.playlists.requestDelete(playlist.id) } },
        )
    }
}
