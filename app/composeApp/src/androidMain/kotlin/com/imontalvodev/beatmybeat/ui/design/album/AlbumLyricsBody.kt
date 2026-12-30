package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.lyrics.LrcLine
import com.imontalvodev.beatmybeat.shared.lyrics.LrcParser
import com.imontalvodev.beatmybeat.ui.feature.player.LyricsUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlaybackProgress
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

internal val AlbumLyricsMuted = Color(0xFF4A6470)

@Composable
internal fun AlbumLyricsBody(
    state: PlayerUiState,
    actions: PlayerActions,
    karaoke: Boolean,
    modifier: Modifier,
) {
    val lyrics = state.lyrics
    when (val content = lyrics.content) {
        LyricsUiState.Idle, LyricsUiState.Loading -> Column(
            modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            if (content == LyricsUiState.Loading) CircularProgressIndicator(color = AlbumColors.RedDeep)
            Text(
                stringResource(
                    if (content == LyricsUiState.Loading) R.string.player_lyrics_loading
                    else R.string.player_lyrics_none_hint,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = AlbumColors.MutedOnTint,
            )
        }
        is LyricsUiState.Empty -> Column(
            modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            AlbumMessage(
                title = content.message,
                action = if (lyrics.canRefresh) stringResource(R.string.player_lyrics_find) else null,
                onAction = actions.lyrics.refresh,
            )
        }
        is LyricsUiState.Ready -> if (lyrics.syncedLines.isEmpty()) {
            Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
                if (state.lyrics.karaokeMode) {
                    Text(
                        stringResource(R.string.album_karaoke_needs_sync),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlbumColors.MutedOnTint,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
                Text(content.lyrics, style = lyricStyle(24f), color = AlbumColors.Ink)
            }
        } else {
            Column(modifier) {
                if (karaoke && !lyrics.hasWordTimings) {
                    Text(
                        stringResource(R.string.album_only_lines),
                        style = MaterialTheme.typography.bodySmall,
                        color = AlbumColors.MutedOnTint,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
                AlbumSyncedLyrics(lyrics.syncedLines, state.progress, karaoke, actions.lyrics.seekTo, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun lyricStyle(size: Float): TextStyle = MaterialTheme.typography.headlineSmall.copy(
    fontSize = size.sp,
    lineHeight = (size * 1.15f).sp,
    letterSpacing = (-0.015).em,
)

@Composable
private fun AlbumSyncedLyrics(
    lines: List<LrcLine>,
    progress: State<PlaybackProgress>,
    karaoke: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    val active by remember(lines, progress) {
        derivedStateOf { LrcParser.lineAtPosition(lines, progress.value.lyricsPositionMs) }
    }
    val focus by remember(lines, progress) {
        derivedStateOf { LrcParser.focusLineAtPosition(lines, progress.value.lyricsPositionMs) }
    }
    val listState = rememberLazyListState()
    val reduced = rememberReducedMotionSetting()
    LaunchedEffect(focus, lines, karaoke) {
        if (focus < 0) return@LaunchedEffect
        if (reduced) listState.scrollToItem(focus) else listState.animateScrollToItem(focus)
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = maxHeight * 0.22f, bottom = maxHeight * 0.7f),
        ) {
            itemsIndexed(lines, key = { index, line -> "$index-${line.startMs}" }) { index, line ->
                val isActive = index == active
                val size = if (!isActive) 26f else if (karaoke) 46f else 32f
                val style = lyricStyle(size)
                val lineModifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(line.startMs) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 10.dp)
                if (isActive && karaoke && line.words.isNotEmpty()) {
                    AlbumWordLine(line, progress, style, lineModifier)
                } else {
                    Text(
                        line.text,
                        style = style,
                        color = if (isActive) AlbumColors.RedDeep else AlbumLyricsMuted,
                        modifier = lineModifier,
                    )
                }
            }
        }
    }
}

/** Lo cantado en rojo y lo que falta en tinta; solo con tiempos reales por palabra. */
@Composable
private fun AlbumWordLine(line: LrcLine, progress: State<PlaybackProgress>, style: TextStyle, modifier: Modifier) {
    val length by remember(line, progress) {
        derivedStateOf { LrcParser.karaokeHighlightLength(line, progress.value.lyricsPositionMs) }
    }
    val sung = length.coerceIn(0, line.text.length)
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = AlbumColors.RedDeep)) { append(line.text.substring(0, sung)) }
            withStyle(SpanStyle(color = AlbumColors.Ink)) { append(line.text.substring(sung)) }
        },
        style = style,
        modifier = modifier,
    )
}
