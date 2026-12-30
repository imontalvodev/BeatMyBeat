package com.imontalvodev.beatmybeat.ui.feature.player


/**
 * Índice de la primera pista de cada inicial, para el rail A–Z (U3, tomado de Rhythm).
 *
 * Todo lo que no empiece por letra (números, símbolos) cae en `'#'`. Se conserva el orden de
 * aparición: la lista ya viene ordenada, así que el mapa sale ordenado sin volver a ordenar nada.
 *
 * Función pura para poder testearla — el rail en sí es Compose y aquí no hay Robolectric.
 */
internal fun buildAlphabetIndex(titles: List<String>): Map<Char, Int> {
    val index = LinkedHashMap<Char, Int>()
    titles.forEachIndexed { position, title ->
        val first = title.trim().firstOrNull() ?: return@forEachIndexed
        val key = if (first.isLetter()) first.uppercaseChar() else '#'
        if (!index.containsKey(key)) index[key] = position
    }
    return index
}
