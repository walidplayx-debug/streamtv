package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TileGradientTest {
    @Test fun automaticLightAndDarkHaveNoGradient() {
        assertNull(tileGradient(null))
        assertNull(tileGradient("light"))
        assertNull(tileGradient("dark"))
    }
    @Test fun eachReadyGradientIsFoundByItsNumber() {
        for (at in TileGradients.indices) assertEquals(TileGradients[at], tileGradient("g$at"))
    }
    @Test fun anUnknownGradientIsTakenAsAutomatic() {
        assertNull(tileGradient("g99"))
        assertNull(tileGradient("gx"))
        assertNull(tileGradient("g"))
    }
    @Test fun thereAreTwoRowsOfFourSwatches() {
        assertEquals(8, TileGradients.size)
    }
}
