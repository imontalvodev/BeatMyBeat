package com.imontalvodev.beatmybeat.playback

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoArtworkRulesTest {

    private val auth = "com.imontalvodev.beatmybeat.autoart"

    @Test
    fun parsePathAcceptsOnlyKnownKindsAndSafeIds() {
        assertEquals("t/0123456789abcdef", AutoArtworkRules.parsePath(auth, auth, listOf("t", "0123456789abcdef")))
        assertEquals("a/abc", AutoArtworkRules.parsePath(auth, auth, listOf("a", "abc")))
        assertEquals("r/abc", AutoArtworkRules.parsePath(auth, auth, listOf("r", "abc")))
        assertEquals("p/42", AutoArtworkRules.parsePath(auth, auth, listOf("p", "42")))
    }

    @Test
    fun parsePathRejectsBadAuthoritySegmentsKindsAndIds() {
        assertNull(AutoArtworkRules.parsePath(null, auth, listOf("t", "abc")))
        assertNull(AutoArtworkRules.parsePath("otra.authority", auth, listOf("t", "abc")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, emptyList()))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "abc", "extra")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("x", "abc")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("ph", "abc")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "..")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "../../etc")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "a b")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "a|b")))
        assertNull(AutoArtworkRules.parsePath(auth, auth, listOf("t", "a".repeat(65))))
    }

    @Test
    fun sizeIsParsedClampedAndRoundedToSteps() {
        assertEquals(320, AutoArtworkRules.parseSize(null, 320))
        assertEquals(512, AutoArtworkRules.parseSize("512", 320))
        assertEquals(320, AutoArtworkRules.parseSize("abc", 320))
        assertEquals(128, AutoArtworkRules.parseSize("1", 320))
        assertEquals(128, AutoArtworkRules.parseSize("-50", 320))
        assertEquals(1024, AutoArtworkRules.parseSize("999999", 320))
        assertEquals(1024, AutoArtworkRules.parseSize("99999999999", 1024)) // desbordamiento de Int -> respaldo
        assertEquals(320, AutoArtworkRules.normalizeSize(300)) // múltiplo de 64 más cercano
        assertEquals(384, AutoArtworkRules.normalizeSize(360))
        for (px in -10..2000 step 7) {
            val n = AutoArtworkRules.normalizeSize(px)
            assertTrue(n in AutoArtworkRules.MIN_SIZE_PX..AutoArtworkRules.MAX_SIZE_PX)
            assertEquals(0, n % 64)
        }
    }

    @Test
    fun coverMustBeInsideFilesDirAndNotTooBig() {
        val root = "/data/user/0/app/files"
        val sep = File.separator
        assertTrue(AutoArtworkRules.isInside(root, "$root${sep}playlist_covers${sep}1.jpg"))
        assertTrue(AutoArtworkRules.isInside("$root$sep", "$root${sep}x.jpg"))
        assertFalse(AutoArtworkRules.isInside(root, "/data/user/0/app/files_evil/x.jpg"))
        assertFalse(AutoArtworkRules.isInside(root, root))
        assertFalse(AutoArtworkRules.isInside(root, "/data/user/0/app/databases/x.db"))
        assertFalse(AutoArtworkRules.isInside(root, "/sdcard/x.jpg"))

        assertTrue(AutoArtworkRules.isCoverSizeAcceptable(1))
        assertTrue(AutoArtworkRules.isCoverSizeAcceptable(AutoArtworkRules.MAX_COVER_BYTES))
        assertFalse(AutoArtworkRules.isCoverSizeAcceptable(0))
        assertFalse(AutoArtworkRules.isCoverSizeAcceptable(AutoArtworkRules.MAX_COVER_BYTES + 1))
    }

    @Test
    fun expiringKeySetForgetsAfterTtlAndIsBounded() {
        var t = 0L
        val set = ExpiringKeySet(ttlMs = 1_000, maxEntries = 3) { t }
        set.add("a")
        assertTrue("a" in set)
        assertFalse("b" in set)
        t = 999
        assertTrue("a" in set)
        t = 1_000
        assertFalse("a" in set)
        assertEquals(0, set.size)

        // Al llegar al máximo se purga lo caducado y, si sigue lleno, se vacía.
        t = 0
        set.add("1"); set.add("2"); set.add("3")
        t = 500
        set.add("4") // lleno y nada caducado: se vacía y entra la nueva
        assertTrue("4" in set)
        assertFalse("1" in set)
        assertTrue(set.size <= 3)
    }

    @Test
    fun hashIsShortStableHexOfSha1() {
        assertEquals("a9993e364706816a", AutoArtworkIds.hash("abc"))
        assertEquals(16, AutoArtworkIds.hash("cualquier cosa ñ").length)
        assertTrue(AutoArtworkIds.hash("x").all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals("t/a9993e364706816a", AutoArtworkIds.trackPath("abc"))
    }
}
