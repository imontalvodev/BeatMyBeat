package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel

@Composable
internal fun PortadaBibPlaylistTile(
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
internal fun PortadaBibFavoritesTile(count: Int, modifier: Modifier, onClick: () -> Unit) {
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
