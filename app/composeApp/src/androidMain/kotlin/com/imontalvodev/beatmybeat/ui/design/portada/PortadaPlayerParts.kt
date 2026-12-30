package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.pondRipples

/** Las pantallas superpuestas no deben dejar pasar toques a lo que tienen debajo. */
internal fun Modifier.portadaBlockTouches(): Modifier = pointerInput(Unit) { detectTapGestures { } }

@Composable
internal fun PortadaPlayerIconButton(
    icon: ImageVector,
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    container: Color = Color.Transparent,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Botón redondo de reproducir o pausar. Las ondas salen de él mientras suena. */
@Composable
internal fun PortadaPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
    ripples: Boolean = false,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = if (ripples && isPlaying) {
            Modifier.pondRipples(ink.copy(alpha = 0.6f), active = true, rings = 2)
        } else {
            Modifier
        },
    ) {
        PortadaPlayerIconButton(
            icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            description = stringResource(R.string.player_cd_play_pause),
            onClick = onClick,
            size = size,
            iconSize = iconSize,
            tint = MaterialTheme.colorScheme.background,
            container = ink,
        )
    }
}

@Composable
internal fun PortadaTransportRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
