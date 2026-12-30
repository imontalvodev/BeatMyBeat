package com.imontalvodev.beatmybeat.ui.design.portada

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.feature.player.toDisplayArtist
import com.imontalvodev.beatmybeat.ui.feature.player.toTitleCaseSimple
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

/**
 * Reproductor a pantalla completa: la carátula arriba, fundida con el fondo, y los controles sobre
 * color liso para que el texto se lea con cualquier imagen.
 */
@Composable
internal fun PortadaNowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .portadaBlockTouches(),
    ) {
        val artwork = state.nowPlaying.artwork
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                PortadaCover(artwork, fadeBottom = false, modifier = Modifier.fillMaxHeight().weight(0.8f))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    PortadaPlayerTopBar(state, actions)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        PortadaPlayerControls(state, actions, compact = true)
                    }
                }
            }
        } else {
            // Las carátulas son cuadradas: más alto que 1,4 veces el ancho recortaría demasiado.
            val coverMaxHeight = maxWidth * 1.4f
            val controlsMaxHeight = maxHeight * 0.72f
            Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    PortadaCover(
                        artwork = artwork,
                        fadeBottom = true,
                        modifier = Modifier.fillMaxWidth().height(min(maxHeight, coverMaxHeight)),
                    )
                }
                Column(
                    modifier = Modifier
                        .heightIn(max = controlsMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    PortadaPlayerControls(state, actions, compact = false)
                }
            }
            PortadaPlayerTopBar(state, actions, Modifier.statusBarsPadding())
        }
    }
}

@Composable
private fun PortadaCover(artwork: Bitmap?, fadeBottom: Boolean, modifier: Modifier) {
    val background = MaterialTheme.colorScheme.background
    val reduced = rememberReducedMotionSetting()
    Box(modifier) {
        Crossfade(artwork, animationSpec = tween(if (reduced) 0 else 250), label = "portada_cover") { bitmap ->
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(120.dp),
                    )
                }
            }
        }
        // Bajo la barra de estado y los botones superiores, por si la carátula es blanca o negra.
        Box(
            Modifier
                .fillMaxWidth()
                .height(128.dp)
                .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.85f), background.copy(alpha = 0f)))),
        )
        Spacer(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(background.copy(alpha = 0.5f)),
        )
        if (fadeBottom) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to background.copy(alpha = 0f),
                            0.85f to background.copy(alpha = 0.75f),
                            1f to background,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun PortadaPlayerControls(state: PlayerUiState, actions: PlayerActions, compact: Boolean) {
    val track = state.nowPlaying.track
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                val titleStyle = if (compact) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.displaySmall
                }
                Text(
                    text = track?.title.orEmpty().toTitleCaseSimple(),
                    style = titleStyle.copy(letterSpacing = (-0.025).em),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = track?.artist.orEmpty().toDisplayArtist(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            PortadaFavoriteButton(state.nowPlaying.isFavorite, actions.playback.toggleFavorite)
        }
        PortadaPlayerSeekBar(
            progress = state.progress,
            durationMs = track?.durationMs?.toInt() ?: 0,
            onPreview = actions.playback.seekPreview,
            onCommit = actions.playback.seekCommit,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        PortadaPlayerTransport(state, actions, Modifier.padding(horizontal = 12.dp))
        PortadaPlayerModes(state, actions, Modifier.padding(horizontal = 14.dp).padding(bottom = 4.dp))
    }
}
