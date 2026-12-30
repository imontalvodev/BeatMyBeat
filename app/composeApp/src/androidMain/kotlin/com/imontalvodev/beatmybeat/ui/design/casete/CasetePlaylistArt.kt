package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlaylistCovers

/** Foto de una playlist: la del usuario si la hay; si no, las carátulas de sus primeras canciones. */
@Composable
internal fun PlaylistArt(playlistId: Long, coverPath: String?, tracks: List<DeviceTrack>, modifier: Modifier) {
    val photo = remember(coverPath) { PlaylistCovers.file(coverPath) }
    if (photo != null) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(photo).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(tapeColor(playlistId)),
        )
        return
    }
    BoxWithConstraints(modifier.clipToBounds()) {
        val px = with(LocalDensity.current) { maxWidth.roundToPx() }
        when {
            tracks.isEmpty() -> ReelPlaceholder(tapeColor(playlistId), Modifier.fillMaxSize())
            tracks.size < 4 -> TapeCoverFill(tracks[0].uri, tracks[0].id, px, Modifier.fillMaxSize())
            else -> Column(Modifier.fillMaxSize()) {
                tracks.take(4).chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f)) {
                        pair.forEach { track ->
                            Box(Modifier.weight(1f)) {
                                TapeCoverFill(track.uri, track.id, px / 2, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Primeras canciones existentes de una playlist, para su portada automática. */
@Composable
internal fun rememberCoverTracks(songIds: List<Long>, tracks: List<DeviceTrack>): List<DeviceTrack> =
    remember(songIds, tracks) {
        val byId = tracks.associateBy { it.id }
        songIds.asSequence().mapNotNull { byId[it] }.distinctBy { it.id }.take(4).toList()
    }
