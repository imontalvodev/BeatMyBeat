package com.imontalvodev.beatmybeat.ui.feature.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
