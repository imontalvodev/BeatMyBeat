package com.imontalvodev.beatmybeat.ui.design

/**
 * Claves únicas y estables para una lista perezosa cuyos elementos pueden repetirse: el id y su
 * número de aparición. Compose cierra la app si dos elementos comparten clave, y una playlist o la
 * cola pueden tener la misma canción varias veces.
 */
internal fun occurrenceKeys(ids: List<String>): List<String> {
    val seen = HashMap<String, Int>()
    return ids.map { id ->
        val n = seen.getOrDefault(id, 0)
        seen[id] = n + 1
        "$id#$n"
    }
}
