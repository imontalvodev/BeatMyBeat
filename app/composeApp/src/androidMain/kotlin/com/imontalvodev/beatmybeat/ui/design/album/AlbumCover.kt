package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.min
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.design.rememberTrackArtwork
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import com.imontalvodev.beatmybeat.ui.feature.player.PlaylistCovers

private val PlaceholderPairs = listOf(
    Color(0xFFDFF1F4) to Color(0xFF9CCFDB),
    Color(0xFFFBE4D5) to Color(0xFFF0B795),
    Color(0xFFE3EEDD) to Color(0xFFABCDA0),
    Color(0xFFF8EBC8) to Color(0xFFEBCF7C),
    Color(0xFFE8E4F5) to Color(0xFFBDB2E2),
    Color(0xFFF8E0E4) to Color(0xFFE9ACB6),
)

/** Sustituto de una portada que no existe: campo de color estable por canción y una nota. */
@Composable
internal fun AlbumPlaceholder(seed: Long, modifier: Modifier = Modifier) {
    val (field, shape) = PlaceholderPairs[Math.floorMod(seed, PlaceholderPairs.size.toLong()).toInt()]
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(field)
            .drawBehind {
                drawCircle(shape, radius = size.maxDimension * 0.46f, center = Offset(size.width * 0.82f, size.height * 0.9f))
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = AlbumColors.Ink.copy(alpha = 0.7f),
            modifier = Modifier.size(min(maxWidth, maxHeight) * 0.4f),
        )
    }
}

/** Portada de una canción decodificada a [maxPx]; si no tiene, el sustituto del diseño. */
@Composable
internal fun AlbumArtwork(track: DeviceTrack, maxPx: Int, modifier: Modifier = Modifier) {
    val bitmap = rememberTrackArtwork(track.uri, maxPx)
    if (bitmap != null) {
        val image = remember(bitmap) { bitmap.asImageBitmap() }
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        AlbumPlaceholder(track.id, modifier)
    }
}

/** La foto del usuario manda; sin ella, la portada de la primera canción de la lista. */
@Composable
internal fun AlbumPlaylistCover(
    playlist: PlayerViewModel.PlaylistEntity,
    tracksById: Map<Long, DeviceTrack>,
    maxPx: Int,
    modifier: Modifier = Modifier,
) {
    val photo = remember(playlist.coverPath) { PlaylistCovers.file(playlist.coverPath) }
    val first = remember(playlist.songIds, tracksById) { playlist.songIds.firstNotNullOfOrNull { tracksById[it] } }
    Box(modifier) {
        when {
            photo != null -> AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            first != null -> AlbumArtwork(first, maxPx, Modifier.fillMaxSize())
            else -> AlbumPlaceholder(playlist.id, Modifier.fillMaxSize())
        }
    }
}
