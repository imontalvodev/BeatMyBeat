package com.imontalvodev.beatmybeat.ui.design

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
import com.imontalvodev.beatmybeat.ui.network.ArtworkCache
import com.imontalvodev.beatmybeat.ui.network.BitmapDecoding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Carátula de una canción decodificada a [maxPx] (usar el tamaño real en pantalla), o null mientras
 * carga o si no tiene. Para las rejillas y portadas grandes de los diseños.
 */
@Composable
internal fun rememberTrackArtwork(trackUri: String, maxPx: Int): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(trackUri, maxPx) {
        mutableStateOf(ArtworkCache.get(trackUri, maxPx)?.takeUnless { it.isRecycled })
    }
    LaunchedEffect(trackUri, maxPx) {
        if (bitmap != null || trackUri.isBlank()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            PlaybackArtworkHelper.resolveArtworkBytes(context, trackUri)
                ?.takeIf { it.isNotEmpty() }
                ?.let { BitmapDecoding.decodeSampled(it, maxPx) }
        }
        if (loaded != null) ArtworkCache.put(trackUri, maxPx, loaded)
        bitmap = loaded
    }
    return bitmap
}
