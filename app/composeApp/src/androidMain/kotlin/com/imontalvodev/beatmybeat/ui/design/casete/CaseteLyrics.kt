package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

@Composable
internal fun CaseteLyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(CaseteColors.Yellow)
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val landscape = maxWidth > maxHeight
        val panelHeight = maxHeight * 0.5f
        Column(Modifier.fillMaxSize()) {
            LyricsHeader(state, actions)
            if (landscape) {
                Row(Modifier.weight(1f)) {
                    LyricsSheet(state, actions, Modifier.weight(1.3f).fillMaxHeight())
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(CaseteColors.Brown)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LyricsControls(state, actions)
                    }
                }
            } else {
                LyricsSheet(state, actions, Modifier.weight(1f).fillMaxWidth())
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(CaseteColors.Brown)
                        .heightIn(max = panelHeight)
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LyricsControls(state, actions)
                }
            }
        }
    }
}

@Composable
private fun LyricsHeader(state: PlayerUiState, actions: PlayerActions) {
    var menu by remember { mutableStateOf(false) }
    val lyrics = state.lyrics
    YellowHeader {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CaseteIconButton(
                icon = CaseteIcons.Down,
                description = stringResource(R.string.casete_back),
                onClick = actions.lyrics.close,
            )
            Text(
                stringResource(R.string.casete_lyrics_title),
                style = CaseteTypography.titleMedium,
                color = CaseteColors.Brown,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Box {
                CaseteIconButton(
                    icon = CaseteIcons.More,
                    description = stringResource(R.string.casete_lyrics_options),
                    onClick = { menu = true },
                    enabled = lyrics.canRefresh || lyrics.canDelete,
                )
                CaseteMenu(menu, { menu = false }) {
                    if (lyrics.canRefresh) {
                        CaseteMenuItem(
                            stringResource(R.string.player_lyrics_refresh_cd),
                            {
                                menu = false
                                actions.lyrics.refresh()
                            },
                        )
                    }
                    if (lyrics.canDelete) {
                        CaseteMenuItem(
                            stringResource(R.string.player_lyrics_delete_cd),
                            {
                                menu = false
                                actions.lyrics.delete()
                            },
                            destructive = true,
                        )
                    }
                }
            }
        }
    }
}

/** La hoja de la caja: papel ligeramente torcido con su sombra. */
@Composable
private fun LyricsSheet(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    Box(modifier.padding(horizontal = 20.dp, vertical = 10.dp), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .drawBehind {
                    rotate(-1f) {
                        drawRect(
                            CaseteColors.Brown.copy(alpha = 0.35f),
                            topLeft = Offset(0f, 6.dp.toPx()),
                            size = Size(size.width, size.height),
                        )
                        drawRect(CaseteColors.Paper)
                    }
                }
                // El papel va torcido: sin este margen el texto asoma por encima del borde al desplazarse.
                .padding(vertical = 8.dp)
                .clipToBounds(),
        ) {
            LyricsPage(state, actions)
        }
    }
}

@Composable
private fun LyricsControls(state: PlayerUiState, actions: PlayerActions) {
    val lyrics = state.lyrics
    val playing = state.nowPlaying.isPlaying
    Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(vertical = 8.dp)) {
        if (lyrics.karaokeMode) {
            if (!lyrics.hasWordTimings) {
                Text(
                    stringResource(R.string.player_karaoke_mode_line_sync),
                    style = CaseteTypography.bodyMedium,
                    color = CaseteColors.MutedOnDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            KaraokeFaders(lyrics, actions.lyrics, Modifier.padding(horizontal = 24.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            val height = if (isShortScreen()) 56.dp else 76.dp
            CaseteKey(
                label = stringResource(R.string.casete_key_karaoke),
                icon = CaseteIcons.Mic,
                onClick = { actions.lyrics.setKaraokeMode(!lyrics.karaokeMode) },
                checked = lyrics.karaokeMode,
                enabled = lyrics.syncedLines.isNotEmpty(),
                height = height,
                modifier = Modifier.weight(1f),
                description = stringResource(
                    if (lyrics.karaokeMode) R.string.player_karaoke_exit_cd else R.string.player_karaoke_enter_cd,
                ),
            )
            CaseteKey(
                label = stringResource(if (playing) R.string.casete_key_pause else R.string.player_play),
                icon = if (playing) CaseteIcons.Pause else CaseteIcons.Play,
                onClick = actions.playback.togglePlay,
                color = KeyColor.Red,
                height = height,
                modifier = Modifier.weight(1f),
            )
            CaseteKey(
                label = stringResource(R.string.casete_key_queue),
                icon = CaseteIcons.Queue,
                onClick = actions.queue.open,
                height = height,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
