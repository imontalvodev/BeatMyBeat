package com.imontalvodev.beatmybeat.ui.feature.player

import android.graphics.Color as AndroidColor
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack
import com.imontalvodev.beatmybeat.ui.network.ArtworkCache
import com.imontalvodev.beatmybeat.ui.network.BitmapDecoding
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ArtworkThumbnail(
    track: DeviceTrack,
    sizeDp: Int,
    isPlaceholderOnly: Boolean = false,
) {
    val context = LocalContext.current
    var imageData by remember(track.uri) { mutableStateOf<Any?>(ArtworkCache.get(track.uri, LIST_ARTWORK_MAX_PX)) }

    LaunchedEffect(track.uri) {
        if (imageData != null) return@LaunchedEffect
        val bytes = withContext(Dispatchers.IO) {
            PlaybackArtworkHelper.resolveArtworkBytes(context, track.uri)
        }
        if (bytes == null || bytes.isEmpty()) {
            imageData = R.drawable.logo
            return@LaunchedEffect
        }
        val decoded = withContext(Dispatchers.IO) {
            BitmapDecoding.decodeSampled(bytes, LIST_ARTWORK_MAX_PX)
        }
        if (decoded != null) {
            ArtworkCache.put(track.uri, LIST_ARTWORK_MAX_PX, decoded)
            imageData = decoded
        } else {
            imageData = R.drawable.logo
        }
    }

    if (isPlaceholderOnly) {
        Box(modifier = Modifier.size(sizeDp.dp))
    } else {
        val fallback = R.drawable.logo
        Crossfade(
            targetState = imageData,
            animationSpec = tween(Motion.STANDARD),
            label = "row_artwork_cf",
        ) { data ->
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(data ?: fallback)
                    .crossfade(180)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .border(0.dp, Color.Transparent),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(fallback),
                error = painterResource(fallback),
            )
        }
    }
}

/**
 * Portada de playlist: mosaico 2x2 de las 4 primeras canciones, una sola carátula si hay menos
 * de 4, o un icono placeholder si está vacía. Sin esto todas las playlists se ven idénticas en
 * el selector — el mosaico es lo único que las distingue de un vistazo.
 */
@Composable
internal fun PlaylistCoverMosaic(tracks: List<DeviceTrack>, sizeDp: Int) {
    val half = sizeDp / 2
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(Radius.sm))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        when {
            tracks.isEmpty() -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size((sizeDp * 0.5f).dp),
                )
            }

            tracks.size < 4 -> {
                ArtworkThumbnail(track = tracks.first(), sizeDp = sizeDp)
            }

            else -> {
                Column {
                    Row {
                        ArtworkThumbnail(track = tracks[0], sizeDp = half)
                        ArtworkThumbnail(track = tracks[1], sizeDp = half)
                    }
                    Row {
                        ArtworkThumbnail(track = tracks[2], sizeDp = half)
                        ArtworkThumbnail(track = tracks[3], sizeDp = half)
                    }
                }
            }
        }
    }
}

internal fun androidArgbIntToComposeColor(argb: Int): Color =
    Color(
        red = AndroidColor.red(argb) / 255f,
        green = AndroidColor.green(argb) / 255f,
        blue = AndroidColor.blue(argb) / 255f,
        alpha = AndroidColor.alpha(argb) / 255f,
    )

/**
 * El título y el artista se dibujan sobre el gradiente (sin tarjeta). Si el color extraído de la
 * carátula es muy claro, el [MaterialTheme.colorScheme.onSurface] claro del tema queda ilegible.
 */
internal fun expandedPlayerOverlayGradientTop(artworkColor: Color, themeTop: Color): Color {
    val opaque = artworkColor.copy(alpha = 1f)
    val lum = 0.299f * opaque.red + 0.587f * opaque.green + 0.114f * opaque.blue
    val towardTheme = if (lum > 0.38f) 0.72f else 0.22f
    return lerp(opaque, themeTop, towardTheme).copy(alpha = 0.82f)
}

