package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.rememberTrackArtwork
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.theme.pondRipples

@Composable
internal fun AlbumNowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val tint = rememberAlbumTint(state.nowPlaying.artwork)
    var menuOpen by remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(tint.value) }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val width = maxWidth
        val height = maxHeight
        if (width > height) {
            Row(Modifier.fillMaxSize()) {
                AlbumPlayerCover(
                    state,
                    actions,
                    onMore = { menuOpen = true },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState()),
                ) { AlbumPlayerControls(state, actions, compact = true, stretch = false) }
            }
        } else {
            // Lo que ocupan los controles crece con la letra; la portada cede el sitio.
            val controls = 420.dp * maxOf(1f, fontScale * 0.9f)
            val coverHeight = minOf(width * 1.108f, height - controls).coerceAtLeast(minOf(260.dp, height * 0.4f))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(Modifier.fillMaxWidth().heightIn(min = height)) {
                    AlbumPlayerCover(
                        state,
                        actions,
                        onMore = { menuOpen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(coverHeight)
                            .pondRipples(AlbumColors.White, active = state.nowPlaying.isPlaying),
                    )
                    Column(Modifier.weight(1f).navigationBarsPadding()) {
                        AlbumPlayerControls(state, actions, compact = width < 360.dp, stretch = true)
                    }
                }
            }
        }
    }

    val track = state.nowPlaying.track
    if (menuOpen && track != null) {
        AlbumSheet(onDismiss = { menuOpen = false }, title = track.title) {
            AlbumOptionRow(
                stringResource(R.string.player_action_playlist),
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = {
                    menuOpen = false
                    actions.library.addToPlaylist(track)
                },
            )
            AlbumOptionRow(
                stringResource(R.string.player_action_delete),
                icon = Icons.Rounded.DeleteOutline,
                tint = AlbumColors.RedDeep,
                onClick = {
                    menuOpen = false
                    actions.library.deleteFromDevice(track)
                },
            )
        }
    }
}

/** Portada a todo lo ancho y bajo la barra de estado, con los botones sobre círculos blancos. */
@Composable
private fun AlbumPlayerCover(
    state: PlayerUiState,
    actions: PlayerActions,
    onMore: () -> Unit,
    modifier: Modifier,
) {
    val track = state.nowPlaying.track
    Box(modifier) {
        val large = track?.let { rememberTrackArtwork(it.uri, 1080) }
        val bitmap = large ?: state.nowPlaying.artwork?.takeUnless { it.isRecycled }
        if (bitmap != null) {
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            AlbumPlaceholder(track?.id ?: 0L, Modifier.fillMaxSize())
        }
        AlbumStatusScrim()
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp)) {
            AlbumIconButton(
                Icons.Rounded.KeyboardArrowDown,
                stringResource(R.string.player_cd_close),
                actions.playback.collapse,
                container = AlbumColors.White,
                iconSize = 30.dp,
            )
            Spacer(Modifier.weight(1f))
            if (track != null) {
                AlbumIconButton(
                    Icons.Rounded.MoreVert,
                    stringResource(R.string.player_cd_more_options),
                    onMore,
                    container = AlbumColors.White,
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.AlbumPlayerControls(
    state: PlayerUiState,
    actions: PlayerActions,
    compact: Boolean,
    stretch: Boolean,
) {
    val nowPlaying = state.nowPlaying
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.player_playing_from_library),
                style = MaterialTheme.typography.bodySmall,
                color = AlbumColors.MutedOnTint,
            )
            Text(
                nowPlaying.track?.title ?: stringResource(R.string.player_no_song),
                style = MaterialTheme.typography.headlineLarge,
                color = AlbumColors.Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            )
            Text(
                nowPlaying.track?.artist.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = AlbumColors.MutedOnTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        AlbumIconButton(
            if (nowPlaying.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(
                if (nowPlaying.isFavorite) R.string.player_action_favorite_remove
                else R.string.player_action_favorite_add,
            ),
            actions.playback.toggleFavorite,
            size = 52.dp,
            iconSize = 30.dp,
            tint = if (nowPlaying.isFavorite) AlbumColors.Red else AlbumColors.Ink,
        )
    }
    if (stretch) Spacer(Modifier.weight(1f))
    Spacer(Modifier.height(12.dp))
    AlbumSeekBar(state.progress, actions)
    Spacer(Modifier.height(8.dp))
    AlbumTransport(nowPlaying, actions, compact)
    Spacer(Modifier.height(12.dp))
    AlbumPlayerShortcuts(state, actions)
    Spacer(Modifier.height(8.dp))
}
