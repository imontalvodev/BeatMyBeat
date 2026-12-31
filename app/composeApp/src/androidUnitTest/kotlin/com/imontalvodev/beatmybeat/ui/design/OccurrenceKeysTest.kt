package com.imontalvodev.beatmybeat.ui.design

import kotlin.test.Test
import kotlin.test.assertEquals

class OccurrenceKeysTest {

    @Test
    fun repeatedIdsGetDistinctKeys() {
        assertEquals(listOf("a#0", "b#0", "a#1", "a#2"), occurrenceKeys(listOf("a", "b", "a", "a")))
    }

    @Test
    fun keysStayStableWhenAnotherItemIsRemoved() {
        assertEquals(listOf("a#0", "a#1"), occurrenceKeys(listOf("a", "a")))
    }
}
