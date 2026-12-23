package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRowsTest {
    @Test fun nineWholeRowsFillTheListWithTheFocusedOneInTheMiddle() {
        for (room in 600..900) for (gap in 2..5) {
            val row = rowToFit(room, gap)
            val list = OpenRows * (row + gap) - gap
            // Less than a pixel a row is left over.
            assertTrue(list <= room && room - list < OpenRows)
            // The fifth row, with the list resting on a row's edge, is where the focused row is brought to.
            assertEquals(list / 2, 4 * (row + gap) + row / 2)
        }
    }
}
