@file:AndroidOptIn(markerClass = [UnstableApi::class])

package com.imontalvodev.beatmybeat.service

import android.app.Notification
import android.app.SearchManager
import android.app.PendingIntent
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.imontalvodev.beatmybeat.MainActivity
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.notifications.BeatMyBeatNotification
import com.imontalvodev.beatmybeat.shared.playback.SleepTimer
import com.imontalvodev.beatmybeat.ui.network.BitmapDecoding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import androidx.annotation.OptIn as AndroidOptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import androidx.media3.session.CommandButton
import com.google.common.collect.ImmutableList
import com.imontalvodev.beatmybeat.playback.AutoArtworkProvider
import com.imontalvodev.beatmybeat.playback.AutoLibraryCallback
import com.imontalvodev.beatmybeat.playback.AutoLibraryRepository
import com.imontalvodev.beatmybeat.ui.data.DeviceTrack

/**
 * Servicio de reproducción basado en Media3 ExoPlayer.
 *
 * Expone un [Binder] para que la UI del reproductor acceda al [ExoPlayer] directamente.
 * Esto garantiza que player.seekTo(ms) sea una llamada síncrona al reproductor,
 * sin pasar por el sistema de intents (que era la causa del bug de seek).
 *
 * Es además un [MediaLibraryService] para Android Auto: expone una [MediaLibrarySession] con el
 * árbol de navegación (ver [AutoLibraryCallback]). La notificación y el primer plano siguen siendo
 * los propios de la app: [onUpdateNotification] evita que Media3 publique una segunda notificación.
 */
@AndroidOptIn(markerClass = [UnstableApi::class])
class PlaybackService : MediaLibraryService() {

    inner class LocalBinder : Binder() {
        val service: PlaybackService get() = this@PlaybackService
    }

    data class PlaybackState(
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val currentTitle: String = "",
        val currentArtist: String = "",
        val currentMediaId: String = "",
        /** Sube con cada cambio de elemento: con la misma canción dos veces seguidas el id no cambia. */
        val transitions: Int = 0,
    )

    /** Evento consumible: [id] único por ocurrencia para que la UI no repita el mismo toast al recomponer. */
    data class PlaybackErrorEvent(
        val id: Long,
        val message: String,
    )

    private val binder = LocalBinder()
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var mediaSession: MediaLibrarySession
    /** Hilo de fondo para el escaneo de biblioteca de Android Auto (los callbacks llegan en main). */
    private val autoLibraryExecutor = Executors.newSingleThreadExecutor()
    private lateinit var autoLibraryRepository: AutoLibraryRepository
    private val mainHandler = Handler(Looper.getMainLooper())
    private val artworkExecutor = Executors.newSingleThreadExecutor()
    private var notificationArtwork: Bitmap? = null
    private var notificationArtworkMediaId: String? = null
    private var appLogoBitmap: Bitmap? = null
    private var lastStatePushElapsed = 0L

    private val positionTick = object : Runnable {
        override fun run() {
            if (!::exoPlayer.isInitialized) return
            if (exoPlayer.isPlaying) {
                pushState(force = false)
                mainHandler.postDelayed(this, POSITION_TICK_MS)
            }
        }
    }

    /** Referencia pública al player para seek directo desde la UI. */
    val player: ExoPlayer get() = exoPlayer

    /** Comprueba el temporizador de apagado y aplica el fundido de volumen final. */
    private val sleepTimerTick = object : Runnable {
        override fun run() {
            val timer = _sleepTimer.value as? SleepTimer.AtTime ?: return
            val remaining = timer.remainingMs(SystemClock.elapsedRealtime())
            if (remaining <= 0) {
                exoPlayer.pause()
                exoPlayer.volume = 1f
                _sleepTimer.value = null
                updateNotification()
                return
            }
            // Si el usuario ha pausado, el volumen no importa; al reanudar vuelve a su nivel.
            exoPlayer.volume = if (exoPlayer.isPlaying) SleepTimer.fadeVolume(remaining) else 1f
            val step = if (remaining <= SleepTimer.FADE_OUT_MS) {
                SleepTimer.FADE_OUT_MS / SleepTimer.FADE_STEPS
            } else {
                SLEEP_TIMER_TICK_MS
            }
            mainHandler.postDelayed(this, minOf(step, remaining))
        }
    }

    /** Para la música dentro de [minutes] minutos (sustituye cualquier temporizador activo). */
    fun setSleepTimer(minutes: Int) {
        cancelSleepTimer()
        _sleepTimer.value = SleepTimer.startingAt(SystemClock.elapsedRealtime(), minutes)
        mainHandler.post(sleepTimerTick)
    }

    /** Para la música al terminar la canción actual. */
    fun setSleepTimerEndOfTrack() {
        cancelSleepTimer()
        exoPlayer.pauseAtEndOfMediaItems = true
        _sleepTimer.value = SleepTimer.EndOfTrack
    }

    fun cancelSleepTimer() {
        mainHandler.removeCallbacks(sleepTimerTick)
        exoPlayer.pauseAtEndOfMediaItems = false
        exoPlayer.volume = 1f
        _sleepTimer.value = null
    }

    override fun onCreate() {
        super.onCreate()
        BeatMyBeatNotification.ensureChannels(this)

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        exoPlayer.setWakeMode(C.WAKE_MODE_LOCAL)

        autoLibraryRepository = AutoLibraryRepository(this)
        mediaSession = MediaLibrarySession.Builder(
            this,
            exoPlayer,
            AutoLibraryCallback(this, autoLibraryRepository, autoLibraryExecutor),
        )
            .setSessionActivity(buildContentIntent())
            .build()
        AutoArtworkProvider.attach(autoLibraryRepository)
        updateRepeatButton()

        artworkExecutor.execute { appLogoBitmap() }

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    // Reproducción iniciada sin la UI (p. ej. desde Android Auto o un botón multimedia):
                    // nadie ha llamado a loadQueue, así que pasamos a primer plano aquí.
                    ensureForegroundWhilePlaying()
                    mainHandler.post(positionTick)
                } else {
                    mainHandler.removeCallbacks(positionTick)
                }
                pushState(force = true)
                updateNotification()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                // pauseAtEndOfMediaItems ya ha pausado: el temporizador "fin de canción" termina.
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                    _sleepTimer.value == SleepTimer.EndOfTrack
                ) {
                    exoPlayer.pauseAtEndOfMediaItems = false
                    _sleepTimer.value = null
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                updateRepeatButton()
            }

            override fun onPlaybackStateChanged(state: Int) {
                pushState(force = true)
                updateNotification()
            }

            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
                ) {
                    transitions++
                }
                pushState(force = true)
                recycleNotificationArtwork()
                updateNotification()
                scheduleNotificationArtwork()
            }

            override fun onPositionDiscontinuity(
                old: Player.PositionInfo,
                new: Player.PositionInfo,
                reason: Int,
            ) {
                // Tras un error el reproductor queda parado aunque se cambie de canción. Aquí cubre
                // también la notificación, los auriculares y Android Auto.
                if (reason == Player.DISCONTINUITY_REASON_SEEK) prepareIfIdle()
                pushState(force = true)
            }

            override fun onPlayerError(error: PlaybackException) {
                Logger.e("PlaybackService", "ExoPlayer error: ${error.errorCodeName}", error)
                // En pausa nadie ha pedido oírla: al restaurar la cola (p. ej. al girar) se prepara
                // sola y repetía el aviso. Si el usuario pulsa Play, vuelve a fallar y se avisa.
                if (exoPlayer.playWhenReady) {
                    emitPlaybackError(getString(R.string.player_playback_error))
                }
                pushState(force = true)
            }
        })
    }

    /**
     * Botón "repetir" para la pantalla de reproducción de Auto y los controles del sistema
     * (preferencias de botones de Media3 1.10). El icono refleja el modo actual.
     */
    private fun updateRepeatButton() {
        if (!::mediaSession.isInitialized || !::exoPlayer.isInitialized) return
        val icon = when (exoPlayer.repeatMode) {
            Player.REPEAT_MODE_ALL -> CommandButton.ICON_REPEAT_ALL
            Player.REPEAT_MODE_ONE -> CommandButton.ICON_REPEAT_ONE
            else -> CommandButton.ICON_REPEAT_OFF
        }
        val button = CommandButton.Builder(icon)
            .setSessionCommand(AutoLibraryCallback.CYCLE_REPEAT_COMMAND)
            .setDisplayName(getString(R.string.auto_action_repeat))
            .build()
        mediaSession.setMediaButtonPreferences(ImmutableList.of(button))
    }

    private fun emitPlaybackError(message: String) {
        _playbackError.value = PlaybackErrorEvent(id = SystemClock.elapsedRealtime(), message = message)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        if (::mediaSession.isInitialized) mediaSession else null

    /**
     * Media3 solo atiende los intents con acción `androidx.media3.session.MediaLibraryService` o
     * `android.media.browse.MediaBrowserService` (Android Auto, MediaBrowser). El bind de la UI usa
     * un Intent sin acción: `super.onBind` devuelve `null` y se entrega el [LocalBinder].
     */
    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent) ?: binder

    /**
     * Sin llamar a super: el comportamiento por defecto de Media3 detiene el servicio al quitar la
     * app de recientes cuando él no gestiona el primer plano (aquí la notificación es propia).
     * Se conserva el comportamiento previo a Android Auto: el servicio sigue vivo (sonando o en
     * pausa) aunque se cierre la tarea; se detiene con ACTION_STOP.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        // Intencionadamente vacío.
    }

    /**
     * Anula la notificación de Media3 (sin llamar a super): la app publica la suya en
     * [updateNotification] / [promoteToForegroundIfAllowed].
     */
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!::exoPlayer.isInitialized) return
        if (startInForegroundRequired && exoPlayer.mediaItemCount > 0) {
            promoteToForegroundIfAllowed()
        } else {
            updateNotification()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Media3 gestiona los botones multimedia (ACTION_MEDIA_BUTTON); el resto de acciones son nuestras.
        super.onStartCommand(intent, flags, startId)
        val action = intent?.action

        // El servicio está exportado (Android Auto): las acciones propias solo se aceptan con el
        // token por proceso que añaden createActionIntent / las notificaciones. Se ignora el resto.
        if (action != null && action in CUSTOM_ACTIONS && !hasValidActionToken(intent)) {
            Logger.w("PlaybackService", "Acción $action ignorada: token ausente o inválido")
            satisfyForegroundStartContract()
            return START_STICKY
        }

        // Notificación persistente si ya hay cola (p. ej. acciones desde segundo plano / notificación).
        if (exoPlayer.mediaItemCount > 0) {
            promoteToForegroundIfAllowed()
        }
        if (action == MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
            // No requiere token: es la acción estándar de búsqueda por voz.
            handlePlayFromSearch(intent.getStringExtra(SearchManager.QUERY))
            return START_STICKY
        }
        when (action) {
            ACTION_PLAY -> {
                prepareIfIdle()
                // Terminada la cola, play() no hace nada: se vuelve al principio de la canción.
                if (exoPlayer.playbackState == Player.STATE_ENDED) exoPlayer.seekToDefaultPosition()
                exoPlayer.play()
                updateNotification()
            }
            ACTION_PAUSE -> {
                exoPlayer.pause()
                updateNotification()
            }
            ACTION_NEXT -> skipToNextSafe()
            ACTION_PREV -> skipToPreviousSafe()
            ACTION_STOP -> {
                exoPlayer.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_SHUFFLE -> {
                // Shuffle lo resuelve la UI con cola JSON preordenada; no activar shuffle de Media3.
                updateNotification()
            }
            ACTION_CYCLE_REPEAT -> {
                AutoLibraryCallback.cycleRepeatMode(exoPlayer)
                updateNotification()
            }
        }
        pushState(force = true)
        return START_STICKY
    }

    private fun hasValidActionToken(intent: Intent?): Boolean {
        val received = intent?.getStringExtra(EXTRA_ACTION_TOKEN) ?: return false
        return MessageDigest.isEqual(received.toByteArray(), actionToken.toByteArray())
    }

    /**
     * Si el sistema nos arrancó con `startForegroundService` hay que llamar a `startForeground` en
     * pocos segundos o la app se cierra. Para intents rechazados / sin nada que reproducir se pasa
     * un instante a primer plano y se quita, salvo que ya haya cola o reproducción.
     */
    private fun satisfyForegroundStartContract() {
        promoteToForegroundIfAllowed()
        if (exoPlayer.mediaItemCount == 0 && !exoPlayer.isPlaying) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    /**
     * Búsqueda por voz (`MEDIA_PLAY_FROM_SEARCH`): la consulta se resuelve en el hilo de fondo con
     * la misma lógica que Android Auto y se reproduce en el principal. Consulta vacía = reanudar
     * la cola guardada o, si no hay, toda la biblioteca.
     */
    private fun handlePlayFromSearch(query: String?) {
        // Primer plano ya: el arranque vía startForegroundService exige startForeground a tiempo.
        promoteToForegroundIfAllowed()
        try {
            autoLibraryExecutor.execute {
                val result = runCatching {
                    if (query.isNullOrBlank()) {
                        val saved = autoLibraryRepository.savedQueue()
                        if (saved != null) {
                            Triple(saved.tracks, saved.startIndex, saved.positionMs)
                        } else {
                            autoLibraryRepository.tree().search("")?.let { Triple(it.tracks, 0, 0L) }
                        }
                    } else {
                        autoLibraryRepository.tree().search(query)?.let { Triple(it.tracks, 0, 0L) }
                    }
                }.onFailure { Logger.e("PlaybackService", "Búsqueda por voz fallida", it) }.getOrNull()
                mainHandler.post {
                    if (!::exoPlayer.isInitialized) return@post
                    if (result == null || result.first.isEmpty()) {
                        Logger.w("PlaybackService", "Búsqueda por voz sin resultados")
                        satisfyForegroundStartContract()
                    } else {
                        playTracks(result.first, result.second, result.third)
                    }
                }
            }
        } catch (e: RejectedExecutionException) {
            Logger.w("PlaybackService", "Búsqueda por voz tras cerrar el servicio")
        }
    }

    /** Carga pistas de la biblioteca y reproduce (hilo principal). Mismos MediaItem que Android Auto. */
    private fun playTracks(tracks: List<DeviceTrack>, startIndex: Int, startPositionMs: Long) {
        exoPlayer.shuffleModeEnabled = false
        exoPlayer.setMediaItems(
            tracks.map { AutoLibraryCallback.toPlayerItem(this, it) },
            startIndex.coerceIn(0, tracks.lastIndex),
            startPositionMs.coerceAtLeast(0L),
        )
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        exoPlayer.play()
        promoteToForegroundIfAllowed()
        pushState(force = true)
        scheduleNotificationArtwork()
    }

    /** Un error o ACTION_STOP dejan ExoPlayer en IDLE: play() y seekTo() no bastan para que suene. */
    private fun prepareIfIdle() {
        if (exoPlayer.playbackState == Player.STATE_IDLE && exoPlayer.mediaItemCount > 0) exoPlayer.prepare()
    }

    private fun skipToNextSafe() {
        if (exoPlayer.mediaItemCount <= 0) return
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
            return
        }
        // Evitar bloqueo al final de lista cuando repeat está OFF.
        exoPlayer.seekToDefaultPosition(0)
        if (exoPlayer.playWhenReady || exoPlayer.isPlaying) exoPlayer.play()
    }

    private fun skipToPreviousSafe() {
        if (exoPlayer.mediaItemCount <= 0) return
        if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
            return
        }
        // Si estamos en la primera, volvemos a la última para navegación circular.
        exoPlayer.seekToDefaultPosition(exoPlayer.mediaItemCount - 1)
        if (exoPlayer.playWhenReady || exoPlayer.isPlaying) exoPlayer.play()
    }

    /**
     * Carga la cola y empieza a reproducir.
     * Llamado directamente desde la UI tras ligar el servicio.
     */
    /**
     * @param shuffleEnabled ignorado: la cola JSON ya llega en el orden definitivo (incluido “shuffle” de la UI).
     * Activar [Player.shuffleModeEnabled] encima de esa cola hace que Media3 reordene de nuevo y rompe
     * [Player.hasNextMediaItem] / avance desde la notificación o el reproductor del sistema.
     */
    fun loadQueue(
        queueJson: String,
        startIndex: Int,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true,
        @Suppress("UNUSED_PARAMETER") shuffleEnabled: Boolean = false,
    ) {
        val items = parseQueue(queueJson)
        if (items.isEmpty()) {
            if (isQueueJsonCorrupt(queueJson, items.size)) {
                Logger.e("PlaybackService", "loadQueue: cola no vacía en JSON pero 0 items válidos tras parseo")
                emitPlaybackError(getString(R.string.player_queue_load_error))
            }
            return
        }
        exoPlayer.shuffleModeEnabled = false
        val idx = startIndex.coerceIn(0, items.lastIndex)
        exoPlayer.setMediaItems(items, idx, startPositionMs.coerceAtLeast(0L))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
        if (autoPlay) {
            exoPlayer.play()
            promoteToForegroundIfAllowed()
        }
        pushState(force = true)
        scheduleNotificationArtwork()
    }

    /**
     * Reemplaza los ítems pendientes (después del índice actual) con la nueva cola.
     * La canción en curso no se interrumpe. Permite que la notificación (Next/Prev)
     * navegue por la misma cola que ve la UI.
     *
     * Usa replaceMediaItems() — operación atómica de Media3 que evita N remove + N add
     * en bucle sobre el hilo principal (causa de ANR con listas grandes).
     */
    fun syncNextItems(queueJson: String) {
        val newItems = parseQueue(queueJson)
        val total = exoPlayer.mediaItemCount
        // Sin cola en ExoPlayer (p. ej. usuario cambia de pestaña antes de reproducir):
        // replaceMediaItems(current+1, 0, …) viola fromIndex <= toIndex y lanza IllegalArgumentException.
        if (total == 0) return
        val rawIdx = exoPlayer.currentMediaItemIndex
        val currentIdx = if (rawIdx in 0 until total) rawIdx else 0
        val fromIndex = currentIdx + 1
        if (fromIndex > total) return
        exoPlayer.replaceMediaItems(
            /* fromIndex = */ fromIndex,
            /* toIndex   = */ total,
            /* mediaItems= */ newItems,
        )
        updateNotification()
    }

    /** Carátula solo para la notificación (no se duplica en cada MediaItem de la cola). */
    private fun scheduleNotificationArtwork() {
        val item = exoPlayer.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri ?: return
        val mediaId = item.mediaId
        val uriStr = uri.toString()
        recycleNotificationArtwork()
        artworkExecutor.execute {
            val bytes = PlaybackArtworkHelper.resolveArtworkBytes(this@PlaybackService, uriStr)
            mainHandler.post {
                if (exoPlayer.currentMediaItem?.mediaId != mediaId) return@post
                if (bytes == null || bytes.isEmpty()) {
                    recycleNotificationArtwork()
                    updateNotification()
                    return@post
                }
                val bitmap = BitmapDecoding.decodeSampled(bytes, NOTIFICATION_ARTWORK_PX)
                if (bitmap == null) {
                    recycleNotificationArtwork()
                    updateNotification()
                    return@post
                }
                notificationArtwork = bitmap
                notificationArtworkMediaId = mediaId
                updateNotification()
            }
        }
    }

    private fun recycleNotificationArtwork() {
        notificationArtwork?.recycle()
        notificationArtwork = null
        notificationArtworkMediaId = null
    }

    private fun appLogoBitmap(): Bitmap? {
        val cached = appLogoBitmap
        if (cached != null && !cached.isRecycled) return cached
        val decoded = BitmapDecoding.decodeResource(
            resources,
            R.drawable.logo,
            NOTIFICATION_ARTWORK_PX,
        )
        appLogoBitmap = decoded
        return decoded
    }

    private fun recycleAppLogoBitmap() {
        appLogoBitmap?.recycle()
        appLogoBitmap = null
    }

    /**
     * Seek directo. Sin intents, sin delays, sin posibilidad de que Android lo descarte.
     * Preserva el estado play/pause: si estaba reproduciendo, sigue reproduciendo.
     */
    fun seekTo(positionMs: Long) {
        val dur = exoPlayer.duration.let { if (it == C.TIME_UNSET) 0L else it }
        if (dur <= 0L) return
        val safe = positionMs.coerceIn(0L, (dur - 500L).coerceAtLeast(0L))
        Logger.d("BeatMyBeatSeek", "seekTo target=${positionMs}ms safe=${safe}ms dur=${dur}ms")
        val wasPlaying = exoPlayer.isPlaying || exoPlayer.playWhenReady
        exoPlayer.seekTo(safe)
        // Garantizar que sigue reproduciendo si lo estaba antes del seek.
        if (wasPlaying) exoPlayer.play()
        pushState(force = true)
    }

    /**
     * Ajuste de velocidad y tono para el Modo Karaoke (Fase E). Usa el soporte nativo de
     * ExoPlayer (`PlaybackParameters`), sin librería de audio adicional: `pitch` desacoplado
     * de `speed` significa que transportar la canción no la acelera.
     *
     * El estado vive en `PlayerViewModel`, no aquí: si el servicio muere y se recrea, la UI
     * lo vuelve a aplicar al rebindar.
     */
    fun setPlaybackTuning(speed: Float, pitch: Float) {
        val safeSpeed = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
        val safePitch = pitch.coerceIn(MIN_PLAYBACK_PITCH, MAX_PLAYBACK_PITCH)
        val current = exoPlayer.playbackParameters
        if (current.speed == safeSpeed && current.pitch == safePitch) return
        exoPlayer.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
    }

    private var transitions = 0

    private fun pushState(force: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (!force && exoPlayer.isPlaying) {
            if (now - lastStatePushElapsed < STATE_PUSH_INTERVAL_MS) return
        }
        lastStatePushElapsed = now
        val dur = exoPlayer.duration.let { if (it == C.TIME_UNSET) 0L else it }
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val meta = exoPlayer.currentMediaItem?.mediaMetadata
        _state.value = PlaybackState(
            isPlaying = exoPlayer.isPlaying,
            positionMs = pos,
            durationMs = dur,
            currentTitle = meta?.title?.toString() ?: "",
            currentArtist = meta?.artist?.toString() ?: "",
            currentMediaId = exoPlayer.currentMediaItem?.mediaId ?: "",
            transitions = transitions,
        )
    }

    /**
     * Garantiza que el servicio esté "iniciado" y en primer plano mientras suena música.
     * Con la UI esto ya ocurre en [loadQueue]; con Android Auto el servicio puede estar solo ligado
     * (bind), y sin esto se pararía al desconectarse el controlador.
     */
    private fun ensureForegroundWhilePlaying() {
        runCatching {
            ContextCompat.startForegroundService(this, Intent(this, PlaybackService::class.java))
        }.onFailure {
            // P. ej. restricciones de arranque en segundo plano; se intenta el primer plano igualmente.
            Logger.w("PlaybackService", "startForegroundService falló: ${it.message}")
        }
        promoteToForegroundIfAllowed()
    }

    /**
     * Pasa a primer plano con la notificación propia. El permiso POST_NOTIFICATIONS solo afecta a
     * que la notificación sea visible, no a poder ser foreground: se llama a `startForeground`
     * siempre para no incumplir el contrato de `startForegroundService`
     * (ForegroundServiceDidNotStartInTimeException).
     */
    @SuppressLint("MissingPermission")
    private fun promoteToForegroundIfAllowed() {
        runCatching {
            startForeground(BeatMyBeatNotification.PLAYBACK_NOTIFICATION_ID, buildNotification())
        }.onFailure {
            Logger.w("PlaybackService", "startForeground falló: ${it.message}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification() {
        if (!BeatMyBeatNotification.canPostNotifications(this)) return
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(this)
                .notify(BeatMyBeatNotification.PLAYBACK_NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val meta = exoPlayer.currentMediaItem?.mediaMetadata
        val title = meta?.title?.toString()?.ifBlank { "BeatMyBeat" } ?: "BeatMyBeat"
        val artist = meta?.artist?.toString() ?: ""
        val isPlaying = exoPlayer.isPlaying

        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun pi(action: String, reqCode: Int): PendingIntent {
            val i = createActionIntent(this, action)
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(this, reqCode, i, piFlags)
            } else {
                PendingIntent.getService(this, reqCode, i, piFlags)
            }
        }

        val builder = NotificationCompat.Builder(this, "beatmybeat_playback")
            .setSmallIcon(R.drawable.ic_stat_logo)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(buildContentIntent())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .addAction(android.R.drawable.ic_media_previous, "Prev", pi(ACTION_PREV, 1))
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "Pause" else "Play",
                pi(if (isPlaying) ACTION_PAUSE else ACTION_PLAY, 2),
            )
            .addAction(android.R.drawable.ic_media_next, "Next", pi(ACTION_NEXT, 3))
            .setStyle(
                MediaStyleNotificationHelper.MediaStyle(mediaSession)
                    .setShowActionsInCompactView(0, 1, 2),
            )

        val albumArt = notificationArtwork?.takeIf { !it.isRecycled }
        val largeIcon = albumArt ?: appLogoBitmap()
        if (largeIcon != null && !largeIcon.isRecycled) {
            builder.setLargeIcon(largeIcon)
        }

        return builder.build()
    }

    private fun buildContentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(this, 1000, intent, flags)
    }

    private fun parseQueue(json: String): List<MediaItem> {
        if (json.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o: JSONObject = arr.optJSONObject(i) ?: return@mapNotNull null
            val uri = o.optString("uri", "")
            if (uri.isBlank()) return@mapNotNull null
            MediaItem.Builder()
                .setMediaId(o.optString("id", ""))
                .setUri(android.net.Uri.parse(uri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(o.optString("title", ""))
                        .setArtist(o.optString("artist", ""))
                        // Carátula vía proveedor (clave = hash de la URI, validada contra la biblioteca).
                        .setArtworkUri(AutoLibraryCallback.playerArtworkUri(this, uri))
                        .build(),
                )
                .build()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(positionTick)
        mainHandler.removeCallbacks(sleepTimerTick)
        _sleepTimer.value = null
        artworkExecutor.shutdownNow()
        recycleNotificationArtwork()
        recycleAppLogoBitmap()
        // Orden: primero la sesión (deja de recibir controladores), luego el ejecutor (termina lo
        // pendiente sin aceptar más) y el repositorio, y por último el player.
        AutoArtworkProvider.detach(autoLibraryRepository)
        mediaSession.release()
        autoLibraryExecutor.shutdown()
        autoLibraryRepository.release()
        exoPlayer.release()
        _state.value = PlaybackState()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY           = "com.imontalvodev.beatmybeat.action.PLAY"
        const val ACTION_PAUSE          = "com.imontalvodev.beatmybeat.action.PAUSE"
        const val ACTION_NEXT           = "com.imontalvodev.beatmybeat.action.NEXT"
        const val ACTION_PREV           = "com.imontalvodev.beatmybeat.action.PREV"
        const val ACTION_STOP           = "com.imontalvodev.beatmybeat.action.STOP"
        const val ACTION_TOGGLE_SHUFFLE = "com.imontalvodev.beatmybeat.action.TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT   = "com.imontalvodev.beatmybeat.action.CYCLE_REPEAT"

        private val CUSTOM_ACTIONS = setOf(
            ACTION_PLAY, ACTION_PAUSE, ACTION_NEXT, ACTION_PREV,
            ACTION_STOP, ACTION_TOGGLE_SHUFFLE, ACTION_CYCLE_REPEAT,
        )

        private const val EXTRA_ACTION_TOKEN = "com.imontalvodev.beatmybeat.extra.ACTION_TOKEN"

        /**
         * Token aleatorio por proceso. El servicio está exportado (Android Auto), así que cualquier
         * app podría enviar ACTION_STOP, etc.; solo se aceptan intents creados con
         * [createActionIntent] (UI y PendingIntents de la notificación, dentro de este proceso).
         */
        private val actionToken: String = UUID.randomUUID().toString()

        /** Único punto de creación de intents con acciones propias del servicio (lleva el token). */
        internal fun createActionIntent(context: Context, action: String): Intent =
            Intent(context, PlaybackService::class.java)
                .setAction(action)
                .putExtra(EXTRA_ACTION_TOKEN, actionToken)

        /** Rangos del ajuste de karaoke. Tono en semitonos: ±6 = ±media octava. */
        const val MIN_PLAYBACK_SPEED = 0.5f
        const val MAX_PLAYBACK_SPEED = 1.5f
        const val MIN_PLAYBACK_PITCH = 0.7071f  // -6 semitonos
        const val MAX_PLAYBACK_PITCH = 1.4142f  // +6 semitonos

        private const val POSITION_TICK_MS = 500L
        private const val SLEEP_TIMER_TICK_MS = 1_000L
        private const val STATE_PUSH_INTERVAL_MS = 500L
        private const val NOTIFICATION_ARTWORK_PX = 256

        private val _state = MutableStateFlow(PlaybackState())
        val state: StateFlow<PlaybackState> = _state.asStateFlow()

        private val _sleepTimer = MutableStateFlow<SleepTimer?>(null)
        /** Temporizador de apagado activo, o `null`. */
        val sleepTimer: StateFlow<SleepTimer?> = _sleepTimer.asStateFlow()

        private val _playbackError = MutableStateFlow<PlaybackErrorEvent?>(null)
        val playbackError: StateFlow<PlaybackErrorEvent?> = _playbackError.asStateFlow()
    }
}
