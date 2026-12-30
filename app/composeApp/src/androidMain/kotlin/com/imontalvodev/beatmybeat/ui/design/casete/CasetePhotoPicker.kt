package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlaylistPhotoState

@Composable
internal fun PhotoPickerScreen(state: PlayerUiState, actions: PlayerActions) {
    val picker = state.playlists.photoPicker ?: return
    val songIds = state.playlists.playlists.firstOrNull { it.id == picker.playlistId }?.songIds.orEmpty()
    val autoTracks = rememberCoverTracks(songIds, state.library.tracks)
    var allCovers by rememberSaveable { mutableStateOf(false) }

    CaseteFullScreen(onDismiss = actions.playlists.closePhotoPicker, darkNavigationIcons = true) {
        BoxWithConstraints(Modifier.fillMaxSize().background(CaseteColors.Yellow)) {
            val showPreview = maxHeight > 620.dp && !allCovers
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                YellowHeader {
                    CaseteIconButton(
                        icon = CaseteIcons.Close,
                        description = stringResource(R.string.casete_close),
                        onClick = actions.playlists.closePhotoPicker,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (showPreview) {
                    TapeBox(
                        playlistId = picker.playlistId,
                        name = picker.playlistName,
                        count = picker.songCount,
                        art = { PlaylistArt(picker.playlistId, picker.coverPath, autoTracks, it) },
                        modifier = Modifier.width(171.dp).padding(bottom = 6.dp),
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.BottomCenter) {
                    PickerSheet(picker, autoTracks, allCovers, { allCovers = !allCovers }, actions)
                }
            }
        }
    }
}

@Composable
private fun PickerSheet(
    picker: PlaylistPhotoState,
    autoTracks: List<DeviceTrack>,
    allCovers: Boolean,
    onToggleCovers: () -> Unit,
    actions: PlayerActions,
) {
    val covers = picker.songCovers
    LazyVerticalGrid(
        columns = GridCells.Adaptive(78.dp),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .background(CaseteColors.Paper)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        fun full(key: String, content: @Composable () -> Unit) =
            item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

        full("title") {
            Text(
                stringResource(R.string.design_photo_title, picker.playlistName),
                style = CaseteTypography.headlineSmall,
                color = CaseteColors.Brown,
                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
            )
        }
        if (!allCovers) {
            full("strip") { CoverStrip(picker, autoTracks, actions) }
        }
        full("gallery") {
            PickerOption(
                icon = CaseteIcons.Folder,
                title = stringResource(R.string.design_photo_gallery),
                hint = stringResource(R.string.design_photo_gallery_hint),
                onClick = { actions.playlists.changeCover(picker.playlistId) },
            )
        }
        full("song") {
            PickerOption(
                icon = CaseteIcons.Note,
                title = stringResource(R.string.design_photo_from_song),
                hint = when {
                    picker.loadingCovers -> stringResource(R.string.casete_loading)
                    covers.isEmpty() -> stringResource(R.string.design_photo_no_covers)
                    else -> pluralStringResource(R.plurals.library_track_count, picker.songCount, picker.songCount)
                },
                enabled = covers.isNotEmpty(),
                busy = picker.loadingCovers,
                expanded = allCovers,
                onClick = onToggleCovers,
            )
        }
        if (allCovers) {
            items(covers, key = { it.uri }) { track ->
                SongCover(track, 78.dp) { actions.playlists.useSongCover(picker.playlistId, track) }
            }
        }
        if (picker.coverPath != null) {
            full("remove") {
                PickerOption(
                    icon = CaseteIcons.Trash,
                    title = stringResource(R.string.design_photo_remove),
                    hint = stringResource(R.string.design_photo_remove_hint),
                    onClick = { actions.playlists.removeCover(picker.playlistId) },
                )
            }
        }
        full("end") { Box(Modifier.size(12.dp)) }
    }
}

/** La foto actual en grande y unas cuantas carátulas de la lista para elegir con un toque. */
@Composable
private fun CoverStrip(picker: PlaylistPhotoState, autoTracks: List<DeviceTrack>, actions: PlayerActions) {
    val current = stringResource(R.string.casete_current_photo)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(166.dp)
                .border(4.dp, CaseteColors.Red)
                .padding(4.dp)
                .semantics { contentDescription = current },
        ) {
            PlaylistArt(picker.playlistId, picker.coverPath, autoTracks, Modifier.fillMaxSize())
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CaseteColors.Red),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    CaseteIcons.Check,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        picker.songCovers.take(4).chunked(2).forEach { column ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                column.forEach { track ->
                    SongCover(track, 78.dp) { actions.playlists.useSongCover(picker.playlistId, track) }
                }
            }
        }
    }
}

@Composable
private fun SongCover(track: DeviceTrack, side: Dp, onClick: () -> Unit) {
    val description = stringResource(R.string.casete_use_photo, track.title)
    Box(
        Modifier
            .size(side)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        TapeCover(track.uri, track.id, side)
    }
}

@Composable
private fun PickerOption(
    icon: ImageVector,
    title: String,
    hint: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    busy: Boolean = false,
    expanded: Boolean? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = CaseteColors.Brown)
        Column(Modifier.weight(1f)) {
            Text(title, style = CaseteTypography.titleMedium, color = CaseteColors.Brown)
            Text(hint, style = CaseteTypography.bodyMedium, color = CaseteColors.Muted)
        }
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = CaseteColors.RedDeep, strokeWidth = 2.dp)
        if (expanded != null && enabled) {
            Icon(
                if (expanded) CaseteIcons.Up else CaseteIcons.Down,
                contentDescription = null,
                tint = CaseteColors.Brown,
            )
        }
    }
}
