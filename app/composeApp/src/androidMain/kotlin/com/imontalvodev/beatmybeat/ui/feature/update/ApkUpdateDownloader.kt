package com.imontalvodev.beatmybeat.ui.feature.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.download.UpdateDownloadProgressBus
import com.imontalvodev.beatmybeat.ui.network.GitHubReleaseInfo
import com.imontalvodev.beatmybeat.ui.storage.UpdatePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object ApkUpdateDownloader {

    private const val LOG_TAG = "ApkUpdateDownloader"
    private const val POLL_INTERVAL_MS = 400L

    private val pollScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var progressPollJob: Job? = null

    fun startDownload(context: Context, release: GitHubReleaseInfo) {
        val apkUrl = release.apkDownloadUrl
        if (!apkUrl.isNullOrBlank()) {
            enqueueApkDownload(context, apkUrl, release.version)
            return
        }
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(release.releasePageUrl)),
        )
    }

    private fun enqueueApkDownload(context: Context, apkUrl: String, version: String) {
        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

        // Descarga/APK de una versión anterior pendiente de instalar: fuera, para dejar sitio a la
        // nueva. DownloadManager.remove() borra tanto el registro como el archivo en disco.
        val previousId = UpdatePrefs.getPendingApkDownloadId(appContext)
        if (previousId >= 0L) {
            runCatching { downloadManager.remove(previousId) }
            Logger.d(LOG_TAG, "Descarga de actualización anterior (id=$previousId) eliminada")
        }
        ApkUpdateInstaller.clearCachedApk(appContext)

        val fileName = "BeatMyBeat-$version.apk"
        val request = DownloadManager.Request(Uri.parse(apkUrl)).apply {
            setTitle(appContext.getString(R.string.app_name))
            setDescription(appContext.getString(R.string.update_download_description, version))
            // VISIBLE (no VISIBLE_NOTIFY_COMPLETED): el aviso de "descarga completa, toca para
            // instalar" nativo del sistema abriría el APK sin pasar por la verificación de
            // packageName de ApkUpdateInstaller. La notificación de "listo para instalar" la
            // gestionamos nosotros mismos tras verificar.
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            setMimeType("application/vnd.android.package-archive")
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        val downloadId = downloadManager.enqueue(request)
        UpdatePrefs.setPendingApkDownloadId(appContext, downloadId)
        UpdatePrefs.setPendingApkVersion(appContext, version)
        UpdateDownloadProgressBus.setDownloading(0L, 0L)
        stopTracking()
        trackDownload(appContext, downloadId)
        Toast.makeText(
            context,
            context.getString(R.string.update_download_started),
            Toast.LENGTH_SHORT,
        ).show()
    }

    /**
     * Sigue la descarga hasta que termina: publica el progreso y, al acabar (bien o mal), entrega el
     * resultado a [ApkUpdateInstaller]. No depende de `ACTION_DOWNLOAD_COMPLETE`: ese aviso lo envía
     * otra app (el proveedor de descargas) y no llega a un receiver no exportado, así que la barra se
     * quedaba clavada hasta salir de la app y volver.
     *
     * Si ya hay un seguimiento activo no hace nada, de modo que nunca hay dos copias del APK a la vez.
     */
    @Synchronized
    fun trackDownload(context: Context, downloadId: Long) {
        if (progressPollJob?.isActive == true) return
        val appContext = context.applicationContext
        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        progressPollJob = pollScope.launch {
            while (isActive && publishProgress(downloadManager, downloadId)) {
                delay(POLL_INTERVAL_MS)
            }
            if (isActive) ApkUpdateInstaller.handleDownloadFinished(appContext, downloadId)
        }
    }

    /** Publica el progreso actual; devuelve `false` cuando la descarga ya no va a avanzar. */
    private fun publishProgress(downloadManager: DownloadManager, downloadId: Long): Boolean {
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = runCatching { downloadManager.query(query) }.getOrNull() ?: return false
        return cursor.use {
            if (!it.moveToFirst()) return@use false
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
            val finished = status == DownloadManager.STATUS_SUCCESSFUL ||
                status == DownloadManager.STATUS_FAILED ||
                (status == DownloadManager.STATUS_PAUSED && reason == DownloadManager.PAUSED_UNKNOWN)
            if (finished) return@use false
            val downloaded = it.getLong(
                it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
            )
            val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            UpdateDownloadProgressBus.setDownloading(downloaded, total.coerceAtLeast(0L))
            true
        }
    }

    private fun stopTracking() {
        progressPollJob?.cancel()
        progressPollJob = null
    }

    /** Cancela la descarga en curso (botón "Cancelar" del diálogo de progreso). */
    fun cancelDownload(context: Context) {
        val appContext = context.applicationContext
        val id = UpdatePrefs.getPendingApkDownloadId(appContext)
        if (id >= 0L) {
            val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            runCatching { downloadManager.remove(id) }
        }
        stopTracking()
        UpdatePrefs.clearPendingApkDownloadId(appContext)
        UpdatePrefs.clearPendingApkVersion(appContext)
        ApkUpdateInstaller.clearCachedApk(appContext)
        UpdateDownloadProgressBus.clear()
    }
}
