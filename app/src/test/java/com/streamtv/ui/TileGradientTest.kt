package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TileGradientTest {
    @Test fun firstGradientWhenNoneChosen() {
        assertEquals("g0", nextTileGradient(null))
        assertEquals("g0", nextTileGradient("light"))
        assertEquals("g0", nextTileGradient("dark"))
    }
    @Test fun goesOnToTheNextAndWrapsAround() {
        assertEquals("g1", nextTileGradient("g0"))
        assertEquals("g0", nextTileGradient("g${TileGradients.size - 1}"))
    }
    @Test fun anUnknownGradientStartsOver() {
        assertEquals("g0", nextTileGradient("g99"))
        assertEquals("g0", nextTileGradient("gx"))
    }
}
