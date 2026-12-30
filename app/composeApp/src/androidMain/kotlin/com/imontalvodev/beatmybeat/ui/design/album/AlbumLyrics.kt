package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun AlbumLyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val tint = rememberAlbumTint(state.nowPlaying.artwork)
    val karaoke = state.lyrics.karaokeMode && state.lyrics.syncedLines.isNotEmpty()

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(tint.value) }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1.3f).fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
                    AlbumLyricsHeader(state, actions)
                    AlbumLyricsBody(state, actions, karaoke, Modifier.weight(1f))
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight().background(AlbumColors.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(Modifier.statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())) {
                        AlbumLyricsPanel(state, actions, karaoke)
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                AlbumLyricsHeader(state, actions)
                AlbumLyricsBody(state, actions, karaoke, Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().background(AlbumColors.White).navigationBarsPadding()) {
                    AlbumLyricsPanel(state, actions, karaoke)
                }
            }
        }
    }
}

@Composable
private fun AlbumLyricsHeader(state: PlayerUiState, actions: PlayerActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val lyrics = state.lyrics
    val track = state.nowPlaying.track
    val artwork = state.nowPlaying.artwork?.takeUnless { it.isRecycled }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AlbumIconButton(
            Icons.Rounded.KeyboardArrowDown,
            stringResource(R.string.album_back),
            actions.lyrics.close,
            iconSize = 30.dp,
        )
        val artModifier = Modifier.padding(start = 6.dp).size(48.dp).clip(AlbumCorner)
        if (artwork != null) {
            val image = remember(artwork) { artwork.asImageBitmap() }
            androidx.compose.foundation.Image(image, null, artModifier, contentScale = ContentScale.Crop)
        } else {
            AlbumPlaceholder(track?.id ?: 0L, artModifier)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                track?.title ?: stringResource(R.string.player_no_song),
                style = MaterialTheme.typography.titleMedium,
                color = AlbumColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track?.artist.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = AlbumColors.MutedOnTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (lyrics.canRefresh || lyrics.canDelete) {
            AlbumIconButton(
                Icons.Rounded.MoreVert,
                stringResource(R.string.album_lyrics_options),
                onClick = { menuOpen = true },
            )
        }
        if (lyrics.syncedLines.isNotEmpty()) {
            val on = lyrics.karaokeMode
            AlbumIconButton(
                if (on) Icons.Rounded.Mic else Icons.Rounded.MicNone,
                stringResource(if (on) R.string.player_karaoke_exit_cd else R.string.player_karaoke_enter_cd),
                onClick = { actions.lyrics.setKaraokeMode(!on) },
                container = if (on) AlbumColors.Red else AlbumColors.White,
                tint = if (on) AlbumColors.White else AlbumColors.Ink,
                modifier = Modifier.semantics { selected = on },
            )
        }
    }

    if (menuOpen) {
        AlbumSheet(onDismiss = { menuOpen = false }, title = stringResource(R.string.album_lyrics_options)) {
            if (lyrics.canRefresh) {
                AlbumOptionRow(
                    stringResource(R.string.player_lyrics_refresh_cd),
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        menuOpen = false
                        actions.lyrics.refresh()
                    },
                )
            }
            if (lyrics.canDelete) {
                AlbumOptionRow(
                    stringResource(R.string.player_lyrics_delete_cd),
                    icon = Icons.Rounded.DeleteOutline,
                    tint = AlbumColors.RedDeep,
                    onClick = {
                        menuOpen = false
                        actions.lyrics.delete()
                    },
                )
            }
        }
    }
}
