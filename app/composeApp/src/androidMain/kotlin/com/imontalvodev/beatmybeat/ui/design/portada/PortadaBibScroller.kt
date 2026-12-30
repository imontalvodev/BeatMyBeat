package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight

/**
 * Índice de iniciales: se toca o se arrastra, y la letra sale de la altura del dedo. Si no caben
 * todas, se pintan salteadas pero el arrastre sigue llegando a cada una.
 */
@Composable
internal fun PortadaBibScroller(letters: List<Char>, onLetter: (Char) -> Unit, modifier: Modifier) {
    var active by remember { mutableStateOf<Char?>(null) }
    val currentLetters by rememberUpdatedState(letters)
    val currentOnLetter by rememberUpdatedState(onLetter)

    fun pick(y: Float, height: Int) {
        if (height <= 0) return
        val index = (y / height * currentLetters.size).toInt().coerceIn(0, currentLetters.lastIndex)
        currentLetters[index].let {
            active = it
            currentOnLetter(it)
        }
    }

    BoxWithConstraints(modifier = modifier.width(28.dp)) {
        val density = LocalDensity.current
        val slot = with(density) { 16.sp.toDp() }
        val fits = (maxHeight / slot).toInt().coerceAtLeast(1)
        val step = (letters.size + fits - 1) / fits
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { active = null },
                        onDragCancel = { active = null },
                    ) { change, _ -> pick(change.position.y, size.height) }
                }
                .pointerInput(Unit) {
                    detectTapGestures {
                        pick(it.y, size.height)
                        active = null
                    }
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.filterIndexed { i, _ -> i % step.coerceAtLeast(1) == 0 }.forEach { letter ->
                Text(
                    letter.toString(),
                    style = TextStyle(fontFamily = InstrumentSans, fontSize = 12.sp, lineHeight = 14.sp),
                    color = if (letter == active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
