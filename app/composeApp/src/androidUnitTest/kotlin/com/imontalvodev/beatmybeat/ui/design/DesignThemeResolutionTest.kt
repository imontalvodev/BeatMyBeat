package com.imontalvodev.beatmybeat.ui.design

import com.imontalvodev.beatmybeat.ui.design.portada.PortadaProfile
import com.imontalvodev.beatmybeat.ui.design.portada.portadaThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.EstanqueProfile
import com.imontalvodev.beatmybeat.ui.theme.NeonMintProfile
import com.imontalvodev.beatmybeat.ui.theme.resolveUserChoseTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesignThemeResolutionTest {
    @Test
    fun `Portada usa su paleta mientras el usuario no elija tema`() {
        val input = DesignThemeInput(NeonMintProfile, userChoseTheme = false)
        assertEquals(PortadaProfile, portadaThemeProfile(input))
    }

    @Test
    fun `un tema elegido por el usuario sustituye a la paleta de Portada`() {
        val input = DesignThemeInput(EstanqueProfile, userChoseTheme = true)
        assertEquals(EstanqueProfile, portadaThemeProfile(input))
    }

    @Test
    fun `sin dato guardado solo cuenta un tema distinto del de por defecto`() {
        assertFalse(resolveUserChoseTheme(null, null, NeonMintProfile.id))
        assertFalse(resolveUserChoseTheme(null, NeonMintProfile.id, NeonMintProfile.id))
        assertTrue(resolveUserChoseTheme(null, EstanqueProfile.id, NeonMintProfile.id))
        assertTrue(resolveUserChoseTheme(null, "personalizado", NeonMintProfile.id))
    }

    @Test
    fun `el dato guardado manda sobre el tema activo`() {
        assertTrue(resolveUserChoseTheme(true, NeonMintProfile.id, NeonMintProfile.id))
        assertFalse(resolveUserChoseTheme(false, EstanqueProfile.id, NeonMintProfile.id))
    }
}
