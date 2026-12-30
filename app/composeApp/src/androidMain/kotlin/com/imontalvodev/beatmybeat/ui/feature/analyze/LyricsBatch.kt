package com.imontalvodev.beatmybeat.ui.feature.analyze

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveLyricsBatchUiState
import com.imontalvodev.beatmybeat.download.LyricsLibraryStats
import com.imontalvodev.beatmybeat.download.LyricsLibraryStatsCalculator
import com.imontalvodev.beatmybeat.download.LyricsProgressBus
import com.imontalvodev.beatmybeat.service.LyricsBatchService
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lote de letras de la biblioteca: se ofrece en Descargar y, según el diseño, en Ajustes. */
@Immutable
internal data class LyricsBatchState(
    /** Lote en marcha, o null. */
    val activeBatch: ActiveLyricsBatchUiState?,
    val librarySyncing: Boolean,
    val statsLoading: Boolean,
    val stats: LyricsLibraryStats?,
    val hasTracks: Boolean,
) {
    val inProgress: Boolean get() = activeBatch != null

    val canStart: Boolean
        get() = !inProgress && !librarySyncing && !statsLoading && (stats?.eligibleTracks ?: 0) > 0
}

internal class LyricsBatchController(
    val state: LyricsBatchState,
    val start: () -> Unit,
    val cancel: () -> Unit,
)

/** Mientras [active] sea true escanea la biblioteca y cuenta las letras que faltan. */
@Composable
internal fun rememberLyricsBatch(
    active: Boolean,
    playerViewModel: PlayerViewModel,
): LyricsBatchController {
    val context = LocalContext.current
    val resources = LocalResources.current
    val activeBatch by LyricsProgressBus.state.collectAsState()
    val deviceTracks by playerViewModel.tracks.collectAsState()
    val librarySyncing by playerViewModel.librarySyncing.collectAsState()
    var stats by remember { mutableStateOf<LyricsLibraryStats?>(null) }
    var statsLoading by remember { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (active) {
            playerViewModel.syncLibrary(auto = true)
        }
    }

    LaunchedEffect(active, deviceTracks, librarySyncing, activeBatch) {
        if (!active || librarySyncing || activeBatch != null) return@LaunchedEffect
        statsLoading = true
        stats = withContext(Dispatchers.IO) {
            LyricsLibraryStatsCalculator.compute(context.applicationContext, deviceTracks)
        }
        statsLoading = false
    }

    return LyricsBatchController(
        state = LyricsBatchState(
            activeBatch = activeBatch,
            librarySyncing = librarySyncing,
            statsLoading = statsLoading,
            stats = stats,
            hasTracks = deviceTracks.isNotEmpty(),
        ),
        start = {
            LyricsBatchService.enqueueBatch(context)
            Toast.makeText(
                context.applicationContext,
                resources.getString(R.string.lyrics_batch_started_background),
                Toast.LENGTH_SHORT,
            ).show()
        },
        cancel = { LyricsBatchService.cancelBatch(context) },
    )
}
