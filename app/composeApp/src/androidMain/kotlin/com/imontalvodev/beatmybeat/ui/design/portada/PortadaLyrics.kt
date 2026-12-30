package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.KaraokeTuning
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.isLight

/** Letra a pantalla completa sobre la carátula atenuada; con karaoke, además tono y velocidad. */
@Composable
internal fun PortadaLyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    val lyrics = state.lyrics
    val karaoke = lyrics.karaokeMode && lyrics.syncedLines.isNotEmpty()
    val background = MaterialTheme.colorScheme.background
    val title = stringResource(R.string.portada_rep_lyrics)
    Box(
        modifier
            .fillMaxSize()
            .background(background)
            .portadaBlockTouches()
            .semantics { paneTitle = title },
    ) {
        state.nowPlaying.artwork?.let { art ->
            Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // En temas claros el texto es oscuro y el velo tiene que ser más denso.
            val veil = if (currentBeatMyBeatThemeProfile().isLight) 0.92f else 0.82f
            Box(Modifier.fillMaxSize().background(background.copy(alpha = veil)))
        }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars)),
        ) {
            val landscape = maxWidth > maxHeight
            val stackSteppers = !landscape && maxWidth < 340.dp * LocalDensity.current.fontScale
            Column(Modifier.fillMaxSize()) {
                PortadaLyricsTopBar(state, actions, karaoke)
                if (karaoke && !lyrics.hasWordTimings) {
                    Text(
                        text = stringResource(R.string.portada_rep_line_only),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
                PortadaLyricsBody(state, actions, karaoke, Modifier.weight(1f).fillMaxWidth())
                PortadaLyricsBottom(state, actions, karaoke, landscape, stackSteppers)
            }
        }
    }
}

@Composable
private fun PortadaLyricsTopBar(state: PlayerUiState, actions: PlayerActions, karaoke: Boolean) {
    val lyrics = state.lyrics
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PortadaPlayerIconButton(
            icon = Icons.Filled.KeyboardArrowDown,
            description = stringResource(R.string.portada_rep_back),
            onClick = actions.lyrics.close,
        )
        Spacer(Modifier.weight(1f))
        if (!karaoke && (lyrics.canRefresh || lyrics.canDelete)) PortadaLyricsMenu(state, actions)
        if (lyrics.syncedLines.isNotEmpty()) {
            val stateText = stringResource(if (karaoke) R.string.portada_rep_on else R.string.portada_rep_off)
            PortadaPlayerIconButton(
                icon = if (karaoke) Icons.Filled.Mic else Icons.Filled.MicOff,
                description = stringResource(
                    if (karaoke) R.string.player_karaoke_exit_cd else R.string.player_karaoke_enter_cd,
                ),
                onClick = { actions.lyrics.setKaraokeMode(!karaoke) },
                modifier = Modifier.semantics { stateDescription = stateText },
                tint = if (karaoke) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                container = if (karaoke) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
private fun PortadaLyricsMenu(state: PlayerUiState, actions: PlayerActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        PortadaPlayerIconButton(
            icon = Icons.Filled.MoreVert,
            description = stringResource(R.string.player_cd_more_options),
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (state.lyrics.canRefresh) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_lyrics_refresh_cd)) },
                    leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                    onClick = { open = false; actions.lyrics.refresh() },
                )
            }
            if (state.lyrics.canDelete) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_lyrics_delete_cd)) },
                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null) },
                    onClick = { open = false; actions.lyrics.delete() },
                )
            }
        }
    }
}

@Composable
private fun PortadaLyricsBottom(
    state: PlayerUiState,
    actions: PlayerActions,
    karaoke: Boolean,
    landscape: Boolean,
    stackSteppers: Boolean,
) {
    val lyrics = state.lyrics
    val canReset = karaoke && !KaraokeTuning.isNeutral(lyrics.karaokePitchSemitones, lyrics.karaokeSpeed)
    val play = @Composable {
        PortadaPlayButton(state.nowPlaying.isPlaying, actions.playback.togglePlay, 64.dp, 36.dp)
    }
    val reset = @Composable {
        if (canReset) {
            TextButton(onClick = actions.lyrics.resetKaraokeTuning) {
                Text(stringResource(R.string.player_karaoke_tuning_reset))
            }
        }
    }
    if (landscape) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (karaoke) PortadaKaraokeControls(state, actions, stacked = false, Modifier.weight(1f))
            reset()
            play()
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (karaoke) PortadaKaraokeControls(state, actions, stackSteppers, Modifier.fillMaxWidth())
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                play()
                Box(Modifier.align(Alignment.CenterEnd)) { reset() }
            }
        }
    }
}
