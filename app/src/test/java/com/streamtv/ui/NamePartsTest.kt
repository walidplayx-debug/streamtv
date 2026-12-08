package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** How a channel without a logo writes its name on the tile (owner's photos, 8 Dec). */
class NamePartsTest {
    @Test fun firstWordSmallTheRestLarge() {
        assertEquals("Globo" to "NSC Criciuma", nameParts(cleanChannelName("Globo NSC Criciuma HD")))
        assertEquals("Canal TV" to "Aparecida", nameParts(cleanChannelName("Canal TV Aparecida HD")))
        assertEquals("TV Cultura" to "Educativa", nameParts("TV Cultura Educativa"))
        assertEquals("شاهد" to "وثائقية", nameParts("شاهد وثائقية"))
    }

    @Test fun oneWordStandsAlone() {
        assertEquals(null to "MBC 3", nameParts("MBC 3"))
        assertEquals(null to "Aeolos", nameParts("Aeolos"))
    }
}
