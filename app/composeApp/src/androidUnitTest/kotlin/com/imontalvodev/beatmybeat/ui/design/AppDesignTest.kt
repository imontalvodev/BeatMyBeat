package com.imontalvodev.beatmybeat.ui.design

import kotlin.test.Test
import kotlin.test.assertEquals

class AppDesignTest {
    @Test
    fun `cada id guardado devuelve su diseño`() {
        AppDesign.entries.forEach { assertEquals(it, AppDesign.fromStoredId(it.storedId)) }
    }

    @Test
    fun `los ids guardados no cambian`() {
        assertEquals(listOf("portada", "casete", "album"), AppDesign.entries.map { it.storedId })
    }

    @Test
    fun `sin valor o con uno desconocido se usa Portada`() {
        assertEquals(AppDesign.Portada, AppDesign.fromStoredId(null))
        assertEquals(AppDesign.Portada, AppDesign.fromStoredId(""))
        assertEquals(AppDesign.Portada, AppDesign.fromStoredId("vinilo"))
        assertEquals(AppDesign.Portada, AppDesign.fromStoredId("Casete"))
    }
}
