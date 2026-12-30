package com.imontalvodev.beatmybeat.ui.design.album

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val AlbumNeutralTint = Color(0xFFEEF2F4)

/**
 * Luminancia mínima del fondo teñido. Con ella el texto atenuado y el rojo oscuro superan 4,5:1 y
 * el rojo del control de avance supera 3:1, sea cual sea el tono.
 */
private const val MIN_TINT_LUMINANCE = 0.8f

/** Versión muy clara del tono de [rgb]; los grises se quedan en el tono neutro. */
internal fun albumPaleTint(rgb: Int): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(rgb, hsl)
    return albumPaleTint(hsl[0], hsl[1])
}

internal fun albumPaleTint(hue: Float, saturation: Float): Color {
    if (saturation < 0.12f) return AlbumNeutralTint
    var lightness = 0.91f
    var tint = Color.hsl(hue.coerceIn(0f, 359.9f), saturation.coerceAtMost(0.55f), lightness)
    while (tint.luminance() < MIN_TINT_LUMINANCE && lightness < 0.99f) {
        lightness += 0.01f
        tint = Color.hsl(hue.coerceIn(0f, 359.9f), saturation.coerceAtMost(0.55f), lightness)
    }
    return tint
}

/** Tono de fondo del reproductor y de la letra, derivado de la portada y con cambio animado. */
@Composable
internal fun rememberAlbumTint(artwork: Bitmap?): State<Color> {
    val target by produceState(AlbumNeutralTint, artwork) {
        value = withContext(Dispatchers.Default) {
            val swatch = artwork?.takeUnless { it.isRecycled }?.let {
                runCatching { Palette.from(it).maximumColorCount(12).generate().dominantSwatch }.getOrNull()
            }
            swatch?.let { albumPaleTint(it.rgb) } ?: AlbumNeutralTint
        }
    }
    val reduced = rememberReducedMotionSetting()
    return animateColorAsState(target, if (reduced) snap() else tween(500), label = "album_tint")
}
