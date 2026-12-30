package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.AppDesign
import com.imontalvodev.beatmybeat.ui.design.album.AlbumColors
import com.imontalvodev.beatmybeat.ui.design.casete.CaseteColors

private const val PREVIEW_WIDTH = 156f
private const val PREVIEW_HEIGHT = 236f

/** Los tres diseños con una miniatura dibujada con sus colores fijos. */
@Composable
internal fun PortadaSetDesigns(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        // Con pantallas estrechas o letra grande, los nombres no caben en tres columnas.
        if ((maxWidth - 20.dp) / 3 >= 90.dp * fontScale) {
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppDesign.entries.forEach { design ->
                    val isSelected = design == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .selectable(isSelected, role = Role.RadioButton) { onSelect(design) },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PortadaSetPreview(design, isSelected, Modifier.fillMaxWidth())
                        PortadaSetDesignText(design, isSelected)
                    }
                }
            }
        } else {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppDesign.entries.forEach { design ->
                    val isSelected = design == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(isSelected, role = Role.RadioButton) { onSelect(design) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PortadaSetPreview(design, isSelected, Modifier.width(72.dp))
                        Column(Modifier.weight(1f)) { PortadaSetDesignText(design, isSelected) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortadaSetPreview(design: AppDesign, selected: Boolean, modifier: Modifier) {
    Canvas(
        modifier = modifier
            .aspectRatio(PREVIEW_WIDTH / PREVIEW_HEIGHT)
            .border(
                4.dp,
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                },
            )
            .padding(4.dp)
            .clipToBounds(),
    ) {
        scale(size.width / PREVIEW_WIDTH, size.height / PREVIEW_HEIGHT, pivot = Offset.Zero) {
            when (design) {
                AppDesign.Portada -> drawPortada()
                AppDesign.Casete -> drawCasete()
                AppDesign.Album -> drawAlbum()
            }
        }
    }
}

@Composable
private fun PortadaSetDesignText(design: AppDesign, selected: Boolean) {
    val (name, description) = when (design) {
        AppDesign.Portada -> R.string.design_name_portada to R.string.portada_des_design_portada_desc
        AppDesign.Casete -> R.string.design_name_casete to R.string.portada_des_design_casete_desc
        AppDesign.Album -> R.string.design_name_album to R.string.portada_des_design_album_desc
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(name),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (selected) {
            Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
    Text(
        stringResource(description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun DrawScope.box(color: Color, x: Int, y: Int, width: Int, height: Int, radius: Int = 0) {
    drawRoundRect(
        color,
        topLeft = Offset(x.toFloat(), y.toFloat()),
        size = Size(width.toFloat(), height.toFloat()),
        cornerRadius = CornerRadius(radius.toFloat()),
    )
}

private fun DrawScope.dot(color: Color, x: Int, y: Int, radius: Int) {
    drawCircle(color, radius.toFloat(), Offset(x.toFloat(), y.toFloat()))
}

private fun DrawScope.drawPortada() {
    box(Color(0xFFE8705F), 0, 0, 156, 236)
    box(Color(0xFF8A3B63), 0, 0, 156, 50)
    dot(Color(0xFFFFE7C4), 100, 86, 30)
    val wave = Path().apply {
        moveTo(0f, 112f)
        quadraticTo(40f, 90f, 80f, 108f)
        quadraticTo(120f, 126f, 156f, 100f)
        lineTo(156f, 236f)
        lineTo(0f, 236f)
        close()
    }
    drawPath(wave, PortadaColors.Background)
    box(PortadaColors.Text, 14, 146, 84, 12, 2)
    box(PortadaColors.Muted, 14, 164, 50, 7, 2)
    box(PortadaColors.Accent, 14, 184, 128, 3)
    dot(PortadaColors.Text, 78, 211, 14)
}

private fun DrawScope.drawCasete() {
    box(CaseteColors.Brown, 0, 0, 156, 236)
    box(CaseteColors.Yellow, 0, 0, 156, 34)
    box(CaseteColors.TapeTeal, 10, 44, 136, 86, 7)
    box(CaseteColors.Paper, 20, 52, 116, 56, 3)
    box(CaseteColors.Yellow, 20, 74, 116, 24)
    box(CaseteColors.Brown, 38, 76, 80, 22, 11)
    dot(CaseteColors.Paper, 54, 87, 8)
    dot(CaseteColors.Paper, 102, 87, 8)
    box(CaseteColors.Brown, 28, 61, 52, 4)
    box(CaseteColors.YellowLight, 12, 146, 132, 4)
    listOf(10, 45, 80, 115).forEach { x ->
        box(if (x == 45) CaseteColors.Red else CaseteColors.Cream, x, 170, 32, 46, 4)
    }
}

private fun DrawScope.drawAlbum() {
    box(AlbumColors.White, 0, 0, 156, 236)
    box(AlbumColors.Ink, 12, 18, 70, 12, 2)
    box(Color(0xFFF4C04E), 12, 42, 56, 74, 3)
    box(Color(0xFF8ED0DD), 74, 42, 56, 74, 3)
    box(AlbumColors.Red, 136, 42, 20, 74, 3)
    dot(Color(0xFFA9683F), 40, 82, 18)
    dot(AlbumColors.White, 102, 76, 14)
    listOf(130, 156, 182).forEach { y ->
        box(AlbumColors.Track, 12, y, 20, 20, 2)
        box(AlbumColors.Ink, 40, y + 4, 74, 5, 2)
        box(AlbumColors.Muted, 40, y + 13, 46, 4, 2)
    }
    box(AlbumColors.Divider, 0, 210, 156, 2)
    dot(AlbumColors.Red, 30, 224, 6)
    dot(AlbumColors.Muted, 78, 224, 6)
    dot(AlbumColors.Muted, 126, 224, 6)
}
