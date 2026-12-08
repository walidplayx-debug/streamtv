package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PosterTitleTest {
    /** Owner's photos, 8 Dec: the provider's year, season mark and repeated name showed under posters. */
    @Test fun dropsWhatTheProviderAdds() {
        assertEquals("عنبر الموت", posterTitle("عنبر الموت (2026) S01 عنبر الموت (2026)"))
        assertEquals("رفوج", posterTitle("رفوج S01 رفوج"))
        assertEquals("بدم بارد", posterTitle("بدم بارد 2025"))
        assertEquals("صولو", posterTitle("صولو (2025)"))
        assertEquals("Dune", posterTitle("AR | Dune [Multi-Sub] (2021)"))
    }

    @Test fun namesALaterPart() {
        assertEquals("عنبر الموت الجزء الثاني", posterTitle("عنبر الموت S02 عنبر الموت"))
        assertEquals("فلوجة الجزء الثاني", posterTitle("فلوجة 2 S02 فلوجة 2"))
        assertEquals("صلاح وفاتي الجزء الثاني", posterTitle("صلاح وفاتي2 S02 صلاح وفاتي2"))
        assertEquals("Dark Part 3", posterTitle("Dark S03"))
    }

    @Test fun keepsATitlesOwnName() {
        assertEquals("سبايدر مان العودة", posterTitle("سبايدر مان العودة"))
        assertEquals("Dune: Part Two", posterTitle("Dune: Part Two"))
        assertEquals("Open Season 2", posterTitle("Open Season 2"))
        assertEquals("Blade Runner 2049", posterTitle("Blade Runner 2049"))
        assertEquals("Wonder Woman 1984", posterTitle("Wonder Woman 1984"))
        assertEquals("2012", posterTitle("2012"))
    }
}
