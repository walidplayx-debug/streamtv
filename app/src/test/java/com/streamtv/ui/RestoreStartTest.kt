package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Back from a channel the grid opens where it will rest, never past its last row (owner's video, 12 Dec). */
class RestoreStartTest {
    @Test fun tileNearTheEndOpensOnTheLastFiveRows() {
        // 39 favourites, 4 a row: 10 rows. MTV (index 37) is on the last row; the grid opened on row 8, two rows
        // over empty room, then slid back. The last five rows start at row 5.
        assertEquals(20, restoreStartIndex(37, 39, 4))
    }

    @Test fun tileInTheMiddleOpensOnTheSecondRow() {
        assertEquals(8, restoreStartIndex(13, 60, 4))
    }

    @Test fun shortListOrNoTileStartsAtTheTop() {
        assertEquals(0, restoreStartIndex(15, 20, 4))
        assertEquals(0, restoreStartIndex(-1, 60, 4))
        assertEquals(0, restoreStartIndex(2, 60, 4))
    }
}
