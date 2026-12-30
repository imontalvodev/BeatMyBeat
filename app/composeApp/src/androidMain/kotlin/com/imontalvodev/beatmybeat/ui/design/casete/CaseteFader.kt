package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp

/**
 * Mando deslizante 0..1. [value] se lee al dibujar. [filled] pinta el tramo recorrido (barra de
 * avance); sin él es un mando con marca central, como el de una pletina.
 */
@Composable
internal fun CaseteFader(
    value: () -> Float,
    onChange: (Float) -> Unit,
    onFinish: (Float) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    val last = remember { mutableFloatStateOf(0f) }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(value(), 0f..1f)
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    change(clamped)
                    finish(clamped)
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val target = (offset.x / size.width).coerceIn(0f, 1f)
                    change(target)
                    finish(target)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        last.floatValue = (offset.x / size.width).coerceIn(0f, 1f)
                        change(last.floatValue)
                    },
                    onDragEnd = { finish(last.floatValue) },
                    onDragCancel = { finish(last.floatValue) },
                ) { input, _ ->
                    last.floatValue = (input.position.x / size.width).coerceIn(0f, 1f)
                    change(last.floatValue)
                }
            },
    ) {
        val share = value().coerceIn(0f, 1f)
        val middle = size.height / 2
        val trackHeight = (if (filled) 6 else 4).dp.toPx()
        val thumb = Size((if (filled) 16 else 28).dp.toPx(), (if (filled) 32 else 26).dp.toPx())
        drawRect(
            if (filled) CaseteColors.Track else CaseteColors.Black,
            topLeft = Offset(0f, middle - trackHeight / 2),
            size = Size(size.width, trackHeight),
        )
        if (filled) {
            drawRect(
                CaseteColors.YellowLight,
                topLeft = Offset(0f, middle - trackHeight / 2),
                size = Size(size.width * share, trackHeight),
            )
        }
        val x = (size.width * share - thumb.width / 2).coerceIn(0f, size.width - thumb.width)
        val top = middle - thumb.height / 2
        val radius = CornerRadius(3.dp.toPx())
        drawRoundRect(CaseteColors.Black, Offset(x, top + 3.dp.toPx()), thumb, radius)
        drawRoundRect(CaseteColors.Cream, Offset(x, top), thumb, radius)
        if (!filled) {
            drawRect(
                CaseteColors.Red,
                topLeft = Offset(x + thumb.width / 2 - 1.dp.toPx(), top + 3.dp.toPx()),
                size = Size(2.dp.toPx(), thumb.height - 6.dp.toPx()),
            )
        }
    }
}
