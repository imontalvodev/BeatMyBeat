package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.imontalvodev.beatmybeat.ui.design.rememberTrackArtwork


/** Color de cinta estable: depende del identificador, no de la posición en la lista. */
internal fun tapeColor(id: Long): Color {
    val tapes = listOf(
        CaseteColors.TapeTeal,
        CaseteColors.Red,
        CaseteColors.TapeBlue,
        CaseteColors.TapeOrange,
        CaseteColors.TapePurple,
        CaseteColors.TapePink,
        CaseteColors.TapeSky,
        CaseteColors.TapeGreen,
    )
    return tapes[id.mod(tapes.size)]
}

/** Letra «a mano»: solo para lo que alguien escribiría en una etiqueta. */
internal val HandTitle = TextStyle(
    fontFamily = ShantellSans,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 20.sp,
    color = CaseteColors.Brown,
)

internal val LabelSmallText = TextStyle(
    fontFamily = BarlowSemiCondensed,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 17.sp,
    color = CaseteColors.Muted,
)

/** Cubo de bobina con seis radios; la pieza que se repite en cintas y huecos sin carátula. */
internal fun DrawScope.drawReel(center: Offset, radius: Float, angle: Float = 0f, face: Color = CaseteColors.Paper) {
    drawCircle(face, radius, center)
    drawCircle(CaseteColors.Brown, radius * 0.57f, center)
    repeat(6) { spoke ->
        rotate(angle + spoke * 60f, center) {
            drawLine(
                face,
                Offset(center.x, center.y - radius * 0.66f),
                Offset(center.x, center.y - radius * 0.33f),
                strokeWidth = radius * 0.24f,
            )
        }
    }
}

/** Hueco de una canción sin carátula: una bobina sobre el color de su cinta. */
@Composable
internal fun ReelPlaceholder(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.background(color)) {
        drawRect(CaseteColors.Black.copy(alpha = 0.35f))
        val unit = size.minDimension
        repeat(3) { i ->
            drawRect(
                CaseteColors.Cream.copy(alpha = 0.35f),
                topLeft = Offset(0f, size.height * 0.72f + i * unit * 0.08f),
                size = androidx.compose.ui.geometry.Size(size.width, unit * 0.03f),
            )
        }
        drawReel(Offset(size.width / 2f, size.height * 0.42f), unit * 0.3f, face = CaseteColors.Cream)
    }
}

/** Carátula real de la canción, decodificada al tamaño en que se pinta. */
@Composable
internal fun TapeCover(trackUri: String, trackId: Long, size: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    TapeCoverFill(trackUri, trackId, px, modifier.size(size).clip(RoundedCornerShape(2.dp)))
}

@Composable
internal fun TapeCoverFill(trackUri: String, trackId: Long, maxPx: Int, modifier: Modifier) {
    val art = rememberTrackArtwork(trackUri, maxPx)
    if (art != null) {
        Image(art.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        ReelPlaceholder(tapeColor(trackId), modifier)
    }
}

/** Miniatura de un resultado de YouTube. */
@Composable
internal fun UrlCover(url: String, seed: Long, size: Dp) {
    val modifier = Modifier.size(size).clip(RoundedCornerShape(2.dp))
    Box(modifier) {
        ReelPlaceholder(tapeColor(seed), Modifier.fillMaxSize())
        if (url.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun Modifier.tapeBody(color: Color, lifted: Boolean = false): Modifier = drawBehind {
    val radius = CornerRadius(5.dp.toPx())
    drawRoundRect(
        CaseteColors.Brown.copy(alpha = 0.45f),
        topLeft = Offset(0f, (if (lifted) 8 else 3).dp.toPx()),
        size = size,
        cornerRadius = radius,
    )
    drawRoundRect(color, size = size, cornerRadius = radius)
}

/**
 * Canto de una cinta: color, carátula, etiqueta de papel y lo que vaya a la derecha.
 * [modifier] recibe los gestos y la semántica de la fila.
 */
@Composable
internal fun TapeRow(
    color: Color,
    cover: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    lifted: Boolean = false,
    label: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .tapeBody(color, lifted)
            .heightIn(min = 52.dp)
            .padding(start = if (leading == null) 12.dp else 0.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading?.invoke()
        cover()
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(CaseteColors.Paper)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            label()
        }
        trailing?.invoke()
    }
}

/** Contenido habitual de una etiqueta: título a mano, debajo el artista y un extra a la derecha. */
@Composable
internal fun TapeLabel(title: String, artist: String, extra: (@Composable RowScope.() -> Unit)? = null) {
    // Con letra grande o pantalla estrecha una línea corta casi todo: se reparte en dos.
    val tight = LocalDensity.current.fontScale >= 1.3f || LocalConfiguration.current.screenWidthDp < 360
    Column {
        Text(title, style = HandTitle, maxLines = if (tight) 2 else 1, overflow = TextOverflow.Ellipsis)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                artist,
                style = LabelSmallText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            extra?.let { Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = it) }
        }
    }
}

/** Botón redondo de solo icono, de 48dp. */
@Composable
internal fun CaseteIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CaseteColors.Brown,
    background: Color = Color.Transparent,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Título de pantalla (42sp de las láminas). */
@Composable
internal fun ScreenTitle(text: String, modifier: Modifier = Modifier, color: Color = CaseteColors.Brown) {
    Text(
        text,
        style = CaseteTypography.displaySmall,
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}
