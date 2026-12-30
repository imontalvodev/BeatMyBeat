package com.imontalvodev.beatmybeat.ui.design

/** Diseños de la app. [storedId] es lo que se guarda en preferencias: no se puede cambiar. */
enum class AppDesign(val storedId: String) {
    Portada("portada"),
    Casete("casete"),
    Album("album"),
    ;

    companion object {
        /** Sin elección guardada, o con una que esta versión no conoce, se usa Portada. */
        fun fromStoredId(id: String?): AppDesign = entries.firstOrNull { it.storedId == id } ?: Portada
    }
}
