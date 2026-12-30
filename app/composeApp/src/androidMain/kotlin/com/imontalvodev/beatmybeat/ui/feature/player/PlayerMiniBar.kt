package com.imontalvodev.beatmybeat.ui.feature.player

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.AppLogo
import com.imontalvodev.beatmybeat.ui.theme.AppText
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.Spacing
import coil.request.ImageRequest

@Composable
internal fun MiniPlayerBar(
    modifier: Modifier,
    title: String?,
    artist: String?,
    isPlaying: Boolean,
    position: Float,
    artwork: Bitmap?,
    progressAccessibilityLabel: String,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenExpanded: () -> Unit,
) {
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "mini_play_scale",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = position.coerceIn(0f, 1f),
        animationSpec = tween(Motion.QUICK),
        label = "mini_progress",
    )
    val expandCd = stringResource(R.string.player_cd_expand)
    val currentOnOpenExpanded by rememberUpdatedState(onOpenExpanded)
    // Tarjeta flotante con las cuatro esquinas redondeadas: se lee como un objeto que se puede
    // abrir (tocar o deslizar hacia arriba), no como parte de la barra de navegación.
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = { if (totalDrag < -40f) currentOnOpenExpanded() },
                ) { change, dragAmount ->
                    change.consume()
                    totalDrag += dragAmount
                }
            },
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = expandCd, onClick = onOpenExpanded)
                    .padding(start = Spacing.sm, end = Spacing.xs, top = Spacing.sm, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(Radius.sm))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    val miniCtx = LocalContext.current
                    Crossfade(
                        targetState = artwork,
                        animationSpec = tween(Motion.STANDARD),
                        label = "mini_artwork_cf",
                    ) { bmp ->
                        if (bmp != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(miniCtx)
                                    .data(bmp)
                                    .crossfade(180)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            AppLogo(
                                size = 44.dp,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.size(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = (title ?: stringResource(R.string.player_no_song))
                            .toTitleCaseSimple(),
                        style = AppText.trackTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val miniArtist = (artist ?: "").toDisplayArtist()
                    if (miniArtist.isNotBlank()) {
                        Text(
                            text = miniArtist,
                            style = AppText.trackArtist,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // Círculo relleno con el color del texto: es la acción principal de la tarjeta.
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .scale(playScale)
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.player_cd_play_pause),
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.surface,
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.player_next_cd),
                        modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            // Solo indicador: buscar en una barra fina provocaba saltos accidentales al tocar la
            // tarjeta. La búsqueda precisa vive en el reproductor expandido. Va de borde a borde.
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .semantics { contentDescription = progressAccessibilityLabel },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
        }
    }
}
