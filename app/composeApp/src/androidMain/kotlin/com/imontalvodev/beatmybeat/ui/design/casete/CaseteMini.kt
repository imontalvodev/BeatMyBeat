package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

private const val DEGREES_PER_SECOND = 90f

/**
 * Giro de las bobinas en grados. Se lee en la fase de dibujo; queda quieto en pausa o con las
 * animaciones del sistema desactivadas.
 */
@Composable
internal fun rememberReelAngle(spinning: Boolean): () -> Float {
    val reduced = rememberReducedMotionSetting()
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning, reduced) {
        if (!spinning || reduced) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                angle.floatValue = (angle.floatValue + (now - last) / 1e9f * DEGREES_PER_SECOND) % 360f
                last = now
            }
        }
    }
    return remember { { angle.floatValue } }
}

@Composable
internal fun SpinningReel(spinning: Boolean, modifier: Modifier) {
    val angle = rememberReelAngle(spinning)
    Canvas(modifier.graphicsLayer { rotationZ = angle() }) {
        drawReel(Offset(size.width / 2, size.height / 2), size.minDimension / 2 * 0.9f, face = CaseteColors.Cream)
    }
}

/**
 * Pantallita del reproductor mínimo: tocar o deslizar arriba abre el grande. [progress] se lee al
 * dibujar para no recomponer en cada tick.
 */
@Composable
internal fun MiniDisplay(
    title: String?,
    artist: String,
    isPlaying: Boolean,
    progress: () -> Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val open by rememberUpdatedState(onOpen)
    val expandLabel = stringResource(R.string.player_cd_expand)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(CaseteColors.Black)
            .drawWithContent {
                drawContent()
                val height = 3.dp.toPx()
                drawRect(
                    CaseteColors.YellowLight,
                    topLeft = Offset(0f, size.height - height),
                    size = Size(size.width * progress().coerceIn(0f, 1f), height),
                )
            }
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -24.dp.toPx()) open() },
                ) { _, amount -> dragged += amount }
            }
            .clickable(onClickLabel = expandLabel, onClick = onOpen)
            .heightIn(min = 52.dp)
            .padding(start = 14.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SpinningReel(isPlaying, Modifier.size(34.dp))
        Text(
            text = buildAnnotatedString {
                append(title ?: stringResource(R.string.player_no_song))
                if (title != null && artist.isNotBlank()) {
                    withStyle(SpanStyle(color = CaseteColors.MutedOnDark, fontWeight = FontWeight.Medium)) {
                        append("  ")
                        append(artist)
                    }
                }
            },
            style = CaseteTypography.titleMedium.copy(fontSize = CaseteTypography.bodyLarge.fontSize),
            color = CaseteColors.YellowLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box {
            Row {
                CaseteIconButton(
                    icon = if (isPlaying) CaseteIcons.Pause else CaseteIcons.Play,
                    description = stringResource(R.string.player_cd_play_pause),
                    onClick = onTogglePlay,
                    tint = CaseteColors.YellowLight,
                )
                CaseteIconButton(
                    icon = CaseteIcons.Next,
                    description = stringResource(R.string.player_next_cd),
                    onClick = onNext,
                    tint = CaseteColors.YellowLight,
                )
            }
        }
    }
}
