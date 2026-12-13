package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** How a channel without a logo writes its name on the tile (owner's photos, 8 Dec). */
class NamePartsTest {
    @Test fun firstWordSmallTheRestLarge() {
        assertEquals("Globo" to "NSC Criciuma", nameParts(cleanChannelName("Globo NSC Criciuma HD")))
        assertEquals("Canal TV" to "Aparecida", nameParts(cleanChannelName("Canal TV Aparecida HD")))
        assertEquals("TV Cultura" to "Educativa", nameParts("TV Cultura Educativa"))
    }

    // Owner, 13 Dec: an Arabic name is one thing ("الشرق الأوسط للأنباء"); only "قناة" steps aside.
    @Test fun arabicNamesStayWholeExceptTheWordChannel() {
        assertEquals(null to "الشرق الأوسط للأنباء", nameParts("الشرق الأوسط للأنباء"))
        assertEquals("قناة" to "اليوم الإخبارية", nameParts("قناة اليوم الإخبارية"))
        assertEquals("OSN" to "ياهلا بالعربي", nameParts("OSN ياهلا بالعربي"))
    }

    @Test fun oneWordStandsAlone() {
        assertEquals(null to "MBC 3", nameParts("MBC 3"))
        assertEquals(null to "Aeolos", nameParts("Aeolos"))
    }
}
