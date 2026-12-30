package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlaylistPhotoState
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple

private const val QUICK_COVERS = 4

@Composable
internal fun PortadaPlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions) {
    val picker = state.playlists.photoPicker ?: return
    val playlist = state.playlists.playlists.firstOrNull { it.id == picker.playlistId } ?: return
    val tracksById = remember(state.library.tracks) { state.library.tracks.associateBy { it.id } }
    val colors = portadaBibCoverColors()
    var allCovers by remember { mutableStateOf(false) }
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    PortadaBibFullScreen(onDismiss = actions.playlists.closePhotoPicker) {
        Column(Modifier.fillMaxSize().background(portadaBibSheetColor())) {
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                PortadaBibPlaylistCover(playlist, tracksById, 390.dp, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(colors.scrim.copy(alpha = 0.5f)))
                PortadaBibIconButton(
                    PortadaBibIcons.Close,
                    stringResource(R.string.portada_bib_close),
                    actions.playlists.closePhotoPicker,
                    tint = colors.text,
                    background = colors.scrim.copy(alpha = 0.7f),
                    modifier = Modifier.statusBarsPadding().padding(8.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // En apaisado la hoja se queda con casi todo y se desplaza.
                    .heightIn(max = screenHeight * 0.72f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
            ) {
                PortadaBibSheetTitle(stringResource(R.string.design_photo_title, picker.playlistName))
                if (allCovers) {
                    PortadaBibAllCovers(picker, actions) { allCovers = false }
                } else {
                    PortadaBibQuickCovers(picker, actions) {
                        PortadaBibPlaylistCover(playlist, tracksById, 166.dp, Modifier.fillMaxSize())
                    }
                    PortadaBibSheetRow(
                        PortadaBibIcons.Folder,
                        stringResource(R.string.design_photo_gallery),
                        { actions.playlists.changeCover(picker.playlistId) },
                        hint = stringResource(R.string.design_photo_gallery_hint),
                    )
                    val noCovers = !picker.loadingCovers && picker.songCovers.isEmpty()
                    PortadaBibSheetRow(
                        PortadaBibIcons.Note,
                        stringResource(R.string.design_photo_from_song),
                        { if (!noCovers) allCovers = true },
                        hint = if (noCovers) {
                            stringResource(R.string.design_photo_no_covers)
                        } else {
                            pluralStringResource(
                                R.plurals.portada_bib_songs_in_list,
                                picker.songCount,
                                picker.songCount,
                            )
                        },
                    )
                    if (picker.coverPath != null) {
                        PortadaBibSheetRow(
                            PortadaBibIcons.Trash,
                            stringResource(R.string.design_photo_remove),
                            { actions.playlists.removeCover(picker.playlistId) },
                            hint = stringResource(R.string.design_photo_remove_hint),
                        )
                    }
                }
            }
        }
    }
}

/** La foto actual en grande y, al lado, las primeras carátulas de la lista. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortadaBibQuickCovers(
    picker: PlaylistPhotoState,
    actions: PlayerActions,
    current: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(R.string.portada_bib_current_photo)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        Box(
            Modifier
                .size(166.dp)
                .border(4.dp, scheme.primary)
                .padding(4.dp)
                .clipToBounds()
                .semantics { contentDescription = description },
        ) {
            current()
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .background(scheme.primary, PortadaBibPill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PortadaBibIcons.Check,
                    contentDescription = null,
                    tint = portadaBibOnAccent(),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (picker.loadingCovers && picker.songCovers.isEmpty()) {
            Box(Modifier.size(166.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (picker.songCovers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                picker.songCovers.take(QUICK_COVERS).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { PortadaBibCoverChoice(it, 78.dp, picker.playlistId, actions) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortadaBibAllCovers(picker: PlaylistPhotoState, actions: PlayerActions, onBack: () -> Unit) {
    PortadaBibSheetRow(PortadaBibIcons.Back, stringResource(R.string.portada_bib_back), onBack)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        picker.songCovers.forEach { PortadaBibCoverChoice(it, 78.dp, picker.playlistId, actions) }
    }
    if (picker.loadingCovers) {
        CircularProgressIndicator(Modifier.padding(16.dp))
    }
}

@Composable
private fun PortadaBibCoverChoice(track: DeviceTrack, size: Dp, playlistId: Long, actions: PlayerActions) {
    val description = stringResource(R.string.portada_bib_use_cover, track.title.toTitleCaseSimple())
    Box(
        Modifier
            .size(size)
            .clipToBounds()
            .clickable(role = Role.Button) { actions.playlists.useSongCover(playlistId, track) }
            .semantics { contentDescription = description },
    ) {
        PortadaBibCover(track.uri, size, Modifier.fillMaxSize())
    }
}
