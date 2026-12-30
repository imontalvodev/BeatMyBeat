package com.imontalvodev.beatmybeat.ui.feature.player

import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.AppText
import com.imontalvodev.beatmybeat.ui.theme.CharcaColors
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.Spacing

@Composable
private fun MenuIcon(imageVector: ImageVector, destructive: Boolean = false) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DestructiveMenuText(text: String) {
    Text(text = text, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun PlaylistOptionsMenu(
    playlistId: Long,
    hasCover: Boolean,
    onRequestRename: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit,
    onRequestChangeCover: (Long) -> Unit,
    onRequestRemoveCover: (Long) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuExpanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.player_playlist_options_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            shape = RoundedCornerShape(Radius.sm),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.player_edit_playlist_menu)) },
                leadingIcon = { MenuIcon(Icons.Outlined.Edit) },
                onClick = {
                    menuExpanded = false
                    onRequestRename(playlistId)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.player_playlist_change_photo)) },
                leadingIcon = { MenuIcon(Icons.Outlined.Image) },
                onClick = {
                    menuExpanded = false
                    onRequestChangeCover(playlistId)
                },
            )
            if (hasCover) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_playlist_remove_photo)) },
                    leadingIcon = { MenuIcon(Icons.Outlined.HideImage) },
                    onClick = {
                        menuExpanded = false
                        onRequestRemoveCover(playlistId)
                    },
                )
            }
            DropdownMenuItem(
                text = { DestructiveMenuText(stringResource(R.string.player_delete_playlist_menu)) },
                leadingIcon = { MenuIcon(Icons.Outlined.Delete, destructive = true) },
                onClick = {
                    menuExpanded = false
                    onRequestDelete(playlistId)
                },
            )
        }
    }
}

@Composable
private fun PlaylistCover(size: Dp, coverPath: String? = null) {
    val photo = remember(coverPath) { PlaylistCovers.file(coverPath) }
    if (photo != null) {
        AsyncImage(
            model = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(Radius.sm)),
        )
        return
    }
    val scheme = MaterialTheme.colorScheme
    val amber = CharcaColors.amber
    // Portada «Charca»: degradado del tema con anillos de charca en la esquina y el icono encima.
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.sm))
            .background(
                Brush.linearGradient(
                    listOf(scheme.tertiary.copy(alpha = 0.55f), scheme.primary.copy(alpha = 0.85f), amber.copy(alpha = 0.9f)),
                ),
            )
            .drawBehind {
                val stroke = Stroke(width = (size.toPx() * 0.035f).coerceAtLeast(1.5f))
                val ringColor = Color.White
                for ((i, f) in listOf(0.95f, 0.65f, 0.38f).withIndex()) {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.34f - i * 0.07f),
                        radius = this.size.minDimension * f / 2f,
                        center = Offset(this.size.width * 0.12f, this.size.height * 0.95f),
                        style = stroke,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
            contentDescription = null,
            tint = scheme.onPrimary,
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

@Composable
internal fun PlaylistDetailHeader(
    playlistName: String,
    trackCount: Int,
    playlistId: Long,
    coverPath: String?,
    onBack: () -> Unit,
    onRequestRename: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit,
    onRequestChangeCover: (Long) -> Unit,
    onRequestRemoveCover: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.common_cancel),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.width(Spacing.md))
        // Tocar la portada abre el selector de foto.
        Box(modifier = Modifier.clip(RoundedCornerShape(Radius.sm)).clickable { onRequestChangeCover(playlistId) }) {
            PlaylistCover(size = 56.dp, coverPath = coverPath)
        }
        Spacer(modifier = Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlistName,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 28.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.library_track_count, trackCount, trackCount),
                style = AppText.trackArtist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PlaylistOptionsMenu(
            playlistId = playlistId,
            hasCover = coverPath != null,
            onRequestRename = onRequestRename,
            onRequestDelete = onRequestDelete,
            onRequestChangeCover = onRequestChangeCover,
            onRequestRemoveCover = onRequestRemoveCover,
        )
    }
}

/**
 * Índice de la primera pista de cada inicial, para el rail A–Z (U3, tomado de Rhythm).
 *
 * Todo lo que no empiece por letra (números, símbolos) cae en `'#'`. Se conserva el orden de
 * aparición: la lista ya viene ordenada, así que el mapa sale ordenado sin volver a ordenar nada.
 *
 * Función pura para poder testearla — el rail en sí es Compose y aquí no hay Robolectric.
 */
internal fun buildAlphabetIndex(titles: List<String>): Map<Char, Int> {
    val index = LinkedHashMap<Char, Int>()
    titles.forEachIndexed { position, title ->
        val first = title.trim().firstOrNull() ?: return@forEachIndexed
        val key = if (first.isLetter()) first.uppercaseChar() else '#'
        if (!index.containsKey(key)) index[key] = position
    }
    return index
}
