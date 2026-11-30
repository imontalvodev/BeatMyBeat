package com.imontalvodev.beatmybeat.playback

import java.io.File

/*
 * Reglas puras (sin dependencias de Android) del proveedor de carátulas: validación de la URI,
 * tamaños, comprobación de fotos de playlist y caché negativa con caducidad. Se prueban en
 * AutoArtworkRulesTest; AutoArtworkProvider solo aplica el resultado.
 */
object AutoArtworkRules {
    /** Prefijos de ruta permitidos: pista, álbum, artista, playlist. */
    private val ALLOWED_KINDS = setOf(
        AutoArtworkIds.TRACK,
        AutoArtworkIds.ALBUM,
        AutoArtworkIds.ARTIST,
        AutoArtworkIds.PLAYLIST,
    )

    const val DEFAULT_SIZE_PX = 320
    const val MIN_SIZE_PX = 128
    const val MAX_SIZE_PX = 1024
    private const val SIZE_STEP = 64
    private const val MAX_ID_LENGTH = 64

    /** Fotos de playlist por encima de este tamaño se ignoran (se pasa a las carátulas de las pistas). */
    const val MAX_COVER_BYTES = 8L * 1024 * 1024

    /**
     * Valida `content://<authority>/<tipo>/<id>` y devuelve `"<tipo>/<id>"`, o `null` si la
     * authority no es la esperada, hay más/menos de dos segmentos, el tipo no está permitido o el
     * id no es alfanumérico (los ids son hashes hexadecimales o el id numérico de una playlist: así
     * nunca llegan `..`, `/` ni rutas de fichero hasta el árbol).
     */
    fun parsePath(authority: String?, expectedAuthority: String, segments: List<String>): String? {
        if (authority == null || authority != expectedAuthority) return null
        if (segments.size != 2) return null
        val (kind, id) = segments
        if (kind !in ALLOWED_KINDS) return null
        if (id.isEmpty() || id.length > MAX_ID_LENGTH || !id.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }) {
            return null
        }
        return "$kind/$id"
    }

    /** Tamaño pedido (`?s=`): texto numérico o, si falta/no es válido, [fallbackPx]; siempre normalizado. */
    fun parseSize(raw: String?, fallbackPx: Int): Int = normalizeSize(raw?.toIntOrNull() ?: fallbackPx)

    /** Dentro de [MIN_SIZE_PX]..[MAX_SIZE_PX], en múltiplos de 64 (menos variantes en caché). */
    fun normalizeSize(px: Int): Int {
        val clamped = px.coerceIn(MIN_SIZE_PX, MAX_SIZE_PX)
        return ((clamped + SIZE_STEP / 2) / SIZE_STEP * SIZE_STEP).coerceIn(MIN_SIZE_PX, MAX_SIZE_PX)
    }

    /**
     * `true` si [candidateCanonical] es un fichero dentro de [rootCanonical] (ambas rutas ya
     * canónicas): evita que una ruta guardada con `..` o un enlace salga de la carpeta privada.
     */
    fun isInside(rootCanonical: String, candidateCanonical: String): Boolean =
        candidateCanonical.startsWith(rootCanonical.trimEnd(File.separatorChar) + File.separator)

    /** Una foto de playlist solo se lee si no pasa de [MAX_COVER_BYTES]. */
    fun isCoverSizeAcceptable(lengthBytes: Long): Boolean = lengthBytes in 1..MAX_COVER_BYTES
}

/**
 * Conjunto de claves con caducidad y tamaño acotado (caché negativa de "esta pista no tiene
 * imagen"): pasado [ttlMs] se vuelve a intentar, por si el usuario corrigió las etiquetas.
 * [now] es un reloj monótono en ms (inyectable en pruebas).
 */
class ExpiringKeySet(
    private val ttlMs: Long,
    private val maxEntries: Int,
    private val now: () -> Long,
) {
    private val expiries = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun add(key: String) {
        if (expiries.size >= maxEntries) prune()
        if (expiries.size >= maxEntries) expiries.clear()
        expiries[key] = now() + ttlMs
    }

    operator fun contains(key: String): Boolean {
        val expiry = expiries[key] ?: return false
        if (now() < expiry) return true
        expiries.remove(key, expiry)
        return false
    }

    val size: Int get() = expiries.size

    private fun prune() {
        val t = now()
        expiries.entries.removeIf { it.value <= t }
    }
}
