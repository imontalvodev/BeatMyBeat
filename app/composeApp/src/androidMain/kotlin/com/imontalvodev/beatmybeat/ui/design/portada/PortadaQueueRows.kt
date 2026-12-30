package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.design.rememberTrackArtwork
import com.imontalvodev.beatmybeat.ui.feature.player.toDisplayArtist
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple
import com.imontalvodev.beatmybeat.ui.theme.EqualizerBars

@Composable
internal fun PortadaQueueCurrentRow(track: DeviceTrack, isPlaying: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaQueueArt(track)
        PortadaQueueTexts(track, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        if (isPlaying) EqualizerBars()
    }
}

@Composable
internal fun PortadaQueueRow(
    track: DeviceTrack,
    dragging: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    handleModifier: Modifier?,
    modifier: Modifier,
) {
    val up = stringResource(R.string.portada_rep_move_up)
    val down = stringResource(R.string.portada_rep_move_down)
    val moves = listOfNotNull(
        onMoveUp?.let { CustomAccessibilityAction(up) { it(); true } },
        onMoveDown?.let { CustomAccessibilityAction(down) { it(); true } },
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (dragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 68.dp)
                .clickable(onClickLabel = stringResource(R.string.player_play), onClick = onClick)
                .semantics { customActions = moves }
                .padding(start = 20.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PortadaQueueArt(track)
            PortadaQueueTexts(track, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
        }
        if (onRemove != null) {
            PortadaPlayerIconButton(
                icon = Icons.Filled.Close,
                description = stringResource(R.string.player_remove_from_queue_cd),
                onClick = onRemove,
                iconSize = 20.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (handleModifier != null) {
            // Con lector de pantalla se reordena desde las acciones de la fila, no arrastrando.
            Box(handleModifier.size(48.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.DragHandle, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(Modifier.size(width = 8.dp, height = 1.dp))
    }
}

@Composable
private fun PortadaQueueTexts(track: DeviceTrack, titleColor: Color, modifier: Modifier) {
    Column(modifier.padding(horizontal = 14.dp)) {
        Text(
            text = track.title.toTitleCaseSimple(),
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist.toDisplayArtist(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PortadaQueueArt(track: DeviceTrack) {
    val px = with(LocalDensity.current) { 50.dp.roundToPx() }
    val art = rememberTrackArtwork(track.uri, px)
    Box(
        modifier = Modifier.size(50.dp).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (art != null) {
            Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Filled.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
