package com.imontalvodev.beatmybeat.ui.theme

import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState

/** Progreso global 0..1 de una descarga (lote o canción); null si es indeterminado. */
internal fun ActiveDownloadUiState.overallFraction(): Float? =
    if (isBatch) {
        val total = batchTotal ?: 0
        if (total > 0) {
            val done = (batchDone ?: 0) + batchFailed
            ((done + (fileFraction ?: 0f)) / total).coerceIn(0f, 1f)
        } else {
            null
        }
    } else {
        fileFraction
    }
