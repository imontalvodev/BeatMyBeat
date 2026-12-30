package com.imontalvodev.beatmybeat.ui.design.portada

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TILES = 6
private const val CANDIDATES = 30

/**
 * Las canciones más recientes con carátula distinta, completadas con las más recientes sin ella.
 * Mientras se leen las carátulas devuelve las más recientes, para que el hueco no cambie de tamaño.
 */
@Composable
internal fun rememberPortadaBibMosaic(tracks: List<DeviceTrack>): List<DeviceTrack> {
    val context = LocalContext.current
    val recent = remember(tracks) { tracks.sortedByDescending { it.dateAddedMs }.take(CANDIDATES) }
    val picked by produceState(recent.take(TILES), recent) {
        value = withContext(Dispatchers.IO) { pickWithCover(context, recent) }
    }
    return picked
}

private fun pickWithCover(context: Context, recent: List<DeviceTrack>): List<DeviceTrack> {
    val seen = HashSet<Int>()
    val withCover = mutableListOf<DeviceTrack>()
    for (track in recent) {
        val bytes = PlaybackArtworkHelper.resolveArtworkBytes(context, track.uri)
        if (bytes != null && bytes.isNotEmpty() && seen.add(bytes.contentHashCode())) withCover += track
        if (withCover.size == TILES) break
    }
    return (withCover + (recent - withCover.toSet())).take(TILES)
}

/** Mosaico de la cabecera: la primera canción en grande y el resto en celdas de un tercio. */
@Composable
internal fun PortadaBibSongMosaic(tracks: List<DeviceTrack>, onPlay: (DeviceTrack) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val width = maxWidth
        val cell = width / 3
        val tile: @Composable (Int, Dp, Dp, Boolean) -> Unit = { index, w, h, big ->
            PortadaBibSongTile(tracks[index], w, h, big, onPlay)
        }
        when {
            // Apaisado o tableta: una sola fila, para no ocupar toda la pantalla.
            width > 600.dp -> Row {
                val w = width / tracks.size.coerceAtLeast(4)
                tracks.indices.forEach { tile(it, w, w, false) }
            }
            tracks.size == 1 -> tile(0, width, cell * 2, true)
            tracks.size == 2 -> Row {
                tile(0, width / 2, cell * 1.5f, true)
                tile(1, width / 2, cell * 1.5f, true)
            }
            else -> Column {
                Row {
                    tile(0, cell * 2, cell * 2, true)
                    Column {
                        tile(1, cell, cell, false)
                        tile(2, cell, cell, false)
                    }
                }
                val rest = tracks.size - 3
                if (rest > 0) {
                    Row { repeat(rest) { tile(3 + it, width / rest, cell, false) } }
                }
            }
        }
    }
}

@Composable
private fun PortadaBibSongTile(
    track: DeviceTrack,
    width: Dp,
    height: Dp,
    big: Boolean,
    onPlay: (DeviceTrack) -> Unit,
) {
    val title = track.title.toTitleCaseSimple()
    val description = stringResource(R.string.portada_bib_play_song, title)
    val colors = portadaBibCoverColors()
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clipToBounds()
            .clickable(role = Role.Button) { onPlay(track) }
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        PortadaBibCover(track.uri, maxOf(width, height), Modifier.fillMaxSize(), iconSize = 36.dp)
        Text(
            text = title,
            style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelMedium,
            color = colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(portadaBibScrimBrush(colors.scrim))
                .padding(
                    start = if (big) 16.dp else 10.dp,
                    end = if (big) 16.dp else 10.dp,
                    top = if (big) 44.dp else 34.dp,
                    bottom = if (big) 14.dp else 9.dp,
                ),
        )
    }
}
