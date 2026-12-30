package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlaybackProgress
import com.imontalvodev.beatmybeat.ui.feature.player.formatMs

/** Único sitio del reproductor que lee el progreso: solo esto se recompone en cada tick. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PortadaPlayerSeekBar(
    progress: State<PlaybackProgress>,
    durationMs: Int,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val value = (drag ?: progress.value.fraction).coerceIn(0f, 1f)
    val duration = durationMs.coerceAtLeast(0)
    val elapsed = formatMs((value * duration).toInt())
    val total = formatMs(duration)
    val spoken = stringResource(R.string.player_slider_a11y, elapsed, total)
    val ink = MaterialTheme.colorScheme.onSurface
    val rail = ink.copy(alpha = 0.3f)
    Column(modifier) {
        Slider(
            value = value,
            onValueChange = {
                drag = it
                onPreview(it)
            },
            onValueChangeFinished = {
                drag?.let(onCommit)
                drag = null
            },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = spoken },
            thumb = { Box(Modifier.size(16.dp).background(ink, CircleShape)) },
            track = { slider ->
                Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                    val y = size.height / 2
                    val end = size.width * slider.value
                    drawLine(rail, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                    if (end > 0f) drawLine(ink, Offset(0f, y), Offset(end, y), size.height, StrokeCap.Round)
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).portadaPullUp(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Text(elapsed, style = MaterialTheme.typography.bodyMedium, color = muted)
            Text(total, style = MaterialTheme.typography.bodyMedium, color = muted)
        }
    }
}

/** Acerca los tiempos a la barra, cuya zona táctil es mucho más alta que la línea que se ve. */
private fun Modifier.portadaPullUp(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}
