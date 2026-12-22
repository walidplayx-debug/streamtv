package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextAfterTest {
    private val list = listOf("a", "b", "c", "d")

    @Test fun oneTakenOutGoesOnToTheNext() = assertEquals("c", nextAfter(list, "b", setOf("b")))

    @Test fun theLastTakenOutGoesBackToTheOneBefore() = assertEquals("c", nextAfter(list, "d", setOf("d")))

    @Test fun severalTakenOutGoOnToTheFirstOneLeft() {
        assertEquals("d", nextAfter(list, "b", setOf("b", "c")))
        assertEquals("a", nextAfter(list, "c", setOf("b", "c", "d")))
    }

    @Test fun noneLeft() = assertNull(nextAfter(list, "a", list.toSet()))
}
