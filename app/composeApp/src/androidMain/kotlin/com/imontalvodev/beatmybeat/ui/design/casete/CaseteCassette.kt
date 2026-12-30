package com.imontalvodev.beatmybeat.ui.design.casete

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import kotlin.math.sqrt

private const val WIDTH = 358f
private const val HEIGHT = 232f
private const val SPOOL_FULL = 46f
private const val SPOOL_EMPTY = 26f
private val SpoolColor = Color(0xFF3B2418)

/**
 * Casete dibujado sobre una rejilla de 358×232. La carátula va en la etiqueta, las bobinas giran
 * mientras suena y la cinta pasa de la izquierda a la derecha con [progress].
 */
@Composable
internal fun Cassette(
    trackId: Long,
    title: String,
    artist: String,
    artwork: Bitmap?,
    spinning: Boolean,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.casete_cassette_cd, title, artist)
    val color = tapeColor(trackId)
    val angle = rememberReelAngle(spinning)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CaseteColors.Black)
            .padding(8.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        BoxWithConstraints(Modifier.aspectRatio(WIDTH / HEIGHT)) {
            val unit = maxWidth / WIDTH
            Canvas(Modifier.size(maxWidth, unit * HEIGHT)) { inGrid { drawShell(color) } }
            Box(
                Modifier
                    .offset(unit * 26f, unit * 70f)
                    .size(unit * 306f, unit * 82f),
            ) {
                if (artwork != null) {
                    Image(
                        artwork.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(unit * 306f, unit * 82f),
                    )
                } else {
                    Canvas(Modifier.size(unit * 306f, unit * 82f)) {
                        drawRect(color)
                        repeat(4) { i ->
                            drawRect(
                                CaseteColors.Paper.copy(alpha = 0.55f),
                                topLeft = Offset(0f, size.height * (0.14f + i * 0.21f)),
                                size = Size(size.width, size.height * 0.07f),
                            )
                        }
                    }
                }
            }
            Canvas(Modifier.size(maxWidth, unit * HEIGHT)) {
                val share = progress().coerceIn(0f, 1f)
                inGrid { drawWindow(share) }
            }
            Reel(unit, Offset(112f, 112f), 15f, angle)
            Reel(unit, Offset(246f, 112f), 40f, angle)
            CassetteText(title, unit, x = 44f, y = 22f, width = 270f, height = 38f, size = 27f, ShantellSans, FontWeight.Bold)
            CassetteText(artist, unit, x = 44f, y = 152f, width = 270f, height = 18f, size = 15f, BarlowSemiCondensed, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Reel(unit: Dp, center: Offset, start: Float, angle: () -> Float) {
    Canvas(
        Modifier
            .offset(unit * (center.x - 21f), unit * (center.y - 21f))
            .size(unit * 42f)
            .graphicsLayer { rotationZ = start + angle() },
    ) {
        drawReel(Offset(size.width / 2, size.height / 2), size.width / 2)
    }
}

/** Texto de la etiqueta: parte del dibujo, así que no crece con la letra del sistema. */
@Composable
private fun CassetteText(
    text: String,
    unit: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    size: Float,
    family: androidx.compose.ui.text.font.FontFamily,
    weight: FontWeight,
) {
    val density = LocalDensity.current
    val max = with(density) { (unit * size).toSp() }
    val min = with(density) { (unit * (size * 0.65f)).toSp() }
    Box(
        Modifier.offset(unit * x, unit * y).size(unit * width, unit * height),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text = text,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = min, maxFontSize = max),
            style = TextStyle(fontFamily = family, fontWeight = weight, color = CaseteColors.Brown),
        )
    }
}

private inline fun DrawScope.inGrid(block: DrawScope.() -> Unit) {
    scale(size.width / WIDTH, pivot = Offset.Zero) { block() }
}

private fun DrawScope.drawShell(color: Color) {
    drawRoundRect(color, size = Size(WIDTH, HEIGHT), cornerRadius = CornerRadius(14f))
    drawRoundRect(Color.White.copy(alpha = 0.3f), size = Size(WIDTH, 8f), cornerRadius = CornerRadius(4f))
    listOf(Offset(14f, 16f), Offset(344f, 16f), Offset(14f, 216f), Offset(344f, 216f)).forEach {
        drawCircle(CaseteColors.Brown.copy(alpha = 0.45f), 5f, it)
    }
    drawRoundRect(CaseteColors.Paper, Offset(26f, 18f), Size(306f, 152f), CornerRadius(8f))
    drawLine(CaseteColors.Ruled, Offset(42f, 62f), Offset(316f, 62f), strokeWidth = 2f)
    val foot = Path().apply {
        moveTo(78f, 232f)
        lineTo(92f, 186f)
        lineTo(266f, 186f)
        lineTo(280f, 232f)
        close()
    }
    drawPath(foot, CaseteColors.Brown.copy(alpha = 0.35f))
    drawCircle(CaseteColors.Brown, 7f, Offset(118f, 212f))
    drawCircle(CaseteColors.Brown, 7f, Offset(240f, 212f))
}

/** Ventana con las dos bobinas de cinta: el área se conserva, así que el radio va con la raíz. */
private fun DrawScope.drawWindow(share: Float) {
    fun radius(amount: Float) =
        sqrt(SPOOL_EMPTY * SPOOL_EMPTY + (SPOOL_FULL * SPOOL_FULL - SPOOL_EMPTY * SPOOL_EMPTY) * amount)
    drawRoundRect(CaseteColors.Brown, Offset(70f, 80f), Size(218f, 64f), CornerRadius(32f))
    val window = Path().apply {
        addRoundRect(RoundRect(76f, 84f, 282f, 140f, CornerRadius(28f)))
    }
    clipPath(window) {
        drawCircle(SpoolColor, radius(1f - share), Offset(112f, 112f))
        drawCircle(SpoolColor, radius(share), Offset(246f, 112f))
    }
}
