package com.imontalvodev.beatmybeat.playback

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.Logger
import com.imontalvodev.beatmybeat.service.PlaybackArtworkHelper
import com.imontalvodev.beatmybeat.ui.network.BitmapDecoding
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.Semaphore

/**
 * Sirve carátulas JPEG a Android Auto (y a cualquier controlador multimedia) por `content://`.
 *
 * El coche NO recibe la imagen dentro de la sesión: baja él mismo el `artworkUri` de cada
 * elemento de navegación, así que hace falta un proveedor propio. No está exportado; el acceso se
 * concede por URI a cada controlador que se conecta ([grantTo]).
 *
 * Rutas (el segundo segmento es siempre una clave opaca que se valida contra la biblioteca; nunca
 * se lee una ruta de fichero desde la URI):
 * - `/t/<hash>`: canción (hash de su URI de reproducción).
 * - `/a/<clave>`, `/r/<clave>`: álbum, artista (primera pista con imagen).
 * - `/p/<idPlaylist>`: playlist (su foto si la tiene, si no la primera pista con imagen).
 *
 * `?s=<px>` pide un tamaño concreto (la pantalla de reproducción pide más que las rejillas); sin
 * él se usa el que indicó el coche en las pistas de la raíz ([hostArtSizePx]).
 * Sin imagen se sirve una portada de marca generada una sola vez. Todo se cachea en disco
 * (`cacheDir/auto_artwork`, acotado, se expulsa lo más antiguo).
 */
class AutoArtworkProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = MIME_JPEG

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        // Solo lectura: nadie escribe en la caché a través del proveedor.
        if (mode != "r") throw SecurityException("AutoArtworkProvider es de solo lectura")
        val ctx = context ?: throw FileNotFoundException("Sin contexto")
        val path = AutoArtworkRules.parsePath(uri.authority, authority(ctx), uri.pathSegments)
            ?: throw FileNotFoundException("Ruta no válida")
        val sizePx = AutoArtworkRules.parseSize(uri.getQueryParameter(QUERY_SIZE), hostArtSizePx)

        // Un reintento: la caché puede expulsar el fichero entre render() y open().
        for (attempt in 0..1) {
            val file = try {
                render(ctx.applicationContext, path, sizePx)
            } catch (e: FileNotFoundException) {
                throw e
            } catch (t: Throwable) {
                Logger.w(TAG, "No se pudo generar la carátula $path: ${t.message}")
                throw FileNotFoundException("Carátula no disponible")
            }
            try {
                return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            } catch (e: FileNotFoundException) {
                if (attempt == 1) throw e
            }
        }
        throw FileNotFoundException("Carátula no disponible")
    }

    /** Devuelve el JPEG de [path] (de la caché o recién generado); falla si no es de la biblioteca. */
    private fun render(ctx: Context, path: String, sizePx: Int): File {
        val dir = cacheDir(ctx)
        val source = lookupSource(ctx, path) ?: throw FileNotFoundException("Elemento desconocido")

        val coverFile = source.coverPath?.let { safeCoverFile(ctx, it) }
        val key = AutoArtworkIds.hash(
            "v$RENDER_VERSION|$path|${coverFile?.let { "${it.path}:${it.lastModified()}" }}|${source.trackUris.joinToString(",")}|$sizePx",
        )
        val cached = File(dir, "$key.jpg")
        if (cached.length() > 0L) {
            cached.setLastModified(System.currentTimeMillis()) // LRU por fecha de uso
            return cached
        }
        if (key in withoutArt) return placeholder(ctx, dir, sizePx)

        renderLimiter.acquire()
        try {
            if (cached.length() > 0L) return cached // otro hilo lo generó mientras esperábamos
            val bitmap = decodeBest(ctx, coverFile, source.trackUris, sizePx)
            if (bitmap == null) {
                withoutArt.add(key)
                return placeholder(ctx, dir, sizePx)
            }
            try {
                writeJpeg(bitmap, cached)
            } finally {
                bitmap.recycle()
            }
            trim(dir)
            return cached
        } finally {
            renderLimiter.release()
        }
    }

    /**
     * Busca el elemento en el ÚLTIMO árbol construido, sin bloquear nunca (los hilos binder no
     * deben esperar a un escaneo de MediaStore). Si no está —o aún no hay árbol— lanza un refresco
     * en segundo plano y falla con "no encontrado"; la siguiente petición ya verá la biblioteca nueva.
     */
    private fun lookupSource(ctx: Context, path: String): AutoArtSource? {
        val repo = repositoryFor(ctx)
        repo.lastTree()?.artSource(path)?.let { return it }
        requestRefresh(repo)
        return null
    }

    /** Foto de playlist solo si es un fichero real dentro de la carpeta privada de la app. */
    private fun safeCoverFile(ctx: Context, path: String): File? = runCatching {
        val file = File(path).canonicalFile
        val root = ctx.filesDir.canonicalFile
        file.takeIf {
            it.isFile && AutoArtworkRules.isInside(root.path, it.path) &&
                AutoArtworkRules.isCoverSizeAcceptable(it.length())
        }
    }.getOrNull()

    /** Primera imagen utilizable: foto propia y, si no, la primera pista con carátula. */
    private fun decodeBest(ctx: Context, cover: File?, trackUris: List<String>, sizePx: Int): Bitmap? {
        cover?.let { f ->
            runCatching { f.readBytes() }.getOrNull()?.let { bytes ->
                squareBitmap(bytes, sizePx)?.let { return it }
            }
        }
        for (uri in trackUris) {
            val bytes = PlaybackArtworkHelper.resolveArtworkBytes(ctx, uri) ?: continue
            squareBitmap(bytes, sizePx)?.let { return it }
        }
        return null
    }

    /** Decodifica reducido, recorta al centro a cuadrado y escala a [sizePx] (sin ampliar). */
    private fun squareBitmap(bytes: ByteArray, sizePx: Int): Bitmap? {
        val decoded = BitmapDecoding.decodeSampled(bytes, sizePx) ?: return null
        val side = minOf(decoded.width, decoded.height)
        val cropped = if (decoded.width == decoded.height) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
                .also { decoded.recycle() }
        }
        if (side <= sizePx) return cropped
        val scaled = Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }

    /** Portada de marca (degradado + logo) para elementos sin imagen; se genera una vez por tamaño. */
    private fun placeholder(ctx: Context, dir: File, sizePx: Int): File {
        val file = File(dir, "$PLACEHOLDER_PREFIX$sizePx.jpg")
        if (file.length() > 0L) return file
        synchronized(placeholderLock) {
            if (file.length() > 0L) return file
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        PLACEHOLDER_TOP, PLACEHOLDER_BOTTOM, Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bg)
                val logo = BitmapDecoding.decodeResource(ctx.resources, R.drawable.logo, sizePx)
                if (logo != null) {
                    val target = sizePx * LOGO_FRACTION
                    val scale = target / maxOf(logo.width, logo.height)
                    val w = logo.width * scale
                    val h = logo.height * scale
                    val left = (sizePx - w) / 2f
                    val top = (sizePx - h) / 2f
                    canvas.drawBitmap(
                        logo, null, RectF(left, top, left + w, top + h),
                        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
                    )
                    logo.recycle()
                }
                writeJpeg(bitmap, file)
            } finally {
                bitmap.recycle()
            }
        }
        return file
    }

    /** Escribe a un temporal y renombra: un lector concurrente nunca ve un JPEG a medias. */
    private fun writeJpeg(bitmap: Bitmap, target: File) {
        val tmp = File(target.parentFile, "${target.name}.${Thread.currentThread().id}.tmp")
        try {
            tmp.outputStream().use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    throw FileNotFoundException("No se pudo codificar la carátula")
                }
            }
            if (!tmp.renameTo(target)) throw FileNotFoundException("No se pudo guardar la carátula")
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    /** Acota la caché: si pasa de [MAX_FILES]/[MAX_BYTES] borra lo menos usado hasta el 75 %. */
    private fun trim(dir: File) {
        val fresh = System.currentTimeMillis() - TRIM_GRACE_MS
        // Los ficheros recién servidos no se tocan: quien los acaba de recibir aún los va a abrir.
        val files = dir.listFiles { f ->
            f.isFile && f.name.endsWith(".jpg") && !f.name.startsWith(PLACEHOLDER_PREFIX) && f.lastModified() < fresh
        } ?: return
        var total = files.sumOf { it.length() }
        if (files.size <= MAX_FILES && total <= MAX_BYTES) return
        var count = files.size
        for (f in files.sortedBy { it.lastModified() }) {
            if (count <= MAX_FILES * 3 / 4 && total <= MAX_BYTES * 3 / 4) break
            total -= f.length()
            count--
            f.delete()
        }
    }

    // El proveedor solo sirve imágenes: sin consultas ni escrituras.
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        private const val TAG = "AutoArtworkProvider"
        private const val MIME_JPEG = "image/jpeg"
        private const val QUERY_SIZE = "s"
        private const val DIR = "auto_artwork"
        private const val PLACEHOLDER_PREFIX = "placeholder_"
        private const val JPEG_QUALITY = 85

        /** Súbelo al cambiar el recorte, la calidad o el origen de imagen: invalida la caché en disco. */
        private const val RENDER_VERSION = 1
        private const val TRIM_GRACE_MS = 60_000L
        private const val NO_ART_TTL_MS = 10 * 60_000L
        private const val LOGO_FRACTION = 0.56f
        private const val PLACEHOLDER_TOP = 0xFF0E1A20.toInt()
        private const val PLACEHOLDER_BOTTOM = 0xFF0B6A70.toInt()

        const val DEFAULT_SIZE_PX = AutoArtworkRules.DEFAULT_SIZE_PX

        private const val MAX_FILES = 600
        private const val MAX_BYTES = 40L * 1024 * 1024
        private const val MAX_NEGATIVE_ENTRIES = 1024
        private const val REFRESH_MIN_INTERVAL_MS = 15_000L

        /** Tamaño que pidió el coche en las pistas de la raíz (`MEDIA_ART_SIZE_PIXELS`). */
        @Volatile
        var hostArtSizePx: Int = DEFAULT_SIZE_PX
            private set

        private val renderLimiter = Semaphore(3)
        private val placeholderLock = Any()
        /** Claves sin imagen conocida; caduca ([NO_ART_TTL_MS]) para reintentar si cambian las etiquetas. */
        private val withoutArt = ExpiringKeySet(NO_ART_TTL_MS, MAX_NEGATIVE_ENTRIES) { SystemClock.elapsedRealtime() }

        private val refreshing = AtomicBoolean(false)
        private val refreshExecutor by lazy {
            Executors.newSingleThreadExecutor { r -> Thread(r, "auto-art-refresh").apply { isDaemon = true } }
        }

        @Volatile
        private var lastRefreshAt = 0L

        /** Repositorio del servicio (comparte caché de escaneo); si el servicio no vive, uno propio. */
        @Volatile
        private var repository: AutoLibraryRepository? = null

        @Volatile
        private var fallbackRepository: AutoLibraryRepository? = null

        fun authority(context: Context): String = "${context.packageName}.autoart"

        /** Refresca la biblioteca en segundo plano (una a la vez, y como mucho cada 15 s). */
        private fun requestRefresh(repo: AutoLibraryRepository) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastRefreshAt < REFRESH_MIN_INTERVAL_MS) return
            if (!refreshing.compareAndSet(false, true)) return
            lastRefreshAt = now
            try {
                refreshExecutor.execute {
                    try {
                        repo.invalidate()
                        repo.tree()
                    } catch (t: Throwable) {
                        Logger.w(TAG, "Refresco de biblioteca para carátulas falló: ${t.message}")
                    } finally {
                        refreshing.set(false)
                    }
                }
            } catch (e: RuntimeException) {
                refreshing.set(false)
            }
        }

        /** El coche pide el tamaño en `rootHints`; `<= 0` o ausente deja el valor por defecto. */
        fun setHostArtSize(px: Int) {
            if (px > 0) hostArtSizePx = AutoArtworkRules.normalizeSize(px)
        }

        /** `content://<authority>/<ruta>[?s=<px>]` para una ruta de [AutoArtworkIds]. */
        fun uriFor(context: Context, path: String, sizePx: Int? = null): Uri {
            val builder = Uri.Builder().scheme("content").authority(authority(context)).encodedPath("/$path")
            if (sizePx != null) builder.appendQueryParameter(QUERY_SIZE, AutoArtworkRules.normalizeSize(sizePx).toString())
            return builder.build()
        }

        /**
         * Concede lectura de todo el proveedor al controlador [packageName]. Se repite en CADA
         * conexión (es barato e idempotente): así, si el proceso se reinicia mientras Auto sigue
         * conectado, el acceso no se pierde. El proveedor no está exportado, así que el coche solo
         * puede bajar las imágenes con este permiso por prefijo. Se omite el propio paquete; los
         * fallos (paquete ausente) se ignoran.
         */
        fun grantTo(context: Context, packageName: String) {
            if (packageName == context.packageName) return
            try {
                context.grantUriPermission(
                    packageName,
                    Uri.parse("content://${authority(context)}/"),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
                )
            } catch (e: RuntimeException) {
                Logger.w(TAG, "No se pudo conceder acceso a $packageName: ${e.message}")
            }
        }

        /** El servicio registra su repositorio al crearse y lo retira al destruirse. */
        fun attach(repo: AutoLibraryRepository) {
            repository = repo
        }

        fun detach(repo: AutoLibraryRepository) {
            if (repository === repo) repository = null
        }

        private fun repositoryFor(ctx: Context): AutoLibraryRepository =
            repository ?: synchronized(this) {
                repository ?: fallbackRepository ?: AutoLibraryRepository(ctx).also { fallbackRepository = it }
            }

        private fun cacheDir(ctx: Context): File =
            File(ctx.cacheDir, DIR).also { it.mkdirs() }
    }
}
