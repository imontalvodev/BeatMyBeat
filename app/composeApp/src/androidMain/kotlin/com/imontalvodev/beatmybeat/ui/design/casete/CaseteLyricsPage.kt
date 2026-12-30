package com.imontalvodev.beatmybeat.ui.design.casete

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.shared.lyrics.LrcLine
import com.imontalvodev.beatmybeat.shared.lyrics.LrcParser
import com.imontalvodev.beatmybeat.ui.feature.player.LyricsUiState
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

private val PastInk = Color(0xFF6B594C)

/** Contenido de la hoja: cabecera con título y artista, y la letra o su estado. */
@Composable
internal fun LyricsPage(state: PlayerUiState, actions: PlayerActions) {
    val lyrics = state.lyrics
    val content = lyrics.content
    when {
        lyrics.syncedLines.isNotEmpty() -> SyncedLyrics(state, actions)
        content is LyricsUiState.Ready -> Page(state) {
            content.lyrics.lines().forEach { line ->
                Text(line, style = HandTitle.copy(fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 30.sp))
            }
        }
        content is LyricsUiState.Loading -> Page(state) {
            CircularProgressIndicator(color = CaseteColors.RedDeep, modifier = Modifier.align(Alignment.CenterHorizontally))
            Note(stringResource(R.string.player_lyrics_loading))
        }
        else -> Page(state) {
            Note((content as? LyricsUiState.Empty)?.message ?: stringResource(R.string.player_lyrics_none_hint))
            if (lyrics.canRefresh) {
                CaseteKey(
                    label = stringResource(R.string.player_lyrics_find),
                    onClick = actions.lyrics.refresh,
                    color = KeyColor.Red,
                    height = 52.dp,
                    travel = 4.dp,
                    shadow = CaseteColors.Brown.copy(alpha = 0.45f),
                    labelSize = 17.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Page(state: PlayerUiState, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SheetTitle(state)
        content()
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = CaseteTypography.bodyLarge,
        color = CaseteColors.Muted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    )
}

@Composable
private fun SheetTitle(state: PlayerUiState) {
    val track = state.nowPlaying.track
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(
            track?.title ?: stringResource(R.string.player_no_song),
            style = HandTitle.copy(fontSize = 32.sp, lineHeight = 36.sp),
            modifier = Modifier.semantics { heading() },
        )
        track?.artist?.let { Text(it, style = CaseteTypography.titleMedium, color = CaseteColors.Muted) }
    }
}

@Composable
private fun SyncedLyrics(state: PlayerUiState, actions: PlayerActions) {
    val lines = state.lyrics.syncedLines
    val position = state.progress
    val active by remember(lines, position) {
        derivedStateOf { LrcParser.lineAtPosition(lines, position.value.lyricsPositionMs) }
    }
    val focus by remember(lines, position) {
        derivedStateOf { LrcParser.focusLineAtPosition(lines, position.value.lyricsPositionMs) }
    }
    val reduced = rememberReducedMotionSetting()
    val listState = rememberLazyListState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val third = with(LocalDensity.current) { (maxHeight / 3).roundToPx() }
        LaunchedEffect(focus, lines, third) {
            // El primer elemento de la lista es la cabecera.
            if (focus <= 0) return@LaunchedEffect
            if (reduced) {
                listState.scrollToItem(focus + 1, -third)
            } else {
                listState.animateScrollToItem(focus + 1, -third)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = maxHeight / 2),
        ) {
            item(key = "title") { SheetTitle(state) }
            itemsIndexed(lines, key = { index, line -> "${index}_${line.startMs}" }) { index, line ->
                LyricLine(
                    line = line,
                    isActive = index == active,
                    isPast = active >= 0 && index < active,
                    karaoke = state.lyrics.karaokeMode,
                    positionMs = { position.value.lyricsPositionMs },
                    onClick = { actions.lyrics.seekTo(line.startMs) },
                )
            }
        }
    }
}

@Composable
private fun LyricLine(
    line: LrcLine,
    isActive: Boolean,
    isPast: Boolean,
    karaoke: Boolean,
    positionMs: () -> Long,
    onClick: () -> Unit,
) {
    val size = when {
        isActive -> if (karaoke) 28.sp else 24.sp
        else -> if (karaoke) 22.sp else 20.sp
    }
    val style = HandTitle.copy(
        fontSize = size,
        lineHeight = size * 1.35f,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        color = if (isPast) PastInk else CaseteColors.Brown,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(
                    CaseteColors.Ruled,
                    Offset(0f, this.size.height - stroke / 2),
                    Offset(this.size.width, this.size.height - stroke / 2),
                    strokeWidth = stroke,
                )
            }
            .clickable(onClick = onClick)
            .semantics { selected = isActive }
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        if (isActive) {
            // Por palabra solo si la fuente trae sus tiempos; si no, se resalta la línea entera.
            val sung = if (line.words.isNotEmpty()) {
                LrcParser.karaokeHighlightLength(line, positionMs())
            } else {
                line.text.length
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(background = CaseteColors.YellowLight)) {
                        append(line.text.substring(0, sung))
                    }
                    append(line.text.substring(sung))
                },
                style = style,
            )
        } else {
            Text(line.text, style = style)
        }
    }
}
