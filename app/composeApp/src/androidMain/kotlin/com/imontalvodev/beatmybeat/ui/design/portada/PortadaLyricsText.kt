package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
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

@Composable
internal fun PortadaLyricsBody(
    state: PlayerUiState,
    actions: PlayerActions,
    karaoke: Boolean,
    modifier: Modifier,
) {
    val content = state.lyrics.content
    val lines = state.lyrics.syncedLines
    when {
        lines.isNotEmpty() -> PortadaSyncedLyrics(lines, state.progress, karaoke, actions.lyrics.seekTo, modifier)
        content is LyricsUiState.Ready -> Text(
            text = content.lyrics,
            style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        )
        else -> Column(
            modifier = modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val loading = content is LyricsUiState.Loading
            if (loading) CircularProgressIndicator()
            Text(
                text = when (content) {
                    is LyricsUiState.Loading -> stringResource(R.string.player_lyrics_loading)
                    is LyricsUiState.Empty -> content.message
                    else -> stringResource(R.string.player_lyrics_none_hint)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            if (!loading && state.lyrics.canRefresh) {
                Button(
                    onClick = actions.lyrics.refresh,
                    modifier = Modifier.padding(top = 24.dp).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.player_lyrics_find))
                }
            }
        }
    }
}

@Composable
private fun PortadaSyncedLyrics(
    lines: List<LrcLine>,
    progress: State<PlaybackProgress>,
    karaoke: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    val active by remember(lines) {
        derivedStateOf { LrcParser.lineAtPosition(lines, progress.value.lyricsPositionMs) }
    }
    val listState = rememberLazyListState()
    val reduced = rememberReducedMotionSetting()
    // Con letra grande del sistema, la línea activa crece menos para que las palabras no se partan.
    val fontScale = LocalDensity.current.fontScale
    val shrink = (1.15f / fontScale).coerceAtMost(1f)
    BoxWithConstraints(modifier) {
        val height = maxHeight
        LaunchedEffect(lines, active, karaoke, height) {
            val focus = active.coerceAtLeast(0)
            if (reduced) listState.scrollToItem(focus) else listState.animateScrollToItem(focus)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = height * 0.22f, bottom = height * 0.6f),
        ) {
            itemsIndexed(lines, key = { index, line -> "$index-${line.startMs}" }) { index, line ->
                val isActive = index == active
                val size = when {
                    karaoke && isActive -> (46 * shrink).sp
                    karaoke -> 26.sp
                    isActive -> (32 * shrink).sp
                    else -> 22.sp
                }
                val style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = size,
                    lineHeight = size * 1.1f,
                    letterSpacing = (-0.02).em,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = stringResource(R.string.portada_rep_seek_line)) {
                            onSeek(line.startMs)
                        }
                        .semantics { selected = isActive }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (isActive) {
                        PortadaActiveLine(line, progress, style)
                    } else {
                        Text(line.text, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Con tiempos por palabra se colorea lo cantado; sin ellos, la línea entera. */
@Composable
private fun PortadaActiveLine(
    line: LrcLine,
    progress: State<PlaybackProgress>,
    style: TextStyle,
) {
    val sung by remember(line) {
        derivedStateOf {
            if (line.words.isEmpty()) {
                line.text.length
            } else {
                LrcParser.karaokeHighlightLength(line, progress.value.lyricsPositionMs)
            }
        }
    }
    val sungColor = MaterialTheme.colorScheme.primary
    val restColor = MaterialTheme.colorScheme.onSurface
    Text(
        text = buildAnnotatedString {
            val cut = sung.coerceIn(0, line.text.length)
            withStyle(SpanStyle(color = sungColor)) { append(line.text.substring(0, cut)) }
            withStyle(SpanStyle(color = restColor)) { append(line.text.substring(cut)) }
        },
        style = style,
    )
}
