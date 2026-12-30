package com.imontalvodev.beatmybeat.ui.design.album

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R

@Composable
internal fun AlbumMiniPlayer(
    title: String?,
    artist: String?,
    isPlaying: Boolean,
    artwork: Bitmap?,
    progress: () -> Float,
    progressLabel: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
) {
    val open by rememberUpdatedState(onOpen)
    Column(Modifier.background(AlbumColors.White)) {
        HorizontalDivider(color = AlbumColors.Divider)
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dragged = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragged = 0f },
                            onDragEnd = { if (dragged < -40.dp.toPx()) open() },
                        ) { change, amount ->
                            change.consume()
                            dragged += amount
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .clickable(onClickLabel = stringResource(R.string.player_cd_expand), onClick = onOpen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artModifier = Modifier.size(68.dp)
                    if (artwork != null && !artwork.isRecycled) {
                        val image = remember(artwork) { artwork.asImageBitmap() }
                        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = artModifier)
                    } else {
                        AlbumPlaceholder((title ?: "").hashCode().toLong(), artModifier)
                    }
                    Column(Modifier.weight(1f).heightIn(min = 68.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            title ?: stringResource(R.string.player_no_song),
                            style = MaterialTheme.typography.titleMedium,
                            color = AlbumColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!artist.isNullOrBlank()) {
                            Text(
                                artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AlbumColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                AlbumIconButton(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    stringResource(R.string.player_cd_play_pause),
                    onTogglePlay,
                    size = 52.dp,
                    iconSize = 34.dp,
                )
                AlbumIconButton(
                    Icons.Rounded.SkipNext,
                    stringResource(R.string.player_next_cd),
                    onNext,
                    iconSize = 30.dp,
                    modifier = Modifier.padding(end = 8.dp),
                    size = 48.dp,
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 68.dp)
                    .heightIn(min = 4.dp)
                    .semantics { contentDescription = progressLabel }
                    .drawBehind {
                        drawRect(AlbumColors.Divider)
                        drawRect(AlbumColors.Red, Offset.Zero, Size(size.width * progress().coerceIn(0f, 1f), size.height))
                    },
            )
        }
    }
}
