package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

class AlbumTintTest {

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun todoTonoMantieneElContraste() {
        val tints = (0 until 360 step 5).flatMap { hue ->
            listOf(0.2f, 0.55f, 1f).map { albumPaleTint(hue.toFloat(), it) }
        } + AlbumNeutralTint
        tints.forEach { tint ->
            assertTrue(contrast(AlbumColors.Ink, tint) >= 4.5f, "tinta $tint")
            assertTrue(contrast(AlbumColors.MutedOnTint, tint) >= 4.5f, "atenuado $tint")
            assertTrue(contrast(AlbumColors.RedDeep, tint) >= 4.5f, "rojo oscuro $tint")
            assertTrue(contrast(AlbumColors.Red, tint) >= 3f, "control $tint")
        }
    }
}
