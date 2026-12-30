package com.imontalvodev.beatmybeat.ui.design

import android.content.Context

/** Guarda el diseño elegido. */
class AppDesignStore(context: Context) {
    private val prefs = context.getSharedPreferences("beatmybeat_design", Context.MODE_PRIVATE)

    fun load(): AppDesign = AppDesign.fromStoredId(prefs.getString(KEY_DESIGN, null))

    fun save(design: AppDesign) {
        prefs.edit().putString(KEY_DESIGN, design.storedId).apply()
    }

    private companion object {
        const val KEY_DESIGN = "app_design"
    }
}
