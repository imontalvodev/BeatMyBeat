package com.imontalvodev.beatmybeat.service

import android.annotation.SuppressLint
import com.imontalvodev.beatmybeat.shared.download.DownloadFormat
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.DownloadProgressBus
import com.imontalvodev.beatmybeat.notifications.BeatMyBeatNotification
import com.imontalvodev.beatmybeat.ui.network.AudioDownloader
import com.imontalvodev.beatmybeat.ui.network.fetchYouTubeSongMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Descargas en segundo plano (canción o playlist). Sobrevive a cambios de pantalla
 * porque el trabajo vive en este servicio, no en el [rememberCoroutineScope] de Compose.
 *
 * Las peticiones se atienden de una en una y por orden: pedir otra canción mientras hay una
 * descarga en marcha la pone en cola en vez de cancelar la actual.
 */
class SongDownloadService : Service() {
    private sealed interface Request {
        val format: DownloadFormat

        data class Song(
            val title: String,
            val artist: String,
            val album: String,
            val videoId: String,
            val thumbnailUrl: String,
            override val format: DownloadFormat,
        ) : Request

        data class Playlist(
            val name: String,
            val tracks: List<QueuedTrack>,
            override val format: DownloadFormat,
        ) : Request
    }

    /** Cola y [downloadJob] se tocan solo desde el hilo principal; la red y el disco van a IO. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pending = ArrayDeque<Request>()
    private var downloadJob: Job? = null
    private var cleanup: Job? = null
    private var lastStartId = 0
    private var lastProgressNotifyElapsed = 0L

    override fun onCreate() {
        super.onCreate()
        val appContext = applicationContext
        // La primera descarga espera a que esto termine antes de crear su carpeta.
        cleanup = scope.launch(Dispatchers.IO) { AudioDownloader.clearStaleWork(appContext) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        when (intent?.action) {
            ACTION_CANCEL -> cancelAll()
            ACTION_DOWNLOAD_SINGLE -> enqueue(songRequest(intent))
            ACTION_DOWNLOAD_PLAYLIST -> enqueue(playlistRequest(intent))
            else -> if (downloadJob == null) stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun songRequest(intent: Intent) = Request.Song(
        title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
        artist = intent.getStringExtra(EXTRA_ARTIST).orEmpty(),
        album = intent.getStringExtra(EXTRA_ALBUM).orEmpty(),
        videoId = intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty(),
        thumbnailUrl = intent.getStringExtra(EXTRA_THUMBNAIL_URL).orEmpty(),
        format = DownloadFormat.fromId(intent.getStringExtra(EXTRA_FORMAT)),
    )

    private fun playlistRequest(intent: Intent) = Request.Playlist(
        name = intent.getStringExtra(EXTRA_PLAYLIST_NAME).orEmpty().trim(),
        tracks = parseQueuedTracks(intent.getStringExtra(EXTRA_TRACKS_JSON)),
        format = DownloadFormat.fromId(intent.getStringExtra(EXTRA_FORMAT)),
    )

    private fun enqueue(request: Request) {
        // Cada startForegroundService exige su startForeground, aunque ya haya otra en marcha.
        startDownloadForeground(headline(request))
        pending.addLast(request)
        DownloadProgressBus.setQueued(pending.size)
        if (downloadJob == null) startNext()
    }

    private fun headline(request: Request) = when (request) {
        is Request.Song -> request.title.ifBlank { getString(R.string.download_song_title) }
        is Request.Playlist -> getString(R.string.download_progress_playlist_headline)
    }

    private fun startNext() {
        val request = pending.removeFirstOrNull()
        DownloadProgressBus.setQueued(pending.size)
        if (request == null) {
            // DETACH: la notificación de «completada» o «fallida» se queda a la vista.
            runCatching { stopForeground(STOP_FOREGROUND_DETACH) }
            // Con el id: si ya hay otra petición de camino, el servicio sigue vivo para atenderla.
            stopSelf(lastStartId)
            return
        }
        downloadJob = scope.launch {
            val message = withContext(Dispatchers.IO) {
                cleanup?.join()
                when (request) {
                    is Request.Song -> downloadSong(request)
                    is Request.Playlist -> downloadPlaylist(request)
                }
            }
            // Si se canceló, withContext ya ha lanzado y esto no se ejecuta.
            DownloadProgressBus.clear()
            showToast(message)
            downloadJob = null
            startNext()
        }
    }

    private suspend fun downloadSong(request: Request.Song): String {
        val job = currentCoroutineContext()[Job]
        DownloadProgressBus.setSingle(
            title = request.title,
            artist = request.artist,
            phase = getString(R.string.download_processing),
            fileFraction = null,
            videoId = request.videoId,
        )
        val result = AudioDownloader.downloadAutoToAppMusic(
            context = this,
            title = request.title,
            artist = request.artist,
            album = request.album,
            format = request.format,
            videoId = request.videoId,
            thumbnailUrl = request.thumbnailUrl,
            onProgress = { update ->
                if (job?.isActive != false) {
                    reportSingleProgress(request, update.phase, update.fileFraction)
                }
            },
        )
        return if (result.success) {
            getString(R.string.download_song_success, request.format.label, result.fileName ?: request.title)
        } else {
            result.error?.let { AudioDownloader.errorMessage(this, it, request.format) }
                ?: getString(R.string.download_song_failed)
        }
    }

    private suspend fun downloadPlaylist(request: Request.Playlist): String {
        val job = currentCoroutineContext()[Job]
        val total = request.tracks.size
        var downloaded = 0
        var failed = 0
        val downloadedFileNames = mutableListOf<String>()

        fun report(title: String, phase: String, fraction: Float?, videoId: String = "") {
            if (job?.isActive == false) return
            DownloadProgressBus.setBatch(
                done = downloaded,
                total = total,
                failed = failed,
                currentTitle = title,
                phase = phase,
                fileFraction = fraction,
                videoId = videoId,
            )
            updatePlaylistNotification(downloaded + failed, total, title)
        }

        report("", getString(R.string.download_playlist_preparing), null)
        for (queued in request.tracks) {
            currentCoroutineContext().ensureActive()
            val track = if (queued.title.isNotBlank()) {
                queued
            } else {
                queued.withMetadataFrom(fetchYouTubeSongMetadata(queued.videoId))
            }
            report(track.title, getString(R.string.download_playlist_starting_track), null, track.videoId)
            val result = AudioDownloader.downloadAutoToAppMusic(
                context = this,
                title = track.title,
                artist = track.artist,
                album = track.album,
                format = request.format,
                videoId = track.videoId,
                thumbnailUrl = track.thumbnailUrl,
                onProgress = { update -> report(track.title, update.phase, update.fileFraction, track.videoId) },
            )
            if (result.success) {
                downloaded++
                result.fileName?.let { downloadedFileNames.add(it) }
            } else {
                failed++
            }
            report(track.title, getString(R.string.download_playlist_track_done), null, track.videoId)
        }

        if (request.name.isNotBlank() && downloadedFileNames.isNotEmpty()) {
            createAutoPlaylist(request.name, downloadedFileNames)
        }
        return when {
            downloaded <= 0 -> getString(R.string.download_playlist_none)
            failed > 0 -> getString(R.string.download_playlist_partial, downloaded, total, failed)
            else -> getString(R.string.download_playlist_complete, downloaded)
        }
    }

    private fun createAutoPlaylist(name: String, fileNames: List<String>) {
        val resolver = contentResolver
        val collection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            android.provider.MediaStore.Audio.Media.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY,
            )
        } else {
            // "external_primary" no existe antes de Android 10.
            android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val trackIds = mutableListOf<Long>()
        for (fileName in fileNames) {
            val cursor = resolver.query(
                collection,
                arrayOf(android.provider.MediaStore.Audio.Media._ID),
                "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                arrayOf(fileName),
                null,
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    trackIds.add(it.getLong(0))
                }
            }
        }
        if (trackIds.isEmpty()) return

        val prefs = getSharedPreferences("beatmybeat_player_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("playlists_json", null).orEmpty()
        val root = if (raw.isNotBlank()) {
            runCatching { org.json.JSONObject(raw) }.getOrElse { org.json.JSONObject() }
        } else {
            org.json.JSONObject()
        }
        val arr = root.optJSONArray("playlists") ?: org.json.JSONArray()

        val normalized = name.lowercase()
        var existingIdx = -1
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("name", "").lowercase() == normalized) {
                existingIdx = i
                break
            }
        }

        if (existingIdx >= 0) {
            val existing = arr.getJSONObject(existingIdx)
            val songIdsArr = existing.optJSONArray("songIds") ?: org.json.JSONArray()
            val existingIds = mutableSetOf<Long>()
            for (j in 0 until songIdsArr.length()) existingIds.add(songIdsArr.optLong(j))
            for (id in trackIds) {
                if (id !in existingIds) songIdsArr.put(id)
            }
            existing.put("songIds", songIdsArr)
        } else {
            val newPlaylist = org.json.JSONObject().apply {
                put("id", System.currentTimeMillis())
                put("name", name)
                put("songIds", org.json.JSONArray().apply { trackIds.forEach { put(it) } })
            }
            arr.put(newPlaylist)
        }
        root.put("playlists", arr)
        prefs.edit().putString("playlists_json", root.toString()).apply()
    }

    /** Cancela la descarga en marcha y vacía la cola. */
    private fun cancelAll() {
        stopDownloads()
        showToast(getString(R.string.download_cancelled))
    }

    private fun stopDownloads() {
        pending.clear()
        DownloadProgressBus.setQueued(0)
        downloadJob?.cancel()
        downloadJob = null
        DownloadProgressBus.clear()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf(lastStartId)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    /** Android 15+: límite diario de los servicios dataSync. Si no se para, el sistema cierra la app. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopDownloads()
        BeatMyBeatNotification.showDownloadFailed(
            this,
            getString(R.string.download_failed_title),
            getString(R.string.download_time_limit),
        )
    }

    @SuppressLint("MissingPermission") // notify() va tras canPostNotifications() y dentro de runCatching; lint no lo ve a través del helper.
    private fun reportSingleProgress(request: Request.Song, phase: String, fraction: Float?) {
        val title = request.title
        val artist = request.artist
        DownloadProgressBus.setSingle(title, artist, phase, fraction, request.videoId)
        if (!shouldPostProgressNotification()) return
        if (BeatMyBeatNotification.canPostNotifications(this)) {
            runCatching {
                NotificationManagerCompat.from(this).notify(
                    BeatMyBeatNotification.DOWNLOAD_NOTIFICATION_ID,
                    BeatMyBeatNotification.buildDownloadInProgressNotification(
                        context = this,
                        title = title.ifBlank { getString(R.string.download_song_title) },
                        subtitle = phase,
                    ),
                )
            }
        }
    }

    private fun shouldPostProgressNotification(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastProgressNotifyElapsed < NOTIFY_THROTTLE_MS) return false
        lastProgressNotifyElapsed = now
        return true
    }

    @SuppressLint("MissingPermission") // notify() va tras canPostNotifications() y dentro de runCatching; lint no lo ve a través del helper.
    private fun updatePlaylistNotification(processed: Int, total: Int, currentTitle: String) {
        if (!shouldPostProgressNotification()) return
        if (!BeatMyBeatNotification.canPostNotifications(this)) return
        runCatching {
            NotificationManagerCompat.from(this).notify(
                BeatMyBeatNotification.DOWNLOAD_NOTIFICATION_ID,
                BeatMyBeatNotification.buildDownloadInProgressNotification(
                    context = this,
                    title = getString(R.string.download_progress_playlist_headline),
                    subtitle = "$processed/$total · ${currentTitle.take(40)}",
                ),
            )
        }
    }

    private fun startDownloadForeground(title: String) {
        lastProgressNotifyElapsed = 0L
        // Obligatorio aunque no haya permiso de notificaciones: tras startForegroundService,
        // Android cierra la app si no se llama a startForeground.
        runCatching {
            startForeground(
                BeatMyBeatNotification.DOWNLOAD_NOTIFICATION_ID,
                BeatMyBeatNotification.buildDownloadInProgressNotification(
                    context = this,
                    title = title,
                    subtitle = getString(R.string.download_processing),
                ),
            )
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_DOWNLOAD_SINGLE =
            "com.imontalvodev.beatmybeat.action.DOWNLOAD_SINGLE"
        private const val ACTION_DOWNLOAD_PLAYLIST =
            "com.imontalvodev.beatmybeat.action.DOWNLOAD_PLAYLIST"
        private const val ACTION_CANCEL = "com.imontalvodev.beatmybeat.action.CANCEL_DOWNLOAD"
        private const val NOTIFY_THROTTLE_MS = 500L
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_ARTIST = "extra_artist"
        private const val EXTRA_ALBUM = "extra_album"
        private const val EXTRA_VIDEO_ID = "extra_video_id"
        private const val EXTRA_THUMBNAIL_URL = "extra_thumbnail_url"
        private const val EXTRA_FORMAT = "extra_format"
        private const val EXTRA_TRACKS_JSON = "extra_tracks_json"
        private const val EXTRA_PLAYLIST_NAME = "extra_playlist_name"

        fun enqueueDownload(
            context: Context,
            title: String,
            artist: String,
            album: String = "",
            videoId: String = "",
            thumbnailUrl: String = "",
            format: DownloadFormat = DownloadFormat.MP3,
        ) {
            val intent = Intent(context, SongDownloadService::class.java).apply {
                action = ACTION_DOWNLOAD_SINGLE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ARTIST, artist)
                putExtra(EXTRA_ALBUM, album)
                putExtra(EXTRA_VIDEO_ID, videoId)
                putExtra(EXTRA_THUMBNAIL_URL, thumbnailUrl)
                putExtra(EXTRA_FORMAT, format.id)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun enqueuePlaylistDownload(
            context: Context,
            tracks: List<QueuedTrack>,
            format: DownloadFormat = DownloadFormat.MP3,
            playlistName: String = "",
        ) {
            val arr = JSONArray()
            tracks.filter { it.videoId.isNotBlank() }.forEach { t ->
                arr.put(
                    JSONObject()
                        .put("videoId", t.videoId)
                        .put("title", t.title)
                        .put("artist", t.artist)
                        .put("album", t.album)
                        .put("thumbnailUrl", t.thumbnailUrl),
                )
            }
            if (arr.length() == 0) return
            val intent = Intent(context, SongDownloadService::class.java).apply {
                action = ACTION_DOWNLOAD_PLAYLIST
                putExtra(EXTRA_TRACKS_JSON, arr.toString())
                putExtra(EXTRA_FORMAT, format.id)
                if (playlistName.isNotBlank()) putExtra(EXTRA_PLAYLIST_NAME, playlistName)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun cancelDownload(context: Context) {
            DownloadProgressBus.clear()
            val intent = Intent(context, SongDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }

        private fun parseQueuedTracks(json: String?): List<QueuedTrack> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("videoId").trim()
                        if (id.isBlank()) continue
                        add(
                            QueuedTrack(
                                videoId = id,
                                title = o.optString("title"),
                                artist = o.optString("artist"),
                                album = o.optString("album"),
                                thumbnailUrl = o.optString("thumbnailUrl"),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

/** Pista de una playlist ya resuelta en la UI: evita volver a pedir metadatos por cada canción. */
data class QueuedTrack(
    val videoId: String,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val thumbnailUrl: String = "",
) {
    fun withMetadataFrom(meta: com.imontalvodev.beatmybeat.ui.network.YouTubeSongMetadata) = copy(
        title = meta.title,
        artist = artist.ifBlank { meta.artist },
        thumbnailUrl = thumbnailUrl.ifBlank { meta.thumbnailUrl },
    )
}
